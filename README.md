# Log Agent - Java探针日志采集组件

## 项目简介

Log Agent是一个基于Java探针技术的日志采集组件，能够无侵入式地采集SpringBoot应用的所有输出日志，并异步发送到指定的HTTP接口。

## 核心功能

- **无侵入式采集**：通过Java Agent技术实现字节码增强，无需修改应用代码
- **日志框架支持**：支持Logback、Log4j2等主流日志框架
- **日志文件监控**：支持监控指定服务的日志文件，实时上报日志内容
- **异常信息采集**：自动捕获控制台输出的异常信息和完整堆栈跟踪
- **链路追踪**：自动生成TraceId，支持分布式链路追踪和Span层级追踪
- **异步发送**：基于高性能队列实现异步批量发送，不影响应用性能
- **容错机制**：支持指数退避重试、队列满丢弃策略
- **灵活配置**：支持通过启动参数自定义各项配置

## 技术架构

### 整体架构

```
┌─────────────────────────────────────────────────────────┐
│                    Application                           │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │   Logback    │  │   Log4j2     │  │     JUL      │  │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘  │
└─────────┼──────────────────┼──────────────────┼─────────┘
          │                  │                  │
          └──────────────────┴──────────────────┘
                             │
                   Bytecode Enhancement
                             │
┌────────────────────────────┴─────────────────────────────┐
│                     Log Agent                            │
│  ┌──────────────┐   ┌──────────────┐   ┌─────────────┐ │
│  │ Interceptor  │──▶│  LogQueue    │──▶│ BatchSender │ │
│  │              │   │ (Disruptor)  │   │             │ │
│  └──────────────┘   └──────────────┘   └──────┬──────┘ │
└───────────────────────────────────────────────┼─────────┘
                                                │
                                                ▼
                                    ┌───────────────────┐
                                    │  HTTP Server      │
                                    │  /api/logs        │
                                    └───────────────────┘
```

### 核心模块

1. **Agent Core**：探针初始化、配置管理、生命周期管理
2. **ByteCode Transformer**：字节码增强，拦截日志框架方法调用
3. **Log Collector**：日志事件构建、队列管理、MDC提取
4. **Async Sender**：批量发送、HTTP通信、重试策略
5. **Infrastructure**：HTTP客户端、JSON序列化、日志工具

## 技术选型

| 技术 | 版本 | 用途 |
|------|------|------|
| Byte Buddy | 1.14.18 | 字节码增强框架，支持JDK 8-17（已重定位避免冲突） |
| Jackson | 2.15.3 | JSON序列化 |
| Disruptor | 3.4.4 | 高性能队列，实现生产者-消费者模式 |
| Logback | 1.2.12 | 日志框架支持（JDK 8兼容） |
| Log4j2 | 2.17.2 | 日志框架支持 |
| Lombok | 1.18.30 | 简化代码（仅用于测试） |

## 开发思想

### 1. 无侵入性设计

采用Java Agent的Instrumentation机制，在类加载时通过字节码增强拦截日志框架的方法调用，无需修改应用代码或依赖。

### 2. 高性能异步处理

- **无锁队列**：基于Disruptor的RingBuffer实现无锁队列，支持多生产者单消费者模式
- **批量发送**：积累一定数量或时间后批量发送，减少HTTP请求次数
- **异步发送**：独立线程处理发送逻辑，不阻塞应用线程

### 3. 可靠性保障

- **优雅关闭**：注册JVM关闭钩子，确保队列中日志发送完成
- **重试机制**：指数退避重试策略，应对网络抖动
- **降级策略**：队列满时丢弃旧日志，防止内存溢出

### 4. 可扩展性

- **插件化设计**：支持扩展其他日志框架
- **配置灵活**：所有参数均可配置，适应不同场景
- **上下文提取**：支持自定义MDC字段提取

### 5. 版本冲突解决

