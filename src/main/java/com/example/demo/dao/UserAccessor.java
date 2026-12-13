package com.example.demo.dao;

import com.example.demo.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Accessor for the {@link User} model.
 */
public interface UserAccessor extends JpaRepository<User, Long> {


    /**
     * @return the user with the given username if present.
     */
    Optional<User> findByUsername(String username);


    /**
     * @return whether a user with the given username exists.
     */
    boolean existsByUsername(String username);
}
