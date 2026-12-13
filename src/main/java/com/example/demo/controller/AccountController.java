package com.example.demo.controller;

import com.example.demo.dto.AccountResponse;
import com.example.demo.service.AccountService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/**
 * REST controller for handling account requests.
 */
@RestController
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }


    /**
     * Method for returning all accounts belonging to the correct owner.
     */
    @GetMapping("/accounts")
    public List<AccountResponse> getAccounts(Principal principal) {
        return accountService.getAccountsForUser(principal.getName());
    }


    /**
     * Method for returning the account with the given ID belonging to the correct owner.
     */
    @GetMapping("/accounts/{id}")
    public AccountResponse getAccount(@PathVariable Long id, Principal principal) {
        return accountService.getAccountForUser(id, principal.getName());
    }
}
