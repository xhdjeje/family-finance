package com.family.finance.service;

import cn.hutool.core.util.RandomUtil;
import com.family.finance.config.JwtTokenProvider;
import com.family.finance.dto.AuthResponse;
import com.family.finance.dto.LoginRequest;
import com.family.finance.dto.RegisterRequest;
import com.family.finance.entity.Family;
import com.family.finance.entity.FamilyMember;
import com.family.finance.entity.User;
import com.family.finance.mapper.FamilyMapper;
import com.family.finance.mapper.FamilyMemberMapper;
import com.family.finance.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final FamilyMapper familyMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // 检查用户名是否存在
        if (userMapper.selectByUsername(request.getUsername()) != null) {
            throw new RuntimeException("用户名已存在");
        }

        // 检查手机号是否存在
        if (request.getPhone() != null && userMapper.selectByPhone(request.getPhone()) != null) {
            throw new RuntimeException("手机号已被注册");
        }

        // 检查邮箱是否存在
        if (request.getEmail() != null && userMapper.selectByEmail(request.getEmail()) != null) {
            throw new RuntimeException("邮箱已被注册");
        }

        // 创建用户
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setNickname(request.getNickname() != null ? request.getNickname() : request.getUsername());
        user.setStatus(1);
        userMapper.insert(user);

        // 自动创建默认家庭
        Family family = new Family();
        family.setFamilyName(user.getNickname() + "的家庭");
        family.setCreatorId(user.getId());
        family.setInviteCode(generateInviteCode());
        family.setStatus(1);
        familyMapper.insert(family);

        // 添加用户为家庭管理员
        FamilyMember familyMember = new FamilyMember();
        familyMember.setFamilyId(family.getId());
        familyMember.setUserId(user.getId());
        familyMember.setRole("admin");
        familyMember.setNickname(user.getNickname());
        familyMember.setStatus(1);
        familyMember.setJoinedAt(LocalDateTime.now());
        familyMemberMapper.insert(familyMember);

        return generateAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userMapper.selectByUsername(request.getUsername());
        if (user == null) {
            throw new RuntimeException("用户名或密码错误");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }

        if (user.getStatus() != 1) {
            throw new RuntimeException("账号已被禁用");
        }

        // 更新登录信息
        user.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(user);

        return generateAuthResponse(user);
    }

    public AuthResponse refreshToken(String refreshToken) {
        if (!tokenProvider.validateToken(refreshToken)) {
            throw new RuntimeException("无效的刷新令牌");
        }

        Long userId = tokenProvider.getUserIdFromToken(refreshToken);
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new RuntimeException("用户不存在或已被禁用");
        }

        return generateAuthResponse(user);
    }

    private AuthResponse generateAuthResponse(User user) {
        String accessToken = tokenProvider.generateToken(user.getId(), user.getUsername());
        String refreshToken = tokenProvider.generateRefreshToken(user.getId(), user.getUsername());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(86400000L)
                .user(AuthResponse.UserInfo.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .nickname(user.getNickname())
                        .avatar(user.getAvatar())
                        .phone(user.getPhone())
                        .email(user.getEmail())
                        .build())
                .build();
    }

    private String generateInviteCode() {
        return RandomUtil.randomString(8).toUpperCase();
    }
}