- **ByteBuddy重定位**：通过maven-shade-plugin将ByteBuddy重定位到`com.logagent.shaded.net.bytebuddy`，避免与目标应用中的其他ByteBuddy版本冲突
- **版本一致性**：使用ByteBuddy 1.14.18最新稳定版，确保兼容性

## 项目结构

```
log-agent/
├── src/
│   ├── main/
│   │   ├── java/com/logagent/
│   │   │   ├── AgentInitializer.java         # 探针入口
│   │   │   ├── config/                        # 配置管理
│   │   │   │   ├── AgentConfig.java
│   │   │   │   └── ConfigurationManager.java
│   │   │   ├── transformer/                   # 字节码增强
│   │   │   │   ├── TransformerRegistry.java
│   │   │   │   ├── LogbackInterceptor.java
│   │   │   │   └── LogbackAdvice.java
│   │   │   ├── collector/                     # 日志采集
│   │   │   │   ├── LogEvent.java
│   │   │   │   ├── LogEventBuilder.java
│   │   │   │   ├── LogQueue.java
│   │   │   │   └── MDCExtractor.java
│   │   │   ├── sender/                        # 异步发送
│   │   │   │   ├── BatchSender.java
│   │   │   │   ├── HttpSender.java
│   │   │   │   └── RetryPolicy.java
│   │   │   └── infrastructure/                # 基础设施
│   │   │       ├── JsonSerializer.java
│   │   │       └── AgentLogger.java
│   │   └── resources/
│   │       └── META-INF/
│   └── test/                                  # 单元测试
├── docs/                                      # 文档
│   └── OPERATION_MANUAL.md
├── pom.xml                                    # Maven配置
└── README.md                                  # 项目说明
```

## 快速开始

### 1. 构建项目

```bash
mvn clean package
```

构建成功后会在`target`目录生成`log-agent-1.0.0.jar`

### 2. 启动应用

在启动SpringBoot应用时添加-javaagent参数：

```bash
java -javaagent:path/to/log-agent-1.0.0.jar -jar your-app.jar
```

### 3. 验证功能

应用启动后，查看日志输出确认Log Agent已启动：

```
[LogAgent] 2024-01-01 12:00:00.000 INFO LogAgent starting...
[LogAgent] 2024-01-01 12:00:00.001 INFO Log queue initialized with capacity: 10000
[LogAgent] 2024-01-01 12:00:00.002 INFO Batch sender started
[LogAgent] 2024-01-01 12:00:00.003 INFO Bytecode transformers registered
[LogAgent] 2024-01-01 12:00:00.004 INFO LogAgent started successfully
```

### 4. 日志文件监控（可选）

如需监控日志文件，创建配置文件 `file-monitor-config.json`：

```json
[
  {
    "serviceName": "user-service",
    "filePath": "/var/log/user-service/app.log",
    "enabled": true
  },
  {
    "serviceName": "order-service",
    "filePath": "/var/log/order-service/application.log",
    "enabled": true
  }
]
```

启动时指定配置文件路径：

```bash
# 方式一：系统属性
java -Dlogagent.monitor.config=/path/to/file-monitor-config.json \
     -javaagent:log-agent-1.0.0.jar \
     -jar your-app.jar

# 方式二：环境变量
export LOGAGENT_MONITOR_CONFIG=/path/to/file-monitor-config.json
java -javaagent:log-agent-1.0.0.jar -jar your-app.jar
```

### 5. TraceId生成规则

**TraceId格式：** `IP(8位) + 时间戳(13位) + 序列号(4位) + 进程ID(5位)`

**示例：** `0ad1348f1403169275002100356696`

| 部分 | 长度 | 说明 | 示例 |
|------|------|------|------|
| IP地址 | 8位 | 服务器IP的十六进制表示 | `0ad1348f` → `10.209.52.143` |
| 时间戳 | 13位 | 产生TraceId的时间戳（毫秒） | `1403169275002` |
| 序列号 | 4位 | 自增序列（1000-9000循环） | `1003` |
| 进程ID | 5位 | 当前进程ID（防止冲突） | `56696` |

