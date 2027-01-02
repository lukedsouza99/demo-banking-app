package com.example.demo.dao;

import com.example.demo.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Accessor for the {@link Transaction} model.
 */
public interface TransactionAccessor extends JpaRepository<Transaction, Long> {


    @Query("SELECT a from Transaction a WHERE LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) AND (a.fromAccount.owner.username = :username OR a.toAccount.owner.username = :username) ORDER BY a.createdAt DESC")
    List<Transaction> findByUsernameAndDescription(@Param("username") String username, @Param("search") String search);
}
