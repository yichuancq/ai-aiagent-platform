# AI Agent 执行流程图

## 1. 用户操作流程图

```mermaid
graph TB
    A[用户输入查询] --> B[创建AgentContext<br/>会话ID/变量]
    B --> C[调用AgentBrain.execute]
    C --> D[执行核心流程]
    D --> E[返回执行结果]
    E --> F[用户收到响应]
    
    style A fill:#667eea,stroke:#4c51bf,color:#fff
    style B fill:#764ba2,stroke:#553c9a,color:#fff
    style C fill:#667eea,stroke:#4c51bf,color:#fff
    style F fill:#10b981,stroke:#059669,color:#fff
```

## 2. Agent 核心执行流程

```mermaid
graph TB
    Start([AgentBrain.execute<br/>主入口]) --> Step1[1. 初始化阶段<br/>记录开始时间<br/>创建会话标识<br/>初始化ThoughtProcess]
    Step1 --> Step2[2. 开始思考<br/>startThinking<br/>创建思考过程对象<br/>添加观察步骤]
    Step2 --> Step3[3. 意图识别<br/>analyzeIntent<br/>调用IntentUnderstanding<br/>分析意图类型<br/>计算置信度]
    Step3 --> Step4[4. 任务规划<br/>createTaskPlan<br/>TaskPlanner.createPlan<br/>提取总体目标<br/>分解为子任务<br/>选择可用工具]
    Step4 --> Step5{5. 执行任务计划<br/>executeTaskPlan}
    Step5 -->|循环开始| Step6{获取当前任务}
    Step6 -->|task != null| Step7[执行子任务<br/>executeSubTask]
    Step7 --> Step8[更新任务状态<br/>完成/失败]
    Step8 --> Step9[移动到下一任务<br/>moveToNextTask]
    Step9 --> Step10{检查完成<br/>所有任务完成?}
    Step10 -->|否| Step6
    Step10 -->|是| Step11[6. 结果综合<br/>synthesizeAnswer<br/>收集完成任务<br/>汇总执行结果<br/>生成最终答案]
    Step11 --> Step12{7. 记忆保存<br/>enableMemory?}
    Step12 -->|是| Step13[保存到记忆<br/>saveToMemory<br/>保存查询<br/>保存思考步骤<br/>保存执行结果]
    Step12 -->|否| Step14
    Step13 --> Step14[8. 返回结果<br/>BrainExecutionResult]
    Step14 --> End([结束])
    
    style Start fill:#667eea,stroke:#4c51bf,color:#fff
    style End fill:#10b981,stroke:#059669,color:#fff
    style Step5 fill:#f59e0b,stroke:#d97706,color:#fff
```

## 3. 任务执行子流程

```mermaid
graph TB
    Start([executeSubTask]) --> Type{任务类型}
    
    Type -->|INFORMATION_GATHERING| Info[信息收集处理<br/>handleInformationGathering<br/>理解查询<br/>收集信息<br/>返回结果]
    
    Type -->|COMPUTATION| Calc[计算处理<br/>handleComputation<br/>检查计算器工具<br/>执行计算<br/>返回结果]
    
    Type -->|TOOL_CALL| Tool[工具调用处理<br/>handleToolCall<br/>评估工具<br/>权限检查<br/>执行工具<br/>记录结果]
    
    Type -->|REASONING| Reason[推理处理<br/>handleReasoning<br/>执行推理逻辑<br/>添加推理步骤<br/>返回结果]
    
    Type -->|VERIFICATION| Verify[验证处理<br/>handleVerification<br/>验证解决方案<br/>检查完整性<br/>返回结果]
    
    Type -->|SYNTHESIS| Synth[综合处理<br/>handleSynthesis<br/>综合所有结果<br/>生成最终答案<br/>返回结果]
    
    Info --> Result[返回任务结果<br/>Map<String, Object>]
    Calc --> Result
    Tool --> Result
    Reason --> Result
    Verify --> Result
    Synth --> Result
    
    Result --> End([结束])
    
    style Tool fill:#667eea,stroke:#4c51bf,color:#fff
```

## 4. 工具调用详细流程

