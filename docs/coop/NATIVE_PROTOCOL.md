# 原版 Java 联机协议（v94 集成候选，本机开发验收）

当前联合候选的客户端与服务端必须同时使用握手版本 **82**；v81 或更早不互通。下文历史检查点、旧版字段和能力记录仅供演进追溯，不是当前版本完整支持清单。

**不是正式发布或 VPS 部署说明。** v1 Python 试炼保持独立。v2 已从原版真实随机关卡及双角色 Actor 调度器输出真实 TCP 状态，已验证首层独立双桌面 GL 客户端及 Android debug APK 构建；仍需实际 Android、完整原版界面、职业行为、持久存档覆盖及全流程验收。已有本机 TLS 运输层测试；当前禁止正式公网部署。

## v79 扩容修复

两个角色均拥有原版五类扩容容器（每类 19 格）及普通背包（25 格）的受控、合法满包测试，可生成约 434 KB 的本人状态包。旧 256 KiB 响应限制会断开连接；v79 扩大响应边界而不放宽 8192 字节的客户端请求上限，并拒绝过长或无效 UTF-8 帧。私人背包仍按认证槽位分别投影。未将上述受控测试等同于自然通关或 Android 实机验收。

## v80 生命之井与个人水袋

沿用原版定向投掷时间及原生生命之井 Blob。个人水袋不开放普通交易或丢弃；仅可投向本人视野内无遮挡、无占用的有效生命之井。填充后的同一物理水袋落在井格，保存原主人 Actor ID，其他玩家不能拾取；本人必须走到该格拾回。此权限与原先要求可丢弃的通用投掷元数据不同，因此客户端与服务端版本同时升至 80。其他魔法井物品仍需专项检查。

## v81 复活十字架
- 正式客户端新增本人背包的祝福确认：仅未祝福的实际自有 Ankh、至少 20 滴本人露水、原版一回合；队友不能操作私有物品句柄，祝福不重复扣水。即使水袋容量经天赋扩大，费用仍为原版 20。
- 原版未祝福十字架可投进真实生命之井，井水耗尽并祝福同一件实物，在地上由任一玩家拾取。普通十字架可在两席之间物理转移；无自动复制。
- 原生致死 Hero.damage/die 优先消耗本人受祝福十字架，恢复四分之一生命并获得原版短暂无敌，否则进入现有队友救援；未祝福十字架的单机死亡选择窗尚未移植为双人死亡选择。协议增加私有祝福状态/操作，不得混用 v80 客户端。

## 联合候选新增原版机制（协议仍为 81）
- 战塔原生施工：楼层持有施工预警与实际伤害的权威时间点，两席同一事件顺序、私人视野裁剪、取消自动化、存档/返访。非主流塔层仍未开放公共入口。
- 分身复制装备的原生爆破、加压诅咒：实际原版炸弹物理实体和喷泉水域、击退、来源归属和队友伤害规则；危险且未审计的落点不能通过诊断开放。
- 元素斩的 Heavy/Wayward/Polarized/Grim/Sacrificial/Friendly 原生分支已增加本人效果、实际小数时间、真实伤害与队友伤害策略的诊断；不开放尚未审完全部附魔、诅咒和特殊落点的皇冠入口。
- 上述受控测试不等同于完整随机原版内容、安卓实际双机或正式交付。新增独立 CI 并纳入统一候选检查。

## v89 集成候选补充（协议仍为 81）

- 本人实际普通、可转移、未堆叠的武器、护甲、戒指、法杖，可经原版投掷时间投向本人可见、无遮挡、无占用的有效魔法井。觉察之井鉴定同一装备实体；生命之井按原版逻辑净化。未鉴定装备不在 UI 暴露未知诅咒。禁止特殊投掷覆盖、独有装备和无效落点，井水一次性消耗、装备留在地面。双挑战组合沿用原版生命之井限制，不提供挑战漏洞。
- 分身 Overgrowth：原生 11 种默认种子、实际反应 Actor、物理来源及存档。元素斩 Lucky、Corrupting、Eldritch、Dazzling、Annoying 采用原生触发和私有归属；修复元素斩专用献祭归属污染普通武器原生自伤的回归。
- 战塔 CHAOS：原生 TALENT、SPAWNING、FORESIGHT、FURY 正负事件、半回合时钟、本人法杖能量、楼层生命周期和存档；负面 FURY 的完整原版随机池保持不变，当前仅验证 MassInvuln、Levitate、HealthTransfer、Alarm 及不触发。其余效果需逐一适配，战塔公共进入门禁未开放。
- 失落背包地面实体具备真实所属 Hero，其他人无法操作；个人 LostInventory 私有句柄、两个独立实体、跨进程恢复和实际 TCP。未祝福十字架的死亡选择、保留物品流程和完整重生尚未开放。
- 增加原版动作/存档/真实双 TCP 专项 CI。以上仅限受控测试，不能作为生产发布或 Android 真机完成的依据。

## v90 集成候选补充（协议仍为 81）

- 失落物品保留阶段的原生选择（目前仅受控测试）：0–2 件物理物品，绑定到实际 Hero；保存/恢复、堆叠拆分、饮食、升级卷轴、武器/护甲/戒指、普通及嵌入魔杖法杖、灵能弓的原生使用和装备切换。以前锁住的原生装备不能被覆盖；锁定期间不能普通丢弃/投掷。拾回所属地面标记后，真实物品和充能 Actor 恢复。未祝福 Ankh 的正式死亡复活选择、跨层及其他复杂原版能力仍未开放。
- 战塔延迟负面 FURY 增加原生 SelfOoze 与 RandomTeleport 两次席归属、真正怪物攻击来源、自身/目标的原版传送选择、已同意/撤销队友效果、存档及双方 TCP 同步。危险未审计落点直接拒绝，而不是偷偷改抽其他目标。原版完整随机池和未审计效果门禁仍保持。
- 在 v89 联合底座上重跑 112 次 JVM/TCP 调用，覆盖上述两组、原有失落背包与魔法井；全部返回成功。这些是隔离受控测试，不等于全量正式构建、安卓实机或全部内容验收。

## 本机启动

每个房间单独一个 JVM，由一个权威线程持有原版 `Dungeon`、`Actor`、两个真实 Hero 和访问过的关卡。监听地址固定 `127.0.0.1`，默认端口 27182；开发时可换空闲端口。启动前配置两个不同的 32 字节随机 token，使用独立环境变量传入（不应持久写进源码、文档或服务端日志）。

```bash
export TPD_NATIVE_SLOT0_TOKEN="$(openssl rand -hex 32)"
export TPD_NATIVE_SLOT1_TOKEN="$(openssl rand -hex 32)"
./gradlew :core:runCoopNativeServer -PcoopPort=27182 -PcoopSeed=123456789
```

可选 `-PcoopRoom=/absolute/isolated/room`、`-PcoopHero0=WARRIOR`、`-PcoopHero1=MAGE`。原离线执行器曾无法下载构建器；现 GitHub Actions 已使用 JDK17/正式 Gradle 构建 Android debug、桌面及独立 Java ZIP，并通过实际 TCP 探针。入口类也可使用已正确编译的全核心运行时 classpath 直接运行：

```bash
java -cp "$TPD_CORE_CLASSPATH" \
  com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer \
  core/src/main/assets /absolute/isolated/room 27182 123456789 WARRIOR MAGE
```

## TCP 消息

- 每条完整 UTF-8 JSON 对象以 LF 结束；客户端请求 8192 字节上限，v79 服务端原生响应 1048576 字节上限（1 MiB，含 LF；旧 v1 的独立通道仍为 8192 字节）。禁止重复键、嵌套请求字段、非整数输入。最多 6 个连接（仅两个已认证槽位），每连接限速 100 消息/秒，认证 5 秒、无合法完整请求 12 秒超时。输入队列 128 条，单连接发包队列 64 条且有 16 MiB 字节预算（包括在途包）；客户端原生接收队列也有 16 MiB 字节预算。溢出断开；权威双方响应在存档与发送前预编码和校验，超限停止推进并保留旧的完整检查点。网络线程绝不调用原生 Actor。单机兼容旧版 v1 的 8192 字节接收限制。
- 首包允许 ping；身份认证必须发 `hello`，`protocol:80`、`slot:0/1`、该槽的 64 位十六进制 token。两个 token 不可相同，固定时间比较，禁止用一个 token 占另一个槽位或顶掉当前连接。认证成功收到 `welcome` + 本人 `snapshot`。身份成功后 slot 只取自连接，不能由后续输入指定。
- 心跳 `{"type":"ping","nonce":1}` → `{"type":"pong","nonce":1}`；不计游戏回合。原客户端 RTT 每两秒采样，六秒过期。
- 动作格式：`{"type":"input","stream":"当前地图流ID","epoch":0,"sequence":0,"kind":"WAIT","cell":-1,"quantity":0}`。序列号按已认证槽位单调递增。流 ID 阻止上层旧动作，世界 epoch 阻止模式/断线/楼层变化前的旧动作。客户端不得提交金币、伤害、血量、坐标状态、物品实例。来源/目标句柄与数量按现有 Actor 约定，具体检查由权威队伍执行。
- 返回 `input_ack` 的 queued 仅表示通过输入边界，进入真实调度器的待执行动作，而非动作实际成功；执行失败会发送该槽的 `action_rejected`，已结算事件在 `frame` 中。自动等待、跟随、楼梯确认可能生成同修订号的 `snapshot`，不能当作新增动画。
- `snapshot` 是当前完整私有视图，可同修订号刷新暂停/epoch/确认状态；`frame` 是提交后的完整顺序视图，修订每次 +1。地图更换使用新 stream 与更大的 floorGeneration，重置修订号。缺帧发 `{"type":"resync"}`，不重放历史动画。客户端只动画已接受的顺序事件，完整 snapshot 直接重置视图。
- 共享已探索 terrain（未知为 -1、暗门/暗陷阱保密）、teamFov、可见角色/怪物/地面物、共享金币/凭证/钥匙/商店公共报价、生命/观战/回合/恢复/贡献数据。个人 FOV、镜头 FOV、槽位背包句柄、个人商店报价与本人输入序列只发给相应槽位。三个 FOV 采用每格一位的 0/1 字符串。断开存活角色暂停调度，LOST 观战者断线不暂停。重连使用同一个 token，拿到当前完整视图和 lastSequence 后从下一序列继续。
- `status` 为 PARTY_FAILED、NATIVE_STOPPED、NATIVE_FAILURE 等终止状态。原生未移植路径异常时权威停止推进，不尝试重复 partially applied 动作或发送未确认失败状态；正常团灭终态仍可用 snapshot 查看。

## 已验证与限制

`CoopNativeNetworkSmoke` 在同一测试 JVM 中用独立权威线程和两个实际 Java TCP 客户端，真实随机首层测试错误认证、地图一致、隐藏物品句柄、真实移动、陌生物品句柄拒绝、真实饮用、私有输入序列、断线暂停、同房间重新认证与 RTT。药水使用明确物品夹具；不等于实际从首层一路通关。v1 Java TCP 与 RTT 回归通过。

当前已支持 WARRIOR/MAGE/HUNTRESS/ROGUE/DUELIST/CLERIC 基础职业；完整原版 GameScene 渲染/触摸、所有原生动作、主线全面 Boss、完整存档覆盖及实际公网部署尚未完成。正在开发，不应替换已有 VPS 上任何服务。

### 客户端画面所需投影补充

地图帧提供原版楼层的 `tilesTexture`、`waterTexture`（客户端只能从本地明确允许的资产表选择，不能加载服务端任意路径）。角色实体提供可见职业、等级、护甲阶数、怪物精灵类的短标识及敌对/阵营信息；精灵短标识用于客户端白名单匹配，不能直接反射加载任意类。每个槽位独立收到本人的力量/经验数据和背包显示名称、明确已知的等级、已鉴定诅咒状态；未知诅咒始终隐藏。等级展示使用物品已知原生等级，避免为了绘制 UI 去重复采样某些有随机副作用的临时强化函数。

### 原生联机客户端（当前开发检查点）

主菜单“双人联机 → 原版地牢联机（开发版）”进入 `CoopNativeScene`，不更换 `Dungeon.hero`，不加载本地随机副本，不使用旧试炼的格子数据作为真实地牢。仅投影协议 v2 已提交的地图、生命、物品与个人视野。原版本地贴图白名单与 92 种原版怪物首帧匹配；未知精灵使用明确的色块占位，不进行反射加载。共享探索区在个人视野之外变暗。收到修订连续、可见且相邻的移动事件时使用短插值；完整 snapshot 丢弃旧插值，不重复播放事件。高负载时合并画面，不保证每一个世界事件均动画播放。暂未使用完整原版 GameScene 的攻击特效、陷阱、自定义 Tilemap 或所有怪物状态动画。

UI 支持本地端口和槽位令牌、个人短按等待 / 长按待命（松手停止）/ 明确跟随 / 取消、探索区域已知地形寻路，战斗只发送单步/攻击请求、楼梯双人确认、拾取、本人背包装备和已适配药水卷轴、商店购买/出售、战报、倒地救援、商人召回、观战镜头和 RTT 读数。输入 ACK 不等于已执行：普通动作等待同槽权威事件或拒绝；自动模式、楼梯票属于即时输入状态。离开前台发送取消，服务端仍是唯一回合来源。已通过真实独立桌面 GL 首层操作验收，Android 实机、完整 UI 布局与操作手感、更多精灵/地形表现、所有原版物品、职业、Boss 仍需开发和验证。

历史与当前实际回归：全量 Java 主源码手工编译通过、`CoopNativeNetworkSmoke`（真实 TCP 首层）通过、`CoopNativeProjectionSmoke`（纯地图寻路）通过。原执行器曾网络受限；统一 CI 已通过正式 Gradle 编码、APK、桌面和原生服务端构建。仍请本地构建 agent 使用固定提交和真实环境复核，不准绕过编码验证。

### 持久化

正式服务端 CLI 默认启用原子房间检查点，详见 [ROOM_PERSISTENCE.md](ROOM_PERSISTENCE.md)。成功结算帧先保存再发布；重启新 stream、增加 generation/epoch，序号和已结算游戏时钟不重置。已有房间不可使用不同 seed 或职业覆盖。


## 原版法杖动作扩展（同一开发检查点的客户端/服务端必须匹配）

