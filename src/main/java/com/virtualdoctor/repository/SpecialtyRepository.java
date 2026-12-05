package com.virtualdoctor.repository;

import com.virtualdoctor.domain.entity.Specialty;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialtyRepository extends JpaRepository<Specialty, Long> {
    List<Specialty> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
    Optional<Specialty> findByNameIgnoreCase(String name);
}