**TraceId获取优先级：**

1. **TraceContext** - 线程上下文中的TraceId（最高优先级）
2. **MDC traceId** - SLF4j MDC中的`traceId`字段
3. **MDC X-B3-TraceId** - SLF4j MDC中的`X-B3-TraceId`字段（Zipkin格式）
4. **新生成** - 按上述格式生成新的TraceId

**使用示例：**

```java
// 方式1：通过TraceContext设置
TraceContext.setTraceId("custom-trace-id");

// 方式2：通过MDC设置
MDC.put("traceId", "custom-trace-id");

// 方式3：自动生成（无需设置）
// TraceIdGenerator.getInstance().generateWithContext() 会按优先级获取或生成
```

### 6. SpanId生成规则

**SpanId格式：** 点分隔的层级编号，表示调用链路树中的位置

**生成规则：**
- **根节点**：`0`（表示整个调用的起点）
- **子节点**：`父SpanId.子序号`（父节点下按调用顺序递增）

**示例链路树：**

```
系统A (SpanId: 0) - 接收用户请求
├── 调用系统B (SpanId: 0.1)
├── 调用系统C (SpanId: 0.2)
│   ├── 调用系统E (SpanId: 0.2.1)
│   └── 调用系统F (SpanId: 0.2.2)
└── 调用系统D (SpanId: 0.3)
```

**SpanId特点：**

| 特性 | 说明 |
|------|------|
| 层级表示 | 深度 = 点号数量 + 1 |
| 父子关系 | 父SpanId = 子SpanId去掉最后一段 |
| 调用顺序 | 同级按序号递增（1, 2, 3...） |
| 全局唯一 | 同一TraceId下唯一标识一次调用 |

**使用示例：**

```java
// 开始链路（根节点）
TraceContext.startTrace();
// SpanId = "0"

// 第一次子调用
TraceContext.continueSpan();
// SpanId = "0.1"

// 第二次子调用
TraceContext.continueSpan();
// SpanId = "0.2"

// 嵌套调用（0.2的子节点）
TraceContext.continueSpan();
// SpanId = "0.2.1"
```

**辅助方法：**

```java
// 获取SpanId深度
int depth = SpanIdGenerator.getDepth("0.2.1"); // 返回3

// 获取父SpanId
String parent = SpanIdGenerator.getParentSpanId("0.2.1"); // 返回"0.2"

// 清理计数器（测试用）
SpanIdGenerator.clear();
```

### 7. HTTP客户端链路追踪

TraceHttpClient是具备链路追踪功能的HTTP客户端，支持自动传递TraceId和生成SpanId。

**核心功能：**

- 自动传递链路信息（X-Trace-Id, X-Span-Id）
- 自动生成子SpanId
- 支持GET、POST、PUT、DELETE方法
- 支持同步和异步调用
- 线程安全

**快速使用：**

```java
// 创建客户端
TraceHttpClient client = new TraceHttpClient();

// 开始链路
TraceContext.startTrace();

try {
    // GET请求 - SpanId: 0.1
    HttpResponse response1 = client.get("http://service-a/api/data");
    
    // POST请求 - SpanId: 0.2
    HttpResponse response2 = client.postJson("http://service-b/api/data", json);
    
    // 异步调用 - SpanId: 0.3
    CompletableFuture<HttpResponse> future = client.getAsync("http://service-c/api/data");
    
} finally {
    TraceContext.endTrace();
}
```

**链路树示例：**

```
主服务 (SpanId: 0)
├── HTTP调用服务A (SpanId: 0.1)
├── HTTP调用服务B (SpanId: 0.2)
└── HTTP调用服务C (SpanId: 0.3)
```

**详细文档：** 参见 [docs/HTTP_CLIENT.md](docs/HTTP_CLIENT.md)