```mermaid
graph TB
    StartNode([handleToolCall]) --> LoopNode[遍历所有可用工具]
    LoopNode --> CheckNode[1. 权限检查<br/>permissionManager.shouldExecute]
    
    CheckNode -->|通过| Hook1Node[2. 执行前钩子<br/>notifyBeforeUse<br/>记录状态<br/>验证参数<br/>记录开始时间]
    CheckNode -->|拒绝| SkipNode[跳过该工具]
    
    Hook1Node --> ExecNode[3. 执行工具<br/>tool.execute(params)]
    
    ExecNode -->|成功| Hook2Node[4. 执行后钩子<br/>notifyAfterUse<br/>记录状态<br/>计算时长<br/>保存结果]
    ExecNode -->|异常| ErrorNode[异常处理<br/>notifyError]
    
    Hook2Node --> LogNode[5. 记录决策日志<br/>decisionLog.logDecision<br/>记录工具选择<br/>记录执行结果<br/>记录执行时长]
    ErrorNode --> LogNode
    
    LogNode --> MonitorNode[6. 更新监控指标<br/>monitor.recordToolCall<br/>增加调用计数<br/>更新平均时间<br/>记录成功/失败]
    
    MonitorNode --> NextNode{还有工具?}
    SkipNode --> NextNode
    NextNode -->|是| LoopNode
    NextNode -->|否| ReturnNode[返回工具结果列表]
    
    ReturnNode --> EndNode([结束])
    
    style Hook1Node fill:#667eea,stroke:#4c51bf,color:#fff
    style Hook2Node fill:#667eea,stroke:#4c51bf,color:#fff
    style ErrorNode fill:#ef4444,stroke:#dc2626,color:#fff
```

## 5. 任务规划流程

```mermaid
graph TB
    Start([TaskPlanner.createPlan]) --> Create[1. 创建计划对象<br/>生成计划ID<br/>保存原始查询<br/>提取总体目标]
    
    Create --> Decompose[2. 分解查询<br/>decomposeQuery]
    
    Decompose --> Q1{包含疑问词?<br/>?/what/how/why}
    Q1 -->|是| AddInfo[添加信息收集任务]
    Q1 -->|否| Q2
    
    AddInfo --> Q2{需要工具?<br/>工具名称在查询中?}
    Q2 -->|是| AddReason[添加推理任务]
    Q2 -->|否| Q3
    
    AddReason --> Q3{包含计算?<br/>calculate/compute/math}
    Q3 -->|是| AddCalc[添加计算任务]
    Q3 -->|否| Q4
    
    AddCalc --> Q4{有可用工具?<br/>tools is not empty}
    Q4 -->|是| AddTool[添加工具调用任务]
    Q4 -->|否| AddSynth1[添加综合任务]
    
    AddTool --> AddSynth2[添加综合任务]
    AddSynth1 --> AddVerify[添加验证任务]
    AddSynth2 --> AddVerify
    
    AddVerify --> Priority[3. 设置任务优先级<br/>信息收集:高<br/>工具调用:中<br/>综合验证:低]
    
    Priority --> Return[4. 返回任务计划<br/>TaskPlan对象]
    
    Return --> End([结束])
    
    style Decompose fill:#667eea,stroke:#4c51bf,color:#fff
```

## 6. 思考过程记录

```mermaid
graph LR
    Start([思考开始]) --> Observation{观察步骤<br/>OBSERVATION}
    Observation -->|记录输入/状态| AddObs[添加观察记录<br/>Observation类型<br/>内容:观察信息<br/>置信度:0.9]
    
    AddObs --> Reasoning{推理步骤<br/>REASONING}
    Reasoning -->|记录分析过程| AddReason[添加推理记录<br/>Reasoning类型<br/>内容:推理信息<br/>置信度:0.8]
    
    AddReason --> Decision{决策步骤<br/>DECISION}
    Decision -->|记录选择/行动| AddDecision[添加决策记录<br/>Decision类型<br/>内容:行动信息<br/>置信度:0.85]
    
    AddDecision --> Conclusion{结论步骤<br/>CONCLUSION}
    Conclusion -->|记录最终答案| AddConclusion[添加结论记录<br/>Conclusion类型<br/>内容:最终答案<br/>置信度:0.95]
    
    AddConclusion --> More{还有步骤?}
    More -->|是| Observation
    More -->|否| Complete([思考完成])
    
    style Observation fill:#3b82f6,stroke:#2563eb,color:#fff
    style Reasoning fill:#8b5cf6,stroke:#7c3aed,color:#fff
    style Decision fill:#f59e0b,stroke:#d97706,color:#fff
    style Conclusion fill:#10b981,stroke:#059669,color:#fff
```

## 7. 完整执行时序图