- `ZAP_WAND`：`cell` 是本人背包中普通法杖或法师魔杖的私有句柄；`quantity` 是服务端地图目标格索引，不是次数。提交格式与其他定向原版动作相同。
- 本人 inventory 新增 `zapAllowed`、`wandChargesKnown`、`wandCharges`、`wandMaxCharges`；未知充能的两项数值均为 -1。句柄仅本人可用，绝不作为双方事件的目标。
- 已结算施法事件 kind 为 ZAP_WAND，targetCell 仅在队伍视野内有效，targetId 为 -1，双方同 actionId；和其他恢复事件一样，恢复起止时间以原版 Actor 为准。客户端按其 renderFov 决定是否显示光迹。snapshot 不重放历史光迹。
- 权威动作、受支持类型、测试与未完成原版机制见 WAND_AUTHORITY.md；不代表完整施法、诅咒或全部职业已适配。

### 范围及支援法杖投影

- `inventory.zapAim` 仅支持且已知的法杖出现：ENEMY（可见敌人）、CHARACTER（可见活动队友、友军或敌人）、GROUND（可见非自身目标格）。本人视野和真实效果仍由服务端校验。
- `event.castTrace` 是仅在当前接收者实际渲染视野中的原版权威施法轨迹边，扁平的 [from, to, from, to, …] 整数序列，最多 512 个整数；`castColor` 是色彩提示。完整快照的轨迹为空，禁止历史施法重放。触发动作身份、序列和 revision 规则不变。
- `hazards` 是接收者 renderFov 内真实 Blob 和 Boss 预警的稀疏 [cell, bitmask, …] 整数序列。bit 1 腐蚀、2 火焰、4 毒气、8 麻痹、16 冰冻、32 蛛网、64 诅咒火焰（与普通火焰分开）、128 天狗刚生成的毒镖陷阱短暂预警、256 天狗火浪、512 天狗电击区域、1024 天狗炸弹原生爆炸范围，允许共存。天狗陷阱预警按权威时间持续两单位，消失后不主动公开隐藏陷阱。换场重置原版已探索/已映射状态时同步丢弃过期地形。每个格至多一项；客户端仅画地图状态，不扩散、不自行计算伤害。视野外格不发布。

- `event.displacements` 是权威动作提交时的真实强制位移三元组 [actorId, from, to, …]，不超过九组。仅双方端点都在该接收者 renderFov 时发布；无位移或重连完整快照发布空数组。不用于重新计算伤害、位移或时间，也不接受客户端提交。协议 v2 的兼容增量字段，老投影可忽略。当前冲击波使用原版击退落点及撞击结算，图形客户端进行暂定的 0.18 秒插值，未完成真实设备画面验收。

- `plants` 为当前接收者 renderFov 内的真实植物 [cell, nativeSpriteIndex, …] 扁平整数序列。每格至多一项，客户端按原版区域 terrain-features 纹理第 7 行原版植物索引绘制；离开个人视野时不发布当前植物状态。此字段是兼容增量 v2 字段；不能通过客户端请求提交植物生成。Lotus 实体按原版 LotusSprite 且 `summonOwnerSlot` 标识真实所有者。图形渲染尚未设备验收。

### 女猎手灵能弓

- `SHOOT_BOW`：`cell` 为本人背包内真实灵能弓私有句柄，`quantity` 是本人可见地图目标格，不代表箭数。本人 `inventory.bowAllowed` 标记当前可进入瞄准；点选空地或可见敌人，服务端再次校验视野、真实弹道、攻击保护、物品归属和英雄状态。
- 友军或墙阻断的普通弹道、目标不可见、伪造句柄或不支持的复杂特殊射击不消耗游戏时间。不发放或消耗实体箭、不会改变近战武器槽。双方同一 actionId，输入序号仅发送给执行者；目标格按接收者个人视野过滤，castTrace 沿用已有的可见轨迹边格式，完整 snapshot 不重放。
- 实际命中、伤害、原版弓耗时与可用攻速修正、个人鹰眼空地侦查以及水晶附魔磨损由权威端结算。客户端当前用绿色箭迹反馈，非完整原版飞箭动画；完整弓技能、特殊连射、职业分支和真实设备仍需验收。两端使用同一开发提交。

### 盗贼暗影斗篷

- `TOGGLE_CLOAK`：`cell` 为已穿戴的本人原版暗影斗篷私有句柄，`quantity=0`。本人 inventory 新增 `cloakAllowed`、`cloakActive`、`cloakCharge`、`cloakMaxCharge`。未鉴定时充能数字为 -1；不可使用状态不展示动作。开启需要原版一个行动时间，手动解除无需额外游戏时间但仍提交一次权威事件；原版持续耗能、等级经验、被动充能和攻击解除以实际本人 Actor 为准。
- 双方可见英雄的 buffs 可反映 cloakStealth，本人物品充能及句柄仅本人收取。拒绝错误句柄、魔免、空充能开启及不支持的分身天赋。重启精确恢复主动隐身和被动充能 Actor，不复制其中任一个。不代表其他神器、匕首之外的投掷武器或所有盗贼技能已适配。

### 普通实体投掷武器

- `WEAPON_ABILITY`：cell 为本人的已装备原版武器私有句柄，quantity 为个人视野内的敌人格。当前决斗家刺剑及五种长剑系斩杀技能已迁移；实际攻击、突刺落点、原生充能和免充能连斩由权威引擎结算。背包的 abilityAllowed、abilityCharges、abilityMaxCharges、abilityPartialCharge、abilityCost 仅对物主公布。即时斩杀回执不消耗世界时间；非即时的原生攻速债务投影为持续动作。目标格按接收者视野过滤，断线重连的全量快照不重放动画。
- `THROW_MISSILE`：`cell` 为本人背包内已支持的物理投掷栈句柄，`quantity` 为目标格（不是数目）；每次调用只分离一个真实物品。新增 `inventory.missileAllowed`、`missileDurability`、`missileUseCost`。未知耐久或非有限数值不发布为可显示次数。
- 权威校验本人视野、目标、目标格安全性、原版普通射线、角色/物品身份与当前合法行动。友军、伪造句柄和被阻挡射线拒绝，不消耗本人回合或实体物品。原版命中、耐久消耗、落地、嵌入 PinCushion 和掉落回收正常使用；只有自己可见原版轨迹、接收者目标格、同 actionId、本人输入序号。
- 原版投掷伤害/耐久采用真正执行者的神射戒指和天赋；手里剑移动后零耗时、投石/投棍/投锤即时拾取保留。已鉴定、未诅咒、无附魔基础级的十一种普通投掷武器可使用；其他特殊投掷、升级/附魔投掷、连射/幻影射击、特殊陷阱和复杂技能仍未迁移。两端必须匹配提交。


## TLS 传输（阶段 26）

原有本机明文方式仅准绑定回环接口。可选 TLS 监听支持独立 PKCS#12 单私钥证书，TLS 1.2/1.3，非回环无 TLS 拒绝启动。密钥库密码、席位令牌不放进命令行，客户端要求经过核验的 SHA-256 指纹，不会自动接受证书。原有 v2 JSON 帧、限流、权限检查与持久化格式不变。两真实 TLS 客户端定向测试和原有明文回归均通过；尚未实际测试 Android TLS 环境或远程链路。详见 [NATIVE_SERVER_RUNTIME.md](NATIVE_SERVER_RUNTIME.md)。

### 原版圣典（阶段 28）

- `GUIDING_LIGHT`、`HOLY_WEAPON`、`HOLY_WARD`、`BLESS_SPELL`：cell 是本人已装备的已鉴定原版 HolyTome 私有物品句柄，quantity 是目标地图格。神导之光需个人视野、实际原版未阻挡射线和敌对目标；神圣武器和护甲只能作用本人实际所在格；神圣祝福需要本人 BLESS 天赋且目标只能是活着的可见队员或自己。魔免、麻痹、倒地、伪造句柄、危险未迁移的混沌魔力状态等拒绝，不消耗时间或充能。
- 私有 inventory 增加 tomeCharge、tomeMaxCharge（未鉴定为 -1）、tomeSpellMask（按顺序 1/2/4/8 位表示四种法术的当前可施展资格；目标仍由权威检查）。实际原版消耗依次为 1/2/1/1 点，神导之光/祝福支付真实本人一回合，神圣武器/护甲不额外消耗时间但各有一次已提交事件。所有充能、升级经验、自然恢复、Buff Actor 与原版效果均归实际执行者或受法者，不交换 Dungeon.hero。
- 神导之光保留真实伤害与标记，友军阻挡光束会被拒绝。祝福对自己提供原版护盾，对活着的队友恢复血量和溢出护盾，不能使倒地或阵亡角色复活。正式原版技能/天赋可用性以角色实际已获得天赋为准，当前仍需适配全部天赋界面、分支职业及更多法术，不能保证任意未迁移的道具或 Boss 联动。可见路径与目标、actionId、真实伤害或治疗、恢复状态共享；个人序列、物品句柄和充能只发本人。重连全量快照不重放旧法术。


### 第 10 层另一原版分支与公共 Boss 状态（阶段 30）

- `INTERACT_BOSS`：cell 为已注册原版 DiedTengu 遗体的 actor ID，quantity 必须为 0。仅在该原版分支 START 状态、本人真实可见且相邻、所有未阵亡队员均处于安全走廊且未倒地时生效。原版触发事件为零时间；无权目标与早期交互拒绝、不花回合。权威同步场地变化及原版 Boss Actor；入口、战斗、结算没有客户端自主模拟。
- `boss` 为可选公共状态对象或 null（无锁层有效 Boss），包含 name、hp、maxHp、executionCharge、momentum、momentumRecovery。后三项没有对应原版状态时为 -1；盗贼蓄力 0–10，逸动与恢复为原版剩余值。两席位与观战者均收到公共 Boss 状态，不含 actor ID 与坐标；隐身者不会凭此获得可攻击目标。地图实体仍遵循原版隐身和视野过滤，实际 Boss 行动由权威结算。旧同协议帧未包含 boss 时客户端兼容。客户端额外文字提示仍需真实双设备检验。
- 定向原版场景、两客户端真实 TCP 的进场权限/事件/隐身位置过滤/预警/断线重连、活跃隐身与待结算胜利的不同 JVM 恢复均通过。阶段不表示完整游戏发布。


### 第 15 层 DM-300（阶段 31）

- 原版洞穴开始事件使用正常 CELL 移动触发。所有未阵亡队员进入场地、离开入口且未倒地时才可封闭入口，第二席也能触发。封门和解锁改变权威地形与输入 epoch；原版 DM-300 和四个原版能量塔由真实 Actor 驱动。
- boss 为 DM-300 时另有三个字段 pylonsActivated（已启动数）、pylonsTotal（原版 2/3/4）、supercharged（充能无敌），其他 Boss 保持原有 6 字段对象。所有状态由真实 Boss 提供，不含隐藏电塔 ID 或坐标。两个客户端与观战者同时收到实际阶段；原版精灵的初始帧和充能帧及电塔正反状态用于地图投影。
- hazards 新增位 2048（原版电网）、4096（原版落石 Buff 已公布范围）、8192（原版电塔下一次旋转放电的格）。同一格可多种危险重叠，按接收者当前 renderFov 过滤。客户端显示色标，不计算伤害；自动跟随避开自己已看见的毒气、电网、电塔下一次放电和落石格。实际扣血、麻痹、击退、锁层、阶段转换仍由权威 Actor 决定。毒气发射改为持久化待处理事件，记录出手时原版射线路径和落点，气体继续由原版 ToxicGas 演化。


### 女猎手 Boss（D15 另一原版分支）

- 公共 Boss 条目额外包含 `huntressPhase`（SNIPER/WARDEN）、`galeState`（HUNTING/READY/AIMED/RECOVERING）、`plantHuntState`（GRACE/SELECTED/BOON_ACTIVE/LOST_TRACK/NO_PLANTS）和 `activeBoon`（原版 WardenBoon 枚举或 NONE）；不附带 Boss、瞄准目标、标记植物或队员坐标。实际可见实体仍走原版 actor 投影。
- hazards 位 16384 为原版即将发射的疾风箭 ray，按当前 Boss 位置和持久化瞄准方向计算；位 32768 为真实已选植物。两者均只公布接收方可见格。自动跟随避免可见疾风箭范围，不代替手动走位。实际攻击、植物增强、召唤物、传送与行动时间由权威原生 Actor 决定；不在客户端预测命中。

### 真实双图形席位持续行动与物品交流投影

- v2 的兼容增量字段：两名可见 Hero 实体携带 `standby`、`following` 布尔状态，由真实输入调度器提供；非玩家实体均为 false。旧帧缺失这两个字段时新 UI 按 false 显示，不从客户端信任这些字段。模式切换、取消、断线失效时按实际权威状态清除。
- `recoveryKind`、`recoveryActionId`、`recoveryStarted`、`recoveryEnd` 与 `nextTime` 保持原版 Actor 时间。双方 HUD 按世界时间显示各自持续行动余量（进食、换装、饮药、读卷、施法等）与当前需输入的席位；救援余量独立显示。没有客户端自计时、额外回合或私有库存泄露。
- CI 52401420915 在两独立真实 GL 窗口执行进食三回合期间另一名角色真实移动、单人长按等待只在其自身机会自动跳过、空闲队友使世界停止、松手停自动、断线暂停并使用真实连接菜单重连。CI 52403943456 另验证实际分页背包操作菜单丢出一份原生食物、另一席走到物品格并用拾取操作获得，双方私人数量、地面物和团队金币均核对。仅为随机种子固定的 D1 脚本验收，不是完整全层通关。

### 权威主动搜索与真实跨层

- `SEARCH` 使用 `cell=-1`、`quantity=0`，与其他手动输入一样取消个人自动待命/跟随。没有客户端指定搜索半径、目标格、是否命中或扫描结果的权限。重复序列及不匹配 epoch 的包不能追加搜索。
- 执行原版英雄的 `search(true)`：个人视野、职业半径、快速/广域搜索天赋、预知与护符、原版陷阱可搜索条件、实际饥饿和时间。即使没找到任何隐藏物，也消耗原版搜索行动（普通 2 回合，快速天赋 1 回合）；权威 `recoveryKind=SEARCH` 与其他持续动作一样报告自己的恢复余量，另一席保持本人的 Actor 行动机会。隐藏门/陷阱只经原版发现后进入共享地图。
- 搜索按键在图形场景底部；相邻队友站在楼梯时选楼梯可弹出共同转层确认，明确提供队友操作选项，避免点击目标被拦截。原版敌人点击仍优先。CI 52409273783 真实双 GL 随机 D1→D2，无位置/物品/隐藏地形夹具。此测试不代表后续全层实战。

