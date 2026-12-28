"""Loopback integration tests using real independent TCP clients."""
import asyncio
import json
import unittest

from server.coop.coop_server import CoopServer


class Client:
    def __init__(self, reader, writer):
        self.reader, self.writer = reader, writer

    async def send(self, command_type, **fields):
        self.writer.write((json.dumps({"type": command_type, **fields}) + "\n").encode())
        await self.writer.drain()

    async def receive(self, kind):
        for _ in range(30):
            line = await asyncio.wait_for(self.reader.readline(), 2)
            if not line:
                raise AssertionError("Connection closed before " + kind)
            message = json.loads(line)
            if message["type"] == kind:
                return message
        raise AssertionError("Expected " + kind)

    async def close(self):
        self.writer.close()
        await self.writer.wait_closed()


class CoopTest(unittest.IsolatedAsyncioTestCase):
    async def asyncSetUp(self):
        self.server = CoopServer()
        self.listener = await self.server.listen("127.0.0.1", 0)
        self.port = self.listener.sockets[0].getsockname()[1]
        self.clients = []

    async def asyncTearDown(self):
        for c in self.clients:
            await c.close()
        self.listener.close()
        await self.listener.wait_closed()
        await asyncio.sleep(0.01)

    async def connect(self):
        c = Client(*(await asyncio.open_connection("127.0.0.1", self.port)))
        self.clients.append(c)
        return c

    async def room(self):
        a, b = await self.connect(), await self.connect()
        await a.send("create", protocol=1, name="甲")
        auth_a = await a.receive("welcome")
        await a.receive("state")
        await b.send("join", protocol=1, code=auth_a["code"], name="乙")
        auth_b = await b.receive("welcome")
        sa, sb = await a.receive("state"), await b.receive("state")
        self.assertEqual(sa, sb)
        self.assertEqual([auth_a["slot"], auth_b["slot"]], [0, 1])
        self.assertNotEqual(auth_a["token"], auth_b["token"])
        self.assertNotIn("token", json.dumps(sa))
        return a, b, auth_a, auth_b, sa

    async def start(self):
        a, b, auth_a, auth_b, state = await self.room()
        await b.send("class", hero="mage")
        await a.receive("state"); await b.receive("state")
        await a.send("ready", ready=True)
        await a.receive("state"); await b.receive("state")
        await b.send("ready", ready=True)
        sa, sb = await a.receive("state"), await b.receive("state")
        self.assertEqual(sa, sb)
        self.assertEqual(sa["phase"], "playing")
        self.assertEqual([p["hp"] for p in sa["players"]], [14, 10])
        self.assertEqual(sa["turn"], 0)
        return a, b, auth_a, auth_b, sa

    async def action(self, a, b, actor, state, **fields):
        await actor.send("act", revision=state["revision"], **fields)
        sa, sb = await a.receive("state"), await b.receive("state")
        self.assertEqual(sa, sb)
        self.assertEqual(sa["revision"], state["revision"] + 1)
        return sa

    async def test_latency_probe_preserves_revision(self):
        a, b, _, _, state = await self.start()
        await a.send("ping", nonce=123456)
        self.assertEqual(await a.receive("pong"), {"type": "pong", "nonce": 123456})
        await b.send("ping")
        self.assertEqual(await b.receive("pong"), {"type": "pong"})
        # An unchanged revision must still be accepted as the next game action.
        await self.action(a, b, a, state, action="wait")

    async def test_room_capacity_and_token_privacy(self):
        a, b, auth_a, auth_b, state = await self.room()
        c = await self.connect()
        await c.send("join", code=auth_a["code"], protocol=1)
        self.assertEqual((await c.receive("error"))["code"], "ROOM_FULL")
        await c.send("resume", code=auth_a["code"], protocol=1, token="0" * 64)
        self.assertEqual((await c.receive("error"))["code"], "BAD_TOKEN")

    async def test_authoritative_turns_combat_and_loot(self):
        a, b, _, _, state = await self.start()
        await b.send("act", revision=state["revision"], action="wait")
        self.assertEqual((await b.receive("error"))["code"], "NOT_YOUR_TURN")
        await a.send("act", revision=state["revision"], action="cell", x=8, y=8)
        self.assertEqual((await a.receive("error"))["code"], "INVALID_CELL")
        old = state
        state = await self.action(a, b, a, state, action="cell", x=2, y=1)
        self.assertEqual((state["players"][0]["x"], state["players"][0]["y"]), (2,1))
        self.assertEqual((state["players"][1]["x"], state["players"][1]["y"]), (1,2))
        await b.send("act", revision=old["revision"], action="wait")
        self.assertEqual((await b.receive("error"))["code"], "STALE_STATE")
        state = await self.action(a,b,b,state,action="cell",x=2,y=2)
        self.assertEqual(state["turn"],0)
        self.assertEqual(state["round"],1)
        self.assertLess(state["players"][0]["hp"],14)
        self.assertEqual(state["players"][0]["damage_taken"],14-state["players"][0]["hp"])
        state = await self.action(a,b,a,state,action="cell",x=3,y=1)
        self.assertEqual(state["players"][0]["damage_dealt"],4)
        self.assertEqual(next(m["hp"] for m in state["monsters"] if m["id"]==1),1)
        # The mage's movement to a potion is authoritative and independent.
        state = await self.action(a,b,b,state,action="cell",x=3,y=2)
        self.assertEqual(state["players"][1]["potions"],2)
        self.assertEqual(state["players"][0]["potions"],1)
        state = await self.action(a,b,a,state,action="cell",x=3,y=1)
        self.assertFalse(any(m["id"]==1 for m in state["monsters"]))
        # 4 + the remaining 1 HP, not 8 nominal damage.
        self.assertEqual(state["players"][0]["damage_dealt"],5)
        self.assertEqual(state["players"][1]["damage_dealt"],0)

    async def test_resume_and_pause(self):
        a,b,_,auth_b,state = await self.start()
        await b.close()
        self.clients.remove(b)
        state = await a.receive("state")
        self.assertTrue(state["paused"])
        await a.send("act", revision=state["revision"], action="wait")
        self.assertEqual((await a.receive("error"))["code"], "PEER_OFFLINE")
        c = await self.connect()
        await c.send("resume", protocol=1, code=auth_b["code"], token=auth_b["token"])
        welcome = await c.receive("welcome")
        self.assertEqual(welcome["slot"],1)
        sa, sc = await a.receive("state"), await c.receive("state")
        self.assertEqual(sa,sc)
        self.assertFalse(sa["paused"])
        self.assertEqual(sa["players"][1]["hp"],10)
        state = await self.action(a,c,a,sa,action="wait")
        self.assertEqual(state["turn"],1)

    async def test_rescue_cost_cooldown_and_guard(self):
        from server.coop.coop_server import Monster
        a,b,auth_a,_,state = await self.start()
        room = self.server.rooms[auth_a["code"]]
        # Arrange a downed adjacent ally and one enemy for deterministic combat.
        room.players[1].hp = 0
        room.players[1].bleedout = 5
        room.monsters = [Monster(1,2,2,10)]
        room.bump()
        await a.send("state"); state = await a.receive("state")
        state = await self.action(a,b,a,state,action="cell",x=1,y=2)
        self.assertEqual(state["players"][0]["potions"],0)
        self.assertEqual(state["players"][1]["hp"],4)
        self.assertEqual(state["players"][1]["bleedout"],0)
        self.assertEqual(state["players"][1]["rescue_guard"],1)
        self.assertEqual(state["turn"],1)
        state = await self.action(a,b,b,state,action="wait")
        self.assertEqual(state["players"][1]["hp"],3)
        self.assertEqual(state["players"][1]["rescue_guard"],0)

    async def test_bleedout_expiry_and_solo_continuation(self):
        from server.coop.coop_server import Monster
        a,b,auth_a,_,state = await self.start()
        room = self.server.rooms[auth_a["code"]]
        room.players[1].hp = 0
        room.players[1].bleedout = 1
        room.monsters = [Monster(1,7,5,10)]
        room.bump()
        await a.send("state"); state = await a.receive("state")
        state = await self.action(a,b,a,state,action="wait")
        self.assertTrue(state["players"][1]["dead"])
        self.assertEqual(state["players"][1]["bleedout"],0)
        self.assertEqual(state["phase"],"playing")
        self.assertEqual(state["turn"],0)

    async def test_virtual_time_haste_without_extra_enemy_turn(self):
        a,b,auth_a,_,state = await self.start()
        room = self.server.rooms[auth_a["code"]]
        room.players[0].move_delay = 500
        room.bump()
        await a.send("state"); state=await a.receive("state")
        state=await self.action(a,b,a,state,action="cell",x=2,y=1)
        self.assertEqual((state["turn"],state["clock"],state["round"]),(1,0,0))
        state=await self.action(a,b,b,state,action="wait")
        self.assertEqual((state["turn"],state["clock"],state["round"]),(0,500,0))
        state=await self.action(a,b,a,state,action="cell",x=1,y=1)
        self.assertEqual((state["turn"],state["clock"],state["round"]),(0,1000,1))

    async def test_high_haste_path_batch_and_yield(self):
        from server.coop.coop_server import Monster
        a,b,auth_a,_,state=await self.start()
        room=self.server.rooms[auth_a["code"]]
        room.players[0].move_delay=50
        room.players[1].next_act=1000
        room.monsters=[Monster(1,7,5,10)]
        room.bump()
        await a.send("state"); state=await a.receive("state")
        base=state["revision"]
        await a.send("act",revision=base,action="path",x=3,y=2)
        sa,sb=await a.receive("state"),await b.receive("state")
        self.assertEqual(sa,sb)
        self.assertEqual((sa["players"][0]["x"],sa["players"][0]["y"]),(3,2))
        self.assertEqual(sa["players"][0]["potions"],2)
        self.assertEqual((sa["revision"],sa["clock"],sa["round"]),(base+3,150,0))
        state=await self.action(a,b,a,sa,action="yield")
        self.assertEqual(state["clock"],1000)
        self.assertEqual(state["round"],1)
        # A yield at the exact teammate timestamp must give that teammate priority.
        self.assertEqual(state["turn"],1)

    async def test_haste_does_not_shorten_wait_or_attack(self):
        a,b,auth_a,_,state=await self.start()
        room=self.server.rooms[auth_a["code"]]
        room.players[0].move_delay=50
        room.bump()
        await a.send("state"); state=await a.receive("state")
        state=await self.action(a,b,a,state,action="wait")
        self.assertEqual(state["players"][0]["next_act"],1000)

    async def test_invalid_inputs_do_not_change_room(self):
        a,b,_,_,state = await self.room()
        await b.send("class",hero=[])
        self.assertEqual((await b.receive("error"))["code"],"INVALID_CLASS")
        await b.send("ready",ready=1)
        self.assertEqual((await b.receive("error"))["code"],"INVALID_READY")
        await b.send("state")
        self.assertEqual(await b.receive("state"),state)

    async def paired_state(self,a,b):
        sa,sb=await a.receive("state"),await b.receive("state")
        self.assertEqual(sa,sb)
        return sa

    async def test_exploration_aligns_speeds(self):
        from server.coop.coop_server import Monster
        a,b,auth,_,state=await self.start()
        room=self.server.rooms[auth["code"]]
        room.mode="explore"
        room.players[0].move_delay=50
        room.monsters=[Monster(1,7,5,20)]
        room.bump()
        await a.send("state");state=await a.receive("state")
        base=state["revision"]
        await a.send("plan",kind="move",x=3,y=1,revision=base)
        state=await self.paired_state(a,b)
        self.assertEqual(state["clock"],0)
        self.assertEqual(state["revision"],base)
        await b.send("plan",kind="move",x=3,y=2,revision=base)
        state=await self.paired_state(a,b)
        self.assertEqual([(p["x"],p["y"]) for p in state["players"]],[(3,1),(3,2)])
        self.assertEqual(state["clock"],2000)
        self.assertEqual(state["mode"],"explore")

    async def test_explore_follow_interrupts_on_combat(self):
        from server.coop.coop_server import Monster
        a,b,auth,_,_=await self.start()
        room=self.server.rooms[auth["code"]]
        room.mode="explore"
        room.players[0].x,room.players[0].y=1,5
        room.players[1].x,room.players[1].y=1,4
        room.monsters=[Monster(1,7,5,20)]
        room.bump()
        await a.send("state");state=await a.receive("state")
        await b.send("plan",kind="follow",revision=state["revision"])
        state=await self.paired_state(a,b)
        self.assertEqual(state["clock"],0)
        await a.send("plan",kind="move",x=6,y=5,revision=state["revision"])
        state=await self.paired_state(a,b)
        self.assertEqual(state["mode"],"combat")
        self.assertLess(state["players"][0]["x"],6)
        self.assertEqual(state["plans"],[None,None])

    async def test_standby_is_personal_and_manual_cancellation(self):
        a,b,_,_,state=await self.start()
        await a.send("standby",enabled=True)
        state=await self.paired_state(a,b)
        self.assertTrue(state["players"][0]["auto_wait"])
        state=await self.paired_state(a,b)
        self.assertEqual(state["turn"],1)
        before=state["revision"]
        await asyncio.sleep(0.32)
        await a.send("state")
        state=await a.receive("state")
        self.assertEqual(state["revision"],before)
        await a.send("standby",enabled=False)
        state=await self.paired_state(a,b)
        self.assertFalse(state["players"][0]["auto_wait"])
        self.assertEqual(state["turn"],1)

    async def test_wait_once_can_precommit_without_skipping_other_player(self):
        a,b,_,_,state=await self.start()
        await b.send("wait_once")
        state=await self.paired_state(a,b)
        self.assertTrue(state["players"][1]["wait_once"])
        self.assertEqual(state["turn"],0)
        await asyncio.sleep(0.22)
        await a.send("state")
        self.assertEqual((await a.receive("state"))["revision"],state["revision"])
        state=await self.action(a,b,a,state,action="wait")
        state=await self.paired_state(a,b)
        self.assertFalse(state["players"][1]["wait_once"])
        self.assertEqual(state["turn"],0)

    async def test_both_standby_and_threat_interrupt(self):
        a,b,_,_,state=await self.start()
        await a.send("standby",enabled=True)
        await self.paired_state(a,b)
        await b.send("standby",enabled=True)
        await self.paired_state(a,b)
        # Enemy approaches into melee range during the first full round.
        for _ in range(12):
            state=await self.paired_state(a,b)
            if not any(p["auto_wait"] for p in state["players"]):break
        self.assertGreaterEqual(state["round"],1)
        self.assertFalse(any(p["auto_wait"] for p in state["players"]))

    async def test_full_game_to_victory(self):
        a,b,_,_,state = await self.start()
        # Drive both real clients against live server state. Heal when necessary,
        # attack before moving, otherwise approach the nearest enemy.
        from collections import deque
        for _ in range(120):
            if state["phase"] != "playing":
                break
            if state["mode"]=="explore":
                leader=state["players"][0]
                x0,y0=leader["x"],leader["y"]
                occupied={(p["x"],p["y"]) for p in state["monsters"]+[state["players"][1]]}
                goals={(m["x"]+dx,m["y"]+dy) for m in state["monsters"] for dx,dy in [(1,0),(0,1),(-1,0),(0,-1)]}
                q=deque([(x0,y0)]);seen={(x0,y0)};dest=None
                while q:
                    x,y=q.popleft()
                    if (x,y) in goals and (x,y)!=(x0,y0):dest=(x,y);break
                    for dx,dy in [(1,0),(0,1),(-1,0),(0,-1)]:
                        u,v=x+dx,y+dy
                        if (u,v) in seen or (u,v) in occupied or state["map"][v][u]=="#":continue
                        seen.add((u,v));q.append((u,v))
                self.assertIsNotNone(dest,"no exploratory path")
                if state["plans"][1]!="follow":
                    await b.send("plan",kind="follow",revision=state["revision"])
                    state=await self.paired_state(a,b)
                await a.send("plan",kind="move",x=dest[0],y=dest[1],revision=state["revision"])
                state=await self.paired_state(a,b)
                continue
            slot = state["turn"]
            p = state["players"][slot]
            ally = state["players"][1-slot]
            who = [a,b][slot]
            px,py = p["x"],p["y"]
            def dist(q): return abs(q["x"]-px)+abs(q["y"]-py)
            target = next((m for m in state["monsters"] if dist(m)==1),None)
            if ally["hp"]==0 and dist(ally)==1 and p["potions"]:
                fields=dict(action="cell",x=ally["x"],y=ally["y"])
            elif p["hp"] <= 5 and p["potions"]:
                fields=dict(action="heal")
            elif target:
                fields=dict(action="cell",x=target["x"],y=target["y"])
            else:
                occupied={(q["x"],q["y"]) for q in state["monsters"]+[ally]}
                goals={(m["x"]+dx,m["y"]+dy) for m in state["monsters"]
                       for dx,dy in [(1,0),(0,1),(-1,0),(0,-1)]}
                queue=deque([(px,py,None)])
                seen={(px,py)}
                step=None
                while queue:
                    x,y,first=queue.popleft()
                    if (x,y) in goals and first:
                        step=first;break
                    for dx,dy in [(1,0),(0,1),(-1,0),(0,-1)]:
                        nx,ny=x+dx,y+dy
                        if (nx,ny) in seen or (nx,ny) in occupied or not (0<=ny<len(state["map"]) and 0<=nx<len(state["map"][ny])) or state["map"][ny][nx]=="#":
                            continue
                        seen.add((nx,ny));queue.append((nx,ny,first or (nx,ny)))
                fields=dict(action="cell",x=step[0],y=step[1]) if step else dict(action="wait")
            state=await self.action(a,b,who,state,**fields)
        self.assertEqual(state["phase"],"won",state)
        self.assertEqual(state["monsters"],[])


if __name__ == "__main__":
    unittest.main()
