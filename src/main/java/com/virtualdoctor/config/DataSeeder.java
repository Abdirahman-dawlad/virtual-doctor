package com.virtualdoctor.config;

import com.virtualdoctor.domain.entity.AvailabilitySlot;
import com.virtualdoctor.domain.entity.Doctor;
import com.virtualdoctor.domain.entity.PatientProfile;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.domain.enums.Role;
import com.virtualdoctor.repository.AvailabilitySlotRepository;
import com.virtualdoctor.repository.DoctorRepository;
import com.virtualdoctor.repository.PatientProfileRepository;
import com.virtualdoctor.repository.SpecialtyRepository;
import com.virtualdoctor.repository.UserRepository;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates demo accounts and doctors on first start (only when the users table is empty).
 * Disabled in the prod profile (app.seed.enabled=false). Specialties come from Flyway (V2).
 *
 * DEMO CREDENTIALS (local development only):
 *   admin    admin@virtualdoctor.local    / Admin#12345
 *   patient  patient@virtualdoctor.local  / Patient#12345
 *   doctors  anna.mueller@virtualdoctor.local (and 9 more) / Doctor#12345
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private record DoctorSeed(String first, String last, String emailName, String specialty,
                              String fee, int years, String bio) {}

    private static final List<DoctorSeed> DOCTORS = List.of(
        new DoctorSeed("Anna", "Müller", "anna.mueller", "General Practice", "45.00", 12,
            "Family doctor with a focus on prevention, check-ups and chronic conditions."),
        new DoctorSeed("Jonas", "Weber", "jonas.weber", "Cardiology", "90.00", 18,
            "Cardiologist specialised in high blood pressure, arrhythmia and heart failure."),
        new DoctorSeed("Lena", "Fischer", "lena.fischer", "Dermatology", "70.00", 9,
            "Dermatologist for acne, eczema, allergies and skin cancer screening."),
        new DoctorSeed("Markus", "Schneider", "markus.schneider", "Orthopedics", "80.00", 15,
            "Orthopedic specialist for back pain, joint problems and sports injuries."),
        new DoctorSeed("Sofia", "Wagner", "sofia.wagner", "Pediatrics", "60.00", 11,
            "Pediatrician caring for babies, children and teenagers."),
        new DoctorSeed("David", "Becker", "david.becker", "Neurology", "95.00", 20,
            "Neurologist treating migraine, dizziness, nerve pain and sleep disorders."),
        new DoctorSeed("Emma", "Hoffmann", "emma.hoffmann", "Psychiatry", "85.00", 14,
            "Psychiatrist for stress, anxiety, depression and burnout."),
        new DoctorSeed("Lukas", "Schulz", "lukas.schulz", "Gynecology", "75.00", 13,
            "Gynecologist for women's health, contraception and pregnancy questions."),
        new DoctorSeed("Mia", "Koch", "mia.koch", "Dermatology", "65.00", 8,
            "Dermatologist with a focus on skin care and cosmetic dermatology."),
        new DoctorSeed("Paul", "Richter", "paul.richter", "General Practice", "50.00", 10,
            "General practitioner for acute illnesses, vaccinations and health advice.")
    );

    private final UserRepository users;
    private final PatientProfileRepository profiles;
    private final DoctorRepository doctors;
    private final SpecialtyRepository specialties;
    private final AvailabilitySlotRepository availability;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, PatientProfileRepository profiles, DoctorRepository doctors,
                      SpecialtyRepository specialties, AvailabilitySlotRepository availability,
                      PasswordEncoder encoder) {
        this.users = users;
        this.profiles = profiles;
        this.doctors = doctors;
        this.specialties = specialties;
        this.availability = availability;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        createUser("Admin", "User", "admin@virtualdoctor.local", "Admin#12345", Role.ADMIN);

        User patient = createUser("Paula", "Patient", "patient@virtualdoctor.local", "Patient#12345", Role.PATIENT);
        PatientProfile profile = new PatientProfile();
        profile.setUser(patient);
        profile.setPhone("+49 170 0000000");
        profiles.save(profile);

        for (DoctorSeed s : DOCTORS) {
            User u = createUser(s.first(), s.last(), s.emailName() + "@virtualdoctor.local", "Doctor#12345", Role.DOCTOR);
            Doctor d = new Doctor();
            d.setUser(u);
            d.setSpecialty(specialties.findByNameIgnoreCase(s.specialty()).orElseThrow());
            d.setLicenseNumber("DE-" + (100000 + (int) (Math.random() * 899999)));
            d.setBio(s.bio());
            d.setYearsOfExperience(s.years());
            d.setConsultationFee(new BigDecimal(s.fee()));
            d.setApproved(true);
            doctors.save(d);

            for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                                         DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
                addWindow(d, day, LocalTime.of(9, 0), LocalTime.of(12, 0));
                addWindow(d, day, LocalTime.of(13, 0), LocalTime.of(17, 0));
            }
        }
        log.info("Demo data created: 1 admin, 1 patient, {} doctors", DOCTORS.size());
    }

    private User createUser(String first, String last, String email, String rawPassword, Role role) {
        User u = new User();
        u.setFirstName(first);
        u.setLastName(last);
        u.setEmail(email);
        u.setPassword(encoder.encode(rawPassword));
        u.setRole(role);
        u.setGdprConsent(true);
        return users.save(u);
    }

    private void addWindow(Doctor d, DayOfWeek day, LocalTime start, LocalTime end) {
        AvailabilitySlot slot = new AvailabilitySlot();
        slot.setDoctor(d);
        slot.setDayOfWeek(day);
        slot.setStartTime(start);
        slot.setEndTime(end);
        availability.save(slot);
    }
}
