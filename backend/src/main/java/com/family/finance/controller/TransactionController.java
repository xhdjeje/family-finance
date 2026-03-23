package com.family.finance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.finance.common.Result;
import com.family.finance.dto.TransactionDTO;
import com.family.finance.entity.Transaction;
import com.family.finance.security.CustomUserDetailsService;
import com.family.finance.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;
    private final CustomUserDetailsService userDetailsService;

    @GetMapping
    public Result<Page<TransactionDTO>> getTransactions(
            @RequestParam Long familyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long accountId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);
        return Result.success(transactionService.getTransactions(familyId, startDate, endDate, type, categoryId, accountId, page, size));
    }

    @GetMapping("/{id}")
    public Result<Transaction> getTransaction(@PathVariable Long id, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);
        return Result.success(transactionService.getTransactionById(id, familyId));
    }

    @PostMapping
    public Result<Transaction> createTransaction(@RequestBody Transaction transaction, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);
        return Result.success(transactionService.createTransaction(transaction, familyId, userId));
    }

    @PutMapping("/{id}")
    public Result<Transaction> updateTransaction(@PathVariable Long id, @RequestBody Transaction transaction, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);
        transaction.setId(id);
        return Result.success(transactionService.updateTransaction(transaction, familyId));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTransaction(@PathVariable Long id, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        transactionService.validateFamilyAccess(familyId, userId);
        transactionService.deleteTransaction(id, familyId);
        return Result.success();
    }
}
