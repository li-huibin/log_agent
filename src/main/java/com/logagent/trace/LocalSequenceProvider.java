package com.logagent.trace;

import java.util.concurrent.atomic.AtomicInteger;

public class LocalSequenceProvider implements SequenceProvider {
    private static final int SEQUENCE_START = 1000;
    private static final int SEQUENCE_END = 9000;
    
    private final AtomicInteger sequence = new AtomicInteger(SEQUENCE_START);
    
    @Override
    public int getNextSequence() {
        int current = sequence.getAndIncrement();
        if (current > SEQUENCE_END) {
            synchronized (this) {
                current = sequence.get();
                if (current > SEQUENCE_END) {
                    sequence.set(SEQUENCE_START);
                    current = SEQUENCE_START;
                } else {
                    current = sequence.getAndIncrement();
                }
            }
        }
        return current;
    }
    
    @Override
    public boolean isAvailable() {
        return true;
    }
}
