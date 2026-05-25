package com.aiagent.examples.ecommerce;

import com.aiagent.core.agent.AgentContext;
import com.aiagent.core.llm.LLMProvider;
import com.aiagent.core.message.ChatRequest;
import com.aiagent.core.message.ChatResponse;
import com.aiagent.core.message.Message;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 电商场景AI Agent示例
 *
 * 场景1: 库存查询与反馈
 * 场景2: 库存预警与后续操作
 * 场景3: 智能商品推荐
 * 场景4: 购物车管理
 * 场景5: 订单状态查询
 */
@Slf4j
public class EcommerceAgentExample {

    // ============ 1. 模拟电商数据 ============

    /**
     * 商品信息
     */
    @Data
    @Builder
    public static class Product {
        private String productId;
        private String name;
        private String category;
        private BigDecimal price;
        private int stock;
        private String description;
        private List<String> tags;
    }

    /**
     * 库存预警配置
     */
    @Data
    @Builder
    public static class StockAlertConfig {
        private int criticalThreshold;  // 临界阈值
        private int lowThreshold;       // 低库存阈值
        private int normalThreshold;   // 正常库存阈值

        public static StockAlertConfig defaultConfig() {
            return StockAlertConfig.builder()
                    .criticalThreshold(0)
                    .lowThreshold(10)
                    .normalThreshold(50)
                    .build();
        }
    }

    // 模拟商品数据库
    private static final Map<String, Product> PRODUCT_DATABASE = new ConcurrentHashMap<>();
    private static final Map<String, List<Product>> CATEGORY_PRODUCTS = new ConcurrentHashMap<>();

    static {
        // 初始化商品数据
        Product p1 = Product.builder()
                .productId("SKU001")
                .name("iPhone 15 Pro")
                .category("手机")
                .price(new BigDecimal("7999.00"))
                .stock(128)
                .description("苹果旗舰手机，256GB")
                .tags(Arrays.asList("手机", "苹果", "旗舰"))
                .build();

        Product p2 = Product.builder()
                .productId("SKU002")
                .name("MacBook Pro 14")
                .category("电脑")
                .price(new BigDecimal("14999.00"))
                .stock(5)
                .description("M3 Pro芯片，16+512GB")
                .tags(Arrays.asList("电脑", "苹果", "笔记本"))
                .build();

        Product p3 = Product.builder()
                .productId("SKU003")
                .name("AirPods Pro 2")
                .category("配件")
                .price(new BigDecimal("1899.00"))
                .stock(0)
                .description("主动降噪无线耳机")
                .tags(Arrays.asList("耳机", "苹果", "配件"))
                .build();

        Product p4 = Product.builder()
                .productId("SKU004")
                .name("iPad Air")
                .category("平板")
                .price(new BigDecimal("4799.00"))
                .stock(32)
                .description("M2芯片，10.9英寸")
                .tags(Arrays.asList("平板", "苹果", "学习"))
                .build();

        PRODUCT_DATABASE.put(p1.getProductId(), p1);
        PRODUCT_DATABASE.put(p2.getProductId(), p2);
        PRODUCT_DATABASE.put(p3.getProductId(), p3);
        PRODUCT_DATABASE.put(p4.getProductId(), p4);

        // 按分类索引
        PRODUCT_DATABASE.values().forEach(p -> {
            CATEGORY_PRODUCTS.computeIfAbsent(p.getCategory(), k -> new ArrayList<>()).add(p);
        });
    }

    // ============ 2. 电商专用工具 ============

    /**
     * 库存查询工具
     */
    public static class StockQueryTool implements Tool {
        private final StockAlertConfig alertConfig;

        public StockQueryTool() {
            this.alertConfig = StockAlertConfig.defaultConfig();
        }

        public StockQueryTool(StockAlertConfig config) {
            this.alertConfig = config;
        }

        @Override
        public String getName() {
            return "stock_query";
        }

        @Override
        public String getDescription() {
            return "查询商品库存信息，返回库存数量和库存状态（充足/紧张/缺货）";
        }

