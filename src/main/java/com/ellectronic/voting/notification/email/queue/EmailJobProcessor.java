package com.ellectronic.voting.notification.email.queue;

import com.ellectronic.voting.notification.email.sender.EmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EmailJobProcessor {

  private static final Logger log = LoggerFactory.getLogger(EmailJobProcessor.class);

  private final EmailSender emailSender;
  private final int maxAttempts;

  public EmailJobProcessor(
    EmailSender emailSender,
    @Value("${app.mail.retry.max-attempts:3}") int maxAttempts
  ) {
    this.emailSender = emailSender;
    this.maxAttempts = Math.max(1, maxAttempts);
  }

  public void process(EmailJob job) {
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        emailSender.send(job.message());
        log.info("Email delivery completed for event {}", job.eventKey());
        return;
      } catch (RuntimeException exception) {
        log.warn("Email delivery attempt {} of {} failed for event {}",
          attempt, maxAttempts, job.eventKey(), exception);
      }
    }
    log.error("Email delivery exhausted after {} attempts for event {}",
      maxAttempts, job.eventKey());
  }
}
