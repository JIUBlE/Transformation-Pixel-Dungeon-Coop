#!/usr/bin/env python3
"""Test two real desktop projection windows against a packaged local authority.

Run under a real display or xvfb-run. This verifies D1 only and never contacts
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
    mode.add_argument("--war-escrow-fixture",choices=["seat0","seat1"],help="Test real post-Tower private escrow menus on the ordinary next native floor")
    mode.add_argument("--war-fixture",action="store_true",help="Test actual original War command/owner-private weapon dialogues; branch admission remains closed")
    mode.add_argument("--vision-mode-fixture",choices=["normal0","normal1","hardcore0","hardcore1"],help="Two real GL seats: default shared map/sight vs opt-in hardcore, personal targeting and terrain memory")
    mode.add_argument("--wondrous-weapon-fizzle-fixture",choices=["seat0","seat1"],help="Actual physical Wondrous attack and owner-private native HUD notice in two live GL clients")
    mode.add_argument("--wondrous-return-fixture",choices=["accept0", "accept1", "peer-decline0", "peer-decline1", "owner-decline0", "owner-decline1"],help="Native role-specific consensual return in two actual GL clients")
    mode.add_argument("--wondrous-disguise-fixture",choices=["seat0","seat1"],help="Native Wondrous appearance on two actual GL clients")
    mode.add_argument("--shadow-command-fixture",choices=["seat0","seat1"],help="Native Shadow Clone private unknown map commands in two actual GL clients")
    mode.add_argument("--base-clone-crown-fixture",choices=["normal0","normal1","hardcore0","hardcore1"],help="Controlled actual production D20 Crown menu, unselected Rogue base Shadow Clone summon and visible map command in two real GL clients")
    mode.add_argument("--unblessed-fixture",choices=["seat0","seat1"],help="Two actual production lostpack GUI seats and owner-only marker")
    mode.add_argument("--ankh-fixture",choices=["seat0","seat1"],help="Two actual GL clients: native Ankh cancellation, personal blessing and shared Health well pickup")
    mode.add_argument("--brawler-fixture",action="store_true",help="Equip and toggle original Force rings on both real graphical clients")
    mode.add_argument("--buff-fixture",action="store_true",help="Inspect explicitly attached native buffs on two real D1 clients")
    mode.add_argument("--follow-fixture",nargs="?",const="detour",choices=["detour","blocked"],help="Test explicit follow around a disclosed wall or refusal of an unknown path on two real D1 clients")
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
    if args.unblessed_fixture:
        command=[sys.executable,str(ROOT/"scripts"/"coop_unblessed_graphical_smoke.py"),
                 "--server",str(args.server),"--classpath",str(args.classpath),"--seat",args.unblessed_fixture[-1]]
        if args.screenshots:
            command+=["--screenshots",str(args.screenshots)]
        subprocess.run(command,cwd=ROOT,check=True)
        return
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
    if args.friar_fixture or args.princess_fixture or args.champion_fixture=="seat1" or args.hawk_fixture=="seat1" or args.shadow_command_fixture=="seat1" or (args.base_clone_crown_fixture and args.base_clone_crown_fixture.endswith("1")):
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
        authority=None;seats=[];handles=[];logs=[]
        try:
            def launch(command,cwd,child_env,name):
                log=root/(name+".log")
                handle=log.open("wb");handles.append(handle);logs.append(log)
                return subprocess.Popen(command,cwd=cwd,env=child_env,stdout=handle,stderr=subprocess.STDOUT)
            fixture_class=("CoopGraphicalBrawlerSmoke$BaseCloneCrownGraphicalSmoke" if args.base_clone_crown_fixture else "CoopGraphicalBrawlerSmoke$VisionModeGraphicalSmoke" if args.vision_mode_fixture else "CoopGraphicalWondrousWeaponFizzleSmoke" if args.wondrous_weapon_fizzle_fixture else "CoopGraphicalWondrousReturnSmoke" if args.wondrous_return_fixture else "CoopGraphicalWondrousDisguiseSmoke" if args.wondrous_disguise_fixture else "CoopGraphicalAnkhSmoke" if args.ankh_fixture else "CoopGraphicalBrawlerSmoke$ShadowCloneCommandGraphicalSmoke" if args.shadow_command_fixture else "CoopGraphicalBrawlerSmoke$WarEscrowGraphicalSmoke" if args.war_escrow_fixture else "CoopGraphicalBrawlerSmoke$WarGraphicalSmoke" if args.war_fixture else "CoopGraphicalBrawlerSmoke$SpiritHawkGraphicalSmoke" if args.hawk_fixture else "CoopGraphicalBrawlerSmoke$ChampionGraphicalSmoke" if args.champion_fixture else "CoopGraphicalBuffSmoke$PrincessGraphicalSmoke" if args.princess_fixture else "CoopGraphicalBuffSmoke$FriarGraphicalSmoke" if args.friar_fixture else "CoopGraphicalBrawlerSmoke$AlchemyGraphicalSmoke" if args.alchemy_fixture else "CoopGraphicalBrawlerSmoke$FriendlyFireGraphicalSmoke" if args.friendly_fire_fixture else "CoopGraphicalBrawlerSmoke$EyeGraphicalSmoke" if args.eye_fixture else "CoopGraphicalBrawlerSmoke" if args.brawler_fixture else "CoopGraphicalBuffSmoke" if args.buff_fixture else "CoopGraphicalRescueSmoke" if args.rescue_fixture else "CoopGraphicalFollowSmoke" if args.follow_fixture else None)
            fixture_args=([args.base_clone_crown_fixture[-1],"true" if args.base_clone_crown_fixture.startswith("hardcore") else "false"] if args.base_clone_crown_fixture else [args.vision_mode_fixture[-1],"true" if args.vision_mode_fixture.startswith("hardcore") else "false"] if args.vision_mode_fixture else [args.wondrous_weapon_fizzle_fixture[-1]] if args.wondrous_weapon_fizzle_fixture else [args.wondrous_return_fixture[-1],args.wondrous_return_fixture[:-1]] if args.wondrous_return_fixture else [args.wondrous_disguise_fixture[-1]] if args.wondrous_disguise_fixture else [args.ankh_fixture[-1]] if args.ankh_fixture else [args.shadow_command_fixture[-1]] if args.shadow_command_fixture else [args.war_escrow_fixture[-1]] if args.war_escrow_fixture else [args.hawk_fixture[-1]] if args.hawk_fixture else [args.champion_fixture[-1]] if args.champion_fixture else [args.princess_fixture[-1]] if args.princess_fixture else [args.friar_fixture[-1]] if args.friar_fixture else [args.alchemy_fixture[-1],"portable" if args.alchemy_fixture.startswith("toolkit") else "station"] if args.alchemy_fixture else [args.friendly_fire_fixture[-1]] if args.friendly_fire_fixture else [args.rescue_fixture[-1],"no-potion" if args.rescue_fixture.startswith("no-potion") else "rescue"] if args.rescue_fixture else [args.follow_fixture] if args.follow_fixture else [])
            authority_command=([java,"-cp",classpath,"com.shatteredpixel.shatteredpixeldungeon.desktop."+fixture_class,"authority",str(root/"room")]+fixture_args
                if fixture_class else [java]+(["-Dtpd.coop.traceDamage=true"] if args.journey else [])+["-cp","lib/*","com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer",
                "assets","room","0",str(args.seed),"WARRIOR","MAGE"])
            authority=launch(authority_command,ROOT if fixture_class else runtime,
                dict(env,TPD_NATIVE_SLOT0_TOKEN=tokens[0],TPD_NATIVE_SLOT1_TOKEN=tokens[1]),"authority")
            deadline=time.monotonic()+(120 if args.base_clone_crown_fixture else 45)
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
            for slot in range(2):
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
            if rows[0][:3]!=rows[1][:3] or [row[3] for row in rows]!=["0","1"]:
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
            elif args.recall_fixture:
                print("PASS two actual portrait GL clients on controlled real D6: spectator camera, insufficient quote, physical gold pickup, paid native recall and unchanged original inventories")
            elif args.shop_theft_fixture:
                print("PASS two actual graphical clients on controlled native D6: risk warning/cancel and guaranteed theft, shared sold stock, private item and charge, no wallet debit")
            elif args.princess_fixture:
                print("PASS actual portrait GL native Princess ring inscription/owner-private subclass HUD on genuine D20 checkpoint")
            elif args.vision_mode_fixture:
                print("PASS two actual GL clients: "+args.vision_mode_fixture+", real scout map pointers, effective enemy sprite visibility, remote-only target refusal and retreat terrain memory")
            elif args.wondrous_weapon_fizzle_fixture:
                print("PASS two actual native GL clients: real physical Wondrous map pointer attack, shared normal hit and preserved potion, only controlling seat renders native cancellation notice (controlled D1 fixture)")
            elif args.wondrous_return_fixture:
                print("PASS two actual native GL clients: genuine D3 Crown return offer, authorized modal choices and later/reopen, exact decision and shared floor receipt (controlled native fixture)")
            elif args.base_clone_crown_fixture:
                arrivals=[(root/f"base-clone-crown-arrived-{slot}").read_text(encoding="utf-8") for slot in range(2)]
                if arrivals[0]!=arrivals[1] or len(arrivals[0].split())!=2:
                    raise RuntimeError("Native base clone command arrival differs between actual clients")
                owner=args.base_clone_crown_fixture[-1]
                prefix=f"game-D20-base-clone-{args.base_clone_crown_fixture}"
                suffixes=("initial-seat-0","initial-seat-1",f"choices-seat-{owner}",
                          f"confirm-seat-{owner}",f"summon-menu-seat-{owner}",
                          "summoned-seat-0","summoned-seat-1",f"command-aim-seat-{owner}",
                          "arrived-seat-0","arrived-seat-1")
                for suffix in suffixes:
                    capture=root/f"{prefix}-{suffix}.png"
                    if not capture.is_file() or capture.stat().st_size<=8:
                        raise RuntimeError("Missing actual D20 Crown rendered stage: "+suffix)
                    with capture.open("rb") as image:
                        if image.read(8)!=b"\x89PNG\r\n\x1a\n":
                            raise RuntimeError("Invalid actual D20 Crown PNG stage: "+suffix)
                print("PASS actual production D20 Crown awakening, native base Shadow Clone summon and real graphical target command: "+args.base_clone_crown_fixture)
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
            elif args.war_escrow_fixture:
                print("PASS two actual GL viewers: only original lender sees private return; full pack refusal, real bag drop, exact native owner claim (controlled Tower exit)")
            elif args.war_fixture:
                print("PASS two actual independent GL commanders: army target, private physical loans and return, native zero-time order (controlled native Tower fixture)")
            elif args.ankh_fixture:
                print("PASS two actual native GL clients: personal Ankh confirmation/cancellation, real well pointer, and shared physical blessed item custody (controlled D1 fixture)")
            elif args.brawler_fixture:
                print("PASS both real portrait clients: native ring equip, bag stance, quickslot cancellation and original buff icon (explicit fixture)")
            elif args.buff_fixture:
                print("PASS two independent desktop GL windows: scoped native buff icon hit targets, private rows, same-icon details, no action or time spend (explicit fixture)")
            elif args.follow_fixture:
                print("PASS two independent desktop GL windows: "+("unreachable follow relinquished without native time or movement" if args.follow_fixture=="blocked" else "known-map native follow detour, explicit start and cancel, mutual follow rejected, stationary leader")+" (explicit fixture)")
            elif args.rescue_fixture:
                print("PASS two independent desktop GL windows: live native rescue HUD, "+("blocked reason and no time spent" if args.rescue_fixture.startswith("no-potion") else "actual one-potion revival and synchronized receipt")+" (explicit fixture)")
            else:
                print("PASS two independent desktop GL windows: shared D1, map taps, private inventories, food recovery, partner movement, personal hold/release, reconnect, actual inventory drop and teammate pickup, RTT, real rendered sprites")
            print("Scope: controlled native D20 boss/Crown fixture, actual production choice and two desktop GL clients; not natural D20 playthrough or Android acceptance." if args.base_clone_crown_fixture else "Scope: controlled native D1 scout and stationary observer, desktop GL; not full playthrough or Android acceptance." if args.vision_mode_fixture else "Scope: controlled D1 ordinary physical attack and private rendered notice; not a natural full playthrough or Android acceptance." if args.wondrous_weapon_fizzle_fixture else "Scope: genuine controlled D3 Crown cast and earlier-floor consent UI; not a natural full playthrough or Android acceptance." if args.wondrous_return_fixture else "Scope: controlled Crown fixture with preselected closed ability; no natural D20 or production crown selection." if args.shadow_command_fixture else "Scope: genuine controlled native Tower War diagnostic, not full human or Android acceptance." if args.war_fixture or args.war_escrow_fixture else f"Scope: scripted D1 to D{args.journey_depth} journey, not a full playthrough." if args.journey else "Scope: scripted real D20 checkpoint graphical smoke, not complete human or Android acceptance." if args.princess_fixture else "Scope: controlled real D1 with physical Crown unlock, not natural D20 progress or complete human/Android acceptance." if args.hawk_fixture else "Scope: scripted real D11 mastery fixture, not complete human or Android acceptance." if args.champion_fixture else "Scope: scripted first-floor graphical smoke, not complete human or Android acceptance.")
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
