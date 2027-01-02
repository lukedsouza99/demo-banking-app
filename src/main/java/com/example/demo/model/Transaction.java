package com.example.demo.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Model class for a transaction between accounts in the bank.
 */
@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_account_id")
    private Account fromAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_account_id")
    private Account toAccount;

    @Column(name = "description", nullable = false)
    private String description;


    /**
     * Default constructor.
     */
    public Transaction() {
        createdAt = Instant.now();
    }


    /**
     * Constructor.
     */
    public Transaction(BigDecimal amount, Account fromAccount, Account toAccount, String description) {
        createdAt = Instant.now();
        this.amount = amount;
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.description = description;
    }


    /**
     * @return the ID of the transaction.
     */
    public Long getId() {
        return id;
    }


    /**
     * @see Transaction#getId()
     */
    public void setId(Long id) {
        this.id = id;
    }


    /**
     * @return the amount of the transaction.
     */
    public BigDecimal getAmount() {
        return amount;
    }


    /**
     * @see Transaction#getAmount()
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }


    /**
     * @return the time the transaction was created.
     */
    public Instant getCreatedAt() {
        return createdAt;
    }


    /**
     * @see Transaction#getCreatedAt()
     */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }


    /**
     * @return the origin account of the transaction.
     */
    public Account getFromAccount() {
        return fromAccount;
    }


    /**
     * @see Transaction#getFromAccount()
     */
    public void setFromAccount(Account fromAccount) {
        this.fromAccount = fromAccount;
    }


    /**
     * @return the receiving account of the transaction.
     */
    public Account getToAccount() {
        return toAccount;
    }


    /**
     * @see Transaction#getToAccount()
     */
    public void setToAccount(Account toAccount) {
        this.toAccount = toAccount;
    }


    /**
     * @return the description of the transaction.
     */
    public String getDescription() {
        return this.description;
    }


    /**
     * @see Transaction#getDescription().
     */
    public void setDescription(String description) {
        this.description = description;
    }
}
