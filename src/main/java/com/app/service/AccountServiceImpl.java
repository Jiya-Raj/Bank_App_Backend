package com.app.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import com.app.dto.AccountRequestDto;
import com.app.dto.AccountResponseDto;
import com.app.entities.Account;
import com.app.exception.BankAccountNotFoundException;
import com.app.exception.InvalidTransactionException;
import com.app.repo.AccountRepo;
import com.app.util.AccountNumberGenerator;
import com.app.util.SecurityUtil;
import com.app.util.mapper.AccountMapper;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class AccountServiceImpl implements AccountService {

	private AccountRepo accountRepo;

	AccountServiceImpl(AccountRepo accountRepo) {
		this.accountRepo = accountRepo;
	}

	@PreAuthorize("hasAnyRole('CLERK', 'MANAGER')")
	@Override
	public List<AccountResponseDto> getAllActive() {

		return accountRepo.findByActiveTrue()
	            .stream()
	            .map(AccountMapper::toResponse)
	            .toList();
	}

	@PreAuthorize("hasRole('MANAGER')")
	public List<AccountResponseDto> getAllAccountsIncludingClosed() {

	    return accountRepo.findAll()
	            .stream()
	            .map(AccountMapper::toResponse)
	            .toList();
	}

	
	@PreAuthorize("hasAnyRole('CLERK', 'MANAGER')")
	@Override
	public AccountResponseDto getByAccountNumber(String accountNumber) {
		Account account = accountRepo.findByAccountNumber(accountNumber).orElseThrow(
				() -> new BankAccountNotFoundException("Bank with account Number: " + accountNumber + " not found"));
		if (!account.isActive() && SecurityUtil.hasRole("CLERK")) {
		    throw new InvalidTransactionException("Account is closed");
		}

		return AccountMapper.toResponse(account);
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Override
	public AccountResponseDto createAccount(AccountRequestDto accountRequestDto) {
		Account account = AccountMapper.toRequest(accountRequestDto);
		account.setAccountNumber(AccountNumberGenerator.generate());
		Account savedAccount = accountRepo.save(account);
		return AccountMapper.toResponse(savedAccount);
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Override
	public void deleteAccount(String accountNumber) {
		Account account = accountRepo.findByAccountNumber(accountNumber)
				.orElseThrow(() -> new BankAccountNotFoundException(accountNumber + " not Found"));

		if (!account.isActive()) {
	        throw new IllegalStateException("Account already closed");
	    }
		
		account.setActive(false);
	    account.setClosedAt(LocalDateTime.now());
	    account.setClosedBy(SecurityUtil.getCurrentUsername());

	    accountRepo.save(account);
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Override
	public AccountResponseDto updateAccount(String accountNumber, AccountRequestDto updateAccount) {
		Account account = accountRepo.findByAccountNumber(accountNumber).orElseThrow(
				() -> new BankAccountNotFoundException("Bank with accountNumber: " + accountNumber + " not found"));
		if (!account.isActive()) {
		    throw new IllegalStateException("Cannot update closed account");
		}
		account.setName(updateAccount.getName());
		Account updatedAccount = accountRepo.save(account);
		return AccountMapper.toResponse(updatedAccount);
	}

}
