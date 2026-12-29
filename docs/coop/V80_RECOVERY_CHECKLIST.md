# v80 恢复检查点与正式入口审计（非发布）

基线：`36978b111b5361b2c00c4fb7b0c4ce0df8f0fa57`（coop/development，v79，协议 73）。

## 状态与边界

本文件为执行器断线时的只读源码审计及恢复计划，不是生产改动、构建证明、可玩声明或部署授权。v80 四个本地工作树尚未统一提交，必须在环境恢复后先检查文件、Git 状态与日志，不能用本文替换遗失或不完整的代码。不要用公开仓库保存服务器凭据。未接触 VPS、现有游戏服务、自动交易程序。

- v79 两个运行 52600378857 与 52600366862 的九类正式 Gradle 回归任务（economy、classes-and-missile、princess-admission、late-game、friar-admission、wands、early-bosses、coop-items-and-economy、core-and-persistence）已报告 success；两条候选构建及 52600358077 的 candidate-build/scroll 也均最终 success。编译 debug APK、独立 Java 权威、桌面、打包服务器探针、真实两桌面 GL、受控完整生成地牢/终局 TCP/返程、竖屏 HUD/个人头顶血条/快捷栏、救援/观战/第6层商人召回、跟随、友伤、炼金、盗窃及独立 JVM 单机读档均有 CI 成功记录。自然 D1–D3 旅程、可选 D11 压力测试显示 skipped，未进行 Android 真机验证；不能把这些标记为已完成。以 Actions 实际步骤为准。
- v80 本地 Routine/HoneyComb 相关五个生产文件 Java8 target 编译通过；完整测试写入命令中断，必须检查是否已实际写入并重编运行。未证明正式双席行为。
- v80 Bomb/Chaos 工作树：修改的 10 个生产文件编译通过，尚无双席真实运行、存档、TCP。
- v80 MAGIC 投掷：生产文件编译及 seat0 Actor 定向测试通过；seat1、跨 JVM 和 TCP 未完成。
- v80 ReclaimTrap：八种普通陷阱来源适配初稿，未编译；物理捕获、释放入口及 RapidWaterfall NEW_TRAP 联动未完成。
- 本分支仅新增本审计文档。勿将本分支作为交付压缩包的发布 SHA。

## 正式入口盘点

由固定基线 `HeroClass.java` 的枚举及 armorAbilities、`CoopGeneratedRun.supported`、`CoopParty.portedSubclass` 和 `portedArmorAbility` 逐项核对；这是静态入口统计，不是测试通过率。13 主职业中 9 已准入，24 专精中 11 在白名单，但实际开局可选主职业能到达的仅 10。36 个职业-冠技选项中 19 在能力白名单；实际开放主职业可到达的仅 12。Ratmogrify 在 FREEMAN 与 RATKING 分别计一个选项。未注册到当前实际固定天赋池的旧枚举不能为凑覆盖率而强行启用。

| 原版职业 | 生产开局 | 专精：当前白名单 / 原版选项 | 冠技：当前白名单 / 原版选项 |
|---|---|---|---|
| WARRIOR | 开放 | BERSERKER / BERSERKER、GLADIATOR | HeroicLeap、Shockwave、Endure / HeroicLeap、Shockwave、Endure |
| MAGE | 开放 | WARLOCK / BATTLEMAGE、WARLOCK | ElementalBlast / ElementalBlast、WildMagic、WarpBeacon |
| ROGUE | 开放 | ASSASSIN、FREERUNNER / ASSASSIN、FREERUNNER | — / SmokeBomb、DeathMark、ShadowClone |
| HUNTRESS | 开放 | — / SNIPER、WARDEN | — / SpectralBlades、NaturesPower、SpiritHawk |
| DUELIST | 开放 | CHAMPION / CHAMPION、MONK | — / Challenge、ElementalStrike、Feint |
| CLERIC | 开放 | — / PRIEST、PALADIN | — / AscendedForm、Trinity、PowerOfMany |
| FREEMAN | 开放 | FREEMAN / FREEMAN | SalesContract、Ratmogrify / SalesContract、Ratmogrify |
| SLIMEGIRL | 关闭 | — / WATERSLIME、DARKSLIME | SpringSpell、RapidWaterfall、MadSlime / SpringSpell、RapidWaterfall、MadSlime |
| NINJA | 关闭 | TATTEKI_NINJA / TATTEKI_NINJA、NINJA_MASTER | Decoy、SpiderJar、OneSword / Decoy、SpiderJar、OneSword |
| DM400 | 关闭 | — / AT400、AU400 | — / Routine、Discharge_Gas、HoneyComb |
| PRINCESS | 开放 | RUNEMAGE、COMBATMASTER / RUNEMAGE、COMBATMASTER | MarchForward、TabooMagic、KingBlade / MarchForward、TabooMagic、KingBlade |
| FRIAR | 开放 | ALCHEMIST、PIOUS / ALCHEMIST、PIOUS | ReasonDose、ConcentratedPotion、HolyPrayer / ReasonDose、ConcentratedPotion、HolyPrayer |
| RATKING | 关闭 | — / KING | Ratmogrify / Ratmogrify |

