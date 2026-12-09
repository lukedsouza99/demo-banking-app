package com.example.demo.dao;

import com.example.demo.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


/**
 * Accessor for the {@link Account} model.
 */
public interface AccountAccessor extends JpaRepository<Account, Long> {

    /**
     * @return the list of accounts belonging to the owner.
     */
    List<Account> findByOwnerId(Long ownerId);
}
