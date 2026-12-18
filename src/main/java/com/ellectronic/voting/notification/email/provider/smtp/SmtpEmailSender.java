package com.ellectronic.voting.notification.email.provider.smtp;

import com.ellectronic.voting.notification.email.model.EmailMessage;
import com.ellectronic.voting.notification.email.sender.EmailSender;
import jakarta.mail.internet.InternetAddress;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class SmtpEmailSender implements EmailSender {

  private final JavaMailSender javaMailSender;
  private final String fromAddress;
  private final String senderName;

  public SmtpEmailSender(
    JavaMailSender javaMailSender,
    @Value("${app.mail.from:noreply@student-vote.local}") String fromAddress,
    @Value("${app.mail.sender-name:Student Vote}") String senderName
  ) {
    this.javaMailSender = javaMailSender;
    this.fromAddress = fromAddress;
    this.senderName = senderName;
  }

  @Override
  public void send(EmailMessage message) {
    javaMailSender.send(mimeMessage -> {
      MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, false, "UTF-8");
      helper.setFrom(new InternetAddress(fromAddress, senderName, "UTF-8"));
      helper.setTo(message.recipient());
      helper.setSubject(message.subject());
      helper.setText(message.body(), message.html());
    });
  }
}
