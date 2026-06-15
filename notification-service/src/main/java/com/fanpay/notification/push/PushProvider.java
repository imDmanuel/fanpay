package com.fanpay.notification.push;

import java.util.List;

import com.fanpay.notification.content.NotificationContent;

public interface PushProvider {

  void send(List<DeviceToken> tokens, NotificationContent content);
}
