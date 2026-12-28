# VPS 交接：双人联机试炼服务器

> **历史试炼 v1 文档，不是现行 Java v2 MOD 的上线流程。** 当前正式联机开发尚未完成完整端到端验收，不得按此说明把 Python 试炼部署成正式游戏。请先阅读 [START_HERE.md](START_HERE.md) 和最终验收合同。

**目标只部署当前的联机试炼服务。不是部署原版完整多人游戏。不要执行仓库原有的 ops/server_bootstrap.sh，它会安装和更改其他全局服务，不适用于这台已有生产服务的 VPS。**

## 已知网络
- 公网 SSH：VPS_PUBLIC_HOST:VPS_SSH_PORT -> 内部 TCP 22。
- 公网游戏：VPS_PUBLIC_HOST:VPS_GAME_PORT -> 内部 TCP 27182。
- 不需要 UDP、额外 NAT、数据库、Docker、Nginx、反向代理或全局服务更新。
- SSH 凭证不在交接包；通过用户授权的安全方式获取，避免在日志、文件和报告写明密码。

## 1. 部署前只读确认
使用现有授权连接。不得探索交易程序源码、私有环境变量、密钥、持仓或交易数据。
确认：
- OS 和 python3 版本（最低 3.10）、openssl、systemd 是否存在。
- 内部 TCP 27182 是否未被监听：`ss -H -ltnp 'sport = :27182'`。
- CPU / 内存 / 磁盘资源余量：`nproc; free -m; df -h /; uptime`。
- 是否已有 tpd-coop 用户、目录、服务或同名部署：检查 `getent passwd tpd-coop`、`test -e /opt/tpd-coop`、`systemctl status tpd-coop.service`。
- 除端口查询外，只需查看系统资源，不读取游戏服务器和交易程序配置，不输出完整命令行或环境变量。
如果端口有占用、现有同名部署、资源不足或者 Python/openssl 缺失，停止并报告，等待用户授权确定替代方案。禁止强行杀进程或升级原服务。

## 2. 单独安装
以下为首次安装示例。仅在只读检查确认安全后执行，并由部署 Agent 逐步核实成功。不要执行其他安装脚本。
1. 把本包 server/coop/coop_server.py 和 probe.py 上传到临时唯一目录；把 ops/tpd-coop.service 上传到同一临时目录。
2. 新建专用、禁止登录的系统账号：
   ```sh
   useradd --system --no-create-home --shell /usr/sbin/nologin tpd-coop
   install -d -o root -g tpd-coop -m 0750 /opt/tpd-coop /opt/tpd-coop/tls
   install -o root -g tpd-coop -m 0640 coop_server.py /opt/tpd-coop/coop_server.py
   install -o root -g tpd-coop -m 0640 probe.py /opt/tpd-coop/probe.py
   ```
   如果既有相同账号或目录不属于本项目，绝不要覆盖。
3. 创建本服务独有证书，密钥保留在 VPS，绝不上传给聊天机器人。示例为 90 天测试证书：
   ```sh
   umask 077
   openssl req -x509 -newkey rsa:2048 -nodes -days 90 \
     -subj '/CN=VPS_PUBLIC_HOST' \
     -addext 'subjectAltName=IP:VPS_PUBLIC_HOST,IP:127.0.0.1,DNS:localhost' \
     -keyout /opt/tpd-coop/tls/key.pem -out /opt/tpd-coop/tls/cert.pem
   chown root:tpd-coop /opt/tpd-coop/tls/key.pem /opt/tpd-coop/tls/cert.pem
   chmod 0640 /opt/tpd-coop/tls/key.pem /opt/tpd-coop/tls/cert.pem
   openssl x509 -in /opt/tpd-coop/tls/cert.pem -noout -fingerprint -sha256 -dates
   ```
   给用户 SHA-256 指纹（通过可信的已验证远程管理连接获得），不要给私钥。客户端填写服务器地址和指纹。更新证书后需要重新提供真实的新指纹。
4. 使用提供的 systemd unit。仅启动 tpd-coop.service：
   ```sh
   install -o root -g root -m 0644 tpd-coop.service /etc/systemd/system/tpd-coop.service
   systemctl daemon-reload
   systemctl enable --now tpd-coop.service
   systemctl status --no-pager tpd-coop.service
   ```
   unit 独立用户、只读文件系统、MemoryMax=160M、CPUQuota=25%、TasksMax=24、Nice=5。配额初始为非常保守的值；若 VPS 约束特殊，先报告，不调整其他程序资源分配。
5. 查明服务商安全组及现有防火墙，只按需新增 **TCP 27182** 的规则，且不修改/删除现有规则。不可关闭防火墙、不可重启 VPS，不可触碰交易服务/其他游戏服务，不可修改 SSH 配置。若无权限或有疑问先问用户。
6. 验证服务本身：
   ```sh
   ss -H -ltnp 'sport = :27182'
   python3 /opt/tpd-coop/probe.py --host 127.0.0.1 --port 27182 --ca /opt/tpd-coop/tls/cert.pem
   systemctl show tpd-coop.service -p ActiveState -p MainPID -p MemoryCurrent -p CPUUsageNSec
   ```
   该探针只创建一个测试房间、用两个 TLS 客户端同步移动和等待。完成后测试房间会在无人连接超过 30 分钟后按需回收。试炼进度不保存到磁盘。
7. 外网验证应从拥有合法外网访问权限的独立客户端执行。不能用 VPS 自己的公网地址回环结果替代独立客户端验证（NAT 可能不支持回环）。可安全导出 **公开证书**（不是密钥）供测试端作为 CA，执行：
   ```sh
   python3 probe.py --host VPS_PUBLIC_HOST --port VPS_GAME_PORT --ca cert.pem
   ```
   如尚无外部客户端，请明确报告“公网尚未验证”，不要假装联机成功。

## 3. 回滚与验收
- 本机/公网探针、资源限制、原有服务仍正常三项分别报告。
- 不修改其他服务，不使用 killall、pkill、docker prune、重启主机、包升级。
- 若出现影响，在获得授权后只停止/禁用 `tpd-coop.service`；不删除任何既有目录，也不清空日志。
- 用户接收地址 VPS_PUBLIC_HOST:VPS_GAME_PORT、真实证书 SHA-256 指纹和到期时间，以及本机/公网验证结果。
- 当前是试炼协议 v1，最多 8 个房间、32 个连接；房间内只有两人。
- 不要在 IP/公网地址仍未验证时把服务器宣称为正式可用。

> 公开源码与 Git 历史中不应包含用户真实 VPS 地址、外部映射端口或密码；实际部署 agent 只从本地私有交接配置和用户授权的秘密存储取得这些信息。
