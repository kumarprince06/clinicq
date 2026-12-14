package com.clinicq.appointment.slot.service;

import com.clinicq.appointment.clinic.service.ClinicService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Keeps each clinic's slots generated for today .. today + booking window.
 * Hourly is safe because generation is idempotent; only new slots are inserted.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "clinicq.slots.generation-enabled", havingValue = "true", matchIfMissing = true)
public class SlotGenerationJob {

    public record Result(int newSlots, int failedClinics) { }

    private final ClinicService clinicService;
    private final SlotGenerationService slotGenerationService;


    // Every hour at minute 5 (second minute hour day month weekday)
    @Scheduled(cron = "${clinicq.slots.generation-cron:0 5 * * * *}")
    public Result run() {
        int total = 0;
        int failed = 0;

        for (Long clinicId : clinicService.findAllIds()) {
            try {
                // Separate call → separate transaction per clinic (through the Spring proxy)
                total += slotGenerationService.generateForClinic(clinicId);
            } catch (RuntimeException e) {
                failed++;
                log.error("Slot generation failed for clinic {}", clinicId, e);
            }
        }

        log.info("Slot generation finished: {} new slots, {} clinics failed", total, failed);
        return new Result(total, failed);
    }
}
