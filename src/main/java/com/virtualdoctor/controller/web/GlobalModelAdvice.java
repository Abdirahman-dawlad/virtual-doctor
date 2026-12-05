package com.virtualdoctor.controller.web;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Makes login state and role flags available to every Thymeleaf template (used by the navbar). */
@ControllerAdvice(basePackages = "com.virtualdoctor.controller.web")
public class GlobalModelAdvice {

    @ModelAttribute
    public void addUserInfo(HttpServletRequest request, Model model) {
        Principal principal = request.getUserPrincipal();
        model.addAttribute("loggedIn", principal != null);
        model.addAttribute("userEmail", principal != null ? principal.getName() : null);
        model.addAttribute("isAdmin", request.isUserInRole("ADMIN"));
        model.addAttribute("isDoctor", request.isUserInRole("DOCTOR"));
        model.addAttribute("isPatient", request.isUserInRole("PATIENT"));
    }
}
