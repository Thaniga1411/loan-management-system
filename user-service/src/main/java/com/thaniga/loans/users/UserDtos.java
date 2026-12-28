package com.thaniga.loans.users;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class UserDtos {
    private UserDtos() { }

    // 72 is the most bytes BCrypt can hash.
    public record RegisterRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull @DecimalMin("1") @Digits(integer = 10, fraction = 2) BigDecimal monthlyIncome) { }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) { }

    public record UserResponse(Long id, String fullName, String email, Role role, BigDecimal monthlyIncome) {
        static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.getMonthlyIncome());
        }
    }

    public record AuthResponse(String token, UserResponse user) { }
}
