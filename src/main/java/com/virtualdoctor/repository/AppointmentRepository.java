package com.virtualdoctor.repository;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.enums.AppointmentStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientIdOrderByStartTimeDesc(Long patientId);

    List<Appointment> findByDoctorIdAndStatusOrderByStartTimeAsc(Long doctorId, AppointmentStatus status);

    List<Appointment> findByDoctorIdAndStatusInAndStartTimeGreaterThanEqualOrderByStartTimeAsc(
            Long doctorId, Collection<AppointmentStatus> statuses, LocalDateTime from);

    List<Appointment> findTop10ByDoctorIdAndStatusOrderByStartTimeDesc(Long doctorId, AppointmentStatus status);

    Page<Appointment> findByStatus(AppointmentStatus status, Pageable pageable);

    @Query("""
           select a.startTime from Appointment a
           where a.doctor.id = :doctorId and a.activeStart is not null
             and a.startTime >= :from and a.startTime < :to
           """)
    List<LocalDateTime> findActiveStarts(@Param("doctorId") Long doctorId,
                                         @Param("from") LocalDateTime from,
                                         @Param("to") LocalDateTime to);

    @Query("select a.status, count(a) from Appointment a group by a.status")
    List<Object[]> countGroupedByStatus();
}
