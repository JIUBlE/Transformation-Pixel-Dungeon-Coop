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

## D20 独立恢复分支

- 分支 `coop/ci-d20-recovery`，首次源代码和测试检查点 `7f27db285b31b55dbf6d8c6b404c151c033e7735`。Actions [52384987964](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52384987964) 全部七个业务验证步骤通过。测试使用真实生成 D20 城市 Boss 层，保留原版 DwarfKing、召唤、护盾、延迟伤害和出口；普通、强化、严酷配置及护盾波次/延迟伤害跨 JVM 读档均执行。D24 检查点由击败实际国王后的楼层生成，不再使用 D20 绕过夹具。
- D25、D26 普通结局、共享上升路线也在该 D24 检查点上通过。仍为脚本摆位、原生事件和受控伤害推进，不等价于两名真人正常游戏的通关验收。
- 新增双 TCP 客户端 D20 入场、个人召唤预警和断线重连测试；结果待后续 CI。下一轮将同时覆盖全部已有核心、职业、法杖、前期 Boss、持久化以及 TLS 测试，成功后仅生成候选 APK/Java 发行包供本地验证。
- 公开仓库隐私检查原先会将全部新增合成测试、公开协作说明都判为私人路径。已审阅这些精确路径并且未检测出项目私有 VPS 地址/密码或常见凭证；拟对明确发布的文件做精确路径许可，保留私有目录禁止、凭证内容和历史检测。不得自动批准其他测试/文档或发布任何真实部署数据。
- 尚未找回离线工作区 D20 原修改；此分支不是最终交付或对稳定开发分支的覆盖。D20 商店老板可正常交易；可选返回挑战的重封竞技场暂未适配（联机模式不触发该特殊挑战）。

## 已验证的综合候选与图形测试

- `coop/ci-d20-recovery` 固定提交 `04905616742c9e17095cdd88c269dde976c5f367`，Actions [52389067413](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52389067413) 六个 job 全部成功：核心与持久化、职业与投掷、法杖、前期首领、D20/后期/返程、候选构建。隐私路径和历史检查 [52389067312](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52389067312) 通过。
- 使用原生打包 Java 服务端 ZIP 启动独立进程，两套真实 TCP 客户端成功握手；协议探针不再写死旧版本。Android debug APK、桌面 debug JAR 及 Java 服务端 ZIP 实际构建。
- 两个独立 LWJGL3 图形 JVM 的真实联机场景在虚拟显示内完成 D1 地图点选移动、自身精灵渲染、双方一致坐标与 RTT 验证；未使用伪造客户端图形。仍是脚本首层 smoke，不等同于两名玩家完整地牢通关，不是 Android 实机测试。
- [候选 artifact 18088439347](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52389067413/artifacts/18088439347)，187922624 bytes，SHA-256 `464456e10cee5b1331c1922cab4f548756529aa1e998b9fbf19b6a21dc8249d9`，2027-01-04 到期；包含单独构建物及 SHA256 清单。仅候选物，不是可部署最终交付包。
- 下一独立分支 `coop/ci-economy` 从上述提交开展资源预算；保留综合候选检查点，不修改稳定开发分支，不访问 VPS。

## 经济和真实单机场景（2026-12-28）

- 固定候选 `322865a86804e3263a32b4cc8cb6071862307768`，[CI 52398042410](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52398042410)，7/7 任务通过。新增升级、力量、饱食及限量治疗原生预算；核心/持久化、职业/投掷、法杖、早期 Boss、D20-D26 和返程夹具仍通过。实际构建 Android debug APK、桌面 debug JAR、独立 Java 服务端 ZIP，探针真实启动打包权威服务并接入两独立客户端；实际双 LWJGL3 图形 JVM 各自从地图点击移动，并核对共享格、个人角色贴图、RTT。此前并行原生库提取冲突已通过每 JVM 独立提取目录修复。隐私路径及全历史扫描 52398043019 通过。
- [候选 CI 制品 18093996169](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52398042410/artifacts/18093996169)，187941967 bytes，外层 SHA-256 `a1fc3663d82d5d59fc0d98ccf9fbd1f9b3c3e0a26b3e57005a885b8973a7a360`；临时保留至 2027-01-04T22:27:41Z。不是最终交付包，不可部署。
- 原版单机独立分支 `ecdd448b4b015b8b4ce5029584bd832417ea1bcb`，[CI 52398847432](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52398847432) 通过。真实 HeroSelectScene、剧情继续按钮、GameScene、原版地图输入、保存并退出标题；第二个全新 JVM 使用原版 CONTINUE 入口恢复同一 seed / 地图 / 角色位置 / HP / 基础力量 / 背包类型数量等级，继续真实移动；原生单机不附加联机资源。这个测试使用私有临时存档目录，无玩家历史存档，无世界状态注入。范围为 D1，不能代替完整原版通关或老版本档案兼容。
- 将单机测试合入经济分支候选流程；合并后的新提交需再次验证。正式门槛仍有图形双人完整随机通关、Android 实机、单机长局及历史存档、全物品/分支、完整经济实测与最终离线包。**未连接 VPS。**