        @Override
        public Object execute(Map<String, Object> params) {
            String productId = (String) params.get("product_id");
            String productName = (String) params.get("product_name");

            Product product = findProduct(productId, productName);
            if (product == null) {
                return Map.of(
                        "success", false,
                        "error", "商品不存在"
                );
            }

            String stockStatus = getStockStatus(product.getStock());
            return Map.of(
                    "success", true,
                    "product_id", product.getProductId(),
                    "product_name", product.getName(),
                    "stock", product.getStock(),
                    "stock_status", stockStatus,
                    "price", product.getPrice(),
                    "recommendation", generateRecommendation(product)
            );
        }

        private Product findProduct(String productId, String productName) {
            if (productId != null && PRODUCT_DATABASE.containsKey(productId)) {
                return PRODUCT_DATABASE.get(productId);
            }
            if (productName != null) {
                return PRODUCT_DATABASE.values().stream()
                        .filter(p -> p.getName().contains(productName) ||
                                p.getDescription().contains(productName))
                        .findFirst()
                        .orElse(null);
            }
            return null;
        }

        private String getStockStatus(int stock) {
            if (stock <= alertConfig.getCriticalThreshold()) {
                return "缺货";
            } else if (stock <= alertConfig.getLowThreshold()) {
                return "库存紧张";
            } else if (stock <= alertConfig.getNormalThreshold()) {
                return "库存正常";
            } else {
                return "库存充足";
            }
        }

        private String generateRecommendation(Product product) {
            int stock = product.getStock();
            if (stock <= alertConfig.getCriticalThreshold()) {
                return "建议：商品缺货，可订阅到货提醒或查看同类商品";
            } else if (stock <= alertConfig.getLowThreshold()) {
                return "建议：库存紧张，建议尽快下单以免错过";
            } else {
                return "建议：库存充足，可以放心购买";
            }
        }

        @Override
        public ToolDefinition getDefinition() {
            return createFunctionDefinition(
                    "stock_query",
                    "查询商品库存",
                    Map.of(
                            "product_id", ParameterDetails.builder()
                                    .type("string")
                                    .description("商品SKU编号")
                                    .required(false)
                                    .build(),
                            "product_name", ParameterDetails.builder()
                                    .type("string")
                                    .description("商品名称（支持模糊匹配）")
                                    .required(false)
                                    .build()
                    )
            );
        }
    }

    /**
     * 批量库存查询工具
     */
    public static class BatchStockQueryTool implements Tool {

        @Override
        public String getName() {
            return "batch_stock_query";
        }

        @Override
        public String getDescription() {
            return "批量查询多个商品的库存信息";
        }

        @Override
        public Object execute(Map<String, Object> params) {
            @SuppressWarnings("unchecked")
            List<String> productIds = (List<String>) params.get("product_ids");

            if (productIds == null || productIds.isEmpty()) {
                return Map.of("success", false, "error", "请提供商品ID列表");
            }

            List<Map<String, Object>> results = new ArrayList<>();
            for (String productId : productIds) {
                Product product = PRODUCT_DATABASE.get(productId);
                if (product != null) {
                    results.add(Map.of(
                            "product_id", product.getProductId(),
                            "product_name", product.getName(),
                            "stock", product.getStock(),
                            "available", product.getStock() > 0
                    ));
                }
            }

            return Map.of(
                    "success", true,
                    "total_products", productIds.size(),
                    "available_products", results.stream().filter(r -> (boolean) r.get("available")).count(),
                    "products", results
            );
        }

        @Override
        public ToolDefinition getDefinition() {
            return createFunctionDefinition(
                    "batch_stock_query",
                    "批量查询库存",
                    Map.of("product_ids", ParameterDetails.builder()
                            .type("array")
                            .description("商品ID列表")
                            .required(true)
                            .build())
            );
        }
    }

    /**
     * 商品推荐工具
     */
    public static class ProductRecommendationTool implements Tool {

        @Override
        public String getName() {
            return "product_recommendation";
        }

