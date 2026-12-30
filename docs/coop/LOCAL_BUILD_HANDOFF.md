# 双人联机 MOD：本地构建交接（开发检查点，不是最终成品）

## 交给本地构建 Agent

给它公开 fork 的固定提交（如下）及本说明，以及你本地 Android SDK/JDK、Gradle 缓存或允许访问依赖仓库的环境。**不需要 VPS 密码、不需要重新配置 NAT、不需要签名私钥。** 只构建 debug APK、桌面客户端和本地 Java authority，先做真实双客户端测试。当前不要部署公网服务。

上游原版仓库：`https://github.com/dongyusangyu/transformation-pixel-dungeon-master.git`，基线 `91a78b3`（上游 0.3.2fix1），原开发分支 `coop/development`，执行器离线后在独立 `coop/ci-economy` 恢复及继续开发。保留 GPL 代码和原版贴图。所有已同步的联机修改、测试及说明均在明确指定的固定公开提交中；不要误用旧分支。不要用旧版“试炼 v0.1”当成正式分支。

## 从公开仓库直接取出源码（推荐）

```powershell
git clone --no-checkout https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop.git tpd-coop
cd tpd-coop
git switch --detach <交付方指定的完整公开提交SHA>
git log -1 --oneline
git status --short
```

`master` 是未改动的原版，不是联机分支。公开分支按已经通过定向测试的检查点更新；开发检查点并不等于完整可玩的正式发布。以交付时明确指定的最终 commit SHA 为准，保留上一版本用于回滚。公开仓库不含 VPS 私有配置及凭据。

## 一键构建验收入口（推荐）

首次取得源码后，把交付方明确指定的完整 40 位公开提交 SHA 检出到独立干净工作副本；不要使用早期内部增量 bundle 或移动分支作为发布凭据。未提供正式发布 SHA 时，仅可使用开发检查点试构建。

JDK 17、Python 3.10+、Git、Android SDK 及 Gradle 依赖可访问后，在仓库根目录运行：

```powershell
git switch --detach <交付方指定的完整公开提交SHA>
python scripts/coop_build_verify.py --commit <同一个完整公开提交SHA> --graphics
```

脚本拒绝非固定提交、非干净工作区；执行强制编码校验、JUnit、原版核心救援/经济/战斗/角色/持久化场景、双 TCP/TLS 测试、Android debug、桌面 debug、独立 Java 服务端 ZIP 构建。独立 ZIP 还会解压至临时目录、启动回环随机端口、用两个客户端完成真实房间握手。输出在 `build/coop-handoff/<提交>-<时间>/`，包含原始日志、APK、JAR、Java 服务端 ZIP、SHA-256 与 `build-report.json`。

`--graphics` 可在本地有图形桌面的环境中额外打开两个真实联机窗口、执行两席友伤及原版炼金/便携工具图形回归与两个顺序独立的原版单机存档测试 JVM；Linux 无桌面时由本地 agent 提供 Xvfb，仍需 Android 实机与未覆盖的完整功能验收；自然无辅助压力测试不是发布硬门槛。只做无图形构建时可省略此选项。

脚本不会登录服务器，也不会从构建成功推断游戏完整可玩；报告固定标记 `releaseReady=false`、`deploymentAllowed=false`，等待人工真实双机、单机兼容及完整玩法验收。一旦有失败立即停止，不跳过检查。经确认的最终正式发布包仍应在完整验收后另外生成。若需要本地测试候选的无秘密离线交接包，在上述带 `--graphics` 的构建报告全部通过后执行：

```powershell
python scripts/coop_make_handoff.py --commit <同一完整公开提交SHA> --report <输出目录>/build-report.json
```

生成 `TPD-coop-CANDIDATE-<SHA前12位>.zip`，内含完整固定提交的跟踪源码 ZIP、Android debug APK、桌面 JAR、原生 Java 服务端 ZIP、中文交接/Agent 提示词、结构化验收报告和逐文件 SHA-256。源代码 ZIP 是离线可编译快照，不是 Git 历史；在线复现仍应取精确提交。无实机/全流程验收、未授权部署的报告不会被提升为正式发布。构建日志留在本机，不包含在候选包中；真实 VPS 信息和玩家凭证永不进入公开源码或候选包。

## 环境与实际构建

