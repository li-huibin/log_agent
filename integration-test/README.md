# Log Agent 集成测试

## 测试环境

集成测试包含两个SpringBoot应用：

1. **test-app** - 测试应用 (端口8081)
   - 包含REST API端点
   - 包含定时日志输出任务
   - 使用Logback日志框架

2. **mock-server** - 日志接收服务 (端口8324)
   - 模拟日志接收HTTP接口
   - 提供日志查询API

## 快速启动

### Windows

```cmd
cd integration-test
start.bat
```

### Linux/Mac

```bash
cd integration-test
chmod +x start.sh
./start.sh
```

## 手动启动步骤

### 1. 构建项目

```bash
# 在项目根目录
mvn clean package -DskipTests
```

### 2. 启动Mock Server

```bash
cd integration-test/mock-server
java -jar target/mock-server-1.0.0.jar
```

等待服务启动完成，看到：
```
Started MockServerApplication in X.XXX seconds
```

### 3. 启动Test App (使用Log Agent)

```bash
cd integration-test/test-app
java -javaagent:../../target/log-agent-1.0.0-shaded.jar -jar target/test-app-1.0.0.jar
```

验证Agent启动成功：
```
[LogAgent] INFO Transformed: ch.qos.logback.classic.Logger
[LogAgent] INFO LogAgent started successfully
```

### 4. 测试API

#### 测试基础端点

```bash
curl http://localhost:8081/api/test?name=IntegrationTest
```

#### 测试错误日志

```bash
curl -X POST http://localhost:8081/api/error
```

#### 测试链路追踪

```bash
curl -H "X-Trace-Id: custom-trace-123" http://localhost:8081/api/trace
```

### 5. 查看接收的日志

#### 查看日志数量

```bash
curl http://localhost:8324/api/logs/count
```

#### 查看所有日志

```bash
curl http://localhost:8324/api/logs/all
```

#### 清空日志

```bash
curl -X DELETE http://localhost:8324/api/logs
```

## 验证要点

### 1. TraceId格式验证

检查日志中的traceId格式：
```
c0a803451779165583548101149540
```

格式：`IP(8位) + 时间戳(13位) + 序列号(4位) + 进程ID(5位)`

### 2. 日志字段验证

每条日志应包含：
- `traceId` - 链路追踪ID
- `severity` - 日志级别 (INFO/WARN/ERROR等)
- `message` - 日志消息
- `timestamp` - 时间戳
- `className` - 类名
- `threadName` - 线程名
- `ip` - IP地址

### 3. 日志采集验证

- 应用启动日志被采集
- 定时任务日志被采集
- 错误异常日志被采集
- WARN级别日志被采集

### 4. HTTP发送验证

- 日志批量发送到mock-server
- 重试机制生效
- 错误日志被正确记录

## 预期输出示例

### Test App启动日志

```
[LogAgent] INFO LogAgent starting...
[LogAgent] INFO TraceIdGenerator initialized with IP hex: c0a80345, process ID: XXXXX
[LogAgent] INFO Bytecode transformers registered
[LogAgent] INFO Transformed: ch.qos.logback.classic.Logger
[LogAgent] INFO LogAgent started successfully

Spring Boot :: (v2.7.18)
Started TestApplication in X.XXX seconds
```

### Mock Server接收日志

```
Received 13 logs, total: 13
  - TraceId: c0a80345..., Severity: INFO, Message: Starting TestApplication...
  - TraceId: c0a80345..., Severity: INFO, Message: Tomcat initialized...
  - TraceId: c0a80345..., Severity: INFO, Message: Started TestApplication...
```

### 日志JSON示例

```json
{
  "traceId": "c0a803451779165583548101149540",
  "severity": "INFO",
  "service": "unknown",
  "host": "LAPTOP-XXX",
  "message": "Started TestApplication in 3.888 seconds",
  "ip": "192.168.3.69",
  "timestamp": "2026-05-19 12:39:43.556",
  "className": "com.logagent.test.TestApplication",
  "threadName": "main"
}
```

## 故障排查

### Agent无法转换Logback

**现象：** `Failed to transform: ch.qos.logback.classic.Logger`

**原因：** 缺少Logback依赖

**解决：** 确保使用`-shaded.jar`版本：
```bash
java -javaagent:log-agent-1.0.0-shaded.jar -jar app.jar
```

### Mock Server连接失败

**现象：** `Connection refused: connect`

**原因：** Mock Server未启动

**解决：** 先启动Mock Server，再启动Test App

### 日志未发送

**现象：** Mock Server未收到日志

**排查：**
1. 检查Agent启动日志是否显示`Transformed`
2. 检查应用是否有日志输出
3. 检查HTTP端点配置是否正确

## 性能测试

### 高并发测试

```bash
# 安装wrk工具
wrk -t4 -c100 -d30s http://localhost:8081/api/test
```

### 日志吞吐量测试

Test App每5秒输出一次日志，可通过调整定时任务频率测试不同负载：

```java
@Scheduled(fixedRate = 1000)  // 每秒一次
public void logPeriodically() {
    logger.info("High frequency log test");
}
```
