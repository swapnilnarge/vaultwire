package com.swapnil.ledger.account;

import com.swapnil.ledger.account.dto.AccountResponse;
import com.swapnil.ledger.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AccountService {
    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public AccountResponse createCustomerAccount(){
        Account saved = accountRepository.save(Account.createCustomer());
        return AccountResponse.from(saved);
    }
    @Transactional(readOnly = true)
    public AccountResponse getAccount(Long id){
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id:" + id));
        return AccountResponse.from(account);
    }
}
