package com.virtualdoctor.service;

import com.virtualdoctor.domain.enums.AppointmentStatus;
import com.virtualdoctor.domain.enums.Role;
import com.virtualdoctor.dto.AdminStats;
import com.virtualdoctor.repository.AppointmentRepository;
import com.virtualdoctor.repository.DoctorRepository;
import com.virtualdoctor.repository.PaymentRepository;
import com.virtualdoctor.repository.UserRepository;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminStatsService {

    private final AppointmentRepository appointments;
    private final PaymentRepository payments;
    private final UserRepository users;
    private final DoctorRepository doctors;

    public AdminStatsService(AppointmentRepository appointments, PaymentRepository payments,
                             UserRepository users, DoctorRepository doctors) {
        this.appointments = appointments;
        this.payments = payments;
        this.users = users;
        this.doctors = doctors;
    }

    @Transactional(readOnly = true)
    public AdminStats stats() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (AppointmentStatus s : AppointmentStatus.values()) {
            byStatus.put(s.name(), 0L);
        }
        long total = 0;
        for (Object[] row : appointments.countGroupedByStatus()) {
            long count = ((Number) row[1]).longValue();
            byStatus.put(((AppointmentStatus) row[0]).name(), count);
            total += count;
        }
        BigDecimal revenue = payments.totalRevenue();
        return new AdminStats(total, byStatus, revenue == null ? BigDecimal.ZERO : revenue,
                users.countByRole(Role.PATIENT), doctors.countByApproved(true), doctors.countByApproved(false));
    }
}
