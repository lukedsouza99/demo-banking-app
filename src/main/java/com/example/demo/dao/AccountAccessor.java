package com.example.demo.dao;

import com.example.demo.model.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;


/**
 * Accessor for the {@link Account} model.
 */
public interface AccountAccessor extends JpaRepository<Account, Long> {

    /**
     * @return the list of accounts belonging to the owner.
     */
    List<Account> findByOwnerId(Long ownerId);


    /**
     * @return the list of accounts belonging to the owner with the given username.
     */
    List<Account> findByOwnerUsername(String username);


    /**
     * @return the account with the given ID belonging to the owner with the given username if exists.
     */
    Optional<Account> findByIdAndOwnerUsername(Long id, String username);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a from Account a WHERE a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);

}
