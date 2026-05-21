# Log Agent 操作手册

## 1. 环境准备

### 1.1 系统要求

- **Java版本**：JDK 8 或更高版本（支持JDK 8、11、17）
- **操作系统**：Linux / Windows / macOS
- **内存**：建议至少100MB可用内存
- **网络**：确保能访问日志接收服务地址

### 1.2 依赖说明

Log Agent是独立组件，不需要应用代码依赖，但需要应用使用以下日志框架之一：
- Logback（推荐，SpringBoot默认）
- Log4j2
- Java Util Logging (JUL)

## 2. 构建部署

### 2.1 下载源码

```bash
git clone <repository-url>
cd log-agent
```

### 2.2 构建JAR包

```bash
mvn clean package
```

构建成功后，在`target`目录生成以下文件：
- `log-agent-1.0.0.jar`：可执行JAR包（包含所有依赖）

### 2.3 验证构建

检查JAR包大小（应包含所有依赖，约5-10MB）：

```bash
ls -lh target/log-agent-1.0.0.jar
```

验证MANIFEST.MF配置：

```bash
unzip -p target/log-agent-1.0.0.jar META-INF/MANIFEST.MF
```

应包含：
```
Premain-Class: com.logagent.AgentInitializer
Can-Redefine-Classes: true
Can-Retransform-Classes: true
```

## 3. 基本使用

### 3.1 最简部署

在启动SpringBoot应用时添加-javaagent参数：

```bash
java -javaagent:/path/to/log-agent-1.0.0.jar -jar your-app.jar
```

### 3.2 带配置部署

```bash
java -javaagent:/path/to/log-agent-1.0.0.jar="serverUrl=http://localhost:9000/api/logs;appName=my-app" -jar your-app.jar
```

### 3.3 完整配置示例

```bash
java -javaagent:/path/to/log-agent-1.0.0.jar="enabled=true;serverUrl=http://log-server:8324/api/logs;batchSize=200;flushInterval=3000;queueCapacity=20000;maxRetries=5;appName=my-service" \
  -jar your-app.jar \
  -Xms512m -Xmx1024m
```

## 4. 配置参数详解

### 4.1 核心配置

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| enabled | boolean | true | 是否启用日志采集<br>设置为false可临时禁用 |
| serverUrl | String | http://127.0.0.1:8324/api/logs | 日志接收服务地址<br>支持HTTP/HTTPS |
| appName | String | unknown | 应用名称<br>用于标识日志来源 |

### 4.2 性能配置

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| batchSize | int | 100 | 批量发送数量<br>达到此数量立即发送 |
| flushInterval | long | 5000 | 定时发送间隔(ms)<br>即使未达到batchSize也会定时发送 |
| queueCapacity | int | 10000 | 队列容量<br>队列满时丢弃旧日志 |

### 4.3 网络配置

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| maxRetries | int | 3 | 发送失败最大重试次数 |
| retryInterval | long | 1000 | 重试初始间隔(ms)<br>采用指数退避策略 |
| connectTimeout | int | 5000 | HTTP连接超时(ms) |
| readTimeout | int | 10000 | HTTP读取超时(ms) |

### 4.4 配置示例场景

**高吞吐场景**：
```bash
batchSize=500;flushInterval=2000;queueCapacity=50000
```

**低延迟场景**：
```bash
batchSize=10;flushInterval=1000
```

**弱网环境**：
```bash
maxRetries=5;retryInterval=2000;connectTimeout=10000;readTimeout=20000
```

## 5. 部署方式

### 5.1 直接部署

```bash
#!/bin/bash
AGENT_PATH=/opt/log-agent/log-agent-1.0.0.jar
APP_JAR=/opt/app/your-app.jar
LOG_SERVER=http://log-server:8324/api/logs

java -javaagent:$AGENT_PATH="serverUrl=$LOG_SERVER;appName=my-service" \
  -Xms512m -Xmx1024m \
  -jar $APP_JAR
```

### 5.2 Docker部署

**Dockerfile示例**：

