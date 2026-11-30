package com.example.pricechecker.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, String> {
    Optional<UserAccount> findByEmail(String email);

    boolean existsByEmail(String email);

    List<UserAccount> findAllByOrderByCreatedAtAsc();

    long countByRole(AccountRole role);

    long countByRoleAndStatus(AccountRole role, AccountStatus status);
}
