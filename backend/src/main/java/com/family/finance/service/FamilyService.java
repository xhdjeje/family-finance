package com.family.finance.service;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.family.finance.dto.CreateFamilyRequest;
import com.family.finance.dto.FamilyDTO;
import com.family.finance.entity.Family;
import com.family.finance.entity.FamilyMember;
import com.family.finance.entity.User;
import com.family.finance.mapper.FamilyMapper;
import com.family.finance.mapper.FamilyMemberMapper;
import com.family.finance.mapper.TransactionMapper;
import com.family.finance.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FamilyService {

    private final FamilyMapper familyMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final UserMapper userMapper;
    private final TransactionMapper transactionMapper;

    public List<FamilyDTO> getUserFamilies(Long userId) {
        List<FamilyMember> members = familyMemberMapper.selectByUserId(userId);
        return members.stream().map(member -> {
            Family family = familyMapper.selectById(member.getFamilyId());
            return convertToDTO(family);
        }).collect(Collectors.toList());
    }

    public FamilyDTO getFamilyById(Long familyId, Long userId) {
        FamilyMember member = familyMemberMapper.selectByFamilyIdAndUserId(familyId, userId);
        if (member == null) {
            throw new RuntimeException("您不是该家庭的成员");
        }
        Family family = familyMapper.selectById(familyId);
        return convertToDTO(family);
    }

    @Transactional
    public FamilyDTO createFamily(CreateFamilyRequest request, Long userId) {
        Family family = new Family();
        family.setFamilyName(request.getFamilyName());
        family.setCreatorId(userId);
        family.setInviteCode(generateInviteCode());
        family.setDescription(request.getDescription());
        family.setAvatar(request.getAvatar());
        family.setStatus(1);
        familyMapper.insert(family);

        User user = userMapper.selectById(userId);
        FamilyMember familyMember = new FamilyMember();
        familyMember.setFamilyId(family.getId());
        familyMember.setUserId(userId);
        familyMember.setRole("admin");
        familyMember.setNickname(user.getNickname());
        familyMember.setStatus(1);
        familyMember.setJoinedAt(LocalDateTime.now());
        familyMemberMapper.insert(familyMember);

        return convertToDTO(family);
    }

    @Transactional
    public FamilyDTO joinFamily(String inviteCode, Long userId) {
        Family family = familyMapper.selectByInviteCode(inviteCode);
        if (family == null) {
            throw new RuntimeException("邀请码无效");
        }

        FamilyMember existingMember = familyMemberMapper.selectByFamilyIdAndUserId(family.getId(), userId);
        if (existingMember != null) {
            throw new RuntimeException("您已经是该家庭的成员");
        }

        User user = userMapper.selectById(userId);
        FamilyMember familyMember = new FamilyMember();
        familyMember.setFamilyId(family.getId());
        familyMember.setUserId(userId);
        familyMember.setRole("member");
        familyMember.setNickname(user.getNickname());
        familyMember.setStatus(1);
        familyMember.setJoinedAt(LocalDateTime.now());
        familyMemberMapper.insert(familyMember);

        return convertToDTO(family);
    }

    @Transactional
    public void leaveFamily(Long familyId, Long userId) {
        Family family = familyMapper.selectById(familyId);
        if (family == null) {
            throw new RuntimeException("家庭不存在");
        }

        if (family.getCreatorId().equals(userId)) {
            throw new RuntimeException("创建者不能退出家庭，请先转让管理员权限或解散家庭");
        }

        FamilyMember member = familyMemberMapper.selectByFamilyIdAndUserId(familyId, userId);
        if (member == null) {
            throw new RuntimeException("您不是该家庭的成员");
        }

        member.setStatus(0);
        familyMemberMapper.updateById(member);
    }

    @Transactional
    public void removeMember(Long familyId, Long memberId, Long operatorId) {
        Family family = familyMapper.selectById(familyId);
        if (family == null) {
            throw new RuntimeException("家庭不存在");
        }

        FamilyMember operator = familyMemberMapper.selectByFamilyIdAndUserId(familyId, operatorId);
        if (operator == null || !"admin".equals(operator.getRole())) {
            throw new RuntimeException("只有管理员才能移除成员");
        }

        FamilyMember member = familyMemberMapper.selectById(memberId);
        if (member == null || !member.getFamilyId().equals(familyId)) {
            throw new RuntimeException("成员不存在");
        }

        if (member.getUserId().equals(family.getCreatorId())) {
            throw new RuntimeException("不能移除创建者");
        }

        member.setStatus(0);
        familyMemberMapper.updateById(member);
    }

    @Transactional
    public void updateMemberRole(Long familyId, Long memberId, String role, Long operatorId) {
        FamilyMember operator = familyMemberMapper.selectByFamilyIdAndUserId(familyId, operatorId);
        if (operator == null || !"admin".equals(operator.getRole())) {
            throw new RuntimeException("只有管理员才能修改成员角色");
        }

        FamilyMember member = familyMemberMapper.selectById(memberId);
        if (member == null || !member.getFamilyId().equals(familyId)) {
            throw new RuntimeException("成员不存在");
        }

        member.setRole(role);
        familyMemberMapper.updateById(member);
    }

    /**
     * 删除家庭（只有创建者可以删除）
     */
    @Transactional
    public void deleteFamily(Long familyId, Long userId) {
        Family family = familyMapper.selectById(familyId);
        if (family == null) {
            throw new RuntimeException("家庭不存在");
        }

        if (!family.getCreatorId().equals(userId)) {
            throw new RuntimeException("只有家庭创建者才能删除家庭");
        }

        // 删除所有家庭成员
        familyMemberMapper.deleteByFamilyId(familyId);
        
        // 删除家庭
        familyMapper.deleteById(familyId);
    }

    private FamilyDTO convertToDTO(Family family) {
        if (family == null) {
            return null;
        }

        FamilyDTO dto = new FamilyDTO();
        dto.setId(family.getId());
        dto.setFamilyName(family.getFamilyName());
        dto.setCreatorId(family.getCreatorId());
        dto.setInviteCode(family.getInviteCode());
        dto.setDescription(family.getDescription());
        dto.setAvatar(family.getAvatar());
        dto.setStatus(family.getStatus());

        List<FamilyMember> members = familyMemberMapper.selectByFamilyId(family.getId());
        List<FamilyDTO.MemberInfo> memberInfos = new ArrayList<>();
        for (FamilyMember member : members) {
            User user = userMapper.selectById(member.getUserId());
            if (user != null) {
                FamilyDTO.MemberInfo info = new FamilyDTO.MemberInfo();
                info.setId(member.getId());
                info.setUserId(user.getId());
                info.setNickname(member.getNickname() != null ? member.getNickname() : user.getNickname());
                info.setAvatar(user.getAvatar());
                info.setRole(member.getRole());
                info.setJoinedAt(member.getJoinedAt());
                memberInfos.add(info);
            }
        }
        dto.setMembers(memberInfos);

        return dto;
    }

    /**
     * 获取家庭统计数据（管理员视角）
     */
    public Map<String, Object> getFamilyStatistics(Long familyId, Long userId, LocalDate startDate, LocalDate endDate) {
        // 验证成员身份
        FamilyMember member = familyMemberMapper.selectByFamilyIdAndUserId(familyId, userId);
        if (member == null) {
            throw new RuntimeException("您不是该家庭的成员");
        }

        // 默认本月
        if (startDate == null) {
            startDate = LocalDate.now().withDayOfMonth(1);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        Map<String, Object> result = new HashMap<>();

        // 家庭总收支
        BigDecimal totalIncome = transactionMapper.sumByTypeAndDateRange(familyId, "income", startDate, endDate);
        BigDecimal totalExpense = transactionMapper.sumByTypeAndDateRange(familyId, "expense", startDate, endDate);

        result.put("totalIncome", totalIncome != null ? totalIncome : BigDecimal.ZERO);
        result.put("totalExpense", totalExpense != null ? totalExpense : BigDecimal.ZERO);
        result.put("balance", (totalIncome != null ? totalIncome : BigDecimal.ZERO)
                .subtract(totalExpense != null ? totalExpense : BigDecimal.ZERO));
        result.put("startDate", startDate);
        result.put("endDate", endDate);

        // 各成员支出统计
        List<Map<String, Object>> memberExpenses = transactionMapper.sumByMember(familyId, startDate, endDate);
        List<Map<String, Object>> memberStats = new ArrayList<>();

        // 获取所有成员信息
        List<FamilyMember> members = familyMemberMapper.selectByFamilyId(familyId);
        Map<Long, FamilyMember> memberMap = members.stream()
                .collect(Collectors.toMap(FamilyMember::getUserId, m -> m));

        // 构建成员统计
        for (Map<String, Object> expense : memberExpenses) {
            Long memberId = (Long) expense.get("member_id");
            BigDecimal amount = (BigDecimal) expense.get("total");

            FamilyMember fm = memberMap.get(memberId);
            if (fm != null) {
                User user = userMapper.selectById(fm.getUserId());
                Map<String, Object> stat = new HashMap<>();
                stat.put("memberId", fm.getId());
                stat.put("userId", fm.getUserId());
                stat.put("nickname", fm.getNickname() != null ? fm.getNickname() : 
                        (user != null ? user.getNickname() : "未知"));
                stat.put("role", fm.getRole());
                stat.put("totalExpense", amount != null ? amount : BigDecimal.ZERO);
                memberStats.add(stat);
            }
        }

        // 添加没有消费记录的成员
        for (FamilyMember fm : members) {
            boolean found = memberStats.stream()
                    .anyMatch(s -> fm.getId().equals(s.get("memberId")));
            if (!found) {
                User user = userMapper.selectById(fm.getUserId());
                Map<String, Object> stat = new HashMap<>();
                stat.put("memberId", fm.getId());
                stat.put("userId", fm.getUserId());
                stat.put("nickname", fm.getNickname() != null ? fm.getNickname() : 
                        (user != null ? user.getNickname() : "未知"));
                stat.put("role", fm.getRole());
                stat.put("totalExpense", BigDecimal.ZERO);
                memberStats.add(stat);
            }
        }

        result.put("memberStats", memberStats);

        // 当前用户角色
        result.put("currentUserRole", member.getRole());

        return result;
    }

    private String generateInviteCode() {
        return RandomUtil.randomString(8).toUpperCase();
    }
}
