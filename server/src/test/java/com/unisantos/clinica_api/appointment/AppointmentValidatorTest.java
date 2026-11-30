package com.unisantos.clinica_api.appointment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.unisantos.clinica_api.common.exception.ValidationException;
import java.time.LocalDate;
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

  @Test
  @DisplayName("A recurring series up to six months passes")
  void sixMonthSeriesPasses() {
    RecurringAppointmentRequest request =
        series(tomorrowAt2pm.toLocalDate().plusMonths(AppointmentValidator.MAX_SERIES_MONTHS));
    assertThatCode(() -> validator.validateRecurrence(request)).doesNotThrowAnyException();
  }

  @Test
  @DisplayName("A recurring series longer than six months is rejected")
  void seriesLongerThanSixMonthsIsRejected() {
    RecurringAppointmentRequest request =
        series(tomorrowAt2pm.toLocalDate().plusMonths(AppointmentValidator.MAX_SERIES_MONTHS + 1));
    assertThatThrownBy(() -> validator.validateRecurrence(request))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("at most");
  }

  @Test
  @DisplayName("A series that ends before it starts is rejected")
  void seriesEndingBeforeStartIsRejected() {
    RecurringAppointmentRequest request = series(tomorrowAt2pm.toLocalDate().minusDays(1));
    assertThatThrownBy(() -> validator.validateRecurrence(request))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("before the first");
  }

  private RecurringAppointmentRequest series(LocalDate until) {
    return RecurringAppointmentRequest.builder()
        .firstAppointment(slot(tomorrowAt2pm, 50))
        .frequency(RecurrenceFrequency.WEEKLY)
        .until(until)
        .build();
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
