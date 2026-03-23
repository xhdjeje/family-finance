package com.family.finance.controller;

import com.family.finance.common.Result;
import com.family.finance.entity.Budget;
import com.family.finance.entity.BudgetExecution;
import com.family.finance.security.CustomUserDetailsService;
import com.family.finance.service.BudgetService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/budgets")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;
    private final CustomUserDetailsService userDetailsService;

    @GetMapping
    public Result<List<Budget>> getBudgets(@RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        budgetService.validateFamilyAccess(familyId, userId);
        return Result.success(budgetService.getFamilyBudgets(familyId));
    }

    @GetMapping("/{id}")
    public Result<Budget> getBudget(@PathVariable Long id, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        budgetService.validateFamilyAccess(familyId, userId);
        return Result.success(budgetService.getBudgetById(id, familyId));
    }

    @PostMapping
    public Result<Budget> createBudget(@RequestBody Budget budget, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        budgetService.validateFamilyAccess(familyId, userId);
        return Result.success(budgetService.createBudget(budget, familyId));
    }

    @PutMapping("/{id}")
    public Result<Budget> updateBudget(@PathVariable Long id, @RequestBody Budget budget, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        budgetService.validateFamilyAccess(familyId, userId);
        budget.setId(id);
        return Result.success(budgetService.updateBudget(budget, familyId));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteBudget(@PathVariable Long id, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        budgetService.validateFamilyAccess(familyId, userId);
        budgetService.deleteBudget(id, familyId);
        return Result.success();
    }

    @GetMapping("/{id}/execution")
    public Result<BudgetExecution> getBudgetExecution(@PathVariable Long id, @RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        budgetService.validateFamilyAccess(familyId, userId);
        return Result.success(budgetService.getBudgetExecution(id, familyId));
    }

    @GetMapping("/dashboard")
    public Result<List<BudgetExecution>> getBudgetDashboard(@RequestParam Long familyId, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userDetailsService.getUserByUsername(userDetails.getUsername()).getId();
        budgetService.validateFamilyAccess(familyId, userId);
        return Result.success(budgetService.getActiveBudgetExecutions(familyId));
    }
}
