package com.fanpay.notification.push;

import java.util.List;

import org.springframework.stereotype.Component;

import com.fanpay.notification.content.NotificationContent;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class MockPushProvider implements PushProvider {

  @Override
  public void send(List<DeviceToken> tokens, NotificationContent content) {
    log.info("MOCK PUSH title={} tokens={} deepLink={}",
      content.title(), tokens.size(), content.deepLink());
  }
}
