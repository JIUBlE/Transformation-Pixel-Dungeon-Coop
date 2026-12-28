# 双人联机 MOD：本地构建交接（开发检查点，不是最终成品）

## 交给本地构建 Agent

给它公开 fork 的开发分支（如下）或经检查的增量 Git bundle + patch + 本说明，以及你本地 Android SDK/JDK、Gradle 缓存或允许访问依赖仓库的环境。**不需要 VPS 密码、不需要重新配置 NAT、不需要签名私钥。** 只构建 debug APK、桌面客户端和本地 Java authority，先做真实双客户端测试。当前不要部署公网服务。

上游原版仓库：`https://github.com/dongyusangyu/transformation-pixel-dungeon-master.git`，基线 `91a78b3`（上游 0.3.2fix1），开发分支 `coop/development`。保留 GPL 代码和原版贴图。所有联机修改、测试与说明均包含于本次增量 bundle。不要用旧版“试炼 v0.1”当成正式分支。

## 从公开仓库直接取出源码（推荐）

```powershell
git clone --branch coop/development https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop.git tpd-coop
cd tpd-coop
git log -1 --oneline
git status --short
```

`master` 是未改动的原版，不是联机分支。公开分支按已经通过定向测试的检查点更新；开发检查点并不等于完整可玩的正式发布。以交付时明确指定的最终 commit SHA 为准，保留上一版本用于回滚。公开仓库不含 VPS 私有配置及凭据。

## 离线交接包取出源码（二选一）

### 推荐：保留所有 Git 检查点

把本压缩包解压到任意目录，例如 `D:\tpd-handoff`。在原版 Git 工作副本中（没有任何未保存修改）执行：

```powershell
git status --short
git rev-parse 91a78b3
git bundle verify D:\tpd-handoff\coop-development.bundle
git fetch D:\tpd-handoff\coop-development.bundle refs/heads/coop/development:refs/heads/coop/imported-checkpoint
git switch coop/imported-checkpoint
git log -5 --oneline
```

如果没有原版工作副本，先从上游 clone，再执行上面命令。若基线缺失，请取回 GitHub 上游对应提交，不要在不相符版本上盲目应用补丁。如果已有本地联机修改，请创建新 worktree 或新 clone，不覆盖任何未提交内容。bundle 不含基线本身；它需要原版基线。已导入的新分支可以独立回滚至上一个联机提交。

### 备选：原版基线上的补丁

```powershell
git switch --detach 91a78b3
git switch -c coop/local-build
git apply --check D:\tpd-handoff\coop-from-baseline.patch
git apply --index D:\tpd-handoff\coop-from-baseline.patch
git commit -m "Import cooperative checkpoint"
```

patch 包含二进制变更（如有）和全部阶段的最终状态；不能与 bundle 叠加应用。Windows Git 请保留原始 UTF-8，禁止把中文文案转义。

## 环境与实际构建

仓库 wrapper 为 Gradle 8.13，AGP 8.1.0，compileSdk 33，targetSdk 34，建议 JDK 17；保留仓库已有 Android SDK 配置。设置本机 JAVA_HOME 和 Android SDK（例如 local.properties 的 sdk.dir），不要提交 local.properties 或签名凭据。先在独立工作副本核对 `git status`：

```powershell
java -version
.\gradlew.bat --version
.\gradlew.bat :core:verifyMessageEncoding :core:test --tests '*MessageEncodingRegressionTest' --no-problems-report --console=plain
.\gradlew.bat :core:runCoopNativeNetworkSmoke :core:runCoopNativeProjectionSmoke :core:runCoopRoomPersistenceSmoke :core:runCoopNativeRestartSmoke :core:runCoopWandSmoke :core:runCoopWandNetworkSmoke :core:runCoopWandAreaSmoke :core:runCoopWandSupportNetworkSmoke :core:runCoopWandFireNetworkSmoke :core:runCoopWandCursedNetworkSmoke :core:runCoopWandBlastNetworkSmoke :core:runCoopWandRegrowthNetworkSmoke :core:runCoopHuntressSmoke :core:runCoopHuntressNetworkSmoke :core:runCoopRogueSmoke :core:runCoopRogueNetworkSmoke :core:runCoopMissileSmoke :core:runCoopMissileNetworkSmoke --console=plain
.\gradlew.bat :android:assembleDebug :desktop:debugJar --console=plain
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

服务端仅监听 `127.0.0.1:27182`。当前支持基础战士、法师、女猎手和盗贼（WARRIOR、MAGE、HUNTRESS、ROGUE；支持同职业）；一房间一 JVM。房间目录默认为 `core/build/coop-native-room`，不要误指向现有存档；正式 CLI 已启用独立原子检查点，同目录自动续档，必须使用相同种子和职业；要开新局请选择全新房间目录。完整原版状态仍须逐项持久化回归。两套客户端必须用不同 token。桌面端可以在两个独立进程运行 debug jar（或 `:desktop:debug`），优先用两个独立模拟器/设备测试，避免桌面程序共享设置目录。Android 模拟器/设备使用 ADB USB 反向转发，保持应用连接地址为 127.0.0.1：

```powershell
adb devices
adb -s <设备A序列号> reverse tcp:27182 tcp:27182
adb -s <设备B序列号> reverse tcp:27182 tcp:27182
```

分别安装 debug APK，主菜单打开“双人联机 → 原版地牢联机（开发版）”，输入 `127.0.0.1:27182`、席位、该席位 token。两人进入同一个服务端随机生成的首层，服务器等待两人连接后才推进存活玩家的 Actor。先不要连接 VPS。远程 TLS 终止/公网部署属于后续，不能因 NAT 已配置就直接暴露此本地端口。

## 构建 Agent 应回传

- Git 提交、JDK/SDK/Gradle 版本、完整构建与原生回归日志、debug APK 和 SHA-256。
- 两个实际窗口/设备的同层画面及操作录像；单机正常启动/进入存档且不受联机影响的记录。
- 验证双方不同角色、地图、移动、等待长按松手、探索寻路、战斗行为、个人背包、已支持法杖施法及充能、交易、无权操作拒绝、右上角延迟、失联暂停和同槽重连。若某项未通过，提供复现步骤、异常堆栈；不要宣称全部完成。
- 当前尚未完整适配所有职业、多种原版技能/物品、复杂地形与 Boss、动画和全部持久化状态，不能据此宣称全流程通关或公网可部署。请构建 Agent **只构建和试测**；主开发负责补完这些模块，再由另一个 Agent 部署。

## 给本地 Agent 的提示词（直接复制）

你负责蜕变地牢双人 MOD 的本地构建与双客户端集成测试。先读 LOCAL_BUILD_HANDOFF.md、docs/coop/NATIVE_PROTOCOL.md 和 ORIGINAL_ENGINE_PORT.md。使用 git bundle 在上游基线 91a78b3 的干净独立工作副本导入 coop/imported-checkpoint；不要覆盖原版或用户其他工作。按文档保持编码检查，运行 Gradle 编码、原生 TCP 和寻路回归、构建 Android debug APK 与桌面 debug jar。利用随机席位 token、127.0.0.1:27182 的 Java 权威房间与 ADB reverse 或独立桌面进程验证真实双客户端。记录实际测试结果和失败信息、APK/校验值，并回传源码修改（如必要）。不要接触、登录、配置或部署 VPS；不读取任何现有交易程序或其他游戏服务器的凭证，不使用 VPS root 密码，不创建 NAT 转发。不能把旧试炼、编译成功或夹具测试当成完整原版联机通关。
