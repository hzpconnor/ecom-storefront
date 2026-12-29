package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.shopbff.client.dto.RegisterRequest;
import com.xinxi.ecom.shopbff.client.dto.UserProfileDto;
import com.xinxi.ecom.shopbff.service.AccountService;
import com.xinxi.ecom.shopbff.service.SessionService;
import com.xinxi.ecom.shopbff.view.SessionUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Session and registration.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final SessionService sessionService;
    private final AccountService accountService;

    public AuthController(SessionService sessionService, AccountService accountService) {
        this.sessionService = sessionService;
        this.accountService = accountService;
    }

    @GetMapping("/me")
    public SessionUser me() {
        return sessionService.current();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserProfileDto register(@Valid @RequestBody RegisterRequest request) {
        return accountService.register(request);
    }
}
