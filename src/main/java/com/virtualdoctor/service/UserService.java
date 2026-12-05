package com.virtualdoctor.service;

import com.virtualdoctor.domain.entity.Doctor;
import com.virtualdoctor.domain.entity.PatientProfile;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.domain.enums.Role;
import com.virtualdoctor.dto.RegisterForm;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.exception.NotFoundException;
import com.virtualdoctor.repository.DoctorRepository;
import com.virtualdoctor.repository.PatientProfileRepository;
import com.virtualdoctor.repository.SpecialtyRepository;
import com.virtualdoctor.repository.UserRepository;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;
    private final PatientProfileRepository profiles;
    private final DoctorRepository doctors;
    private final SpecialtyRepository specialties;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PatientProfileRepository profiles, DoctorRepository doctors,
                       SpecialtyRepository specialties, PasswordEncoder encoder) {
        this.users = users;
        this.profiles = profiles;
        this.doctors = doctors;
        this.specialties = specialties;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional
    public User register(RegisterForm form) {
        String email = form.getEmail().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("An account with this email already exists", HttpStatus.CONFLICT);
        }
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessRuleException("Passwords do not match");
        }
        boolean asDoctor = "DOCTOR".equals(form.getAccountType());
        if (asDoctor) {
            if (form.getSpecialtyId() == null || form.getLicenseNumber() == null || form.getLicenseNumber().isBlank()
                    || form.getConsultationFee() == null || form.getConsultationFee().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessRuleException("Doctors must provide specialty, license number and a consultation fee");
            }
        }

        User user = new User();
        user.setFirstName(form.getFirstName().trim());
        user.setLastName(form.getLastName().trim());
        user.setEmail(email);
        user.setPassword(encoder.encode(form.getPassword()));
        user.setRole(asDoctor ? Role.DOCTOR : Role.PATIENT);
        user.setGdprConsent(form.isGdprConsent());
        users.save(user);

        if (asDoctor) {
            Doctor d = new Doctor();
            d.setUser(user);
            d.setSpecialty(specialties.findById(form.getSpecialtyId())
                    .orElseThrow(() -> new BusinessRuleException("Unknown specialty")));
            d.setLicenseNumber(form.getLicenseNumber().trim());
            d.setBio(form.getBio() == null || form.getBio().isBlank() ? null : form.getBio().trim());
            d.setYearsOfExperience(form.getYearsOfExperience() == null ? 0 : Math.max(0, form.getYearsOfExperience()));
            d.setConsultationFee(form.getConsultationFee());
            d.setApproved(false); // an admin must approve new doctors
            doctors.save(d);
        } else {
            PatientProfile profile = new PatientProfile();
            profile.setUser(user);
            profiles.save(profile);
        }
        return user;
    }
}
