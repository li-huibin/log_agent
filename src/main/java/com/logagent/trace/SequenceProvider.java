package com.logagent.trace;

public interface SequenceProvider {
    int getNextSequence() throws Exception;
    boolean isAvailable();
}
