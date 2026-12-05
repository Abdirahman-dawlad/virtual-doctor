package com.virtualdoctor.service;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.entity.Payment;
import com.virtualdoctor.domain.enums.PaymentStatus;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.repository.PaymentRepository;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Simulated payments: always succeeds, never touches real card data. */
@Service
public class PaymentService {

    private static final Set<String> METHODS = Set.of("DEMO_CARD", "DEMO_SEPA");

    private final PaymentRepository payments;

    public PaymentService(PaymentRepository payments) { this.payments = payments; }

    public void requireSupportedMethod(String method) {
        if (method == null || !METHODS.contains(method)) {
            throw new BusinessRuleException("Unsupported payment method");
        }
    }

    @Transactional
    public Payment charge(Appointment appointment, BigDecimal amount, String method) {
        requireSupportedMethod(method);
        Payment p = new Payment();
        p.setAppointment(appointment);
        p.setAmount(amount);
        p.setMethod(method);
        p.setStatus(PaymentStatus.PAID);
        p.setReference("SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        return payments.save(p);
    }

    @Transactional
    public void refund(Appointment appointment) {
        payments.findByAppointmentId(appointment.getId()).ifPresent(p -> p.setStatus(PaymentStatus.REFUNDED));
    }

    @Transactional(readOnly = true)
    public Payment findByAppointment(Long appointmentId) {
        return payments.findByAppointmentId(appointmentId).orElse(null);
    }
}
