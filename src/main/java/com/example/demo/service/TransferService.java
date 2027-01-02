package com.example.demo.service;

import com.example.demo.dao.AccountAccessor;
import com.example.demo.dao.TransactionAccessor;
import com.example.demo.dto.TransferRequest;
import com.example.demo.dto.TransferResponse;
import com.example.demo.exception.AccountNotFoundException;
import com.example.demo.exception.InsufficientFundsException;
import com.example.demo.exception.InvalidTransferException;
import com.example.demo.model.Account;
import com.example.demo.model.Transaction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Service for handling transfers between accounts.
 */
@Service
public class TransferService {

    private final AccountAccessor accountAccessor;

    private final TransactionAccessor transactionAccessor;

    public TransferService(AccountAccessor accountAccessor, TransactionAccessor transactionAccessor) {
        this.accountAccessor = accountAccessor;
        this.transactionAccessor = transactionAccessor;
    }


    /**
     * Handles transfer requests between two accounts.
     */
    @Transactional
    public TransferResponse transfer(TransferRequest request, String username) {
        if (request.toAccountId().equals(request.fromAccountId())) {
            throw new InvalidTransferException("Cannot transfer between the same account.");
        }
        Account account1 = accountAccessor.findByIdForUpdate(Math.min(request.fromAccountId(), request.toAccountId())).orElseThrow(() -> new AccountNotFoundException("Account doesn't exist"));
        Account account2 = accountAccessor.findByIdForUpdate(Math.max(request.fromAccountId(), request.toAccountId())).orElseThrow(() -> new AccountNotFoundException("Account doesn't exist"));

        Account fromAccount;
        Account toAccount;

        if (account1.getId().equals(request.fromAccountId())) {
            fromAccount = account1;
            toAccount = account2;
        } else {
            fromAccount = account2;
            toAccount = account1;
        }

        if (!fromAccount.getOwner().getUsername().toLowerCase(Locale.ROOT).equals(username.toLowerCase(Locale.ROOT))) {
            throw new AccountNotFoundException("Account doesn't exist.");
        }
        if (fromAccount.getBalance().compareTo(request.amount()) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }
        fromAccount.setBalance(fromAccount.getBalance().subtract(request.amount()));
        toAccount.setBalance(toAccount.getBalance().add(request.amount()));
        Transaction transaction = transactionAccessor.save(new Transaction(request.amount(), fromAccount, toAccount, request.description()));
        return new TransferResponse(transaction.getId(), fromAccount.getId(), toAccount.getId(), request.amount(), transaction.getCreatedAt(), transaction.getDescription());
    }
}
