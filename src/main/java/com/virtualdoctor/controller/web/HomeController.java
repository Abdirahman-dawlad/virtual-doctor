package com.virtualdoctor.controller.web;

import com.virtualdoctor.service.DoctorService;
import com.virtualdoctor.service.SpecialtyService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final SpecialtyService specialtyService;
    private final DoctorService doctorService;

    public HomeController(SpecialtyService specialtyService, DoctorService doctorService) {
        this.specialtyService = specialtyService;
        this.doctorService = doctorService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("specialties", specialtyService.list());
        model.addAttribute("doctors", doctorService.search(0L, "", 0).getContent().stream().limit(6).toList());
        return "index";
    }
}
