package com.family.finance.dto;

import com.family.finance.entity.Transaction;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class TransactionDTO {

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
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 关联字段
    private String categoryName;
    private String fromAccountName;
    private String toAccountName;
    private String memberName;
    private String creatorName;

    public static TransactionDTO fromEntity(Transaction t) {
        TransactionDTO dto = new TransactionDTO();
        dto.setId(t.getId());
        dto.setFamilyId(t.getFamilyId());
        dto.setCreatorId(t.getCreatorId());
        dto.setTransactionDate(t.getTransactionDate());
        dto.setTransactionTime(t.getTransactionTime());
        dto.setType(t.getType());
        dto.setAmount(t.getAmount());
        dto.setFromAccountId(t.getFromAccountId());
        dto.setToAccountId(t.getToAccountId());
        dto.setCategoryId(t.getCategoryId());
        dto.setMemberId(t.getMemberId());
        dto.setDescription(t.getDescription());
        dto.setMerchant(t.getMerchant());
        dto.setTags(t.getTags());
        dto.setImages(t.getImages());
        dto.setIsPeriodic(t.getIsPeriodic());
        dto.setPeriodicId(t.getPeriodicId());
        dto.setIsConfirmed(t.getIsConfirmed());
        dto.setCreatedAt(t.getCreatedAt());
        dto.setUpdatedAt(t.getUpdatedAt());
        return dto;
    }
}
