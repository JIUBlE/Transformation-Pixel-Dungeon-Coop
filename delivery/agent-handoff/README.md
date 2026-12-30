# 双人联机 本地 Agent 交接包

本目录保存已交付的全部交接工具及原始制品内容哈希。APK、Java 服务端及对应源码从已经通过的 Actions 制品取得，而不是放进 Git 对象历史。

**状态：** 原候选固定提交 d254ce301cb954ebe6083864c5359101e5e5fc5c，协议 91。双 Android 模拟器已实际验证；剩余正式验收与公网部署必须由本地 Agent 完成，不得伪造通过、不触碰已有服务。不是正式生产版本。

下载完整 ZIP 优先使用本仓库的 `agent-handoff-d254ce3` 预发布附件。

若 Release 尚未生成，可从原 Actions 制品重组完全相同的 28 个文件（外层 ZIP 的时间戳哈希可能不同）：

```bash
git clone --branch coop/agent-handoff-d254ce3 --single-branch https://github.com/JIUBlE/Transformation-Pixel-Dungeon-Coop.git tpd-agent-handoff
cd tpd-agent-handoff
gh run download 52738201052 --repo JIUBlE/Transformation-Pixel-Dungeon-Coop --name local-ANDROID-PAIR-INSTALLABLE-CANDIDATE-d254ce301cb954ebe6083864c5359101e5e5fc5c --dir /path/to/original-candidate
python delivery/agent-handoff/package_handoff.py --payload /path/to/original-candidate --output /path/to/TPD-coop-agent-handoff-d254ce3.zip
```

原制品须在有效期内下载；如使用 gh，登录使用用户本地已有 GitHub 权限。ZIP 组装器会核对每个文件，不会访问 VPS 或更改 releaseReady 状态。解压后先读根目录《给本地Agent的任务.md》。
