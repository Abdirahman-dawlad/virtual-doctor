package com.virtualdoctor.domain.entity;

import com.virtualdoctor.domain.enums.AppointmentStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "appointments",
       uniqueConstraints = @UniqueConstraint(name = "uk_doctor_active_start", columnNames = {"doctor_id", "active_start"}))
public class Appointment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "patient_id", nullable = false)
    private User patient;
    @ManyToOne(optional = false) @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;
    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;
    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private AppointmentStatus status = AppointmentStatus.REQUESTED;
    @Column(length = 1000)
    private String reason;
    /** Equals startTime while the appointment blocks its slot, NULL otherwise. Backs the unique constraint. */
    @Column(name = "active_start")
    private LocalDateTime activeStart;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public User getPatient() { return patient; }
    public void setPatient(User patient) { this.patient = patient; }
    public Doctor getDoctor() { return doctor; }
    public void setDoctor(Doctor doctor) { this.doctor = doctor; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; refreshActiveStart(); }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus status) { this.status = status; refreshActiveStart(); }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public LocalDateTime getActiveStart() { return activeStart; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public boolean isCancellable() { return status.canTransitionTo(AppointmentStatus.CANCELLED); }

    private void refreshActiveStart() {
        this.activeStart = (status != null && status.blocksSlot()) ? startTime : null;
    }
}
