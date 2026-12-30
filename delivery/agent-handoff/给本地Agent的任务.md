# 最高优先级：交付真正可玩的双人异地联机 APK

用户授权在其 VPS 上部署本 MOD，前提是完整验收通过且不影响原本游戏服务器、自动交易服务与数据。你是本地执行 Agent，可以使用用户已授权的 SSH 管理方式。不要把临时测试当成正式上线，不要要求用户自己执行多条命令。

## 1. 先核对交接包

- 仓库：https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop
- 已验收候选固定提交：`d254ce301cb954ebe6083864c5359101e5e5fc5c`，协议 91。禁止直接从移动分支猜测版本。
- `payload/TPD-coop-local.apk` 是之前真正通过两台 Android API 33 模拟器验收的 APK，`payload/TPD-coop-native-server.zip` 是精确匹配的 Java 服务端，`payload/source.zip` 是该提交完整跟踪源码。
- 两个设备实际完成 382/356 → 357/332 的真实原生地图移动；凭证是 `payload/PAIR-PASS.json`，两张真实截图也在 payload 中。该凭证明确 **releaseReady=false、deploymentAllowed=false**，不能改它。
- 执行 `python deploy/agent-deploy.py --verify-only` 和 `python deploy/selftest.py`。失败即停止。如果 Python 命令在 Windows 为 py，使用 py -3。
- 本包独立服务端 TLS 回环双席位测试已通过，可再次运行 `python deploy/agent-deploy.py --local-tls-probe`（需要 Java/keytool，建议 JDK 17）；这只是本地真实 TCP 客户端验证，不冒充 Android 或公网。
- 不安装、不运行历史 Python 试炼服务，不使用 archive 中旧版 shell bootstrap。

## 2. 剩余验收，Agent 自动执行

详细门槛以 `deploy/ACCEPTANCE_MATRIX.md`、`deploy/FINAL_DELIVERY_CONTRACT.md` 和源码 docs/coop 的最新记录为准。

1. 在独立临时工作副本检出上述固定提交：`git clone --no-checkout https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop.git tpd-coop`，`git switch --detach d254ce301cb954ebe6083864c5359101e5e5fc5c`。若无法联网，可用随附源码 ZIP 阅读和恢复；自动源码校验/构建脚本需要真实固定 Git 提交，不伪造 Git 历史。核对原版 AGENTS.md，保留 UTF-8 中文。 
2. 准备 JDK 17、Python 3.10+、SDK 33、Gradle wrapper、可用 ADB/图形环境。只在本机独立环境补齐工具；不得在 VPS 全局安装或升级软件。
3. 在固定提交运行 `python scripts/coop_build_verify.py --commit d254ce301cb954ebe6083864c5359101e5e5fc5c --graphics`。对照源码 `.github/workflows/coop-draft-verification.yml` 的全量回归及矩阵，补跑遗漏的职业、武器投掷、神器（圣杯、披风、沙漏、号角、锁链、护符、眼睛、臂章及商店等）、特殊职业、Boss、完整主线辅助功能旅程和经济/单机回归。必须跑原版强制 UTF-8 编码与 JUnit；遇到超时把测试矩阵拆组，不能跳过。自然无辅助通关按原矩阵是额外压力测试，允许隔离夹具覆盖真实引擎结算，不得把夹具权限放进生产。
4. **用随附精确 APK 与随附服务端进行双安卓 TLS 实际验收**：在本机准备两个独立 Android 模拟器/设备（若有实体机，验证真实手机安装/兼容及功能，未通过或未测的实体机验收不得写通过）。运行 `python deploy/local-android-room.py --private-output [独立私有空目录]`，默认模拟器地址 10.0.2.2，实际 TLS，随机临时端口，生成两个一次性邀请码；在两台模拟器安装随附 APK，主菜单“双人联机→原版地牢联机→读取剪贴板邀请码”分别读取自己的码并确认。实际点击移动、战斗、队友 HUD、等待/疾速/多回合、救援、断开重连与继续行动；记录截图/录像及复现，不需真实 VPS 或生产凭证。真实局域网设备使用核实过的本机私有地址 `--bind 192.168.x.x --host 192.168.x.x`（仅私网，不修改全局防火墙），或 USB ADB reverse 加 TLS；只测试隔离 APK，不清除用户原版存档。旧 CI 调试签名和本机调试签名可能不同，切勿用新签名的 instrumentation APK 假装测试了随附 APK；必要时以真实 UI 操作验收。退出临时房间销毁临时资料。
5. 如果此固定提交有真实发布阻塞，创建独立修复分支，保留用户已有 Git 工作；重跑测试，构建匹配的新 APK/服务端，记录新的精确 SHA、协议与制品哈希。**本交接部署工具只允许上述固定制品。发生代码/二进制变化时，按真实新候选更新 guard.py 的固定常量、对应的候选证据校验规则、远端安装脚本 SHA、回滚脚本版本，重新审查并测试所有脚本后，再使用新版本。不能拿新构建替换文件却沿用旧验收，也不能为了通过校验乱改标志。**
6. 只有全部正式验收项真实完成，才复制 `deploy/acceptance-template.json` 到本地私有目录，逐项记录实际证据（文件名、SHA256；证据需与报告处于同一私有目录）并人工/Agent 审查内容。把真实审查结果、reviewedBy 及用户本次明确授权记录进去。仅完成构建、两个 TCP 客户端、安卓模拟器本地移动等部分验收不得将 releaseReady/deploymentAllowed 写为 true。证据哈希校验不代替人工内容核查。运行 `python deploy/agent-deploy.py --check-acceptance [私有验收文件]`，没有完整证据则停止。原候选 PAIR-PASS 永远保留 false，不篡改。

