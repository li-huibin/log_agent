package com.logagent.transformer;

import com.logagent.config.AgentConfig;
import com.logagent.infrastructure.AgentLogger;
import net.bytebuddy.agent.builder.AgentBuilder;
import net.bytebuddy.asm.Advice;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.matcher.ElementMatchers;
import net.bytebuddy.utility.JavaModule;

import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;

public class TransformerRegistry {
    private final AgentConfig config;

    public TransformerRegistry(AgentConfig config) {
        this.config = config;
    }

    public void register(Instrumentation instrumentation) {
        AgentBuilder builder = new AgentBuilder.Default()
                .with(AgentBuilder.RedefinitionStrategy.RETRANSFORMATION)
                .with(AgentBuilder.DescriptionStrategy.Default.HYBRID)
                .with(AgentBuilder.LocationStrategy.ForClassLoader.STRONG);
        
        builder = registerLogbackTransformer(builder);
        builder = registerLog4j2Transformer(builder);
        
        builder.with(new AgentBuilder.Listener() {
            @Override
            public void onDiscovery(String typeName, ClassLoader classLoader, JavaModule module, boolean loaded) {
            }

            @Override
            public void onTransformation(TypeDescription typeDescription, ClassLoader classLoader, JavaModule module, boolean loaded, DynamicType dynamicType) {
                String typeName = typeDescription.getName();
                if (typeName.equals("ch.qos.logback.classic.Logger")) {
                    AgentLogger.info("Logback interceptor installed - capturing logs from Logback framework");
                } else if (typeName.equals("org.apache.logging.log4j.core.Logger")) {
                    AgentLogger.info("Log4j2 interceptor installed - capturing logs from Log4j2 framework");
                } else {
                    AgentLogger.info("Transformed: " + typeName);
                }
            }

            @Override
            public void onIgnored(TypeDescription typeDescription, ClassLoader classLoader, JavaModule module, boolean loaded) {
            }

            @Override
            public void onError(String typeName, ClassLoader classLoader, JavaModule module, boolean loaded, Throwable throwable) {
                AgentLogger.error("Failed to transform: " + typeName, throwable);
            }

            @Override
            public void onComplete(String typeName, ClassLoader classLoader, JavaModule module, boolean loaded) {
            }
        }).installOn(instrumentation);
    }
    
    private AgentBuilder registerLogbackTransformer(AgentBuilder builder) {
        return builder
                .type(ElementMatchers.named("ch.qos.logback.classic.Logger"))
                .transform(new AgentBuilder.Transformer() {
                    @Override
                    public DynamicType.Builder<?> transform(DynamicType.Builder<?> builder, TypeDescription typeDescription, ClassLoader classLoader, JavaModule module, ProtectionDomain protectionDomain) {
                        return builder.visit(Advice.to(LogbackAdvice.class)
                                .on(ElementMatchers.named("callAppenders")
                                        .and(ElementMatchers.takesArguments(1))));
                    }
                });
    }
    
    private AgentBuilder registerLog4j2Transformer(AgentBuilder builder) {
        return builder
                .type(ElementMatchers.named("org.apache.logging.log4j.core.Logger"))
                .transform(new AgentBuilder.Transformer() {
                    @Override
                    public DynamicType.Builder<?> transform(DynamicType.Builder<?> builder, TypeDescription typeDescription, ClassLoader classLoader, JavaModule module, ProtectionDomain protectionDomain) {
                        return builder.visit(Advice.to(Log4j2Advice.class)
                                .on(ElementMatchers.named("log")
                                        .and(ElementMatchers.takesArguments(1))));
                    }
                });
    }
}
