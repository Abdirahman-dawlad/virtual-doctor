package com.virtualdoctor.controller.web;

import com.virtualdoctor.dto.RegisterForm;
import com.virtualdoctor.exception.BusinessRuleException;
import com.virtualdoctor.service.SpecialtyService;
import com.virtualdoctor.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final UserService userService;
    private final SpecialtyService specialtyService;

    public AuthController(UserService userService, SpecialtyService specialtyService) {
        this.userService = userService;
        this.specialtyService = specialtyService;
    }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegisterForm());
        model.addAttribute("specialties", specialtyService.list());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result, Model model) {
        if (!result.hasErrors()) {
            try {
                userService.register(form);
                return "redirect:/login?registered";
            } catch (BusinessRuleException e) {
                result.reject("register.failed", e.getMessage());
            }
        }
        model.addAttribute("specialties", specialtyService.list());
        return "register";
    }
}
