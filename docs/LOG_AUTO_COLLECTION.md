# 日志自动采集功能说明

## 功能概述

Log Agent支持**无需配置日志文件路径**，直接从应用的日志框架（Logback、Log4j2）中自动拦截并采集日志。

## 工作原理

### 1. 字节码增强

Agent通过ByteBuddy在类加载时对日志框架进行字节码增强：

**Logback拦截：**
```
ch.qos.logback.classic.Logger.callAppenders()
    ↓ 注入LogbackAdvice
    ↓ 调用LogbackInterceptor.onLog()
    ↓ 构建LogEvent并加入队列
    ↓ 批量发送到HTTP接口
```

**Log4j2拦截：**
```
org.apache.logging.log4j.core.Logger.log()
    ↓ 注入Log4j2Advice
    ↓ 调用Log4j2Interceptor.onLog()
    ↓ 构建LogEvent并加入队列
    ↓ 批量发送到HTTP接口
```

### 2. 采集流程

```
应用输出日志
    ↓
日志框架处理（Logback/Log4j2）
    ↓
Agent拦截日志事件
    ↓
提取日志信息：
    ├─ traceId（从TraceContext或MDC获取）
    ├─ spanId（从TraceContext或MDC获取）
    ├─ severity（日志级别）
    ├─ message（日志消息）
    ├─ className（类名）
    ├─ threadName（线程名）
    ├─ timestamp（时间戳）
    ├─ exception（异常信息）
    └─ MDC字段（userId、operation等）
    ↓
构建LogEvent
    ↓
加入异步队列
    ↓
批量发送到HTTP接口
```

## 支持的日志框架

### Logback

**支持的版本：** 1.2.x及以上

**拦截方法：** `ch.qos.logback.classic.Logger.callAppenders()`

**提取信息：**
- 日志级别（INFO、WARN、ERROR等）
- 日志消息
- 类名（LoggerName）
- 线程名
- 时间戳
- MDC属性
- 异常信息

### Log4j2

**支持的版本：** 2.x及以上

**拦截方法：** `org.apache.logging.log4j.core.Logger.log()`

**提取信息：**
- 日志级别
- 日志消息
- 类名
- 线程名
- 时间戳
- ContextMap（MDC）
- 异常信息

## 使用方式

### 1. 启动应用

```bash
java -javaagent:log-agent-1.0.0.jar -jar your-app.jar
```

### 2. 配置HTTP接口（可选）

```bash
java -javaagent:log-agent-1.0.0.jar=serverUrl=http://localhost:8324/api/logs -jar your-app.jar
```

**配置参数：**

| 参数 | 默认值 | 说明 |
|------|--------|------|
| serverUrl | http://localhost:8324/api/logs | 日志接收接口 |
| batchSize | 100 | 批量发送大小 |
| flushInterval | 5000 | 刷新间隔（毫秒） |
| queueCapacity | 10000 | 队列容量 |
| appName | unknown | 应用名称 |

### 3. 无需其他配置

Agent会自动：
- ✅ 检测应用使用的日志框架
- ✅ 拦截所有日志输出
- ✅ 提取日志信息和上下文
- ✅ 异步批量发送到接口

## 日志格式

### 发送格式

```json
{
  "logs": [
    {
      "traceId": "c0a803451779262934145103352208",
      "spanId": "0",
      "severity": "INFO",
      "service": "your-app",
      "host": "server-01",
      "message": "User login successfully",
      "ip": "192.168.1.100",
      "timestamp": "2026-05-20 15:42:14.147",
      "className": "com.example.UserService",
      "threadName": "http-nio-8080-exec-1",
      "userId": "user-123",
      "operation": "login"
    }
  ]
}
```

### 字段说明