### 原版容器打开

- `OPEN_CHEST` 只接受当前层可见、本人所在格或相邻的实际封闭容器坐标，数量必须 0。由权威原版开箱完成逻辑扣正确共享钥匙、运行原版诅咒/墓穴及财富戒指效果、实际消耗时间；打开后同一 Heap 改为普通物品堆，仍须真实移动拾取。重复打开或跳过钥匙、远程开箱都不成交。不在前端生成物品。
- 封闭箱只投影容器类型和原版容器 sprite；没有内容 handle、数量、金币、钥匙、物品身份或拾取权限。开启后根据共享探索与当前可见范围重新建立物品 handle。事件和两席独立恢复余量仍由同一原生 Actor 驱动。联机怨灵以真实 Mob 与原版延迟注册，不调用图形回调；原版单机图形动画照旧。
- CI 52412275133 已通过隔离容器（普通、金锁、水晶、遗骸、受诅咒骸骨）的真实权威回归和自然 D1→D2 图形回归。下一步自然逐层交互仍需要实际测试，非完整正式发布。

- 自然连续跨层回归 `--journey --journey-depth 3` 已在 CI 52413026556 成功，D1 与 D2 的实际战斗、两次楼梯共识和独立角色/背包保留后在 D3 继续实际移动。客户端每层以新 stream/generation 重新初始化地图规划，不接收上一层输入；未使用权威夹具。

## v5 原版下水道陷阱

- 原版寒气、电击、毒气、混乱、黏液、警报、羊群、召唤、传送及持续传送门已在真实生成下水道地图的独立权威事件夹具中验证。实际生成位置与怪物/气体演化由原版决定。
- `hazards` 增加电击 1048576、混乱气体 2097152 两位，接收端严格校验对应范围、顺序和个人可见性。`traps` 新增必需的 [cell, nativeFeatureIndex] 对，按原版区域地形特征贴图表示当前可见、已揭露陷阱。未揭露或视野外的陷阱身份不发送；客户端不运行陷阱算法。
- 握手版本升级为 5，旧客户端与新版权威服务端不得混用，避免新危险位引起旧客户端中断连接。独立陷阱回归同时进入真实接收端帧校验。连续自然 D1→D4 图形验收 CI 52417812683 已通过。

## v6 下水道双 Boss 与原版个人控制时间

- 新增原版粘咕蓄力危险格 4194304、战士标记跃击危险格 8388608。仍只公开接收者当前可见部分，战士按原版可能在起跳时重新选择目标格，不把预警误称为保证的命中位置；自动跟随避开可见预警。
- 粘咕的原生蓄力、攻击、黏液、水中回复与锁层时间由原版 Actor 结算；战士的原生跳跃、影响范围、撞击及恢复麻痹同步于权威事件。动画图形仍为投影，不是原版客户端全部特效。
- 麻痹时由权威 Hero.act 消耗自身原版时间，不需要输入；已有输入可以得到受控事件回执，但不得执行移动、攻击或交易。另一位英雄仍按自己的到期机会行动。
- 本地实际生成 D5 两种 Boss 独立机制夹具及警告中途跨 JVM 存档恢复通过，均执行原版击败、共享灰烬、钥匙解锁和 D6 转层。连续无夹具 D1→D6 仍待验收，不能由夹具通过推断完整通关。

## 原版监狱区新增能力（独立开发检查点）

- 激活火焰机关生成原版火焰 Blob 并继续原版蔓延；持续机关真实造成流血、残废，流血由原版 Actor 独立消耗时间；喷泉机关使用原版水域与击退、碰撞及消火计算，不依赖图形回调，按实际英雄处理安全方向及个人视野。两人掉入深坑的转层尚未支持，因此不允许联机击退直接落入深坑；这是明确的未完成原版行为，不是原版正式完全适配。
- 监狱守卫原版锁链抓取实际猎物、造成残废及同步真实坐标；DM-100 原版远程魔法保留 `LightningBolt` 抗性类别、明确携带实际攻击者以归入对应受伤统计；骷髅死亡原版爆炸使用实际受害者职业防护。没有把第二席伤害记到第一席。原版单机图形路径保持不变。
- 永久传送门首次锚点须与入口连通、避开入口周围和危险落点，修复二次传送随机失效。普通单向传送行为不变。本地独立 8 次重复门通过。
- `runCoopPrisonSmoke` 在真实生成 D7 以独立事件夹具验证火焰、流血、喷泉、守卫、DM-100、骷髅，包含实际第二席行动/伤害、实际接收端帧、伙伴独立时间；已通过本地编译和执行。CI 52420307257（job 162154280529）已通过此六项及下水道十种机关、两种 Boss 与重启、冲击波网络回归；不代表自然 D7→D10 连续通关。仍须补齐亡灵法师、支线、深坑等。

- 盗贼的真实攻击目标决定被盗背包及个人快捷栏；物品仍是真正的单单位物理转移，击败才掉落原对象，原版逃脱仍失去物品。逃跑判断以两个存活英雄距离、共享可见域为准。蜂蜜罐在实际被盗事件中执行原版破罐与蜜蜂注册，破罐持有者、落点和蜜蜂目标同步且不误用第一席。D7 本地定向测试已通过普通口粮实际偷取、掉落、拾回及蜜蜂归属；未验证所有天赋变体、长期逃脱或连续主线。
- 背包新增可选字段 `equipmentTier`、`strengthRequirement`（已知等级使用可见等级，未知等级仅显示原版 +0 力量估计）；角色实体 `heroStrength` 为可见真实力量，非玩家为 -1。未识别装备不公布实际等级，其他玩家不接收该物品 handle。背包 UI 显示需求/估计，旧接收端不要求新增字段。真实 D7 隔离 fixture 已检查隐藏 +3 装备不泄露等级。没有更改真实装备门槛、属性和资源掉落。
- 真实双 GL D1→D6 首轮 CI 52418882017：两个席位通过 D4 抵达，随后的真实 D4 战斗导致双方 incapacitated，未进入 D5。该失败不能用已绿的 Boss 测试替代。新增合法可见装备选择/鉴定、提前进食与治疗、可见危险脱离、黏液入水和安全救援策略；只改变脚本玩家操作，不创建物资或修改权威战斗数值；新增公开 life/hp/hunger/buff 诊断。再次自然通关结果待验收。

## v7 原版亡灵法师与召唤预警

- 两类亡灵法师运行原版 HUNTING、召唤前等待、被堵时原生推动/受阻伤害、真正原版骷髅/怨灵注册、治疗与肾上腺素、召唤者死亡收回已登记的原版召唤物。实际第二席是有效猎物。联机分支不等待精灵回调，原版单机仍使用原图形回调。召唤格变化成无效地形时取消，这也是对当前未支持双人掉坑的明确防护。
- `hazards` 新位 16777216（实际待完成召唤格）；仅在接收者 `renderFov` 内公开，客户端色标及跟随危险格避让，旧客户端不可混用。权威实际伤害仍由原版 Actor/碰撞结果决定。协议握手升 v7。
- 本地真实生成 D7 两种独立 fixture 均通过：原生瞄准第二席、私人可见预警与实际客户端帧校验、真实召唤物注册、普通亡灵法师原生治疗/强化、杀死召唤者后召唤物清除；分别在活跃召唤预警中写出存档并在新 JVM 恢复，警告、真正召唤和清理均通过。CI 尚在验证；自然 D7～D10 全程和各特殊阻挡/复合技能待测。
- 上一检查点 `c3bb4e3286c92cf9cff37c992733ecd72c3a7490` 独立监狱和下水道回归 CI 52421318963 通过（job 162157766716）。该提交的自然 D1→D6 重跑 CI 52421327575 仍在执行，不把本分支 v7 混入该次 v6 测试。
- 统一 v5 候选 `7a0f8df40e8b791a76986d6341d4f526fec51717` [CI 52420083536](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/actions/runs/52420083536) 七项全部成功，再次确认天然 D1→D4 双真实 GL、实际单机保存及新 JVM 读档、统一构建和离线包。artifact 18102522490，301380623 字节，外层 SHA256 `d7ee8abaf8fb0e0a2792c5ef5fa9c100cca28536763816c2e417d23d782200a8`，到期 2027-01-05T00:59:37Z。仅本地候选，不包含 v6/v7 改动，不是完整发布；未访问 VPS。


## v8 已鉴定原版直接读卷

- 新动作 `READ_SCROLL`：cell 为读卷者自己的、当前投影出的正整数物品 handle，quantity 必须为 0。仅支持准确匹配的已鉴定原版探地、充能、催眠、盛怒、恐惧卷轴。一张物理卷轴结算原版 1 行动时间，触发原版卷轴天赋与使用统计；旧 handle 和他人 handle 无法消耗第二张。魔法免疫、目盲、魔法书诅咒、Boss 禁用规则仍生效。
- 探地按原版 mapped/discover 结算双方共享地形知识，包括之前见过的隐藏地形，不扩大个人视野，不公开视野外怪物或陷阱身份。充能、催眠作用于实际读卷者；催眠原版实际睡眠 Buff 和自动控制时间能继续治疗读卷者，另一席仍正常行动。盛怒唤起怪物，混乱只作用在读卷者视野内；恐惧记录实际读卷者 actor ID。保持原版单机读卷调用不变。
- 私有背包新增 `directScrollAllowed`，与 `targetScrollAllowed` 互斥且未知卷轴都为 false；接收端严格校验。双方事件共享读卷动作和恢复余量，不共享物品 handle。协议版本 8，必须服务端和两个客户端同时升级。
- 本地用已验证桌面依赖直接编译变更源码，通过两席五卷轴 10 独立原生调度/帧校验测试、两席原有升级鉴定 2 回归。测试使用真实生成 D1，只在独立测试中布置卷轴和怪物，不代表自然关卡流程或正式客户端端到端验证。完整 Gradle 编码/构建检查由此分支 CI 执行，本机下载 Gradle 被网络限制。
- 尚未完成未鉴定卷轴的无泄漏使用/持久目标选择事务、祛邪（含特殊负面天赋与怨灵）、传送、镜像、惩戒、嬗变及其他进阶卷轴；未知种类不会通过动作按钮泄漏。此分支不是可部署发布。


### 倒地后的真实网络行为与自然流程诊断

- 单独的 D1 双 TCP 客户端测试、真实权威线程，通过正常 native damage 进入倒地。在两席分别验证救援成功、五单位流血倒计时到期、观战者断开但幸存者继续，以及倒地者的伪造等待被拒绝。共四项独立测试，本地均通过；真实 TCP 读充能卷轴、双方事件、只扣自己一张及个人 Buff 亦已通过。上述测试存在独立可见的伤害/位置夹具，不代表自然 D1→D6。
- D1→D6 第二次自然图形回归 CI 52421327575 在真实 D2 一席倒地后超时；没有观察到 D3 以上的到达结果。旧日志不足以定位停顿来源。新版客户端测试仅依据公开投影在 35 秒无进度时输出 dueSlot、pending、epoch、revision、客户端 ready 状态、生命周期和公开状态提示；权威在不支持的异步 Actor 或 STOPPED 时记录非秘密状态。增加靠近队友作战、早期已知装备选择。未改动真实游戏死亡/复活条件以强行使旅程通过。
- 此分支继续以原版自然关卡目标测试。首次 Boss 独立夹具及真正连续 D1→D4 的旧检查点不可替代自然击败 D5、领取灰烬、到达 D6，更不可替代全层通关。


## v9 原版已鉴定祛邪卷轴与怨灵释放

- 原来的 `READ_TARGET_SCROLL` 使用本人当前可见来源和目标 handle。新私有布尔字段 `removeCurseTargetAllowed` 使用原版鉴定状态、诅咒、装备和实际角色的降级规则。仅已鉴定祛邪卷轴可选择该动作；未知卷轴仍没有不同按钮透露类型。握手升至 v9，要求两客户端和服务器同版本。
- 原版永恒诅咒负面天赋：一级只解除物品诅咒锁、保留诅咒附魔/刻印；二级对物品必须同堆两张物理卷轴，但原版读卷时间仍为一。普通情况一张。来源和目标所有权、库存数量与魔法禁用先验证，拒绝外来/过期 handle、数量不足和非合法目标，不允许先扣卷轴后拒绝。真实祛邪及降级驱散只作用本人，Reason 恢复按实际施法者处理。
- 可见相邻怨灵出现时同一已知卷轴改为直接阅读，原版特殊规则只消耗一张，即使读者有二级负面天赋。原版怪物真实解除注册、生成一件原版无诅咒附魔武器/刻印护甲掉落；不在图形客户端复制奖励。共享装备来源沿用原版生成器，特殊 KEBI 天赋读取实际读者，单机原版路径保留。
- 加两席真实原生调度、物理单位/时间/过期及外国目标、本人负面天赋和真实怨灵独立夹具，以及真实双 TCP（TLS 使用同一测试）读卷、私人 handle 与共同事件回归；CI 尚待验证，未知卷轴两阶段目标选择、嬗变及完整自然关卡仍未完成。

### Additional identified direct scrolls (v9, both seats core regressions passed)

* Teleportation spends the physical unit, relocates only the reader, clears their Roots on success, and uses a reachable safe landing, preferring unexplored cells then personal unseen cells. No-landing failure spends no turn as in the original; connected landings intentionally prevent an isolated co-op hero. Ordinary trap/gateway teleport paths are unchanged.
* Retribution uses the reader's missing HP and native damage formula, freezes the actual personal visible target list, attributes damage to the actual caster, and applies weakness/blindness to that reader only. The untouched partner remains independently schedulable.
* Mirror Image creates up to two original native MirrorImage actors near the reader, rejecting occupied, hazardous and unsupported landing surfaces. Owner identity is the saved actor ID, never a substituted Dungeon.hero; lost/unresolved owners' copies are removed without rewards. Friendly invisible copies have an explicit owner-tagged map projection, still constrained by visibility, using the original hero avatar. Unknown readable scrolls remained unsupported at this milestone; known Transmutation is advanced in v11 below. A separate cross-JVM test now additionally requires unchanged saved actor IDs, one exact remaining physical unit, a native scheduled mirror attack, and exact owner damage attribution (passed the core step of CI run 52434680787).