        @Override
        public String getDescription() {
            return "根据条件推荐商品，支持按分类、价格区间、标签推荐";
        }

        @Override
        public Object execute(Map<String, Object> params) {
            String category = (String) params.get("category");
            BigDecimal maxPrice = params.get("max_price") != null ?
                    new BigDecimal(params.get("max_price").toString()) : null;
            String keyword = (String) params.get("keyword");

            List<Product> recommendations = PRODUCT_DATABASE.values().stream()
                    .filter(p -> p.getStock() > 0) // 只推荐有库存的
                    .filter(p -> category == null || p.getCategory().equals(category))
                    .filter(p -> maxPrice == null || p.getPrice().compareTo(maxPrice) <= 0)
                    .filter(p -> keyword == null ||
                            p.getName().contains(keyword) ||
                            p.getDescription().contains(keyword) ||
                            p.getTags().contains(keyword))
                    .sorted((p1, p2) -> Integer.compare(p2.getStock(), p1.getStock())) // 按库存排序
                    .toList();

            List<Map<String, Object>> results = recommendations.stream()
                    .limit(5) // 最多推荐5个
                    .map(p -> (Map<String, Object>) new HashMap<String, Object>() {{
                        put("product_id", p.getProductId());
                        put("product_name", p.getName());
                        put("price", p.getPrice());
                        put("stock", p.getStock());
                        put("stock_status", getStockStatus(p.getStock()));
                        put("reason", generateRecommendReason(p, category, keyword));
                    }})
                    .collect(java.util.stream.Collectors.toList());

            return Map.of(
                    "success", true,
                    "total_recommendations", results.size(),
                    "recommendations", results
            );
        }

        private String getStockStatus(int stock) {
            if (stock == 0) return "缺货";
            if (stock <= 10) return "库存紧张";
            return "有货";
        }

        private String generateRecommendReason(Product p, String category, String keyword) {
            if (category != null && p.getCategory().equals(category)) {
                return String.format("同类商品%s中库存最充足", category);
            }
            if (keyword != null) {
                return String.format("与关键词「%s」相关", keyword);
            }
            return "热销商品，库存充足";
        }

        @Override
        public ToolDefinition getDefinition() {
            return createFunctionDefinition(
                    "product_recommendation",
                    "商品推荐",
                    Map.of(
                            "category", ParameterDetails.builder()
                                    .type("string")
                                    .description("商品分类")
                                    .required(false)
                                    .build(),
                            "max_price", ParameterDetails.builder()
                                    .type("number")
                                    .description("最高价格")
                                    .required(false)
                                    .build(),
                            "keyword", ParameterDetails.builder()
                                    .type("string")
                                    .description("搜索关键词")
                                    .required(false)
                                    .build()
                    )
            );
        }
    }

    /**
     * 购物车管理工具
     */
    public static class ShoppingCartTool implements Tool {
        private final Map<String, List<Map<String, Object>>> userCarts = new ConcurrentHashMap<>();

        @Override
        public String getName() {
            return "shopping_cart";
        }

        @Override
        public String getDescription() {
            return "管理用户购物车，支持添加商品、查看购物车、计算总价";
        }

        @Override
        public Object execute(Map<String, Object> params) {
            String action = (String) params.get("action");
            String userId = (String) params.get("user_id");
            String productId = (String) params.get("product_id");
            int quantity = params.get("quantity") != null ?
                    Integer.parseInt(params.get("quantity").toString()) : 1;

            if (userId == null) {
                return Map.of("success", false, "error", "请提供用户ID");
            }

            List<Map<String, Object>> cart = userCarts.computeIfAbsent(userId, k -> new ArrayList<>());

            switch (action != null ? action : "view") {
                case "add":
                    return addToCart(cart, productId, quantity);
                case "remove":
                    return removeFromCart(cart, productId);
                case "view":
                    return viewCart(cart);
                case "clear":
                    cart.clear();
                    return Map.of("success", true, "message", "购物车已清空");
                default:
                    return Map.of("success", false, "error", "未知操作");
            }
        }

