package com.buildsmart.service;

import com.buildsmart.dto.UserDtos;
import com.buildsmart.entity.User;
import com.buildsmart.exception.NotFoundException;
import com.buildsmart.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private UserService userService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void changePassword_updatesPasswordWhenOldMatches() {
        UserDtos.ChangePasswordRequest req = new UserDtos.ChangePasswordRequest();
        req.setOldPassword("old");
        req.setNewPassword("newPassword1!");

        given(securityContext.getAuthentication()).willReturn(authentication);
        given(authentication.getName()).willReturn("user@acme.com");

        User user = User.builder()
                .id(1L)
                .email("user@acme.com")
                .password("encoded-old")
                .firstLogin(true)
                .build();

        given(userRepository.findByEmail("user@acme.com")).willReturn(Optional.of(user));
        given(passwordEncoder.matches("old", "encoded-old")).willReturn(true);
        given(passwordEncoder.encode(anyString())).willReturn("encoded-new");

        userService.changePassword(req);

        verify(userRepository).save(any(User.class));
    }

    @Test
    void changePassword_throwsWhenUserNotFound() {
        UserDtos.ChangePasswordRequest req = new UserDtos.ChangePasswordRequest();
        req.setOldPassword("old");
        req.setNewPassword("newPassword1!");

        given(securityContext.getAuthentication()).willReturn(authentication);
        given(authentication.getName()).willReturn("user@acme.com");
        given(userRepository.findByEmail("user@acme.com")).willReturn(Optional.empty());

        assertThatThrownBy(() -> userService.changePassword(req))
                .isInstanceOf(NotFoundException.class);
    }
}

