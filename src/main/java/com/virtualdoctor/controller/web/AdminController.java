package com.virtualdoctor.controller.web;

import com.virtualdoctor.domain.enums.AppointmentStatus;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.service.AppointmentService;
import com.virtualdoctor.service.DoctorService;
import com.virtualdoctor.service.SpecialtyService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final SpecialtyService specialtyService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;

    public AdminController(SpecialtyService specialtyService, DoctorService doctorService,
                           AppointmentService appointmentService) {
        this.specialtyService = specialtyService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
    }

    /** Numbers are loaded by JavaScript from /api/admin/stats. */
    @GetMapping("/dashboard")
    public String dashboard() { return "admin/dashboard"; }

    // ---------- specialties ----------

    @GetMapping("/specialties")
    public String specialties(Model model) {
        model.addAttribute("specialties", specialtyService.list());
        return "admin/specialties";
    }

    @PostMapping("/specialties")
    public String createSpecialty(@RequestParam String name, @RequestParam(defaultValue = "") String description,
                                  RedirectAttributes redirect) {
        return run(redirect, "Specialty created.", () -> specialtyService.create(name, description));
    }

    @PostMapping("/specialties/{id}/update")
    public String updateSpecialty(@PathVariable Long id, @RequestParam String name,
                                  @RequestParam(defaultValue = "") String description, RedirectAttributes redirect) {
        return run(redirect, "Specialty updated.", () -> specialtyService.update(id, name, description));
    }

    @PostMapping("/specialties/{id}/delete")
    public String deleteSpecialty(@PathVariable Long id, RedirectAttributes redirect) {
        return run(redirect, "Specialty deleted.", () -> specialtyService.delete(id));
    }

    private String run(RedirectAttributes redirect, String success, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("successMsg", success);
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("errorMsg", e.getMessage());
        }
        return "redirect:/admin/specialties";
    }

    // ---------- doctors ----------

    @GetMapping("/doctors")
    public String doctors(Model model) {
        model.addAttribute("doctors", doctorService.listAll());
        return "admin/doctors";
    }

    @PostMapping("/doctors/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes redirect) {
        doctorService.setApproved(id, true);
        redirect.addFlashAttribute("successMsg", "Doctor approved.");
        return "redirect:/admin/doctors";
    }

    @PostMapping("/doctors/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes redirect) {
        doctorService.setApproved(id, false);
        redirect.addFlashAttribute("successMsg", "Doctor deactivated. Existing appointments stay unchanged.");
        return "redirect:/admin/doctors";
    }

    // ---------- appointments ----------

    @GetMapping("/appointments")
    public String appointments(@RequestParam(required = false) AppointmentStatus status,
                               @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("appointments", appointmentService.listAll(status, page));
        model.addAttribute("statuses", AppointmentStatus.values());
        model.addAttribute("status", status);
        return "admin/appointments";
    }
}
