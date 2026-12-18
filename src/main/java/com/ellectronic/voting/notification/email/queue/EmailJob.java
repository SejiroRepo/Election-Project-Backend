package com.ellectronic.voting.notification.email.queue;

import com.ellectronic.voting.notification.email.model.EmailMessage;

import java.util.UUID;

public record EmailJob(
  UUID id,
  EmailMessage message,
  String eventKey
) {
}