```dockerfile
FROM openjdk:11-jre-slim

WORKDIR /app

COPY target/log-agent-1.0.0.jar /opt/log-agent.jar
COPY your-app.jar /app/your-app.jar

ENV LOG_AGENT_OPTS="serverUrl=http://log-server:8324/api/logs;appName=my-service"

ENTRYPOINT ["sh", "-c", "java -javaagent:/opt/log-agent.jar=\"$LOG_AGENT_OPTS\" -jar your-app.jar"]
```

**docker-compose.yml示例**：

```yaml
version: '3'
services:
  app:
    build: .
    environment:
      - LOG_AGENT_OPTS=serverUrl=http://log-server:8324/api/logs;appName=my-service
    depends_on:
      - log-server
  
  log-server:
    image: log-server:latest
    ports:
      - "8324:8324"
```

### 5.3 Kubernetes部署

**Deployment YAML示例**：

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: my-service
spec:
  template:
    spec:
      containers:
      - name: app
        image: my-service:latest
        env:
        - name: JAVA_OPTS
          value: "-javaagent:/opt/log-agent/log-agent-1.0.0.jar=\"serverUrl=http://log-service:8324/api/logs;appName=my-service\""
        volumeMounts:
        - name: log-agent
          mountPath: /opt/log-agent
      volumes:
      - name: log-agent
        configMap:
          name: log-agent-jar
```

### 5.4 SpringBoot集成

**方式一：启动脚本**

```bash
#!/bin/bash
java -javaagent:log-agent-1.0.0.jar -jar app.jar
```

**方式二：IDE配置**

在IDEA中：
1. Run → Edit Configurations
2. VM options: `-javaagent:/path/to/log-agent-1.0.0.jar`

**方式三：Maven插件**

```xml
<plugin>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-maven-plugin</artifactId>
    <configuration>
        <jvmArguments>-javaagent:/path/to/log-agent-1.0.0.jar</jvmArguments>
    </configuration>
</plugin>
```

## 6. 验证方法

### 6.1 检查Agent启动

应用启动时查看标准错误输出，应包含：

```
[LogAgent] INFO LogAgent starting...
[LogAgent] INFO Log queue initialized with capacity: 10000
[LogAgent] INFO Batch sender started
[LogAgent] INFO Transformed: ch.qos.logback.classic.Logger
[LogAgent] INFO LogAgent started successfully
```

### 6.2 检查日志发送

**方法一：查看接收服务日志**

确认HTTP服务收到POST请求到`/api/logs`接口。

**方法二：使用Mock服务**

```bash
# 使用nc监听（Linux）
nc -l 8324

# 或使用Python快速HTTP服务
python3 -m http.server 8324
```

**方法三：使用curl验证**

```bash
# 测试连接
curl -X POST http://127.0.0.1:8324/api/logs \
  -H "Content-Type: application/json" \
  -d '[{"level":"INFO","message":"test"}]'
```

### 6.3 检查链路追踪

在应用代码中设置MDC：

```java
import org.slf4j.MDC;

