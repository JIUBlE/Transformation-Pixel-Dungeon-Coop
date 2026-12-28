# 蜕变地牢双人合作 MOD：开发及交付入口

上游原版 GPL 项目之公开 fork：[JIUBlE/Transformation-Pixel-Dungeon-Coop](https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop/tree/coop/development)。`master` 保留上游，`coop/development` 为联机检查点分支。没有重新制作上游资产；联机新增代码及自有的救援凭证素材与现有许可证一起提供。

**当前未达到正式发布标准，不要部署 VPS，不要把试炼或 headless smoke 当作完整可玩版本。** 开发者在本地原版引擎测试两独立角色及 TCP 客户端，但正式 Android APK、真实两个图形客户端完整随机地牢通关及完整单机兼容回归仍未验收。只有最终交付报告指定的提交及构建物通过全部验收，才进入用户另行授权的部署阶段。

- [统一构建、本地双客户端验证](LOCAL_BUILD_HANDOFF.md)：从开发分支克隆；Gradle/Android/JDK 环境、Java 权威服务端和席位连接。
- [当前原版引擎开发进度](ORIGINAL_ENGINE_PORT.md)、[法杖迁移进度](WAND_AUTHORITY.md)、[协议](NATIVE_PROTOCOL.md)、[持久化](ROOM_PERSISTENCE.md)：已验证范围与未适配限制。
- [独立 Java 服务端运行参数](NATIVE_SERVER_RUNTIME.md)、[验收矩阵](ACCEPTANCE_MATRIX.md)：包括 TLS 和手动实机门槛。
- [最终验收及部署交付合同](FINAL_DELIVERY_CONTRACT.md)：完整可回滚交付、专用服务隔离与私密配置规则。
- `DEPLOYMENT.md`、`AGENT_PROMPT.md` 是早期独立 Python v1 试炼的历史文档，**禁止用于部署正式原版 MOD**。Java v2 已有本机和 TLS 网络回归、独立服务端 ZIP 构建任务及一键本地验收入口。公网部署和最终发布包必须等正式发布门槛。

公开仓库不包含用户 VPS 登录地址、外部映射端口或密码。实际配置由本地部署 agent 从用户安全提供的私有配置获得，不得提交到 Git。现有游戏服务器、自动交易程序的稳定性优先；只准使用独立服务和经核对的 TCP 27182，不准重启主机或更改原服务。
