package com.virtualdoctor.dto;

import com.virtualdoctor.domain.entity.Doctor;
import java.math.BigDecimal;

public record DoctorSummary(Long id, String name, String specialty, int yearsOfExperience, BigDecimal consultationFee) {

    public static DoctorSummary from(Doctor d) {
        return new DoctorSummary(d.getId(), d.getDisplayName(), d.getSpecialty().getName(),
                d.getYearsOfExperience(), d.getConsultationFee());
    }
}
