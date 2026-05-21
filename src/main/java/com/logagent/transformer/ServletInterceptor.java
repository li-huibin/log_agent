package com.logagent.transformer;

import com.logagent.infrastructure.AgentLogger;
import net.bytebuddy.agent.builder.AgentBuilder;
import net.bytebuddy.asm.Advice;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.matcher.ElementMatchers;
import net.bytebuddy.utility.JavaModule;

import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;

public class ServletInterceptor {
    
    public static void install(Instrumentation instrumentation) {
        new AgentBuilder.Default()
            .type(ElementMatchers.named("javax.servlet.http.HttpServlet"))
            .transform(new AgentBuilder.Transformer() {
                @Override
                public DynamicType.Builder<?> transform(DynamicType.Builder<?> builder, 
                                                        TypeDescription typeDescription,
                                                        ClassLoader classLoader, 
                                                        JavaModule module,
                                                        ProtectionDomain protectionDomain) {
                    return builder.visit(Advice.to(ServletAdvice.class)
                            .on(ElementMatchers.named("service")
                                    .and(ElementMatchers.takesArguments(2))));
                }
            })
            .with(new AgentBuilder.Listener() {
                @Override
                public void onDiscovery(String typeName, ClassLoader classLoader, JavaModule module, boolean loaded) {
                }

                @Override
                public void onTransformation(TypeDescription typeDescription, ClassLoader classLoader, JavaModule module, boolean loaded, DynamicType dynamicType) {
                    AgentLogger.info("Servlet interceptor installed on: " + typeDescription.getName());
                }

                @Override
                public void onIgnored(TypeDescription typeDescription, ClassLoader classLoader, JavaModule module, boolean loaded) {
                }

                @Override
                public void onError(String typeName, ClassLoader classLoader, JavaModule module, boolean loaded, Throwable throwable) {
                    AgentLogger.error("Failed to install servlet interceptor on: " + typeName, throwable);
                }

                @Override
                public void onComplete(String typeName, ClassLoader classLoader, JavaModule module, boolean loaded) {
                }
            })
            .installOn(instrumentation);
    }
}
