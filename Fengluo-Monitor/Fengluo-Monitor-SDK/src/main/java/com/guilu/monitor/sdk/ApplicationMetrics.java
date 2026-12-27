package com.guilu.monitor.sdk;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.AllArgsConstructor;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.core.env.Environment;

import java.net.InetAddress;
import java.net.UnknownHostException;

@AllArgsConstructor
public final class ApplicationMetrics implements MeterRegistryCustomizer<MeterRegistry> {

    private final Environment env;

    @Override
    public void customize(MeterRegistry registry) {
        try {
            String app = env.getProperty("spring.application.name", "unknown");
            String port = env.getProperty("server.port", "unknown");
            String ip = InetAddress.getLocalHost().getHostAddress();
            registry.config().commonTags(
                    "application", app,
                    "ip", ip,
                    "port", port
            );
        } catch (UnknownHostException e) {
            throw new RuntimeException(e);
        }
    }
}