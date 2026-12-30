# Java 原版联机权威服务端：独立运行（开发检查点）

本包只包含原版 Java 权威服务端运行所需文件。不是经过完整双人通关验收的正式发布包。请勿启动公网服务或接触 VPS，直到对应提交完成《FINAL_DELIVERY_CONTRACT.md》所有验收并取得用户的部署授权。

## 不需要 Gradle 的本机运行

解压后，在解压目录运行，Java 17；先在该进程的私有环境中配置两个不同的随机 64 位小写十六进制令牌：`TPD_NATIVE_SLOT0_TOKEN`、`TPD_NATIVE_SLOT1_TOKEN`。不要把令牌写入命令行、仓库或构建日志。

```bash
java -cp 'lib/*' com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer assets ./room 27182 123456789 WARRIOR MAGE
```

PowerShell 使用 `"lib/*"`。房间目录不能与 assets 互相嵌套，需独立可写；不要使用原版存档目录。续局必须使用同样的种子和职业。默认为 `127.0.0.1`，而非互联网接口。

创建新房间可在命令末尾追加 `HARDCORE`（各自视野、探索及物品鉴定信息）或 `NORMAL`（共享视野、探索及物品鉴定信息，默认）。模式一经创建即写入权威存档，不能切换。续局时省略该参数会保留已有模式；显式传入与存档不符的模式会在监听前拒绝启动。要体验另一种模式，请使用全新的独立房间目录，不要覆盖原存档。已打包的一键启动器在首次交互创建房间时询问模式，也支持 `--hardcore` / `--normal`；非交互新房间仍默认普通。

## TLS 部署参数（仅在最终验收之后）

- `TPD_NATIVE_BIND`：监听地址，默认 `127.0.0.1`。明确设置成非回环地址时必须同时配置 TLS，否则拒绝启动。
- `TPD_NATIVE_TLS_KEYSTORE`：独立的 PKCS#12 文件路径，包含唯一私钥、有效 X.509 证书。不能公开私钥。
- `TPD_NATIVE_TLS_PASSWORD`：PKCS#12 密码，通过专用进程的受限秘密环境/服务配置提供，不写入启动命令、构建制品或日志。
- `TPD_NATIVE_SLOT0_TOKEN` 和 `TPD_NATIVE_SLOT1_TOKEN`：两个随机凭证，分别分发。部署端须独立核验并提供证书的 SHA-256 指纹，客户端不自动学习/接受未知指纹。
- TLS 客户端与服务端均仅允许 TLS 1.2 或 1.3。没有证书指纹的公开地址使用系统 CA 和主机名验证；游戏的公网输入界面要求手工填写经过核验的指纹。本机 TLS 测试也可填写指纹。

不使用旧 Python 试炼服务的 systemd 单元。未来专用 Java 单元必须有非 root 用户、独立服务目录、证书权限、内存/CPU 限制、端口冲突检查和回滚；禁止替换现有游戏或自动交易程序。当前仅实现传输与本地独立运行入口，没有部署任何线上服务。

## 校验

用构建 Agent 运行 `:core:runCoopNativeTlsSmoke`，其在本机生成临时证书并测试两个真实 TCP/TLS 客户端的游戏同步、拒绝错误指纹/明文/错误令牌，身份隔离、移动、消费、断线暂停和重连。不是两个图形客户端的完整验收。

## 专用 systemd 服务模板（最终验收并由用户另行授权后才使用）

本模板不是已部署的服务；开发阶段一律不连接 VPS。先根据现有工作负载实测确定 Java 堆及 cgroup 限制；下面数值是上限候选，不保证适合用户 VPS。若余量不足，必须停下商议，不占用现有两项工作的预算。需要 Java 17，不允许为了本项目全局升级系统或其他软件。

```ini
[Unit]
Description=TPD Native Cooperative Authority
After=network.target
StartLimitIntervalSec=120
StartLimitBurst=3

[Service]
Type=simple
User=tpd-coop-native
Group=tpd-coop-native
WorkingDirectory=/opt/tpd-coop-native/current
EnvironmentFile=/etc/tpd-coop-native/room.env
ExecStart=/usr/bin/java -Xms128m -Xmx384m -cp lib/* com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer assets /var/lib/tpd-coop-native/room 27182 ${TPD_NATIVE_SEED} ${TPD_NATIVE_CLASS0} ${TPD_NATIVE_CLASS1}
StateDirectory=tpd-coop-native
StateDirectoryMode=0700
UMask=0077
NoNewPrivileges=yes
ProtectSystem=strict
ProtectHome=yes
PrivateTmp=yes
ProtectKernelTunables=yes
ProtectKernelModules=yes
ProtectControlGroups=yes
RestrictSUIDSGID=yes
RestrictAddressFamilies=AF_UNIX AF_INET AF_INET6
MemoryMax=640M
CPUQuota=100%
TasksMax=128
Nice=10
TimeoutStopSec=30
Restart=on-failure
RestartSec=5

[Install]
WantedBy=multi-user.target
```

专用 root 拥有、服务用户只读的 /opt/tpd-coop-native/releases/COMMIT_SHA 保存每个版本，current 是指向其中一个版本的原子链接。/var/lib/tpd-coop-native/room 由专用服务用户独占；禁止和资产、单机或其他应用目录混用。/etc/tpd-coop-native/room.env 必须 root:root 0600（由 systemd 读取），私钥库只能 root 与专用服务用户读取。环境文件需要 TPD_NATIVE_SEED、TPD_NATIVE_CLASS0、TPD_NATIVE_CLASS1、TPD_NATIVE_BIND、TPD_NATIVE_TLS_KEYSTORE、TPD_NATIVE_TLS_PASSWORD、两个独立席位 token；实际密码和地址由部署 agent 私下取得，绝不放入 Git 或公开包。

首次安装前先核对专用用户、目录、单元名均未被其他用途占用，内部 TCP 27182 空闲，外部 NAT TCP 映射和服务商安全策略与用户私有配置一致。本项目不需要 UDP、数据库、容器、系统反向代理或修改全局 SSH/防火墙。不得清理已有端口、终止任何其他进程、读取交易秘密或重启机器。若服务端绑定非回环必须启用 TLS。证书 SHA-256 指纹从受信任的管理渠道取得，绝不关闭证书校验。

升级仅在两个玩家退出房间后停止本专用 unit，备份完整房间目录（含原子存档及备份文件）、当前版本链接、独立配置和证书到专用权限目录；先验证新制品 SHA-256、磁盘余量与权限，再原子切换 current，启动相同房间和同样的 seed/职业/已存模式。若新版本不能启动或健康检查失败，停止本 unit、恢复旧链接及升级前存档快照（保留失败后的副本供审计），再启动旧版本。绝不覆盖原有工作负载；不得把生产房间用于破坏性探针。实际公网验收必须用独立外网客户端，通过真实 TLS 指纹连接两席并检查同步，不允许用 VPS 自身 NAT 回环假装公网成功。
