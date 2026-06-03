package com.fanpay.transaction.outbox;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class OutboxWriteGuard {

  private OutboxWriteGuard() {
  }

  public static void run(String description, Runnable write) {
    try {
      write.run();
    } catch (Exception e) {
      log.error("Outbox write failed ({}); ledger state was not rolled back", description, e);
    }
  }
}
