package com.clinicq.appointment.slot.service;

import com.clinicq.appointment.clinic.service.ClinicService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlotGenerationJobTest {

    @Mock
    private ClinicService clinicService;

    @Mock
    private SlotGenerationService slotGenerationService;

    @InjectMocks
    private SlotGenerationJob job;   // built with the two mocks above

    @Test
    void oneFailingClinicDoesNotStopTheOthers() {
        when(clinicService.findAllIds()).thenReturn(List.of(1L, 2L, 3L));
        when(slotGenerationService.generateForClinic(1L)).thenReturn(5);
        when(slotGenerationService.generateForClinic(2L)).thenThrow(new IllegalStateException("bad data"));
        when(slotGenerationService.generateForClinic(3L)).thenReturn(7);

        SlotGenerationJob.Result result = job.run();

        // Only clinic 2 failed; clinics 1 and 3 still ran and their slots are counted
        assertThat(result.failedClinics()).isEqualTo(1);
        assertThat(result.newSlots()).isEqualTo(12);
        verify(slotGenerationService).generateForClinic(3L);   // called after clinic 2 failed
    }

    @Test
    void noClinicsMeansNothingToDo() {
        when(clinicService.findAllIds()).thenReturn(List.of());

        SlotGenerationJob.Result result = job.run();

        assertThat(result.newSlots()).isZero();
        assertThat(result.failedClinics()).isZero();
    }
}