# DM400 DamageGear 独立诊断（未验收）

原版 v79 基线：36978b111b5361b2c00c4fb7b0c4ce0df8f0fa57。执行器离线，隔离分支仅进行原版维修适配和 CI 验证，不是发布候选。生产 DM400 开局与专精门禁保持，未合并本地 v80 工作树。

- FIX_DAMAGE_GEAR 附加于现有输入枚举；独立诊断协议 74。未来 v80 整合时须与其他新增枚举和字段统一版本及编号，不得直接冲突合并。
- 真实 owner、物理道具、原版维修耐久和实际生命恢复，一单位原版时间，保留满血允许、未知装备属性不作为许可或额外预览。私人收据不会公开物品句柄。背包提供原版修复，快捷栏默认投掷不变。
- 定向测试为两席实际 Actor、两个实际 TCP 客户端与重连。测试夹具只设置职业/道具/HP/耐久等已说明的受控状态，实际消费/调度/协议仍走生产逻辑。原版主职业门禁未改，因此完整 DM400 房间新 JVM 恢复须待后续真实准入诊断；本轮只验证本体 item Bundle 持久状态，不声称完整职业存档通过。
- 未运行时见实际 CI 状态，不宣称通过，不部署 VPS。

## Verified remote checkpoint

Commit `97b361401c663a8788de7d711936f52361172d5e`, GitHub Actions run **52609116135**, job **162794452429**: Java production and test compilation, message encoding, both actor seats and both TCP seats passed. The TCP fixtures execute native repair, verify private inventory permission/handles, one physical unit consumed, peer unaffected, owner-only action receipt, and disconnect/reconnect. Actor fixtures additionally verify full-health usage, stale/foreign handle rejection, non-DM400 rejection, native bundle quantity/durability and infinite-use healing cap. No production class admission; not a release branch or a full Android/desktop regression. Remaining DM400 crown/skill and other class/subclass gates stay closed. Separate local v80 worktrees must be inspected before merging; protocol enum append/version conflicts must be resolved with regression coverage.

The general privacy workflow's tracked-content scan passed at the same SHA; the history scan identified the already-public recovery audit note as not yet registered. This subsequent checkpoint registers only that reviewed exact path and keeps all credential/history checks enabled.
