package com.swapnil.ledger.account;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "accounts")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance = BigDecimal.ZERO.setScale(4);

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected Account() {}


    private Account(AccountType type , String code) {
        this.type = type;
        this.code = code;
        this.status = AccountStatus.ACTIVE;
        this.balance = BigDecimal.ZERO.setScale(4 , RoundingMode.UNNECESSARY);


    }
    public static Account createCustomer() {
        return new Account(AccountType.CUSTOMER, null);
    }
    @PrePersist
    void onCreate(){
        if(this.createdAt == null){
            this.createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = (balance == null) ? null : balance.setScale(4, RoundingMode.UNNECESSARY);
    }

    public AccountStatus getStatus() {
        return status;
    }


    public AccountType getType() {
        return type;
    }


    public Long getVersion() {
        return version;
    }

    public void setStatus(AccountStatus status) {
        this.status = status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