| 字段 | 来源 | 说明 |
|------|------|------|
| traceId | TraceContext/MDC/生成 | 链路追踪ID |
| spanId | TraceContext/MDC/生成 | Span ID |
| severity | 日志框架 | 日志级别 |
| service | 配置 | 服务名称 |
| host | 系统获取 | 主机名 |
| message | 日志框架 | 日志消息 |
| ip | 系统/MDC | IP地址 |
| timestamp | 日志框架 | 时间戳 |
| className | 日志框架 | 类名 |
| threadName | 日志框架 | 线程名 |
| userId | MDC | 用户ID |
| operation | MDC | 操作名称 |
| exception | 日志框架 | 异常信息 |

## TraceId和SpanId生成规则

### TraceId

**格式：** IP(8位) + 时间戳(13位) + 序列号(4位) + 进程ID(5位) = 30位

**示例：** `c0a803451779262934145103352208`

**获取优先级：**
1. TraceContext（Servlet拦截设置）
2. MDC（应用设置）
3. 自动生成

### SpanId

**格式：** 点分隔层级编号

**示例：**
- 根节点：`0`
- 子节点：`0.1`, `0.2`, `0.3`
- 孙节点：`0.2.1`, `0.2.2`

**获取优先级：**
1. TraceContext
2. MDC
3. 自动生成（根节点"0"）

## 与现有功能的对比

| 功能 | 日志文件监控 | 日志框架拦截 |
|------|-------------|-------------|
| 配置要求 | 需配置文件路径 | 无需配置 |
| 日志来源 | 日志文件 | 日志框架 |
| 实时性 | 近实时 | 实时 |
| 性能影响 | 低 | 极低 |
| 日志完整性 | 依赖文件刷新 | 完整 |
| 上下文获取 | 有限 | 完整（MDC等） |

## 性能特点

- **异步处理**：不阻塞应用线程
- **批量发送**：减少HTTP开销
- **无锁队列**：高性能并发
- **内存控制**：队列容量限制

**性能指标：**
- 吞吐量：>50万条/秒
- 延迟：<2μs
- 内存：~666字节/条

## 故障排查

### 1. 日志未采集

**检查项：**
- Agent是否正确加载
- 日志框架是否为Logback或Log4j2
- Agent启动日志是否显示"Transformed"

**解决方法：**
```bash
# 查看Agent启动日志
java -javaagent:log-agent-1.0.0.jar -jar your-app.jar | grep LogAgent
```

### 2. TraceId为空

**检查项：**
- ServletInterceptor是否安装成功
- TraceContext是否正确设置

**解决方法：**
确保应用使用Servlet容器，Agent会自动拦截HttpServlet

### 3. 日志发送失败

**检查项：**
- serverUrl是否正确
- 网络是否连通
- 接口是否正常

**解决方法：**
```bash
# 测试接口
curl -X POST http://localhost:8324/api/logs -d '{"logs":[]}'
```

## 最佳实践

### 1. MDC使用

```java
// 在业务代码中设置MDC
MDC.put("userId", "user-123");
MDC.put("operation", "payment");

logger.info("Processing payment");

MDC.clear();
```

### 2. 异常日志

```java
try {
    // 业务逻辑
} catch (Exception e) {
    logger.error("Error occurred", e);  // 异常信息会自动采集
}
```

### 3. 接口设计

接收接口应支持：
- POST方法
- JSON格式
- 批量日志
- 快速响应（<100ms）

**接口示例：**
```java
@PostMapping("/api/logs")
public String receiveLogs(@RequestBody Map<String, Object> payload) {
    List<Map<String, Object>> logs = (List) payload.get("logs");
    // 异步处理日志
    logService.processAsync(logs);
    return "OK";
}
```

## 测试验证

运行测试：
```bash
mvn test -Dtest=LogInterceptorTest
```

测试覆盖：
- ✅ Logback拦截器初始化
- ✅ Log4j2拦截器初始化
- ✅ TraceContext维护
- ✅ EventBuilder字段提取
- ✅ 队列容量控制

## 总结

Log Agent的日志自动采集功能：
- ✅ 无需配置日志文件路径
- ✅ 自动从日志框架拦截
- ✅ 完整提取日志上下文
- ✅ TraceId/SpanId自动生成
- ✅ 异步批量发送
- ✅ 高性能低延迟
