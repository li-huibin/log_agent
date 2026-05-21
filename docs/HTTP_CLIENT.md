# TraceHttpClient 使用指南

## 概述

TraceHttpClient是一个具备链路追踪功能的HTTP客户端，支持自动传递TraceId和生成SpanId，实现分布式链路追踪。

## 核心特性

### 1. 自动链路追踪

- **自动传递TraceId**: 将当前线程的TraceId放入HTTP请求头
- **自动生成SpanId**: 为每次HTTP调用生成子SpanId
- **自动恢复上下文**: HTTP调用完成后自动恢复父SpanId

### 2. 支持的HTTP方法

- GET
- POST (包括postJson)
- PUT (包括putJson)
- DELETE

### 3. 同步和异步调用

- 同步调用：直接返回结果
- 异步调用：返回CompletableFuture

### 4. 线程安全

- 支持多线程并发调用
- 异步调用正确传递链路上下文

## 快速开始

### 1. 创建客户端

```java
// 使用默认配置
TraceHttpClient client = new TraceHttpClient();

// 自定义超时
TraceHttpClient client = new TraceHttpClient(5000, 10000); // 连接超时5秒，读取超时10秒
```

### 2. GET请求

```java
// 简单GET
HttpResponse response = client.get("http://example.com/api/users");

// 带自定义header
Map<String, String> headers = new HashMap<>();
headers.put("Authorization", "Bearer token");
HttpResponse response = client.get("http://example.com/api/users", headers);
```

### 3. POST请求

```java
// POST JSON
String json = "{\"name\":\"test\",\"age\":30}";
HttpResponse response = client.postJson("http://example.com/api/users", json);

// POST with custom headers
HttpResponse response = client.post("http://example.com/api/users", "data", headers);
```

### 4. PUT请求

```java
String json = "{\"name\":\"updated\"}";
HttpResponse response = client.putJson("http://example.com/api/users/1", json);
```

### 5. DELETE请求

```java
HttpResponse response = client.delete("http://example.com/api/users/1");
```

### 6. 异步调用

```java
// 异步GET
CompletableFuture<HttpResponse> future = client.getAsync("http://example.com/api/users");

// 处理结果
future.thenAccept(response -> {
    System.out.println("Status: " + response.getStatusCode());
    System.out.println("Body: " + response.getBody());
});

// 异步POST
CompletableFuture<HttpResponse> future = client.postJsonAsync("http://example.com/api/users", json);
```

## 链路追踪示例

### 同一链路多次调用

```java
TraceContext.startTrace();
String traceId = TraceContext.getTraceId();

try {
    // 第一次调用 - SpanId: 0.1
    HttpResponse r1 = client.get("http://service-a/api/data");
    
    // 第二次调用 - SpanId: 0.2
    HttpResponse r2 = client.get("http://service-b/api/data");
    
    // 第三次调用 - SpanId: 0.3
    HttpResponse r3 = client.postJson("http://service-c/api/data", json);
    
} finally {
    TraceContext.endTrace();
}
```

### 异步调用链路追踪

```java
TraceContext.startTrace();
String traceId = TraceContext.getTraceId();

try {
    // 并发调用多个服务
    CompletableFuture<HttpResponse> f1 = client.getAsync("http://service-a/api/data");
    CompletableFuture<HttpResponse> f2 = client.getAsync("http://service-b/api/data");
    CompletableFuture<HttpResponse> f3 = client.getAsync("http://service-c/api/data");
    
    // 等待所有调用完成
    CompletableFuture.allOf(f1, f2, f3).join();
    
    // 所有调用共享相同的traceId
    assertEquals(traceId, f1.get().getTraceId());
    assertEquals(traceId, f2.get().getTraceId());
    assertEquals(traceId, f3.get().getTraceId());
    
} finally {
    TraceContext.endTrace();
}
```

### 嵌套调用

```java
TraceContext.startTrace();

try {
    // SpanId: 0.1
    HttpResponse r1 = client.get("http://service-a/api/data");
    
    // 创建子span
    TraceContext.continueSpan(); // 当前SpanId变为 0.1.1
    
    // SpanId: 0.1.1.1 (0.1.1的子节点)
    HttpResponse r2 = client.get("http://service-b/api/data");
    
    TraceContext.endTrace(); // 恢复到 0.1
    
} finally {
    TraceContext.endTrace();
}
```

## HTTP请求头

TraceHttpClient自动添加以下请求头：

| Header | 说明 |
|--------|------|
| X-Trace-Id | 链路追踪ID |
| X-Span-Id | 当前Span的ID |
| X-Parent-Span-Id | 父Span的ID（可选） |

服务端可以从请求头中提取链路信息：

