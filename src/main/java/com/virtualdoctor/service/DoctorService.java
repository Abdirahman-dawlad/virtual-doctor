package com.virtualdoctor.service;

import com.virtualdoctor.domain.entity.AvailabilitySlot;
import com.virtualdoctor.domain.entity.Doctor;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.exception.NotFoundException;
import com.virtualdoctor.repository.AppointmentRepository;
import com.virtualdoctor.repository.AvailabilitySlotRepository;
import com.virtualdoctor.repository.DoctorRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoctorService {

    public static final int MAX_DAYS_AHEAD = 60;
    private static final int PAGE_SIZE = 9;

    private final DoctorRepository doctors;
    private final AvailabilitySlotRepository availability;
    private final AppointmentRepository appointments;
    private final int slotMinutes;
    private final int minNoticeHours;

    public DoctorService(DoctorRepository doctors, AvailabilitySlotRepository availability,
                         AppointmentRepository appointments,
                         @Value("${app.slot-minutes:30}") int slotMinutes,
                         @Value("${app.min-notice-hours:1}") int minNoticeHours) {
        this.doctors = doctors;
        this.availability = availability;
        this.appointments = appointments;
        this.slotMinutes = slotMinutes;
        this.minNoticeHours = minNoticeHours;
    }

    @Transactional(readOnly = true)
    public Page<Doctor> search(long specialtyId, String q, int page) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("user.lastName", "user.firstName"));
        return doctors.search(specialtyId, q == null ? "" : q.trim(), pageable);
    }

    @Transactional(readOnly = true)
    public Doctor getApproved(Long id) {
        return doctors.findById(id).filter(Doctor::isApproved)
                .orElseThrow(() -> new NotFoundException("Doctor not found"));
    }

    @Transactional(readOnly = true)
    public Doctor getByUser(User user) {
        return doctors.findByUserId(user.getId()).orElseThrow(() -> new NotFoundException("Doctor profile not found"));
    }

    @Transactional(readOnly = true)
    public List<Doctor> listAll() { return doctors.findAll(Sort.by("id")); }

    @Transactional
    public Doctor setApproved(Long id, boolean approved) {
        Doctor d = doctors.findById(id).orElseThrow(() -> new NotFoundException("Doctor not found"));
        d.setApproved(approved);
        return d;
    }

    // ---------- Free slots ----------

    /** Free bookable start times of a doctor on a date (inside the working windows, not booked, not too soon). */
    @Transactional(readOnly = true)
    public List<LocalTime> computeFreeSlots(Doctor doctor, LocalDate date) {
        List<AvailabilitySlot> windows = availability.findByDoctorIdAndDayOfWeek(doctor.getId(), date.getDayOfWeek());
        Set<LocalDateTime> taken = new HashSet<>(appointments.findActiveStarts(
                doctor.getId(), date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
        LocalDateTime earliest = LocalDateTime.now().plusHours(minNoticeHours);

        Set<LocalTime> result = new java.util.TreeSet<>();
        for (AvailabilitySlot w : windows) {
            LocalTime t = w.getStartTime();
            while (!t.plusMinutes(slotMinutes).isAfter(w.getEndTime()) && t.plusMinutes(slotMinutes).isAfter(t)) {
                LocalDateTime candidate = date.atTime(t);
                if (candidate.isAfter(earliest) && !taken.contains(candidate)) {
                    result.add(t);
                }
                t = t.plusMinutes(slotMinutes);
            }
        }
        return new ArrayList<>(result);
    }

    @Transactional(readOnly = true)
    public List<LocalTime> freeSlots(Long doctorId, LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.isBefore(today) || date.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            throw new BusinessRuleException("Please choose a date within the next " + MAX_DAYS_AHEAD + " days");
        }
        return computeFreeSlots(getApproved(doctorId), date);
    }

    // ---------- Availability management (doctor) ----------

    @Transactional(readOnly = true)
    public List<AvailabilitySlot> listAvailability(Doctor doctor) {
        return availability.findByDoctorId(doctor.getId()).stream()
                .sorted(Comparator.comparing(AvailabilitySlot::getDayOfWeek).thenComparing(AvailabilitySlot::getStartTime))
                .toList();
    }

    @Transactional
    public void addAvailability(Doctor doctor, DayOfWeek day, LocalTime start, LocalTime end) {
        if (!end.isAfter(start)) {
            throw new BusinessRuleException("End time must be after start time");
        }
        boolean overlaps = availability.findByDoctorIdAndDayOfWeek(doctor.getId(), day).stream()
                .anyMatch(s -> start.isBefore(s.getEndTime()) && end.isAfter(s.getStartTime()));
        if (overlaps) {
            throw new BusinessRuleException("This window overlaps an existing one", HttpStatus.CONFLICT);
        }
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setDoctor(doctor);
        slot.setDayOfWeek(day);
        slot.setStartTime(start);
        slot.setEndTime(end);
        availability.save(slot);
    }

    @Transactional
    public void deleteAvailability(Doctor doctor, Long slotId) {
        AvailabilitySlot slot = availability.findById(slotId)
                .orElseThrow(() -> new NotFoundException("Availability window not found"));
        if (!slot.getDoctor().getId().equals(doctor.getId())) {
            throw new AccessDeniedException("Not your availability window");
        }
        availability.delete(slot);
    }
}
