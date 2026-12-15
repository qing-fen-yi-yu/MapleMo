package com.guilu.config;

import com.guilu.DynamicThreadPool.DynamicPool;
import com.guilu.annotation.DynamicThreadPool;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class MailExecutorConfig {
    @DynamicThreadPool
    private final ExecutorService executor = Executors.newFixedThreadPool(10);
}
