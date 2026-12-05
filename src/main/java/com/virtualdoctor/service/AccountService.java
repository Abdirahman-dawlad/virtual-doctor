package com.virtualdoctor.service;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.entity.Consultation;
import com.virtualdoctor.domain.entity.PatientProfile;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.domain.enums.AppointmentStatus;
import com.virtualdoctor.dto.ProfileForm;
import com.virtualdoctor.exception.NotFoundException;
import com.virtualdoctor.repository.AppointmentRepository;
import com.virtualdoctor.repository.ConsultationRepository;
import com.virtualdoctor.repository.PatientProfileRepository;
import com.virtualdoctor.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Patient profile plus GDPR data export and account deletion. */
@Service
public class AccountService {

    private final UserRepository users;
    private final PatientProfileRepository profiles;
    private final AppointmentRepository appointments;
    private final ConsultationRepository consultations;
    private final PaymentService paymentService;
    private final PasswordEncoder encoder;

    public AccountService(UserRepository users, PatientProfileRepository profiles, AppointmentRepository appointments,
                          ConsultationRepository consultations, PaymentService paymentService, PasswordEncoder encoder) {
        this.users = users;
        this.profiles = profiles;
        this.appointments = appointments;
        this.consultations = consultations;
        this.paymentService = paymentService;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public PatientProfile getProfile(User user) {
        return profiles.findByUserId(user.getId()).orElseGet(() -> {
            PatientProfile p = new PatientProfile();
            p.setUser(user);
            return p;
        });
    }

    @Transactional
    public void updateProfile(User user, ProfileForm form) {
        PatientProfile p = profiles.findByUserId(user.getId()).orElseGet(() -> {
            PatientProfile created = new PatientProfile();
            created.setUser(user);
            return created;
        });
        p.setDateOfBirth(form.getDateOfBirth());
        p.setPhone(blankToNull(form.getPhone()));
        p.setAllergies(blankToNull(form.getAllergies()));
        profiles.save(p);
    }

    /** GDPR Art. 15/20: everything we hold about the person, as plain data. */
    @Transactional(readOnly = true)
    public Map<String, Object> export(User user) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("exportedAt", LocalDateTime.now().toString());

        Map<String, Object> account = new LinkedHashMap<>();
        account.put("firstName", user.getFirstName());
        account.put("lastName", user.getLastName());
        account.put("email", user.getEmail());
        account.put("role", user.getRole().name());
        account.put("privacyConsentGiven", user.isGdprConsent());
        account.put("createdAt", user.getCreatedAt().toString());
        out.put("account", account);

        PatientProfile profile = getProfile(user);
        Map<String, Object> prof = new LinkedHashMap<>();
        prof.put("dateOfBirth", profile.getDateOfBirth() == null ? null : profile.getDateOfBirth().toString());
        prof.put("phone", profile.getPhone());
        prof.put("allergies", profile.getAllergies());
        out.put("profile", prof);

        List<Map<String, Object>> list = new ArrayList<>();
        for (Appointment a : appointments.findByPatientIdOrderByStartTimeDesc(user.getId())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("doctor", a.getDoctor().getDisplayName());
            m.put("specialty", a.getDoctor().getSpecialty().getName());
            m.put("start", a.getStartTime().toString());
            m.put("status", a.getStatus().name());
            m.put("reason", a.getReason());
            consultations.findDetailByAppointmentId(a.getId()).stream().findFirst()
                    .ifPresent(c -> m.put("consultation", consultationData(c)));
            list.add(m);
        }
        out.put("appointments", list);
        return out;
    }

    /**
     * Deleting an account anonymises the person and disables login. Completed consultations are kept
     * (medical documentation must be retained by the treating doctor, e.g. 10 years under German law, sec. 630f BGB),
     * but they no longer point to an identifiable person. Future appointments are cancelled and refunded.
     */
    @Transactional
    public void deleteAccount(User user) {
        User u = users.findById(user.getId()).orElseThrow(() -> new NotFoundException("User not found"));
        LocalDateTime now = LocalDateTime.now();
        for (Appointment a : appointments.findByPatientIdOrderByStartTimeDesc(u.getId())) {
            if (a.getStartTime().isAfter(now) && a.getStatus().canTransitionTo(AppointmentStatus.CANCELLED)) {
                a.setStatus(AppointmentStatus.CANCELLED);
                paymentService.refund(a);
            }
        }
        profiles.findByUserId(u.getId()).ifPresent(profiles::delete);
        u.setFirstName("Deleted");
        u.setLastName("User");
        u.setEmail("deleted-" + u.getId() + "@deleted.invalid");
        u.setPassword(encoder.encode(UUID.randomUUID().toString()));
        u.setEnabled(false);
    }

    private static Map<String, Object> consultationData(Consultation c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("notes", c.getNotes());
        m.put("diagnosis", c.getDiagnosis());
        List<Map<String, Object>> rx = new ArrayList<>();
        c.getPrescriptions().forEach(p -> {
            Map<String, Object> pm = new LinkedHashMap<>();
            pm.put("instructions", p.getInstructions());
            List<Map<String, Object>> items = new ArrayList<>();
            p.getItems().forEach(i -> {
                Map<String, Object> im = new LinkedHashMap<>();
                im.put("medication", i.getMedication());
                im.put("dosage", i.getDosage());
                im.put("frequency", i.getFrequency());
                im.put("durationDays", i.getDurationDays());
                items.add(im);
            });
            pm.put("items", items);
            rx.add(pm);
        });
        m.put("prescriptions", rx);
        return m;
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
