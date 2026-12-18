package com.ellectronic.voting.notification.email.provider.smtp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
public class SmtpEmailConfig {

  @Bean
  public JavaMailSender javaMailSender(
    @Value("${spring.mail.host:}") String host,
    @Value("${spring.mail.port:587}") int port,
    @Value("${spring.mail.username:}") String username,
    @Value("${spring.mail.password:}") String password,
    @Value("${spring.mail.properties.mail.smtp.auth:true}") boolean smtpAuth,
    @Value("${spring.mail.properties.mail.smtp.starttls.enable:true}") boolean startTls,
    @Value("${spring.mail.properties.mail.smtp.connectiontimeout:5000}") int connectionTimeout,
    @Value("${spring.mail.properties.mail.smtp.timeout:5000}") int readTimeout,
    @Value("${spring.mail.properties.mail.smtp.writetimeout:5000}") int writeTimeout
  ) {
    JavaMailSenderImpl sender = new JavaMailSenderImpl();
    sender.setHost(host);
    sender.setPort(port);
    if (!username.isBlank()) {
      sender.setUsername(username);
    }
    if (!password.isBlank()) {
      sender.setPassword(password);
    }

    Properties properties = sender.getJavaMailProperties();
    properties.put("mail.smtp.auth", Boolean.toString(smtpAuth));
    properties.put("mail.smtp.starttls.enable", Boolean.toString(startTls));
    properties.put("mail.smtp.connectiontimeout", Integer.toString(connectionTimeout));
    properties.put("mail.smtp.timeout", Integer.toString(readTimeout));
    properties.put("mail.smtp.writetimeout", Integer.toString(writeTimeout));
    return sender;
  }
}
