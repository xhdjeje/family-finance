package com.family.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("transaction")
public class Transaction implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long familyId;

    private Long creatorId;

    private LocalDate transactionDate;

    private LocalTime transactionTime;

    private String type;

    private BigDecimal amount;

    private Long fromAccountId;

    private Long toAccountId;

    private Long categoryId;

    private Long memberId;

    private String description;

    private String merchant;

    private String tags;

    private String images;

    private Integer isPeriodic;

    private Long periodicId;

    private Integer isConfirmed;

    @TableLogic
    private Integer isDeleted;

    private LocalDateTime deletedAt;

    @Version
    private Long version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
