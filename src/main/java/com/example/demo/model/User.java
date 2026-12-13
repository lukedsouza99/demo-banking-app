package com.example.demo.model;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Model class for a user of the bank.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;


    /**
     * Default constructor.
     */
    public User() {
        createdAt = Instant.now();
    }


    /**
     * Constructor.
     *
     * @param username username of the user.
     * @param passwordHash password hash of the user.
     */
    public User(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
        createdAt = Instant.now();
    }


    /**
     * @return the ID of the user.
     */
    public Long getId() {
        return id;
    }


    /**
     * @see User#getId()
     */
    public void setId(Long id) {
        this.id = id;
    }


    /**
     * @return the username.
     */
    public String getUsername() {
        return username;
    }


    /**
     * @see User#getUsername()
     */
    public void setUsername(String username) {
        this.username = username;
    }


    /**
     * @return the password hash of the user.
     */
    public String getPasswordHash() {
        return passwordHash;
    }


    /**
     * @see User#getPasswordHash()
     */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }


    /**
     * @return the time the user was created.
     */
    public Instant getCreatedAt() {
        return createdAt;
    }


    /**
     * @see User#getCreatedAt()
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
