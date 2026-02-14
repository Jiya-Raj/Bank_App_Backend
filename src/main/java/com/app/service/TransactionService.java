package com.app.service;

import java.util.List;

import com.app.dto.DepositDto;
import com.app.dto.TransactionResponseDto;
import com.app.dto.TransferDto;
import com.app.dto.WithdrawDto;
import com.app.entities.User;

public interface TransactionService {
	public TransactionResponseDto withdraw(WithdrawDto withdrawDto);

	public TransactionResponseDto deposit(DepositDto depositDto);

	public List<TransactionResponseDto> getTransactionHistory(String accountNumber);

	public TransactionResponseDto approveTransaction(Long transactionId);
	public List<TransactionResponseDto> getPendingTransactions();
	public TransactionResponseDto rejectTransaction(Long id);
    public List<TransactionResponseDto> transfer(TransferDto dto);

}
