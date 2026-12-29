# 蜕变地牢双人合作 MOD：开发及交付入口

上游原版 GPL 项目之公开 fork：[JIUBlE/Transformation-Pixel-Dungeon-Coop](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/tree/coop/development)。`master` 保留上游，`coop/development` 为联机检查点分支。没有重新制作上游资产；联机新增代码及自有的救援凭证素材与现有许可证一起提供。

**当前未达到正式发布标准，不要部署 VPS，不要把试炼或 headless smoke 当作完整可玩版本。** 已通过独立 CI 的原版引擎、TCP/TLS、D20→D26/返程夹具及真实双桌面 GL 首层动作，并构建 Android debug APK、桌面及独立 Java 服务端。候选并不等于正式 Android 实机、两图形客户端完整随机地牢通关或完整单机兼容验收。只有最终交付报告指定的提交及构建物通过全部验收，才进入用户另行授权的部署阶段。

- [统一构建、本地双客户端验证](LOCAL_BUILD_HANDOFF.md)：从开发分支克隆；Gradle/Android/JDK 环境、Java 权威服务端和席位连接。
- [当前原版引擎开发进度](ORIGINAL_ENGINE_PORT.md)、[法杖迁移进度](WAND_AUTHORITY.md)、[协议](NATIVE_PROTOCOL.md)、[持久化](ROOM_PERSISTENCE.md)：已验证范围与未适配限制。
- [独立 Java 服务端运行参数](NATIVE_SERVER_RUNTIME.md)、[验收矩阵](ACCEPTANCE_MATRIX.md)：包括 TLS 和手动实机门槛。
- [最终验收及部署交付合同](FINAL_DELIVERY_CONTRACT.md)：完整可回滚交付、专用服务隔离与私密配置规则。
- `DEPLOYMENT.md` 是早期独立 Python v1 试炼的历史文档，**禁止用于部署正式原版 MOD**。新版 [AGENT_PROMPT.md](AGENT_PROMPT.md) 是正式 Java MOD 的本地验收与未来授权部署提示词。Java v2 已有本机和 TLS 网络回归、独立服务端 ZIP 构建任务及一键本地验收入口。公网部署和最终发布包必须等正式发布门槛。

公开仓库不包含用户 VPS 登录地址、外部映射端口或密码。实际配置由本地部署 agent 从用户安全提供的私有配置获得，不得提交到 Git。现有游戏服务器、自动交易程序的稳定性优先；只准使用独立服务和经核对的 TCP 27182，不准重启主机或更改原服务。

## 恢复分支与经济检查点

- [`coop/ci-d20-recovery`](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/tree/coop/ci-d20-recovery) 固定全绿候选 `04905616742c9e17095cdd88c269dde976c5f367`，CI 52389067413，双实际桌面 JVM 与构建产物已验证，详见 CI_RECOVERY.md。
- [`coop/ci-economy`](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/tree/coop/ci-economy) 在其基础上开发；v2 固定提交 `4dd669fa3dcd70c80612a37ba3d1ee28ae62bc47` CI 52395437413 全绿（真实成长与食物、旧核心/商店/网络回归）。不是最终发布 SHA，勿部署。

最新已验证经济候选 `322865a86804e3263a32b4cc8cb6071862307768`（7/7 CI 52398042410）和单机 D1 图形存档/恢复 `ecdd448b4b015b8b4ce5029584bd832417ea1bcb`（CI 52398847432）详细记录见 CI_RECOVERY.md。统一候选须继续完整实战验收，不是部署版本。

统一绿色候选：`b039fecfafd32229fcc723293f0c507da3510e4d` 的 [CI 52399542401](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52399542401) 七项成功，APK/桌面/Java ZIP、双窗口 D1 与独立原版单机存档重载一并通过；仅为开发候选。另有源码+制品候选离线 ZIP 生成器 `scripts/coop_make_handoff.py`，详见 LOCAL_BUILD_HANDOFF.md；不具备部署开关。

更新：`9a11f2f8692b912162005e0cf073eb458c437abc` [CI 52401420915](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52401420915) 全绿，验证了真实图形两席 D1 私人背包、三回合进食与队友行动、长按待命/释放、断开暂停并使用真实连接菜单重连。交接生成器已通过源码快照和收据篡改测试；统一 CI 会尝试生成实际源码+三种二进制的离线候选压缩包，依然只限本地测试。

