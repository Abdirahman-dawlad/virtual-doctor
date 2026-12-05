package com.virtualdoctor.repository;

import com.virtualdoctor.domain.entity.Payment;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByAppointmentId(Long appointmentId);

    /** Sum of non-refunded payments; null when there are none. */
    @Query("select sum(p.amount) from Payment p where p.status = com.virtualdoctor.domain.enums.PaymentStatus.PAID")
    BigDecimal totalRevenue();
}