仓库 wrapper 为 Gradle 8.13，AGP 8.1.0，compileSdk 33，targetSdk 34，建议 JDK 17；保留仓库已有 Android SDK 配置。设置本机 JAVA_HOME 和 Android SDK（例如 local.properties 的 sdk.dir），不要提交 local.properties 或签名凭据。先在独立工作副本核对 `git status`：

```powershell
java -version
.\gradlew.bat --version
.\gradlew.bat :core:verifyMessageEncoding :core:test --tests '*MessageEncodingRegressionTest' --no-problems-report --console=plain
.\gradlew.bat :core:runCoopCoreSmoke :core:runCoopNativeTlsSmoke :core:runCoopLatencySmoke :core:runCoopNativeNetworkSmoke :core:runCoopNativeProjectionSmoke :core:runCoopRoomPersistenceSmoke :core:runCoopNativeRestartSmoke :core:runCoopWandSmoke :core:runCoopWandNetworkSmoke :core:runCoopWandAreaSmoke :core:runCoopWandSupportNetworkSmoke :core:runCoopWandFireNetworkSmoke :core:runCoopWandCursedNetworkSmoke :core:runCoopWandBlastNetworkSmoke :core:runCoopWandRegrowthNetworkSmoke :core:runCoopHuntressSmoke :core:runCoopHuntressNetworkSmoke :core:runCoopRogueSmoke :core:runCoopRogueNetworkSmoke :core:runCoopMissileSmoke :core:runCoopMissileNetworkSmoke :core:runCoopSpecialMissileNetworkSmoke :core:runCoopDuelistSmoke :core:runCoopDuelistNetworkSmoke :core:runCoopClericSmoke :core:runCoopClericNetworkSmoke :core:runCoopTenguSmoke :core:runCoopRogueBossSmoke :core:runCoopRogueBossNetworkSmoke :core:runCoopDM300Smoke :core:runCoopDM300NetworkSmoke :core:runCoopHuntressBossSmoke :core:runCoopHuntressBossNetworkSmoke --console=plain
.\gradlew.bat :android:assembleDebug :desktop:debugJar :core:coopNativeServerDist --console=plain
```

Linux/macOS 用 `./gradlew`（或 `bash ./gradlew`）替换 .bat。预期输出目录 `android/build/outputs/apk/debug/` 和 `desktop/build/libs/`，实际文件名以构建输出为准；Debug 包后缀 .indev，避免覆盖正式单机包。不得禁用编码任务、R8 或测试来伪造通过。不要直接从其他 APK 反编译拼装。

## 启动 Java 本地权威服务端

两个随机不同的 64 位小写十六进制 token 是席位凭证，不是 VPS 密码。使用 PowerShell 本机随机生成：

```powershell
function New-CoopToken {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    -join ($bytes | ForEach-Object { $_.ToString("x2") })
}
$env:TPD_NATIVE_SLOT0_TOKEN = New-CoopToken
$env:TPD_NATIVE_SLOT1_TOKEN = New-CoopToken
# 本机分别交给玩家1、玩家2；不要上传到仓库、发到日志或聊天公开区域。
.\gradlew.bat :core:runCoopNativeServer -PcoopPort=27182 -PcoopSeed=123456789 -PcoopHero0=WARRIOR -PcoopHero1=MAGE --console=plain
```

服务端仅监听 `127.0.0.1:27182`。当前支持基础战士、法师、女猎手、盗贼、决斗家和牧师（WARRIOR、MAGE、HUNTRESS、ROGUE、DUELIST、CLERIC；支持同职业）；一房间一 JVM。房间目录默认为 `core/build/coop-native-room`，不要误指向现有存档；正式 CLI 已启用独立原子检查点，同目录自动续档，必须使用相同种子和职业；要开新局请选择全新房间目录。完整原版状态仍须逐项持久化回归。两套客户端必须用不同 token。桌面端可以在两个独立进程运行 debug jar（或 `:desktop:debug`），优先用两个独立模拟器/设备测试，避免桌面程序共享设置目录。Android 模拟器/设备使用 ADB USB 反向转发，保持应用连接地址为 127.0.0.1：

```powershell
adb devices
adb -s <设备A序列号> reverse tcp:27182 tcp:27182
adb -s <设备B序列号> reverse tcp:27182 tcp:27182
```

