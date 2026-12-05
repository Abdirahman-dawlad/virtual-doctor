package com.virtualdoctor.controller.api;

import com.virtualdoctor.dto.AppointmentResponse;
import com.virtualdoctor.dto.BookingRequest;
import com.virtualdoctor.service.AppointmentService;
import com.virtualdoctor.service.UserService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentApiController {

    private final AppointmentService appointmentService;
    private final UserService userService;

    public AppointmentApiController(AppointmentService appointmentService, UserService userService) {
        this.appointmentService = appointmentService;
        this.userService = userService;
    }

    /** Patient books a slot; the simulated payment is created in the same transaction. */
    @PostMapping
    public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody BookingRequest request, Principal principal) {
        var appointment = appointmentService.book(userService.getByEmail(principal.getName()), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(AppointmentResponse.from(appointment));
    }

    /** Patient (24h rule) or treating doctor cancels an appointment. */
    @PostMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id, Principal principal) {
        return AppointmentResponse.from(appointmentService.cancel(id, userService.getByEmail(principal.getName())));
    }
}
