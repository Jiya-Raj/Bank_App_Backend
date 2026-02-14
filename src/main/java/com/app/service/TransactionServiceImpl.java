package com.app.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import com.app.dto.DepositDto;
import com.app.dto.TransactionResponseDto;
import com.app.dto.TransferDto;
import com.app.dto.WithdrawDto;
import com.app.entities.Account;
import com.app.entities.Transaction;
import com.app.enums.TransactionStatus;
import com.app.enums.TransactionType;
import com.app.exception.BankAccountNotFoundException;
import com.app.exception.InsufficientBalanceException;
import com.app.exception.InvalidAmountException;
import com.app.exception.InvalidTransactionException;
import com.app.exception.TransactionNotFoundException;
import com.app.repo.AccountRepo;
import com.app.repo.TransactionRepo;
import com.app.util.SecurityUtil;
import com.app.util.mapper.TransactionMapper;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class TransactionServiceImpl implements TransactionService {

	private static final BigDecimal APPROVAL_LIMIT = new BigDecimal("2000");

	private final AccountRepo accountRepo;
	private final TransactionRepo transactionRepo;

	public TransactionServiceImpl(AccountRepo accountRepo, TransactionRepo transactionRepo) {
		this.accountRepo = accountRepo;
		this.transactionRepo = transactionRepo;
	}

	@PreAuthorize("hasRole('CLERK')")
	@Override
	public TransactionResponseDto withdraw(WithdrawDto withdrawDto) {
		String clerkUsername = SecurityUtil.getCurrentUsername();

		

		
		if (withdrawDto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidAmountException("Withdraw amount must be greater than zero");
		}

		Account account = accountRepo.findByAccountNumber(withdrawDto.getAccountNumber())
				.orElseThrow(() -> new BankAccountNotFoundException(withdrawDto.getAccountNumber()));

		if (!account.isActive()) {
		    throw new InvalidTransactionException("Account is closed");
		}
		
		if (account.getBalance().compareTo(withdrawDto.getAmount()) < 0) {
			throw new InsufficientBalanceException("Insufficient balance");
		}

		Transaction transaction = new Transaction();
		transaction.setAccount(account);
		transaction.setType(TransactionType.WITHDRAWAL);
		transaction.setAmount(withdrawDto.getAmount());
		transaction.setCreatedAt(LocalDateTime.now());
		transaction.setPerformedBy(clerkUsername);
		if (withdrawDto.getAmount().compareTo(APPROVAL_LIMIT) <= 0) {

			account.setBalance(account.getBalance().subtract(withdrawDto.getAmount()));

			transaction.setStatus(TransactionStatus.SUCCESS);
			accountRepo.save(account);

		} else {
			transaction.setStatus(TransactionStatus.PENDING_APPROVAL);
		}

		transactionRepo.save(transaction);
		return TransactionMapper.toResponse(transaction);
	}

	@PreAuthorize("hasRole('CLERK')")
	@Override
	public TransactionResponseDto deposit(DepositDto depositDto) {

		String clerkUsername = SecurityUtil.getCurrentUsername();
		if (depositDto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidAmountException("Deposit amount must be greater than zero");
		}

		Account account = accountRepo.findByAccountNumber(depositDto.getAccountNumber())
				.orElseThrow(() -> new BankAccountNotFoundException(depositDto.getAccountNumber()));

		if (!account.isActive()) {
		    throw new InvalidTransactionException("Account is closed");
		}
		
		account.setBalance(account.getBalance().add(depositDto.getAmount()));

		Transaction transaction = new Transaction();
		transaction.setAccount(account);
		transaction.setType(TransactionType.DEPOSIT);
		transaction.setAmount(depositDto.getAmount());
		transaction.setStatus(TransactionStatus.SUCCESS);
		transaction.setCreatedAt(LocalDateTime.now());
		transaction.setPerformedBy(clerkUsername);
		accountRepo.save(account);
		transactionRepo.save(transaction);

		return TransactionMapper.toResponse(transaction);
	}

	@PreAuthorize("hasAnyRole('CLERK', 'MANAGER')")
	@Override
	public List<TransactionResponseDto> getTransactionHistory(String accountNumber) {
		return transactionRepo.findByAccount_AccountNumber(accountNumber).stream().map(TransactionMapper::toResponse)
				.toList();
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Override
	public TransactionResponseDto approveTransaction(Long transactionId) {

		String managerUsername = SecurityUtil.getCurrentUsername();

		Transaction transaction = transactionRepo.findById(transactionId)
				.orElseThrow(() -> new TransactionNotFoundException("Transaction not found"));
		if (transaction.getStatus() != TransactionStatus.PENDING_APPROVAL) {
			throw new InvalidTransactionException("Transaction is not pending approval");
		}

		Account account = transaction.getAccount();

		account.setBalance(account.getBalance().subtract(transaction.getAmount()));

		transaction.setStatus(TransactionStatus.APPROVED);
		transaction.setApprovedBy(managerUsername);

		accountRepo.save(account);
		transactionRepo.save(transaction);

		return TransactionMapper.toResponse(transaction);
	}
	
	@PreAuthorize("hasRole('MANAGER')")
	public List<TransactionResponseDto> getPendingTransactions() {

	    return transactionRepo
	            .findByStatus(TransactionStatus.PENDING_APPROVAL)
	            .stream()
	            .map(TransactionMapper::toResponse)
	            .toList();
	}

	@PreAuthorize("hasRole('MANAGER')")
	public TransactionResponseDto rejectTransaction(Long id) {

	    Transaction tx = transactionRepo.findById(id)
	            .orElseThrow(() ->
	                    new TransactionNotFoundException("Not found"));

	    if (tx.getStatus() != TransactionStatus.PENDING_APPROVAL) {
	        throw new IllegalStateException("Not pending");
	    }

	    tx.setStatus(TransactionStatus.REJECTED);
	    tx.setApprovedBy(SecurityUtil.getCurrentUsername());

	    transactionRepo.save(tx);

	    return TransactionMapper.toResponse(tx);
	}

	@PreAuthorize("hasRole('CLERK')")
	@Override
	public List<TransactionResponseDto> transfer(TransferDto dto) {

	    String clerkUsername = SecurityUtil.getCurrentUsername();

	    if (dto.getFromAccountNumber().equals(dto.getToAccountNumber())) {
	        throw new InvalidTransactionException("Cannot transfer to same account");
	    }

	    Account fromAccount = accountRepo.findByAccountNumber(dto.getFromAccountNumber())
	            .orElseThrow(() ->
	                    new BankAccountNotFoundException(dto.getFromAccountNumber()));

	    Account toAccount = accountRepo.findByAccountNumber(dto.getToAccountNumber())
	            .orElseThrow(() ->
	                    new BankAccountNotFoundException(dto.getToAccountNumber()));

	    if (!fromAccount.isActive() || !toAccount.isActive()) {
	        throw new InvalidTransactionException("One of the accounts is closed");
	    }

	    if (fromAccount.getBalance().compareTo(dto.getAmount()) < 0) {
	        throw new InsufficientBalanceException("Insufficient balance");
	    }

	    if (dto.getAmount().compareTo(APPROVAL_LIMIT) > 0) {
	        throw new InvalidTransactionException(
	                "High value transfers require manual processing (not supported yet)");
	    }

	    // Deduct
	    fromAccount.setBalance(
	            fromAccount.getBalance().subtract(dto.getAmount())
	    );

	    // Add
	    toAccount.setBalance(
	            toAccount.getBalance().add(dto.getAmount())
	    );

	    // Create Transfer Out record
	    Transaction outTx = new Transaction();
	    outTx.setAccount(fromAccount);
	    outTx.setType(TransactionType.TRANSFER_OUT);
	    outTx.setStatus(TransactionStatus.SUCCESS);
	    outTx.setAmount(dto.getAmount());
	    outTx.setCreatedAt(LocalDateTime.now());
	    outTx.setPerformedBy(clerkUsername);

	    // Create Transfer In record
	    Transaction inTx = new Transaction();
	    inTx.setAccount(toAccount);
	    inTx.setType(TransactionType.TRANSFER_IN);
	    inTx.setStatus(TransactionStatus.SUCCESS);
	    inTx.setAmount(dto.getAmount());
	    inTx.setCreatedAt(LocalDateTime.now());
	    inTx.setPerformedBy(clerkUsername);

	    accountRepo.save(fromAccount);
	    accountRepo.save(toAccount);

	    transactionRepo.save(outTx);
	    transactionRepo.save(inTx);

	    return List.of(
	            TransactionMapper.toResponse(outTx),
	            TransactionMapper.toResponse(inTx)
	    );
	}


}