分别安装 debug APK，主菜单打开“双人联机 → 原版地牢联机（开发版）”，输入 `127.0.0.1:27182`、席位、该席位 token。两人进入同一个服务端随机生成的首层，服务器等待两人连接后才推进存活玩家的 Actor。先不要连接 VPS。Java 服务端的可选强制 TLS 监听及证书指纹验证已有本机定向测试；公网部署仍属于后续，不能因 NAT 已配置就直接暴露本机端口。独立 ZIP 的运行方式见 [NATIVE_SERVER_RUNTIME.md](NATIVE_SERVER_RUNTIME.md)。

### 私人联机邀请码（可选，使用实际 TLS 房间）

新 APK 的“原版地牢联机 → 读取剪贴板邀请码”只在玩家主动点击时读取剪贴板，先验证邀请码与客户端协议版本、地址、端口、席位及必填 TLS SHA-256 指纹，然后显示地址/席位/指纹，请玩家确认。令牌不显示、不写入配置或日志、不在菜单自动连接；仍可手动连接。本机明文测试只能手动输入回环地址。邀请码是一项私人席位凭据，不能公开分享；不要把它打入 APK。

在真实房间已经通过本地或获授权的远端 TLS 双席验收后，部署 agent 在源码目录外的私有目录，给每名玩家分别创建一份 JSON（精确六个字段：protocol、host、port、seat、certificateFingerprint、seatToken；仅含该席位令牌）。protocol 必须是当前固定提交中的 CoopNativeProtocol.VERSION；seat 为 0 或 1；指纹和令牌均为小写 64 位十六进制。在 POSIX 上配置文件权限 0600、输出目录 0700。在 Windows 上先确保配置文件及目录 ACL 仅允许当前用户，再附加 --windows-private-acl-confirmed。不要在命令行传入令牌。

```bash
python scripts/coop_make_invite.py --private-config <本人私有JSON路径> --output <本人私有邀请码文本路径>
```

脚本仅离线生成单席位文本、不打印邀请码、不覆盖文件、不连接 VPS。两份文本应分别私发对应玩家；玩家复制本人文件完整一行后，在游戏内读取并确认。TLS 指纹需与可信部署记录独立核对。清空使用后的系统剪贴板（由玩家自行决定），不要上传邀请码或 JSON。这不是发布或部署授权。

## 构建 Agent 应回传

- Git 提交、JDK/SDK/Gradle 版本、完整构建与原生回归日志、debug APK 和 SHA-256。
- 两个实际窗口/设备的同层画面及操作录像；单机正常启动/进入存档且不受联机影响的记录。
- 验证双方不同角色、地图、移动、等待长按松手、探索寻路、战斗行为、个人背包、已支持法杖施法及充能、天狗两阶段双人封门/原版陷阱/炸弹/火浪/电击/换场救援、盗贼原版遗体交互/隐身蓄力及逸动提示/挑战分身/换场救援、DM-300 两人进场/原版电塔充能及电网/落石/毒气/战后救援与下一层、交易、无权操作拒绝、右上角延迟、失联暂停和同槽重连。若某项未通过，提供复现步骤、异常堆栈；不要宣称全部完成。
- 当前尚未完整适配所有职业、多种原版技能/物品、复杂地形与 Boss、动画和全部持久化状态，不能据此宣称全流程通关或公网可部署。请构建 Agent **只构建和试测**；主开发负责补完这些模块，再由另一个 Agent 部署。

## 给本地 Agent 的提示词（直接复制）

你负责蜕变地牢双人 MOD 的本地构建与双客户端集成测试。先读 LOCAL_BUILD_HANDOFF.md、docs/coop/NATIVE_PROTOCOL.md 和 ORIGINAL_ENGINE_PORT.md。从公开 fork 检出明确给定的 40 位提交 SHA 到干净独立工作副本；不要覆盖原版或用户其他工作。运行 python scripts/coop_build_verify.py --commit <固定公开提交 SHA>，不得绕过编码或测试。利用随机席位 token、127.0.0.1:27182 的 Java 权威房间与 ADB reverse 或独立桌面进程验证真实双客户端。记录实际测试结果和失败信息、APK/校验值，并回传源码修改（如必要）。不要接触、登录、配置或部署 VPS；不读取任何现有交易程序或其他游戏服务器的凭证，不使用 VPS root 密码，不创建 NAT 转发。不能把旧试炼、编译成功或夹具测试当成完整原版联机通关。

