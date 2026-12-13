package com.example.demo.service;

import com.example.demo.dao.AccountAccessor;
import com.example.demo.dto.AccountResponse;
import com.example.demo.exception.AccountNotFoundException;
import com.example.demo.model.Account;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Service for handling {@link Account} models.
 */
@Service
public class AccountService {

    private final AccountAccessor accountAccessor;

    public AccountService(AccountAccessor accountAccessor) {
        this.accountAccessor = accountAccessor;
    }


    /**
     * Saves a new account to the database.
     */
    @Transactional
    public void saveNewAccount(Account account) {
        accountAccessor.save(account);
    }


    /**
     * Returns a list of {@link AccountResponse} for the given username.
     */
    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsForUser(String username) {
        List<Account> accounts = accountAccessor.findByOwnerUsername(username.toLowerCase(Locale.ROOT));
        return accounts.stream().map(account -> new AccountResponse(account.getId(),account.getBalance())).toList();
    }


    /**
     * Returns a {@link AccountResponse} for the given username and id.
     */
    @Transactional(readOnly = true)
    public AccountResponse getAccountForUser(Long id, String username) {
        return accountAccessor
                .findByIdAndOwnerUsername(id, username.toLowerCase(Locale.ROOT))
                .map(account -> new AccountResponse(account.getId(), account.getBalance()))
                .orElseThrow(() -> new AccountNotFoundException("Account not found."));
    }
}
