package com.app.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WithdrawDto {
	 @NotBlank(message = "Account number is required")
	private String accountNumber;
	 
	 @NotNull(message = "Amount is required")
	@Positive(message = "Withdraw amount must be greater than zero")
	private BigDecimal amount;
}