生产放行不是把列表数字改成满值；每项必须在真实 Actor 逻辑、私有所有权、时钟、合法目标、双方许可、实际网络和跨 JVM 持久化等测试通过后才解除门禁。旧职业的 GLADIATOR/BATTLEMAGE/SNIPER/WARDEN/MONK/PRIEST/PALADIN 及冠技缺口也属于最终目标，不能因其主职业已开放而遗漏。

## 恢复 v80 的顺序

1. 检查本地 `candidate-cache/working/remote-current`（v79 本地 9126f2c）和 `v80-bomb-chaos`、`v80-projectile`、`v80-reclaim-trap` 的未提交状态。先看现有文件和日志再重执行中断命令；各小组独立变更需逐一核验及合并冲突，不覆盖旧修复。
2. Routine/HoneyComb：真实 D20 Crown pickup/独立装备与分配；实际 Routine 50 基础充能、英雄能量、4 单位行动恢复、3 预过载、原版持续式、双倍移速/攻速、个人减伤、自己及本人无人机保护，队友时钟不被征用。Mob TERROR_MACH 由怪物当前真实 FOV 决定当前合格过载目标、保留原版每怪物一次冷却；同时出现按最近距离和 Actor ID 确定。HoneyComb 90 基础充能、20 原版时间，真实无人机死亡只给主人恢复生命、延长 buff 与再充能；倒地不能绕过救援。双席实际测试、正常和恶意输入、存档独立进程、TCP、UI 投影；原版单人分支不变。
3. Bomb/Chaos：物理蓝图 10/11、既有 0–9 编号保留，mask 范围 0–2047；真正 Bomb fuse、死亡原生爆炸、本来所有 Hero/Drone 不受直接伤害、附带友伤守卫、普通地形和堆处理、无法安全引爆时明确阻止或记录解除（不能悄悄删除逻辑）；Chaos 八向及嵌套随机原生结果、合法位置/实际怪物生成、同源归属；原型机真实替换、跨层及存档，不能借用另一人的卷轴、物品或指令。
4. MAGIC：同一原版物理命中和独立 MagicAugmentDamage 魔法包、精确实际攻击来源及致死归属、抗魔、原版时间、私有等级/数量/耐久/诅咒不泄露。保持已审核可见附魔的许可边界。双席、同意撤回、网络、跨 JVM、原有负例更正严格依据真实行为。
5. ReclaimTrap：物理法术捕获耗原生 2 次 spendAndNext（2 时间），释放耗原生 1 次行动/1 物品，保持 TRAP_MASTER 实际返还逻辑。安全审计陷阱 Gripping/Ooze/Toxic/Confusion/Corrosion/Chilling/Burning/Alarm 等逐项验证，不盲开所有危险类型；个人道具、FOV、真实失效/保存、两席归属及友伤。RapidWaterfall NEW_TRAP 随真实清除普通陷阱触发原版随机规则、3 上限、真正掉落，并验证生成物品的真实捕获/释放。不通过凭空发物品替代。
6. 统一协议版本及新字段（不要各分支重复 bump），全部源码 Java8 target 干净编译，更新 Gradle 独立定向入口、旧回归、UTF-8 消息资源检查、隐私检查、局部复测无失败、整合双 TCP、候选正式 Gradle/GitHub Actions。只有验证后才推进 coop/development；不要将未验证测试覆盖视为事实。

## 接下来的职业准入优先级

### SLIMEGIRL