```mermaid
sequenceDiagram
    participant User as 用户
    participant Brain as AgentBrain
    participant Planner as TaskPlanner
    participant Tool as Tool执行器
    
    User->>Brain: 1. 查询请求
    activate Brain
    
    Brain->>Brain: 2. startThinking
    Note right of Brain: 创建ThoughtProcess
    
    Brain->>Brain: 3. analyzeIntent
    Note right of Brain: 分析用户意图
    
    Brain->>Planner: 4. createTaskPlan
    activate Planner
    Planner->>Planner: 分析查询
    Planner->>Planner: 分解为子任务
    Planner-->>Brain: 返回TaskPlan
    deactivate Planner
    
    Brain->>Brain: 5. executeTaskPlan
    loop 循环执行任务
        Brain->>Planner: getCurrentTask
        Planner-->>Brain: SubTask
        
        Brain->>Brain: executeSubTask
        
        alt TOOL_CALL类型任务
            Brain->>Tool: execute
            activate Tool
            Tool->>Tool: 执行业务逻辑
            Tool-->>Brain: result
            deactivate Tool
        end
        
        Brain->>Planner: updateTaskStatus
        Brain->>Planner: moveToNextTask
    end
    
    Brain->>Brain: 6. synthesizeAnswer
    Note right of Brain: 综合所有结果
    
    Brain->>Brain: 7. saveToMemory
    Note right of Brain: 保存执行记忆
    
    Brain-->>User: 8. BrainExecutionResult
    deactivate Brain
    
    Note over User,Brain: 最终用户收到完整答案
```

## 8. 异常处理流程

```mermaid
graph TB
    Start([开始执行]) --> Normal[正常执行流程]
    
    Normal --> Check{执行状态}
    Check -->|成功| Success[返回成功结果]
    Check -->|异常发生| Catch[捕获异常<br/>try-catch块]
    Check -->|超时| Timeout[终止执行]
    
    Catch --> Handle[异常处理]
    Handle --> LogError[记录错误日志]
    LogError --> AddErrorStep[添加错误推理步骤<br/>到ThoughtProcess]
    AddErrorStep --> UpdateMetric[更新监控指标<br/>记录失败]
    UpdateMetric --> MarkFail[标记执行失败]
    
    Timeout --> Handle
    Success --> End([正常结束])
    MarkFail --> FailEnd([失败结束])
    
    FailEnd --> ReturnError[返回错误信息给用户]
    
    style Catch fill:#ef4444,stroke:#dc2626,color:#fff
    style Handle fill:#f59e0b,stroke:#d97706,color:#fff
    style Success fill:#10b981,stroke:#059669,color:#fff
```

## 9. 完整架构数据流

```mermaid
graph TB
    User[用户] -->|输入查询| WebUI[Web UI/控制台]
    WebUI -->|创建上下文| Context[AgentContext]
    WebUI -->|传递查询| Brain[AgentBrain]
    
    Brain -->|分析意图| Intent[IntentUnderstanding]
    Brain -->|规划任务| Planner[TaskPlanner]
    Brain -->|执行工具| Tools[工具模块]
    Brain -->|记录思考| Thought[ThoughtProcess]
    Brain -->|保存记忆| Memory[MemoryStore]
    
    Tools -->|权限检查| Permission[PermissionManager]
    Tools -->|MCP工具| MCP[MCP Client]
    Tools -->|普通工具| LocalTools[本地工具]
    
    Brain -->|记录决策| Decision[DecisionLog]
    Brain -->|监控指标| Monitor[EnhancedAgentMonitor]
    Brain -->|持久化| Persistence[持久化服务]
    Persistence -->|存储数据| MySQL[(MySQL数据库)]
    
    Brain -->|返回结果| WebUI
    WebUI -->|显示答案| User
    
    style Brain fill:#667eea,stroke:#4c51bf,color:#fff
    style User fill:#10b981,stroke:#059669,color:#fff
```

---

## 如何渲染为图片

### 方式1: 使用 GitHub/GitLab
将此文件推送到 GitHub/GitLab，它们会自动渲染 Mermaid 图表。

### 方式2: 使用 Mermaid Live Editor
访问 https://mermaid.live/，复制粘贴上面的 Mermaid 代码块，即可实时渲染并下载为图片。

### 方式3: 使用 VS Code
安装 "Mermaid Preview" 或 "Markdown Preview Mermaid Support" 插件，在 VS Code 中打开即可预览。

### 方式4: 在线工具
使用 https://mermaidchart.com/ 或 https://mermaid.ink/ 在线生成和下载。