MDC.put("traceId", "abc-123-def");
log.info("Processing request");
MDC.remove("traceId");
```

发送的日志应包含`traceId`字段。

## 7. 故障排查

### 7.1 日志未采集

**现象**：HTTP服务未收到日志

**排查步骤**：

1. 检查Agent是否启动：
   ```
   [LogAgent] INFO LogAgent started successfully
   ```
   如果没有此日志，检查-javaagent参数是否正确

2. 检查字节码增强是否生效：
   ```
   [LogAgent] INFO Transformed: ch.qos.logback.classic.Logger
   ```
   如果没有此日志，检查应用使用的日志框架

3. 检查enabled配置：
   ```bash
   java -javaagent:log-agent.jar="enabled=true" -jar app.jar
   ```

4. 检查日志级别：
   确保应用有日志输出（如INFO级别）

### 7.2 HTTP发送失败

**现象**：
```
[LogAgent] ERROR Failed to send logs to http://127.0.0.1:8324/api/logs
```

**排查步骤**：

1. 检查服务地址是否正确：
   ```bash
   curl http://127.0.0.1:8324/api/logs
   ```

2. 检查网络连通性：
   ```bash
   telnet 127.0.0.1 8324
   ```

3. 检查防火墙规则

4. 检查超时配置：
   ```bash
   connectTimeout=10000;readTimeout=20000
   ```

### 7.3 内存占用过高

**现象**：应用内存占用明显增加

**解决方案**：

1. 减小队列容量：
   ```bash
   queueCapacity=5000
   ```

2. 加快发送频率：
   ```bash
   batchSize=50;flushInterval=2000
   ```

3. 检查是否有大量异常日志

### 7.4 应用启动变慢

**现象**：应用启动时间明显增加

**解决方案**：

1. 检查是否是网络超时导致：
   ```bash
   connectTimeout=2000;readTimeout=5000
   ```

2. 检查JVM内存是否充足

3. 暂时禁用Agent验证：
   ```bash
   java -javaagent:log-agent.jar="enabled=false" -jar app.jar
   ```

## 8. 性能调优

### 8.1 高吞吐量配置

```bash
batchSize=500;flushInterval=10000;queueCapacity=50000
```

适用场景：日志量大、网络稳定、对实时性要求不高

### 8.2 低延迟配置

```bash
batchSize=20;flushInterval=1000;queueCapacity=5000
```

适用场景：日志量中等、要求快速发送

### 8.3 弱网环境配置

```bash
maxRetries=5;retryInterval=2000;connectTimeout=10000;readTimeout=20000;batchSize=200
```

适用场景：网络不稳定、偶尔丢包

### 8.4 生产环境推荐配置

```bash
enabled=true;serverUrl=http://log-server:8324/api/logs;batchSize=200;flushInterval=3000;queueCapacity=20000;maxRetries=3;retryInterval=1000;connectTimeout=5000;readTimeout=10000;appName=${APP_NAME}
```

## 9. 监控指标

### 9.1 关键指标

- **队列使用率**：队列中日志数量 / 队列容量
- **发送成功率**：成功发送日志数 / 总发送次数
- **发送延迟**：日志产生时间到发送成功时间
- **丢弃数量**：队列满时丢弃的日志数量

### 9.2 监控方式

**方式一：JMX监控**

通过JMX暴露Queue和Sender的统计信息（需扩展开发）

**方式二：日志监控**

定期输出统计信息：
```
[LogAgent] INFO SendMetrics: success=12345, failure=12, rate=99.90%
```

**方式三：HTTP接口**

提供内置监控接口（需扩展开发）：
```bash
curl http://localhost:8080/actuator/logagent/metrics
```

## 10. 最佳实践

### 10.1 链路追踪集成

```java
// 在请求入口设置traceId
String traceId = generateTraceId();
MDC.put("traceId", traceId);

try {
    // 业务处理
    processRequest();
} finally {
    MDC.remove("traceId");
}
```

### 10.2 日志服务端要求

- 接口路径：`POST /api/logs`
- Content-Type：`application/json`
- 请求体：LogEvent数组
- 响应：HTTP 2xx表示成功

### 10.3 生产环境建议

1. **独立的日志服务**：避免单点故障
2. **HTTPS加密**：敏感信息传输加密
3. **认证鉴权**：在extraHeaders中添加Token
4. **容量规划**：根据日志量调整队列和批量大小
5. **监控告警**：监控发送失败率和队列使用率

## 11. 常见问题FAQ

**Q1: 支持哪些日志框架？**

A: 目前支持Logback、Log4j2、JUL，优先支持Logback（SpringBoot默认）。

**Q2: 对应用性能影响有多大？**

A: 采集开销≤10%，异步发送不阻塞业务线程，影响很小。

**Q3: 日志会丢失吗？**

A: 队列满时会丢弃旧日志，建议根据日志量调整队列容量。

**Q4: 如何支持HTTPS？**

A: 在serverUrl中使用https://前缀即可，注意证书问题。

**Q5: 如何添加自定义HTTP头？**

A: 目前需扩展开发，在HttpSender中添加extraHeaders配置。

**Q6: 能否发送到多个目标？**

A: 当前版本仅支持单个目标，多目标需求可扩展开发。

## 12. 版本历史

- **v1.0.0** (2024-01-01)
  - 初始版本
  - 支持Logback日志采集
  - 异步批量发送
  - 基本重试机制
