package com.swapnil.ledger.account.dto;

import com.swapnil.ledger.account.Account;
import com.swapnil.ledger.account.AccountStatus;
import com.swapnil.ledger.account.AccountType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record AccountResponse(
        Long id,
        String code,
        AccountType type,
        AccountStatus status,
        BigDecimal balance,
        String currency,
        OffsetDateTime createdAt
) {
    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getCode(),
                account.getType(),
                account.getStatus(),
                account.getBalance(),
                "INR",
                account.getCreatedAt()
        );
    }
}