**IP地址解析：**
```java
// TraceId: 0ad1348f...
// IP: 0a.d1.34.8f → 10.209.52.143
String ip = TraceIdGenerator.parseIpFromTraceId(traceId);
```

**序列号提供者：**

1. **本地序列（默认）**：使用本地AtomicInteger生成序列
2. **Redis序列（推荐）**：通过应用配置的Redis生成序列，支持分布式环境

**Redis配置（可选）：**
```java
@Configuration
public class TraceConfig {
    @Bean
    public TraceIdGenerator traceIdGenerator(RedisTemplate<String, String> redisTemplate) {
        RedisSequenceProvider redisProvider = new RedisSequenceProvider(redisTemplate);
        TraceIdGenerator.initialize(redisProvider);
        return TraceIdGenerator.getInstance();
    }
}
```

### 6. 异常信息采集

Agent会自动捕获控制台输出的异常信息，包括：

**捕获内容：**
- 异常类型（如：NullPointerException、RuntimeException）
- 异常消息内容
- 完整堆栈跟踪信息（文件名、行号、方法名）

**自动采集时机：**
- 程序打印异常到System.err
- 程序打印异常到System.out
- Throwable.printStackTrace()输出

**上报格式示例：**
```json
{
  "severity": "ERROR",
  "message": "NullPointerException: Cannot invoke method on null object\n\tat com.example.Service.process(Service.java:45)\n\tat com.example.Controller.handle(Controller.java:123)",
  "threadName": "main",
  "timestamp": "2024-01-01 12:00:00.000"
}
```

## 配置说明

### 配置参数

通过agent参数进行配置，格式为`key1=value1;key2=value2`：

```bash
java -javaagent:log-agent.jar="enabled=true;serverUrl=http://localhost:9000/api/logs;batchSize=50" -jar app.jar
```

### 参数列表

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| enabled | boolean | true | 是否启用日志采集 |
| serverUrl | String | http://127.0.0.1:8324/api/logs | 日志接收服务地址 |
| batchSize | int | 100 | 批量发送数量 |
| flushInterval | long | 5000 | 定时发送间隔(ms) |
| queueCapacity | int | 10000 | 队列容量 |
| maxRetries | int | 3 | 最大重试次数 |
| retryInterval | long | 1000 | 重试初始间隔(ms) |
| connectTimeout | int | 5000 | HTTP连接超时(ms) |
| readTimeout | int | 10000 | HTTP读取超时(ms) |
| appName | String | unknown | 应用名称 |

## 日志格式

发送到HTTP接口的日志格式为JSON对象，包含logs数组：

```json
{
  "logs": [
    {
      "traceId": "trace-abc123",
      "spanId": "span-def456",
      "severity": "INFO",
      "source": "api-gateway",
      "service": "user-service",
      "host": "localhost",
      "message": "用户登录成功",
      "className": "com.example.controller.UserController",
      "threadName": "http-nio-8080-exec-1",
      "userId": "user-001",
      "duration": 150,
      "statusCode": 200,
      "method": "POST",
      "path": "/api/v1/login",
      "userAgent": "Mozilla/5.0",
      "ip": "192.168.1.1",
      "timestamp": "2024-01-01 12:00:00.000"
    }
  ]
}
```

**字段说明：**
- `traceId`: 链路追踪ID（优先级：TraceContext > MDC > 默认值）
  - **接口请求**：从TraceContext或MDC获取（由TraceFilter生成或上游传递）
  - **系统日志**：默认值为`服务名称-主机IP`（如：`user-service-192.168.1.100`）
