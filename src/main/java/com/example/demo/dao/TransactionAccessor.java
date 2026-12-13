package com.example.demo.dao;

import com.example.demo.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Accessor for the {@link Transaction} model.
 */
public interface TransactionAccessor extends JpaRepository<Transaction, Long> {
}
