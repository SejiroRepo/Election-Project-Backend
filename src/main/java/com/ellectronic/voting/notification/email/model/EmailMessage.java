package com.ellectronic.voting.notification.email.model;

public record EmailMessage(
  String recipient,
  String subject,
  String body,
  boolean html
) {
}
