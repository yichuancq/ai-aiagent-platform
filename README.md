# AI Agent Platform - Enterprise Edition

企业级 AI Agent 开发平台，支持国内外主流大语言模型。

## 架构概览

```
┌───────────────────────────────────────────────────────────┐
│                   User Interaction Layer                  │
│  (HTTP Interface / WebSocket / Message Queue / Console)   │
├───────────────────────────────────────────────────────────┤
│                   Agent Core Engine                       │
│  ┌─────────────────┬─────────────────┬─────────────────┐  │
│  │ Intent         │ Task            │ Memory / State  │  │
│  │ Understanding  │ Orchestration   │ Management      │  │
│  └─────────────────┴─────────────────┴─────────────────┘  │
├───────────────────────────────────────────────────────────┤
│                  LLM Adapters Layer                       │
│  (OpenAI / Qwen / Wenxin / Zhipu / Local Model)           │
├───────────────────────────────────────────────────────────┤
│                  Tool Execution Layer                     │
│  (HTTP API / Database / File System / Custom Services)    │
├───────────────────────────────────────────────────────────┤
│                  Infrastructure Layer                     │
│  (Configuration / Logging / Monitoring / Persistence)     │
└───────────────────────────────────────────────────────────┘
```

## 项目结构

```
ai-agent-platform/
├── ai-agent-core/          # 核心抽象和接口
│   ├── agent/              # Agent 接口和上下文
│   ├── llm/                # LLM 抽象接口
│   ├── message/            # 消息模型
│   ├── tool/               # 工具接口
│   ├── engine/             # 核心引擎
│   │   ├── Task.java       # 任务模型
│   │   ├── TaskPlan.java   # 任务规划
│   │   ├── ThoughtProcess.java # 思考过程
│   │   ├── TaskPlanner.java # 任务规划器
│   │   ├── IntentUnderstanding.java # 意图理解
│   │   └── AgentBrain.java # Agent 大脑核心
│   └── infrastructure/     # 基础设施
│       ├── AgentConfig.java # 配置管理
│       ├── AgentMonitor.java # 监控指标
│       ├── MemoryStore.java # 基础记忆
│       └── EnhancedMemoryManager.java # 增强记忆管理
├── ai-agent-llm/           # LLM 适配器实现
│   ├── openai/             # OpenAI 适配
│   ├── qwen/               # 通义千问适配
│   ├── wenxin/             # 文心一言适配
│   └── zhipu/              # 智谱AI适配
├── ai-agent-tools/         # 工具模块
│   ├── BaseTool.java       # 工具基类
│   ├── CalculatorTool.java # 计算器工具
│   ├── WebSearchTool.java  # 网络搜索工具
│   ├── HttpApiTool.java    # HTTP API调用工具
│   ├── FileTool.java       # 文件操作工具
│   ├── DatabaseTool.java   # 数据库操作工具
│   └── ToolRegistry.java   # 工具注册表
├── ai-agent-runtime/       # Agent 运行时
│   ├── BaseAgent.java      # 基础Agent实现
│   ├── AgentEngine.java    # 完整Agent引擎
│   └── AgentExecutor.java  # Agent执行器
└── ai-agent-examples/      # 示例应用
    ├── console/            # 控制台交互示例
    ├── EnterpriseAgentExample.java
    ├── QuickStartExample.java
    ├── AgentApplication.java
    └── AgentBrainExample.java # Agent 大脑完整示例
```

## 快速开始

### 前置要求

- Java 17+
- Maven 3.6+
- OpenAI API Key (或其他LLM提供商的API Key)

### 构建项目

```bash
mvn clean install -DskipTests
```

### 运行示例

#### 运行控制台 Agent
```bash
cd ai-agent-examples
mvn exec:java -Dexec.mainClass="com.aiagent.examples.console.ConsoleAgent"
```

