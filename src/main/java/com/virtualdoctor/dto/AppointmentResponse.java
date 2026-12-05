package com.virtualdoctor.dto;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.enums.AppointmentStatus;
import java.time.LocalDateTime;

public record AppointmentResponse(Long id, String doctorName, String patientName,
                                  LocalDateTime startTime, LocalDateTime endTime, AppointmentStatus status) {

    public static AppointmentResponse from(Appointment a) {
        return new AppointmentResponse(a.getId(), a.getDoctor().getDisplayName(), a.getPatient().getFullName(),
                a.getStartTime(), a.getEndTime(), a.getStatus());
    }
}