### v10 recipient-private rescue eligibility

Each frame has required `rescueEligibility`: NOT_ACTIVE, NOT_DOWNED, BUSY, TOO_FAR, TIME_FROZEN, NO_HEALING_CHALLENGE, NO_KNOWN_HEALING, TOO_LATE or READY. It is computed by the same predicate used for authority validation, from the recipient's own known healing potion availability and actual native timing. Unknown potion types are never revealed. The graphical client only opens the rescue commitment dialog when READY, and otherwise explains the blocking condition. The action still revalidates against authority state, so a stale positive projection cannot bypass any rule. This is a wire schema change (v10); update both client and server together. A real two-TCP-seat no-potion scenario now requires private eligibility and rejection of a forged rescue command, then ordinary survivor time and eventual spectating. Both no-potion scenarios passed locally and the core/network step of run 52437315716 passed.

### v11 known native Transmutation (first supported target families)

`READ_TARGET_SCROLL` now also accepts identified regular Transmutation and a privately projected `transmutationTargetAllowed` item. The authority revalidates owned backpack inventory and invokes original transformation logic, including level/curse state, upgrade-use counts, standard/exotic conversion and whole-stack missile conservation. Targeted sources and targets are invalidated after commit. The same source stack may be selected only for Transmutation when it contains at least two units (one scroll spent reading, one scroll transformed). Native one-turn time and original no-result refund are retained; the recipient's quickslots and result collection/drop are explicitly owner-bound. To avoid unaudited native global/modal paths, equipped gear, MagesStaff, artifact, trinket and tipped-dart transformation remain withheld; standard/known exotic scrolls and potions, eligible ordinary melee/missile weapons, rings, wands, seeds and stones are supported. Unknown exotic types are not differentiated by this selector. Both client and authority require v11. In this fork, regular Transmutation maps to ScrollOfUpTier, not ScrollOfMetamorphosis. Both seats passed the exact-resource, same-stack and stale-handle tests using a local Java overlay against the verified built dependencies; the full Gradle CI remains a separate gate.

### v12 unknown regular scrolls and private pending reads

- All twelve unrecognized **regular** scrolls project the same generic read action; no direct/target category or class is disclosed before reading. The authority consumes the actual owned physical unit, identifies the type through the explicit reader, and either applies the direct native effect or creates a recipient-private pending target selection. For the native rank-two Eternal Curse penalty, both required units are consumed before entering selection; insufficient quantity rejects the read rather than copying a scroll.
- For Upgrade, Identify, Remove Curse and Transmutation the initial read costs zero time. Only the reader receives the pending type, name and positive token; the detached source is held by authority and serialized in the room checkpoint. The reader cannot submit unrelated actions, WAIT or standby during selection; the partner's independent input is still accepted by the scheduler. Resolve requires the current token and a privately owned eligible handle. Cancel spends the original one-turn read time without granting the effect or refunding the consumed unit; incapacitation clears the already-consumed source. Recovery uses authoritative actor time.
- Both clients receive public read/resolve events without private target identifiers. Reconnection restores the same pending token and consumed quantity. A stale or foreign selection cannot affect either inventory. The actual native client opens the target selection on receipt of the private pending read, with explicit cancellation and a reopen action; it never guesses the unknown type locally.
- Local Java-overlay regressions: all 12 families for both seats, cancellation and defeat for both seats, fresh JVM checkpoint/restore for both seats, and actual authenticated dual TCP unknown Upgrade, transport loss, reconnection, foreign/stale token rejection, exact private inventory and one successful native upgrade on each seat passed. Full Gradle and graphical UI tests remain a distinct gate. Unknown exotic scroll actions and the unsupported Transmutation target families noted above are not implemented by this milestone. The natural full campaign remains unverified; no public release or VPS deployment is authorized.


The paginated client selector uses three actual inventory targets per page, checks stream, floor generation, token and current private ownership before selection, and closes stale dialogs on token changes or transport loss. The matching graphical journey driver can read discovered unknown regular scrolls via the real backpack action and select/cancel through the actual target window (only observed safe conditions and disclosed private inventory, never injected loot or hidden types). Compilation of the graphical changes passed with the local dependency overlay; actual graphical interaction remains subject to the remote CI.

### Known exotic scroll adaptation (v12 compatible)

Identified Anti-Magic, Mystical Energy and Foresight now use real native self buffs and one native read turn on the actual owner. Mystical Energy applies the original 30-turn ArtifactRecharge including Horn of Plenty; renderer-only particle calls are omitted on authority. Foresight activates the original immediate reader-centered search and continues native mapped-cell discovery, even for the second hero; the journal shares only the scanned map cells, not unrelated previously mapped terrain or live personal vision. Exotic rune knowledge still derives from the original corresponding regular scroll; **all unidentified exotic scrolls remain unavailable uniformly** while their additional effects and selectors are incomplete. This adds no new wire fields to v12. Both seats passed all three actual native effect/consumption tests, private inventory and foreign/stale handle rejection; the Foresight test uses controlled nearby and distant hidden doors and proves only the scanned door is disclosed. These six local overlay checks do not establish full graphical or campaign acceptance.

Known Dread and Psionic Blast also use the actual reader's visibility and native effects. Dread stores the real caster actor ID, uses that hero's distance, and only performs its original fear escape (half XP, no physical death loot) when neither active teammate sees the mob; a teammate-visible enemy cannot vanish. Immune enemies receive the original Terror fallback. Psionic Blast retains the original target HP formula, caster-only self damage and debuffs, and explicit caster damage attribution. Lethal self-damage transitions into the existing co-op downed/rescue state, commits the physical read once, and never reports a consumed lethal action as rejected. Both seats passed normal direct Dread/Psionic, actual scheduled Dread escape and lethal Psionic fixture tests locally. No unknown exotic effect is exposed by these changes.

### v13 known Challenge scroll and native protection-area projection

Known Challenge uses the original ChallengeArena on the actual reader, including native beckoning, original floor-dependent radius, 100-turn duration, damage mitigation, repeated-read union and owner-only expiry on leaving the area. The original transition hook removes the arena on the old floor. Headless active-party authorities skip graphical emitters; single-player emission remains unchanged. Unknown exotic scrolls are still uniformly unavailable.

Each frame now requires `challengeArenas`: ascending flat integer pairs [cell, ownerMask], where 1 is seat 0, 2 is seat 1 and 3 is overlap. Only active owners and cells inside the recipient's current camera FOV are projected; the array never marks the cells as hazards. The client rejects malformed, out-of-range, unsorted, invisible or invalid owner-bit pairs. The graphical map marks the reader's protection area with self/partner health-bar colors, with both strips visible in overlapping areas. v12 peers fail the v13 handshake deliberately.

Both seats passed local original-actor tests: one physical scroll and one native read turn, only owner's area and original damage reduction, simultaneous overlapping owner areas, exact recipient FOV clipping and invalid wire pairs, native scheduled expiry after test-fixture relocation outside the area. Both seats also passed separate JVM checkpoint/write/read tests preserving actual native buff ID, cells, remaining turns, read recovery and physical stack, then resuming native buff ticks without replay. The graphical overlay has compiled locally; actual graphical use and full campaign remain pending.

### v14 known Divination and persistent personal result

The original weighted discovery algorithm is shared by the solo and co-op implementation. The native four-type allowance, actual reader's Predictive Lover talent (+0 to +2), original per-family weights and the reader's random-mode wand eligibility are retained. No physical display items are spawned. The native team-wide known-type handlers update both seats; a discovered ring type does **not** expose the real physical ring's level or curse. Cooperative wand discoveries refresh the actual owners' applicable random-mode icon state without replacing the primary Hero. This is not acceptance of all random-mode or other advanced-class mechanisms.

The v14 frame requires `divinationSerial` (0 until the first read, then a monotonically increasing personal receipt), `divinationNames` and `divinationImages` (matching arrays of 0–6 disclosed native names and sprite indexes). Only the reader receives their result list. The report survives floor changes, authenticated reconnect and checkpoint restore; no physical item or private inventory identifier is stored in it. Empty discovery still consumes one physical scroll and the original read turn. The graphical client presents the native item-atlas receipt in pages of three and permits reopening it from the personal inventory; closing/paging sends no action or time. Unknown exotic scrolls remain uniformly unavailable.

Both seats passed local original-actor cases for 4/6/4/0 discoveries (base, actual reader talent, actual reader random-mode wand pool, exhausted eligible pool). Two separate-JVM write/restore tests retained exact team type knowledge, the reader's receipt, remaining physical source, and the next read's serial. Actual authenticated two-seat TCP tests proved shared ring-type names with hidden level and curse, private receipt, reconnect and second empty read. v14 also compiles the graphical receipt and journey handling; actual graphical receipt interaction still requires a real GL test.


### v15 native red sentry and downed-state projection

SentryRoom.Sentry uses two exposure deadlines on the native authority Actor clock instead of the solo primary hero's cooldown. Each active, visible, guarded-floor occupant receives the original room's initial charge duration, then a magical beam each native tick until leaving the area or becoming incapacitated. Occupancy changes are synchronized after each committed event, including forced moves. A due beam resolves before a new hero action at the same timestamp. Both exposed players can be struck; the original damage roll and evasion remain unchanged. Pending exposure deadlines are saved and restored. The neutral sentry can trigger combat clock without becoming an attackable hostile. Solo scheduling remains unchanged.

Hazard bit 33554432 marks the original guarded terrain only when both the cell and the sentry are visible to the camera. The authorized native world beam receipt uses existing castTrace/castColor fields, clipped to the recipient's FOV; it does not grant hidden map visibility. The graphical projection uses the existing original red-sentry sprite atlas. Both local seats passed generated D2 death→LOST time progression, actual native haste enter/exit/re-enter, native beam damage with private warning/trace, both simultaneous targets, and separate-JVM pending-charge restore. These are isolated fixtures, not a full journey.

The local graphical downed marker similarly uses existing life, bleedoutDeadline, rescueActionId, rescueStarted/rescueFinish and rescueTargetSlot. It does not add a gameplay clock or modify revival cost. The native hero armor avatar is laid sideways; a broken ember ring, shadow, and five remaining-time pips appear on the cell. A gold cross and progress pips represent actual rescue channeling. The downed player's own body remains visible on their darkened map without revealing additional terrain or enemies. LOST removes the body and preserves the existing spectator behavior. Exact remaining native turns are displayed in the party HUD. Layout compiled; real GL/Android review remains pending.


### v16 known Prismatic Image: native personal guardian

The known exotic scroll consumes exactly one physical scroll and the original read turn. Its native type knowledge is inherited from Mirror Image. Unknown exotic scrolls remain uniformly unavailable. The reading seat receives the actual PrismaticGuard buff, which evaluates its owner's current field of view, native enemy state and distance, and schedules a real PrismaticImage on a safe nearby generated cell. Original max HP, damage, accuracy, evasion, armor callbacks, aggro, regeneration, five-tick fade, reread healing and return-to-guard behavior are retained. Re-reading only the actual owner's living/fading image cannot create an additional guardian or heal the teammate's image. Only the actual owner's native attack is credited to their combat statistics. No global hero substitution is used.

An alive guardian folds into the personal guard buff before a safe shared stair transition, preserving HP and avoiding duplicates if the previous floor is revisited. This is a deliberate dual-player lifecycle rule; solo held-ally handling is unchanged. If its owner is downed, a guardian can keep acting and waits instead of folding into an incapacitated owner; a lost owner's remaining guardian is removed. Spawn cells exclude pits, traps, plants and unsupported terrain. Original single-player Stasis-held ally and broader Power of Many ability combinations are not yet enabled for cooperative play.

Every v16 entity has integer `summonFadeTicks` (-1 normally, 1–5 only for a zero-HP still-active PrismaticImage with an actual party owner). The client rejects invalid and out-of-range fade values. The view retains the fading native actor only within disclosed team vision and draws its owner's original armor avatar in a pale prismatic tint, using native fade opacity. Rendering introduces no combat or independent time. Full original animated sprite and live GL/Android review remain outstanding.

Local isolated generated-floor regressions passed for both seats: exact source count and owner, private dispensed buff, real delayed actor spawn and attack credit, two guardians with selective healing, native fade expiry and rescue of the fading guardian, lost-owner removal, safe live-guardian stair departure and return without duplication, and independent fresh-JVM living/fading actor persistence. Two authenticated TCP clients passed actual native read, summon owner and ID projection, disconnect/reconnect, and native reread without extra guardian for each seat. These fixtures do not establish a full random campaign or deploy approval.


### v17：术士独立灵魂标记（原版 Actor）

每个敌人可同时保有两个独立的原版 SoulMark Buff（每位施法者至多一个，使用原版 Actor ID 与原版过期时钟）。实体帧新增整数 `soulMarkOwners`：0 表示没有队员归属，1/2 分别表示席位 0/1，3 表示双人标记。原有 `buffs` 列表只显示一次 SoulMark；没有相应 Buff 的非零掩码、玩家实体上的非零掩码和范围外值均拒绝。客户端只在实际渲染的敌人上绘制紫色小标识与己方绿、队友蓝像素，不揭示额外地图或隐藏实体。原版伤害、占用时钟和复活条件由权威端执行。

吸血、饥饿恢复、远程禁用与物理减伤按实际标记主人计算，其他角色攻击只有自己的灵魂虹吸天赋可产生部分收益。倒地/失落的主人不会获得回血或新的召唤物。一个击杀最多诞生一只原版腐化怨灵；双标记各自计算原版概率，同时成功时实际击杀者优先，其余按稳定席位顺序。怨灵保存主人并维持原版腐化衰减。双标记不重复使用腐化法杖的 Major Debuff 乘数。单机继续原版路径。当前 v17 只与同版本客户端连接。


### v18：普通药水原版投掷

