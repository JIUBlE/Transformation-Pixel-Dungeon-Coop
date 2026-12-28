#!/usr/bin/env python3
"""Independent, authoritative two-player arena prototype for the TPD mod.

The full single-player simulation is not used here yet. Networking, rooms,
turns, independent character state, reconnects and combat are real.
"""
from __future__ import annotations

import argparse
import asyncio
import json
import secrets
import ssl
import time
from collections import deque
from dataclasses import dataclass, field
from typing import Any

PROTOCOL = 1
MAX_FRAME = 8192
MAX_CLIENTS = 32
MAX_ROOMS = 8
ROOM_TTL = 1800
RESCUE_ROUNDS = 5
STANDARD_TURN = 1000
MAX_PATH_STEPS = 32
VISION_RANGE = 4
PURSUIT_ROUNDS = 2
AUTO_WAIT_INTERVAL = 0.18
READ_TIMEOUT = 150
HEROES = {"fighter": (14, 4), "mage": (10, 3)}
MAP = (
    "#########",
    "#...#...#",
    "#.......#",
    "#..#....#",
    "#.....#.#",
    "#.......#",
    "#########",
)
DIRECTIONS = ((1, 0), (0, 1), (-1, 0), (0, -1))


class Rejected(Exception):
    pass


@dataclass
class Peer:
    writer: asyncio.StreamWriter
    room: Room | None = None
    slot: int | None = None
    timestamps: deque[float] = field(default_factory=deque)


@dataclass
class Player:
    name: str
    token: str
    peer: Peer | None
    hero: str = "fighter"
    ready: bool = False
    x: int = 0
    y: int = 0
    hp: int = 0
    max_hp: int = 0
    potions: int = 1
    bleedout: int = 0
    dead: bool = False
    rescue_guard: int = 0
    next_act: int = 0
    move_delay: int = STANDARD_TURN
    attack_delay: int = STANDARD_TURN
    auto_wait: bool = False
    wait_once: bool = False
    damage_dealt: int = 0
    damage_taken: int = 0

    def state(self, slot: int) -> dict:
        return dict(slot=slot, name=self.name, hero=self.hero, ready=self.ready,
                    connected=self.peer is not None, x=self.x, y=self.y,
                    hp=self.hp, max_hp=self.max_hp, potions=self.potions,
                    bleedout=self.bleedout, dead=self.dead, rescue_guard=self.rescue_guard,
                    next_act=self.next_act, move_delay=self.move_delay, attack_delay=self.attack_delay,
                    auto_wait=self.auto_wait, wait_once=self.wait_once,
                    damage_dealt=self.damage_dealt, damage_taken=self.damage_taken)


@dataclass
class Monster:
    id: int
    x: int
    y: int
    hp: int
    alert_until: int = -1


