package com.virtualdoctor.repository;

import com.virtualdoctor.domain.entity.Doctor;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByUserId(Long userId);

    boolean existsBySpecialtyId(Long specialtyId);

    long countByApproved(boolean approved);

    /** specialtyId = 0 means "all specialties", q = "" means "any name". */
    @Query("""
           select d from Doctor d
           where d.approved = true and d.user.enabled = true
             and (:specialtyId = 0L or d.specialty.id = :specialtyId)
             and (:q = '' or lower(concat(d.user.firstName, ' ', d.user.lastName)) like lower(concat('%', :q, '%')))
           """)
    Page<Doctor> search(@Param("specialtyId") long specialtyId, @Param("q") String q, Pageable pageable);
}
