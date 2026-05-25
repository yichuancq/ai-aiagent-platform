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
│   ├── engine/             # 核心引擎
│   ├── infrastructure/     # 基础设施
│   ├── llm/                # LLM 抽象接口
│   ├── message/            # 消息模型
│   ├── security/           # 安全和权限管理
│   ├── skill/              # 技能系统
│   │   ├── Skill.java      # 技能定义
│   │   ├── SkillExecutor.java # 技能执行器接口
│   │   ├── SkillRegistry.java # 技能注册表
│   │   ├── PythonScriptExecutor.java # Python脚本执行器
│   │   └── McpSkillExecutor.java # MCP工具执行器
│   ├── mcp/                # MCP (Model Context Protocol) 支持
│   │   ├── McpMessage.java # MCP消息结构
│   │   ├── McpTool.java    # MCP工具定义
│   │   └── McpClient.java  # MCP客户端
│   ├── multiagent/         # 多 Agent 协调
│   │   ├── AgentParticipant.java # Agent参与者抽象
│   │   ├── AgentCoordinator.java # Agent协调器
│   │   ├── AgentMessage.java # Agent间消息
│   │   ├── TaskAssignment.java # 任务分配
│   │   └── SimpleAgentParticipant.java # 简单Agent实现
│   ├── tool/               # 工具系统（含渐进式工具）
│   │   ├── ProgressiveTool.java # 可渐进式扩展的工具
│   │   ├── ProgressiveToolManager.java # 渐进式工具管理器
│   │   └── ToolVersion.java # 工具版本管理
│   └── vector/             # 向量数据库支持
│       ├── VectorStore.java # 向量存储接口
│       ├── EmbeddingGenerator.java # 向量生成器
│       ├── SimpleVectorStore.java # 简单向量存储实现
│       └── VectorSearchResult.java # 向量搜索结果
├── ai-agent-llm/           # LLM 适配器实现
│   ├── openai/             # OpenAI 适配
│   ├── qwen/               # 通义千问适配
│   ├── wenxin/             # 文心一言适配
│   └── zhipu/              # 智谱AI适配
├── ai-agent-tools/         # 工具模块
├── ai-agent-persistence/   # 持久化模块
│   ├── entity/             # 数据库实体
│   ├── mapper/             # MyBatis Plus Mapper
│   └── service/            # 持久化服务
├── ai-agent-web/           # Web UI 模块
│   ├── controller/         # Web控制器
│   ├── resources/          # 静态资源和模板
│   └── AgentWebApplication.java # Spring Boot 应用入口
├── ai-agent-runtime/       # Agent 运行时
└── ai-agent-examples/      # 示例应用
    ├── console/            # 控制台交互示例
    ├── EnterpriseAgentExample.java
    ├── QuickStartExample.java
    ├── AgentApplication.java
    ├── AgentBrainExample.java # Agent 大脑完整示例
    └── ecommerce/           # 电商场景示例
        └── EcommerceAgentExample.java # 电商AI助手完整示例
```

## 快速开始

### 前置要求

- Java 17+
- Maven 3.6+
- MySQL 8.0+ (可选，用于持久化)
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

#### 运行 Web UI
```bash
# 1. 初始化数据库 (可选)
# 执行 ai-agent-web/src/main/resources/schema.sql

# 2. 配置数据库连接
# 编辑 ai-agent-web/src/main/resources/application.yml

# 3. 启动 Web 应用
cd ai-agent-web
mvn spring-boot:run

# 4. 访问界面
# 打开浏览器访问: http://localhost:8080/agent/dashboard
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

### 9. 技能系统

```java
SkillRegistry registry = new SkillRegistry();

// 注册技能
Skill skill = Skill.builder()
    .id("data_processor")
    .name("Data Processor")
    .description("Processes data")
    .category("tools")
    .parameters(Arrays.asList(
        Skill.SkillParameter.builder()
            .name("input")
            .type("string")
            .required(true)
            .description("Input data")
            .build()
    ))
    .build();
registry.registerSkill(skill);

// 使用 Python 脚本执行器
PythonScriptExecutor pythonExecutor = new PythonScriptExecutor();
if (pythonExecutor.supports(skill)) {
    Map<String, Object> params = new HashMap<>();
    params.put("input", "test data");
    Object result = pythonExecutor.execute(skill, params);
}

// 使用 MCP 技能执行器
McpSkillExecutor mcpExecutor = new McpSkillExecutor(mcpClient);
```

### 10. MCP (Model Context Protocol) 支持

```java
// 创建 MCP 客户端
try (McpClient mcp = new McpClient("npx", 
    new String[]{"@modelcontextprotocol/server-filesystem", "/tmp"})) {
    
    // 获取可用工具
    List<McpTool> tools = mcp.getTools();
    
    // 调用 MCP 工具
    Map<String, Object> args = new HashMap<>();
    args.put("path", "/tmp/test.txt");
    Object result = mcp.callTool("read_file", args);
    
    // 发送请求
    McpMessage request = McpMessage.builder()
        .jsonrpc("2.0")
        .id("req-1")
        .method("ping")
        .params(new HashMap<>())
        .build();
}
```

### 11. 渐进式工具

```java
ProgressiveToolManager manager = new ProgressiveToolManager();

// 创建渐进式工具
ProgressiveTool.ToolFeature searchFeature = ProgressiveTool.ToolFeature.builder()
    .name("web_search")
    .description("Search the web")
    .priority(1)
    .build();

ProgressiveTool.ToolFeature calcFeature = ProgressiveTool.ToolFeature.builder()
    .name("calculator")
    .description("Calculate math")
    .priority(2)
    .build();

ProgressiveTool tool = ProgressiveTool.builder()
    .id("multi_tool")
    .name("Multi Tool")
    .features(Arrays.asList(searchFeature, calcFeature))
    .build();

// 注册工具
manager.registerProgressiveTool(tool);

// 启用功能
manager.enableFeature("multi_tool", "web_search");

// 升级工具
manager.upgradeTool("multi_tool");

// 获取工具版本
ToolVersion version = manager.getVersion("multi_tool");
```