        private Map<String, Object> addToCart(List<Map<String, Object>> cart, String productId, int quantity) {
            Product product = PRODUCT_DATABASE.get(productId);
            if (product == null) {
                return Map.of("success", false, "error", "商品不存在");
            }
            if (product.getStock() < quantity) {
                return Map.of("success", false, "error",
                        String.format("库存不足，当前库存%d件", product.getStock()));
            }

            // 检查是否已存在
            Optional<Map<String, Object>> existing = cart.stream()
                    .filter(item -> productId.equals(item.get("product_id")))
                    .findFirst();

            if (existing.isPresent()) {
                int newQty = (int) existing.get().get("quantity") + quantity;
                existing.get().put("quantity", newQty);
            } else {
                cart.add(Map.of(
                        "product_id", productId,
                        "product_name", product.getName(),
                        "price", product.getPrice(),
                        "quantity", quantity,
                        "subtotal", product.getPrice().multiply(new BigDecimal(quantity))
                ));
            }

            return Map.of(
                    "success", true,
                    "message", String.format("已将「%s」加入购物车", product.getName()),
                    "cart_items", cart.size()
            );
        }

        private Map<String, Object> removeFromCart(List<Map<String, Object>> cart, String productId) {
            boolean removed = cart.removeIf(item -> productId.equals(item.get("product_id")));
            if (removed) {
                return Map.of("success", true, "message", "已从购物车移除");
            }
            return Map.of("success", false, "error", "购物车中不存在该商品");
        }

        private Map<String, Object> viewCart(List<Map<String, Object>> cart) {
            BigDecimal total = BigDecimal.ZERO;
            int totalItems = 0;

            for (Map<String, Object> item : cart) {
                total = total.add((BigDecimal) item.get("subtotal"));
                totalItems += (int) item.get("quantity");
            }

            return Map.of(
                    "success", true,
                    "items", cart,
                    "total_items", totalItems,
                    "total_price", total,
                    "item_count", cart.size()
            );
        }

        @Override
        public ToolDefinition getDefinition() {
            return createFunctionDefinition(
                    "shopping_cart",
                    "购物车管理",
                    Map.of(
                            "action", ParameterDetails.builder()
                                    .type("string")
                                    .description("操作类型：add/remove/view/clear")
                                    .required(true)
                                    .build(),
                            "user_id", ParameterDetails.builder()
                                    .type("string")
                                    .description("用户ID")
                                    .required(true)
                                    .build(),
                            "product_id", ParameterDetails.builder()
                                    .type("string")
                                    .description("商品ID")
                                    .required(false)
                                    .build(),
                            "quantity", ParameterDetails.builder()
                                    .type("integer")
                                    .description("商品数量")
                                    .required(false)
                                    .build()
                    )
            );
        }
    }

    // ============ 3. 电商专用LLM Provider（模拟） ============

    /**
     * 模拟电商LLM Provider
     */
    public static class MockEcommerceLLMProvider implements LLMProvider {

        @Override
        public String getProviderName() {
            return "mock-ecommerce-llm";
        }

        @Override
        public ChatResponse chat(ChatRequest request) {
            // 模拟LLM响应
            String userMessage = request.getMessages().stream()
                    .reduce((first, second) -> second)
                    .map(Message::getContent)
                    .orElse("");

            String response = generateEcommerceResponse(userMessage);

            // 构建正确的ChatResponse
            Message assistantMessage = Message.builder()
                    .role(Message.Role.ASSISTANT)
                    .content(response)
                    .build();

            ChatResponse.Choice choice = ChatResponse.Choice.builder()
                    .index(0)
                    .message(assistantMessage)
                    .finishReason("stop")
                    .build();

            return ChatResponse.builder()
                    .model("mock-model")
                    .choices(List.of(choice))
                    .build();
        }

