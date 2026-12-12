# 需求-设计双向追踪表（完善版）

| 需求编号 | 需求摘要 | 架构模块 | 数据/接口 | 界面原型 | 验收条件 |
|---|---|---|---|---|---|
| R1 | 活动信息录入与校验 | 表现层、PlanController | DTO 校验，I1 POST /api/plans | 图3-7 表单页 | 示例2：缺失必填拦截提示 |
| R2 | 调用 AI 生成方案 | PlanService、LlmClient、PromptBuilder | I1，Plan/PlanSection 持久化 | 加载态、图3-8 结果页 | 示例1：完整生成六节方案 |
| R3 | 方案预览与编辑 | PlanController、ResultParser | I2 GET、I3 PUT | 图3-8 结果页 | 编辑后保存内容一致 |
| R4 | 文档导出 | ExportController | I4 GET /export | 结果页导出按钮 | 确认后导出与预览一致 |
| R5 | 历史方案管理 | PlanRepository | I5 GET /api/plans | 图3-6 首页卡片 | 列表可查、可回填 |
| R6 | 失败重试与模板兜底 | LlmClient、TemplateService | 内部模板，异常分支 | 错误提示条 | 示例4：自动切换模板模式 |
| NFR | 性能/安全/可用性 | 全分层 | 超时控制、环境变量密钥 | 按钮加载态、防重复提交 | 响应 ≤15 秒，无密钥入库 |
