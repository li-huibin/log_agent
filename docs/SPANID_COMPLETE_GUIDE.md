# SpanId生成规则完整说明

## 格式定义

**SpanId格式：** 点分隔的层级编号，表示调用链路树中的位置

## 生成规则

### 1. 根节点

**格式：** `0`

**说明：** 表示整个调用链路的起点

**示例：**
```java
String root = SpanIdGenerator.generateRoot();  // "0"
```

### 2. 子节点

**格式：** `父SpanId.子序号`

**说明：** 
- 继承父SpanId作为前缀
- 子序号从1开始，按调用顺序递增（1, 2, 3...）
- 每个父节点维护独立的子序号计数器

**示例：**
```java
String child1 = SpanIdGenerator.generateChild("0");   // "0.1"
String child2 = SpanIdGenerator.generateChild("0");   // "0.2"
String child3 = SpanIdGenerator.generateChild("0");   // "0.3"
```

## 示例链路树

### 调用场景

系统A接收用户请求，依次调用B、C、D，C又调用E、F：

```
系统A (SpanId: 0) - 接收用户请求
├── 调用系统B (SpanId: 0.1)
├── 调用系统C (SpanId: 0.2)
│   ├── 调用系统E (SpanId: 0.2.1)
│   └── 调用系统F (SpanId: 0.2.2)
└── 调用系统D (SpanId: 0.3)
```

### 生成代码

```java
SpanIdGenerator.clear();  // 清理计数器

// 系统A接收请求
String systemA = SpanIdGenerator.generateRoot();  // "0"

// 系统A调用B、C、D
String callB = SpanIdGenerator.generateChild(systemA);  // "0.1"
String callC = SpanIdGenerator.generateChild(systemA);  // "0.2"
String callD = SpanIdGenerator.generateChild(systemA);  // "0.3"

// 系统C调用E、F
String callE = SpanIdGenerator.generateChild(callC);    // "0.2.1"
String callF = SpanIdGenerator.generateChild(callC);    // "0.2.2"
```

## 核心特性

### 1. 层级表示

**计算方式：** `深度 = 点号数量 + 1`

| SpanId | 点号数量 | 深度 | 说明 |
|--------|---------|------|------|
| `0` | 0 | 1 | 根节点 |
| `0.1` | 1 | 2 | 第一层 |
| `0.2.1` | 2 | 3 | 第二层 |
| `0.2.2.1` | 3 | 4 | 第三层 |

**API：**
```java
int depth = SpanIdGenerator.getDepth("0.2.1");  // 返回 3
```

### 2. 父子关系

**计算方式：** `父SpanId = 子SpanId去掉最后一段`

| 子SpanId | 父SpanId |
|----------|----------|
| `0.1` | `0` |
| `0.2.1` | `0.2` |
| `0.2.2.1` | `0.2.2` |

**API：**
```java
String parent = SpanIdGenerator.getParentSpanId("0.2.1");  // 返回 "0.2"
```

### 3. 调用顺序

同级节点按序号递增，反映调用顺序：

```
0.1 (第一次调用)
0.2 (第二次调用)
0.3 (第三次调用)
```

### 4. 全局唯一性

在同一TraceId下，每个SpanId唯一标识一次调用。

### 5. 树结构保持

可以通过SpanId重建完整的调用树：

```java
// 给定SpanId集合
Set<String> spanIds = {"0", "0.1", "0.2", "0.2.1", "0.2.2", "0.3"};

// 可以重建树结构
// 0
// ├── 0.1
// ├── 0.2
// │   ├── 0.2.1
// │   └── 0.2.2
// └── 0.3
```

## API参考

### 生成方法

#### generateRoot()

生成根SpanId。

```java
String root = SpanIdGenerator.generateRoot();  // "0"
```

#### generateChild(String parentSpanId)

生成子SpanId。

```java
String child = SpanIdGenerator.generateChild("0.2");  // "0.2.1"
```

**参数：**
- `parentSpanId`: 父SpanId，如果为null或空，返回"0"

**返回：**
- 格式：`parentSpanId.序号`
- 序号从1开始递增

### 辅助方法

#### getDepth(String spanId)

获取SpanId的深度。

```java
int depth = SpanIdGenerator.getDepth("0.2.1");  // 3
```

#### getParentSpanId(String spanId)

获取父SpanId。

```java
String parent = SpanIdGenerator.getParentSpanId("0.2.1");  // "0.2"
String root = SpanIdGenerator.getParentSpanId("0");  // null
```

### 管理方法

#### clear()

清理所有计数器。

```java
SpanIdGenerator.clear();  // 清理，下一个子节点从1开始
```

#### cleanup(String spanId)

清理指定SpanId的计数器。

