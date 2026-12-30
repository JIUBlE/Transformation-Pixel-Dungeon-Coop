#!/usr/bin/env python3
"""Test two real desktop projection windows against a packaged local authority.

Run under a real display or xvfb-run. Default verifies D1; explicit fixtures may
exercise later floors. No test contacts
a remote host. All native/seat/profile data lives in a disposable directory.
"""
from __future__ import annotations

import argparse
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import time
import zipfile

from coop_build_verify import ROOT, verify_archive

def stop(process):
    if process is None or process.poll() is not None:
        return
    process.terminate()
    try:
        process.wait(timeout=10)
    except subprocess.TimeoutExpired:
        process.kill()
        process.wait()

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server",type=Path,required=True)
    parser.add_argument("--classpath",type=Path,required=True)
    mode=parser.add_mutually_exclusive_group()
    mode.add_argument("--journey",action="store_true",help="Play real D1 to D2 using only the graphical projections")
    mode.add_argument("--alchemy-fixture",choices=["seat0","seat1","toolkit0","toolkit1"],help="Test two portrait native alchemy menus and stale shared wallet confirmation")
    mode.add_argument("--eye-fixture",action="store_true",help="Equip and activate native eyes and inspect personal dodge HUD")
    mode.add_argument("--princess-fixture",choices=["seat0","seat1"],help="Generate a genuine controlled D20 checkpoint and test original royal ring/stance in both portrait clients")
    mode.add_argument("--friar-fixture",choices=["seat0","seat1"],help="Verify native Friar personal Reason HUD, potion selector and ally heal in real portrait clients")
    mode.add_argument("--friendly-fire-fixture",choices=["seat0","seat1"],help="Test actual mutual consent and PvP map taps in two native GL clients")
    mode.add_argument("--hawk-fixture",choices=["seat0","seat1"],help="Original Spirit Hawk Crown, unseen map pointer scout and own recall on two actual GL clients")
    mode.add_argument("--champion-fixture",choices=["seat0","seat1"],help="Original Champion Tag, default key and actual pointer in real D11 client windows")
    mode.add_argument("--mining-fixture",choices=["seat0-npc","seat1-npc","seat0-terrain","seat1-terrain","seat0-spire","seat1-spire","seat0-geomancer","seat1-geomancer","seat0-enter","seat1-enter","seat0-return","seat1-return","seat0-warning","seat1-warning"],help="Actual original mine NPC, terrain, bosses, warnings and stair voting two-client GL diagnostic; branch stays closed")
    mode.add_argument("--disarm-clue-fixture",choices=["seat0","seat1"],help="Original physical disarm clue after fresh restore")
    mode.add_argument("--war-escrow-fixture",choices=["seat0","seat1"],help="Test real post-Tower private escrow menus on the ordinary next native floor")
    mode.add_argument("--private-vision-fixture",choices=["seat0-hard","seat1-hard","seat0-normal","seat1-normal"],help="Closed native personal vision/knowledge diagnostic on two independent actual GL clients")
    mode.add_argument("--war-fixture",action="store_true",help="Test actual original War command/owner-private weapon dialogues; branch admission remains closed")
    mode.add_argument("--greatshoper-fixture",choices=["seat0","seat1"],help="Generate an actual D24 room, return through D20, and verify both real merchant consent dialogs")
    mode.add_argument("--replica-appearance-fixture",choices=["seat0-guard","seat1-guard","seat0-myriad","seat1-myriad"],help="Test original hostile replica avatar and overlay on two actual GL viewers; branch remains closed")
    mode.add_argument("--shadow-command-fixture",choices=["seat0","seat1"],help="Native Shadow Clone private unknown map commands in two actual GL clients")
    mode.add_argument("--brawler-fixture",action="store_true",help="Equip and toggle original Force rings on both real graphical clients")
    mode.add_argument("--buff-fixture",action="store_true",help="Inspect explicitly attached native buffs on two real D1 clients")
    mode.add_argument("--follow-fixture",nargs="?",const="detour",choices=["detour","blocked"],help="Test explicit follow around a disclosed wall or refusal of an unknown path on two real D1 clients")
    mode.add_argument("--ankh-fixture",choices=["seat0","seat1"],help="Actual owner-first paused connection, private two-item resurrection menu on real GL clients")
    mode.add_argument("--rescue-fixture",choices=["seat0","seat1","no-potion0","no-potion1"],help="Test actual rescue HUD on an explicit native lethal-damage fixture")
    mode.add_argument("--recall-fixture",choices=["seat0","seat1"],help="Test real D6 spectator and merchant recall via controlled checkpoint")
    mode.add_argument("--shop-theft-fixture",choices=["seat0","seat1"],help="Test native guaranteed theft and shared-risk cancellation using a controlled D6 checkpoint")
    parser.add_argument("--shop-theft-checkpoint",type=Path,help="Explicit controlled D6 shop theft room checkpoint")
    parser.add_argument("--recall-checkpoint",type=Path,help="Explicit controlled D6 room checkpoint (never a production save)")
    parser.add_argument("--allow-recall",action="store_true",help="Natural journey permits actual loss/recall but requires both original heroes active at final gate")
    parser.add_argument("--seed",type=int,default=123456789,help="Reproducible natural seed")
    parser.add_argument("--journey-depth",type=int,choices=range(2,12),default=2,help="Optional additional natural floors, requires --journey")
    parser.add_argument("--screenshots",type=Path,help="Save actual rendered per-seat gameplay PNGs in this directory")
    args=parser.parse_args()
    if args.journey_depth!=2 and not args.journey:
        parser.error("--journey-depth requires --journey")
    if bool(args.recall_fixture)!=bool(args.recall_checkpoint):
        parser.error("--recall-fixture and --recall-checkpoint must be supplied together")
    if bool(args.shop_theft_fixture)!=bool(args.shop_theft_checkpoint):
        parser.error("--shop-theft-fixture and --shop-theft-checkpoint must be supplied together")
    if args.allow_recall and not args.journey:
        parser.error("--allow-recall requires --journey")
    if args.seed!=123456789 and not args.journey:
        parser.error("--seed requires --journey")
    archive=args.server.resolve(strict=True)
    verify_archive(archive,True)
    classpath=args.classpath.resolve(strict=True).read_text(encoding="utf-8").strip()
    home=os.environ.get("JAVA_HOME")
    java=str(Path(home)/"bin"/("java.exe" if os.name=="nt" else "java")) if home else shutil.which("java")
    if not java or not Path(java).is_file() or not classpath.strip():
        raise RuntimeError("Java and desktop test runtime classpath required")
    if args.journey:
        subprocess.run([java,"-cp",classpath,"com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalJourneySmoke","aquatic-planner"],check=True,timeout=30)
    env={k:v for k,v in os.environ.items() if not k.startswith("TPD_NATIVE_") and k!="TPD_GRAPHICAL_TEST_TOKEN"}
    env.pop("TPD_GRAPHICAL_RESUME_DEPTH",None)
    env.pop("TPD_RETURN_BOSS_CHECKPOINT",None)
    if args.friar_fixture or args.princess_fixture or args.champion_fixture=="seat1" or args.hawk_fixture=="seat1" or args.shadow_command_fixture=="seat1" or args.ankh_fixture=="seat1" or args.greatshoper_fixture=="seat1" or (args.mining_fixture and args.mining_fixture.startswith("seat1")):
        env["TPD_GRAPHICAL_PORTRAIT"]="1"
    env["TPD_GRAPHICAL_ALLOW_RECALL"]="1" if args.allow_recall else "0"
    if args.screenshots:
        args.screenshots=args.screenshots.resolve()
        args.screenshots.mkdir(parents=True,exist_ok=True)
        env["TPD_GRAPHICAL_CAPTURE"]="1"
    tokens=[secrets.token_hex(32),secrets.token_hex(32)]
    with tempfile.TemporaryDirectory(prefix="tpd-graphics-") as temp:
        root=Path(temp);runtime=root/"runtime";runtime.mkdir()
        with zipfile.ZipFile(archive) as bundle:
            for info in bundle.infolist():
                if not (runtime/info.filename).resolve().is_relative_to(runtime):
                    raise RuntimeError("Unsafe archive entry")
            bundle.extractall(runtime)
        if args.recall_fixture or args.shop_theft_fixture:
            checkpoint=(args.recall_checkpoint or args.shop_theft_checkpoint).resolve(strict=True)
            if not checkpoint.is_file() or checkpoint.name!="coop-room-v1.dat":
                raise RuntimeError("Explicit generated fixture checkpoint required")
            room=runtime/"room";room.mkdir(exist_ok=True)
            shutil.copyfile(checkpoint,room/"coop-room-v1.dat")
        if args.princess_fixture:
            checkpoint=root/"princess-checkpoint"
            subprocess.run([java,"-cp",classpath,"com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke$PrincessAdmission",
                args.princess_fixture[-1],"write",str(checkpoint)],cwd=ROOT,check=True,timeout=180)
            env["TPD_PRINCESS_CHECKPOINT"]=str(checkpoint)+"-before-crown"
        if args.greatshoper_fixture:
            checkpoint=root/"return-boss-checkpoint"
            checkpoint.mkdir()
            subprocess.run([java,"-cp",classpath,
                "com.shatteredpixel.shatteredpixeldungeon.actors.CoopDwarfKingRecoverySmoke",
                "write-d24",str(checkpoint)],cwd=ROOT,check=True,timeout=180)
            env["TPD_RETURN_BOSS_CHECKPOINT"]=str(checkpoint)
        authority=None;seats=[];handles=[];logs=[]
        try:
            def launch(command,cwd,child_env,name):
                log=root/(name+".log")
                handle=log.open("wb");handles.append(handle);logs.append(log)
                return subprocess.Popen(command,cwd=cwd,env=child_env,stdout=handle,stderr=subprocess.STDOUT)
            fixture_class=(("CoopGraphicalBrawlerSmoke$MiningGraphicalSmoke" if args.mining_fixture.endswith(("-npc","-terrain","-spire")) else "CoopGraphicalBrawlerSmoke$MiningBranchGraphicalSmoke") if args.mining_fixture else "CoopGraphicalBrawlerSmoke$PrivateKnowledgeGraphicalSmoke" if args.private_vision_fixture else "CoopGraphicalBrawlerSmoke$DisarmClueGraphicalSmoke" if args.disarm_clue_fixture else "CoopGraphicalBrawlerSmoke$GreatShoperConsentGraphicalSmoke" if args.greatshoper_fixture else "CoopGraphicalBrawlerSmoke$TowerReplicaAppearanceGraphicalSmoke" if args.replica_appearance_fixture else "CoopGraphicalRescueSmoke$UnblessedGraphicalSmoke" if args.ankh_fixture else "CoopGraphicalBrawlerSmoke$ShadowCloneCommandGraphicalSmoke" if args.shadow_command_fixture else "CoopGraphicalBrawlerSmoke$WarEscrowGraphicalSmoke" if args.war_escrow_fixture else "CoopGraphicalBrawlerSmoke$WarGraphicalSmoke" if args.war_fixture else "CoopGraphicalBrawlerSmoke$SpiritHawkGraphicalSmoke" if args.hawk_fixture else "CoopGraphicalBrawlerSmoke$ChampionGraphicalSmoke" if args.champion_fixture else "CoopGraphicalBuffSmoke$PrincessGraphicalSmoke" if args.princess_fixture else "CoopGraphicalBuffSmoke$FriarGraphicalSmoke" if args.friar_fixture else "CoopGraphicalBrawlerSmoke$AlchemyGraphicalSmoke" if args.alchemy_fixture else "CoopGraphicalBrawlerSmoke$FriendlyFireGraphicalSmoke" if args.friendly_fire_fixture else "CoopGraphicalBrawlerSmoke$EyeGraphicalSmoke" if args.eye_fixture else "CoopGraphicalBrawlerSmoke" if args.brawler_fixture else "CoopGraphicalBuffSmoke" if args.buff_fixture else "CoopGraphicalRescueSmoke" if args.rescue_fixture else "CoopGraphicalFollowSmoke" if args.follow_fixture else None)
            fixture_args=([args.mining_fixture[4],args.mining_fixture.split("-")[1]] if args.mining_fixture else [args.private_vision_fixture[4],"true" if args.private_vision_fixture.endswith("hard") else "false"] if args.private_vision_fixture else [args.disarm_clue_fixture[-1]] if args.disarm_clue_fixture else [args.greatshoper_fixture[-1]] if args.greatshoper_fixture else [args.replica_appearance_fixture[4],"true" if args.replica_appearance_fixture.endswith("myriad") else "false"] if args.replica_appearance_fixture else [args.ankh_fixture[-1]] if args.ankh_fixture else [args.shadow_command_fixture[-1]] if args.shadow_command_fixture else [args.war_escrow_fixture[-1]] if args.war_escrow_fixture else [args.hawk_fixture[-1]] if args.hawk_fixture else [args.champion_fixture[-1]] if args.champion_fixture else [args.princess_fixture[-1]] if args.princess_fixture else [args.friar_fixture[-1]] if args.friar_fixture else [args.alchemy_fixture[-1],"portable" if args.alchemy_fixture.startswith("toolkit") else "station"] if args.alchemy_fixture else [args.friendly_fire_fixture[-1]] if args.friendly_fire_fixture else [args.rescue_fixture[-1],"no-potion" if args.rescue_fixture.startswith("no-potion") else "rescue"] if args.rescue_fixture else [args.follow_fixture] if args.follow_fixture else [])
            authority_command=([java,"-cp",classpath,"com.shatteredpixel.shatteredpixeldungeon.desktop."+fixture_class,"authority",str(root/"room")]+fixture_args
                if fixture_class else [java]+(["-Dtpd.coop.traceDamage=true"] if args.journey else [])+["-cp","lib/*","com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer",
                "assets","room","0",str(args.seed),"WARRIOR","MAGE"])
            authority=launch(authority_command,ROOT if fixture_class else runtime,
                dict(env,TPD_NATIVE_SLOT0_TOKEN=tokens[0],TPD_NATIVE_SLOT1_TOKEN=tokens[1]),"authority")
            deadline=time.monotonic()+45
            port=None
            while time.monotonic()<deadline:
                if authority.poll() is not None:
                    raise RuntimeError("Packaged authority exited")
                match=re.search(rb"native authority listening on 127\.0\.0\.1:(\d+) \(loopback plaintext\)",logs[0].read_bytes())
                if match:
                    port=int(match[1]);break
                time.sleep(.1)
            if port is None or not 0<port<=65535:
                raise RuntimeError("No loopback authority port")
            first_owner=int(args.ankh_fixture[-1]) if args.ankh_fixture else None
            for slot in ([first_owner,1-first_owner] if first_owner is not None else range(2)):
                if first_owner is not None and slot!=first_owner:
                    # Require the real first client to receive a paused private
                    # offer. A sleep cannot prove that this path was exercised.
                    join_deadline=time.monotonic()+50
                    while time.monotonic()<join_deadline and not (root/"ankh-first-paused").is_file():
                        if authority.poll() is not None or any(p.poll() is not None for p in seats):
                            raise RuntimeError("Owner-first graphical fixture exited before paused offer")
                        time.sleep(.1)
                    if not (root/"ankh-first-paused").is_file():
                        raise RuntimeError("Owner-first graphical fixture never received paused offer")
                # Never let two JVMs race extracting LWJGL/libGDX native libraries
                # into the same shared cache on a fresh executor.
                native=root/f"native-{slot}";native.mkdir()
                tmp=root/f"tmp-{slot}";tmp.mkdir()
                seats.append(launch([java]+(["-XstartOnFirstThread"] if sys.platform=="darwin" else [])+[f"-Dorg.lwjgl.system.SharedLibraryExtractPath={native}",f"-Djava.io.tmpdir={tmp}","-cp",classpath,
                    "com.shatteredpixel.shatteredpixeldungeon.desktop."+("CoopGraphicalJourneySmoke" if args.journey else "CoopGraphicalRecallSmoke" if args.recall_fixture else "CoopGraphicalRecallSmoke$CoopGraphicalShopTheftSmoke" if args.shop_theft_fixture else fixture_class or "CoopGraphicalSeatSmoke"),str(port),str(slot),str(root)]+([str(args.journey_depth)] if args.journey else [args.recall_fixture[-1]] if args.recall_fixture else [args.shop_theft_fixture[-1]] if args.shop_theft_fixture else fixture_args),
                    ROOT,dict(env,TPD_GRAPHICAL_TEST_TOKEN=tokens[slot]),f"seat-{slot}"))
            deadline=time.monotonic()+(240+130*(args.journey_depth-2) if args.journey else 150)
            markers=[root/f"seat-{slot}.done" for slot in range(2)]
            while time.monotonic()<deadline:
                if authority.poll() is not None or any(p.poll() is not None for p in seats):
                    raise RuntimeError("Authority or graphical JVM exited before both seats completed")
                if all(p.is_file() for p in markers):
                    rows=[p.read_text(encoding="utf-8").split() for p in markers]
                    if all(len(row)==6 for row in rows):
                        break
                time.sleep(.1)
            else:
                raise RuntimeError("Two graphical clients did not finish")
            if args.private_vision_fixture and args.private_vision_fixture.endswith("hard"):
                if (rows[0][0]!=rows[1][0] or [row[3] for row in rows]!=["0","1"]
                        or int(rows[0][1])<0 or rows[0][2]!="-1" or rows[1][1]!="-1" or int(rows[1][2])<0):
                    raise RuntimeError("Hard graphical projections failed precise private hero coordinates")
            elif rows[0][:3]!=rows[1][:3] or [row[3] for row in rows]!=["0","1"]:
                raise RuntimeError("Rendered projections disagree about the room or hero cells")
            (root/"stop").touch()
            for p in seats:
                if p.wait(timeout=15)!=0:
                    raise RuntimeError("Graphical JVM failed on shutdown")
            if args.journey:
                previous_damage=0
                for depth in range(2,args.journey_depth+1):
                    name="arrival" if depth==args.journey_depth else f"arrival-D{depth}"
                    arrivals=[(root/f"{name}-{slot}").read_text(encoding="utf-8") for slot in range(2)]
                    if arrivals[0]!=arrivals[1] or int(arrivals[0].split()[-1])<=previous_damage:
                        raise RuntimeError(f"No shared D{depth} arrival with new verified damage")
                    previous_damage=int(arrivals[0].split()[-1])
                print(f"PASS real graphical D1 through D{args.journey_depth}, original combat, actual stair votes, same hero/inventory and final floor arrival/movement; no authority fixtures; recall allowed={args.allow_recall}")
            elif args.mining_fixture:
                print("PASS two actual native GL viewers: physical mine quest menu, terrain or armored boss/Crystal Spire pointer, warning rendering, or reciprocal mine stair consent/cancel, controlled generated floor; no production branch admission")
            elif args.private_vision_fixture:
                print("PASS two actual GL clients: native mapped terrain and enemy sprites, recipient-specific item labels/menu, actual peer potion learning (closed diagnostic)")
            elif args.recall_fixture:
                print("PASS two actual portrait GL clients on controlled real D6: spectator camera, insufficient quote, physical gold pickup, paid native recall and unchanged original inventories")
            elif args.shop_theft_fixture:
                print("PASS two actual graphical clients on controlled native D6: risk warning/cancel and guaranteed theft, shared sold stock, private item and charge, no wallet debit")
            elif args.princess_fixture:
                print("PASS actual portrait GL native Princess ring inscription/owner-private subclass HUD on genuine D20 checkpoint")
            elif args.shadow_command_fixture:
                print("PASS two actual graphical Shadow Clone clients: native unknown map pointer, private unseen actor, original self recall (controlled preselected crown fixture, not release)")
            elif args.friar_fixture:
                print("PASS two actual portrait GL clients: owner-only Friar Reason, item selector, quickslot native ally heal and synchronized peer HP (explicit fixture)")
            elif args.alchemy_fixture:
                print("PASS both real portrait graphical "+("portable toolkit private/shared wallet split" if args.alchemy_fixture.startswith("toolkit") else "station alchemy")+", private recipe output, stale shared wallet confirmation (explicit fixture)")
            elif args.friendly_fire_fixture:
                print("PASS two actual GL clients: default-off menu, stale proposal dialog, mutual consent, native map-tap PvP hit, synchronized HP and unilateral disable (explicit fixture)")
            elif args.hawk_fixture:
                print("PASS two real graphical controlled-D1 Huntress clients: actual Crown menu, original native Spirit Hawk summon and hidden-map scout/own recall pointers, two rendered projections, zero-time command receipts")
            elif args.champion_fixture:
                print("PASS two real graphical D11 clients: original Champion Tag, bound key, genuine pointer event, actual two-weapon / empty slot swap without time or charge (explicit native mastery fixture)")
            elif args.greatshoper_fixture:
                print("PASS two real graphical D20 clients: actual NPC tap, agree/withdraw/renew, two consents, native GreatShoper and original curses, no premature reward")
            elif args.replica_appearance_fixture:
                print("PASS two actual GL clients: native observed hero class/tier atlas, original replica tint and authored Myriad overlay or native Twisted Mirror (controlled Tower fixture)")
            elif args.disarm_clue_fixture:
                print("PASS actual two-client GL private disarm clue after native pressure and fresh restore")
            elif args.war_escrow_fixture:
                print("PASS two actual GL viewers: only original lender sees private return; full pack refusal, real bag drop, exact native owner claim (controlled Tower exit)")
            elif args.war_fixture:
                print("PASS two actual independent GL commanders: army target, private physical loans and return, native zero-time order (controlled native Tower fixture)")
            elif args.brawler_fixture:
                print("PASS both real portrait clients: native ring equip, bag stance, quickslot cancellation and original buff icon (explicit fixture)")
            elif args.buff_fixture:
                print("PASS two independent desktop GL windows: scoped native buff icon hit targets, private rows, same-icon details, no action or time spend (explicit fixture)")
            elif args.follow_fixture:
                print("PASS two independent desktop GL windows: "+("unreachable follow relinquished without native time or movement" if args.follow_fixture=="blocked" else "known-map native follow detour, explicit start and cancel, mutual follow rejected, stationary leader")+" (explicit fixture)")
            elif args.ankh_fixture:
                print("PASS two actual GL clients: owner-first paused offer, private original keeper selection, no-time confirmation and owner-only resurrection (controlled closed diagnostic)")
            elif args.rescue_fixture:
                print("PASS two independent desktop GL windows: live native rescue HUD, "+("blocked reason and no time spent" if args.rescue_fixture.startswith("no-potion") else "actual one-potion revival and synchronized receipt")+" (explicit fixture)")
            else:
                print("PASS two independent desktop GL windows: shared D1, map taps, private inventories, food recovery, partner movement, personal hold/release, reconnect, actual inventory drop and teammate pickup, RTT, real rendered sprites")
            print("Scope: controlled native generated mine fixture, not a complete branch, release gate or Android acceptance." if args.mining_fixture else "Scope: controlled Crown fixture with preselected closed ability; no natural D20 or production crown selection." if args.shadow_command_fixture else "Scope: genuine controlled native Tower War diagnostic, not full human or Android acceptance." if args.war_fixture or args.war_escrow_fixture or args.replica_appearance_fixture else f"Scope: scripted D1 to D{args.journey_depth} journey, not a full playthrough." if args.journey else "Scope: scripted actual return D20 consent fixture, not the whole optional encounter or human/Android acceptance." if args.greatshoper_fixture else "Scope: scripted real D20 checkpoint graphical smoke, not complete human or Android acceptance." if args.princess_fixture else "Scope: controlled real D1 with physical Crown unlock, not natural D20 progress or complete human/Android acceptance." if args.hawk_fixture else "Scope: scripted real D11 mastery fixture, not complete human or Android acceptance." if args.champion_fixture else "Scope: scripted first-floor graphical smoke, not complete human or Android acceptance.")
        except BaseException:
            for log in logs:
                if log.exists():
                    print(f"--- {log.name} ---")
                    contents=log.read_text(encoding="utf-8",errors="replace")
                    for token in tokens:
                        contents=contents.replace(token,"[ephemeral token redacted]")
                    print(contents[-16000:])
            raise
        finally:
            for p in seats:stop(p)
            stop(authority)
            for handle in handles:handle.close()
            if args.screenshots:
                # Only explicitly captured game frames, never profiles, tokens or logs.
                for image in root.glob("game-*.png"):
                    shutil.copyfile(image,args.screenshots/image.name)

if __name__=="__main__":
    main()
