# 原版 Java 联机协议 v2（本机开发验收）

**不是正式发布或 VPS 部署说明。** v1 Python 试炼保持独立。v2 已从原版真实随机关卡及双角色 Actor 调度器输出真实 TCP 状态，仍需正式游戏画面、完整职业和行为、完整持久存档覆盖、实际 APK 与全流程验收。已有本机 TLS 运输层测试；当前禁止正式公网部署。

## 本机启动

每个房间单独一个 JVM，由一个权威线程持有原版 `Dungeon`、`Actor`、两个真实 Hero 和访问过的关卡。监听地址固定 `127.0.0.1`，默认端口 27182；开发时可换空闲端口。启动前配置两个不同的 32 字节随机 token，使用独立环境变量传入（不应持久写进源码、文档或服务端日志）。

```bash
export TPD_NATIVE_SLOT0_TOKEN="$(openssl rand -hex 32)"
export TPD_NATIVE_SLOT1_TOKEN="$(openssl rand -hex 32)"
./gradlew :core:runCoopNativeServer -PcoopPort=27182 -PcoopSeed=123456789
```

可选 `-PcoopRoom=/absolute/isolated/room`、`-PcoopHero0=WARRIOR`、`-PcoopHero1=MAGE`。目前构建器下载在开发环境仍不可用，Gradle 任务已配置但未实际验收。JDK17 全核心手工编译及 Java 实际 TCP 测试通过。入口类也可使用已正确编译的全核心运行时 classpath 直接运行：

```bash
java -cp "$TPD_CORE_CLASSPATH" \
  com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer \
  core/src/main/assets /absolute/isolated/room 27182 123456789 WARRIOR MAGE
```

## TCP 消息

- 每条完整 UTF-8 JSON 对象以 LF 结束；客户端请求 8192 字节上限，v2 服务端响应 262144 字节上限。禁止重复键、嵌套请求字段、非整数输入。最多 6 个连接（仅两个已认证槽位），每连接限速 100 消息/秒，认证 5 秒、无合法完整请求 12 秒超时。输入队列 128 条，单连接发包队列 64 条；溢出断开。网络线程绝不调用原生 Actor。单机兼容旧版 v1 的 8192 字节接收限制。
- 首包允许 ping；身份认证必须发 `hello`，`protocol:2`、`slot:0/1`、该槽的 64 位十六进制 token。两个 token 不可相同，固定时间比较，禁止用一个 token 占另一个槽位或顶掉当前连接。认证成功收到 `welcome` + 本人 `snapshot`。身份成功后 slot 只取自连接，不能由后续输入指定。
- 心跳 `{"type":"ping","nonce":1}` → `{"type":"pong","nonce":1}`；不计游戏回合。原客户端 RTT 每两秒采样，六秒过期。
- 动作格式：`{"type":"input","stream":"当前地图流ID","epoch":0,"sequence":0,"kind":"WAIT","cell":-1,"quantity":0}`。序列号按已认证槽位单调递增。流 ID 阻止上层旧动作，世界 epoch 阻止模式/断线/楼层变化前的旧动作。客户端不得提交金币、伤害、血量、坐标状态、物品实例。来源/目标句柄与数量按现有 Actor 约定，具体检查由权威队伍执行。
- 返回 `input_ack` 的 queued 仅表示通过输入边界，进入真实调度器的待执行动作，而非动作实际成功；执行失败会发送该槽的 `action_rejected`，已结算事件在 `frame` 中。自动等待、跟随、楼梯确认可能生成同修订号的 `snapshot`，不能当作新增动画。
- `snapshot` 是当前完整私有视图，可同修订号刷新暂停/epoch/确认状态；`frame` 是提交后的完整顺序视图，修订每次 +1。地图更换使用新 stream 与更大的 floorGeneration，重置修订号。缺帧发 `{"type":"resync"}`，不重放历史动画。客户端只动画已接受的顺序事件，完整 snapshot 直接重置视图。
- 共享已探索 terrain（未知为 -1、暗门/暗陷阱保密）、teamFov、可见角色/怪物/地面物、共享金币/凭证/钥匙/商店公共报价、生命/观战/回合/恢复/贡献数据。个人 FOV、镜头 FOV、槽位背包句柄、个人商店报价与本人输入序列只发给相应槽位。三个 FOV 采用每格一位的 0/1 字符串。断开存活角色暂停调度，LOST 观战者断线不暂停。重连使用同一个 token，拿到当前完整视图和 lastSequence 后从下一序列继续。
- `status` 为 PARTY_FAILED、NATIVE_STOPPED、NATIVE_FAILURE 等终止状态。原生未移植路径异常时权威停止推进，不尝试重复 partially applied 动作或发送未确认失败状态；正常团灭终态仍可用 snapshot 查看。

