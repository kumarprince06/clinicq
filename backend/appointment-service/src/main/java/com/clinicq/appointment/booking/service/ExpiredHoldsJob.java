package com.clinicq.appointment.booking.service;

import com.clinicq.appointment.slot.repository.SlotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * ADR-015: every minute, expired holds go back to AVAILABLE. Only housekeeping: every query that cares
 * already treats an expired hold as free, so a late or skipped run changes nothing that matters.
 * Safe on several instances at once: the UPDATE gives the same result however many times it runs.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiredHoldsJob {

    private final SlotRepository slotRepository;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${clinicq.holds.cleanup-delay:60000}")
    @Transactional
    public void releaseExpiredHolds() {
        int released = slotRepository.releaseExpiredHolds(clock.instant());
        if (released > 0) {
            log.info("Released {} expired holds", released);
        }
    }
}