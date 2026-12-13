# 运行时 Harness 设计与实现

## Harness 定位

Harness 是组织模型与工具运行的外围程序，不拆成独立服务。它负责把模型的工具调用请求变为受控的真实执行，并维护上下文、检查结果、控制停止与记录日志。

## 职责与模块映射

| 职责 | 负责类/方法 |
|---|---|
| 任务输入与编号 | AgentRunStore.create 生成 runId，AgentRun 保存目标 |
| 上下文组织 | AgentRun.messages，按顺序保存 system、user、assistant（含 tool_calls）与 tool 结果 |
| 模型调用 | LlmClient.complete，携带工具 Schema，含超时与重试 |
| 工具分发与权限检查 | ToolRegistry.dispatch，白名单查找，ArgValidator 校验参数 |
| 人工确认 | AgentHarness.awaitConfirmation/confirm，等待并读取用户决定 |
| 停止控制 | AgentHarness.cancel 与循环中的步数、时限检查 |
| 结果检查 | AgentHarness.checkSuccess，独立统计并核对数字 |
| 日志记录 | AgentStepRecord 记录每步工具、参数摘要、结果、错误与耗时 |

## 实际控制流程

启动后进入循环：调用模型，若返回工具调用则逐个校验并执行，把结果以 tool 角色加入上下文；若返回最终回答则用独立统计核对，不符则反馈让模型有限次修正。一次模型调用及其触发的工具执行计为一步。

## 关键限制由程序执行

工具白名单、参数 Schema 与枚举、最大步数 6、总时限 60 秒、确认等待 30 秒、写操作必须确认，均由代码强制；模型无法调用白名单外的函数或命令，提示词只作引导，不能替代这些限制。

## 工具失败处理

工具参数错误或执行异常时，错误信息以 tool 消息回传模型，由模型在剩余步数内修正；达到步数或时限仍未成功则结束并说明原因。
