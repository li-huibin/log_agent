package com.logagent.trace;

import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class SpanIdGeneratorTest {
    
    @Before
    public void setUp() {
        SpanIdGenerator.clear();
    }
    
    @Test
    public void testGenerateRoot() {
        String rootSpanId = SpanIdGenerator.generateRoot();
        assertEquals("Root SpanId should be '0'", "0", rootSpanId);
    }
    
    @Test
    public void testGenerateChild_FirstLevel() {
        String parentSpanId = "0";
        
        String child1 = SpanIdGenerator.generateChild(parentSpanId);
        String child2 = SpanIdGenerator.generateChild(parentSpanId);
        String child3 = SpanIdGenerator.generateChild(parentSpanId);
        
        assertEquals("First child of 0 should be 0.1", "0.1", child1);
        assertEquals("Second child of 0 should be 0.2", "0.2", child2);
        assertEquals("Third child of 0 should be 0.3", "0.3", child3);
    }
    
    @Test
    public void testGenerateChild_SecondLevel() {
        String parentSpanId = "0.2";
        
        String child1 = SpanIdGenerator.generateChild(parentSpanId);
        String child2 = SpanIdGenerator.generateChild(parentSpanId);
        
        assertEquals("First child of 0.2 should be 0.2.1", "0.2.1", child1);
        assertEquals("Second child of 0.2 should be 0.2.2", "0.2.2", child2);
    }
    
    @Test
    public void testGenerateChild_MultipleLevels() {
        String root = "0";
        String child1 = SpanIdGenerator.generateChild(root);
        String child2 = SpanIdGenerator.generateChild(root);
        
        String grandchild1 = SpanIdGenerator.generateChild(child2);
        String grandchild2 = SpanIdGenerator.generateChild(child2);
        
        assertEquals("0.1", child1);
        assertEquals("0.2", child2);
        assertEquals("0.2.1", grandchild1);
        assertEquals("0.2.2", grandchild2);
    }
    
    @Test
    public void testGetDepth() {
        assertEquals("Depth of '0' should be 1", 1, SpanIdGenerator.getDepth("0"));
        assertEquals("Depth of '0.1' should be 2", 2, SpanIdGenerator.getDepth("0.1"));
        assertEquals("Depth of '0.2.1' should be 3", 3, SpanIdGenerator.getDepth("0.2.1"));
        assertEquals("Depth of '0.2.1.3' should be 4", 4, SpanIdGenerator.getDepth("0.2.1.3"));
    }
    
    @Test
    public void testGetParentSpanId() {
        assertNull("Parent of '0' should be null", SpanIdGenerator.getParentSpanId("0"));
        assertEquals("Parent of '0.1' should be '0'", "0", SpanIdGenerator.getParentSpanId("0.1"));
        assertEquals("Parent of '0.2.1' should be '0.2'", "0.2", SpanIdGenerator.getParentSpanId("0.2.1"));
        assertEquals("Parent of '0.2.1.3' should be '0.2.1'", "0.2.1", SpanIdGenerator.getParentSpanId("0.2.1.3"));
    }
    
    @Test
    public void testSimulateDistributedTrace() {
        String rootSpanId = SpanIdGenerator.generateRoot();
        assertEquals("0", rootSpanId);
        
        String spanB = SpanIdGenerator.generateChild(rootSpanId);
        String spanC = SpanIdGenerator.generateChild(rootSpanId);
        String spanD = SpanIdGenerator.generateChild(rootSpanId);
        
        assertEquals("0.1", spanB);
        assertEquals("0.2", spanC);
        assertEquals("0.3", spanD);
        
        String spanE = SpanIdGenerator.generateChild(spanC);
        String spanF = SpanIdGenerator.generateChild(spanC);
        
        assertEquals("0.2.1", spanE);
        assertEquals("0.2.2", spanF);
        
        assertEquals(1, SpanIdGenerator.getDepth(rootSpanId));
        assertEquals(2, SpanIdGenerator.getDepth(spanB));
        assertEquals(2, SpanIdGenerator.getDepth(spanC));
        assertEquals(2, SpanIdGenerator.getDepth(spanD));
        assertEquals(3, SpanIdGenerator.getDepth(spanE));
        assertEquals(3, SpanIdGenerator.getDepth(spanF));
        
        assertNull(SpanIdGenerator.getParentSpanId(rootSpanId));
        assertEquals(rootSpanId, SpanIdGenerator.getParentSpanId(spanB));
        assertEquals(rootSpanId, SpanIdGenerator.getParentSpanId(spanC));
        assertEquals(rootSpanId, SpanIdGenerator.getParentSpanId(spanD));
        assertEquals(spanC, SpanIdGenerator.getParentSpanId(spanE));
        assertEquals(spanC, SpanIdGenerator.getParentSpanId(spanF));
    }
    
    @Test
    public void testTraceContextIntegration() {
        SpanIdGenerator.clear();
        TraceContext.startTrace();
        
        String traceId = TraceContext.getTraceId();
        String spanId = TraceContext.getSpanId();
        
        assertNotNull("TraceId should not be null", traceId);
        assertEquals("Root SpanId should be '0'", "0", spanId);
        
        TraceContext.continueSpan();
        String childSpanId = TraceContext.getSpanId();
        String parentSpanId = TraceContext.getParentSpanId();
        
        assertTrue("Child SpanId should start with '0.'", childSpanId.startsWith("0."));
        assertEquals("Parent should be root span", "0", parentSpanId);
        
        TraceContext.clear();
    }
    
    @Test
    public void testGenerateChild_WithNullParent() {
        String child = SpanIdGenerator.generateChild(null);
        assertEquals("Should return root when parent is null", "0", child);
    }
    
    @Test
    public void testGenerateChild_WithEmptyParent() {
        String child = SpanIdGenerator.generateChild("");
        assertEquals("Should return root when parent is empty", "0", child);
    }
}