### 12. 多 Agent 协调

```java
AgentCoordinator coordinator = new AgentCoordinator();

// 创建和注册 Agent
SimpleAgentParticipant agent1 = new SimpleAgentParticipant(
    "agent-1", "Researcher", "Handles research tasks");
SimpleAgentParticipant agent2 = new SimpleAgentParticipant(
    "agent-2", "Analyzer", "Handles data analysis");

coordinator.registerAgent(agent1);
coordinator.registerAgent(agent2);

// 发送消息
AgentMessage message = AgentMessage.createRequest(
    "agent-1", "agent-2", "Please analyze this data!");
coordinator.sendMessage(message);

// 分配任务
coordinator.assignTask("task-001", "agent-1", "Research the topic");
TaskAssignment assignment = coordinator.getAgentTasks("agent-1").get(0);
coordinator.updateTaskStatus("task-001", "completed");

// 广播消息
AgentMessage broadcastMsg = AgentMessage.createRequest(
    "agent-1", "*", "System update in 5 minutes");
coordinator.broadcast(broadcastMsg);

// 获取最佳 Agent
AgentParticipant bestAgent = coordinator.getBestAgentForTask("research");
```

### 13. 向量数据库支持

```java
VectorStore vectorStore = new SimpleVectorStore();

// 添加记忆
Map<String, Object> metadata = new HashMap<>();
metadata.put("sessionId", "session-1");
metadata.put("importance", 0.8);

vectorStore.addMemory("mem-001", 
    "This is an important fact about AI", null, metadata);

// 搜索相似记忆
List<VectorSearchResult> results = vectorStore.searchSimilar(
    "What do you know about AI?", 5);

for (VectorSearchResult result : results) {
    System.out.println("Content: " + result.getContent());
    System.out.println("Similarity: " + result.getSimilarity());
}

// 按会话搜索
List<VectorSearchResult> sessionResults = vectorStore.searchBySession(
    "session-1", 10);
```

### 14. 持久化存储 (MySQL)

```java
// Agent 执行日志保存
AgentPersistenceService persistenceService = new AgentPersistenceService(
    executionLogMapper, toolCallLogMapper, decisionLogMapper, vectorMemoryMapper);

persistenceService.saveExecutionLog(
    "agent-1",
    "session-1",
    "What's 2 + 2?",
    "The answer is 4",
    true,
    1500L,
    "Execution trace..."
);

// 查询执行日志
List<AgentExecutionLogEntity> logs = persistenceService.getExecutionLogs(
    "agent-1", 20);

// 保存决策日志
List<DecisionLog.DecisionEntry> entries = new ArrayList<>();
persistenceService.saveDecisionLog("agent-1", "session-1", entries);
```

### 15. Web UI 管理界面

```bash
# 启动 Web 应用
cd ai-agent-web
mvn spring-boot:run

# 访问
# http://localhost:8080/agent/dashboard - 仪表板
# http://localhost:8080/agent/chat - 聊天界面
# http://localhost:8080/agent/logs - 执行日志
# http://localhost:8080/agent/decisions - 决策步骤
# http://localhost:8080/agent/agents - Agent管理
```

### 16. 电商场景应用

```java
// 创建电商助手
EcommerceAssistant assistant = new EcommerceAssistant();

// 查询库存
Map<String, Object> result = assistant.queryStock("iphone");
System.out.println(result);
// 输出: {success=true, product_name=iPhone 15 Pro, stock=128, stock_status=库存充足, price=7999.00, recommendation=建议：库存充足，可以放心购买}

// 商品推荐
Map<String, Object> rec = assistant.recommendProducts("手机", new BigDecimal("5000"));
System.out.println(rec);
// 输出: {success=true, recommendations=[{product_name=iPhone 15 Pro, price=7999.00, stock=128}], total_recommendations=1}

// 智能对话
String response = assistant.handleUserQuery("user-001", "iPhone还有货吗？");
System.out.println(response);
// 输出: 商品：iPhone 15 Pro\n库存：128 件\n状态：库存充足\n价格：¥7999.00\n建议：库存充足，可以放心购买

// 查看购物车
Map<String, Object> cart = assistant.viewCart("user-001");
System.out.println(cart);
// 输出: {success=true, items=[], total_items=0, total_price=0, item_count=0}

// 添加到购物车
Map<String, Object> addResult = assistant.addToCart("user-001", "SKU001", 2);
System.out.println(addResult);
// 输出: {success=true, message=已将「iPhone 15 Pro」加入购物车, cart_items=1}
```

**电商示例文件位置**：`ai-agent-examples/src/main/java/com/aiagent/examples/ecommerce/EcommerceAgentExample.java`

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
| 🎯 **技能系统** | 可扩展的技能注册和执行框架 |
| 🔗 **MCP 协议** | 支持 Model Context Protocol 集成 |
| 📈 **渐进式工具** | 支持工具的动态功能扩展和版本管理 |
| 👥 **多 Agent 协调** | Agent 间消息传递和任务分配 |
| 🎲 **向量数据库** | 支持向量相似度搜索，增强记忆检索 |
| 🗄️ **持久化存储** | MySQL 数据库保存执行日志和决策过程 |
| 🖥️ **Web UI** | 现代化的管理界面和监控面板 |
| 🛒 **电商场景** | 库存查询、商品推荐、购物车管理等完整电商功能 |

## 许可证

MIT License
