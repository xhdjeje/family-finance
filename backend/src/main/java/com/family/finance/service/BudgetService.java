package com.family.finance.service;

import com.family.finance.entity.Budget;
import com.family.finance.entity.BudgetExecution;
import com.family.finance.entity.FamilyMember;
import com.family.finance.mapper.BudgetExecutionMapper;
import com.family.finance.mapper.BudgetMapper;
import com.family.finance.mapper.FamilyMemberMapper;
import com.family.finance.mapper.TransactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetMapper budgetMapper;
    private final BudgetExecutionMapper budgetExecutionMapper;
    private final TransactionMapper transactionMapper;
    private final FamilyMemberMapper familyMemberMapper;

    public List<Budget> getFamilyBudgets(Long familyId) {
        return budgetMapper.selectByFamilyId(familyId);
    }

    public Budget getBudgetById(Long id, Long familyId) {
        Budget budget = budgetMapper.selectById(id);
        if (budget == null || !budget.getFamilyId().equals(familyId)) {
            throw new RuntimeException("预算不存在或无权访问");
        }
        return budget;
    }

    @Transactional
    public Budget createBudget(Budget budget, Long familyId) {
        budget.setFamilyId(familyId);
        budget.setStatus(1);
        budget.setWarningThreshold(budget.getWarningThreshold() != null ? budget.getWarningThreshold() : new BigDecimal("0.80"));
        budget.setDangerThreshold(budget.getDangerThreshold() != null ? budget.getDangerThreshold() : new BigDecimal("1.10"));
        budgetMapper.insert(budget);
        return budget;
    }

    @Transactional
    public Budget updateBudget(Budget budget, Long familyId) {
        Budget existing = getBudgetById(budget.getId(), familyId);
        existing.setName(budget.getName());
        existing.setAmount(budget.getAmount());
        existing.setStartDate(budget.getStartDate());
        existing.setEndDate(budget.getEndDate());
        existing.setWarningThreshold(budget.getWarningThreshold());
        existing.setDangerThreshold(budget.getDangerThreshold());
        existing.setIcon(budget.getIcon());
        existing.setColor(budget.getColor());
        existing.setDescription(budget.getDescription());
        budgetMapper.updateById(existing);
        return existing;
    }

    @Transactional
    public void deleteBudget(Long id, Long familyId) {
        Budget budget = getBudgetById(id, familyId);
        budget.setStatus(0);
        budgetMapper.updateById(budget);
    }

    public BudgetExecution getBudgetExecution(Long budgetId, Long familyId) {
        Budget budget = getBudgetById(budgetId, familyId);
        return calculateBudgetExecution(budget);
    }

    public List<BudgetExecution> getActiveBudgetExecutions(Long familyId) {
        List<Budget> budgets = budgetMapper.selectActiveBudgets(familyId, LocalDate.now());
        return budgets.stream().map(this::calculateBudgetExecution).toList();
    }

    /**
     * EMA平滑系数（0-1之间，值越大越重视近期数据）
     */
    private static final BigDecimal EMA_ALPHA = new BigDecimal("0.3");

    /**
     * 历史数据月数
     */
    private static final int HISTORY_MONTHS = 3;

    private BudgetExecution calculateBudgetExecution(Budget budget) {
        LocalDate today = LocalDate.now();
        LocalDate periodStart = budget.getStartDate();
        LocalDate periodEnd = budget.getEndDate();

        // 计算实际支出
        BigDecimal actualAmount;
        if ("category".equals(budget.getBudgetType()) && budget.getTargetId() != null) {
            actualAmount = transactionMapper.sumByCategoryAndDateRange(budget.getFamilyId(), budget.getTargetId(), periodStart, periodEnd);
        } else if ("account".equals(budget.getBudgetType()) && budget.getTargetId() != null) {
            actualAmount = transactionMapper.sumByAccountAndDateRange(budget.getFamilyId(), budget.getTargetId(), periodStart, periodEnd);
        } else {
            actualAmount = transactionMapper.sumByTypeAndDateRange(budget.getFamilyId(), "expense", periodStart, periodEnd);
        }

        if (actualAmount == null) {
            actualAmount = BigDecimal.ZERO;
        }

        // 计算使用率
        BigDecimal usageRate = BigDecimal.ZERO;
        if (budget.getAmount().compareTo(BigDecimal.ZERO) > 0) {
            usageRate = actualAmount.divide(budget.getAmount(), 4, RoundingMode.HALF_UP);
        }

        // 使用EMA算法预测支出
        BigDecimal predictedAmount = predictExpenseWithEMA(budget, today, actualAmount);

        BigDecimal predictedRate = BigDecimal.ZERO;
        if (budget.getAmount().compareTo(BigDecimal.ZERO) > 0) {
            predictedRate = predictedAmount.divide(budget.getAmount(), 4, RoundingMode.HALF_UP);
        }

        // 确定状态 - 四级预警系统
        // normal: < 80% | warning: 80%-100% | exceeded: 100%-110% | danger: >= 110%
        String status;
        String statusMessage;
        BigDecimal warningThreshold = budget.getWarningThreshold(); // 0.80
        BigDecimal exceededThreshold = BigDecimal.ONE; // 1.00 (100%)
        BigDecimal dangerThreshold = budget.getDangerThreshold(); // 1.10
        
        if (usageRate.compareTo(dangerThreshold) >= 0) {
            status = "danger";
            statusMessage = String.format("严重超支 %.1f%%，请立即控制支出", 
                    usageRate.multiply(new BigDecimal(100)).doubleValue());
        } else if (usageRate.compareTo(exceededThreshold) >= 0) {
            status = "exceeded";
            statusMessage = String.format("已超支 %.1f%%，建议减少支出", 
                    usageRate.subtract(BigDecimal.ONE).multiply(new BigDecimal(100)).doubleValue());
        } else if (usageRate.compareTo(warningThreshold) >= 0) {
            status = "warning";
            statusMessage = String.format("已使用 %.1f%%，接近预算上限", 
                    usageRate.multiply(new BigDecimal(100)).doubleValue());
        } else {
            status = "normal";
            statusMessage = String.format("预算执行良好，已使用 %.1f%%", 
                    usageRate.multiply(new BigDecimal(100)).doubleValue());
        }
        
        // 计算剩余预算
        BigDecimal remainingBudget = budget.getAmount().subtract(actualAmount);
        
        // 计算日均可用预算
        long remainingDays = java.time.temporal.ChronoUnit.DAYS.between(today, periodEnd);
        BigDecimal dailyBudget = remainingDays > 0 && remainingBudget.compareTo(BigDecimal.ZERO) > 0 ?
                remainingBudget.divide(new BigDecimal(remainingDays), 2, RoundingMode.HALF_UP) :
                BigDecimal.ZERO;

        BudgetExecution execution = new BudgetExecution();
        execution.setBudgetId(budget.getId());
        execution.setFamilyId(budget.getFamilyId());
        execution.setPeriodStart(periodStart);
        execution.setPeriodEnd(periodEnd);
        execution.setPlannedAmount(budget.getAmount());
        execution.setActualAmount(actualAmount);
        execution.setPredictedAmount(predictedAmount);
        execution.setUsageRate(usageRate);
        execution.setPredictedRate(predictedRate);
        execution.setStatus(status);
        execution.setStatusMessage(statusMessage);
        execution.setRemainingBudget(remainingBudget);
        execution.setDailyBudget(dailyBudget);
        execution.setRemainingDays((int) remainingDays);

        return execution;
    }

    /**
     * 基于指数移动平均法(EMA)预测期末支出
     * 算法逻辑：
     * 1. 获取历史每日支出数据（近3个月）
     * 2. 使用EMA计算平滑后的日均消费
     * 3. 基于平滑值预测剩余天数的支出
     */
    private BigDecimal predictExpenseWithEMA(Budget budget, LocalDate today, BigDecimal currentSpent) {
        LocalDate periodStart = budget.getStartDate();
        LocalDate periodEnd = budget.getEndDate();

        long totalDays = ChronoUnit.DAYS.between(periodStart, periodEnd) + 1;
        long passedDays = ChronoUnit.DAYS.between(periodStart, today) + 1;
        long remainingDays = totalDays - passedDays;

        if (remainingDays <= 0) {
            return currentSpent;
        }

        // 获取历史每日支出数据
        LocalDate historyStart = today.minusMonths(HISTORY_MONTHS);
        List<Map<String, Object>> historyData;

        if ("category".equals(budget.getBudgetType()) && budget.getTargetId() != null) {
            historyData = transactionMapper.selectDailyExpenseByCategory(
                budget.getFamilyId(), budget.getTargetId(), historyStart, today);
        } else {
            historyData = transactionMapper.selectDailyExpenseHistory(
                budget.getFamilyId(), historyStart, today);
        }

        // 如果历史数据不足，使用简单日均预测
        if (historyData == null || historyData.isEmpty()) {
            if (passedDays > 0) {
                BigDecimal dailyAverage = currentSpent.divide(
                    new BigDecimal(passedDays), 2, RoundingMode.HALF_UP);
                return currentSpent.add(dailyAverage.multiply(new BigDecimal(remainingDays)));
            }
            return currentSpent;
        }

        // EMA计算
        BigDecimal emaValue = BigDecimal.ZERO;
        boolean isFirst = true;

        for (Map<String, Object> row : historyData) {
            Object amountObj = row.get("amount");
            BigDecimal dailyAmount = amountObj != null ?
                new BigDecimal(amountObj.toString()) : BigDecimal.ZERO;

            if (isFirst) {
                emaValue = dailyAmount;
                isFirst = false;
            } else {
                // EMA公式: EMA(t) = α * Price(t) + (1 - α) * EMA(t-1)
                emaValue = EMA_ALPHA.multiply(dailyAmount)
                    .add(BigDecimal.ONE.subtract(EMA_ALPHA).multiply(emaValue))
                    .setScale(2, RoundingMode.HALF_UP);
            }
        }

        // 基于EMA值预测剩余天数支出
        BigDecimal predictedRemaining = emaValue.multiply(new BigDecimal(remainingDays));

        return currentSpent.add(predictedRemaining);
    }

    public void validateFamilyAccess(Long familyId, Long userId) {
        FamilyMember member = familyMemberMapper.selectByFamilyIdAndUserId(familyId, userId);
        if (member == null) {
            throw new RuntimeException("您不是该家庭的成员");
        }
    }
}
