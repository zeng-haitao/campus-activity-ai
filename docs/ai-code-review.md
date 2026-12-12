# AI 辅助编码协作与审查记录

## 任务

让 DeepSeek 生成预算校验工具类 BudgetValidator，用于校验活动预估费用是否超出预算上限。

## 关键输入

向 AI 说明：Java 8、静态方法 validate(BigDecimal budgetLimit, BigDecimal estimatedCost)，要求两个参数非空、预算非负、预估费用大于 0 且不超过预算，违反时抛 IllegalArgumentException 并带中文提示。

## AI 建议与采用情况

AI 初稿采用 final 类加私有构造、用 compareTo 比较 BigDecimal，核心判断逻辑正确，这部分予以采用。

拒绝/调整点：初稿未写 package 声明，无法直接放入项目编译；异常消息只描述规则、不带实际数值，出问题时难以从日志定位。

## 人工修改

补充 package com.example.campus.util；在异常消息中追加实际预算与预估数值；其余比较逻辑保持 AI 初稿不变。

## 测试验证

为修正后的类编写 7 个单元测试，覆盖正常、相等边界、两个 null、负预算、零费用、超预算。结合接口层 8 个测试，共 15 个测试全部通过。

## 关键代码为何正确

BigDecimal 是浮点对象，不能用 == 或 equals 比较大小（equals 还会受标度影响），AI 初稿使用 compareTo 并以 ZERO 为基准，能正确判断正负与大小关系；“不超过”对应 compareTo(budgetLimit) > 0 才拦截，相等时放行，语义准确。

## 局限与代码审查结论

局限：该工具类目前是独立静态工具，尚未接入 AI 生成环节（实验5接入后用于预算二次校验），且不处理货币舍入，调用方需先确定标度。

按“不存在的接口、无用依赖、遗漏异常处理、安全问题”逐项审查：未发现调用不存在的方法或类；未引入多余依赖；null 与各非法分支均有异常处理；无外部输入拼接、无文件路径或 SQL 拼接，不存在注入风险。
