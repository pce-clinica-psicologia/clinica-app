package com.unisantos.clinica_api.appointment;

import java.time.LocalDateTime;

/** How often a recurring appointment repeats. Mirrors the client's RecurrenceFrequency type. */
public enum RecurrenceFrequency {
  WEEKLY {
    @Override
    public LocalDateTime occurrence(LocalDateTime first, int n) {
      return first.plusWeeks(n);
    }
  },
  BIWEEKLY {
    @Override
    public LocalDateTime occurrence(LocalDateTime first, int n) {
      return first.plusWeeks(2L * n);
    }
  },
  MONTHLY {
    @Override
    public LocalDateTime occurrence(LocalDateTime first, int n) {
      return first.plusMonths(n);
    }
  };

  /**
   * Start of the n-th occurrence (n = 0 is the first one). Always computed from the first date, so
   * a monthly series that starts on the 31st does not drift to the 28th after February.
   */
  public abstract LocalDateTime occurrence(LocalDateTime first, int n);
}
