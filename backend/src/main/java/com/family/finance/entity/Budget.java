package com.family.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("budget")
public class Budget implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long familyId;

    private String name;

    private String budgetType;

    private Long targetId;

    private BigDecimal amount;

    private String periodType;

    private LocalDate startDate;

    private LocalDate endDate;

    private BigDecimal warningThreshold;

    private BigDecimal dangerThreshold;

    private String icon;

    private String color;

    private String description;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
