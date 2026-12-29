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

`--graphics` 可在本地有图形桌面的环境中额外打开两个真实联机窗口、执行连续 D1→D3 自然跨层图形回归及两个顺序独立的原版单机存档测试 JVM；Linux 无桌面时由本地 agent 提供 Xvfb，仍需人工完整两人通关和 Android 实机。只做无图形构建时可省略此选项。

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

## 构建 Agent 应回传

- Git 提交、JDK/SDK/Gradle 版本、完整构建与原生回归日志、debug APK 和 SHA-256。
- 两个实际窗口/设备的同层画面及操作录像；单机正常启动/进入存档且不受联机影响的记录。
- 验证双方不同角色、地图、移动、等待长按松手、探索寻路、战斗行为、个人背包、已支持法杖施法及充能、天狗两阶段双人封门/原版陷阱/炸弹/火浪/电击/换场救援、盗贼原版遗体交互/隐身蓄力及逸动提示/挑战分身/换场救援、DM-300 两人进场/原版电塔充能及电网/落石/毒气/战后救援与下一层、交易、无权操作拒绝、右上角延迟、失联暂停和同槽重连。若某项未通过，提供复现步骤、异常堆栈；不要宣称全部完成。
- 当前尚未完整适配所有职业、多种原版技能/物品、复杂地形与 Boss、动画和全部持久化状态，不能据此宣称全流程通关或公网可部署。请构建 Agent **只构建和试测**；主开发负责补完这些模块，再由另一个 Agent 部署。

## 给本地 Agent 的提示词（直接复制）

你负责蜕变地牢双人 MOD 的本地构建与双客户端集成测试。先读 LOCAL_BUILD_HANDOFF.md、docs/coop/NATIVE_PROTOCOL.md 和 ORIGINAL_ENGINE_PORT.md。从公开 fork 检出明确给定的 40 位提交 SHA 到干净独立工作副本；不要覆盖原版或用户其他工作。运行 python scripts/coop_build_verify.py --commit <固定公开提交 SHA>，不得绕过编码或测试。利用随机席位 token、127.0.0.1:27182 的 Java 权威房间与 ADB reverse 或独立桌面进程验证真实双客户端。记录实际测试结果和失败信息、APK/校验值，并回传源码修改（如必要）。不要接触、登录、配置或部署 VPS；不读取任何现有交易程序或其他游戏服务器的凭证，不使用 VPS root 密码，不创建 NAT 转发。不能把旧试炼、编译成功或夹具测试当成完整原版联机通关。

### CI 离线候选（不用先在本地重新构建即可进行本机测试）

绿色的统一 Actions 工作流会尝试生成名为 `local-test-handoff-CANDIDATE-<完整SHA>` 的 artifact。外层由 GitHub Actions 打包，内有 `TPD-coop-CANDIDATE-<SHA前12位>.zip` 与 `SHA256SUMS.txt`。CI 收据使用 schema 2，记录实际 CI run ID 和十项检查结果；它不是 schema 1 的本地构建报告，也不是发布证明。请核对固定 SHA、该工作流完整成功及包内 MANIFEST，并逐项落实实机和完整通关验收。不要将公开候选与用户私密服务器配置合并上传。
