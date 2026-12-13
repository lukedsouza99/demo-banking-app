package com.example.demo.service;

import com.example.demo.dao.UserAccessor;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.dto.UserResponse;
import com.example.demo.exception.UserAlreadyExistsException;
import com.example.demo.model.Account;
import com.example.demo.model.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Service for handling {@link User} models.
 */
@Service
public class UserService {

    private final UserAccessor userAccessor;
    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;


    public UserService(UserAccessor userAccessor, AccountService accountService, PasswordEncoder passwordEncoder) {
        this.userAccessor = userAccessor;
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
    }


    @Transactional
    public UserResponse register(RegisterRequest registerRequest) {
        String username = registerRequest.username().toLowerCase(Locale.ROOT);
        if (userAccessor.existsByUsername(username)) {
            throw new UserAlreadyExistsException("Username already exists");
        }
        User user = new User(username, passwordEncoder.encode(registerRequest.password()));
        User savedUser = userAccessor.save(user);
        accountService.saveNewAccount(new Account(BigDecimal.ZERO, savedUser));
        return new UserResponse(savedUser.getId(), savedUser.getUsername());
    }
}
