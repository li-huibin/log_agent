package com.logagent.transformer;

import net.bytebuddy.asm.Advice;

public class Log4j2Advice {
    @Advice.OnMethodEnter
    public static void onLogEnter(@Advice.Argument(value = 0) Object event) {
        try {
            Log4j2Interceptor.onLog(event);
        } catch (Exception e) {
        }
    }
}
