package com.ellectronic.voting.notification.email.service;

import com.ellectronic.voting.notification.email.model.EmailMessage;
import com.ellectronic.voting.notification.event.PasswordResetRequestedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Component
public class PasswordResetEmailContentBuilder {

  private static final String SUBJECT = "Password Reset Request";

  private final String resetUrlBase;

  public PasswordResetEmailContentBuilder(
    @Value("${app.password-reset.reset-url-base}") String resetUrlBase
  ) {
    this.resetUrlBase = Objects.requireNonNull(resetUrlBase, "Password reset URL must be configured.").trim();
    if (this.resetUrlBase.isBlank()) {
      throw new IllegalArgumentException("Password reset URL must be configured.");
    }
  }

  public EmailMessage build(PasswordResetRequestedEvent event) {
    String greeting = (event.recipientFirstName() == null || event.recipientFirstName().isBlank())
      ? "Hello,"
      : "Hello " + event.recipientFirstName().trim() + ",";

    String encodedToken = URLEncoder.encode(event.rawResetToken(), StandardCharsets.UTF_8);
    String separator = resetUrlBase.contains("?") ? "&" : "?";
    String resetLink = resetUrlBase + separator + "token=" + encodedToken;

    String body = greeting + "\n\n"
      + "We received a request to reset the password for your Student Vote account.\n\n"
      + "Use the link below to reset your password:\n"
      + resetLink + "\n\n"
      + "Reset token: " + event.rawResetToken() + "\n\n"
      + "This password reset request will expire in " + event.expirationMinutes()
      + " minutes and can only be used once.\n\n"
      + "If you did not request a password reset, you can safely ignore this email.\n\n"
      + "Student Vote";

    return new EmailMessage(
      event.recipientEmail(),
      SUBJECT,
      body,
      false
    );
  }
}
