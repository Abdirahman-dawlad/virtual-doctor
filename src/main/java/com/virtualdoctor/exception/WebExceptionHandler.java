package com.virtualdoctor.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/** Error pages for the Thymeleaf controllers. Access-denied is left to Spring Security (403 page). */
@ControllerAdvice(basePackages = "com.virtualdoctor.controller.web")
public class WebExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public String notFound(NotFoundException e, Model model, HttpServletResponse response) {
        return render(HttpStatus.NOT_FOUND, e.getMessage(), model, response);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public String business(BusinessRuleException e, Model model, HttpServletResponse response) {
        return render(e.getStatus(), e.getMessage(), model, response);
    }

    private String render(HttpStatus status, String message, Model model, HttpServletResponse response) {
        response.setStatus(status.value());
        model.addAttribute("status", status.value());
        model.addAttribute("message", message);
        return "error";
    }
}
