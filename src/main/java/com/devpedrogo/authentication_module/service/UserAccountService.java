package com.devpedrogo.authentication_module.service;

import com.devpedrogo.authentication_module.domain.entity.User;
import com.devpedrogo.authentication_module.domain.exception.InvalidCurrentPasswordException;
import com.devpedrogo.authentication_module.dto.ChangePasswordRequest;
import com.devpedrogo.authentication_module.dto.UpdateNameRequest;
import com.devpedrogo.authentication_module.dto.UserProfileResponse;
import com.devpedrogo.authentication_module.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserAccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public UserProfileResponse updateName(User user, UpdateNameRequest request) {
        user.setName(request.name().trim());
        User updatedUser = userRepository.save(user);
        return UserProfileResponse.from(updatedUser);
    }

    @Transactional
    public void changePassword(User user, ChangePasswordRequest request) {
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new InvalidCurrentPasswordException();
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
        refreshTokenService.revokeAllTokens(user);
    }
}
