package com.ellectronic.voting.notification.email.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@EnableAsync
public class EmailAsyncConfig {

  @Bean(name = "emailExecutor")
  public ThreadPoolTaskExecutor emailExecutor(
    @Value("${app.mail.executor.core-size:2}") int coreSize,
    @Value("${app.mail.executor.max-size:4}") int maxSize,
    @Value("${app.mail.executor.queue-capacity:100}") int queueCapacity
  ) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(Math.max(1, coreSize));
    executor.setMaxPoolSize(Math.max(1, maxSize));
    executor.setQueueCapacity(Math.max(1, queueCapacity));
    executor.setThreadNamePrefix("email-sender-");
    executor.setWaitForTasksToCompleteOnShutdown(true);
    executor.setAwaitTerminationSeconds(30);
    executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
    executor.initialize();
    return executor;
  }
}
