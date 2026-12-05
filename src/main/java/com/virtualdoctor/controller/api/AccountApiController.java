package com.virtualdoctor.controller.api;

import com.virtualdoctor.service.AccountService;
import com.virtualdoctor.service.UserService;
import java.security.Principal;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class AccountApiController {

    private final AccountService accountService;
    private final UserService userService;

    public AccountApiController(AccountService accountService, UserService userService) {
        this.accountService = accountService;
        this.userService = userService;
    }

    /** GDPR data export of the logged-in user, downloaded as a JSON file. */
    @GetMapping("/export")
    public ResponseEntity<Map<String, Object>> export(Principal principal) {
        Map<String, Object> data = accountService.export(userService.getByEmail(principal.getName()));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"virtual-doctor-export.json\"")
                .body(data);
    }
}
