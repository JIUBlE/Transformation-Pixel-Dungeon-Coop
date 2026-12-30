# 最终的一键交付包（尚未达到发布门槛）

用户要求最终只给一个自包含压缩包，交给本地 agent 后自动构建、验收，然后由获得部署授权的 agent 配置 VPS，最终输出两个玩家可使用的连接包。此文档固定交付要求，不是已经上线的说明。

公开 fork 已建立：[开发分支](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/tree/coop/development)。最终用户可以把固定发布 SHA 对应的仓库链接与私有 VPS 配置交给本地 agent；同时保留自包含、无秘密的离线压缩包作为回滚交付。

1. 全量可构建源码（原版基线与联机分支）、Git 检查点及恢复方法、许可证与原版资源归属；包含 Gradle wrapper、依赖清单、Android debug/release 签名策略。
2. 总提示词、Windows/Linux 构建入口、自动验收脚本及报告格式。先构建客户端与 Java 权威服务端，两个独立真实客户端在本地验收；只有通过发布门槛才允许部署。
3. VPS 目标非秘密配置：用户私下提供的公共转发地址与外部端口（从本地私有部署配置读取），游戏 NAT TCP 外部端口 → VPS 内部 `27182`，SSH 公共映射 → 内部 22（部署 agent 必须向用户/现有配置核对，不猜测连接方式）。用户曾提供 root 登录凭据，但**不得将明文密码写入源码、ZIP、日志、提示词、Git 或连接包**；本地 agent 在实际部署时由用户安全输入或读取授权秘密存储。无需再次发给主开发。
4. 部署明确隔离：非 root 专用服务用户、独立工作目录/房间目录、专用进程名及服务单元，外部端口使用 TLS（不同玩家独立凭证）。部署前只读检查已有监听端口、CPU/内存/磁盘、服务依赖；不停止、改动或挤占用户的既有游戏服务和自动交易程序。若冲突或资源不足，停止并回报，不杀进程、不清空防火墙、不替换全局配置。
5. 自动备份、原子切换、健康检查及只作用于本 MOD 的回滚。任何失败保留原服务与数据；没有通过本地及远端握手/双人验证，不输出“可以玩了”。
6. 生成连接包（客户端 APK/桌面版本、服务器地址、TLS 证书指纹、双方各自的席位连接资料与中文一步步安装说明）。不能把 root 密码、另一名玩家的 token 或任何现有应用凭据写进连接包。不暴露房间文件与调试接口。
7. 最后给用户实际成功证据、版本/构建物哈希及明确的操作说明。当前主开发禁止登录或改变 VPS；此合同不构成提前部署授权。

> 公开源码与 Git 历史中不应包含用户真实 VPS 地址、外部映射端口或密码；实际部署 agent 只从本地私有交接配置和用户授权的秘密存储取得这些信息。

## 正式签名与双 Android 验收（私有 Linux/KVM 构建主机）

这不是 APK 已交付的声明。候选流水线的临时签名及调试安装包不可晋升为正式包；最终必须使用同一长期维护者证书对实际 APK 和私有 instrumented 测试 APK 签名。私钥只保留在维护者控制的私有目录，永远不得提交 Git、传入 Gradle、交给服务器或装入公开 ZIP。已有维护者签名密钥应始终沿用；只有确定为全新发布身份时才首次创建，避免未来升级签名不一致。

准备 Linux x86_64 / KVM、JDK 17、Python 3、Android SDK 命令行工具。在 SDK 中安装 `emulator`、`platform-tools`、`platforms;android-33`、`build-tools;33.0.1`、`system-images;android-33;google_apis;x86_64`，按 SDK 正常流程确认许可。本机 5554–5557 不得被已有模拟器占用。入口会拒绝已有相应实例或非本地 adb，创建隔离 AVD home、启动两个精确 API33 实例，测试结束仅关闭本次创建的模拟器，不清理其他设备或任何真实手机。

1. 使用最终候选的固定 SHA 进行全新独立干净检出。从该精确提交通过的实际 GitHub Actions candidate-build 任务下载原始 `build-report.json` 和匹配的独立权威服务端 ZIP。独立核验 run ID、提交/tree、报告及服务端 SHA256；不要手改报告。
2. 已有稳定密钥则使用私有密钥目录和其独立核验的公开证书指纹；若确为首次创建且维护者明确确定新身份，可执行 `python3 scripts/coop_release_signing.py --init-key --key-dir "$OWNER_KEY_DIR"`，安全离线备份私有目录。命令只打印公开证书指纹，不输出密码。
3. 在干净检出内使用下列入口（变量从实际验收环境填入）：

```bash
bash scripts/coop_owner_android_acceptance_linux.sh "$ANDROID_SDK" \
  --commit "$EXACT_SHA" --owner-key-dir "$OWNER_KEY_DIR" \
  --owner-certificate-sha256 "$OWNER_CERT_SHA256" \
  --ci-report "$CI_REPORT" --ci-report-sha256 "$CI_REPORT_SHA256" \
  --ci-run-id "$ACTUAL_SUCCESSFUL_RUN_ID" --ci-server "$EXACT_SERVER_ZIP" \
  --output "$NEW_PRIVATE_ACCEPTANCE_DIR"
```

4. 仅在上述实际双 Android 非调试版启动、原版菜单、TLS、双真实等待动作及双方释放确认全通过后，才保存私有 `owner-coop.apk`、`unsigned-coop.apk`、`owner-android-test.apk`、`ci-build-report.json` 和 `acceptance.json`。随后执行 `scripts/coop_pack_accepted_release.py`，使用这些原样验证输入及匹配服务端 ZIP。最终公开包仅包含真实可安装的正式签名 APK、匹配服务端与无秘密的一键脚本/说明；测试 APK、签名密钥及任何实际房间凭据不分发。

双模拟器真实验收不是两部实体手机的兼容性声明；未验证的设备或功能仍必须在交付说明中列出。
