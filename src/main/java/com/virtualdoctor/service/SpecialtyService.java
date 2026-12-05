package com.virtualdoctor.service;

import com.virtualdoctor.domain.entity.Specialty;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.exception.NotFoundException;
import com.virtualdoctor.repository.DoctorRepository;
import com.virtualdoctor.repository.SpecialtyRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpecialtyService {

    private final SpecialtyRepository specialties;
    private final DoctorRepository doctors;

    public SpecialtyService(SpecialtyRepository specialties, DoctorRepository doctors) {
        this.specialties = specialties;
        this.doctors = doctors;
    }

    @Transactional(readOnly = true)
    public List<Specialty> list() { return specialties.findAllByOrderByNameAsc(); }

    @Transactional
    public Specialty create(String name, String description) {
        String clean = requireName(name);
        if (specialties.existsByNameIgnoreCase(clean)) {
            throw new BusinessRuleException("A specialty with this name already exists", HttpStatus.CONFLICT);
        }
        Specialty s = new Specialty();
        s.setName(clean);
        s.setDescription(blankToNull(description));
        return specialties.save(s);
    }

    @Transactional
    public Specialty update(Long id, String name, String description) {
        Specialty s = specialties.findById(id).orElseThrow(() -> new NotFoundException("Specialty not found"));
        String clean = requireName(name);
        specialties.findByNameIgnoreCase(clean).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw new BusinessRuleException("A specialty with this name already exists", HttpStatus.CONFLICT);
        });
        s.setName(clean);
        s.setDescription(blankToNull(description));
        return s;
    }

    @Transactional
    public void delete(Long id) {
        Specialty s = specialties.findById(id).orElseThrow(() -> new NotFoundException("Specialty not found"));
        if (doctors.existsBySpecialtyId(id)) {
            throw new BusinessRuleException("This specialty is used by doctors and cannot be deleted", HttpStatus.CONFLICT);
        }
        specialties.delete(s);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 100) {
            throw new BusinessRuleException("Name is required (max. 100 characters)");
        }
        return name.trim();
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
