package com.fanpay.events;

public enum FanpayEventType {

  USER_REGISTERED("UserRegistered", FanpayKafkaTopics.USER_REGISTERED),
  DEPOSIT_COMPLETED("DepositCompleted", FanpayKafkaTopics.DEPOSIT_COMPLETED),
  DEPOSIT_FAILED("DepositFailed", FanpayKafkaTopics.DEPOSIT_FAILED),
  TRANSFER_COMPLETED("TransferCompleted", FanpayKafkaTopics.TRANSFER_COMPLETED),
  TRANSFER_FAILED("TransferFailed", FanpayKafkaTopics.TRANSFER_FAILED);

  private final String eventType;
  private final String topic;

  FanpayEventType(String eventType, String topic) {
    this.eventType = eventType;
    this.topic = topic;
  }

  public String eventType() {
    return eventType;
  }

  public String topic() {
    return topic;
  }

  public static FanpayEventType fromEventType(String eventType) {
    for (FanpayEventType type : values()) {
      if (type.eventType.equals(eventType)) {
        return type;
      }
    }
    throw new IllegalArgumentException("Unknown event type: " + eventType);
  }
}
