package com.virtualdoctor.controller.web;

import com.virtualdoctor.service.DoctorService;
import com.virtualdoctor.service.SpecialtyService;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DoctorBrowseController {

    private final DoctorService doctorService;
    private final SpecialtyService specialtyService;

    public DoctorBrowseController(DoctorService doctorService, SpecialtyService specialtyService) {
        this.doctorService = doctorService;
        this.specialtyService = specialtyService;
    }

    @GetMapping("/doctors")
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "0") long specialtyId,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("doctors", doctorService.search(specialtyId, q, page));
        model.addAttribute("specialties", specialtyService.list());
        model.addAttribute("q", q);
        model.addAttribute("specialtyId", specialtyId);
        return "doctors";
    }

    @GetMapping("/doctors/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("doctor", doctorService.getApproved(id));
        model.addAttribute("minDate", LocalDate.now().toString());
        model.addAttribute("maxDate", LocalDate.now().plusDays(DoctorService.MAX_DAYS_AHEAD).toString());
        return "doctor-detail";
    }
}
