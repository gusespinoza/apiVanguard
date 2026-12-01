package com.vanguard.wsvanguard.config;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SftpOutboxSchedulerConfiguration {

    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService sftpOutboxRetryExecutor() {
        return Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "sftp-outbox-retry");
            thread.setDaemon(true);
            return thread;
        });
    }
}
