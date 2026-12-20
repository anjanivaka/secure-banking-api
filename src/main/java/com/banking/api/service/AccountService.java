package com.banking.api.service;

import com.banking.api.dto.AccountResponse;
import com.banking.api.dto.CreateAccountRequest;
import com.banking.api.entity.Account;
import com.banking.api.exception.ResourceNotFoundException;
import com.banking.api.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.banking.api.repository.TransactionRepository;
import com.banking.api.entity.Transaction;
import com.banking.api.entity.TransactionType;
import java.math.BigDecimal;
import java.util.UUID;

import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        String accountNumber = generateUniqueAccountNumber();

        Account account = Account.builder()
                .accountNumber(accountNumber)
                .accountHolderName(request.accountHolderName())
                .balance(request.initialBalance())
                .build();

        Account savedAccount = accountRepository.save(account);

        if (request.initialBalance().compareTo(BigDecimal.ZERO) > 0) {
            Transaction openingDeposit = Transaction.builder()
                .account(savedAccount)
                .amount(request.initialBalance())
                .type(TransactionType.DEPOSIT)
                .referenceId("TXN-" + UUID.randomUUID())
                .build();
            transactionRepository.save(openingDeposit);
        }

        return mapToResponse(savedAccount);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByNumber(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));

        return mapToResponse(account);
    }

    private String generateUniqueAccountNumber() {
        String accountNumber;
        do {
            // Generates a 10-digit account number starting with "ACC"
            long number = 1_000_000_000L + (Math.abs(RANDOM.nextLong()) % 9_000_000_000L);
            accountNumber = "ACC" + number;
        } while (accountRepository.existsByAccountNumber(accountNumber));
        return accountNumber;
    }

    private AccountResponse mapToResponse(Account account) {
        return new AccountResponse(
                account.getAccountNumber(),
                account.getAccountHolderName(),
                account.getBalance(),
                account.getCreatedAt()
        );
    }
}