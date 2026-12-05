package com.virtualdoctor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.entity.Doctor;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.domain.enums.AppointmentStatus;
import com.virtualdoctor.dto.BookingRequest;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.repository.AppointmentRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock AppointmentRepository appointments;
    @Mock DoctorService doctorService;
    @Mock PaymentService paymentService;

    AppointmentService service;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(appointments, doctorService, paymentService, 30, 24);
    }

    private User user(Long id) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private Appointment appointment(User patient, LocalDateTime start, AppointmentStatus status) {
        Doctor d = new Doctor();
        d.setUser(user(99L));
        Appointment a = new Appointment();
        a.setPatient(patient);
        a.setDoctor(d);
        a.setStartTime(start);
        a.setStatus(status);
        return a;
    }

    @Test
    void patientCannotCancelInsideTheCancellationWindow() {
        User patient = user(1L);
        Appointment a = appointment(patient, LocalDateTime.now().plusHours(2), AppointmentStatus.CONFIRMED);
        when(appointments.findById(10L)).thenReturn(Optional.of(a));

        assertThrows(BusinessRuleException.class, () -> service.cancel(10L, patient));
        verifyNoInteractions(paymentService);
    }

    @Test
    void patientCancelsEarlyAndSlotIsFreedAndPaymentRefunded() {
        User patient = user(1L);
        Appointment a = appointment(patient, LocalDateTime.now().plusDays(3), AppointmentStatus.CONFIRMED);
        when(appointments.findById(10L)).thenReturn(Optional.of(a));

        Appointment result = service.cancel(10L, patient);

        assertEquals(AppointmentStatus.CANCELLED, result.getStatus());
        assertNull(result.getActiveStart());
        verify(paymentService).refund(a);
    }

    @Test
    void strangerCannotCancelSomeoneElsesAppointment() {
        Appointment a = appointment(user(1L), LocalDateTime.now().plusDays(3), AppointmentStatus.CONFIRMED);
        when(appointments.findById(10L)).thenReturn(Optional.of(a));

        assertThrows(AccessDeniedException.class, () -> service.cancel(10L, user(555L)));
    }

    @Test
    void bookingFailsWhenSlotIsNotFree() {
        Doctor doctor = new Doctor();
        doctor.setConsultationFee(BigDecimal.TEN);
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        when(doctorService.getApproved(1L)).thenReturn(doctor);
        when(doctorService.computeFreeSlots(doctor, start.toLocalDate())).thenReturn(List.of());

        BookingRequest request = new BookingRequest(1L, start, "Headache", "DEMO_CARD");

        assertThrows(BusinessRuleException.class, () -> service.book(user(1L), request));
        verify(appointments, never()).saveAndFlush(any());
    }
}