实际离线候选整包：固定提交 `83fe0ac9d1fc1d69fe8428d891a67c25fb9d044d`，[CI 52403073765](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52403073765) 七项成功。可下载 [本地试测用完整候选（非最终交付）](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52403073765/artifacts/18096355310)，内层 ZIP SHA-256 `ac8ab845100c4c36c526652f26d962ed757a1428a9b53e9cdc4c40ff652c4eb9`。此 artifact 到期时间 2027-01-04T22:59:45Z；源码长期保存在 Git，CI/本地脚本可重新生成。不要部署。随后 `51e281276788e07262378774d0c6f4de7d475072` 在独立分支 [CI 52403943456](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52403943456) 通过真实双窗口扔出与拾取物品测试，下一统一候选须重新包含该验收。

- 最新独立图形跨层验证：[`coop/ci-journey`](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/tree/coop/ci-journey)，固定提交 `a175cef4f7d5701a497f01708fe7171f08930cb5`，[CI 52409273783](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52409273783) 两项全绿。两个真实 GL 客户端从正常生成的随机 D1 经过原版探索、搜索、战斗、楼梯双确认进入 D2，并继续实际移动；未使用权威状态夹具。D15/D20 边界回归亦通过。完整主线、Android 真机和所有职业/物品仍未通过正式验收，禁止部署。

- 在 `89bb415d5728e1617464d762d0d55bb079d334d1` 的 [CI 52410138664](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52410138664) 中跨层场景与原版搜索/磨损飞镖机关隔离回归再次通过。整包脚本新增天然跨层图形测试门槛，更新 CI 收据；新的统一整包结果待完整构建，旧包不自动包含新修改。

- 统一最新绿色候选 `146d986c808fe13ea3f1041cdc1d197cc361de6a`，[CI 52410945347](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52410945347) 七项通过。[完整本地测试候选](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52410945347/artifacts/18098148711) 内层 ZIP SHA256 `b3c4a267e537738466ba55c0a86c55ee7b56abc9a42bd20d2a1da0e544cf5753`（到期 2027-01-04T23:53:04Z）；包括真实 D1→D2 新验收和回合、丢拾、单机存档及所有已验证构建。不是发布包，勿部署。
- [`coop/ci-containers`](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/tree/coop/ci-containers) 单独进展：固定提交 `0bdf466335e2ac743d698465315ce39130e95ffd`，[CI 52412275133](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52412275133) 原版容器、钥匙、真实怨灵 Actor 与自然 D1→D2 回归通过，尚未打进上述候选。固定提交 `e97e7a8b8bd5c753b0e74377659efb737e7915e2` 的 [CI 52413026556](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52413026556) 成功：自然两独立 GL 从 D1 连续游戏至 D3，各层有实际战斗/双确认/角色及背包保留，抵达 D3 后实际移动。已设为下次统一构建门槛；并非完整主线或 Android 真机验收。

## 2026-12-29 新验收检查点

`8b2e815383c4d75038f63219e9cc7ae5f191b193` 的 [CI 52414889703](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52414889703) 七项通过，真实自然 D1→D3 与容器回归纳入完整候选。[离线测试候选 artifact 18100436435](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52414889703/artifacts/18100436435)，内层 `TPD-coop-CANDIDATE-8b2e815383c4.zip` SHA256 `bfe68a92c67a8a599630352849a509e9b6a141adb6dc6492bbf232bdb5c51aad`，外层 SHA256 `593bf6e53f86b0259c403be609d9151d798ff14438700fa04a0936f858f852ef`，到期 2027-01-05T00:19:36Z。已实际下载并校验内外哈希及固定源码；非最终包，不得部署。

固定提交 `b177c914cf033af870a3bb754f44ab6afb832c6b` 的 [CI 52417812683](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52417812683) 成功（job 162145799431；隐私 CI 52417812528 通过）。十种原版下水道陷阱及真实接收端帧校验通过；自然两独立 GL D1→D4 通过，原版实际战斗、楼梯双确认、英雄/背包保留和 D4 继续移动，无权威夹具。此前 D3 因客户端危险位上限错误断线，现握手升级 v5，严格校验可见陷阱原版贴图与新危险位。新增全候选门槛；D5 及之后全局真实实战、Android 真机仍需验收。未连接 VPS。
