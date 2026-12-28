# 双人原生返程挑战（未编译草案）

此分支基于 `coop/draft-endgame` 的 D25 Boss 与 D26 普通结算草案，**不是可发布版本**。本地执行器离线；没有运行编译、源码编码检查、Java 测试、APK、真实两客户端或 VPS 部署。已验证的 `coop/development` 不应被草案覆盖。

## 设计与本次改动

- 从原版 D26 取得唯一护符之后可正常回到 D25，在真实 D25 入口处单独提出返程挑战。所有非 LOST 队员须同意；普通楼梯同意不等于挑战同意，倒地不得遗弃。
- 返程开启后，不能利用普通胜利按钮提前结算。真实第 1 层的 SURFACE 楼梯由队伍一致确认后冻结原生时间并记录胜利。不触发原有单人界面或单人存档删除。
- 队伍共享一份压力台账、一名定时 Actor、一份最低已到达深度。首次返回普通楼层加 2 压力；重复过层不加；原版合格敌人击杀回落 1，Ghoul / RipperDemon 回落 0.5。登记原生 actor ID 防重复回调。不重复计算两个英雄的奖励。原有等级经验补正分别应用于活跃英雄。
- 保留原版压力阈值：靠近、敌方速度增益、己方速度减益、持续护符伤害；每个活跃角色按自身原生伤害管线处理，而不是交换 Dungeon.hero 或复制两个旧单人 Buff。Boss 层恢复分别处理。危机/倒地/断线/移动仍可撤销楼梯同意；纯护符伤害不撤销已经成立、且仍安全的完整楼梯同意。
- 原版关卡和原版刷新逻辑：返程普通楼层重置非持久敌人，保留友方召唤，解开英雄锁门；生成原生怪物并登记为 Actor，对两名活跃英雄的最近路径距离与共享可见范围进行约束。修复了原有无图形服务器刷怪依赖 GameScene 的路径。原版单人路径继续使用原逻辑。
- 同步压力、返程最低层、双方返程意向；原协议升级到 3，旧联机客户端不可混用。存档含共享诅咒 Actor 的原时间债、分数伤害、压力和击杀回执，恢复时重新登记并验证时间表。
- 原版商人离开条件按共享返程进度保留；玩家召唤不被返程清怪当作普通敌人删除。后续仍需实测两人资源、Boss 层恢复与商店平衡。

## 恢复执行器后必须完成

1. **先恢复原工作区**：D20 DwarfKing 原生改动及测试仍在原执行器，未验证其最终回归日志、未确认全部推送。读取原目录 git status 和 /tmp/tpd33-final-*、/tmp/tpd33-finalnet.log、/tmp/tpd33-core.log、/tmp/tpd33-full.log、/tmp/tpd33-persist.log；不要覆盖、盲目重新运行或丢弃原有改动。
2. 将确认后的 D20 工作保存为独立 Git 检查点。再集成 D25、普通结算及本分支差异；对 Dungeon、CoopParty、CoopFloorDriver、协议、UI、战斗统计、原生 Boss 等重叠文件手工审查，禁止直接用草案覆盖 D20。
3. 审查所有 AscensionChallenge 的直接 buff 访问（原版单人路径保留，双人路径采用房间状态）；检查原生怪物重置、死亡收据、特殊召唤、同楼层回访 ID 稳定性、旧存档兼容以及所有新增字段校验。原版 optional GreatImp / ChaosDisciples / GreatDemon 特殊挑战未适配。
4. 按 AGENTS.md 运行 UTF-8 强制检查：
   ```bash
   ./gradlew :core:verifyMessageEncoding :core:test --tests '*MessageEncodingRegressionTest' --no-problems-report --console=plain
   ```
5. 用实际 D20 后继续原生地图生成至 D24 的房间目录，依次运行：
   ```bash
   ./gradlew :core:runCoopYogBossDraftSmoke -PcoopD24Room=/actual/native-room
   ./gradlew :core:runCoopEndgameDraftSmoke -PcoopD24Room=/actual/native-room
   ./gradlew :core:runCoopAscentDraftSmoke -PcoopD24Room=/actual/native-room
   ```
   新增 CoopAscentSmoke 测试源码包括：原生 D26 拾取、拒绝隐式/单人返程、真实 D25 至 D24、注册怪物、Rat 夹具的原奖励删除路径和重复击杀回执、回访压力、存档恢复、真实楼梯返回 D1、双人高压力定时伤害、终局存档恢复。清怪、移动角色、部分属性设置是夹具，并非完整实战。
6. 验证两客户端独立角色、等待/速度/长动作、断线同步、倒地、返程、终局、单机兼容。真实 APK 与权威 Java 服务端必须从集成后源码编译并通过完整流程。需要补返程双 TCP 实测、网络异常、房间存档与回滚。
7. 以上全部通过后再创建傻瓜交付包和配置说明。公开仓库及日志不得包含 VPS 登录密码或专用公网地址。部署由用户指定的另一个本地 agent 单独处理，不触碰已有服务。

本分支只是可审阅的源码检查点；任何 `PASS` 字面量是测试预期输出，并非实际测试通过记录。
