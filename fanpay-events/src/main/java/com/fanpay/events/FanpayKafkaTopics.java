package com.fanpay.events;

public final class FanpayKafkaTopics {

  public static final String USER_REGISTERED = "user.registered";
  public static final String DEPOSIT_COMPLETED = "deposit.completed";
  public static final String DEPOSIT_FAILED = "deposit.failed";
  public static final String TRANSFER_COMPLETED = "transfer.completed";
  public static final String TRANSFER_FAILED = "transfer.failed";

  private FanpayKafkaTopics() {
  }
}
