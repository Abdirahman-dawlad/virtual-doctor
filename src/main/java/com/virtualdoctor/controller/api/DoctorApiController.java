package com.virtualdoctor.controller.api;

import com.virtualdoctor.dto.DoctorSummary;
import com.virtualdoctor.service.DoctorService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/doctors")
public class DoctorApiController {

    private final DoctorService doctorService;

    public DoctorApiController(DoctorService doctorService) { this.doctorService = doctorService; }

    @GetMapping
    public PagedModel<DoctorSummary> search(@RequestParam(defaultValue = "") String q,
                                            @RequestParam(defaultValue = "0") long specialtyId,
                                            @RequestParam(defaultValue = "0") int page) {
        return new PagedModel<>(doctorService.search(specialtyId, q, page).map(DoctorSummary::from));
    }

    /** Free start times ("09:00", "09:30", ...) of a doctor on a given date (yyyy-MM-dd). */
    @GetMapping("/{id}/slots")
    public List<String> slots(@PathVariable Long id,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return doctorService.freeSlots(id, date).stream().map(LocalTime::toString).toList();
    }
}
