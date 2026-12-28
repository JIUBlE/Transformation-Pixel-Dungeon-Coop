# 执行器离线后的 CI 恢复记录（非发布验收）

本记录为开发交接依据，**不代表完整可玩发行包**。原执行器仍离线，没有访问或部署 VPS。

## 成功的两条独立验证链

| 项目 | 准确版本 / 结果 |
| --- | --- |
| CI 候选构建 | `coop/ci-ascent` 的 `e2e072a9fdd90ffa24578a668bfac873513e9767`，工作流 [52377703495](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52377703495) 全部成功 |
| 强制编码、原生回归 | Java 编译、MessageEncodingRegressionTest、原生核心、TCP、投影、重启、存档、TLS 均成功；日志中有 102 条 PASS 记录（不是 102 个独立 JUnit 测试） |
| 构建产物 | `:android:assembleDebug` 与 `:core:coopNativeServerDist` 成功；[候选压缩包](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52377703495/artifacts/18085066204)，仅保留 3 天，非正式交付 |
| 后期验证 | `coop/ci-lategame` 的 `2df15db476391ae9eb13a404bafeef64e3b6b655`，工作流 [52380372645](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52380372645) 全部成功 |
| D25 | 普通/强化 Yog、预警保存恢复、两个 TCP 客户端视野与重连通过 |
| D26 | 唯一护符、普通结算、LOST 持有人、终局持久化、双 TCP 终局重连通过 |
| 返程 | normal、write、read、read-victory 四个夹具辅助模式通过，含原生楼层返程、共享压力、定时伤害、存档、地表结算 |
| 新发现的真实缺陷 | 旧 Blob 保存时错误使用当前楼层尺寸；修复和回归通过。新 JVM 恢复缺少全局徽章目录导致 Boss 结算 NPE；已改为初始化隔离房间徽章目录并通过后期验证 |

## 不可省略的局限

- 后期验证用 `CoopD24IsolatedFixture` 生成真实 D1–D24 原版楼层，但是 D20 遇敌战斗被夹具明确跳过，跳过的门只在测试类里打开。**未通过 D20 矮人王真实战斗验收，未通过完整实战验收。**
- 先前候选 APK/服务端构建比后期最新修复早；不能视为已包含 Blob 和徽章修复的包。
- 已验证的是 Java 原生权威、夹具、TCP 客户端和 Android 编译；并未在两台真实 Android 客户端图形界面全程实战。
- 原执行器 D20（stage33）尚未取回：若可恢复，先查本地 Git 状态、编译与之前日志，再优先保留原验证过的源码。若仍不可用，在本独立恢复分支备份重做 D20，而不是覆盖原分支。
- 单机、全职业长动作/时停、资源经济、回滚交接等完整验收继续按总目标执行。
- 每次正式集成后执行 AGENTS.md 的 UTF-8 必需检查、先前核心/扩展/持久化测试、D20–D26 和返程，以及真正图形双客户端流程。重新构建两种正式候选产物。
- 无公网地址或凭据进入仓库。验收完成后才能将交接包交给用户指定的本地 agent 部署；已有 VPS 服务不得影响。

候选 artifact SHA256：`6fda3e13afb026cf37551da6b5b16852dcd32ee5012c5708e862ab6523aaf7e7`。该校验值来自上述 CI 上传日志，非最终发布摘要。
