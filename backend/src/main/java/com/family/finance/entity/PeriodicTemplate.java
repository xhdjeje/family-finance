package com.family.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("periodic_template")
public class PeriodicTemplate implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long familyId;

    private String name;

    private BigDecimal amount;

    private String type;

    private Long fromAccountId;

    private Long toAccountId;

    private Long categoryId;

    private Long memberId;

    private String description;

    private String merchant;

    private String tags;

    private String frequency;

    private Integer customDays;

    private Integer monthlyDay;

    private Integer weeklyDay;

    private LocalDate startDate;

    private LocalDate endDate;

    private LocalDate nextGenerateDate;

    private LocalDate lastGenerateDate;

    private Integer autoConfirm;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