### 仅源码输入包（SOURCE-INPUT，必须由本地 agent 构建）

如果当前提交未取得实际构建产物，可以在干净、固定 Git 检出中运行：

```text
python scripts/coop_make_handoff.py --commit <固定完整SHA> --source-input
```

生成 `TPD-coop-SOURCE-INPUT-<SHA前12位>.zip`，输出目录为 `build/coop-handoff/source-<SHA前12位>/`。包内只有精确源码、校验清单、部署计划模板和本地构建入口；`SOURCE_INPUT.json` 明确标为 `source-input-not-built`、`buildPerformed=false`、`releaseReady=false`、`deploymentAllowed=false`。没有 APK、桌面 JAR、服务器二进制、旧版混装制品或任何构建成功收据。不得用作发布包。交给本地 agent 与可信整包 SHA-256，它用下节相同启动器的 `--build` 入口完成实际编译、测试、制品生成。若失败只返回真实失败报告。不会登录 VPS。

### CI 离线候选（不用先在本地重新构建即可进行本机测试）

绿色的统一 Actions 工作流会尝试生成名为 `local-test-handoff-CANDIDATE-<完整SHA>` 的 artifact。外层由 GitHub Actions 打包，内有 `TPD-coop-CANDIDATE-<SHA前12位>.zip` 与 `SHA256SUMS.txt`。CI 收据使用 schema 2，记录实际 CI run ID 和十六项检查结果；它不是 schema 1 的本地构建报告，也不是发布证明。请核对固定 SHA、该工作流完整成功及包内 MANIFEST，并逐项落实 Android 实机和完整受控功能验收。不要将公开候选与用户私密服务器配置合并上传。

## 从完整候选压缩包直接启动（不需要 Git 历史）

新候选包与仅源码输入包另含 `SOURCE_PROVENANCE.json`、`coop_portable_handoff.py` 与私有部署计划模板。先通过可信交付渠道得到固定 40 位 SHA **和整个 ZIP 的 SHA-256**。在解压、执行包内程序之前用本机 `Get-FileHash -Algorithm SHA256`（Windows）或 `sha256sum`（Linux）核对整个 ZIP；包内自带哈希并非外部信任依据。只解出顶层的 `coop_portable_handoff.py`，将其与候选 ZIP 放在同一临时目录。不要让陌生包替你运行任意程序。

使用 Python 3.10+、JDK 17、Android SDK 平台 33/build-tools 33.0.1、Gradle 8.13 缓存或可访问依赖仓库的网络，以及真实桌面或 Linux Xvfb：

```text
python coop_portable_handoff.py --package <实际CANDIDATE或SOURCE-INPUT压缩包> --sha256 <外部可信ZIP哈希> --commit <完整40位公开SHA> --output <全新工作目录> --build
```

不带 `--build` 则仅校验和安全解包。程序逐文件核对候选、原始 Git commit 对象、递归 Git 树、源文件 Git blob ID 和可执行位；拒绝路径穿越、符号链接、不一致哈希及覆盖旧目录。它不会伪造 Git 仓库、将移动分支伪装为固定提交或访问 VPS。生成目录含 `tpd-source/`、中文说明及私有部署模板；只有实际构建成功的 CANDIDATE 包才有三个已验证候选制品。启动器发现缺失 JDK/Android SDK/桌面环境会先报告需要准备什么，不安装系统软件。压缩包含完整源文件与 Gradle wrapper，但**不含**所有第三方依赖缓存或系统工具。离线重建需本机已有相应工具与全部依赖缓存。已有制品可以不重建作本地试测。

如工具环境刚配置完成，需要继续在刚解出的全新源码快照中构建，运行：

```text
python scripts/coop_build_verify.py --commit <同一完整SHA> --snapshot-provenance ../SOURCE_PROVENANCE.json --graphics
```

启动器与离线构建脚本均保留实际提交身份；不需要创建新的 Git 历史。若上一次本地构建留下生成文件或失败，重新解到新的目录，不清理用户已有项目。Linux 无桌面时用 `xvfb-run -a` 包裹命令。脚本执行完整受控权威功能链以及真实两桌面回归，不要求测试助手无辅助通关；自然无辅助压力测试与 Android 实机、剩余功能验收分别记录。候选报告仍固定为非发布、未授权部署，需要最终验收证据。

