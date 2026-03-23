package com.family.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("operation_log")
public class OperationLog implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long familyId;

    private Long userId;

    private String operationType;

    private String targetType;

    private Long targetId;

    private String oldValue;

    private String newValue;

    private String description;

    private String ipAddress;

    private String userAgent;

    private LocalDateTime operationTime;
}
