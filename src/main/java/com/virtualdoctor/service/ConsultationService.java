package com.virtualdoctor.service;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.entity.Consultation;
import com.virtualdoctor.domain.entity.Prescription;
import com.virtualdoctor.domain.entity.PrescriptionItem;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.domain.enums.AppointmentStatus;
import com.virtualdoctor.dto.ConsultationRequest;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.repository.ConsultationRepository;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultationService {

    private final ConsultationRepository consultations;
    private final AppointmentService appointmentService;

    public ConsultationService(ConsultationRepository consultations, AppointmentService appointmentService) {
        this.consultations = consultations;
        this.appointmentService = appointmentService;
    }

    /** Doctor finishes the consultation: stores notes, diagnosis and prescriptions, marks appointment COMPLETED. */
    @Transactional
    public Consultation complete(Long appointmentId, User doctorUser, ConsultationRequest req) {
        Appointment appointment = appointmentService.loadForDoctor(appointmentId, doctorUser);
        if (appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            throw new BusinessRuleException("A consultation can only be completed while it is in progress", HttpStatus.CONFLICT);
        }
        if (consultations.findByAppointmentId(appointmentId).isPresent()) {
            throw new BusinessRuleException("This consultation already exists", HttpStatus.CONFLICT);
        }

        Consultation c = new Consultation();
        c.setAppointment(appointment);
        c.setNotes(req.notes().trim());
        c.setDiagnosis(req.diagnosis().trim());

        if (req.prescriptions() != null) {
            for (ConsultationRequest.PrescriptionDto dto : req.prescriptions()) {
                Prescription p = new Prescription();
                p.setInstructions(dto.instructions() == null || dto.instructions().isBlank() ? null : dto.instructions().trim());
                for (ConsultationRequest.ItemDto i : dto.items()) {
                    PrescriptionItem item = new PrescriptionItem();
                    item.setMedication(i.medication().trim());
                    item.setDosage(i.dosage().trim());
                    item.setFrequency(i.frequency().trim());
                    item.setDurationDays(i.durationDays());
                    p.addItem(item);
                }
                c.addPrescription(p);
            }
        }
        consultations.save(c);
        appointmentService.transition(appointment, AppointmentStatus.COMPLETED);
        return c;
    }

    /** Consultation with prescriptions and items fully loaded (safe to render without an open session). */
    @Transactional(readOnly = true)
    public Optional<Consultation> findDetail(Long appointmentId) {
        return consultations.findDetailByAppointmentId(appointmentId).stream().findFirst();
    }
}