- `spanId`: Span ID（从MDC提取）
- `severity`: 日志级别（INFO/ERROR/WARN等）
- `source`: 日志来源（可选）
- `service`: 服务名称
- `host`: 主机名
- `message`: 日志消息
- `className`: 类全限定名（从日志框架提取）
- `threadName`: 线程名称（从日志框架提取）
- `userId`: 用户ID（从MDC提取）
- `duration`: 耗时（从MDC提取）
- `statusCode`: 状态码（从MDC提取）
- `method`: HTTP方法（从MDC提取）
- `path`: 请求路径（从MDC提取）
- `userAgent`: 用户代理（从MDC提取）
- `ip`: 客户端IP（优先从MDC提取，否则使用宿主主机IP）
- `timestamp`: 时间戳
```

## 环境要求

- **JDK版本**：JDK 8或更高版本
- **操作系统**：支持Linux、Windows、macOS
- **日志框架**：支持Logback、Log4j2

## Agent日志说明

Agent内部日志使用`com.logagent.LogAgent`作为Logger名称，通过SLF4J输出：

**日志特性：**

1. **自动适配**: Agent启动时检测应用的日志系统
   - 如果应用使用SLF4J（Logback/Log4j2），Agent日志使用相同配置
   - 如果SLF4J不可用，降级使用System.err

2. **Logger名称**: `com.logagent.LogAgent`
   - 可在logback.xml或log4j2.xml中单独配置

3. **配置示例**:

```xml
<!-- Logback配置 -->
<logger name="com.logagent.LogAgent" level="INFO" additivity="false">
    <appender-ref ref="FILE"/>
</logger>

<!-- Log4j2配置 -->
<Logger name="com.logagent.LogAgent" level="info" additivity="false">
    <AppenderRef ref="File"/>
</Logger>
```

4. **日志级别**: INFO/WARN/ERROR
   - INFO: Agent启动、初始化、HTTP调用
   - WARN: 配置问题、重试警告
   - ERROR: 错误、异常

## 性能指标

- **采集开销**：≤10%（相对于原始日志输出）
- **吞吐量**：≥1000条/秒
- **内存占用**：≤50MB（默认配置）
- **延迟**：异步发送，对应用几乎无影响

## 注意事项

1. 确保目标HTTP服务可访问，否则日志会丢弃
2. 队列满时会丢弃旧日志，可通过调整`queueCapacity`避免
3. 探针日志输出到System.err，与应用日志分离
4. 支持在MDC中设置traceId实现链路追踪
5. **日志框架依赖**：Agent不包含Logback和Log4j2依赖，运行时由应用提供

## 打包说明

Agent JAR包已包含所有必需依赖，支持独立运行：

**包含的依赖：**
- `net.bytebuddy:byte-buddy`（已重定位到com.logagent.shaded.net.bytebuddy）
- `com.fasterxml.jackson:*:2.15.3`
- `com.lmax:disruptor:3.4.4`
- `ch.qos.logback:logback-classic:1.2.12`（用于Logback日志采集）
- `org.apache.logging.log4j:log4j-core:2.17.2`（用于Log4j2日志采集）

**重要说明：**
- Agent支持Logback和Log4j2，依赖已打包进JAR
- 运行时会自动检测应用使用的日志框架
- 如果应用使用Logback，Agent会采集Logback日志
- 如果应用使用Log4j2，Agent会采集Log4j2日志
- 使用`log-agent-1.0.0-shaded.jar`获得完整功能

## 许可证

本项目采用Apache License 2.0许可证。

## 集成测试

项目提供了完整的集成测试环境，用于验证Agent功能。

### 测试环境

集成测试位于`integration-test/`目录，包含：
- **test-app**: SpringBoot测试应用（端口8081）
- **mock-server**: 日志接收服务（端口8324）

### 运行集成测试

```bash
# 1. 构建项目
mvn clean package -DskipTests

# 2. 启动mock-server
cd integration-test/mock-server
java -jar target/mock-server-1.0.0.jar

# 3. 新终端启动test-app
cd integration-test/test-app
java -javaagent:../../target/log-agent-1.0.0-shaded.jar -jar target/test-app-1.0.0.jar

# 4. 测试API
curl http://localhost:8081/api/test?name=Test
curl http://localhost:8324/api/logs/count
```

详细说明请参考 [integration-test/README.md](integration-test/README.md)。