#### 运行 Agent 大脑示例
```bash
cd ai-agent-examples
# 演示模式 - 自动执行预定义查询
mvn exec:java -Dexec.mainClass="com.aiagent.examples.AgentBrainExample"

# 交互模式 - 实时对话
mvn exec:java -Dexec.mainClass="com.aiagent.examples.AgentBrainExample" -Dexec.args="--interactive"
```

## 核心功能

### 1. Agent 核心引擎

```java
// 创建Agent配置
AgentConfig config = AgentConfig.builder()
    .agentName("my-assistant")
    .model("gpt-4")
    .temperature(0.7)
    .maxTokens(2000)
    .enableMemory(true)
    .enableTools(true)
    .build();

// 创建Agent引擎
AgentEngine agent = AgentEngine.builder()
    .config(config)
    .llmProvider(llmProvider)
    .toolRegistry(toolRegistry)
    .memoryStore(new MemoryStore())
    .monitor(new AgentMonitor())
    .build();

// 执行查询
AgentExecutor executor = new AgentExecutor(agent);
AgentExecutor.ExecutionResult result = executor.execute("Hello!");
```

### 2. LLM 适配器

支持多种主流LLM提供商：

#### OpenAI
```java
LLMProvider llmProvider = new OpenAIProvider("your-api-key");
```

#### 通义千问
```java
LLMProvider llmProvider = new QwenProvider("your-api-key");
```

#### 文心一言
```java
LLMProvider llmProvider = new WenxinProvider("api-key", "secret-key");
```

#### 智谱AI
```java
LLMProvider llmProvider = new ZhipuProvider("your-api-key");
```

### 3. 工具系统

内置多种工具，也支持自定义工具：

```java
ToolRegistry toolRegistry = new ToolRegistry();

// 注册内置工具
toolRegistry.registerTool(new CalculatorTool());
toolRegistry.registerTool(new WebSearchTool());
toolRegistry.registerTool(new FileTool());
toolRegistry.registerTool(new DatabaseTool(jdbcUrl, username, password));
toolRegistry.registerTool(HttpApiTool.builder()
    .baseUrl("https://api.example.com")
    .build());

// 创建自定义工具
public class MyTool extends BaseTool {
    @Override
    public String getName() { return "my_tool"; }
    
    @Override
    public Object execute(Map<String, Object> arguments) {
        // 实现工具逻辑
        return result;
    }
}
toolRegistry.registerTool(new MyTool());
```

### 4. 意图理解

```java
IntentUnderstanding intentUnderstanding = new IntentUnderstanding();

// 注册意图模式
intentUnderstanding.registerPattern(IntentUnderstanding.IntentPattern.builder()
    .intent("CALCULATE")
    .keywords(Arrays.asList("calculate", "compute", "math"))
    .baseConfidence(0.8)
    .build());

// 分析用户意图
IntentUnderstanding.IntentAnalysis analysis = intentUnderstanding.analyze("Calculate 2 + 2");
System.out.println("Intent: " + analysis.getDetectedIntent());
System.out.println("Confidence: " + analysis.getConfidence());
```

### 5. 任务编排

```java
TaskOrchestrator orchestrator = new TaskOrchestrator();

// 创建任务
Task task = Task.builder()
    .name("process_data")
    .type("DATA_PROCESSING")
    .priority(1)
    .parameters(parameters)
    .build();

// 提交任务
String taskId = orchestrator.submitTask(task);

// 获取任务状态
Task task = orchestrator.getTask(taskId);
```

### 6. Agent 大脑 - 自主决策引擎

```java
// 创建 Agent 大脑
Map<String, Tool> tools = new HashMap<>();
tools.put("calculator", new CalculatorTool());
tools.put("websearch", new WebSearchTool());

AgentBrain brain = AgentBrain.builder()
        .agentId("my-brain")
        .config(config)
        .llmProvider(llmProvider)
        .tools(tools)
        .memoryStore(memoryStore)
        .monitor(monitor)
        .build();

// 执行查询
AgentContext context = AgentContext.builder().sessionId("session-1").build();
AgentBrain.BrainExecutionResult result = brain.execute(
    "帮我计算 25 * 4 然后搜索相关信息", 
    context
);

// 获取详细结果
System.out.println("最终答案: " + result.getFinalAnswer());
System.out.println("思考步骤: " + result.getThoughtProcess().getSteps().size());
```

