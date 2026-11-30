package com.unisantos.clinica_api.anamnesis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.unisantos.clinica_api.common.exception.ValidationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Ticked complaints and emotions.
 *
 * <p>Scenarios: 1. Editing the list keeps the rows that stay, drops the unticked and adds the new
 * ones 2. Sending no list keeps the current one 3. An id outside the catalog is rejected
 */
@ExtendWith(MockitoExtension.class)
class AnamnesisFactoryTest {

  @Mock private AnamnesisComplaintsRepository complaintsRepository;
  @Mock private AnamnesisEmotionsRepository emotionsRepository;

  @InjectMocks private AnamnesisFactory anamnesisFactory;

  @Test
  @DisplayName("Scenario 1: Editing keeps the rows that stay and only adds or drops the difference")
  void editTouchesOnlyTheDifference() {
    Anamnesis anamnesis = anamnesisWithComplaints(1, 2);
    AnamnesisComplaint keptRow = anamnesis.getComplaints().get(1);
    when(complaintsRepository.findById(3)).thenReturn(Optional.of(complaint(3)));

    anamnesisFactory.update(anamnesis, AnamnesisDto.builder().complaintIds(List.of(2, 3)).build());

    assertThat(anamnesis.getComplaints())
        .extracting(c -> c.getComplaint().getId())
        .containsExactly(2, 3);
    assertThat(anamnesis.getComplaints().get(0)).isSameAs(keptRow);
    assertThat(anamnesis.getComplaints().get(1).getAnamnesis()).isSameAs(anamnesis);
  }

  @Test
  @DisplayName("Scenario 2: Sending no list keeps the current one")
  void nullListKeepsCurrent() {
    Anamnesis anamnesis = anamnesisWithComplaints(1, 2);

    anamnesisFactory.update(anamnesis, AnamnesisDto.builder().build());

    assertThat(anamnesis.getComplaints())
        .extracting(c -> c.getComplaint().getId())
        .containsExactly(1, 2);
  }

  @Test
  @DisplayName("Scenario 3: An id outside the catalog is rejected")
  void unknownIdIsRejected() {
    Anamnesis anamnesis = anamnesisWithComplaints();
    when(emotionsRepository.findById(99)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                anamnesisFactory.update(
                    anamnesis, AnamnesisDto.builder().emotionIds(List.of(99)).build()))
        .isInstanceOf(ValidationException.class)
        .hasMessageContaining("Invalid emotion id");
  }

  private static Anamnesis anamnesisWithComplaints(Integer... ids) {
    Anamnesis anamnesis = new Anamnesis();
    anamnesis.setComplaints(new ArrayList<>());
    for (Integer id : ids) {
      anamnesis
          .getComplaints()
          .add(
              AnamnesisComplaint.builder()
                  .id(id)
                  .anamnesis(anamnesis)
                  .complaint(complaint(id))
                  .build());
    }
    return anamnesis;
  }

  private static AnamnesisComplaints complaint(Integer id) {
    return AnamnesisComplaints.builder().id(id).complaintName("complaint " + id).build();
  }
}
