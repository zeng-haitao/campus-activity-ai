# RAG 模块调用与后续使用说明

## 模块依赖与调用方式

- 依赖组件：KnowledgeBaseService（加载切分）、TfidfRetriever（检索）、LlmClient（模型调用）、RagService（编排）。
- 调用方式：业务代码注入 RagService，调用 answer(question)；对外通过 POST /api/rag/ask 接口访问，请求体为 {"question": "问题"}。
- 输入：单个问题字符串，不能为空。
- 输出：RagAnswer，含 sufficient 标志、answer 文本和 sources 来源列表（片段编号、来源文件、相关度评分）。
- 失败返回：检索无相关片段时 sufficient=false 并给出“资料不足”提示；模型调用失败时由 LlmClient 重试后抛出 LlmCallException，由全局异常处理返回统一错误结构。

## 知识库准备方法

将 Markdown 资料放入 src/main/resources/kb 目录，启动时自动加载并按 200 字符、30 字符重叠的策略切分；更新资料后重启应用即可生效。

## 页面与接口入口

- 页面：/rag.html，输入问题后显示回答与参考来源。
- 接口：/api/rag/ask。

## 是否继续使用 RAG

继续使用。理由：对比测试显示 RAG 在事实准确性、抑制无依据内容和来源可追溯上明显优于直接调用，正好契合活动方案需要符合学校制度、预算可核对的要求。后续将把 RAG 接入活动方案生成环节，用于校验流程与预算是否合规。

## 当前局限与下一步

- 局限：关键词检索无法理解同义改写，阈值依赖当前样例；知识库规模较小。
- 下一步：扩充知识库，引入同义词或向量检索作为补充，并将 RAG 校验结果接入方案生成主流程。
