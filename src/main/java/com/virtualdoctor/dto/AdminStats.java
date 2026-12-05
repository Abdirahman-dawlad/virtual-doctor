package com.virtualdoctor.dto;

import java.math.BigDecimal;
import java.util.Map;

public record AdminStats(long totalAppointments, Map<String, Long> appointmentsByStatus, BigDecimal revenue,
                         long patients, long activeDoctors, long pendingDoctors) {
}
