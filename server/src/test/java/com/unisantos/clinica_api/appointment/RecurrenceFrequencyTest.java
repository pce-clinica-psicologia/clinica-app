package com.unisantos.clinica_api.appointment;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RecurrenceFrequencyTest {

  private static final LocalDateTime FIRST = LocalDateTime.of(2030, 1, 31, 14, 0);

  @Test
  @DisplayName("Weekly and biweekly keep the weekday and the time")
  void weeklyAndBiweekly() {
    assertThat(RecurrenceFrequency.WEEKLY.occurrence(FIRST, 2))
        .isEqualTo(LocalDateTime.of(2030, 2, 14, 14, 0));
    assertThat(RecurrenceFrequency.BIWEEKLY.occurrence(FIRST, 2))
        .isEqualTo(LocalDateTime.of(2030, 2, 28, 14, 0));
  }

  @Test
  @DisplayName("Monthly does not drift after a short month")
  void monthlyDoesNotDrift() {
    assertThat(RecurrenceFrequency.MONTHLY.occurrence(FIRST, 1))
        .isEqualTo(LocalDateTime.of(2030, 2, 28, 14, 0));
    assertThat(RecurrenceFrequency.MONTHLY.occurrence(FIRST, 2))
        .isEqualTo(LocalDateTime.of(2030, 3, 31, 14, 0));
  }
}
