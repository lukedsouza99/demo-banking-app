package com.example.demo.controller;

import com.example.demo.dto.TransferResponse;
import com.example.demo.service.TransactionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/**
 * REST controller for handling transaction requests.
 */
@RestController
public class TransactionController {

    private final TransactionService transactionService;


    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    /**
     * Method to handle loading transactions with a given description.
     */
    @GetMapping("/transactions")
    public List<TransferResponse> transactions(@RequestParam(defaultValue = "") String search, Principal principal) {
        return transactionService.getTransactionsForUserAndDescription(principal.getName(), search);
    }
}
