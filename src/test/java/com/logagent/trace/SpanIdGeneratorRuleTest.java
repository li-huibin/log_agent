package com.logagent.trace;

import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class SpanIdGeneratorRuleTest {
    
    @Before
    public void setUp() {
        SpanIdGenerator.clear();
    }
    
    @Test
    public void testRootNodeFormat() {
        String root = SpanIdGenerator.generateRoot();
        assertEquals("根节点应该是'0'", "0", root);
    }
    
    @Test
    public void testFirstChildFormat() {
        String parent = "0";
        String child = SpanIdGenerator.generateChild(parent);
        assertEquals("第一个子节点应该是'0.1'", "0.1", child);
    }
    
    @Test
    public void testSequentialChildren() {
        String parent = "0";
        
        String child1 = SpanIdGenerator.generateChild(parent);
        String child2 = SpanIdGenerator.generateChild(parent);
        String child3 = SpanIdGenerator.generateChild(parent);
        
        assertEquals("第一个子节点", "0.1", child1);
        assertEquals("第二个子节点", "0.2", child2);
        assertEquals("第三个子节点", "0.3", child3);
    }
    
    @Test
    public void testNestedChildren() {
        String root = SpanIdGenerator.generateRoot();
        String child1 = SpanIdGenerator.generateChild(root);
        String child2 = SpanIdGenerator.generateChild(root);
        
        String grandchild1 = SpanIdGenerator.generateChild(child2);
        String grandchild2 = SpanIdGenerator.generateChild(child2);
        
        assertEquals("根节点", "0", root);
        assertEquals("第一层子节点1", "0.1", child1);
        assertEquals("第一层子节点2", "0.2", child2);
        assertEquals("第二层子节点1（0.2的子节点）", "0.2.1", grandchild1);
        assertEquals("第二层子节点2（0.2的子节点）", "0.2.2", grandchild2);
    }
    
    @Test
    public void testExampleCallTree() {
        String systemA = SpanIdGenerator.generateRoot();
        assertEquals("系统A接收用户请求", "0", systemA);
        
        String systemB = SpanIdGenerator.generateChild(systemA);
        String systemC = SpanIdGenerator.generateChild(systemA);
        String systemD = SpanIdGenerator.generateChild(systemA);
        
        assertEquals("调用系统B", "0.1", systemB);
        assertEquals("调用系统C", "0.2", systemC);
        assertEquals("调用系统D", "0.3", systemD);
        
        String systemE = SpanIdGenerator.generateChild(systemC);
        String systemF = SpanIdGenerator.generateChild(systemC);
        
        assertEquals("调用系统E", "0.2.1", systemE);
        assertEquals("调用系统F", "0.2.2", systemF);
    }
    
    @Test
    public void testDepthCalculation() {
        assertEquals("'0'的深度", 1, SpanIdGenerator.getDepth("0"));
        assertEquals("'0.1'的深度", 2, SpanIdGenerator.getDepth("0.1"));
        assertEquals("'0.2.1'的深度", 3, SpanIdGenerator.getDepth("0.2.1"));
        assertEquals("'0.2.2.1'的深度", 4, SpanIdGenerator.getDepth("0.2.2.1"));
    }
    
    @Test
    public void testParentExtraction() {
        assertNull("'0'没有父节点", SpanIdGenerator.getParentSpanId("0"));
        assertEquals("'0.1'的父节点", "0", SpanIdGenerator.getParentSpanId("0.1"));
        assertEquals("'0.2.1'的父节点", "0.2", SpanIdGenerator.getParentSpanId("0.2.1"));
        assertEquals("'0.2.2.1'的父节点", "0.2.2", SpanIdGenerator.getParentSpanId("0.2.2.1"));
    }
    
    @Test
    public void testConsistencyAcrossMultipleCalls() {
        SpanIdGenerator.clear();
        
        for (int round = 0; round < 3; round++) {
            SpanIdGenerator.clear();
            
            String root = SpanIdGenerator.generateRoot();
            String child1 = SpanIdGenerator.generateChild(root);
            String child2 = SpanIdGenerator.generateChild(root);
            String child3 = SpanIdGenerator.generateChild(root);
            
            assertEquals("轮次" + round + ": 根节点", "0", root);
            assertEquals("轮次" + round + ": 子节点1", "0.1", child1);
            assertEquals("轮次" + round + ": 子节点2", "0.2", child2);
            assertEquals("轮次" + round + ": 子节点3", "0.3", child3);
        }
    }
    
    @Test
    public void testNullParentHandling() {
        String result = SpanIdGenerator.generateChild(null);
        assertEquals("null父节点应返回根节点", "0", result);
    }
    
    @Test
    public void testEmptyParentHandling() {
        String result = SpanIdGenerator.generateChild("");
        assertEquals("空父节点应返回根节点", "0", result);
    }
    
    @Test
    public void testDeepNesting() {
        String level1 = SpanIdGenerator.generateChild("0");
        String level2 = SpanIdGenerator.generateChild(level1);
        String level3 = SpanIdGenerator.generateChild(level2);
        String level4 = SpanIdGenerator.generateChild(level3);
        
        assertEquals("深度嵌套第1层", "0.1", level1);
        assertEquals("深度嵌套第2层", "0.1.1", level2);
        assertEquals("深度嵌套第3层", "0.1.1.1", level3);
        assertEquals("深度嵌套第4层", "0.1.1.1.1", level4);
    }
    
    @Test
    public void testParallelBranches() {
        SpanIdGenerator.clear();
        
        String branch1 = SpanIdGenerator.generateChild("0");
        String branch1_1 = SpanIdGenerator.generateChild(branch1);
        String branch1_2 = SpanIdGenerator.generateChild(branch1);
        
        String branch2 = SpanIdGenerator.generateChild("0");
        String branch2_1 = SpanIdGenerator.generateChild(branch2);
        
        String branch3 = SpanIdGenerator.generateChild("0");
        
        assertEquals("分支1", "0.1", branch1);
        assertEquals("分支1.1", "0.1.1", branch1_1);
        assertEquals("分支1.2", "0.1.2", branch1_2);
        assertEquals("分支2", "0.2", branch2);
        assertEquals("分支2.1", "0.2.1", branch2_1);
        assertEquals("分支3", "0.3", branch3);
    }
    
    @Test
    public void testSpanIdUniqueness() {
        java.util.Set<String> spanIds = new java.util.HashSet<>();
        
        String root = SpanIdGenerator.generateRoot();
        spanIds.add(root);
        
        for (int i = 0; i < 10; i++) {
            String child = SpanIdGenerator.generateChild(root);
            spanIds.add(child);
            
            for (int j = 0; j < 5; j++) {
                String grandchild = SpanIdGenerator.generateChild(child);
                spanIds.add(grandchild);
            }
        }
        
        assertEquals("应生成61个唯一的SpanId", 61, spanIds.size());
    }
}
