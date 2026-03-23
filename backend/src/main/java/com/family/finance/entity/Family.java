package com.family.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("family")
public class Family implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String familyName;

    private Long creatorId;

    private String inviteCode;

    private String description;

    private String avatar;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