```java
SpanIdGenerator.cleanup("0.2");  // 清理0.2的子节点计数器
```

## 典型使用场景

### 1. HTTP请求链路

```java
// 请求进入
TraceContext.startTrace();  // SpanId: "0"

// 调用服务A
TraceContext.continueSpan();  // SpanId: "0.1"
// ... 调用服务A ...
TraceContext.endSpan();  // 恢复 SpanId: "0"

// 调用服务B
TraceContext.continueSpan();  // SpanId: "0.2"
// ... 调用服务B ...
TraceContext.endSpan();  // 恢复 SpanId: "0"

// 请求结束
TraceContext.endTrace();
```

### 2. RPC调用链路

```java
// 客户端
String parentSpanId = TraceContext.getSpanId();  // "0"
String childSpanId = SpanIdGenerator.generateChild(parentSpanId);  // "0.1"

// 发送RPC请求（携带traceId和childSpanId）
rpcRequest.setHeader("X-Trace-Id", traceId);
rpcRequest.setHeader("X-Span-Id", childSpanId);

// 服务端
String traceId = request.getHeader("X-Trace-Id");
String spanId = request.getHeader("X-Span-Id");
TraceContext.setTraceId(traceId);
TraceContext.setSpanId(spanId);  // 使用客户端传递的SpanId
```

### 3. 并行调用

```java
String root = TraceContext.getSpanId();  // "0"

// 并行调用多个服务
CompletableFuture<String> future1 = CompletableFuture.supplyAsync(() -> {
    String childSpanId = SpanIdGenerator.generateChild(root);  // "0.1"
    TraceContext.setSpanId(childSpanId);
    // 调用服务1
    return result1;
});

CompletableFuture<String> future2 = CompletableFuture.supplyAsync(() -> {
    String childSpanId = SpanIdGenerator.generateChild(root);  // "0.2"
    TraceContext.setSpanId(childSpanId);
    // 调用服务2
    return result2;
});
```

## 常见问题

### 1. SpanId不连续

**原因：** 并发调用导致计数器竞争

**解决：** 使用线程安全的ConcurrentHashMap + AtomicLong

**示例：**
```
期望: 0.1, 0.2, 0.3
实际: 0.1, 0.3, 0.2 (并发时可能乱序，但数值唯一)
```

### 2. SpanId过长

**场景：** 深度嵌套调用

**示例：**
```
0.1.1.1.1.1.1.1.1.1
```

**建议：** 
- 限制嵌套深度（建议<10层）
- 定期清理计数器

### 3. 内存泄漏

**原因：** childCounters持续增长

**解决：** 定期调用cleanup或clear

```java
// 清理过期SpanId
SpanIdGenerator.cleanup(spanId);

// 或定期全量清理
if (needCleanup) {
    SpanIdGenerator.clear();
}
```

## 与其他系统集成

### Zipkin/Sleuth

**格式差异：**
- Zipkin: 16位十六进制（如：`a1b2c3d4e5f67890`）
- 本系统: 点分隔层级（如：`0.2.1`）

**兼容方案：**
```java
// 转换为Zipkin格式
String zipkinSpanId = convertToZipkin(spanId);

// 从Zipkin格式转换
String hierarchicalSpanId = convertFromZipkin(zipkinSpanId);
```

### Jaeger

Jaeger使用类似的层级格式，可以直接兼容。

## 性能考虑

### 时间复杂度

- `generateChild()`: O(1) - ConcurrentHashMap查找 + AtomicLong递增
- `getDepth()`: O(n) - n为SpanId长度
- `getParentSpanId()`: O(n) - 字符串截取

### 空间复杂度

- 每个父节点一个AtomicLong计数器
- 最坏情况：O(节点数)

### 并发性能

- 无锁设计（使用ConcurrentHashMap + AtomicLong）
- 线程安全
- 高并发场景下性能优异

## 测试验证

运行完整测试：

```bash
mvn test -Dtest=SpanIdGeneratorRuleTest
```

测试覆盖：
- ✅ 根节点格式
- ✅ 子节点格式
- ✅ 顺序递增
- ✅ 嵌套层级
- ✅ 示例链路树
- ✅ 深度计算
- ✅ 父节点提取
- ✅ 空值处理
- ✅ 并行分支
- ✅ 唯一性验证

## 总结

SpanId生成规则的核心特点：

✅ **层级清晰** - 通过点分隔直观表示调用深度  
✅ **关系明确** - 可从SpanId直接推导父子关系  
✅ **顺序保持** - 同级按调用顺序递增  
✅ **全局唯一** - 同一TraceId下唯一标识调用  
✅ **树结构完整** - 可重建完整调用树  
✅ **并发安全** - 无锁设计，线程安全  
✅ **性能优异** - O(1)生成，O(n)辅助操作  
