package com.example.pricechecker.account;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.example.pricechecker.account.AccountDtos.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminAccountController {
    private final AccountService accountService;

    public AdminAccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountResponse> listAccounts() {
        return accountService.listAccounts();
    }

    @PatchMapping("/{email}/role")
    public AccountResponse updateRole(
            @PathVariable String email,
            @Valid @RequestBody RoleUpdateRequest request
    ) {
        return accountService.updateRole(email, request.role());
    }

    @PatchMapping("/{email}/status")
    public AccountResponse updateStatus(
            @PathVariable String email,
            @AuthenticationPrincipal String administratorEmail,
            @Valid @RequestBody StatusUpdateRequest request
    ) {
        return accountService.updateStatus(email, request.status(), administratorEmail);
    }

    @PutMapping("/{email}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(
            @PathVariable String email,
            @Valid @RequestBody AdminPasswordResetRequest request
    ) {
        accountService.resetPassword(email, request.newPassword());
    }

    @DeleteMapping("/{email}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(
            @PathVariable String email,
            @AuthenticationPrincipal String administratorEmail
    ) {
        accountService.deleteAccount(email, administratorEmail);
    }
}
