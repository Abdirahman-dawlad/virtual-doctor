package com.virtualdoctor.controller.web;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.entity.Doctor;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.service.AccountService;
import com.virtualdoctor.service.AppointmentService;
import com.virtualdoctor.service.ConsultationService;
import com.virtualdoctor.service.DoctorService;
import com.virtualdoctor.service.UserService;
import java.security.Principal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/doctor")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorPortalController {

    private final UserService userService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final ConsultationService consultationService;
    private final AccountService accountService;

    public DoctorPortalController(UserService userService, DoctorService doctorService,
                                  AppointmentService appointmentService, ConsultationService consultationService,
                                  AccountService accountService) {
        this.userService = userService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.consultationService = consultationService;
        this.accountService = accountService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        Doctor doctor = doctorService.getByUser(me(principal));
        model.addAttribute("doctor", doctor);
        model.addAttribute("requests", appointmentService.requestsFor(doctor));
        model.addAttribute("upcoming", appointmentService.upcomingFor(doctor));
        model.addAttribute("recent", appointmentService.recentCompletedFor(doctor));
        return "doctor/dashboard";
    }

    // ---------- availability ----------

    @GetMapping("/availability")
    public String availability(Principal principal, Model model) {
        Doctor doctor = doctorService.getByUser(me(principal));
        model.addAttribute("doctor", doctor);
        model.addAttribute("windows", doctorService.listAvailability(doctor));
        model.addAttribute("days", DayOfWeek.values());
        return "doctor/availability";
    }

    @PostMapping("/availability")
    public String addAvailability(@RequestParam DayOfWeek dayOfWeek,
                                  @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
                                  @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime endTime,
                                  Principal principal, RedirectAttributes redirect) {
        try {
            doctorService.addAvailability(doctorService.getByUser(me(principal)), dayOfWeek, startTime, endTime);
            redirect.addFlashAttribute("successMsg", "Working window added.");
        } catch (com.virtualdoctor.exception.BusinessRuleException e) {
            redirect.addFlashAttribute("errorMsg", e.getMessage());
        }
        return "redirect:/doctor/availability";
    }

    @PostMapping("/availability/{id}/delete")
    public String deleteAvailability(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        doctorService.deleteAvailability(doctorService.getByUser(me(principal)), id);
        redirect.addFlashAttribute("successMsg", "Working window removed.");
        return "redirect:/doctor/availability";
    }

    // ---------- appointment actions ----------

    @PostMapping("/appointments/{id}/confirm")
    public String confirm(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        appointmentService.confirm(id, me(principal));
        redirect.addFlashAttribute("successMsg", "Appointment confirmed.");
        return "redirect:/doctor/dashboard";
    }

    @PostMapping("/appointments/{id}/reject")
    public String reject(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        appointmentService.reject(id, me(principal));
        redirect.addFlashAttribute("successMsg", "Appointment rejected and payment refunded.");
        return "redirect:/doctor/dashboard";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        appointmentService.cancel(id, me(principal));
        redirect.addFlashAttribute("successMsg", "Appointment cancelled and payment refunded.");
        return "redirect:/doctor/dashboard";
    }

    @PostMapping("/appointments/{id}/start")
    public String start(@PathVariable Long id, Principal principal) {
        appointmentService.start(id, me(principal));
        return "redirect:/doctor/appointments/" + id;
    }

    @GetMapping("/appointments/{id}")
    public String consultation(@PathVariable Long id, Principal principal, Model model) {
        Appointment a = appointmentService.loadForDoctor(id, me(principal));
        model.addAttribute("appointment", a);
        model.addAttribute("profile", accountService.getProfile(a.getPatient()));
        model.addAttribute("consultation", consultationService.findDetail(id).orElse(null));
        return "doctor/consultation";
    }

    private User me(Principal principal) { return userService.getByEmail(principal.getName()); }
}
