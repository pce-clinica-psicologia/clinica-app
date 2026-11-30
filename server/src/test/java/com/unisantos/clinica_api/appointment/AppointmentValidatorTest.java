package com.unisantos.clinica_api.appointment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.unisantos.clinica_api.common.exception.ValidationException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AppointmentValidatorTest {

  private final AppointmentValidator validator = new AppointmentValidator();
  private final LocalDateTime tomorrowAt2pm =
      LocalDateTime.now().plusDays(1).withHour(14).withMinute(0).withSecond(0).withNano(0);

  @Test
  @DisplayName("A valid future slot passes")
  void validSlotPasses() {
    assertThatCode(() -> validator.validateForCreation(slot(tomorrowAt2pm, 50)))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("End before start is rejected")
  void endBeforeStartIsRejected() {
    assertThatThrownBy(() -> validator.validateForCreation(slot(tomorrowAt2pm, -10)))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("after");
  }

  @Test
  @DisplayName("A slot in the past is rejected")
  void pastSlotIsRejected() {
    assertThatThrownBy(() -> validator.validateForCreation(slot(tomorrowAt2pm.minusDays(3), 50)))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("past");
  }

  @Test
  @DisplayName("A slot crossing midnight is rejected")
  void slotCrossingMidnightIsRejected() {
    LocalDateTime lateNight = tomorrowAt2pm.withHour(23).withMinute(30);
    assertThatThrownBy(() -> validator.validateForCreation(slot(lateNight, 50)))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("same day");
  }

  private static AppointmentDto slot(LocalDateTime start, int minutes) {
    return AppointmentDto.builder()
        .patientId(1L)
        .modalityTypeId(1)
        .startDateTime(start)
        .endDateTime(start.plusMinutes(minutes))
        .build();
  }
}
