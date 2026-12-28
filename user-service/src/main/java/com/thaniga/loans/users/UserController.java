package com.thaniga.loans.users;

import com.thaniga.loans.users.UserDtos.AuthResponse;
import com.thaniga.loans.users.UserDtos.LoginRequest;
import com.thaniga.loans.users.UserDtos.RegisterRequest;
import com.thaniga.loans.users.UserDtos.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    @PostMapping("/auth/login")
    AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping("/users/me")
    UserResponse me(Authentication auth) {
        return service.get(Long.valueOf(auth.getName()));
    }

    /** Customers can read only their own profile. Officers can read any. */
    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('OFFICER') or authentication.name == #id.toString()")
    UserResponse get(@PathVariable("id") Long id) {
        return service.get(id);
    }
}
