package com.thaniga.loans.users;

import com.thaniga.loans.users.UserDtos.AuthResponse;
import com.thaniga.loans.users.UserDtos.LoginRequest;
import com.thaniga.loans.users.UserDtos.RegisterRequest;
import com.thaniga.loans.users.UserDtos.UserResponse;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final String dummyHash;

    public UserService(UserRepository users, PasswordEncoder passwords, TokenService tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.dummyHash = passwords.encode("no-such-user");
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalise(request.email());
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        // The role is fixed here, so nobody can sign up as a loan officer.
        User user = users.save(new User(request.fullName().trim(), email,
                passwords.encode(request.password()), Role.CUSTOMER, request.monthlyIncome()));
        return new AuthResponse(tokens.issue(user), UserResponse.from(user));
    }

    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(normalise(request.email())).orElse(null);
        // Always run one hash check, so response time doesn't reveal which emails exist.
        boolean matches = passwords.matches(request.password(), user == null ? dummyHash : user.getPasswordHash());
        if (user == null || !matches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password");
        }
        return new AuthResponse(tokens.issue(user), UserResponse.from(user));
    }

    public UserResponse get(Long id) {
        return users.findById(id).map(UserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