### 7. 监控和指标

```java
AgentMonitor monitor = new AgentMonitor();

// 获取指标
AgentMonitor.AgentMetrics metrics = monitor.getMetrics(agentId);
System.out.println("Total executions: " + metrics.getTotalExecutions());
System.out.println("Success rate: " + metrics.getSuccessRate());
System.out.println("Average time: " + metrics.getAverageExecutionTime());
```

### 8. 增强记忆管理

```java
EnhancedMemoryManager memoryManager = new EnhancedMemoryManager();

// 添加短期记忆
EnhancedMemoryManager.MemoryItem shortTerm = EnhancedMemoryManager.MemoryItem.create(
    "conversation", 
    "用户问了什么问题", 
    0.7
);
memoryManager.addShortTermMemory("session-1", shortTerm);

// 添加长期记忆
EnhancedMemoryManager.MemoryItem longTerm = EnhancedMemoryManager.MemoryItem.create(
    "important_fact", 
    "重要信息", 
    0.95
);
memoryManager.addLongTermMemory("session-1", longTerm);

// 回忆相关记忆
List<EnhancedMemoryManager.MemoryItem> memories = memoryManager.recallAll(
    "session-1", 
    "关键词", 
    10
);
```

## Agent 大脑执行流程

```
用户输入
    ↓
[意图识别] 分析需求 → 确定任务类型
    ↓
[任务规划] 拆解为多个子任务
    ↓
[执行循环] ←─────────┐
    ↓                │
[思考推理] → 记录步骤 │
    ↓                │
[选择工具] → 调用工具 │
    ↓                │
[执行动作] → 获取结果 │
    ↓                │
[验证完成] → 是否完成？─┘
    ↓
[结果综合] → 返回最终答案
    ↓
[记忆保存] → 存入短期/长期记忆
```

## 核心特性

| 特性 | 说明 |
|------|------|
| 🧠 **意图识别** | 分析用户真实需求，计算置信度 |
| 📋 **任务规划** | 复杂问题自动拆解为多个子任务 |
| 🔧 **工具调用** | 支持多种工具协同工作 |
| 📝 **思考追踪** | 完整记录每一步推理过程 |
| 💾 **记忆管理** | 短期和长期分离存储 |
| ⚡ **执行闭环** | 迭代执行直到任务完成 |
| 📊 **监控指标** | 完整的执行统计和分析 |
| 🚀 **易于扩展** | 模块化设计，支持自定义扩展 |

## 配置选项

Agent 配置选项：

```java
AgentConfig config = AgentConfig.builder()
    .agentName("agent-name")           // Agent名称
    .model("gpt-4")                    // 模型名称
    .temperature(0.7)                  // 温度参数 (0-2)
    .topP(0.9)                        // top-p参数
    .maxTokens(2000)                  // 最大token数
    .maxIterations(10)                // 最大迭代次数
    .systemPrompt("You are...")       // 系统提示词
    .enableMemory(true)               // 启用记忆
    .enableTools(true)                // 启用工具
    .build();
```

## 扩展开发

### 自定义 LLM 适配器

实现 `LLMProvider` 接口：

```java
public class CustomLLMProvider implements LLMProvider {
    @Override
    public String getProviderName() { return "custom-llm"; }

    @Override
    public ChatResponse chat(ChatRequest request) {
        // 实现 LLM 调用逻辑
        return response;
    }
}
```

### 自定义工具

继承 `BaseTool` 类：

```java
public class CustomTool extends BaseTool {
    @Override
    public String getName() { return "custom_tool"; }

    @Override
    public ToolDefinition getDefinition() {
        // 定义工具的参数和描述
        return createFunctionDefinition(...);
    }

    @Override
    public Object execute(Map<String, Object> arguments) {
        // 实现工具逻辑
        return result;
    }
}
```

## 许可证

MIT License
