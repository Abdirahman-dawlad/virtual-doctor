package com.virtualdoctor.controller.web;

import com.virtualdoctor.domain.entity.Appointment;
import com.virtualdoctor.domain.entity.User;
import com.virtualdoctor.dto.ProfileForm;
import com.virtualdoctor.exception.NotFoundException;
import com.virtualdoctor.service.AccountService;
import com.virtualdoctor.service.AppointmentService;
import com.virtualdoctor.service.ConsultationService;
import com.virtualdoctor.service.PaymentService;
import com.virtualdoctor.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/patient")
@PreAuthorize("hasRole('PATIENT')")
public class PatientController {

    private final UserService userService;
    private final AppointmentService appointmentService;
    private final ConsultationService consultationService;
    private final PaymentService paymentService;
    private final AccountService accountService;

    public PatientController(UserService userService, AppointmentService appointmentService,
                             ConsultationService consultationService, PaymentService paymentService,
                             AccountService accountService) {
        this.userService = userService;
        this.appointmentService = appointmentService;
        this.consultationService = consultationService;
        this.paymentService = paymentService;
        this.accountService = accountService;
    }

    @GetMapping("/appointments")
    public String appointments(Principal principal, Model model) {
        model.addAttribute("appointments", appointmentService.listForPatient(userService.getByEmail(principal.getName())));
        return "patient/appointments";
    }

    @GetMapping("/appointments/{id}")
    public String appointment(@PathVariable Long id, Principal principal, Model model) {
        Appointment a = appointmentService.getForPatient(id, userService.getByEmail(principal.getName()));
        model.addAttribute("appointment", a);
        model.addAttribute("payment", paymentService.findByAppointment(id));
        model.addAttribute("consultation", consultationService.findDetail(id).orElse(null));
        return "patient/appointment-detail";
    }

    @GetMapping("/appointments/{id}/prescription")
    public String prescription(@PathVariable Long id, Principal principal, Model model) {
        Appointment a = appointmentService.getForPatient(id, userService.getByEmail(principal.getName()));
        model.addAttribute("appointment", a);
        model.addAttribute("consultation", consultationService.findDetail(id)
                .orElseThrow(() -> new NotFoundException("No prescription available for this appointment")));
        return "patient/prescription-print";
    }

    @GetMapping("/account")
    public String account(Principal principal, Model model) {
        User user = userService.getByEmail(principal.getName());
        if (!model.containsAttribute("profileForm")) {
            var profile = accountService.getProfile(user);
            ProfileForm form = new ProfileForm();
            form.setDateOfBirth(profile.getDateOfBirth());
            form.setPhone(profile.getPhone());
            form.setAllergies(profile.getAllergies());
            model.addAttribute("profileForm", form);
        }
        model.addAttribute("user", user);
        return "patient/account";
    }

    @PostMapping("/account/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileForm form, BindingResult result,
                                Principal principal, Model model, RedirectAttributes redirect) {
        User user = userService.getByEmail(principal.getName());
        if (result.hasErrors()) {
            model.addAttribute("user", user);
            return "patient/account";
        }
        accountService.updateProfile(user, form);
        redirect.addFlashAttribute("successMsg", "Profile saved.");
        return "redirect:/patient/account";
    }

    @PostMapping("/account/delete")
    public String deleteAccount(@RequestParam(defaultValue = "false") boolean confirm, Principal principal,
                                HttpServletRequest request, RedirectAttributes redirect) throws ServletException {
        if (!confirm) {
            redirect.addFlashAttribute("errorMsg", "Please tick the confirmation box to delete your account.");
            return "redirect:/patient/account";
        }
        accountService.deleteAccount(userService.getByEmail(principal.getName()));
        request.logout();
        return "redirect:/?deleted";
    }
}