## 统一单机兼容和联机经济候选

- 固定提交 `b039fecfafd32229fcc723293f0c507da3510e4d`，[CI 52399542401](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52399542401) 七项成功，隐私检查 52399542320 成功。候选 artifact 18093752116，187939504 字节，外层 SHA-256 `75f785b03eb1037f58b7f61b4bb3e674ad1cee9fa3164a20ac15e947aa235bc7`，有效期 2027-01-04T22:35:26Z。包含实际 Android debug APK、桌面 JAR 和独立 Java ZIP，与完整本机回归统一；仍不等于双 Android 真机完整通关。
- 在后续检查点实现队友恢复余量、个人待命/跟随投影及 HUD，并扩展真实双窗口 D1 进食、独立行动、长按释放和重连。固定提交 `9a11f2f8692b912162005e0cf073eb458c437abc` 的 [CI 52401420915](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52401420915) 七项全部成功；真实独立 GL 窗口、打包 Java 服务端、单机 D1 跨 JVM 读档均通过。候选 artifact 18093693063（187943630 字节，外层 SHA-256 `55a3248fe6dd2e723c2d643119b67c5c569f7864511d0af1e40e9c8706d7db4e`）。证明范围仅 D1 脚本输入和渲染，不是完整联机通关。先保留上述全绿检查点，绝不覆盖旧执行器分支。
- 候选交接工具只打包固定 Git tree、三种经哈希和结构检查的本地构建物、必要公开文档与有限报告。候选包无部署开关，不复制 Git 历史、机器私有日志、凭据或运行房间。
- 离线交接工具首次验证固定提交 `8e6a15f2df22951f3386d037d32a3e6163cf1b31`，[CI 52402333287](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52402333287) 三个防篡改/收据测试及实际完整 114046651 字节 Git 源码 ZIP 成功。此测试使用合成制品收据；正式三种真实二进制+源码候选整包由后续统一 CI 验证。

## 实际傻瓜交接候选（仅本地测试）

- 固定提交 `83fe0ac9d1fc1d69fe8428d891a67c25fb9d044d`，[CI 52403073765](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52403073765) 七项成功。真实 D1 双窗口持续行动、个人待命、同槽重连，单机 D1 重启读档，三种构建物均通过。实际整包 `TPD-coop-CANDIDATE-83fe0ac9d1fc.zip` 包含固定源码快照、实际 Android debug APK、桌面 JAR、Java 发行 ZIP、结构化 CI 收据、Agent 提示词与逐文件哈希；已按流式方式验证全部内容。内层 SHA-256 `ac8ab845100c4c36c526652f26d962ed757a1428a9b53e9cdc4c40ff652c4eb9`，GitHub 外层 artifact 18096355310（301329227 字节、SHA-256 `f03ecb75de71033f488c70d83553ea2d6c488622fd26fd2b9a8ccfeb9b9d42ee`，到期 2027-01-04T22:59:45Z）。无发布权限/无部署权限，无私有服务器数据。实际完整随机两人连贯主线、所有物品/职业组合及两 Android 实机仍未验收。
- 固定提交 `51e281276788e07262378774d0c6f4de7d475072`，[CI 52403943456](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52403943456) 真实两 LWJGL 图形进程测试成功：在已通过的持续行动、待命及重连基础上，通过实际分页背包菜单丢弃一份原生食物、队友移动并拾取，地面物消失、私人库存一次借贷、团队金币不变。不使用直接背包/地图/角色状态修改。单独 CI 不构建 APK，也不是完整主线通关。