新增 `THROW_POTION`，cell 为本席背包的临时药水句柄，quantity 为实际目标格；全部十二种普通实体药水在未知状态共用原有 drinkAllowed 投影，不按秘密类型提供不同按钮。使用者须明确确认、本人可见、实际弹道到达；不直接瞄准队友或自己（后续安全泼水补丁见下文），暂不支持活陷阱、植物、水井和深渊。服务端拒绝不合规指令，不扣瓶、不耗行动。火焰、毒云、霜冻、麻痹、混乱和净化走原生 shatter；普通非投掷药水只是碎裂，不获得饮用效果。区域危险仍可能伤害队友，客户端投掷确认明确提示。原版命中/空地行动次序、即兴投掷致盲、致命势头与行动耗时保留。投掷事件复用画面可见弹道，隐藏目标按席位裁剪，不泄漏物品句柄；投掷恢复状态同步。液火归属沿用原生 OwnedFlame；毒云整片仅一个可证实主人时归属该主人，混入未知或其他来源后不虚报个人输出，保存主人 Actor ID。当前不支持异种混云的精确逐格分账。

本地生成楼层十二种 × 两席共 24 项真实原版动作回归通过，包括拒绝、消耗、时间、投掷实际效果与毒云真实伤害记账。两席真实 TCP 投掷、物资数与重连通过。尚需 v18 完整 CI 构建与真实 GL 操作验证，不是正式发布协议，必须使用同版本客户端和服务端。


#### v18 安全泼水与耐久批次增补

新增已辨识无害的七种原版普通药水（力量、治疗、经验、灵视、疾速、隐形、净化），可对处于燃烧或淤泥状态的活跃自身或队友执行既有 THROW_POTION，实际弹道与一瓶消耗照旧。使用原生 splash 清除 Burning/Ooze，不触发饮用效果，也不对队友触发即兴投掷致盲；未辨识的药水和已知危险药水均不能直接瞄准英雄，拒绝不改变物资及时间。未知药水始终同一规则，不泄漏其类型。界面确认提示药水可能浪费、区域危险可能波及队友。两席对本人/队友四项真实 Actor 夹具及四项 TCP 通过。

耐久批次不更改线协议：权威线程最多捕获四个原版事件的各席投影，最后状态先完成一次原子检查点，然后按原顺序逐个发送已保存的帧。遇输入/断线/转层/终止等边界先完成批次；磁盘失败或原版边界异常不公布未提交的状态。见 ROOM_PERSISTENCE.md。协议仍为 v18，但实际试玩应使用同一提交的客户端和服务端。


### v19：个人原版天赋

快照及每个原版事件增加仅自己可见的 `talents` 和 `talentPoints`。后者为四阶可用点数，前者包含 id（原版 Talent 枚举序号 + 1）、实际 tier、rank、max、ported、upgradeAllowed。客户端校验范围、重复 ID、原版上限与可用点一致性。不向另一席发送等级分配细节；观战也不改变归属。

输入 `UPGRADE_TALENT`：cell 为本席原版天赋 ID，quantity 为当前预期原始等级。服务端验证所有权、所在阶、原版等级/点数、上限、实际生命状态、卷轴选择状态和白名单。原版 Hero.upgradeTalent 生效，不增加点数、不推进原版动作时间；同时间探索配对保持。旧等级、其他职业、无点数或未移植的天赋均拒绝。天赋入口在个人背包，展示原版说明与当前阶位，未移植的明确标注；当前支持安全的职业被动能力及经独立归属验证的巫师被动，不代表转职、Boss 天赋选择、护甲技能或全部天赋已适配。

本地两席实际 TCP 验证零耗时、伪造/重放拒绝、持久化提交及重连；战士/法师实际食物效果、战士护甲辨识归属、独立进程中恢复等级及点数、其他四个原版职业两席加点与女猎手独立视野均通过。完整 Gradle、GL 双端及自然流程仍由 CI 验收。


### v20：第十层真实转职面具与独立转职

原版天狗/盗贼？死亡奖励仍是一个真实面具，不重复生成。第十层真实首领死亡凭证、已解封楼层及物理面具同时存在时，当前行动者可拾取并直接消耗该共享成长物品，永久解锁双方转职资格（包括以后复活的队友）。面具优先于同堆无法拾取的首领材料，避免被遮住；一次性资格保存在房间检查点，转层、断线及独立 JVM 重启不丢失，不增加金币或物资预算。

增加本席 `masteryUnlocked`、`subclass`、原版职业的 `subclassChoices`、当前允许的 `availableSubclasses`、`rage`、`berserkAllowed`。其他席的选择不能通过本席输入更改。 `CHOOSE_SUBCLASS` 的 cell 是 HeroSubClass 枚举序号 + 1，quantity 为 0；只在真实解锁、原职业、尚未转职且当前可行动时接受，调用原版子职业、天赋初始化及被动能力，消耗原版一次动作时间，双方看到该角色的恢复状态。当前白名单为狂战士、术士、冠军，其他转职明确待适配；不提前开放未完成的技能、头冠和 Boss 天赋。
`ACTIVATE_BERSERK` 使用 cell=-1、quantity=0，仅对实际狂战士本人、有有效印记护甲、怒气充足且规则许可时执行原版狂暴，保留零耗时；怒气与护盾不共享。修复印记初始附着、护盾恢复、狂暴恢复对实际持有人归属的引用。仅启用已接通的狂战士被动天赋，死亡免疫天赋尚未开放。

本地真实生成的两种第十层原版 Boss 夹具（包括反向席位）通过实体面具、转职、术士第三阶天赋、冠军副武器、两席狂暴及独立 JVM 存档恢复；两席真实 TCP 验证跨职业和重复选择拒绝、私有选择及重连。未宣称完整随机战役通关。


### v21：破碎印记换甲与实际持有者护盾

`EQUIP_ITEM` 的 quantity 仍保留 1–6 原版装备槽，3 表示只更换护甲；新增 7（换甲并迁移印记，优先印记可转移的刻印）和 8（换甲并迁移印记，优先新甲已有的冲突刻印）。两种迁移仅针对自己当前装备上实际存在的印记和自己背包内的无印记普通护甲，复核归属、诅咒锁定及原生装备条件；两次槽位动作的原版耗时照常。没有移动/复制队友的印记、升级卷轴或刻印。若新甲隐藏诅咒阻止迁移，装备本身成功并照常揭示诅咒，真实印记留在旧甲；候选动作位不会泄露未鉴定诅咒。印记升级及可转移刻印使用原版拆卸/附着逻辑和真正的英雄天赋，不传递不可转移刻印，允许用户在冲突时选择。当前天赋表仅允许已有的原版符文转移等项目，不额外制造 Boss 天赋。

私有 `inventory.equipSlotMask` 的位 0–5 仍对应槽位 1–6，位 6–7 对应两个迁移动作；`sealLevel` 为 -1（无印记）或已知实体印记等级，客户端背包标记其位置。盾值上限、刻印转移权限与续航归属实际装备持有人。两席反向战士测试、隐藏诅咒、原版升级卷轴消费、两种刻印冲突、真实 TCP 归属/重放拒绝和断线重连、独立 JVM 恢复均通过本地编译覆盖层。完整 Gradle/Android/自然通关仍是独立验收门槛。


## v22：原版不灭之火房间

- 危险格的位掩码新增 bit 26（67108864，原版正在燃烧的不可步行火墙）和 bit 27（134217728，原版会反复点燃相邻角色的可见热区）。热区只标记非实体墙、非深渊的上下左右相邻格，不把整个房间或斜角当成火源。帧按当前观察者视野裁剪，不发送视野外火墙或热区。
- 点击可见火墙作为普通药水目标时，仍以原版 Ballistica 碰撞地点为真实落点。仅当碰撞点为相邻、可见、原本允许投掷的空格且没有中途角色，才允许这次指向火墙的动作；对所有未辨识普通药水规则一致。不会穿透火墙，不会以投掷资格透露药水类型，不改变原版药水效果或火焰伤害。
- 原版冰霜生效后由原版 Blob 清除火墙并恢复通行，下一权威帧撤销两种火焰标记。测试用伤害追踪开关默认关闭，不增加协议字段。


## v24 开发检查点（协议仍为 v22）：跃击反应与自动移动安全

战士 Boss 多人模式显示承诺的跃击危险范围后，在普通速度下等待两个原版行动时间单位再落地；若受到实际可见食物诱导而改向一次，新目标重新获得完整两单位预警。该范围可能跨越两格，给常速英雄真实的两步避险机会。保留原版攻击伤害、反击、护盾、食物诱导、减速/加速时间影响及单机的一单位预警，绝不按客户端墙钟计时。

客户端远距离自动寻路、服务端自愿跟随统一避开接收者已公开的危险掩码，包括不灭火墙与热区。女猎手的选定植物为战术目标而非直接伤害格，因此不作为自动移动障碍。探索自动寻路遇战斗自动清除目标；仍允许玩家明确点击危险格执行原版动作。当前所在格为险区可尝试自动离开，不将当前位置置为不可通行。状态栏在自己的实际可见格处于跃击或不灭火热区时提示撤离，不显示视野之外的信息。

### v23 王冠与个人护甲能力

- 第 20 层原版矮人国王死亡、关卡解锁后，队伍可拾取唯一实际王冠，一次解锁两人的个人护甲觉醒资格。
- 本人帧增加 `crownUnlocked`、`armorAbility`（0 为未选择，其他为原版职业能力顺序，从 1 开始）、`armorCharge`、`armorChargeUse`、`armorActionAllowed`、`availableArmorChoices`。后五项仅对应认证槽位，不代表队友的背包或充能状态。
- `CHOOSE_ARMOR_ABILITY` 的 cell 为本人职业能力编号、quantity 为 0；`ACTIVATE_ARMOR_ABILITY` 的 cell 为 -1、quantity 为 0。权威检查资格、当前护甲、实际原版能力、生命、充能、行动状态；未适配能力拒绝。当前仅开放战士忍耐与魔弹法杖型元素爆发，v23 时暂不支持觉醒后更换护甲（v24 已补齐）。
- 忍耐仍消耗原版三回合，恢复状态遵循统一世界时钟，队友可继续行动。护甲充能为各自原版充能 Actor，独立存档恢复。

### v24 已觉醒护甲迁移

- 个人背包条目新增 `classArmorTransferAllowed`。只有实际拥有王冠能力且正在穿戴已觉醒护甲、自己的背包中有合格原版基础护甲时才开放；状态或双印记冲突等条件由权威端检查。
- `TRANSFER_CLASS_ARMOR` 的 cell 为新基础护甲的个人库存句柄，quantity 为确认时已觉醒的当前护甲句柄。两者都必须属于同一认证槽位，旧句柄、队友句柄以及重复迁移在服务器端拒绝。迁移会消耗新基础护甲对象，保留已觉醒护甲对象及其原生充能 Actor，同时替换基础护甲的等级和升级卷轴投入。旧基础护甲等级不会叠加到新护甲。破碎印记和其升级按原版迁移规则；两个不同印记的冲突不允许静默丢失。
- 迁移消耗一次原版行动，事件的物品句柄和输入序列不向另一槽位公开。完成后新旧库存句柄失效、断线重连只接收当前结果。

### v25 定向护甲能力与原版扇形轨迹

- 新增 `TARGET_ARMOR_ABILITY`，cell 为本人视野内的目标格，quantity 为 0。当前仅接受已觉醒、可行动且充能足够的战士震地冲击；禁止自身、不可见格和错误能力。无目标能力继续使用 `ACTIVATE_ARMOR_ABILITY`（cell=-1），不接受定向能力。
- 每位玩家独立收到 `armorTargeting`（布尔值）。原版锥形弹道由权威计算，原始相邻轨迹最多 256 条边；按收件端个人视野过滤，隐藏目标格不发送。元素爆发也使用此原版轨迹回执。重连快照清除瞬态轨迹，不能触发一次新的伤害。
- 震地冲击消耗原版 35% 基础充能及一行动时间，力量、天赋和减速/麻痹依原版计算，队员不受伤。复合震波（武器附魔、连击触发）暂未适配；旧存档中的该天赋亦不会在联机路径触发。单机原路径保留。

### v26 英勇之跃与原版移动回执

`TARGET_ARMOR_ABILITY` 也可用于已经觉醒英勇之跃的战士。服务端依据原版 Ballistica（停止于目标或实体地形）计算落点、从占用格逐格回退，检查个人视野、束缚、实际行动、充能和现有落点安全门。允许越过敌人和队友，禁止落到已占用格、实体地形、深渊及未适配陷阱；不接受客户端自己申报落点或受击列表。原版移动处理、一次落地回调及实际行动时间保留。若原版状态导致移动重定向，广播真实位置而非客户端目标。

肉弹冲击、堕天一击、二段跳跃和英勇能量使用原版天赋及耗能。击退通过原版碰撞路径同步结算、归属实际英雄，只允许已审核的安全落点；单个可能触发未适配陷阱、植物或深渊的击退不执行。伙伴不受该能力伤害或强制位移。两个端点均在个人可见范围内才显示实际跳跃及击退动画；重连快照无瞬态轨迹。二段跳的三回合减耗 Buff 按原版时钟存档、恢复、使用一次并清除。单机的原版回调未修改。


### v27 个人状态栏、友军头顶血条与快捷栏

- 实体新增非负整数 `shield`，供原版友军血条及本人状态栏展示；仍仅按原有实体/视野披露规则发送，不扩大视野。本人原版经验、等级、职业、当前血量和饥饿从已有字段读取。新 `selfBuffIcons` 是接收者本人实际 Buff 的非透明原版图标 ID 去重列表，接收端严格检查范围及重复；不发送其他玩家的私有图标列表。
- `SET_QUICK_SLOT`：`cell` 是本人当前物品 handle 或 -1（清空），`quantity` 是 0–5 的快捷栏编号。服务端按本人当前背包重新校验 handle，拒绝过期、外人、越界提交，无物品转移或额外原版行动耗时。快捷栏仍采用原版独立 QuickSlot 和已有房间存档绑定。权威动作回执不泄露另一席物品 handle；快捷栏只能使用本人投影中的物品。
- 快捷栏短按使用支持的原版动作，长按选择物品/清空；复杂物品打开自己的物品操作菜单，不调用单机全局 Dungeon.hero。快捷栏设定按当前个人输入调度入权威提交，暂非完全即时的本地编辑。
- 自身左上状态栏、队友头顶原版血条、右上 RTT、横竖屏简化原版素材工具栏；额外联机操作折叠进菜单。倒地仍保留原版角色余烬环与救援规则。并非完整原版 GameScene 移植，详细 Buff 提示、点击拾取的完整单机自动交互和 Android 实机触屏仍待完善。