- `HeroClass.initSlimeGirl` 与 `startingItems`：STR9、HT25、SpearOfConqueror、绑定 SlimeArmor、2 SlimeBall/快捷栏，真实新建双席及混合席位。原版基础 tier1 RESILIENT_MEAL/LIQUID_ARMOR；tier2 TOUGH_MEAL/SLIME_GREENHOUSE/ENERGY_ABSORPTION；tier3 ORIGINAL_MONSTER；两专精各三项与三个冠技已有专项适配，NEW_TRAP 仍是主要门禁缺口。原版定义但未注册到固定实际池的 LIQUID_PERCEPTION、WATER_WAVE、NATURAL_AFFINITY、QUALITY_ABSORPTION、EMPOWERING_LIFE 不凭空恢复。
- 真实两席角色建立、实际 D10 面具各自选择 Water/Dark、D20 Crown 三技能、实际绑定护甲/原版升级与材料、两真实客户端/保存/重连、原版随机整局及旧职业交叉，使用受控测试夹具加速但不跳过核心动作。v79 的 `SlimeBaseSpringSmoke`、`MadSlimeSmoke`、`RapidWaterSmoke`、`WaterSlimeSmoke`、`DarkSlimeSmoke`（及 TCP 对应类）已有基础。加入双真实 SLIMEGIRL 及混合席位的一致性验收、检查旧明确“门禁关闭”断言。

### DM400

- v80 后先补 `items/weapon/missiles/DamageGear.java` 的 AC_FIX：实际 2 枚 starter，原版 self heal `min(ceil(durability/durabilityPerUse()), owner.HT/2)`、只分离消耗一个、耐久复位、耗 1 原版回合，保持满血原版许可行为；私人道具动作与 owner modifier、对方物品句柄拒绝、双方视图/时钟、存档。
- `Discharge_Gas.java`：原版 35 护甲充能、1 单位时间、本人可见敌人路径 volume5、碰撞格 `floor(50*(1+1.15*OVER_TIME))`；该气体类继承 ToxicGas 但父类只为 exact ToxicGas 执行其伤害，DM400Gas 原版伤害为 1+depth/5+DEADLY_GAS，所有 Hero/Drone 本来免疫。利用 OwnedCloud 分格 proven owner，混源格只计原版基础伤害且不冒领；本人清理负 buff（AllyBuff/LostInventory 除外）、本人 Haste 2×DISCHARGE_HAPPY。真实两席、本人 LOS、实际气体 Actor、重叠、死者/重连/保存验证，严禁两次伤害、主角全局读取和错误友伤。
- 固定职业池 MARK_MEAL/TARGET_TARGETING、OVER_MEAL/RECOVER_CHARGE/BODY_REINFORCE、QUICK_TOOL 已有测试；AT400/AU400 各通常三项；替代 OVER_CODE/TBM/EFFICIENT_ORDER/ROCKET_FIST/BIG_FIST 等未注册不可凭空开放。真实双 DM400、混合角色（tool 与两枚 gear、私人 quickslots、无普通武器情况下的原版拳击、INORGANIC/原版 HT、actual owner hunger）、真实 D10 AT/AU、D20 冠技及每物品跨 JVM/TCP。FLESH_PARTS、HELLO_WORLD、FAST_ESCAPE 等替代机制若证实有合法取得路径再逐项实现。

### NINJA