## 3. 隔离 VPS 部署（仅在上一步真实通过后）

1. 利用用户本机既有 SSH 配置或 Agent 授权登录。核对主机指纹；不要索取明文密码到聊天、把私钥复制进包、禁用 StrictHostKeyChecking 或安装第三方远程管理 Agent。若需密码，用户在自己的 SSH 客户端安全输入。自动脚本用严格 SSH 主机校验、BatchMode，要求已有密钥/授权 SSH agent，以及 root 或已有非交互 sudo 权限；若只有密码登录，使用既有经过授权的交互会话，按脚本同样步骤执行，不新增 sudoers/SSH 密钥。
2. 私下核实真实公网地址、TCP 外部端口→内部 27182 的 NAT；必须从现有配置/服务商控制台核实。不要默认启用 NAT、防火墙或改动已有规则。若冲突/缺少端口映射，停下来询问，不碰已占用端口。用户可选择首次房间职业、seed；默认战士/法师、固定测试 seed 需改为用户想要的房间 seed（随机产生一次后保存），本版房间由服务端参数确定。
3. 先执行 `deploy/tpd-coop-native-preflight.sh`（只读检查）核实空闲 TCP 27182、专用 account/目录/unit、JDK 17、资源余量。只新建服务 tpd-coop-native，专用账户、目录与 TLS 密钥。最低 1152 MiB MemAvailable、1 GiB 剩余磁盘、连续低 load；不足立即停。CPUQuota=50%、MemoryHigh=512M、MemoryMax=640M、低优先级。Java 17/keytool、systemd 等缺失则停止，不全局更新。不保证资源限制对所有业务零干扰，必要时请用户安排维护时段或另开 VPS。 
4. 私有配置：把 `deploy/private-config-template.json` 复制到 **包与 Git 目录之外** 的新受限目录，填写 SSH alias、核实的外部游戏域名/IP与端口、seed、职业，核实确认项。Windows 先用系统 ACL 确保只有用户及必要系统账号可读；Linux 目录 0700，文件 0600。配置、验收证据与输出都在候选外。
5. 用户授权与正式验收都真实满足后，以本地授权 Agent 执行：
   ```bash
   python deploy/agent-deploy.py --confirmed-deploy --private-config PRIVATE_CONFIG_JSON --acceptance REAL_ACCEPTANCE_JSON --private-output NEW_PRIVATE_OUTPUT_DIR
   ```
   该入口核对 SHA/证据/授权 → SSH 只读检查 → 上传到专用临时目录 → 幂等冲突拒绝的首次安装 → 创建专用 root-owned 发行目录、非 root service、单独房间、TLS → **从本地工作站真实公网双 TCP/TLS 指纹握手，两个席位认证及同房间投影** → 生成两个私有玩家 ZIP → 仅 enable 本 MOD 服务。已有任何专用路径即停止；不支持覆盖旧部署。外网可达性不能用 VPS 自身连接伪装。失败只停止/禁用本 MOD 并保留数据，若状态不确定则仅核查专用 unit。
6. systemd 管理器需 daemon-reload 识别新 unit；它不重启其它应用。不得 stop/restart/kill 其他服务，不修改代理、交易程序、数据库、全局 SSH、防火墙，不清理系统文件。记录部署前后系统资源和仅用户授权查看的原服务健康状态，不读敏感配置/进程环境。加入开机启动之前要求真实外网双席位握手通过。
7. 回滚：首次部署失败后，`deploy/rollback-vps.sh` 只在拥有本精确提交 marker 与专用 unit 时停止/禁用它，保留其房间及文件。升级需另行实际备份/原子切换，禁止拿首次安装脚本覆盖已有 MOD。证书到期或需要续期时须更新指纹与玩家码，不能绕过校验。

## 4. 实际交付用户

- 自动脚本会产生 `TPD-player-1.zip` 和 `TPD-player-2.zip`，每包是相同 APK、各自私有邀请码和中文安装说明，不含另一个玩家的令牌、SSH、服务端私钥。
- 仅从公网两 TCP 客户端验证不是最终真实手机玩法验收；用户和异地朋友分别实际安装、连接、走动、战斗、掉线重连，确认真实游戏可玩。失败立即修复或仅回滚专用服务；不要把测试结果改成成功。
- 提供真实验收日志/制品哈希、服务端状态与玩家包位置，绝不在公开报告中泄露地址、证书私钥、两人的 token 或已有服务详情。
- 最后给用户大白话：安装 APK、复制自己邀请码、进入双人联机、确认，两人进房开启游戏。保存各自邀请码用于日后重连。不要让用户手动配置 IP、NAT、服务器脚本或执行复杂命令，只有首次授权和必要的实际手机操作需要用户协助。
