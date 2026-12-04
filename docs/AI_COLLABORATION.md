# Codex 与 DeepSeek Harness 自动协作

Codex 负责拆分任务、开发主线、复核结果和整合验证；DSH 负责独立只读审查。
用户已在本次协作中授权向 DeepSeek API 发送相关项目源码，用于协作开发和审查。密钥、密码和无关个人文件不属于发送范围。

## 调用入口

将任务写入 UTF-8 文本文件，然后由 Codex 执行：

```powershell
./scripts/invoke-dsh.ps1 -TaskFile <任务文件绝对路径>
```

脚本使用桌面安装附带的 `dsh.cmd headless`，通过标准输入发送任务，通过标准输出收回报告。当前入口固定使用 `read-only` 权限模式，未启用自动修改、合并或提交。

DSH headless 默认禁用客户端凭据服务。脚本使用临时配置覆盖，仅为该次调用启用现有凭据服务；不复制密钥，不改变桌面端配置，结束后移除临时覆盖文件。需要在 Harness 中配置 DeepSeek API Key；账户登录凭据不能替代这条 API 调用所需的 Key。

## 在 DSH 的编队页观察协作

从 DSH 的项目会话发起任务。桌面配置已启用 **Codex subagent** 和 `dsh-context`，完全退出再打开 DSH 后加载。`subagent_codex` 每次委派都会启动一个独立的 Codex 子会话。`dsh-context` 的「编队」页从主会话读取委派与回报记录。先前的 headless 脚本独立运行，结果由调用方接收。

隔离联调已确认 DSH 发出委派并收到 `CODEX_FLEET_OK`。桌面配置使用同一版本的插件和经 npm SHA-512 校验的 Windows 运行包。桌面窗口捕获超时，编队界面的最终显示待验证。若插件升级后提示缺少 Windows 运行包，可以在 DSH 的「插件 → 官方」重新安装与当前版本匹配的 **Codex subagent**。

Codex 子 Agent 当前配置为 `gpt-5.6-luna`。要自行切换，编辑 `C:\Users\C\.dsh\profiles\desktop\cordis.patch.yml`，在 `id: subagent-codex` 的 `config` 下修改 `model` 为账号支持的模型 ID。保存后完全退出并重新打开 DSH，新的委派采用新设置。该字段负责 Codex 子任务的模型，DeepSeek 主会话的模型由 DSH 对话界面选择。

第一次可用下面的任务验证委派和回报：

> 请调用 `subagent_codex`，把任务命名为「Codex 协作验证」。让它只回复 `CODEX_FLEET_OK`，这次验证只使用这条文本。收到回报后，请说出 Codex 实际返回的内容，并保留本次委派记录。

运行期间在同一会话切到「编队」，查看「协作任务」和「事件检查」。验收以真实的委派记录和 Codex 回报为准。DSH 官方子 Agent 接口回传最终结果或失败诊断。Codex 的逐步工具调用和内部上下文可以在 Codex 一侧查看。

参考 [DSH 官方 Codex 子 Agent 文档](https://github.com/deepseek-ai/deepseek-harness/blob/dsh-v0.2.2-rc.5/packages/subagent/subagent-codex/README.md) 和 [dsh-context 插件说明](https://github.com/bowenliang123/dsh-context)。

## 任务约定

- 指定目的、允许读取的文件与需要排除的内容。
- 禁止读取凭据、环境密钥和无关文件；指定不运行数据库或外部业务服务。
- 输出文件位置、触发条件、影响、代码依据及最小修复建议。
- 区分确定缺陷和待确认疑点，明确测试是否实际运行。
- Codex 必须复核报告；静态审查结论不等同于运行验证。

当前脚本同步等待单个任务，状态由调用进程管理。尚未实现任务队列、超时取消、独立开发目录和补丁自动整合。
