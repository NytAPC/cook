package com.cook.servers.service;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.cook.servers.common.BizException;
import com.cook.servers.domain.entity.AppUser;
import com.cook.servers.domain.repository.AppUserRepository;
import com.cook.servers.dto.auth.AuthRequest;
import com.cook.servers.dto.auth.AuthResponse;
import com.cook.servers.dto.auth.LoginRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AuthResponse register(AuthRequest request) {
        String username = normalizeUsername(request.username());
        if (appUserRepository.existsByUsername(username)) {
            throw new BizException("用户名已存在，请更换后重试");
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        appUserRepository.save(user);
        return issueToken(user);
    }

    public AuthResponse login(LoginRequest request) {
        String username = normalizeUsername(request.username());
        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new BizException("用户名或密码错误"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BizException("用户名或密码错误");
        }
        return issueToken(user);
    }

    private AuthResponse issueToken(AppUser user) {
        try {
            StpUtil.login(user.getId());
            SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
            return new AuthResponse(tokenInfo.getTokenName(), tokenInfo.getTokenValue(), user.getId(), user.getUsername());
        } catch (Exception exception) {
            log.error("failed to create auth token for userId={}", user.getId(), exception);
            throw new BizException("登录会话创建失败，请检查 Redis 连接与密码配置");
        }
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim();
    }
}