## 给本地 Agent 的私有部署准备入口（候选阶段只生成计划）

在独立于 Git 与整个候选包的私有目录（Linux 权限 0700）复制 `agent/private-deployment.example.json`，改为自己的私有配置 JSON（权限 0600）；Windows 需本机 ACL 限制为当前用户。让用户安全确认 SSH 的公网 IP/域名及映射端口、授权用户名，以及游戏 NAT 的公网域名/IP 与 TCP 外部端口，游戏内部端口固定 27182。SSH 对应内部 22，两个外部端口不可猜测。SSH 私钥由用户管理；`sshIdentityFile` 只接受本机私钥文件路径或 null（已有 SSH agent 或交互认证），不要复制私钥或密码。没有密码配置字段。

```text
python agent/coop_deployment_plan.py --private-config <私有目录/config.json> --commit <固定SHA> --output <私有目录/plan.json>
```

脚本只验证并生成私有计划，不会连接任何远端，也不会尝试用户旧密码。计划标记 `deploymentAllowed=false`、`releaseReady=false`，即使你填了正确的地址也不自动获得部署授权。请以独立可信渠道核对 SSH host key；在最终验收和用户明确授权之后，另一位部署 agent 才能使用计划中的 SSH 参数，将 `agent/tpd-coop-native-preflight.sh` 作为标准输入执行只读的首次安装检查。该脚本检查专用端口、专用账户/目录/单元名及 CPU、内存、磁盘余量；任何已有专用对象、端口监听或资源不足都需区分升级与冲突，**不能自动覆盖**。仅执行无敏感输出的只读检查，不读取旧游戏服务器/交易程序配置、进程参数或环境。

### 最终授权后本地部署 agent 的隔离执行顺序

1. 固定正式提交与 APK/JAR/Java ZIP 的外部可信哈希，完整通过验收；取得独立部署授权。若尚未获得，不运行下面任何 VPS 命令。
2. 核对提供商的公网 TCP 映射和 SSH host key；运行只读预检。确认 Java 17 和稳定资源余量，并为现有工作负载保留所需 CPU/RAM/磁盘。遇到冲突、未知对象或缺少运行环境，停止并询问，不自动改防火墙、安装全局软件、重启主机、停止其他服务。
3. 独立建立 `tpd-coop-native` 无登录非 root 用户、`/opt/tpd-coop-native/releases/<commit>`、`/var/lib/tpd-coop-native/room`、`/etc/tpd-coop-native`，均不复用其他应用。把经过逐文件验证的 Java ZIP 解到新的 staging 目录，拒绝路径穿越和特殊文件，验证哈希和权限后才原子置入 releases。首次启动前独立生成 PKCS#12 证书及两个不同的 32 字节随机席位 token，用权限 0600 的专用秘密环境文件供 systemd 读取；证书密钥只授权专用服务账户，绝不上传公开包、写入命令行或日志。公网上必须 TLS。
4. 使用候选附带的 `agent/tpd-coop-native.service` 模板并按实测资源收紧预算；核对 systemd 语法和 UID/路径。只安装/启动本专用 unit，不替换旧 Python 试炼单元或用户其他服务。升级要先确认双方退出、完整私有备份房间及配置/证书，保留前版 current；只停止本专用 unit，原子切换 current。失败只恢复本专用 unit 的旧链接及存档，不恢复整机。
5. 真实公网 TLS 两独立席位测试需由非 VPS 自身的客户端执行；验证可信指纹、两人同步和重连，使用独立测试房间，不能在用户生产存档做破坏性测试。失败停止或回滚本单元。复验现有两项服务未受影响。
6. 只有所有验收和远端健康检查通过，才生成分别私有的两个连接包：客户端安装包及哈希、固定版本、游戏公网地址与端口、经可信渠道确认的 TLS SHA-256 指纹及到期日、本席位和本席位 token、中文安装连接说明。不要把两个 token 打成一个公开包或包含 SSH 私钥、root 密码、TLS 私钥或旧服务凭据。最终向用户报告成功证据与本 MOD 单元回滚方法。

当前候选不会自动执行第 1–6 步；最终 agent 必须重新核验验收与授权，不能修改候选收据来制造成功。
