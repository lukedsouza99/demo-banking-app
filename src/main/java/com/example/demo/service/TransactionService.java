package com.example.demo.service;

import com.example.demo.dao.TransactionAccessor;
import com.example.demo.dto.TransferResponse;
import com.example.demo.model.Transaction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Service for handling {@link Transaction} models.
 */
@Service
public class TransactionService {

    private final TransactionAccessor transactionAccessor;

    public TransactionService(TransactionAccessor transactionAccessor) {
        this.transactionAccessor = transactionAccessor;
    }


    /**
     * Returns a list of {@link TransferResponse} for the given username and description.
     */
    @Transactional(readOnly = true)
    public List<TransferResponse> getTransactionsForUserAndDescription(String username, String description) {
        List<Transaction> transactions = transactionAccessor.findByUsernameAndDescription(username.toLowerCase(Locale.ROOT), description);
        return transactions.stream().map(transaction -> new TransferResponse(transaction.getId(),transaction.getFromAccount().getId(), transaction.getToAccount().getId(), transaction.getAmount(), transaction.getCreatedAt(), transaction.getDescription())).toList();
    }
}
