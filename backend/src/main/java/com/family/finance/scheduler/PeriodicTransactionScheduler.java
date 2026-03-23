package com.family.finance.scheduler;

import com.family.finance.entity.PeriodicTemplate;
import com.family.finance.entity.Transaction;
import com.family.finance.mapper.PeriodicTemplateMapper;
import com.family.finance.mapper.TransactionMapper;
import com.family.finance.websocket.FamilyWebSocketHandler;
import com.family.finance.websocket.WebSocketMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PeriodicTransactionScheduler {

    private final PeriodicTemplateMapper templateMapper;
    private final TransactionMapper transactionMapper;
    private final FamilyWebSocketHandler webSocketHandler;

    /**
     * 每天凌晨1点执行周期性交易生成
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void generatePeriodicTransactions() {
        log.info("开始执行周期性交易生成任务");
        
        LocalDate today = LocalDate.now();
        List<PeriodicTemplate> dueTemplates = templateMapper.selectDueTemplates(today);
        
        log.info("找到 {} 个待处理的周期性模板", dueTemplates.size());
        
        for (PeriodicTemplate template : dueTemplates) {
            try {
                generateTransaction(template);
            } catch (Exception e) {
                log.error("生成周期性交易失败: templateId={}", template.getId(), e);
            }
        }
        
        log.info("周期性交易生成任务完成");
    }

    private void generateTransaction(PeriodicTemplate template) {
        // 创建交易记录
        Transaction transaction = new Transaction();
        transaction.setFamilyId(template.getFamilyId());
        transaction.setTransactionDate(template.getNextGenerateDate());
        transaction.setTransactionTime(LocalTime.now());
        transaction.setType(template.getType());
        transaction.setAmount(template.getAmount());
        transaction.setFromAccountId(template.getFromAccountId());
        transaction.setToAccountId(template.getToAccountId());
        transaction.setCategoryId(template.getCategoryId());
        transaction.setMemberId(template.getMemberId());
        transaction.setDescription(template.getDescription() + " (周期性)");
        transaction.setMerchant(template.getMerchant());
        transaction.setTags(template.getTags());
        transaction.setIsPeriodic(1);
        transaction.setPeriodicId(template.getId());
        transaction.setIsConfirmed(template.getAutoConfirm() == 1 ? 1 : 0);
        transaction.setIsDeleted(0);
        transaction.setVersion(0L);

        transactionMapper.insert(transaction);
        log.info("生成周期性交易: templateId={}, transactionId={}", template.getId(), transaction.getId());

        // 更新下次生成日期
        LocalDate nextDate = calculateNextDate(template);
        template.setNextGenerateDate(nextDate);
        template.setLastGenerateDate(LocalDate.now());
        templateMapper.updateById(template);

        // WebSocket通知家庭成员
        webSocketHandler.broadcastToFamily(
            template.getFamilyId(),
            WebSocketMessage.transactionUpdate(transaction)
        );
    }

    private LocalDate calculateNextDate(PeriodicTemplate template) {
        LocalDate current = template.getNextGenerateDate();
        
        return switch (template.getFrequency()) {
            case "daily" -> current.plusDays(1);
            case "weekly" -> current.plusWeeks(1);
            case "monthly" -> current.plusMonths(1);
            case "yearly" -> current.plusYears(1);
            case "custom" -> current.plusDays(template.getCustomDays() != null ? template.getCustomDays() : 1);
            default -> current.plusDays(1);
        };
    }
}
