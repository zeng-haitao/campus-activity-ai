# 集成边界、接口统一与模块职责

## 1. 集成边界

集成目标是把实验7 的生成能力接入实验4 的基础软件，使用户从集成页面完成“填写表单—AI 生成—预览编辑—保存确认”。本项目无账号体系，不涉及登录鉴权；关键输入校验与权限（白名单、预算、分节）由后端负责，不依赖界面限制。

## 2. 字段对应表

| 含义 | AI 原型 | 基础软件 | 统一处理 |
| --- | --- | --- | --- |
| 标题 | GeneratedPlan.title | Plan.title | 统一为 title |
| 分节名 | GeneratedSection.sectionType | PlanSection.sectionType | sectionType |
| 分节内容 | GeneratedSection.content | PlanSection.content | content |
| 预估预算 | GeneratedPlan.estimatedBudget | 无 | 生成结果，需 ≤ 预算上限 |
| 预算上限 | GenerationInput.budgetLimit | Plan.budgetLimit | budgetLimit |
| 输入参数 | GenerationInput | PlanRequest | 字段名称一致 |

## 3. 状态对应表

| 集成任务状态 | 是否落库 | 对应方案状态 |
| --- | --- | --- |
| PENDING / PROCESSING | 否 | 无 |
| SUCCESS（未保存） | 否 | 无 |
| 保存后 | 是 | GENERATED |
| 确认后 | 是 | CONFIRMED |
| FAILED / CANCELLED | 否 | 无 |

## 4. 错误信息统一

接口错误统一走全局异常处理：字段校验失败 VALIDATION_FAILED（400）、资源不存在 NOT_FOUND（404）、状态冲突 INVALID_STATE 与重复 DUPLICATE（409）、内部错误 INTERNAL_ERROR（500）；集成任务内部用 errorType 区分 OUT_OF_SCOPE、PARSE_ERROR、MODEL_ERROR，并在任务响应中给出可操作提示。

### 4.1 错误分类与可操作建议

| 故障来源 | 触发场景 | 任务/HTTP 状态 | 用户可执行动作 |
| --- | --- | --- | --- |
| 输入非法 | 字段缺失、预算/人数越界 | 400 VALIDATION_FAILED | 按提示修改后重新提交 |
| 模型拒绝 | 超出校园活动范围（OUT_OF_SCOPE） | 任务 FAILED | 修改主题后重试或转人工 |
| 模型/网络异常 | 超时、连接中断、5xx（MODEL_ERROR） | 任务 FAILED，记录 errorMessage | 直接重试或转人工录入 |
| 解析/校验失败 | 返回无法解析、分节缺失或预算超限 | 任务 FAILED，列出 validationErrors | 重试生成或转人工 |
| 错误状态写入 | 对 FAILED/非 SUCCESS 任务执行保存 | 409 INVALID_STATE | 先核对状态，重新生成后再保存 |
| 无检索命中 | RAG 未检索到相关片段 | 不阻断，退化为模型直答并标注 | 正常使用，必要时人工核对 |

### 4.2 降级策略

- 异步生成不阻塞界面：处理中仅展示“处理中”与取消按钮，不编造进度百分比。
- 任何异常都在 runTask 内捕获并收敛为 FAILED，保证不产生半成品数据；FAILED 页面提供“重新生成”和“转人工录入”两条出口，用户可安全退出。
- 重试写操作前先核对状态：saveTask 仅在 SUCCESS 时允许落库，否则抛 IllegalStateException 返回 409；保存本身 synchronized 且幂等，重复提交返回同一编号，避免重复落库。
- 取消采用协作式中断：模型 HTTP 调用无法即时终止，落库前检查 cancelRequested，迟到结果在已取消时直接丢弃。
- 故障注入：控制流测试用 Mock 令生成服务抛出异常（模拟超时、网络中断），验证任务进入 FAILED、不落库，且恢复后重新提交可成功保存。

## 5. 模块职责

- 集成页面：采集输入、展示处理中与可编辑结果、发起保存与确认。
- IntegratedController：接口入口与参数校验。
- IntegratedGenerationService：异步任务编排、取消与落库。
- PlanGenerationService：模型生成、解析与校验。
- PlanService：方案持久化、更新与确认。
- 数据层：Plan、PlanSection 落库与查询。
