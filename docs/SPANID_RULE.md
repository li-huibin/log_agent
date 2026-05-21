# SpanId生成规则说明

## 规则概述

SpanId代表本次调用在整个调用链路树中的位置，采用**点分隔的层级编号**方式。

## 生成规则

### 1. 根节点

- **SpanId**: `0`
- **含义**: 整个调用链路的起点（根节点）
- **场景**: 系统接收用户请求或外部调用时

```java
TraceContext.startTrace();
// SpanId = "0"
```

### 2. 子节点

- **格式**: `父SpanId.子序号`
- **子序号**: 在同一父节点下按调用顺序递增（1, 2, 3...）

```java
// 父SpanId = "0"
TraceContext.continueSpan(); // 第一次子调用 -> "0.1"
TraceContext.continueSpan(); // 第二次子调用 -> "0.2"
TraceContext.continueSpan(); // 第三次子调用 -> "0.3"
```

### 3. 嵌套调用

支持多层级嵌套，每层独立计数：

```java
TraceContext.startTrace();      // SpanId = "0"

TraceContext.continueSpan();    // SpanId = "0.1" (调用系统B)
TraceContext.endTrace();

TraceContext.continueSpan();    // SpanId = "0.2" (调用系统C)
    TraceContext.continueSpan(); // SpanId = "0.2.1" (C调用E)
    TraceContext.endTrace();
    
    TraceContext.continueSpan(); // SpanId = "0.2.2" (C调用F)
    TraceContext.endTrace();
TraceContext.endTrace();

TraceContext.continueSpan();    // SpanId = "0.3" (调用系统D)
TraceContext.endTrace();
```

## 链路树示例

### 调用场景

系统A接收请求，依次调用B、C、D，C又调用E、F：

```
系统A (SpanId: 0)
  ├── 调用系统B (SpanId: 0.1)
  ├── 调用系统C (SpanId: 0.2)
  │     ├── 调用系统E (SpanId: 0.2.1)
  │     └── 调用系统F (SpanId: 0.2.2)
  └── 调用系统D (SpanId: 0.3)
```

### 日志示例

| 系统 | 日志类型 | TraceId | SpanId |
|------|----------|---------|--------|
| A | MVC日志 | 0a1234 | 0 |
| A | RPC客户端(B) | 0a1234 | 0.1 |
| B | RPC服务端 | 0a1234 | 0.1 |
| A | RPC客户端(C) | 0a1234 | 0.2 |
| C | RPC服务端 | 0a1234 | 0.2 |
| C | RPC客户端(E) | 0a1234 | 0.2.1 |
| E | RPC服务端 | 0a1234 | 0.2.1 |
| C | RPC客户端(F) | 0a1234 | 0.2.2 |
| F | RPC服务端 | 0a1234 | 0.2.2 |
| A | RPC客户端(D) | 0a1234 | 0.3 |
| D | RPC服务端 | 0a1234 | 0.3 |

## 核心特性

### 1. 层级关系

```
深度 = 点号数量 + 1

示例：
"0"       -> 深度1（根节点）
"0.1"     -> 深度2
"0.2.1"   -> 深度3
"0.2.1.3" -> 深度4
```

### 2. 父子关系

```
父SpanId = 子SpanId去掉最后一段

示例：
子SpanId   父SpanId
"0.1"   -> "0"
"0.2.1" -> "0.2"
"0.2.2" -> "0.2"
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

## API说明

### SpanIdGenerator

```java
// 生成根SpanId
String root = SpanIdGenerator.generateRoot(); // "0"

// 生成子SpanId
String child1 = SpanIdGenerator.generateChild("0");    // "0.1"
String child2 = SpanIdGenerator.generateChild("0");    // "0.2"
String grandchild = SpanIdGenerator.generateChild("0.2"); // "0.2.1"

// 获取深度
int depth = SpanIdGenerator.getDepth("0.2.1"); // 3

// 获取父SpanId
String parent = SpanIdGenerator.getParentSpanId("0.2.1"); // "0.2"

// 清理计数器（测试用）
SpanIdGenerator.clear();
```

### TraceContext

```java
// 开始链路
TraceContext.startTrace();

// 获取当前SpanId
String spanId = TraceContext.getSpanId();

// 创建子Span
TraceContext.continueSpan();

// 获取父SpanId
String parentSpanId = TraceContext.getParentSpanId();

// 结束链路
TraceContext.endTrace();
```

## 与SOFATracer的兼容性

本实现与SOFATracer的SpanId生成规则完全兼容：

| 特性 | SOFATracer | 本实现 |
|------|-----------|--------|
| 根节点格式 | 0 | 0 |
| 子节点格式 | 父SpanId.序号 | 父SpanId.序号 |
| 序号起始 | 1 | 1 |
| 层级表示 | 点分隔 | 点分隔 |

## 实现细节

### 并发安全

使用`ConcurrentHashMap`存储每个父节点的子计数器：

```java
private static final ConcurrentHashMap<String, AtomicLong> childCounters;

// 为每个父节点维护独立的计数器
AtomicLong counter = childCounters.computeIfAbsent(parentSpanId, k -> new AtomicLong(0L));
```

### 性能优化

1. **无锁设计**: 使用`AtomicLong`实现无锁计数
2. **懒加载**: 计数器按需创建
3. **内存管理**: 支持定期清理过期计数器

### 线程安全

- `generateChild()`: 线程安全，可并发调用
- `childCounters`: 使用并发集合，支持多线程访问
- `AtomicLong`: 原子操作，无竞态条件

## 测试验证

参见 `SpanIdGeneratorTest.java`，包含：

- 根节点生成测试
- 多层级子节点测试
- 链路树模拟测试
- 深度和父节点计算测试
- 与TraceContext集成测试

## 最佳实践

### 1. 链路开始

```java
// 在请求入口处
TraceContext.startTrace();
try {
    // 处理请求
    processRequest();
} finally {
    TraceContext.endTrace();
}
```

### 2. 子调用

```java
// 在RPC调用前
TraceContext.continueSpan();
try {
    // RPC调用
    rpcCall();
} finally {
    TraceContext.endTrace();
}
```

### 3. SpanId传递

```java
// 客户端：将SpanId放入请求头
request.setHeader("X-Span-Id", TraceContext.getSpanId());

// 服务端：从请求头读取
String parentSpanId = request.getHeader("X-Span-Id");
TraceContext.setSpanId(parentSpanId);
```

## 注意事项

1. **必须调用endTrace()**: 避免上下文泄漏
2. **避免跨线程传递**: TraceContext基于ThreadLocal
3. **定期清理**: 长时间运行应清理计数器
4. **测试清理**: 测试用例应调用`SpanIdGenerator.clear()`