### v28 地面物品的准确点选与原版拾取耗时

- 可见普通地堆新增 `ashHandle`、`goldHandle`、`keyHandle`；既有 `itemHandle` 仍指普通顶层物品或原版进度奖励。空类别句柄为 -1；同一格的顶层可能就是该共享资源，另一类别或另一格不得复用句柄。关闭容器不披露任何内容句柄、数量或权限。
- `PICKUP_ASH`、`PICKUP_GOLD`、`PICKUP_KEY` 的 cell 现在必须是接收端看到的该资源正整数句柄，quantity=0。真实 socket 拒绝旧的 -1；权威端重新检查实际英雄位置、当前对象、当前堆叠数量及可交易状态。两席任何陈旧或外格句柄都不能使同一物品二次入账。普通金币和钥匙仍走原版拾取耗时，烬印仍为原版固定一行动时间，全部使用同一 Actor 调度器。
- 安全探索时，一次点击本人当前可见地堆可自动寻路，并在自己真正轮到行动、仍可拾取同一个对象时提交一次权威拾取。共享烬印、金币、钥匙与普通物品依次优先。不把新出现的同格物品当作最初点击的对象，不替本人拾第二堆。路径经过反复更新的已知地图，避开占用格、封闭容器及可见危险；进入战斗、受伤、倒地、暂停、切换楼层/流或目标失效时停止。明确取消可撤销尚未结算的动作，已经权威提交的移动不能回滚。
- 战斗或明确危险格仍保留主动移动与站在该格手动拾取，不凭客户端路线自动连续消耗战斗回合；远处容器点击暂未自动走到并开启，不宣称完整移植原版交互。Android 实机触摸仍未验收。


### v29 远距离地图交互与安全接近

- 关闭容器新增不透明的正整数 `containerHandle`，普通地堆或出售堆为 -1。句柄跟随真实 Heap 对象、容器类型、格及楼层世代；丢失团队视野、替换对象、开启或转层后旧句柄失效。与物品共享单调编号分配器，仍不公开封闭容器的任何实际物品句柄、数量、类型或诅咒内容。可见空堆不发送。
- 原有 `OPEN_CHEST` 的 cell 为目标地图格，quantity 改为正整数 `containerHandle`；`UNLOCK` 的 cell 为目标地图格，quantity 改为实际选中的原版锁门地形值。真实 socket 拒绝 quantity=0，权威检查实际相邻、本人视野、实时对象/地形、钥匙状态与原版行动边界；直接旧测试夹具仍可调用 quantity=0 的进程内旧路径。这些动作的回执以可见 targetCell 表示位置，不当作 Actor ID，保留原版开箱、诅咒、钥匙扣除、行动时间和各自恢复。
- 安全探索远处点本人可见宝箱/铁锁/水晶锁/关卡出口锁时，客户端逐行动重新规划到最近可达相邻格，抵达后只提交一次选中对象的准确操作。容器、锁状态、钥匙、本人视野、输入 epoch 变化，或受伤、战斗、暂停、倒地时取消；自动寻路不跨已知危险格。不会自动领取开箱后的内容，不会绕过原版诅咒、Boss 门禁或钥匙。战斗中不自动接近。
- 对已知楼梯，自动接近至相邻格后弹出原有确认窗；绝不自动站上楼梯、提交转层票、开始返程或结算。选择按钮时重新检查队伍状态、楼层/输入边界及相邻位置。阶梯格有容器时，该容器仍可显式开启。原版特殊骷髅钥匙锁目前未适配。

### v30：个人状态详情

- 本人 `selfBuffIcons` 保留原版可见图标，`selfBuffDetails` 为同一槽位真实 Buff 的只读列表（最多 64 行，`selfBuffDetailsTruncated` 表示截断）。同一图标的不同效果不合并，每项独立显示。其他槽位不接收这些详情；原有实体公开状态标签仍用于共同战斗协作。
- 每行含 `icon/name/description/type/mode/metric/turns/fade/red/green/blue`。经过明确审核的效果按实际持有者和原版数值生成原版语言说明、颜色和进度遮罩。只有确认使用原版持续时间语义的效果才显示回合数；未知数值为 -1，不能由客户端推算。静态说明和未适配的数值明确标识，不调用未知子类的动态描述或图形函数。字符串和数字受有界协议验证。
- 点左上角图标打开同图标的全部当前效果；点击头像的角色菜单可查看所有个人状态（超出状态栏十二个图标仍可查看）。窗口随已提交帧刷新，效果消失、转层或断线不会保留旧状态。查看详情只停止本地自动寻路，不提交行动、不消耗时间。保留原版普遍 buff 行为，尚未全部迁移职业专有 buff 的数值描述、颜色和自定义交互。

### v33：队友方位、救援阻碍与队伍协作（协议仍为 v30）

- 队友站立时，紧凑状态行显示已有公开位置推导出的八方位与直线格数；相邻时省略方位。不是实际路径距离，不揭示隐藏地形，不产生移动命令。自身原版风格左上状态及队友头顶血条保留。
- 倒地优先显示权威剩余救援回合与当前接收席的救援许可原因（距离、缺已鉴定治疗药剂、时停等）。点击可直接打开原救援确认，或仅查看阻碍；查看不消耗行动或药剂。已失落时提示商人召回，仍使用既有商店流程。
- 站立队友状态行打开队伍协作，药剂数仅从本人已公开鉴定的背包条目计算，不披露队友的私有药剂存量；玩家可沿用地面丢弃/拾取共享。明确选择跟随才提交既有 FOLLOW。
- 救援确认绑定权威流、楼层世代、输入 epoch、倒地 Actor ID 和当次倒地期限；状态变更、暂停、连接中断或许可失效时关闭，不能确认旧倒地。协作跟随窗口亦检查流、楼层、输入 epoch 与双人站立状态。原救援消耗（一瓶已鉴定治疗药剂、一回合原版调度、受击/移动中断、五回合流血期限）、通讯协议和 Boss 强度不变。

### v34：已知地图跟随及空状态清理（协议仍为 v30）

- 已存在的 FOLLOW 仍为主动输入、仅探索生效、只占自己的原版 Actor 行动机会。服务端从该席最新已提交或重同步投影的已知地图规划到队友相邻格的最短安全路线，允许先向远离队友的方向绕墙；每次只结算一个原版移动，绝不传送，不自动开箱/拾取/投票。
- 未知格、已披露陷阱、危险预警、坑、锁和占用格排除。临近实际步仍经原版安全检查；未披露障碍不能用于选择替代路径或泄漏其身份。无已知安全路线时停止该席 FOLLOW，以同一协议的 REJECTED_BOUNDARY/FOLLOW 回执提示手动行动，不消耗原版时间；相邻时仍只做本人待命，等带路者下一次实际行动。
- 权威边界拒绝另一席已经跟随、另一席失落/倒地的 FOLLOW，不允许无人带路的循环跟随。两人独立明确待命规则不变；战斗、受伤、断线和状态边界仍中断自动行为。三个原有跟随入口共享提示，不增加操作按钮。
- 联机 HUD 的空动作、方向、Boss 提示等明确隐藏；非空值改变才重建文字。修复底层文字组件空字符串仍渲染旧字形导致的错误状态残留，不修改单机文字组件。

### v35 passive Ring of Force / Ring of Arcana

Existing protocol 30 equipment masks now include these two original ring classes for legal explicit ring/misc (and talent-authorized third ring) slots. Authority executes native equip/unequip, owner-specific buff attachment, native upgrade scroll eligibility and recovery. The attacker owns Force's damage and trinket-adjusted RNG/cooldown; the actual attacker/defender owns Arcana's enchantment/glyph multiplier. Private inventory handles cannot be used by the other seat. No new command or payload fields; no Brawler's Stance activation action in this change. Ring of Wealth and Ring of King remain unsupported; individual special proc paths are not all audited.


### v36 — 力量戒指主动拳击架势（协议 v31）

装备中的已知力量戒指可投影本人私有布尔字段 `brawlerAllowed`、`brawlerActive`；非已知类型、不属于本人、未装备、失去背包或不具备原版武器技资格时不可激活。保留原有普通武器 `abilityAllowed` 瞄准敌人的动作。拳击架势复用 `WEAPON_ABILITY`，cell 为本人已公开装备戒指句柄，quantity 必须为本人当前地图格。服务端同时检查实际原版资格及当前 Actor，原生切换架势、第一次进入的天赋护盾、原本 50 回合蓄力惩罚状态和实际空手攻击模式；不会重设时间、移动标记或队友时钟，零时间也有独立权威回执。退出再进入已有架势不能刷新护盾；最后一枚力量戒指卸下按原版关闭架势。背包菜单及已有快捷栏调用同一动作，不增加永久操作栏按钮。未知戒指不以操作权限泄露类型（主动动作仅在其原版类型已知后开放，已知不要求等级也已知）。由于新严格投影，客户端和权威必须同时更新至 31，旧版握手拒绝。

### v37 — 财富戒指与共享掉落进度（协议仍为 v31）

财富戒指进入原版 `EQUIP_ITEM / UNEQUIP_ITEM` 许可槽位和升级路径，无新增客户端命令。普通随机战利品使用存活且可行动的两名角色中最大的非零原版有效财富加成（同值按固定席位选择），不是两名玩家相乘或相加；只有负值的诅咒财富仍生效，无财富时乘数为 1。原版宝箱及怪物死亡直接调用同一房间的奖励计数器；保留原版普通怪 1、精英 5、Boss 15 次的进度、随机间隔、品质分布与装备等级公式。丢弃、换人佩戴、转层、暂停或重连不重置。非行动/倒地和失落角色的财富不计入。既有房间缺失 wealth_ledger 字段时从未初始化计数开始；新存档精确保存 drop/equipment 两个范围验证字段。未安装双人房间时保留原版个人 Buff 计数器及原版随机调用顺序。

普通怪物基础战利品等级限制改用两名角色各自等级是否超限，包含已倒地/失落角色，防止低等级主角色替高等级队友刷早期怪；原版 FAST_BREAK 仅在原本适用的入口按本人计算，挑战和原有侧区例外不变。11 个高难怪物类中 13 个直接使用单人等级的判定同步改为共享限制。原始药水/卷轴默认池中的力量药水和升级卷轴权重仍为 0；现有预算计划不增加额外保障次数。重复开启已开放 HEAP 不产生第二次奖励。所有新增奖励仍是实际地上的共享原版物品。完整特殊区域和所有挑战组合尚未验收。

### v39 — 原版特殊实体投掷物（协议仍为 v31）

`THROW_MISSILE`、原版背包/快捷栏、地面拾取和丢弃的普通实体投掷物范围增加 LuckyCoin、SlimeBall、DamageGear 三类已辨识、无诅咒、基础等级、无附魔的原版实体。继续使用本人真实弹道、物品拆分、消耗、耐久及命中逻辑：幸运币命中给投掷者自己的下一击必中状态，史莱姆球命中给实际目标三回合 SlimeOoze（原版移动倍率 0.5），损坏齿轮按原版伤害和非黏附掉落结算。史莱姆球的原版视觉状态提示增加无 sprite 判定，不改变单机正常渲染。所有旧的目标、所有权、时序、升级弹组、联动附魔和特殊投掷天赋限制不变。机器人职业的齿轮维修动作、符文线特殊附魔和额外职业/专属装备仍未适配，本版仅增加实体投掷。


### v40 — 血之圣杯（协议 v32）

`PRICK_CHALICE` uses only the actor's server-issued equipped-item handle and quantity 0. All validation is repeated at the native scheduled decision. Inventory fields `chalicePrickMin` / `chalicePrickMax` are required integers, both -1 when unavailable; otherwise the native unmitigated range of the recipient's own identified, equipped, noncursed Chalice, with that owner's negative talent. Neither the item handle nor input sequence is disclosed to the companion. Native armor mitigation and RNG are used; one personal native action cost, no synthetic team tick. A lethal prick enters cooperative downing and grants no level. A successful prick invalidates the old risk-confirmation handle. The existing native inventory window offers an explicit confirmation and the native recovery HUD labels the action. Both peers and authority must be updated together. This is not a blanket enablement of other artifacts.


### v41 — 荆棘斗篷（协议 v33）

`RELEASE_CAPE` uses a private current equipped-item handle and quantity zero; the native authority rechecks full charge, ownership, known uncursed equipment, magic immunity, existing ThornsEffect, and life/branch at the owner's actual actor decision. New private inventory fields `capeCharge` (-1 if unavailable, otherwise 0–100) and `capeReleaseAllowed` (boolean) are required. Another seat's release cannot consume this charge, block this owner's charging, end invisibility or advance this owner's clock. Original damage/experience charging, release duration 10+native level, deflection RNG and mitigation preserved. Reflections credit the actual ThornsEffect owner to the real combat report. A successful release invalidates the stale handle; the owner's native Buff details provide remaining turns. Quick slots and inventory show the known charge percentage. Same-type artifact double-equip remains forbidden; only the two explicitly audited artifacts may be replaced via a selected slot. All other artifact lifecycles remain closed.


## v34 — 原版时停沙漏：时间冻结

- 按照原版实体拾取、鉴定和神器/杂项槽佩戴，沿用已审计神器换装规则。装备者独享充能与天赋；铜表按实际使用者计算。原版储存量为 5+等级。私有物品投影增加 `hourglassCharge`、`hourglassMaxCharge`（未知/不适用为 -1）及 `hourglassFreezeAllowed`、`hourglassStopAllowed`。快捷栏显示已辨识充能，物品动作显式选择冻结/结束。
- `HOURGLASS_FREEZE` / `HOURGLASS_STOP` 使用本人当代私有物品句柄（cell），quantity=0；扣除首次充能并接入原版 timeFreeze，不额外消耗世界回合。启停后旧句柄失效；其他玩家句柄、不适用状态、未鉴定、空充能、诅咒、魔法免疫、已有时间泡均拒绝启动。
- 冻结期间即使无敌人也使用战斗时钟，不按探索速度对齐；本人普通走路、攻击、等待按原版时间预算消耗，队友不被迫等待或消耗回合，原生世界时间不走。恢复世界后回到原探索/战斗调度。仍未开放所有冻结中的道具、技能和交易动作；另一原版模式 timeStasis 与沙袋升级尚未验收，不宣称完整神器支持。
- 双方收到实际 timeFreeze 公共状态；只有本人收到完整剩余时停时间、实际充能和操作权限。存档保留原版剩余充能、被动/主动 Actor 时间与延迟踏板；同一踏板只登记一次，解除时才结算，正常关闭保留的房间不触发弃置世界事件。重连不重放动作。两席受控原版 Actor、独立 JVM 保存恢复、两席真实 TCP 测试均通过。此项不是自然获得沙漏的全流程验收。


