package com.virtualdoctor.service;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.entity.Doctor;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.domain.enums.AppointmentStatus;
import com.virtualdoctor.dto.BookingRequest;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.exception.NotFoundException;
import com.virtualdoctor.repository.AppointmentRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointments;
    private final DoctorService doctorService;
    private final PaymentService paymentService;
    private final int slotMinutes;
    private final int cancellationHours;

    public AppointmentService(AppointmentRepository appointments, DoctorService doctorService,
                              PaymentService paymentService,
                              @Value("${app.slot-minutes:30}") int slotMinutes,
                              @Value("${app.cancellation-window-hours:24}") int cancellationHours) {
        this.appointments = appointments;
        this.doctorService = doctorService;
        this.paymentService = paymentService;
        this.slotMinutes = slotMinutes;
        this.cancellationHours = cancellationHours;
    }

    // ---------- Booking ----------

    @Transactional
    public Appointment book(User patient, BookingRequest req) {
        paymentService.requireSupportedMethod(req.paymentMethod());
        Doctor doctor = doctorService.getApproved(req.doctorId());
        LocalDateTime start = req.startTime().truncatedTo(ChronoUnit.MINUTES);

        if (!doctorService.computeFreeSlots(doctor, start.toLocalDate()).contains(start.toLocalTime())) {
            throw new BusinessRuleException("This time slot is not available. Please choose another one.", HttpStatus.CONFLICT);
        }

        Appointment a = new Appointment();
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setStartTime(start);
        a.setEndTime(start.plusMinutes(slotMinutes));
        a.setReason(req.reason().trim());
        a.setStatus(AppointmentStatus.REQUESTED);
        try {
            // flush now: the unique constraint (doctor, active_start) is the final guard against double booking
            appointments.saveAndFlush(a);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessRuleException("Someone just booked this slot. Please choose another one.", HttpStatus.CONFLICT);
        }
        paymentService.charge(a, doctor.getConsultationFee(), req.paymentMethod());
        return a;
    }

    // ---------- Reading (with ownership checks) ----------

    @Transactional(readOnly = true)
    public List<Appointment> listForPatient(User patient) {
        return appointments.findByPatientIdOrderByStartTimeDesc(patient.getId());
    }

    @Transactional(readOnly = true)
    public Appointment getForPatient(Long id, User patient) {
        Appointment a = find(id);
        if (!a.getPatient().getId().equals(patient.getId())) {
            throw new AccessDeniedException("Not your appointment");
        }
        return a;
    }

    @Transactional(readOnly = true)
    public Appointment loadForDoctor(Long id, User doctorUser) {
        Appointment a = find(id);
        if (!a.getDoctor().getUser().getId().equals(doctorUser.getId())) {
            throw new AccessDeniedException("Not your appointment");
        }
        return a;
    }

    @Transactional(readOnly = true)
    public List<Appointment> requestsFor(Doctor doctor) {
        return appointments.findByDoctorIdAndStatusOrderByStartTimeAsc(doctor.getId(), AppointmentStatus.REQUESTED);
    }

    @Transactional(readOnly = true)
    public List<Appointment> upcomingFor(Doctor doctor) {
        return appointments.findByDoctorIdAndStatusInAndStartTimeGreaterThanEqualOrderByStartTimeAsc(
                doctor.getId(), List.of(AppointmentStatus.CONFIRMED, AppointmentStatus.IN_PROGRESS),
                LocalDate.now().atStartOfDay());
    }

    @Transactional(readOnly = true)
    public List<Appointment> recentCompletedFor(Doctor doctor) {
        return appointments.findTop10ByDoctorIdAndStatusOrderByStartTimeDesc(doctor.getId(), AppointmentStatus.COMPLETED);
    }

    @Transactional(readOnly = true)
    public Page<Appointment> listAll(AppointmentStatus status, int page) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), 15, Sort.by(Sort.Direction.DESC, "startTime"));
        return status == null ? appointments.findAll(pageable) : appointments.findByStatus(status, pageable);
    }

    // ---------- State changes ----------

    @Transactional
    public Appointment confirm(Long id, User doctorUser) {
        Appointment a = loadForDoctor(id, doctorUser);
        transition(a, AppointmentStatus.CONFIRMED);
        return a;
    }

    @Transactional
    public Appointment reject(Long id, User doctorUser) {
        Appointment a = loadForDoctor(id, doctorUser);
        transition(a, AppointmentStatus.REJECTED);
        paymentService.refund(a);
        return a;
    }

    @Transactional
    public Appointment start(Long id, User doctorUser) {
        Appointment a = loadForDoctor(id, doctorUser);
        transition(a, AppointmentStatus.IN_PROGRESS);
        return a;
    }

    /** Cancel by the patient (24h rule applies) or by the treating doctor (always allowed while cancellable). */
    @Transactional
    public Appointment cancel(Long id, User actor) {
        Appointment a = find(id);
        boolean isPatient = a.getPatient().getId().equals(actor.getId());
        boolean isDoctor = a.getDoctor().getUser().getId().equals(actor.getId());
        if (!isPatient && !isDoctor) {
            throw new AccessDeniedException("Not your appointment");
        }
        if (!a.getStatus().canTransitionTo(AppointmentStatus.CANCELLED)) {
            throw new BusinessRuleException("This appointment can no longer be cancelled", HttpStatus.CONFLICT);
        }
        if (isPatient && !LocalDateTime.now().plusHours(cancellationHours).isBefore(a.getStartTime())) {
            throw new BusinessRuleException("Appointments can only be cancelled at least "
                    + cancellationHours + " hours in advance", HttpStatus.CONFLICT);
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        paymentService.refund(a);
        return a;
    }

    public void transition(Appointment a, AppointmentStatus next) {
        if (!a.getStatus().canTransitionTo(next)) {
            throw new BusinessRuleException("Cannot change status from " + a.getStatus() + " to " + next, HttpStatus.CONFLICT);
        }
        a.setStatus(next);
    }

    private Appointment find(Long id) {
        return appointments.findById(id).orElseThrow(() -> new NotFoundException("Appointment not found"));
    }
}