## 无夹具的双图形客户端随机跨层验收

- 集成物品转移后的 `92ee9f35a3cc33b6ec1170c97e099a8508eb2fdf`（CI 52404523419）因 D15 女猎手召唤物存在越过严格封门边界的偶发寻路问题，未产出新的全绿候选。修复对召唤物漫游/寻路的封门约束，保留单机原行为。
- `00a4f4386227095331f5120e03d54ea3175d8c93`（CI 52408243716）：两独立真实 GL 客户端正常生成固定 seed 123456789 的 D1，第一席实际按搜索，发现原生隐藏门 433；其搜索两回合恢复被双方 HUD 投影观察到；两人通过原版战斗、真实楼梯菜单确认、保持各自角色与私人库存共同抵达 D2。该轮 D2 后续测试用过窄的地形选择器阻止继续，D15 同时发现视野可见但被实心墙阻住的零长度瞄准射线，故整体失败。
- **固定通过版本 `a175cef4f7d5701a497f01708fe7171f08930cb5`**，[CI 52409273783](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52409273783) 两项全部成功。修正 D2 测试对可通行出生房地形的选择（不修改原版生成），D15 联机瞄准只选实际原生射线路径可达目标，严守其封门边界。Journey job 162116971268 的原始日志确认：真实双 GL 自然探索、原版战斗、两席正常楼梯投票、同一英雄与背包保留、D2 实际再次移动；不摆放英雄、不清怪、不读隐藏地图、不注入物品。Boundary job 162116970819 验证多个独立 D15/D20 原生 Boss 夹具及重复回归均成功。单机原瞄准行为保持不变。
- 增加 `SEARCH` 权威输入，只接受无目标（-1）及数量 0；占用原生英雄搜索时间（2 回合或原版快速搜索天赋），实际 FOV/天赋/饥饿、发现与共享地图更新由原版 Hero.search 决定。没有额外行动时钟。原版教程对发现的限制仅保留于单机教程；非教程联机不受 headless 默认偏好影响。
- 以上是固定 seed 的 D1→D2 脚本图形验收，不是 D1→D26 全程实战、Android 真机验收或部署授权。后续全部候选整包必须新增此回归门槛。当前与先前历史候选留存，**仍未连接 VPS**。

- 固定提交 `89bb415d5728e1617464d762d0d55bb079d334d1`，[CI 52410138664](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52410138664) Journey 与 Boundary 全部成功（2/2）。独立 `CoopDartSearchSmoke` 使用生成楼层的真实门/陷阱进行隔离机制测试：第二席搜索造成原生 2 回合恢复、共享发现、队友自己的行动仍继续、无发现也消耗时间、无效目标/数量拒绝；真实 WornDartTrap VFX 优先 actor 伤害踩踏的第二席、原版陷阱失效、再次走过不重复伤害。原版单机飞镖动画回调未修改。可明确点击踩踏支持的激活飞镖类陷阱，跟随不会误踩可见激活陷阱，失效机关不再阻断路线。其余陷阱仍需逐类适配。独立隐私检查仅因新合成测试精确路径尚未在公开白名单而失败；审阅该测试后仅增加这一个明确公开路径，保留所有独立内容/历史敏感信息检查。集成后的新候选仍需完整 CI 验证。

## 统一候选与容器机制（2026-12-28）

