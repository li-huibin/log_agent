package com.logagent.collector;

import com.logagent.infrastructure.AgentLogger;
import com.logagent.model.LogEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

public class LogQueue {
    private final BlockingQueue<LogEvent> queue;
    private final int capacity;
    private final AtomicLong droppedCount = new AtomicLong(0);

    public LogQueue(int capacity) {
        this.capacity = capacity;
        this.queue = new ArrayBlockingQueue<>(capacity);
    }

    public boolean offer(LogEvent event) {
        if (event == null) {
            return false;
        }

        boolean result = queue.offer(event);
        if (!result) {
            droppedCount.incrementAndGet();
        }
        return result;
    }

    public List<LogEvent> drain(int maxCount) {
        List<LogEvent> events = new ArrayList<>(maxCount);
        queue.drainTo(events, maxCount);
        return events;
    }

    public long getDroppedCount() {
        return droppedCount.get();
    }

    public int size() {
        return queue.size();
    }

    public void shutdown() {
        AgentLogger.info("LogQueue shutdown, remaining: " + queue.size());
    }
}
