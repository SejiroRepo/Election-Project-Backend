package com.ellectronic.voting.notification.email.sender;

import com.ellectronic.voting.notification.email.model.EmailMessage;

public interface EmailSender {
  void send(EmailMessage message);
}