- 固定提交 `146d986c808fe13ea3f1041cdc1d197cc361de6a`，[统一 CI 52410945347](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52410945347) 七项全部成功；隐私与候选收据/源码复核 CI 52410945341、52410945366 也通过。构建真实 Android debug APK、桌面 JAR、Java 服务端 ZIP，包内服务探针真实接入两个 loopback 客户端。真实双 GL D1 回合、物品丢拾、待命、恢复、重连，以及独立真实自然 D1→D2 搜索、战斗、楼梯、身份、私人背包、继续移动全部通过；单机原版 D1 新局/保存/新 JVM 读档继续移动通过。后期 D20–D26/返程仍为夹具原生回归，不是全程图形实战。
- [新版完整离线测试候选 artifact 18098148711](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52410945347/artifacts/18098148711)，301354268 字节、外层 SHA256 `3b4d9a13efb6c6aaacb5d0cf2a96118d76d1390c1bb372edbcf1685204116d67`，内层 `TPD-coop-CANDIDATE-146d986c808f.zip` SHA256 `b3c4a267e537738466ba55c0a86c55ee7b56abc9a42bd20d2a1da0e544cf5753`，到期 2027-01-04T23:53:04Z。仍仅供实际本地验收，绝无 VPS/发布权限、不含私有服务器资料。它带固定源码与真实三种发行物、哈希、回执和中文 Agent 交接材料。
- 独立容器分支固定提交 `0bdf466335e2ac743d698465315ce39130e95ffd`，[CI 52412275133](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52412275133) 成功，隐私 CI 52412274983 成功。原版开箱完成方法由单机操作回调与联机权威共用：普通箱、金锁箱、水晶箱、遗骸、诅咒骸骨召唤原版怨灵的隔离测试通过。未开箱不发布内容、开箱消耗真实行动、正确团队钥匙恰好扣除一次、开启后实际生成原物品 heap，金币通过真实拾取入账；原生财富戒指与怨灵的目标天赋改为实际相应英雄。原版容器图像取现有资产，不读取未开启物品。自然 D1→D2 双 GL 回归再次通过。真实游戏生成的各类容器逐层交互、墓穴威胁、后续任务仍需验收。

- 固定提交 `e97e7a8b8bd5c753b0e74377659efb737e7915e2`，[CI 52413026556](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52413026556) 完整成功（job 162129541031，隐私 CI 52413026538 通过）。除容器/搜索/飞镖独立测试及 D1→D2 自然图形回归之外，新增 `--journey --journey-depth 3`：两个图形客户端使用固定但真正原生随机生成 seed，通过 D1 与 D2 自然探索、各层新产生真实战斗伤害和实际楼梯投票，分别全新共享楼层 generation/stream、相同英雄 ID/职业、各自背包核对，并在 D3 继续原版移动和渲染。无权威夹具。此项替换统一候选的原有 D1→D2 图形跨层门槛；真实 D4 之后、Boss 全程实战和 Android 实机仍未验收。未访问 VPS。

## 下水道机关与 D4（2026-12-29）

`8b2e815383c4d75038f63219e9cc7ae5f191b193` 的 [CI 52414889703](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52414889703) 七项通过，真实自然 D1→D3 与容器回归纳入完整候选。[离线测试候选 artifact 18100436435](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52414889703/artifacts/18100436435)，内层 `TPD-coop-CANDIDATE-8b2e815383c4.zip` SHA256 `bfe68a92c67a8a599630352849a509e9b6a141adb6dc6492bbf232bdb5c51aad`，外层 SHA256 `593bf6e53f86b0259c403be609d9151d798ff14438700fa04a0936f858f852ef`，到期 2027-01-05T00:19:36Z。已实际下载并校验内外哈希及固定源码；非最终包，不得部署。

固定提交 `b177c914cf033af870a3bb754f44ab6afb832c6b` 的 [CI 52417812683](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52417812683) 成功（job 162145799431；隐私 CI 52417812528 通过）。十种原版下水道陷阱及真实接收端帧校验通过；自然两独立 GL D1→D4 通过，原版实际战斗、楼梯双确认、英雄/背包保留和 D4 继续移动，无权威夹具。此前 D3 因客户端危险位上限错误断线，现握手升级 v5，严格校验可见陷阱原版贴图与新危险位。新增全候选门槛；D5 及之后全局真实实战、Android 真机仍需验收。未连接 VPS。

- 统一 D4 门槛第一次 CI 52419278803 和隔离 CI 52419267330 捕获永久传送门的随机失效：普通传送可进入隔离房间，而永久锚点后续要求路径可通达。锚点改为同一可达区域内合法落点，排除门周围一格、激活陷阱及深坑；地面物锚点也遵守连通约束。后续传送尝试其他可用落点。独立本地 8 次重复触发均通过，仍须统一 CI。历史隐私检查在其他公开开发分支新增的 `CoopSewerBossSmoke.java` 上误拦（当前源树检查通过）；审阅合成夹具后在精确路径白名单中加入此文件，敏感内容及所有私有路径规则保持不变。