@dataclass
class Room:
    code: str
    players: list[Player | None] = field(default_factory=lambda: [None, None])
    phase: str = "lobby"
    rev: int = 0
    turn: int = 0
    rounds: int = 0
    clock: int = 0
    next_enemy: int = STANDARD_TURN
    mode: str = "combat"
    plans: list[dict | None] = field(default_factory=lambda: [None, None])
    last_threat_round: int = 0
    monsters: list[Monster] = field(default_factory=list)
    potions: set[tuple[int, int]] = field(default_factory=set)
    log: deque[str] = field(default_factory=lambda: deque(maxlen=6))
    last_active: float = field(default_factory=time.monotonic)

    def bump(self) -> None:
        self.rev += 1
        self.last_active = time.monotonic()

    def snapshot(self) -> dict:
        paused = self.phase == "playing" and any(
            p is None or (p.peer is None and not p.dead) for p in self.players)
        return dict(type="state", protocol=PROTOCOL, code=self.code,
                    phase=self.phase, revision=self.rev, turn=self.turn,
                    round=self.rounds, clock=self.clock, paused=paused, mode=self.mode,
                    plans=[p["kind"] if p else None for p in self.plans],
                    players=[p.state(i) if p else None for i, p in enumerate(self.players)],
                    map=list(MAP) if self.phase != "lobby" else [],
                    monsters=[dict(id=m.id,x=m.x,y=m.y,hp=m.hp) for m in self.monsters if m.hp > 0],
                    loot=[{"x": x, "y": y, "kind": "potion"} for x, y in sorted(self.potions)],
                    log=list(self.log))

    def start(self) -> None:
        assert all(self.players)
        self.phase = "playing"
        for i, p in enumerate(self.players):
            assert p is not None
            p.x, p.y = (1, 1 + i)
            p.max_hp, _ = HEROES[p.hero]
            p.hp = p.max_hp
            p.damage_dealt = p.damage_taken = 0
        self.monsters = [Monster(1, 3, 1, 5), Monster(2, 5, 2, 6), Monster(3, 7, 5, 7)]
        self.potions = {(3, 2), (5, 5)}
        self.log.append("探险开始：两名玩家共同清理试炼地牢。")
        self.refresh_mode()

    @staticmethod
    def walkable(x: int, y: int) -> bool:
        return 0 <= y < len(MAP) and 0 <= x < len(MAP[y]) and MAP[y][x] != "#"

    @staticmethod
    def distance(a: Any, b: Any) -> int:
        return abs(a.x - b.x) + abs(a.y - b.y)

    def occupied(self, x: int, y: int, skip: Any = None) -> bool:
        return any(a is not None and a is not skip and a.x == x and a.y == y
                   for a in [*(p for p in self.players if p and not p.dead), *(m for m in self.monsters if m.hp > 0)])

    def visible(self, p: Player, m: Monster) -> bool:
        """Compact prototype LOS; eventual game integration uses both Hero FOV masks."""
        if p.hp <= 0 or m.hp <= 0 or self.distance(p, m) > VISION_RANGE:
            return False
        x,y=p.x,p.y
        dx,dy=abs(m.x-x),-abs(m.y-y)
        sx=1 if x<m.x else -1
        sy=1 if y<m.y else -1
        err=dx+dy
        while (x,y)!=(m.x,m.y):
            e=2*err
            if e>=dy: err+=dy;x+=sx
            if e<=dx: err+=dx;y+=sy
            if not self.walkable(x,y): return False
        return True

    def visible_ids(self) -> set[int]:
        return {m.id for m in self.monsters if m.hp>0 and any(p and self.visible(p,m) for p in self.players)}

    def near_ids(self) -> set[int]:
        return {m.id for m in self.monsters if m.hp>0 and any(
            p and p.hp>0 and self.distance(p,m)<= (2 if p.hero=="mage" else 1)
            for p in self.players)}

    def cancel_automation(self) -> None:
        for p in self.players:
            if p: p.auto_wait=False;p.wait_once=False
        self.plans=[None,None]

    def refresh_mode(self) -> None:
        visible=self.visible_ids()
        for m in self.monsters:
            if m.id in visible:
                m.alert_until=max(m.alert_until,self.rounds+PURSUIT_ROUNDS)
        danger=any(m.hp>0 and m.alert_until>=self.rounds for m in self.monsters)
        # Rescue and solo continuation must never freeze the independent timeline.
        danger=danger or any(p is None or p.hp<=0 for p in self.players)
        if danger:
            self.last_threat_round=self.rounds
            if self.mode!="combat":
                self.mode="combat"
                self.cancel_automation()
                self.log.append("发现威胁，进入交战模式。")
        elif self.mode=="combat" and self.rounds-self.last_threat_round>=PURSUIT_ROUNDS:
            self.mode="explore"
            self.cancel_automation()
            self.log.append("威胁解除，恢复同步探索。")

    def move_player(self,p:Player,x:int,y:int) -> None:
        p.x,p.y=x,y
        if (x,y) in self.potions:
            self.potions.remove((x,y));p.potions+=1
            self.log.append(f"{p.name}拾取了一瓶治疗药水。")

    def find_path(self,p:Player,x:int,y:int,allow_goal:bool=False) -> list[tuple[int,int]] | None:
        queue=deque([(p.x,p.y,[])])
        seen={(p.x,p.y)}
        while queue:
            cx,cy,steps=queue.popleft()
            if (cx,cy)==(x,y): return steps
            for dx,dy in DIRECTIONS:
                nx,ny=cx+dx,cy+dy
                if (nx,ny) in seen or not self.walkable(nx,ny): continue
                if self.occupied(nx,ny,p) and not (allow_goal and (nx,ny)==(x,y)): continue
                seen.add((nx,ny));queue.append((nx,ny,steps+[(nx,ny)]))
        return None

    def connected(self) -> bool:
        return all(p is not None and (p.peer is not None or p.dead) for p in self.players)

    def explore_plan(self,slot:int,request:dict) -> None:
        if self.phase!="playing" or self.mode!="explore": raise Rejected("NOT_EXPLORING")
        if not self.connected(): raise Rejected("PEER_OFFLINE")
        if type(request.get("revision")) is not int or request["revision"]!=self.rev: raise Rejected("STALE_STATE")
        p=self.players[slot]
        assert p and p.hp>0
        kind=request.get("kind")
        if kind=="cancel":
            self.plans[slot]=None;p.auto_wait=False;p.wait_once=False
            return
        if kind=="move":
            x,y=request.get("x"),request.get("y")
            if type(x) is not int or type(y) is not int or not self.walkable(x,y) or self.occupied(x,y,p):
                raise Rejected("INVALID_PATH")
            if not self.find_path(p,x,y): raise Rejected("INVALID_PATH")
            plan=dict(kind=kind,x=x,y=y)
        elif kind in ("hold","follow"):
            plan=dict(kind=kind)
        elif kind=="heal":
            if p.potions<=0 or p.hp>=p.max_hp: raise Rejected("CANNOT_HEAL")
            plan=dict(kind=kind)
        else: raise Rejected("INVALID_PLAN")
        p.auto_wait=False;p.wait_once=False
        self.plans[slot]=plan
        self.commit_exploration()

    def can_auto_explore(self) -> bool:
        return self.mode=="explore" and all(p and p.hp>0 and p.auto_wait for p in self.players)

    def commit_exploration(self) -> None:
        """Both independently submitted intents (or an explicitly armed standby)
        are needed. Commit paired steps at the slower movement cost, no forced
        waits or state advances while waiting for an undecided player.
        """
        if self.phase!="playing" or self.mode!="explore" or not self.connected(): return
        players=self.players
        assert all(p and p.hp>0 for p in players)
        if not all(self.plans[i] or players[i].auto_wait for i in range(2)): return
        # Preserve follow consent across safe batches. All other intents are one batch.
        persistent=[plan if plan and plan["kind"]=="follow" else None for plan in self.plans]
        plans=[dict(plan) if plan else {"kind":"hold"} for plan in self.plans]
        for _ in range(MAX_PATH_STEPS):
            if self.phase!="playing" or self.mode!="explore": break
            old=[(p.x,p.y) for p in players]
            dest=list(old)
            healed=False
            for i,p in enumerate(players):
                plan=plans[i]
                if plan["kind"]=="move":
                    if (p.x,p.y)==(plan["x"],plan["y"]):
                        plans[i]={"kind":"hold"}
                    else:
                        path=self.find_path(p,plan["x"],plan["y"])
                        if path: dest[i]=path[0]
                        else: plans[i]={"kind":"hold"}
                elif plan["kind"]=="heal":
                    if p.potions>0 and p.hp<p.max_hp:
                        p.potions-=1;p.hp=min(p.max_hp,p.hp+6);healed=True
                        self.log.append(f"{p.name}使用治疗药水。")
                    plans[i]={"kind":"hold"}
            for i,p in enumerate(players):
                if plans[i]["kind"]!="follow" or plans[1-i]["kind"]=="follow": continue
                target=old[1-i]
                # Follow the teammate's vacated tile, or close the distance until adjacent.
                if dest[1-i]!=target or self.distance(p,players[1-i])>1:
                    path=self.find_path(p,*target,allow_goal=True)
                    if path and (path[0]!=target or dest[1-i]!=target): dest[i]=path[0]
            if dest[0]==dest[1]:
                # Avoid collision; if a path conflicts with the other player, ask for a new plan.
                dest=list(old)
                self.log.append("队友路径重叠，已停止自动移动。")
                self.plans=[None,None]
                if not healed: return
            for i in range(2):
                if dest[i]==old[1-i] and dest[1-i]==old[1-i]: dest[i]=old[i]
            moved=dest!=old
            has_move=any(plan["kind"]=="move" for plan in plans)
            if not moved and not healed and has_move:
                self.plans=[None,None]
                return
            if not moved and not healed and any(plan["kind"]=="follow" for plan in plans):
                break
            for i,p in enumerate(players):
                if dest[i]!=old[i]: self.move_player(p,*dest[i])
            pace=max(p.move_delay for p in players) if moved else STANDARD_TURN
            if healed: pace=max(pace,STANDARD_TURN)
            # Do not erase remaining combat time debt during the transition.
            target=max(self.clock,*(p.next_act for p in players))+max(1,pace)
            for p in players: p.next_act=target
            self.refresh_mode()
            while self.next_enemy<=target and self.phase=="playing":
                self.clock=self.next_enemy;self.next_enemy+=STANDARD_TURN
                self.enemy_round()
            self.clock=target
            self.turn=0 if players[0].hp>0 else 1
            self.bump()
            if self.mode!="explore" or self.phase!="playing": return
            if not moved or all(plan["kind"]!="move" or
                    (players[i].x,players[i].y)==(plan["x"],plan["y"]) for i,plan in enumerate(plans)):
                break
        self.plans=persistent

    def monster_step(self, m: Monster, target: Player) -> tuple[int, int] | None:
        queue = deque([(m.x, m.y, None)])
        seen = {(m.x, m.y)}
        while queue:
            x, y, first = queue.popleft()
            if abs(x - target.x) + abs(y - target.y) == 1 and first is not None:
                return first
            for dx, dy in DIRECTIONS:
                nx, ny = x + dx, y + dy
                if (nx, ny) in seen or not self.walkable(nx, ny) or self.occupied(nx, ny, m):
                    continue
                seen.add((nx, ny))
                queue.append((nx, ny, first or (nx, ny)))
        return None

    def enemy_round(self) -> None:
        self.rounds += 1
        before_visible=self.visible_ids();before_near=self.near_ids()
        self.refresh_mode()
        # Tick only players who were already downed before this enemy phase.
        # A new downing therefore grants all five subsequent rescue opportunities.
        for p in self.players:
            if p and p.hp == 0 and not p.dead and p.bleedout > 0:
                p.bleedout -= 1
                if p.bleedout == 0:
                    p.dead = True
                    self.log.append(f"{p.name}救援时间耗尽，本次试炼无法复活。")
        for m in self.monsters:
            if m.hp <= 0 or m.alert_until<self.rounds:
                continue
            living = [p for p in self.players if p and p.hp > 0]
            if not living:
                break
            target = min(living, key=lambda p: self.distance(m, p))
            if self.distance(m, target) == 1:
                damage = 1 if target.rescue_guard else 2
                settled = min(target.hp, damage)
                target.hp -= settled
                target.damage_taken += settled
                target.auto_wait=False;target.wait_once=False
                self.log.append(f"怪物攻击 {target.name}，造成 {settled} 点伤害。")
                if target.hp == 0:
                    target.bleedout = RESCUE_ROUNDS
                    self.cancel_automation()
                    self.log.append(f"{target.name}倒下了，剩余 {RESCUE_ROUNDS} 轮救援时间。")
            else:
                step = self.monster_step(m, target)
                if step:
                    m.x, m.y = step
        for p in self.players:
            if p and p.rescue_guard:
                p.rescue_guard -= 1
        if self.visible_ids()-before_visible or self.near_ids()-before_near:
            self.cancel_automation()
        self.refresh_mode()
        if not any(p and p.hp > 0 for p in self.players):
            self.phase = "lost"
            self.log.append("两名玩家均已倒下。")

    def advance(self, actor_slot: int, cost: int) -> None:
        """Authoritative integer virtual-time queue, independent of wall-clock delays.

        Enemies currently act as one group at each standard turn boundary. Hero
        action costs are already server-owned and can support haste/slow later.
        """
        actor = self.players[actor_slot]
        assert actor is not None
        actor.next_act = self.clock + max(1, cost)
        if not any(m.hp > 0 for m in self.monsters):
            self.phase = "won"
            self.log.append("试炼地牢清理完成！")
            return
        while self.phase == "playing":
            living = [(max(self.clock, p.next_act), i)
                      for i, p in enumerate(self.players) if p and p.hp > 0]
            if not living:
                self.phase = "lost"
                return
            next_tick, next_slot = min(living)
            if self.next_enemy <= next_tick:
                self.clock = self.next_enemy
                self.next_enemy += STANDARD_TURN
                self.enemy_round()
            else:
                self.clock = next_tick
                self.turn = next_slot
                self.refresh_mode()
                return

    def act(self, slot: int, request: dict, automatic:bool=False) -> None:
        if self.phase != "playing":
            raise Rejected("NOT_PLAYING")
        if any(p is None or (p.peer is None and not p.dead) for p in self.players):
            raise Rejected("PEER_OFFLINE")
        if type(request.get("revision")) is not int or request["revision"] != self.rev:
            raise Rejected("STALE_STATE")
        if self.mode!="combat": raise Rejected("EXPLORATION_PLAN_REQUIRED")
        if self.turn != slot:
            raise Rejected("NOT_YOUR_TURN")
        p = self.players[slot]
        assert p is not None and p.hp > 0
        action = request.get("action")
        if automatic and (not (p.auto_wait or p.wait_once) or action!="wait"): raise Rejected("NOT_STANDING_BY")
        before_visible=self.visible_ids();before_near=self.near_ids()
        cost = STANDARD_TURN
        if action == "path":
            x,y=request.get("x"),request.get("y")
            if type(x) is not int or type(y) is not int or not self.walkable(x,y) or self.occupied(x,y):
                raise Rejected("INVALID_PATH")
            self.walk_path(slot,x,y)
            return
        if action == "cell":
            x, y = request.get("x"), request.get("y")
            if type(x) is not int or type(y) is not int or not self.walkable(x, y):
                raise Rejected("INVALID_CELL")
            distance = abs(x - p.x) + abs(y - p.y)
            monster = next((m for m in self.monsters if m.hp > 0 and (m.x, m.y) == (x, y)), None)
            ally = self.players[1 - slot]
            assert ally is not None
            if monster:
                # A mage can reach two cells only along a clear cardinal line.
                ranged = (p.hero == "mage" and distance == 2 and (p.x == x or p.y == y)
                          and self.walkable((p.x + x) // 2, (p.y + y) // 2)
                          and not self.occupied((p.x + x) // 2, (p.y + y) // 2))
                if distance != 1 and not ranged:
                    raise Rejected("OUT_OF_RANGE")
                cost = p.attack_delay
                _, damage = HEROES[p.hero]
                settled = min(monster.hp, damage)
                monster.hp -= settled
                p.damage_dealt += settled
                self.log.append(f"{p.name}攻击怪物，造成 {settled} 点伤害。")
                if monster.hp == 0:
                    self.log.append("怪物被击败。")
            elif (ally.x, ally.y) == (x, y) and not ally.dead:
                if ally.hp != 0 or ally.bleedout <= 0 or distance != 1 or p.potions < 1:
                    raise Rejected("CANNOT_REVIVE")
                p.potions -= 1
                ally.hp = max(1, (ally.max_hp * 35 + 99) // 100)
                ally.bleedout = 0
                ally.rescue_guard = 1
                ally.next_act = max(self.clock, ally.next_act)
                self.log.append(f"{p.name}救起了{ally.name}，下一轮怪物伤害减半。")
            else:
                if distance != 1 or self.occupied(x, y):
                    raise Rejected("INVALID_MOVE")
                cost = p.move_delay
                self.move_player(p,x,y)
        elif action == "heal":
            if p.potions <= 0 or p.hp >= p.max_hp:
                raise Rejected("CANNOT_HEAL")
            p.potions -= 1
            p.hp = min(p.max_hp, p.hp + 6)
            self.log.append(f"{p.name}使用治疗药水。")
        elif action == "yield":
            ally = self.players[1-slot]
            # Give the teammate the next opportunity, without granting free time
            # or skipping any enemy scheduled during that interval.
            cost = max(1, ally.next_act-self.clock+1) if ally and ally.hp>0 else STANDARD_TURN
        elif action != "wait":
            raise Rejected("INVALID_ACTION")
        if not automatic: p.auto_wait=False
        p.wait_once=False
        self.advance(slot, cost)
        if self.visible_ids()-before_visible or self.near_ids()-before_near: self.cancel_automation()
        self.bump()

    def walk_path(self, slot: int, x: int, y: int) -> None:
        p=self.players[slot]
        assert p is not None
        queue=deque([(p.x,p.y,[])])
        seen={(p.x,p.y)}
        path=None
        while queue:
            cx,cy,steps=queue.popleft()
            if (cx,cy)==(x,y):
                path=steps
                break
            for dx,dy in DIRECTIONS:
                nx,ny=cx+dx,cy+dy
                if (nx,ny) in seen or not self.walkable(nx,ny) or self.occupied(nx,ny,p):
                    continue
                seen.add((nx,ny))
                queue.append((nx,ny,steps+[(nx,ny)]))
        if not path:
            raise Rejected("INVALID_PATH")
        for nx,ny in path[:MAX_PATH_STEPS]:
            if self.phase!="playing" or self.mode!="combat" or self.turn!=slot or self.occupied(nx,ny,p):
                break
            before_round=self.rounds
            self.act(slot, {"action":"cell","x":nx,"y":ny,"revision":self.rev})
            # Commit every step; stop the burst if an enemy acted or is now
            # adjacent. A production integration also stops for FOV/trigger events.
            if self.rounds!=before_round or any(m.hp>0 and self.distance(m,p)<=1 for m in self.monsters):
                break



class CoopServer:
    def __init__(self) -> None:
        self.rooms: dict[str, Room] = {}
        self.peers: set[int] = set()
        self.auto_scheduled:set[str]=set()

    @staticmethod
    def send(peer: Peer, payload: dict) -> None:
        if peer.writer.is_closing():
            return
        if peer.writer.transport.get_write_buffer_size() > 65536:
            peer.writer.close()
            return
        try:
            peer.writer.write((json.dumps(payload, ensure_ascii=False, separators=(",", ":")) + "\n").encode("utf-8"))
        except (OSError, RuntimeError):
            peer.writer.close()

    def broadcast(self, room: Room) -> None:
        state = room.snapshot()
        for p in room.players:
            if p and p.peer:
                self.send(p.peer, state)

    def schedule_auto(self,room:Room) -> None:
        if room.code in self.auto_scheduled or room.phase!="playing" or not room.connected(): return
        current=room.players[room.turn]
        if not (room.can_auto_explore() if room.mode=="explore" else current and (current.auto_wait or current.wait_once)): return
        self.auto_scheduled.add(room.code)
        asyncio.get_running_loop().call_later(AUTO_WAIT_INTERVAL,self.auto_tick,room.code)

    def auto_tick(self,code:str) -> None:
        self.auto_scheduled.discard(code)
        room=self.rooms.get(code)
        if not room or room.phase!="playing" or not room.connected(): return
        try:
            if room.mode=="explore":
                if not room.can_auto_explore(): return
                room.commit_exploration()
            else:
                p=room.players[room.turn]
                if not p or not (p.auto_wait or p.wait_once): return
                room.act(room.turn,{"action":"wait","revision":room.rev},automatic=True)
            self.broadcast(room)
            self.schedule_auto(room)
        except Rejected:
            room.cancel_automation()
            self.broadcast(room)

    def detach(self, peer: Peer) -> None:
        room, slot = peer.room, peer.slot
        peer.room = None
        peer.slot = None
        if room is None or slot is None:
            return
        player = room.players[slot]
        if player is None or player.peer is not peer:
            return
        player.peer = None
        room.cancel_automation()
        if room.phase == "lobby":
            player.ready = False
        room.bump()
        self.broadcast(room)

    def prune(self) -> None:
        now = time.monotonic()
        for code, room in list(self.rooms.items()):
            if all(p is None or p.peer is None for p in room.players) and now - room.last_active > ROOM_TTL:
                del self.rooms[code]

    def attach(self, peer: Peer, room: Room, slot: int) -> None:
        p = room.players[slot]
        assert p is not None
        old = p.peer
        if old is not None and old is not peer:
            old.room = None
            old.slot = None
            old.writer.close()
        peer.room, peer.slot = room, slot
        p.peer = peer
        room.bump()
        self.send(peer, dict(type="welcome", protocol=PROTOCOL, code=room.code, slot=slot, token=p.token))
        self.broadcast(room)

    @staticmethod
    def name(request: dict, default: str) -> str:
        name = request.get("name", default)
        if not isinstance(name, str) or not name.strip() or len(name) > 20 or not name.isprintable():
            raise Rejected("INVALID_NAME")
        return name.strip()

    def command(self, peer: Peer, request: dict) -> None:
        kind = request.get("type")
        if kind == "ping":
            nonce = request.get("nonce")
            reply = {"type": "pong"}
            if type(nonce) is int and 0 <= nonce <= 2**63 - 1:
                reply["nonce"] = nonce
            self.send(peer, reply)
            return
        if kind in ("create", "join", "resume"):
            if peer.room is not None:
                raise Rejected("ALREADY_IN_ROOM")
            if type(request.get("protocol")) is not int or request.get("protocol") != PROTOCOL:
                raise Rejected("PROTOCOL_MISMATCH")
            self.prune()
            if kind == "create":
                if len(self.rooms) >= MAX_ROOMS:
                    raise Rejected("SERVER_FULL")
                name = self.name(request, "玩家一")
                code = secrets.token_hex(4).upper()
                while code in self.rooms:
                    code = secrets.token_hex(4).upper()
                room = Room(code)
                room.players[0] = Player(name, secrets.token_hex(32), None)
                self.rooms[code] = room
                self.attach(peer, room, 0)
                return
            code = request.get("code", "")
            if not isinstance(code, str):
                raise Rejected("ROOM_NOT_FOUND")
            room = self.rooms.get(code.upper())
            if room is None:
                raise Rejected("ROOM_NOT_FOUND")
            if kind == "resume":
                token = request.get("token")
                if not isinstance(token, str) or len(token) != 64 or not token.isascii():
                    raise Rejected("BAD_TOKEN")
                for slot, p in enumerate(room.players):
                    if p and secrets.compare_digest(token, p.token):
                        self.attach(peer, room, slot)
                        return
                raise Rejected("BAD_TOKEN")
            if room.phase != "lobby" or all(room.players):
                raise Rejected("ROOM_FULL")
            slot = room.players.index(None)
            room.players[slot] = Player(self.name(request, "玩家二"), secrets.token_hex(32), None)
            self.attach(peer, room, slot)
            return
        room, slot = peer.room, peer.slot
        if room is None or slot is None:
            raise Rejected("NOT_IN_ROOM")
        p = room.players[slot]
        assert p is not None and p.peer is peer
        if kind == "state":
            self.send(peer, room.snapshot())
            return
        if kind == "leave":
            if room.phase == "lobby":
                room.players[slot] = None
                peer.room = None
                peer.slot = None
                room.bump()
                self.broadcast(room)
            else:
                self.detach(peer)
            self.send(peer, {"type": "left"})
            return
        if kind in ("class", "ready"):
            if room.phase != "lobby":
                raise Rejected("ALREADY_STARTED")
            if kind == "class":
                hero = request.get("hero")
                if not isinstance(hero, str) or hero not in HEROES:
                    raise Rejected("INVALID_CLASS")
                p.hero = hero
                p.ready = False
            else:
                ready = request.get("ready")
                if type(ready) is not bool:
                    raise Rejected("INVALID_READY")
                p.ready = ready
                if all(q and q.ready and q.peer for q in room.players):
                    room.start()
            room.bump()
            self.broadcast(room)
            return
        if kind == "standby":
            if room.phase!="playing" or p.hp<=0: raise Rejected("NOT_PLAYING")
            if not room.connected(): raise Rejected("PEER_OFFLINE")
            enabled=request.get("enabled")
            if type(enabled) is not bool: raise Rejected("INVALID_STANDBY")
            p.auto_wait=enabled
            p.wait_once=False
            room.plans[slot]=None
            if room.mode=="explore": room.commit_exploration()
            self.broadcast(room)
            self.schedule_auto(room)
            return
        if kind == "wait_once":
            if room.phase!="playing" or p.hp<=0: raise Rejected("NOT_PLAYING")
            if not room.connected(): raise Rejected("PEER_OFFLINE")
            if room.mode=="explore":
                room.explore_plan(slot,{"kind":"hold","revision":room.rev})
            else:
                p.wait_once=True
            self.broadcast(room)
            self.schedule_auto(room)
            return
        if kind == "plan":
            room.explore_plan(slot,request)
            self.broadcast(room)
            self.schedule_auto(room)
            return
        if kind == "act":
            room.act(slot, request)
            self.broadcast(room)
            self.schedule_auto(room)
            return
        raise Rejected("UNKNOWN_COMMAND")

    async def handle(self, reader: asyncio.StreamReader, writer: asyncio.StreamWriter) -> None:
        peer = Peer(writer)
        if len(self.peers) >= MAX_CLIENTS:
            self.send(peer, {"type": "error", "code": "SERVER_FULL"})
            writer.close()
            await writer.wait_closed()
            return
        self.peers.add(id(peer))
        try:
            while True:
                try:
                    raw = await asyncio.wait_for(reader.readline(), READ_TIMEOUT)
                except (asyncio.TimeoutError, ValueError):
                    break
                if not raw or len(raw) > MAX_FRAME or not raw.endswith(b"\n"):
                    break
                now = time.monotonic()
                while peer.timestamps and now - peer.timestamps[0] >= 1:
                    peer.timestamps.popleft()
                if len(peer.timestamps) >= 16:
                    self.send(peer, {"type": "error", "code": "RATE_LIMIT"})
                    break
                peer.timestamps.append(now)
                try:
                    request = json.loads(raw.decode("utf-8"))
                    if not isinstance(request, dict):
                        raise Rejected("INVALID_FRAME")
                    self.command(peer, request)
                except (UnicodeError, ValueError, RecursionError):
                    self.send(peer, {"type": "error", "code": "INVALID_FRAME"})
                except Rejected as error:
                    self.send(peer, {"type": "error", "code": str(error)})
        except (ConnectionError, OSError, ssl.SSLError):
            pass
        finally:
            self.detach(peer)
            self.peers.discard(id(peer))
            writer.close()
            try:
                await writer.wait_closed()
            except (ConnectionError, OSError, ssl.SSLError):
                pass

    async def listen(self, host: str, port: int, context: ssl.SSLContext | None = None) -> asyncio.AbstractServer:
        return await asyncio.start_server(self.handle, host, port, limit=MAX_FRAME, ssl=context)


async def main(args: argparse.Namespace) -> None:
    context = None
    if args.cert and args.key:
        context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
        context.minimum_version = ssl.TLSVersion.TLSv1_2
        context.load_cert_chain(args.cert, args.key)
    elif args.cert or args.key:
        raise SystemExit("Both --cert and --key are required.")
    elif args.host not in ("127.0.0.1", "::1"):
        raise SystemExit("Non-loopback binding requires TLS (--cert and --key).")
    server = CoopServer()
    listener = await server.listen(args.host, args.port, context)
    print("TPD coop prototype listening:", ", ".join(str(s.getsockname()) for s in listener.sockets), flush=True)
    async with listener:
        await listener.serve_forever()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=27182)
    parser.add_argument("--cert")
    parser.add_argument("--key")
    asyncio.run(main(parser.parse_args()))
