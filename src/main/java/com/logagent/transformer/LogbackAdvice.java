package com.logagent.transformer;

import net.bytebuddy.asm.Advice;

public class LogbackAdvice {
    @Advice.OnMethodEnter
    public static void onLogEnter(@Advice.Argument(value = 0) Object event) {
        try {
            LogbackInterceptor.onLog(event);
        } catch (Exception e) {
        }
    }
}
