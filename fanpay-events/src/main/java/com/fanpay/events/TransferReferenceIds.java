package com.fanpay.events;

import java.util.UUID;

public final class TransferReferenceIds {

  private static final String SENT_SUFFIX = ":sent";
  private static final String RECEIVED_SUFFIX = ":received";

  private TransferReferenceIds() {
  }

  public static String sent(UUID transferId) {
    return transferId + SENT_SUFFIX;
  }

  public static String received(UUID transferId) {
    return transferId + RECEIVED_SUFFIX;
  }
}