```java
// 服务端代码
String traceId = request.getHeader("X-Trace-Id");
String spanId = request.getHeader("X-Span-Id");
String parentSpanId = request.getHeader("X-Parent-Span-Id");

// 设置到当前上下文
TraceContext.setTraceId(traceId);
TraceContext.setSpanId(spanId);
if (parentSpanId != null) {
    TraceContext.setParentSpanId(parentSpanId);
}
```

## 响应对象

```java
public class HttpResponse {
    int getStatusCode();       // HTTP状态码
    String getBody();          // 响应体
    Map<String, String> getHeaders(); // 响应头
    String getTraceId();       // 本次调用的TraceId
    String getSpanId();        // 本次调用的SpanId
    boolean isSuccess();       // 是否成功(200-299)
}
```

## 高级配置

### 默认Header

```java
client.setDefaultHeader("Authorization", "Bearer token");
client.setDefaultHeader("User-Agent", "MyApp/1.0");

// 所有请求都会带上这些header
HttpResponse response = client.get("http://example.com/api/data");

// 移除默认header
client.removeDefaultHeader("Authorization");
```

### 关闭客户端

```java
// 关闭异步线程池
client.shutdown();
```

## 最佳实践

### 1. 使用try-finally确保上下文清理

```java
TraceContext.startTrace();
try {
    HttpResponse response = client.get(url);
    // 处理响应
} finally {
    TraceContext.endTrace();
}
```

### 2. 异常处理

```java
try {
    HttpResponse response = client.get(url);
    if (!response.isSuccess()) {
        // 处理错误
    }
} catch (Exception e) {
    // TraceContext已自动恢复
    String currentTraceId = TraceContext.getTraceId(); // 仍然是父traceId
}
```

### 3. 复用客户端实例

```java
// 推荐：复用实例
TraceHttpClient client = new TraceHttpClient();
for (String url : urls) {
    client.get(url);
}

// 不推荐：每次创建新实例
for (String url : urls) {
    new TraceHttpClient().get(url); // 性能差
}
```

### 4. Spring集成

```java
@Configuration
public class HttpClientConfig {
    @Bean
    public TraceHttpClient traceHttpClient() {
        return new TraceHttpClient(5000, 10000);
    }
}

@Service
public class ApiService {
    @Autowired
    private TraceHttpClient httpClient;
    
    public String callExternalService() {
        HttpResponse response = httpClient.get("http://external-service/api/data");
        return response.getBody();
    }
}
```

## 性能特点

- **同步调用**: 单线程顺序执行，适合简单场景
- **异步调用**: 使用线程池并发执行，适合批量调用
- **连接管理**: 每次创建新连接，适合低频调用；高频调用建议使用连接池
- **内存占用**: 每个请求约1KB内存

## 线程安全说明

1. **TraceHttpClient实例**: 线程安全，可多线程共享
2. **TraceContext**: 基于ThreadLocal，每个线程独立
3. **异步调用**: 自动传递TraceContext到异步线程
4. **SpanIdGenerator**: 线程安全，使用ConcurrentHashMap

## 故障排查

### 1. TraceId丢失

**症状**: 服务端收不到TraceId

**排查**:
- 确认调用前已调用`TraceContext.startTrace()`
- 检查是否中途调用了`TraceContext.clear()`

### 2. SpanId不正确

**症状**: SpanId层级混乱

**排查**:
- 检查是否正确使用`continueSpan()`和`endTrace()`
- 确认HTTP调用完成后没有修改SpanId

### 3. 异步调用上下文丢失

**症状**: 异步调用中TraceId为null

**解决**: 使用TraceHttpClient的异步方法，不要自己创建线程

### 4. 内存泄漏

**症状**: SpanIdGenerator内存持续增长

**解决**: 定期调用`SpanIdGenerator.clear()`清理计数器

## 与其他组件集成

### 集成Spring RestTemplate

```java
public class TracingInterceptor implements ClientHttpRequestInterceptor {
    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, 
                                         ClientHttpRequestExecution execution) throws IOException {
        // 添加链路信息
        request.getHeaders().add("X-Trace-Id", TraceContext.getTraceId());
        request.getHeaders().add("X-Span-Id", SpanIdGenerator.generateChild(TraceContext.getSpanId()));
        
        return execution.execute(request, body);
    }
}

RestTemplate restTemplate = new RestTemplate();
restTemplate.setInterceptors(Collections.singletonList(new TracingInterceptor()));
```

### 集成OkHttp

```java
public class TracingInterceptor implements Interceptor {
    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request().newBuilder()
            .addHeader("X-Trace-Id", TraceContext.getTraceId())
            .addHeader("X-Span-Id", SpanIdGenerator.generateChild(TraceContext.getSpanId()))
            .build();
        
        return chain.proceed(request);
    }
}

OkHttpClient client = new OkHttpClient.Builder()
    .addInterceptor(new TracingInterceptor())
    .build();
```

## 示例项目

参见 `src/test/java/com/logagent/http/TraceHttpClientTest.java`
