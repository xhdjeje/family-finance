package com.family.finance.controller;

import com.family.finance.common.Result;
import com.family.finance.entity.Account;
import com.family.finance.security.CustomUserDetailsService;
import com.family.finance.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final CustomUserDetailsService userDetailsService;

    @GetMapping
    public Result<List<Account>> getAccounts(@RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        accountService.validateFamilyAccess(familyId, userId);
        return Result.success(accountService.getFamilyAccounts(familyId));
    }

    @GetMapping("/{id}")
    public Result<Account> getAccount(@PathVariable Long id, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        accountService.validateFamilyAccess(familyId, userId);
        return Result.success(accountService.getAccountById(id, familyId));
    }

    @PostMapping
    public Result<Account> createAccount(@RequestBody Account account, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        accountService.validateFamilyAccess(familyId, userId);
        return Result.success(accountService.createAccount(account, familyId));
    }

    @PutMapping("/{id}")
    public Result<Account> updateAccount(@PathVariable Long id, @RequestBody Account account, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        accountService.validateFamilyAccess(familyId, userId);
        account.setId(id);
        return Result.success(accountService.updateAccount(account, familyId));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteAccount(@PathVariable Long id, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        accountService.validateFamilyAccess(familyId, userId);
        accountService.deleteAccount(id, familyId);
        return Result.success();
    }

    @PostMapping("/transfer")
    public Result<Void> transfer(@RequestParam Long familyId, @RequestParam Long fromAccountId, @RequestParam Long toAccountId, @RequestParam BigDecimal amount, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        accountService.validateFamilyAccess(familyId, userId);
        accountService.transfer(fromAccountId, toAccountId, amount, familyId);
        return Result.success();
    }
}
