package com.app.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.dto.DepositDto;
import com.app.dto.TransactionResponseDto;
import com.app.dto.TransferDto;
import com.app.dto.WithdrawDto;
import com.app.service.TransactionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/transactions")
public class TransactionController {
 private TransactionService transactionService;
 
 public TransactionController(TransactionService transactionService) {
	 this.transactionService=transactionService;
 }
 
 @PostMapping("/deposit")
 public ResponseEntity<TransactionResponseDto> deposit(
		 @Valid    @RequestBody DepositDto depositDto) {

     TransactionResponseDto response =
             transactionService.deposit(depositDto);

     return ResponseEntity
             .status(HttpStatus.CREATED)
             .body(response);
 }
 
 @PostMapping("/withdraw")
 public ResponseEntity<TransactionResponseDto> withdraw(
		 @Valid   @RequestBody WithdrawDto withdrawDto) {

     TransactionResponseDto response =
             transactionService.withdraw(withdrawDto);

     return ResponseEntity
             .status(HttpStatus.CREATED)
             .body(response);
 }
 
 @GetMapping("/history/{accountNumber}")
 public ResponseEntity<List<TransactionResponseDto>> history(
         @PathVariable String accountNumber) {

     return ResponseEntity.ok(
             transactionService.getTransactionHistory(accountNumber)
     );
 }
 
 @GetMapping("/pending")
 public ResponseEntity<List<TransactionResponseDto>> pending() {
     return ResponseEntity.ok(
             transactionService.getPendingTransactions()
     );
 }

 @PostMapping("/reject/{id}")
 public ResponseEntity<TransactionResponseDto> reject(
         @PathVariable Long id) {

     return ResponseEntity.ok(
             transactionService.rejectTransaction(id)
     );
 }

 @PostMapping("/approve/{id}")
 public ResponseEntity<TransactionResponseDto> approve(
         @PathVariable Long id) {

     return ResponseEntity.ok(
             transactionService.approveTransaction(id)
     );
 }
 
 @PostMapping("/transfer")
 public ResponseEntity<List<TransactionResponseDto>> transfer(
         @Valid @RequestBody TransferDto dto) {

     return ResponseEntity.status(HttpStatus.CREATED)
             .body(transactionService.transfer(dto));
 }


}