- v79 真实固定池、两专精及三个王冠的天赋表已在白名单，主职业和 NINJA_MASTER 门禁仍关闭。v80 普通弹药 MAGIC 不等同 Tatteki MAGIC。
- `items/weapon/Tatteki.java` 原版装填任意真实 Bomb 子类，Tamaru 弹实际保留原子类、委托枪的 proc、damageRoll、enchant、delayFactor。当前 co-op 精确普通 Bomb，排除所有附魔和 MAGIC，实际开火创建普通 Bomb。原版 ScrollOfEnchantment 可选择 Tatteki，现 co-op stoneEnchantTarget 仅允许 MeleeWeapon/armor。StoneOfAugmentation 普通 UI 不选择 MAGIC，Tatteki 直接继承 Weapon 的 weaponTier 为 0，因此原生 MAGIC 额外命中并不适用：不得自行增加伤害。下一批从实际装填的一个已审核 Bomb 子类及已公开可审计附魔开始（SmokeBomb/Firebomb/FrostBomb 按实际危险来源验证），真实石/卷轴目标、实际载荷类/爆炸/伤害时间及 KUNIKUCHI、独立 reload 和许可信号。Tamaru 的原版附魔和 Crystal 耐久缺少完整路径，Crystal 继续门禁；保持存档实际载荷类型/1、3、5 颗数，原版 SOKO reload，爆炸后重新解析当前目标，倒地不执行第二次射击；不能仅去许可 guard 或改用普通 Bomb。后续普通投掷正附魔余项、诅咒、升级套装转移保持逐项守卫，Projecting 的瞄准纯查询不得消费 ENCHANT_MEAL。
- USE_ENVIRONMENT 还需审核 CorrosiveGas、EternalFire、SmokeScreen、StenchGas、Web、Miasma 各实际变体、Tengu.FireBlob 等候选；SmokeScreen 与 StenchGas 可优先；CorrosiveGas 强度须保留原生逻辑，不能人为复制强化。测试 rank1 Fire→原版3 FireImbue，rank2 原版周围非火/电捕获储存，rank3 Electricity→原版 buff；双方不同类型、存档精确类型列表，实际命中释放30、空水格释放10，未命中保留原版待发状态，反复同类储存无复制。逐项真正捕获、消耗、释放与实际归属、免疫、隐私，冲突/危险格/混源与友伤。传送在原版安全合法位置和可见目标验证；不可用任意落点绕过锁门、陷阱、跨层或者队友许可。
- 真实两席 Ninja 同类与混合席位，真实主线 D10 Mask 两专精、D20 Crown 全三、D25/返程和保存/TCP/真实图形菜单。正式门禁不能因诊断 overlay 通过而等同开启。

### RATKING（最后开放，不属于简单一项）

- `HeroClass.initRatking` 462–482：布甲及 BrokenSeal、原版 MagesStaff(WandOfMagicMissile)、CloakOfShadows、SpiritBow 实体及原版三槽；现有独立 owner 入口可复用但必须两席及 RATKING/ROGUE 共用斗篷神器生成池的条件实际验证。Ratmogrify 是唯一当前原版冠技，ClassArmor.upgrade 的 RATKING 走原版 WarriorArmor default；保留行为直至确认上游规则。
- `HeroSubClass.is` 72–74：KING 对所有较早 enum 自动为真，包含 NONE。影响 Hero.talentPointsAvailable、className、native 子专精逻辑以及 Combo、SniperMark、Staff/Wand、移动、攻击、承伤；co-op 入口大量使用精确枚举判定。不能直接开启 KING，也不能为了通过测试偷偷关闭其实际原版复合能力。先确定上游原生等级与别名 bug 的兼容策略并记录。
- `Talent` 5571–5575 的 RATKING T2 原版 switch fall-through 仍追加 FRIAR 三项，当前非 FRIAR 的三项 co-op 被拒；真实别名效果与许可要逐项审计。Hero 635–680 现有四 T1、五 T2、前八 RK T3 有实际别名，剩十二组缺实际映射；Talent 5843–5852 是二十组定义。不可仅凭名称猜测映射或把未运行天赋判为通过。
- D10 原版 Mask choose （TengusMask 136–151）由于 KING.is 同时赠 Tatteki 和 RitualDagger，CoopParty.completeSubclassChoice 现在只处理 exact TATTEKI_NINJA/PIOUS。Hero.ensureSubclassBuffs 844–883 同时引入 DarkHook、Ninja_Energy、MonkEnergy、FightStance、Reason 等。需要事务性个人背包容量/赠送一次、全部实际随身 Buff、正确多能力 UI；其余职业精确枚举动作实例归属要逐项完成。
- 顺序：起始组合和低阶真实别名 → 其余原版各专精准入与所有主动动作 → KING 真实转职和复合技能/完整三级策略 → D20 Ratmogrify 及实际独立存档、双 TCP、真实客户端与全流程。保守保持入口关闭。

## 最后不能省略的交付核对

- 原版已开放主职业的实际剩余专精、王冠、随机正常获得的道具和通用天赋，全面按矩阵逐项覆盖，而不是只数开局可选职业。
- 本地两独立真实图形客户端及 Android 构建/实机；分数回合、时停、长按个人等待/双确认快速等待、多回合恢复、HUD、原生动画/临场友伤、完整随机楼层 Boss、终局、返程、经济、救援、断线与读档、单机回归。
- 正式固定提交及实际二进制哈希、构建证明，最终一键交接与回滚包（不嵌明文凭据，配置私下提供），由另一个 agent 执行部署。不得把当前候选、诊断门禁或本文作为完成交付。
