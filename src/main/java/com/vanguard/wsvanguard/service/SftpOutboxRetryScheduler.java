package com.vanguard.wsvanguard.service;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SftpOutboxRetryScheduler implements InitializingBean {

    private static final Logger LOGGER = LoggerFactory.getLogger(SftpOutboxRetryScheduler.class);

    @Autowired
    private ScheduledExecutorService sftpOutboxRetryExecutor;

    @Autowired
    private SftpOutboxService sftpOutboxService;

    @Override
    public void afterPropertiesSet() {
        sftpOutboxRetryExecutor.scheduleWithFixedDelay(() -> {
            try {
                sftpOutboxService.reintentarPendientes();
            } catch (Exception e) {
                LOGGER.error("Falló la ejecución del ciclo de reintentos SFTP.", e);
            }
        }, 1, 1, TimeUnit.MINUTES);
    }
}
