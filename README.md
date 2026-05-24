# AI Agent Platform - Enterprise Edition

企业级 AI Agent 开发平台，支持国内外主流大语言模型。

## 特性

- **多模型支持**：OpenAI、通义千问、文心一言、智谱AI
- **工具调用**：内置 Calculator 和 Web Search 工具，支持自定义扩展
- **模块化架构**：清晰的模块划分，易于扩展
- **企业级设计**：支持 Session 管理、Context 传递

## 项目结构

```
ai-agent-platform/
├── ai-agent-core/          # 核心抽象和接口
├── ai-agent-llm/           # LLM 适配器
├── ai-agent-tools/         # 工具模块
├── ai-agent-runtime/       # Agent 运行时
└── ai-agent-examples/      # 示例应用
```

## 快速开始

### 1. 编译项目

```bash
mvn clean install
```

### 2. 运行示例

```bash
cd ai-agent-examples
mvn exec:java -Dexec.mainClass="com.aiagent.examples.AgentApplication"
```

### 3. 代码示例

```java
// 创建 LLM Provider
LLMProvider llmProvider = new OpenAIProvider("your-api-key");

// 注册工具
ToolRegistry toolRegistry = new ToolRegistry();
toolRegistry.registerTool(new CalculatorTool());

// 创建 Agent
Agent agent = BaseAgent.builder()
    .name("My Assistant")
    .systemPrompt("You are a helpful assistant.")
    .llmProvider(llmProvider)
    .model("gpt-3.5-turbo")
    .toolRegistry(toolRegistry)
    .build();

// 执行 Agent
AgentExecutor executor = new AgentExecutor(agent);
AgentExecutor.ExecutionResult result = executor.execute("What is 25 * 4?");
System.out.println(result.getContent());
```

## 支持的 LLM

### OpenAI
```java
LLMProvider provider = new OpenAIProvider(apiKey);
```

### 通义千问 (Qwen)
```java
LLMProvider provider = new QwenProvider(apiKey);
```

### 文心一言 (Wenxin)
```java
LLMProvider provider = new WenxinProvider(apiKey, secretKey);
```

### 智谱AI (Zhipu)
```java
LLMProvider provider = new ZhipuProvider(apiKey);
```

## 自定义工具

```java
public class MyTool extends BaseTool {
    @Override
    public String getName() {
        return "my_tool";
    }

    @Override
    public String getDescription() {
        return "Description of my tool";
    }

    @Override
    public ToolDefinition getDefinition() {
        // Define tool parameters
        return createFunctionDefinition(...);
    }

    @Override
    public Object execute(Map<String, Object> arguments) {
        // Implement tool logic
        return result;
    }
}
```

## 许可证

MIT License
