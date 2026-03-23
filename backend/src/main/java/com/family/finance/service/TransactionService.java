package com.family.finance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.family.finance.dto.TransactionDTO;
import com.family.finance.entity.Account;
import com.family.finance.entity.Category;
import com.family.finance.entity.FamilyMember;
import com.family.finance.entity.Transaction;
import com.family.finance.entity.User;
import com.family.finance.mapper.AccountMapper;
import com.family.finance.mapper.CategoryMapper;
import com.family.finance.mapper.FamilyMemberMapper;
import com.family.finance.mapper.TransactionMapper;
import com.family.finance.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionMapper transactionMapper;
    private final AccountMapper accountMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;

    public Page<TransactionDTO> getTransactions(Long familyId, LocalDate startDate, LocalDate endDate, String type, Long categoryId, Long accountId, int page, int size) {
        LambdaQueryWrapper<Transaction> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Transaction::getFamilyId, familyId)
               .eq(Transaction::getIsDeleted, 0)
               .ge(startDate != null, Transaction::getTransactionDate, startDate)
               .le(endDate != null, Transaction::getTransactionDate, endDate)
               .eq(type != null, Transaction::getType, type)
               .eq(categoryId != null, Transaction::getCategoryId, categoryId)
               .and(accountId != null, w -> w.eq(Transaction::getFromAccountId, accountId).or().eq(Transaction::getToAccountId, accountId))
               .orderByDesc(Transaction::getTransactionDate, Transaction::getCreatedAt);
        
        Page<Transaction> transactionPage = transactionMapper.selectPage(new Page<>(page, size), wrapper);
        
        // 转换为 DTO 并填充关联名称
        Page<TransactionDTO> dtoPage = new Page<>(transactionPage.getCurrent(), transactionPage.getSize(), transactionPage.getTotal());
        
        // 获取所有分类并缓存
        List<Category> categories = categoryMapper.selectAvailableCategories(familyId);
        Map<Long, String> categoryMap = categories.stream().collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
        
        // 获取所有账户并缓存
        List<Account> accounts = accountMapper.selectByFamilyId(familyId);
        Map<Long, String> accountMap = accounts.stream().collect(Collectors.toMap(Account::getId, Account::getName, (a, b) -> a));
        
        List<TransactionDTO> dtoList = transactionPage.getRecords().stream().map(t -> {
            TransactionDTO dto = TransactionDTO.fromEntity(t);
            // 填充分类名称
            if (t.getCategoryId() != null) {
                dto.setCategoryName(categoryMap.getOrDefault(t.getCategoryId(), "未分类"));
            }
            // 填充账户名称
            if (t.getFromAccountId() != null) {
                dto.setFromAccountName(accountMap.getOrDefault(t.getFromAccountId(), ""));
            }
            if (t.getToAccountId() != null) {
                dto.setToAccountName(accountMap.getOrDefault(t.getToAccountId(), ""));
            }
            return dto;
        }).collect(Collectors.toList());
        
        dtoPage.setRecords(dtoList);
        return dtoPage;
    }

    public Transaction getTransactionById(Long id, Long familyId) {
        Transaction transaction = transactionMapper.selectById(id);
        if (transaction == null || !transaction.getFamilyId().equals(familyId)) {
            throw new RuntimeException("交易记录不存在或无权访问");
        }
        // 检查是否已被删除
        if (transaction.getIsDeleted() != null && transaction.getIsDeleted() == 1) {
            throw new RuntimeException("交易记录已被删除");
        }
        return transaction;
    }

    @Transactional
    public Transaction createTransaction(Transaction transaction, Long familyId, Long userId) {
        transaction.setFamilyId(familyId);
        transaction.setCreatorId(userId);
        transaction.setTransactionDate(transaction.getTransactionDate() != null ? transaction.getTransactionDate() : LocalDate.now());
        transaction.setTransactionTime(transaction.getTransactionTime() != null ? transaction.getTransactionTime() : LocalTime.now());
        transaction.setIsPeriodic(0);
        transaction.setIsConfirmed(1);
        transaction.setIsDeleted(0);
        transaction.setVersion(0L);
        
        // 更新账户余额
        updateAccountBalance(transaction);
        
        transactionMapper.insert(transaction);
        return transaction;
    }

    @Transactional
    public Transaction updateTransaction(Transaction transaction, Long familyId) {
        Transaction existing = getTransactionById(transaction.getId(), familyId);
        
        // 回滚原账户余额
        rollbackAccountBalance(existing);
        
        // 更新交易信息
        existing.setTransactionDate(transaction.getTransactionDate());
        existing.setTransactionTime(transaction.getTransactionTime());
        existing.setType(transaction.getType());
        existing.setAmount(transaction.getAmount());
        existing.setFromAccountId(transaction.getFromAccountId());
        existing.setToAccountId(transaction.getToAccountId());
        existing.setCategoryId(transaction.getCategoryId());
        existing.setMemberId(transaction.getMemberId());
        existing.setDescription(transaction.getDescription());
        existing.setMerchant(transaction.getMerchant());
        existing.setTags(transaction.getTags());
        existing.setImages(transaction.getImages());
        
        // 更新新账户余额
        updateAccountBalance(existing);
        
        transactionMapper.updateById(existing);
        return existing;
    }

    @Transactional
    public void deleteTransaction(Long id, Long familyId) {
        Transaction transaction = getTransactionById(id, familyId);
        
        // 先回滚账户余额（在软删除之前）
        rollbackAccountBalance(transaction);
        
        // 使用 MyBatis Plus 的 deleteById 进行软删除
        // @TableLogic 注解会自动将 DELETE 转换为 UPDATE is_deleted = 1
        int rows = transactionMapper.deleteById(id);
        
        if (rows == 0) {
            throw new RuntimeException("删除失败，数据已被其他用户修改，请刷新后重试");
        }
    }

    private void updateAccountBalance(Transaction transaction) {
        String type = transaction.getType();
        BigDecimal amount = transaction.getAmount();
        Long fromAccountId = transaction.getFromAccountId();
        Long toAccountId = transaction.getToAccountId();

        if ("expense".equals(type) && fromAccountId != null) {
            accountMapper.updateBalance(fromAccountId, amount.negate());
        } else if ("income".equals(type) && fromAccountId != null) {
            accountMapper.updateBalance(fromAccountId, amount);
        } else if ("transfer".equals(type)) {
            if (fromAccountId != null) {
                accountMapper.updateBalance(fromAccountId, amount.negate());
            }
            if (toAccountId != null) {
                accountMapper.updateBalance(toAccountId, amount);
            }
        }
    }

    private void rollbackAccountBalance(Transaction transaction) {
        String type = transaction.getType();
        BigDecimal amount = transaction.getAmount();
        Long fromAccountId = transaction.getFromAccountId();
        Long toAccountId = transaction.getToAccountId();

        if ("expense".equals(type) && fromAccountId != null) {
            accountMapper.updateBalance(fromAccountId, amount);
        } else if ("income".equals(type) && fromAccountId != null) {
            accountMapper.updateBalance(fromAccountId, amount.negate());
        } else if ("transfer".equals(type)) {
            if (fromAccountId != null) {
                accountMapper.updateBalance(fromAccountId, amount);
            }
            if (toAccountId != null) {
                accountMapper.updateBalance(toAccountId, amount.negate());
            }
        }
    }

    public BigDecimal sumByType(Long familyId, String type, LocalDate startDate, LocalDate endDate) {
        return transactionMapper.sumByTypeAndDateRange(familyId, type, startDate, endDate);
    }

    public List<Map<String, Object>> sumByCategory(Long familyId, LocalDate startDate, LocalDate endDate) {
        return transactionMapper.sumByCategory(familyId, startDate, endDate);
    }

    public List<Map<String, Object>> sumByMember(Long familyId, LocalDate startDate, LocalDate endDate) {
        return transactionMapper.sumByMember(familyId, startDate, endDate);
    }

    public List<Map<String, Object>> sumByDate(Long familyId, LocalDate startDate, LocalDate endDate) {
        return transactionMapper.sumByDate(familyId, startDate, endDate);
    }

    public void validateFamilyAccess(Long familyId, Long userId) {
        FamilyMember member = familyMemberMapper.selectByFamilyIdAndUserId(familyId, userId);
        if (member == null) {
            throw new RuntimeException("您不是该家庭的成员");
        }
    }
}