## v35 — 时间停滞与原版沙袋（承接 v34）

- `HOURGLASS_STASIS` 是不同于冻结的原版权威动作。cell 为本人当前代沙漏物品句柄，quantity=0；扣实际最多两格充能，以原版每格5回合（本人 TIME_SAND 天赋时10），再按本人铜表调整。启用本身是零耗时动作，随后本人隐身/麻痹，不接受新的个人操作，原版调度器自动结算本人的麻痹 tick；另一个英雄照常行动，怪物、环境与世界时钟正常运行。无敌仅保留原版的非不可避免伤害和新负面状态豁免，不新增保护。不可手动取消，实际 Actor 到期后恢复。即使没有敌人，暂时绕开探索对齐，避免拖住另一个玩家。
- 新私有字段 `hourglassStasisAllowed`，物品窗口和快捷栏菜单分别选择冻结/停滞；队友只收到共有原版状态，不收到本人私有真实剩余时间或物品句柄。本人 Buff HUD 显示实际剩余时间。断线仍暂停房间；重连/独立 JVM 存档恢复主动效果原始 Actor 时钟、充能和派生隐身/麻痹计数，不重复扣费或补饥饿。停滞内的输入在双方验证中拒绝。
- 沙袋是原版消耗性升级，不占背包。仅真实持有已鉴定、非诅咒、未满级沙漏的玩家可用实际地面拾取或购买；不会产生第二神器或超过+5，升级后旧句柄失效，继续使用实际原版拾取时间。两席实际生成 D6 商店均只有一份物理沙袋、原价300金币，非持有者不可购买。后续原版生成比例由 `ShopRoom.sandBagsToSpawn` 保留，生成时携带真实选定神器（不切换 Dungeon.hero），生成成功后才按实际在售件数记账，失败布局重试不扣配额；原楼层回访不再生成。D11/16/20-21的完整自然获取链条仍未验收。
- 两席受控生成 D1 原版 Actor、独立 JVM 写/读、双 TCP 停滞/冻结、两席 D1→D6 原版商店（清敌/定位/控制 Boss 伤害的夹具）均通过；未宣称自然获得沙漏或全游戏完成，冻结中其他道具/技能仍有关闭路径。图形入口编译验证，真实 Android 操作未完成。


## v36 — 丰饶之角（原版神器）

- `HORN_SNACK`、`HORN_EAT`：cell 为当前私有丰饶之角 handle，quantity=0，分别消耗 1 格或按持有者自身饥饿值计算的原版格数（至少 1，不超过当前充能）。用原版食物积分、饥饿/Buff、天赋、统计及行动时间；进食技巧可降低本人耗时，合作模式行动时间最低为零，不倒拨世界时钟。无需队友同时进食。
- `HORN_FEED`：cell 为私有神器 handle，quantity 为同一持有者当前私有食物 handle（不是份数）。仅支持已审计的原版食物白名单，一次真实 detach 一份并按原版 `gainFoodValue` 累计，每 300 食物积分一级，满级 +10。献祭不恢复饥饿或计算食用次数；诅咒禁止献祭和充能，但已有充能仍可食用。
- 私有库存增加 `hornCharge`、`hornMaxCharge`、`hornStoredEnergy`、`hornMealCharges`、`hornFeedAllowed`、`hornFoodEligible`。不可见数值为 -1，禁用动作格数为 0；未辨识神器不披露数值。其他玩家无对应库存句柄；共享行动回执不含神器/食物 handle。有效动作后撤销原 handle；客户端重连重新获得权威本人物品视图。
- 原版经验充能、外部 ArtifactRecharge、被动 Actor 附着/存档恢复均按真实所有者；保留小数充能、半份献祭积分以及原版神器生成唯一性。快栏为原版默认小吃，库存可选饱餐/献祭，原版图标和容量计数。
- 边界：目前仅接入 `Food.supportedCoopFood` 白名单食物，未全面审计奇异/自定义食物、所有衍生天赋和分支。测试中的两个同类物理神器是隔离用例，不表示自然生成两份。


## v37 — 失落观战、权威商人召回报价及真实旅程

- 每个视角新增 `recallEligibility` 和 `recallMerchantId`。仅 `READY` 投影当前本人相邻且个人视野内的原版商人实体 ID；其他状态 ID 为 -1。具体状态包括 NOT_ACTIVE、NOT_LOST、TOO_EARLY、BUSY、TIME_FROZEN、NO_ASH、NO_GOLD、TOO_FAR、NO_SPACE、READY。商人/落点/资源条件在提交 `RECALL` 时服务端重新校验；恶意客户端不能使用未披露、遥远或失效商人。
- `RECALL` 原有价格公式和交易内容不变：D6 500 金币，后续按深度递增，消耗一个灰烬凭证，原角色、职业、物品及 ID 保留，恢复半生命，落在本人相邻的合法未占用非楼梯地格。失落座位不可提交动作，也不投票转层；在线时以幸存者视野观战；复归恢复自身相机。失落者离线不阻断幸存者，若由商人复归仍离线则房间暂停等待其重连。
- 菜单明确展示缺灰烬、金币不足、距离、落点等原因。确认窗绑定原 stream/generation/epoch/merchantId/price，失去资格立即关闭；显示、取消或旧报价都不能耗金币或时间。
- 测试端严格验证商人 ID 与本人的个人视野、邻接、生命状态、金币/灰烬余额一致。自然图形旅程可显式启用 `--allow-recall`，允许真正失落观战、幸存者合法转层/召回；终点仍要求两位原角色均 ACTIVE、有独立行动及共同到达回执，不把单人通关视作双人验收。


### v38：原版以太锁链（v46）

- `CAST_CHAINS`：cell 字段为本人当前装备的私有物品句柄，quantity 为地图目标格。权威仅认可真实所有者、已鉴定/已装备且有充能的原版锁链；双方 ACTIVE 行动资格和输入序列沿用原调度器。
- 原版已探索/映射地格、可步行连通性、拉敌距离扣充能及临墙锚点检查。敌人须在施放者个人视野内，不允许移动队友、友军、不可移动目标或穿越楼层的深渊落点。敌人与自己移动按原版场景占格执行；二级强化锁链拉敌不耗世界时间，距离大于一时返还一格充能；拉自己仍耗一回合。
- 私有库存 `chainsCharge`、`chainsSoftCap`、`chainsCastAllowed`；未鉴定充能/软上限为 -1。经验加成和持续充能使用实际拥有者，保留原版超充软上限及精确分数充能，存档恢复本人被动 Actor。客户端背包与快捷栏直接瞄准。可见回执使用现有投射轨迹和位移字段；双方只接收已披露坐标，暂用通用紫色施法轨迹而不是完整原版锁链动画。
- 受控原版 D1 两席实际输入、拉敌/锚点、强化天赋耗时、错误目标/诅咒/免疫/句柄拦截、两席新 JVM 恢复和实际经验归属，以及双 TCP 镜像、重连通过；自然掉落及真实 Android 操作仍待验收。


### v39：原版预知护符与运行时生物调度（v47）

- `SCRY_TALISMAN` 使用本人当前有效私有装备句柄及地图方向格；权威复用原版 Ballistica/ConeAOE 与距离夹取，最低 5 格充能、等级/充能决定最大探查距离、实际距离向上取整扣充能。未鉴定、未装备、诅咒、魔免、队友句柄及本人位置拒绝；不读取客户端提供的锥形路径。
- 原版扇区内揭示暗门/陷阱、地图、怪物和物堆，分享合法探查后的地形与团队发现；本人临时 CharAwareness/HeapAwareness 独立，原版持续时间到期，队友的 renderFov 不替代本人视野；范围内可搜索陷阱的危险预知也只看持有者视野。先前已探查而本次发生改变的地格也更新共享地图。保留原版经验递增、每敌首次发现追踪及充能、被动 Actor 进程和分数存档。
- 私有库存 `talismanCharge`（0..100）、`talismanRange`（0..25）、`talismanScryAllowed`，未知物品前两者为 -1，装备菜单及快捷栏进入地图方向选择（允许瞄准未知地图内部）。两席共享真实动作编号、个人输入序列独立，施法轨迹按收件者个人可见端点裁剪，方向未披露时不发布目标格。暂用通用占卜轨迹，未完成独立真实 GL 菜单专项或 Android 实机验收。
- 修复原版无图形权威中 `GameScene.add(Mob[, delay])` 的生物调度缺失：运行时生物必须加入真实 Actor 集合，保留原版整数延迟；Swarm/SwarmH 分裂无无头图形 Pushing Actor。保存前验证当前层所有 mobs 已注册，拒绝写入不完整存档；严格恢复校验仍保留并报告额外/缺失演员，不修改历史损坏存档。测试用真实原版攻击分裂两席、独立 JVM 恢复后行动及坏状态拒绝均通过。

### v40 — 盗贼袖章（敌人）

- `STEAL_ENEMY`：本人当前私有袖章句柄 + 本人视野内相邻敌人格，禁止队友、商人、隐藏拟态、无效装备、诅咒、魔免、空充能、过期或他人句柄。使用原版瞬时动作（不推进世界时钟）、1 充能、原版突袭倍率/弱化、经验和升级，执行本人神器效果。
- 原版单项普通死亡战利品由同一个 `StolenTracker` 控制：一次实际抽取、一次结果；成功时死亡不再生成该项，失败保留正常死亡掉落；两名玩家不能独立重抽。原版金币进入共享钱包，支持的物品直接归实际偷窃者，无法收取的物品留在真实地面。队伍最高等级限制保留。特殊/保证/多项死亡奖励、Boss 奖励及红包挑战不参与敌人扒窃抽取。
- 私有装备信息新增 `armbandCharge`、`armbandMaxCharge`、`armbandStealAllowed`；不向队友发送私有句柄。双端事件仅投影各自可见目标格和共享行动编号。快捷栏显示充能、背包使用进入相邻敌人瞄准。商店偷窃报价/逃跑后全队库存失效尚未接入，不能用该指令偷商人。

### v41 — 盗贼袖章（商店）

- `STEAL_OFFER`：本人私有报价号与商品号，服务端绑定座位、实际商人库存、已装备袖章实体与私有句柄、商品价值、当前充能、等级及原版成功率/消耗；不接受客户端传入价格或概率。本人邻近且可正常行动、容量足够、受审计的完整原版实体才可报价；回购商品不适用，背包仍按本人独立购买配额。离开、断线/恢复、装备或库存变化后旧报价不再有效。
- 使用原版 Thievery 成功率、充能消耗、经验和本人天赋。成功无金币扣除，原版拾取耗时并只转移一份实际商品；本人充能变化，双方共享库存同步。意外收取失败时实际物品落地，不重复生成。
- 失败不扣金币、充能或拾取时间；原版商人逃跑，双方该商人的实体/虚拟库存、个人背包、回购、出售、偷窃报价及该商人的复活服务同时失效。钱包与烬印保留。必定成功的报价直接操作，否则原版风格窗口明确提示全队关店风险，取消不推进时间。
- 仅本人收到 `stealQuote`、`stealChargeCost`、`stealChancePermille`；已提交的共有事件 `shopTheftResult` 为 0（无）、1（成功）、2（失败）。私有报价不进入共享事件，快照/断线恢复不重播结果。

### v42 — 预知眼（瞬间的预知）

- `ACTIVATE_EYE`：本人当前私有实体句柄，无目标/额外参数；已鉴定、未诅咒、本人佩戴、当前可行动、未魔免、>=20 充能且未达本人原版容量才可激活。使用原版 `storeMomentaryForesight`，一次20点充能、增加一次本人存储闪避，不推进本人或队友行动时间。实际原版攻击结算只消耗受到敌方攻击的角色的闪避；优先保留原版其他必定闪避与诅咒命中规则。
- 本人自然闪避和经验获得按原版阈值升级，独立被动充能按本人原版锁层再生许可和戒指倍率。私有 `eyeCharge`（0..100）、`eyeCapacity`、`eyeDodges`（本人佩戴时实际 Buff 次数，否则-1）、`eyeActivateAllowed`；未鉴定或非该类型不披露。状态栏显示实际原版 Buff 数字和详情；背包和快捷栏可激活。共同行动事件不披露本人句柄/其他席输入序号，重连快照不重播事件。
- 原版被动 EyeRecharge 的 Actor 编号、时钟及状态纳入本人装备存档；保留独立瞬间预知 Buff 和小数充能。载入不重新抽取闪避、不强行重设次数。

### v43 — 时空道标

- 已鉴定且本人装备的原版 LloydsBeacon 使用原版内部等级 0..3、充能上限 3..6、原版经验与戒指充能倍率。个人物品句柄校验、诅咒/魔免/麻痹/失落/非本人、过期句柄拒绝。非该类型或未鉴定字段为 -1。储存实际被动 Actor 编号/时钟、小数充能及个人标记，修正升级后读档错误地把上限重置为 3 的问题。
- `BEACON_SET`：本人道标，0 额外参数，消耗 1 个本人原版行动时间，不消耗充能；锁层、贴近敌人、危险落点拒绝。 `BEACON_RETURN`：3 充能、12 原版经验、1 个本人行动时间；仅同楼层、原版允许的连通区域，不能落入队友/敌人占据处、陷阱、植物、坑洞及危险祭火，不能越过新锁区。共同持有护符时按原版返回限制禁止设定/返回。禁止独自跨层，标记不会替队友移动。
- `CAST_BEACON`：1 充能、4 原版经验、1 个本人行动时间；目标本人或视野内可被原版射线命中的活敌人。本人随机传送限同一连通区；敌人按原版传送/AI 逻辑；不允许瞄准其他玩家。与原版一样，合法施放但没有可用落点仍消耗充能。原版天赋、隐身消除及充能经验按本人执行。
- 私有库存字段 `beaconCharge`、`beaconCap`、`beaconMarkerDepth`、`beaconMarkerCell`（非当前层为 -1）、`beaconSetAllowed`、`beaconReturnAllowed`、`beaconZapAllowed`。菜单许可为不泄露远处隐蔽敌人或陷阱的提示，执行仍由权威重新校验。已提交的传送轨迹按收件人视野裁剪，个人道标与物品句柄不进入公共事件。快捷栏显示充能并支持瞄准，本人背包新增设定/返回/传送选项；专门的完整 Android 道标操作回归仍待测试。

