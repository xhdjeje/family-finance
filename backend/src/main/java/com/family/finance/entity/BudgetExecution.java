package com.family.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("budget_execution")
public class BudgetExecution implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long budgetId;

    private Long familyId;

    private LocalDate periodStart;

    private LocalDate periodEnd;

    private BigDecimal plannedAmount;

    private BigDecimal actualAmount;

    private BigDecimal predictedAmount;

    private BigDecimal usageRate;

    private BigDecimal predictedRate;

    private String status;

    @TableField(exist = false)
    private String statusMessage;

    @TableField(exist = false)
    private BigDecimal remainingBudget;

    @TableField(exist = false)
    private BigDecimal dailyBudget;

    @TableField(exist = false)
    private Integer remainingDays;

    private LocalDateTime lastCalculatedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
