package com.ellectronic.voting.notification.email.queue;

import com.ellectronic.voting.notification.email.model.EmailMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

@Service
public class EmailQueueService {

  private static final Logger log = LoggerFactory.getLogger(EmailQueueService.class);

  private final ThreadPoolTaskExecutor emailExecutor;
  private final EmailJobProcessor processor;

  public EmailQueueService(
    @Qualifier("emailExecutor") ThreadPoolTaskExecutor emailExecutor,
    EmailJobProcessor processor
  ) {
    this.emailExecutor = emailExecutor;
    this.processor = processor;
  }

  public void submit(EmailMessage message, String eventKey) {
    EmailJob job = new EmailJob(UUID.randomUUID(), message, eventKey);
    try {
      emailExecutor.execute(() -> processor.process(job));
    } catch (RejectedExecutionException exception) {
      log.error("Email job queue rejected a job for event {}. Delivery was not scheduled.",
        eventKey, exception);
    }
  }
}
