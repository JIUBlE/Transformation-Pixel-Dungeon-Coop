# Java 原版联机权威服务端：独立运行（开发检查点）

本包只包含原版 Java 权威服务端运行所需文件。不是经过完整双人通关验收的正式发布包。请勿启动公网服务或接触 VPS，直到对应提交完成《FINAL_DELIVERY_CONTRACT.md》所有验收并取得用户的部署授权。

## 不需要 Gradle 的本机运行

解压后，在解压目录运行，Java 17；先在该进程的私有环境中配置两个不同的随机 64 位小写十六进制令牌：`TPD_NATIVE_SLOT0_TOKEN`、`TPD_NATIVE_SLOT1_TOKEN`。不要把令牌写入命令行、仓库或构建日志。

```bash
java -cp 'lib/*' com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeServer assets ./room 27182 123456789 WARRIOR MAGE
```

PowerShell 使用 `"lib/*"`。房间目录不能与 assets 互相嵌套，需独立可写；不要使用原版存档目录。续局必须使用同样的种子和职业。默认为 `127.0.0.1`，而非互联网接口。

## TLS 部署参数（仅在最终验收之后）

- `TPD_NATIVE_BIND`：监听地址，默认 `127.0.0.1`。明确设置成非回环地址时必须同时配置 TLS，否则拒绝启动。
- `TPD_NATIVE_TLS_KEYSTORE`：独立的 PKCS#12 文件路径，包含唯一私钥、有效 X.509 证书。不能公开私钥。
- `TPD_NATIVE_TLS_PASSWORD`：PKCS#12 密码，通过专用进程的受限秘密环境/服务配置提供，不写入启动命令、构建制品或日志。
- `TPD_NATIVE_SLOT0_TOKEN` 和 `TPD_NATIVE_SLOT1_TOKEN`：两个随机凭证，分别分发。部署端须独立核验并提供证书的 SHA-256 指纹，客户端不自动学习/接受未知指纹。
- TLS 客户端与服务端均仅允许 TLS 1.2 或 1.3。没有证书指纹的公开地址使用系统 CA 和主机名验证；游戏的公网输入界面要求手工填写经过核验的指纹。本机 TLS 测试也可填写指纹。

不使用旧 Python 试炼服务的 systemd 单元。未来专用 Java 单元必须有非 root 用户、独立服务目录、证书权限、内存/CPU 限制、端口冲突检查和回滚；禁止替换现有游戏或自动交易程序。当前仅实现传输与本地独立运行入口，没有部署任何线上服务。

## 校验

用构建 Agent 运行 `:core:runCoopNativeTlsSmoke`，其在本机生成临时证书并测试两个真实 TCP/TLS 客户端的游戏同步、拒绝错误指纹/明文/错误令牌，身份隔离、移动、消费、断线暂停和重连。不是两个图形客户端的完整验收。
