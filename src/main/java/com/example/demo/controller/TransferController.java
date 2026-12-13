package com.example.demo.controller;

import com.example.demo.dto.TransferRequest;
import com.example.demo.dto.TransferResponse;
import com.example.demo.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

/**
 * REST controller for handling transfer requests.
 */
@RestController
public class TransferController {

    private final TransferService transferService;


    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    /**
     * Method to handle bank transfers between two different accounts. The from account must belong to the owner of the request.
     */
    @PostMapping("/transfers")
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest request, Principal principal) {
        TransferResponse response = transferService.transfer(request, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