## 已验证与限制

`CoopNativeNetworkSmoke` 在同一测试 JVM 中用独立权威线程和两个实际 Java TCP 客户端，真实随机首层测试错误认证、地图一致、隐藏物品句柄、真实移动、陌生物品句柄拒绝、真实饮用、私有输入序列、断线暂停、同房间重新认证与 RTT。药水使用明确物品夹具；不等于实际从首层一路通关。v1 Java TCP 与 RTT 回归通过。

当前已支持 WARRIOR/MAGE/HUNTRESS/ROGUE/DUELIST 基础职业；完整原版 GameScene 渲染/触摸、所有原生动作、主线全面 Boss、完整存档覆盖及实际公网部署尚未完成。正在开发，不应替换已有 VPS 上任何服务。

### 客户端画面所需投影补充

地图帧提供原版楼层的 `tilesTexture`、`waterTexture`（客户端只能从本地明确允许的资产表选择，不能加载服务端任意路径）。角色实体提供可见职业、等级、护甲阶数、怪物精灵类的短标识及敌对/阵营信息；精灵短标识用于客户端白名单匹配，不能直接反射加载任意类。每个槽位独立收到本人的力量/经验数据和背包显示名称、明确已知的等级、已鉴定诅咒状态；未知诅咒始终隐藏。等级展示使用物品已知原生等级，避免为了绘制 UI 去重复采样某些有随机副作用的临时强化函数。

### 原生联机客户端（当前开发检查点）

主菜单“双人联机 → 原版地牢联机（开发版）”进入 `CoopNativeScene`，不更换 `Dungeon.hero`，不加载本地随机副本，不使用旧试炼的格子数据作为真实地牢。仅投影协议 v2 已提交的地图、生命、物品与个人视野。原版本地贴图白名单与 92 种原版怪物首帧匹配；未知精灵使用明确的色块占位，不进行反射加载。共享探索区在个人视野之外变暗。收到修订连续、可见且相邻的移动事件时使用短插值；完整 snapshot 丢弃旧插值，不重复播放事件。高负载时合并画面，不保证每一个世界事件均动画播放。暂未使用完整原版 GameScene 的攻击特效、陷阱、自定义 Tilemap 或所有怪物状态动画。

UI 支持本地端口和槽位令牌、个人短按等待 / 长按待命（松手停止）/ 明确跟随 / 取消、探索区域已知地形寻路，战斗只发送单步/攻击请求、楼梯双人确认、拾取、本人背包装备和已适配药水卷轴、商店购买/出售、战报、倒地救援、商人召回、观战镜头和 RTT 读数。输入 ACK 不等于已执行：普通动作等待同槽权威事件或拒绝；自动模式、楼梯票属于即时输入状态。离开前台发送取消，服务端仍是唯一回合来源。图形场景尚未实机启动验证，UI 布局、操作手感、更多精灵/地形表现和所有原版物品、职业、Boss 仍需开发和验证。

实际回归：全量 Java 主源码手工编译通过、`CoopNativeNetworkSmoke`（真实 TCP 首层）通过、`CoopNativeProjectionSmoke`（纯地图寻路）通过。Gradle 8.13 wrapper 下载被当前执行环境网络限制阻止；请本地构建 agent 在真实环境运行编码检查和 APK 任务，不准绕过编码验证。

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
- `hazards` 是接收者 renderFov 内真实 Blob 的稀疏 [cell, bitmask, …] 整数序列。bit 1 腐蚀、2 火焰、4 毒气、8 麻痹、16 冰冻、32 蛛网、64 诅咒火焰（与普通火焰分开），允许共存。每个格至多一项；客户端仅画地图状态，不扩散、不自行计算伤害。视野外格不发布。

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
