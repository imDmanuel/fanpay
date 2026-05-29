package com.fanpay.notification.email;

public interface EmailProvider {
  void send(EmailMessage payload);
}
