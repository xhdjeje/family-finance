package com.family.finance.service;

import com.family.finance.entity.Account;
import com.family.finance.entity.FamilyMember;
import com.family.finance.mapper.AccountMapper;
import com.family.finance.mapper.FamilyMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountMapper accountMapper;
    private final FamilyMemberMapper familyMemberMapper;

    public List<Account> getFamilyAccounts(Long familyId) {
        return accountMapper.selectByFamilyId(familyId);
    }

    public Account getAccountById(Long id, Long familyId) {
        Account account = accountMapper.selectById(id);
        if (account == null || !account.getFamilyId().equals(familyId)) {
            throw new RuntimeException("账户不存在或无权访问");
        }
        return account;
    }

    @Transactional
    public Account createAccount(Account account, Long familyId) {
        account.setFamilyId(familyId);
        account.setBalance(account.getBalance() != null ? account.getBalance() : BigDecimal.ZERO);
        account.setIsArchived(0);
        accountMapper.insert(account);
        return account;
    }

    @Transactional
    public Account updateAccount(Account account, Long familyId) {
        Account existing = getAccountById(account.getId(), familyId);
        existing.setName(account.getName());
        existing.setType(account.getType());
        existing.setCardNumberLast4(account.getCardNumberLast4());
        existing.setBankName(account.getBankName());
        existing.setCreditLimit(account.getCreditLimit());
        existing.setStatementDate(account.getStatementDate());
        existing.setRepaymentDate(account.getRepaymentDate());
        existing.setWalletIdentifier(account.getWalletIdentifier());
        existing.setWalletPhone(account.getWalletPhone());
        existing.setInvestType(account.getInvestType());
        existing.setIcon(account.getIcon());
        existing.setColor(account.getColor());
        existing.setDescription(account.getDescription());
        accountMapper.updateById(existing);
        return existing;
    }

    @Transactional
    public void deleteAccount(Long id, Long familyId) {
        Account account = getAccountById(id, familyId);
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new RuntimeException("账户余额不为零，无法删除");
        }
        account.setIsArchived(1);
        accountMapper.updateById(account);
    }

    @Transactional
    public void transfer(Long fromAccountId, Long toAccountId, BigDecimal amount, Long familyId) {
        Account fromAccount = getAccountById(fromAccountId, familyId);
        Account toAccount = getAccountById(toAccountId, familyId);

        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("转出账户余额不足");
        }

        accountMapper.updateBalance(fromAccountId, amount.negate());
        accountMapper.updateBalance(toAccountId, amount);
    }

    public void validateFamilyAccess(Long familyId, Long userId) {
        FamilyMember member = familyMemberMapper.selectByFamilyIdAndUserId(familyId, userId);
        if (member == null) {
            throw new RuntimeException("您不是该家庭的成员");
        }
    }
}
