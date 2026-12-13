package com.example.demo.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Model class for an account in the bank.
 */
@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private User owner;


    /**
     * Default constructor.
     */
    public Account() {}


    /**
     * Constructor.
     *
     * @param balance balance of the new account.
     * @param owner owner of the new account.
     */
    public Account(BigDecimal balance, User owner) {
        this.balance = balance;
        this.owner = owner;
    }


    /**
     * @return the ID of the account.
     */
    public Long getId() {
        return id;
    }


    /**
     * @see Account#getId()
     */
    public void setId(Long id) {
        this.id = id;
    }


    /**
     * @return the balance of the account.
     */
    public BigDecimal getBalance() {
        return balance;
    }


    /**
     * @see Account#getBalance()
     */
    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }


    /**
     * @return the owner of the account.
     */
    public User getOwner() {
        return owner;
    }


    /**
     * @see Account#getOwner()
     */
    public void setOwner(User owner) {
        this.owner = owner;
    }
}
