package com.fanpay.notification.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class JavaMailEmailProvider implements EmailProvider {

  private final JavaMailSender mailSender;

  @Override
  @Retryable(
    retryFor = MailException.class,
    maxAttempts = 3,
    backoff = @Backoff(delay = 500, multiplier = 2)
  )
  public void send(EmailMessage payload) {
    SimpleMailMessage message = new SimpleMailMessage();
    message.setTo(payload.to());
    message.setSubject(payload.subject());
    message.setText(payload.body());

    mailSender.send(message);
    log.info("Email sent to {}", payload.to());
  }
}
