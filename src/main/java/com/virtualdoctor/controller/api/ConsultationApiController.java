package com.virtualdoctor.controller.api;

import com.virtualdoctor.dto.ConsultationRequest;
import com.virtualdoctor.service.ConsultationService;
import com.virtualdoctor.service.UserService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/consultations")
public class ConsultationApiController {

    private final ConsultationService consultationService;
    private final UserService userService;

    public ConsultationApiController(ConsultationService consultationService, UserService userService) {
        this.consultationService = consultationService;
        this.userService = userService;
    }

    /** Doctor completes the consultation of an in-progress appointment (notes, diagnosis, prescriptions). */
    @PostMapping("/{appointmentId}")
    public ResponseEntity<Map<String, Object>> complete(@PathVariable Long appointmentId,
                                                        @Valid @RequestBody ConsultationRequest request,
                                                        Principal principal) {
        consultationService.complete(appointmentId, userService.getByEmail(principal.getName()), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("appointmentId", appointmentId, "status", "COMPLETED"));
    }
}
