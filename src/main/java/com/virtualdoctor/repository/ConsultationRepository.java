package com.virtualdoctor.repository;

import com.virtualdoctor.domain.entity.Consultation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {

    Optional<Consultation> findByAppointmentId(Long appointmentId);

    @Query("""
           select distinct c from Consultation c
           left join fetch c.prescriptions p
           left join fetch p.items
           where c.appointment.id = :appointmentId
           """)
    List<Consultation> findDetailByAppointmentId(@Param("appointmentId") Long appointmentId);
}
