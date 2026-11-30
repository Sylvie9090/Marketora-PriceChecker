package com.example.pricechecker.account;

import com.example.pricechecker.security.JwtService;
import com.example.pricechecker.product.PriceAlertRepository;
import com.example.pricechecker.product.SavedProductRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import static com.example.pricechecker.account.AccountDtos.AccountResponse;
import static com.example.pricechecker.account.AccountDtos.AuthResponse;

@Service
public class AccountService {
    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Duration tokenLifetime;
    private final SavedProductRepository savedProducts;
    private final PriceAlertRepository priceAlerts;

    public AccountService(
            UserAccountRepository accounts,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            SavedProductRepository savedProducts,
            PriceAlertRepository priceAlerts,
            @Value("${app.security.token-lifetime}")
            Duration tokenLifetime
    ) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.savedProducts = savedProducts;
        this.priceAlerts = priceAlerts;
        this.tokenLifetime = tokenLifetime;
    }

    @Transactional
    public AuthResponse register(AccountDtos.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (accounts.existsByEmail(email)) {
            throw new AccountConflictException("An account already exists for that email.");
        }
        if (!PasswordPolicy.isStrong(request.password())) {
            throw new InvalidAccountRequestException(
                    "Password must be at least 8 characters and include uppercase and lowercase letters, "
                            + "a number, and a symbol.");
        }
        AccountRole role = request.role() == null ? AccountRole.SHOPPER : request.role();
        if (role == AccountRole.ADMINISTRATOR) {
            throw new InvalidAccountRequestException(
                    "Administrator accounts are provisioned by the system operator.");
        }
        String phoneNumber = request.phoneNumber() == null || request.phoneNumber().isBlank()
                ? null : request.phoneNumber();
        UserAccount account = new UserAccount(
                email,
                phoneNumber,
                passwordEncoder.encode(request.password()),
                role);
        try {
            return authenticationResponse(accounts.saveAndFlush(account));
        } catch (DataIntegrityViolationException exception) {
            throw new AccountConflictException("An account already exists for that email.");
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse login(AccountDtos.LoginRequest request) {
        UserAccount account = accounts.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(() -> new BadCredentialsException("Email or password is incorrect."));
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())
                || account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadCredentialsException("Email or password is incorrect.");
        }
        return authenticationResponse(account);
    }

    @Transactional(readOnly = true)
    public AccountResponse currentAccount(String email) {
        return AccountResponse.from(findAccount(email));
    }

    @Transactional
    public void changePassword(String email, AccountDtos.ChangePasswordRequest request) {
        UserAccount account = findAccount(email);
        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect.");
        }
        if (!PasswordPolicy.isStrong(request.newPassword())) {
            throw new InvalidAccountRequestException(
                    "Password must be at least 8 characters and include uppercase and lowercase letters, "
                            + "a number, and a symbol.");
        }
        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> listAccounts() {
        return accounts.findAllByOrderByCreatedAtAsc().stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional
    public AccountResponse updateRole(String email, AccountRole newRole) {
        if (newRole == null) {
            throw new InvalidAccountRequestException("A role is required.");
        }
        UserAccount account = findAccount(email);
        if (account.getRole() == AccountRole.ADMINISTRATOR && newRole != AccountRole.ADMINISTRATOR
                && account.getStatus() == AccountStatus.ACTIVE
                && accounts.countByRoleAndStatus(AccountRole.ADMINISTRATOR, AccountStatus.ACTIVE) <= 1) {
            throw new InvalidAccountRequestException("The last active administrator cannot be demoted.");
        }
        account.setRole(newRole);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse updateStatus(String email, AccountStatus status, String administratorEmail) {
        if (status == null) {
            throw new InvalidAccountRequestException("An account status is required.");
        }
        UserAccount account = findAccount(email);
        if (account.getEmail().equalsIgnoreCase(normalizeEmail(administratorEmail))
                && status == AccountStatus.SUSPENDED) {
            throw new InvalidAccountRequestException("Administrators cannot suspend their own account.");
        }
        if (account.getRole() == AccountRole.ADMINISTRATOR && status == AccountStatus.SUSPENDED
                && accounts.countByRoleAndStatus(AccountRole.ADMINISTRATOR, AccountStatus.ACTIVE) <= 1) {
            throw new InvalidAccountRequestException("The last active administrator cannot be suspended.");
        }
        account.setStatus(status);
        return AccountResponse.from(account);
    }

    @Transactional
    public void deleteAccount(String email, String administratorEmail) {
        UserAccount account = findAccount(email);
        if (account.getEmail().equalsIgnoreCase(normalizeEmail(administratorEmail))) {
            throw new InvalidAccountRequestException("Administrators cannot delete their own account.");
        }
        if (account.getRole() == AccountRole.ADMINISTRATOR
                && account.getStatus() == AccountStatus.ACTIVE
                && accounts.countByRoleAndStatus(AccountRole.ADMINISTRATOR, AccountStatus.ACTIVE) <= 1) {
            throw new InvalidAccountRequestException("The last active administrator cannot be deleted.");
        }
        savedProducts.deleteAllByAccountEmail(account.getEmail());
        priceAlerts.deleteAllByAccountEmail(account.getEmail());
        accounts.delete(account);
    }

    @Transactional
    public void resetPassword(String email, String newPassword) {
        if (!PasswordPolicy.isStrong(newPassword)) {
            throw new InvalidAccountRequestException(
                    "Password must be at least 8 characters and include uppercase and lowercase letters, "
                            + "a number, and a symbol.");
        }
        UserAccount account = findAccount(email);
        account.setPasswordHash(passwordEncoder.encode(newPassword));
    }

    @Transactional
    public void ensureBootstrapAdministrator(String email, String password) {
        if (email == null || email.isBlank()) return;
        if (!PasswordPolicy.isStrong(password)) {
            throw new IllegalStateException(
                    "APP_BOOTSTRAP_ADMIN_PASSWORD must meet the strong password policy.");
        }
        String normalizedEmail = normalizeEmail(email);
        UserAccount account = accounts.findByEmail(normalizedEmail).orElseGet(() ->
                new UserAccount(normalizedEmail, null, passwordEncoder.encode(password),
                        AccountRole.ADMINISTRATOR));
        account.setRole(AccountRole.ADMINISTRATOR);
        account.setStatus(AccountStatus.ACTIVE);
        try {
            accounts.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new AccountConflictException("Unable to provision the configured administrator.");
        }
    }

    private UserAccount findAccount(String email) {
        return accounts.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new EntityNotFoundException("Account not found."));
    }

    private AuthResponse authenticationResponse(UserAccount account) {
        return new AuthResponse(jwtService.issue(account), "Bearer",
                tokenLifetime.toSeconds(), AccountResponse.from(account));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
