#!/usr/bin/env python3
"""Interactive server-only helper: never ask for a password and never build an APK."""
from pathlib import Path
import json
import os
import secrets
import subprocess
import sys
from datetime import datetime,timezone
import guard
ROOT=Path(__file__).resolve().parent
def yes(prompt):
    return input(prompt+" [yes/no]：").strip().lower()=="yes"
def write_private(path,value):
    fd=os.open(path,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600)
    with os.fdopen(fd,"w",encoding="utf-8") as f:json.dump(value,f,ensure_ascii=False,indent=2);f.write("\n")
def main():
    guard.verify_payload(ROOT.parent/"payload")
    print("本工具只负责服务器。请先确认用户已有 SSH 登录权限（使用现有密钥或 SSH agent）。不要在这里输入任何账号密码。")
    print("云端两台 Android 模拟器 TLS 联机通过；真实手机公网与全部机制正式发布仍未确认。")
    print("如 NAT 还未确认、端口冲突、资源不足或要影响已有服务，请停止。")
    target=input("已验证 SSH alias 或 用户名@VPS地址：").strip()
    sshport=int(input("SSH 公网端口：").strip())
    host=input("游戏公网 IP/域名（按服务商实际配置）：").strip()
    gameport=int(input("映射到 VPS 内部 TCP 27182 的公网端口：").strip())
    print("房间职业支持 WARRIOR MAGE ROGUE HUNTRESS DUELIST CLERIC，可回车选择默认。")
    hero0=input("玩家1职业 [WARRIOR]：").strip().upper() or "WARRIOR"
    hero1=input("玩家2职业 [MAGE]：").strip().upper() or "MAGE"
    if not yes("已核实 SSH 主机指纹、TCP NAT 映射，且仅使用独立服务不会侵占已有服务？"):
        raise SystemExit("STOP: 请先核实")
    private_parent=Path(input("包和 Git 之外、仅本人可访问的既有私有空闲目录（完整路径）：").strip()).expanduser().resolve()
    if not private_parent.is_dir() or private_parent.is_relative_to(ROOT.parent) or any((p/".git").exists() for p in (private_parent,*private_parent.parents)):
        raise SystemExit("STOP: 使用已有受限私有目录，不在项目或 Git 中")
    if os.name!="nt" and private_parent.stat().st_mode&0o077:
        raise SystemExit("STOP: 私有目录权限必须为 0700")
    if os.name=="nt" and not yes("已用 Windows ACL 确认目录仅本人及必要系统账户可读取？"):
        raise SystemExit("STOP: 确认 ACL")
    if not yes("VPS 所有者明确同意仅为两位玩家部署独立私人联机测试房间（非正式生产发布）？"):
        raise SystemExit("STOP: 未获批准")
    who=input("授权确认人（只填本地私有记录）：").strip()
    if not who:raise SystemExit("STOP: 记录批准人")
    workspace=private_parent/("tpd-room-"+datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ"))
    workspace.mkdir(mode=0o700)
    cfg=dict(sshTarget=target,sshPort=sshport,gameHost=host,gameExternalPort=gameport,
             gameInternalPort=27182,seed=secrets.randbits(63),hero0=hero0,hero1=hero1,
             natConfirmed=True,existingServicesProtected=True,publicHostKeyVerified=True,privateStorageConfirmed=True)
    gate=guard.template()
    gate.update(ownerPrivateRoomApproved=True,approvedBy=who)
    config=workspace/"config.json";approval=workspace/"approval.json";output=workspace/"player-invites"
    write_private(config,cfg);write_private(approval,gate)
    return subprocess.call([sys.executable,"-B",str(ROOT/"agent-deploy.py"),"--confirmed-private-room",
        "--private-config",str(config),"--acceptance",str(approval),"--private-output",str(output)])
if __name__=="__main__":
    try:sys.exit(main())
    except (OSError,ValueError,EOFError,KeyboardInterrupt):
        print("STOP: 信息不完整或操作未完成，未生成成功声明。请检查专用服务，不得影响其它服务。",file=sys.stderr)
        sys.exit(1)
