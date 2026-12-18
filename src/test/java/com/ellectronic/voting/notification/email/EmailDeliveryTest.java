package com.ellectronic.voting.notification.email;

import com.ellectronic.voting.notification.email.model.EmailMessage;
import com.ellectronic.voting.notification.email.queue.EmailJob;
import com.ellectronic.voting.notification.email.queue.EmailJobProcessor;
import com.ellectronic.voting.notification.email.queue.EmailQueueService;
import com.ellectronic.voting.notification.email.sender.EmailSender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mock;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.UUID;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@ExtendWith(MockitoExtension.class)
class EmailJobProcessorTest {

  @Mock private EmailSender emailSender;
  @Mock private ThreadPoolTaskExecutor emailExecutor;
  @Mock private EmailJobProcessor mockedProcessor;

  @Test
  void queueSubmissionRunsInTheBackgroundExecutor() {
    EmailQueueService queueService = new EmailQueueService(emailExecutor, mockedProcessor);
    EmailMessage message = new EmailMessage(
      "student@example.com",
      "Student account approved",
      "Your account was approved.",
      false
    );

    doAnswer(invocation -> {
      Runnable task = invocation.getArgument(0);
      task.run();
      return null;
    }).when(emailExecutor).execute(any(Runnable.class));

    queueService.submit(message, "STUDENT_ACCOUNT_APPROVED:test");

    verify(emailExecutor).execute(any(Runnable.class));
    verify(mockedProcessor).process(any(EmailJob.class));
  }

  @Test
  void retriesFailuresWithABoundedAttemptCount() {
    EmailJobProcessor processor = new EmailJobProcessor(emailSender, 3);
    EmailJob job = new EmailJob(
      UUID.randomUUID(),
      new EmailMessage("student@example.com", "Subject", "Body", false),
      "STUDENT_APPROVED"
    );
    doThrow(new RuntimeException("SMTP unavailable"))
      .when(emailSender)
      .send(job.message());

    processor.process(job);

    verify(emailSender, times(3)).send(job.message());
  }

  @Test
  void successfulSendStopsAfterOneAttempt() {
    EmailJobProcessor processor = new EmailJobProcessor(emailSender, 3);
    EmailJob job = new EmailJob(
      UUID.randomUUID(),
      new EmailMessage("student@example.com", "Subject", "Body", false),
      "CONTESTANT_APPROVED"
    );

    processor.process(job);

    verify(emailSender).send(job.message());
  }
}
