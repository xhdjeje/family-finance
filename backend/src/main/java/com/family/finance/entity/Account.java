package com.family.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("account")
public class Account implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long familyId;

    private String name;

    private String type;

    private BigDecimal balance;

    private String currency;

    private String cardNumberLast4;

    private String bankName;

    private BigDecimal creditLimit;

    private BigDecimal usedCredit;

    private Integer statementDate;

    private Integer repaymentDate;

    private String walletIdentifier;

    private String walletPhone;

    private String investType;

    private BigDecimal costPrice;

    private String icon;

    private String color;

    private String description;

    private Integer isArchived;

    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