### v44 — 骷髅钥匙

- `KEY_INSERT`：本人当前已鉴定、已佩戴的神器私有句柄，目标为自身视野内已探索格。服务端以真实门、箱子及地格状态重新判定，原版铁锁 1 充能、金锁箱 2、水晶锁/箱 5、重新锁门及障壁 2；神器打开已重锁门免费。保留原版经验、一个本人行动时间、本人天赋及原版充能倍率。
- 锁和容器变更属于唯一共享地图；替代钥匙按当前楼层真实剩余锁数计算，多余的共享钥匙只弃置一次，即使由另一个角色捡取也正确处理。普通交互可强行打开重锁门，无需额外钥匙或占用神器充能。禁止突破 Boss 封锁和楼层出口。
- 障壁采用原版 3/5 格原生 KeyWall Blob、10 回合后恢复地图碰撞和视野，协议危险掩码 bit 28，客户端青色标记和避障；不得将队友、无合法落点的敌人或危险格封入墙。门和障壁支持经过预检的可见普通敌人一格原生击退并发送裁剪位移回执；门口普通掉落物使用原版随机散落实际实体，不重新生成。特殊容器、危险落点、隐藏敌人和特殊 Boss 位移拒绝。
- 本人库存增加 `keyCharge`（-1/0..8）、`keyCap`（-1/3..8）、`keyInsertAllowed`；未鉴定/非此神器不披露。零充能时仍可免费打开已重锁门。背包及快捷栏可进入瞄准。实际升级上限、充能、被动 Actor 与障壁状态纳入保存恢复。正式 Android 与专门的真实 GL 像素级外观验收仍未完成。

## v53 — optional friendly fire and cooperative displacement (protocol 45)

New rooms and old checkpoints default to friendly fire disabled. The authoritative room input kinds `FRIENDLY_FIRE_ON` and `FRIENDLY_FIRE_OFF` require cell -1, quantity 0, current input epoch and a fresh authenticated seat sequence. Both connected active heroes must consent to enable; either seat can disable/cancel the proposal. Proposals are cleared by disconnect/downing and are not persisted. The committed setting is checkpointed and survives reconnect. Setting inputs consume no actor time or world action revision; a changed setting invalidates the old scheduled input epoch and clears automation. Each frame requires three boolean fields: `friendlyFire`, `firstFriendlyVote`, `secondFriendlyVote`. A frame cannot contain two outstanding votes, or a vote alongside enabled friendly fire.

The native GUI exposes the setting in More → 友伤设置, with visible enabled/proposal state. When enabled, an active visible companion is a valid direct melee target and can receive audited ranged attacks and wand effects, blast knockback, chains pull, beacon teleport and SkeletonKey door displacement; target validation, legal safe movement, native charges/cooldowns/accuracy/damage and individual actor clocks still apply. The original alignment is not changed: enemies retain normal AI, beneficial ally interactions remain ally interactions, and PvP damage is not credited as enemy output in the PvE combat report. Actual hostile player actions enter the combat cadence; enabled alone does not permanently force combat. Native downing/rescue remains in force, rather than a separate arena rule. Downed/lost heroes are not valid direct targets.

Disabled rejects aimed hostile teammate attacks and audited harmful displacement. Known player-attributed friendly damage and known player-sourced ordinary fire ignition/burning are blocked. Unowned or mixed-provenance environmental effects, hazards and self damage remain normal native mechanics. This is not a universal guarantee over every unsupported original ability, potion or terrain callback. Unverified landings across floors, traps, plants and unsupported effects remain restricted even when enabled. Protocol 45 requires both clients and authority to update together.

Tests in both seat orientations: native direct and scoped damage rejection, enemy damage unchanged, one proposal and disconnect cancellation, mutual confirmation with no native turns, actual melee each direction, chains pull, blast damage and knockback, beacon and key displacement, peer opt-out, native lethal downed lifecycle, fresh-JVM setting restore. Two authenticated real TCP clients in both seat orientations independently validate synchronized proposal, enabled state, no world revision/time change, shared chains displacement and actual melee HP, reconnect, opt-out and attack rejection. No dedicated graphical/Android interaction test or all-ability PvP certification yet.

v54 retains protocol 45. A settings popup becomes obsolete if the public room option or either pending vote changes and cannot send its old action. External movement of either hero during another actor's native action invalidates stale input even if HP loss is zero and the room already uses combat cadence. Commands from the old epoch cannot act on the new coordinates. Normal self-movement still uses its original path and exploration scheduling. A two-seat real graphical menu/tap fixture plus a no-damage, already-combat beacon displacement and queued-input rejection test now cover these rules. The actual graphical clients passed both proposal orientations, HP synchronization, HUD and disable; physical Android touch acceptance remains open.

## v62 — owned consumables, honey and native chasm descent (protocol 53)

Clients and authority must update together. The inventory projection adds mandatory private `honeyShatterAllowed`, `honeyThrowAllowed`, `honeyEatAllowed`, `masteryPotionAllowed`, `masteryTargetAllowed`, `inspirationTierMask`, and `dragonBreathAllowed`. `HONEY_SHATTER`, `HONEY_THROW`, `HONEY_EAT`, `USE_MASTERY`, `USE_INSPIRATION`, `DRAGON_BREATH` resolve only the acting player's current physical item handles; target item handles and selection tiers remain private. Directional casts and pot throws expose only permitted visible cells/traces, never inventory handles. `PIT_DESCENT` is a consensual shared-floor transition from the same known adjacent native chasm; one vote cannot move the floor. Feather Fall protects only its owner. Delayed PitfallTrap applies native falling damage/bleeding to caught heroes on the current shared floor, preserving the other seat and native non-hero falls, with the existing collapse warning mask. This forced-trap adaptation intentionally differs from solo immediate floor descent.

## v78 — native class ability extension (protocol 72)

All clients and the authority must update together. Preserve all existing intent ordinals; append `NINJA_THROW_PREPARE`, then `SLIME_ABSORB`. The former uses the native terrain mode as its quantity, not a client-supplied effect or energy amount. The latter addresses a currently visible, adjacent, physically present, owned native mucus actor, with quantity zero. The authority rechecks ownership, actor life, skill prerequisites, and actual terrain before accepting an action. The original fractional/zero-time clock remains authoritative.

The owner's private native inventory now projects `droneBlueprintMask` (only the five audited combat-drone models), `droneProgramAllowed`, and existing tool charge/make/command/upgrade permissions independently. `DRONE_MAKE` quantity 0 selects the base drone only when no combat blueprint is known; 1–5 select the owner's classified, physically learned combat models. Programming an existing live base drone preserves the native actor location and ownership and cannot spend another player's physical scroll. The mask is validated as a bounded integer, not truncated. Ninja's private projection adds preparation/cost/permission/gas-safety state and the private capture-permission state; the other seat cannot read those fields or the inventory handle. Native armor targeting remains owner-recomputed; the Decoy command consumes neither game time nor armor charge. Native Spring healing uses the receiver's actual status and an attributed healthy/active target; it does not replace the cooperative rescue mechanism.

The new abilities are tested in controlled isolated class fixtures. The production class and specialist eligibility lists are intentionally not widened. Unknown curse state or unaudited effects remain restricted, without an observable distinction based on hidden properties. No live VPS configuration or release is implied by this protocol change.

## v79 — native DarkSlime hook and expanded drone models (protocol 73)

The existing 117 intent ordinals are unchanged; append `DARK_HOOK` only. The new intent carries the chosen visible cell and quantity zero. Authority revalidates the actual DarkSlime owner, native buff/cooldown, target life/visibility/attack-delivery eligibility, personal FOV, twelve-cell path, native first legal pull destination, and current friendly-fire agreement. The hook itself consumes zero native time and sets the original 65-game-time cooldown. Player consent is checked at delivery; concealed enemies and unaudited terrain/plant/trap destinations are rejected without expenditure. Harmful roots and Ooze retain source; the actual rooted enemy's kill reward is attributed to the genuine unexpired hook receipt. Area/ambient gas uses proven per-cell caster provenance, not a global hero. Different-source mixtures do not invent a caster.

`DRONE_MAKE` extends stable model IDs 6 Scout, 7 Mirror, 8 Protect, 9 Escort; the original 0–5 remain unchanged, and the mandatory private `droneBlueprintMask` now accepts 0–511. Private inventory and permission validation continues to use the actual owner of the physical tool and scroll. Actual native auxiliary effects, summon identity, HP, timers, controller, floor migrations, and private scout visibility are preserved. Bomb and Chaos models are still excluded.

MadSlime uses the existing enemy-cell `TARGET_ARMOR_ABILITY` (visible, adjacent, original strength restrictions, owner-bound armor). RapidWaterfall uses the existing untargeted `ACTIVATE_ARMOR_ABILITY`, then the actual persistent RapidWater blob Actor advances on its own native clock. For its volume it uses the existing StormCloud water particle display bit; the real wet terrain, fire clearing, trap removal and displacement are shared world state. Each proven caster owns its native directional knockback and fiery damage; mixed-source cells retain water conversion and unattributed environmental damage without a fabricated directional owner. NEW_TRAP reward talent remains restricted until the ReclaimTrap item's own activation is adapted. Clients and authority must update together; no additional class/subclass production admission is implied.

## v91 集成候选（协议 81，非正式发布）

新增受控原版 Elastic、Displacing、Pressurized、Explosive 主攻击及副作用诊断；未审计落点、连锁物和皇冠公共入口继续限制。战塔治疗药剂按实际角色递归库存、实际拆分/落地及物理物品守恒；普通战塔正式入口仍关闭。修复晶化耐久测试随机闪避条件，真实闪避不减耐久，真实命中才减耐久和统计实际伤害，正式游戏规则不变。私人邀请码沿用严格 TLS 和原有认证，使用前显示完整地址/席位/指纹，绝不自动连接或持久化令牌；图形窗口及 Android 真机仍待测试。


## v92 私有死亡决策和跨层失物保管（协议 82，受控候选）

- 服务端为认证槽位提供本人 `ankhOfferToken`、`ankhConfirmed`、`ankhExpired`、`ankhKeepHandles`。另一席不可读取本人保留物品句柄或选择。新增 `ANKH_CONFIRM`（两个实际保留句柄，允许空选）与 `ANKH_DECLINE`；过期、重复、外来、无效请求不改变物资及原版时钟。确认本身不推进游戏时间。断线后恢复原决策；两人均倒地时不提前结算仍待决的复活。
- 回收背包标记保存真实所有者，跨层仍保持唯一；避免陷阱移动、坑洞、重复死亡、失物碰撞、商店付费召回造成丢失或复制。原版 D5 两类封闭 Boss 场景及 WeakFloor/PitRoom 的受控测试；终局前仍需回收活动角色失物，永久失去的队员不阻塞通关及返程。
- 战塔 Fury BurnAndFreeze 保留原版随机选择和延后执行；实际五类普通药剂、肉类、独有道具保护、本人/怪物来源、队友伤害撤回、实际持续燃烧与冷冻。未经适配的危险药剂效果拒绝进入诊断，不缩减原版池。
- 以上未祝福复活公共入口及战塔公共入口保持关闭；D10/D15/D20/D25 封闭战斗的完整重生、其余 Fury 危险分支和手机双机实测仍是缺项。不能当作发布验收或公网部署授权。


## v93 集成候选（协议仍为 82）

- 原版 D10 两种监狱 Boss 场景的受控重生诊断覆盖原生阶段切换、Boss 战警告、私人选择与真实倒地角色位置、物理遗失背包保管。随原版地图阶段改变，同一件所有者标记在连通合法格重新落地；原版普通暂存物资流程不变。队友永久失去时保留其物理标记，不能卡住幸存者的原版阶段推进。
- 元素斩 Sweeping：原生扫击、主目标物理攻击、击杀后续目标与真实掉落、副目标效果以及队友伤害同意/撤回，保留原版动作时间、实际冠冕充能；当前为受控诊断，不开放尚未全部审计的皇冠能力。
- 战塔 Fury 冷冻药剂净化：真正由原版 Frost 破碎原版净化药剂，使用原版连通范围气体清除与永恒火的特殊完整墙体规则，区别本人和怪物来源。真实两席、原版盗贼物品保管、独立进程存档及 TCP。
- 未祝福十字架、战塔与元素斩受控诊断的正式门禁仍不变；D15/D20/D25、返回特殊 Boss 及其他原版随机危险分支仍需完整适配。并非正式发布。


## v94 集成候选（协议仍为 82）

- 友伤关闭为认证房间、认证槽位、严格单调且未使用的请求序号、正确载荷约束下的单向权限撤销。若该关闭请求发出后，原版击退或回合边界已推进输入 epoch，允许处理来自本房间历史 epoch 的有效关闭请求；仍拒绝未来 epoch、负值、错误房间、重复及断开槽位。开启保持当前 epoch 双方同意。关闭不消耗原版时间，实际清除双方旧输入。真实双 TCP 从原版击退产生 epoch 变化，先在旧代码稳定复现拒绝、再验证修复；不改变实际伤害。
- 本人未确认复活选择在房间暂停时不标记为已经展示，队友连接并恢复后自动打开。已用两个座位轮流先连接的真实双桌面 GL 客户端验证实际窗口、物品选择、零时间确认与本人真实复活。未祝福复活门禁保持关闭。
- Fury 毒气、麻痹气和漂浮药剂的原版冷冻破碎，持久化每格真实来源及扩散，区分本人、原来怪物、混合来源；持续伤害计入实际盾/生命、依当前友伤同意决定。Fury 火焰等未完整审计危险分支仍保持门禁。
- 战塔实际 War 进入已有燃烧时，受保护指挥官的本人生命、盾、物品、冷冻与地形不被燃烧持续效果伤害，原版燃烧时长仍自然减少；旧单机与非受保护情况不改变。不是正式发布。