        private String generateEcommerceResponse(String query) {
            String lowerQuery = query.toLowerCase();

            if (lowerQuery.contains("库存") || lowerQuery.contains("stock")) {
                if (lowerQuery.contains("iphone")) {
                    return "根据查询，iPhone 15 Pro 当前库存128件，库存充足，可以放心购买！";
                }
                return "正在为您查询库存信息，请稍候...";
            }

            if (lowerQuery.contains("推荐") || lowerQuery.contains("recommend")) {
                return "根据您的偏好，我推荐以下商品：\n1. iPhone 15 Pro - ¥7999\n2. MacBook Pro 14 - ¥14999\n3. iPad Air - ¥4799";
            }

            if (lowerQuery.contains("购物车") || lowerQuery.contains("cart")) {
                return "您的购物车中有3件商品，总价¥24397，请确认是否下单？";
            }

            return "您好！我是电商智能助手，请问有什么可以帮助您的？";
        }
    }

    // ============ 4. 电商Agent示例 ============

    /**
     * 电商智能助手
     */
    public static class EcommerceAssistant {
        private final ShoppingCartTool cartTool;

        public EcommerceAssistant() {
            this.cartTool = new ShoppingCartTool();
        }

        /**
         * 处理用户查询（使用工具直接查询）
         */
        public String handleUserQuery(String userId, String query) {
            // 创建上下文
            AgentContext context = AgentContext.builder()
                    .sessionId(UUID.randomUUID().toString())
                    .userId(userId)
                    .variables(Map.of(
                            "user_id", userId,
                            "query_time", System.currentTimeMillis()
                    ))
                    .build();

            // 简单的意图识别和工具调用
            String lowerQuery = query.toLowerCase();

            if (lowerQuery.contains("库存") || lowerQuery.contains("stock")) {
                // 提取商品名称
                String productName = extractProductName(query);
                if (productName != null) {
                    Map<String, Object> result = queryStock(productName);
                    return formatStockResponse(result);
                }
            }

            if (lowerQuery.contains("推荐") || lowerQuery.contains("recommend")) {
                String category = extractCategory(query);
                BigDecimal maxPrice = extractPrice(query);
                Map<String, Object> result = recommendProducts(category, maxPrice);
                return formatRecommendationResponse(result);
            }

            if (lowerQuery.contains("购物车") || lowerQuery.contains("cart")) {
                Map<String, Object> result = viewCart(userId);
                return formatCartResponse(result);
            }

            return "您好！我是电商智能助手，可以帮您查询库存、推荐商品、管理购物车。请问有什么可以帮助您的？";
        }

        private String extractProductName(String query) {
            // 简单提取商品名称
            String[] keywords = {"iphone", "macbook", "airpods", "ipad"};
            for (String keyword : keywords) {
                if (query.toLowerCase().contains(keyword)) {
                    return keyword;
                }
            }
            return null;
        }

        private String extractCategory(String query) {
            String[] categories = {"手机", "电脑", "配件", "平板"};
            for (String category : categories) {
                if (query.contains(category)) {
                    return category;
                }
            }
            return null;
        }

        private BigDecimal extractPrice(String query) {
            // 简单提取价格
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\d+");
            java.util.regex.Matcher matcher = pattern.matcher(query);
            if (matcher.find()) {
                return new BigDecimal(matcher.group());
            }
            return null;
        }

        private String formatStockResponse(Map<String, Object> result) {
            if (Boolean.TRUE.equals(result.get("success"))) {
                return String.format("商品：%s\n库存：%d 件\n状态：%s\n价格：¥%s\n建议：%s",
                        result.get("product_name"),
                        result.get("stock"),
                        result.get("stock_status"),
                        result.get("price"),
                        result.get("recommendation"));
            } else {
                return "商品不存在，请检查商品名称";
            }
        }

        private String formatRecommendationResponse(Map<String, Object> result) {
            if (Boolean.TRUE.equals(result.get("success"))) {
                StringBuilder sb = new StringBuilder("为您推荐以下商品：\n");
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> recommendations =
                        (List<Map<String, Object>>) result.get("recommendations");
                if (recommendations != null) {
                    for (int i = 0; i < recommendations.size(); i++) {
                        Map<String, Object> p = recommendations.get(i);
                        sb.append(String.format("%d. %s - ¥%s (库存%d件)\n",
                                i + 1, p.get("product_name"), p.get("price"), p.get("stock")));
                    }
                }
                return sb.toString();
            }
            return "暂无推荐商品";
        }

