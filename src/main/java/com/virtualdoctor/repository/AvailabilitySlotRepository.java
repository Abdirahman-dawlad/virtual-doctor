package com.virtualdoctor.repository;

import com.virtualdoctor.domain.entity.AvailabilitySlot;
import java.time.DayOfWeek;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {
    List<AvailabilitySlot> findByDoctorId(Long doctorId);
    List<AvailabilitySlot> findByDoctorIdAndDayOfWeek(Long doctorId, DayOfWeek dayOfWeek);
}
