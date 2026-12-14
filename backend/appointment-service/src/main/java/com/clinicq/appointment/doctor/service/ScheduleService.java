package com.clinicq.appointment.doctor.service;

import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.doctor.dto.ScheduleResponse;
import com.clinicq.appointment.doctor.dto.UpdateScheduleRequest;
import com.clinicq.appointment.doctor.entity.Doctor;
import com.clinicq.appointment.doctor.entity.Schedule;
import com.clinicq.appointment.doctor.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final DoctorService doctorService;

    // Monday..Sunday (enum order), then by start time
    private static final Comparator<Schedule> WEEK_ORDER =
            Comparator.comparing(Schedule::getDayOfWeek)
                    .thenComparing(Schedule::getStartTime);

    public ScheduleResponse get(Long clinicId, Long doctorId) {
        // Result not needed: called only to 404 if the clinic/doctor doesn't exist
        // or the doctor belongs to another clinic (tenant isolation).
        doctorService.loadForClinic(clinicId, doctorId);
        return ScheduleResponse.of(doctorId, scheduleRepository.findByDoctorId(doctorId));
    }

    /**
     * Replaces the doctor's whole week. An empty list clears the schedule.
     * Validation happens before any SQL, so a bad request leaves the old week untouched.
     */
    @Transactional
    public ScheduleResponse replace(Long clinicId, Long doctorId, UpdateScheduleRequest request) {
        Doctor doctor = doctorService.loadForClinic(clinicId, doctorId);

        // Plain objects, no SQL yet. The constructor rejects start >= end and slotMinutes outside 5..120.
        List<Schedule> blocks = request.blocks().stream()
                .map(b -> new Schedule(doctor, b.dayOfWeek(), b.startTime(), b.endTime(), b.slotMinutes()))
                .toList();

        validate(blocks);

        // Bulk JPQL delete runs immediately, so old rows are gone before the inserts are flushed.
        scheduleRepository.deleteByDoctorId(doctorId);
        List<Schedule> saved = scheduleRepository.saveAll(blocks);

        return ScheduleResponse.of(doctorId, saved);
    }

    /** A doctor's weekly blocks, for slot generation. */
    public List<Schedule> findBlocks(Long doctorId) {
        return scheduleRepository.findByDoctorId(doctorId);
    }

    private void validate(List<Schedule> blocks) {
        // Rule 1: every block must divide evenly into slots
        for (Schedule b : blocks) {
            long minutes = Duration.between(b.getStartTime(), b.getEndTime()).toMinutes();
            if (minutes % b.getSlotMinutes() != 0) {
                throw new BusinessException(
                        "%s %s-%s is not a multiple of %d minutes"
                                .formatted(b.getDayOfWeek(), b.getStartTime(), b.getEndTime(), b.getSlotMinutes()));
            }
        }

        // Rule 2: no overlapping blocks on the same day (touching is allowed)
        List<Schedule> sorted = blocks.stream().sorted(WEEK_ORDER).toList();
        for (int i = 1; i < sorted.size(); i++) {
            Schedule prev = sorted.get(i - 1);
            Schedule curr = sorted.get(i);
            if (prev.getDayOfWeek() == curr.getDayOfWeek()
                    && prev.getEndTime().isAfter(curr.getStartTime())) {
                throw new BusinessException(
                        "%s %s-%s overlaps %s-%s"
                                .formatted(curr.getDayOfWeek(), prev.getStartTime(), prev.getEndTime(),
                                        curr.getStartTime(), curr.getEndTime()));
            }
        }
    }
}