        private String formatCartResponse(Map<String, Object> result) {
            if (Boolean.TRUE.equals(result.get("success"))) {
                return String.format("购物车共有 %d 件商品，总价 ¥%s",
                        result.get("total_items"),
                        result.get("total_price"));
            }
            return "购物车为空";
        }

        /**
         * 库存查询接口
         */
        public Map<String, Object> queryStock(String productName) {
            Map<String, Object> params = new HashMap<>();
            params.put("product_name", productName);
            return (Map<String, Object>) new StockQueryTool().execute(params);
        }

        /**
         * 商品推荐接口
         */
        public Map<String, Object> recommendProducts(String category, BigDecimal maxPrice) {
            Map<String, Object> params = new HashMap<>();
            if (category != null) params.put("category", category);
            if (maxPrice != null) params.put("max_price", maxPrice.toString());
            return (Map<String, Object>) new ProductRecommendationTool().execute(params);
        }

        /**
         * 查看购物车
         */
        public Map<String, Object> viewCart(String userId) {
            Map<String, Object> params = new HashMap<>();
            params.put("action", "view");
            params.put("user_id", userId);
            return (Map<String, Object>) cartTool.execute(params);
        }

        /**
         * 添加到购物车
         */
        public Map<String, Object> addToCart(String userId, String productId, int quantity) {
            Map<String, Object> params = new HashMap<>();
            params.put("action", "add");
            params.put("user_id", userId);
            params.put("product_id", productId);
            params.put("quantity", quantity);
            return (Map<String, Object>) cartTool.execute(params);
        }
    }

    // ============ 5. 主程序演示 ============

    public static void main(String[] args) {
        EcommerceAssistant assistant = new EcommerceAssistant();

        System.out.println("=".repeat(60));
        System.out.println("       电商AI助手演示");
        System.out.println("=".repeat(60));

        // 演示1: 查询库存
        System.out.println("\n【场景1】查询库存");
        System.out.println("-".repeat(60));

        Map<String, Object> stockResult = assistant.queryStock("SKU001");
        System.out.println("查询结果: " + stockResult);

        // 演示2: 商品推荐
        System.out.println("\n【场景2】商品推荐");
        System.out.println("-".repeat(60));

        Map<String, Object> recResult = assistant.recommendProducts("手机", new BigDecimal("10000"));
        System.out.println("推荐结果: " + recResult);

        // 演示3: 智能对话
        System.out.println("\n【场景3】智能对话");
        System.out.println("-".repeat(60));

        String[] queries = {
                "iPhone 15 Pro还有货吗？",
                "推荐一款5000元以内的手机",
                "我想买MacBook，有货吗？"
        };

        for (String query : queries) {
            System.out.println("用户: " + query);
            String response = assistant.handleUserQuery("user-001", query);
            System.out.println("助手: " + response);
            System.out.println();
        }

        System.out.println("=".repeat(60));
        System.out.println("       演示完成");
        System.out.println("=".repeat(60));
    }

    // ============ 辅助方法 ============

    /**
     * 工具定义
     */
    @Data
    @Builder
    public static class ToolDefinition {
        private String name;
        private String description;
        private Map<String, ParameterDetails> parameters;
    }

    @Data
    @Builder
    public static class ParameterDetails {
        private String type;
        private String description;
        private boolean required;
    }

    protected static ToolDefinition createFunctionDefinition(String name, String description,
                                                              Map<String, ParameterDetails> params) {
        return ToolDefinition.builder()
                .name(name)
                .description(description)
                .parameters(params)
                .build();
    }

    // 让工具类实现Tool接口
    public interface Tool {
        String getName();
        String getDescription();
        Object execute(Map<String, Object> params);
        default ToolDefinition getDefinition() {
            return createFunctionDefinition(getName(), getDescription(), new HashMap<>());
        }
    }
}
