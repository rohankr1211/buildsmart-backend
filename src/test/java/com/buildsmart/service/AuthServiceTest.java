package com.buildsmart.service;

import com.buildsmart.dto.AuthDtos;
import com.buildsmart.entity.ApprovalStatus;
import com.buildsmart.entity.Company;
import com.buildsmart.entity.Role;
import com.buildsmart.entity.User;
import com.buildsmart.exception.CompanyNotApprovedException;
import com.buildsmart.exception.NotFoundException;
import com.buildsmart.repository.CompanyRepository;
import com.buildsmart.repository.UserRepository;
import com.buildsmart.security.JwtUtil;
import com.buildsmart.security.LoginRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

class AuthServiceTest {

    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private LoginRateLimiter loginRateLimiter;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void registerCompany_createsCompanyAndCeo() {
        AuthDtos.RegisterCompanyRequest req = new AuthDtos.RegisterCompanyRequest();
        req.setCompanyName("Acme");
        req.setEmail("ceo@acme.com");
        req.setPassword("Password1!");

        given(companyRepository.findByCompanyName("Acme")).willReturn(Optional.empty());
        given(userRepository.findByEmail("ceo@acme.com")).willReturn(Optional.empty());
        given(passwordEncoder.encode(anyString())).willReturn("encoded");
        given(companyRepository.save(any(Company.class))).willAnswer(invocation -> {
            Company c = invocation.getArgument(0);
            c.setId(1L);
            return c;
        });

        AuthDtos.RegisterCompanyResponse resp = authService.registerCompany(req);

        assertThat(resp.getCompanyId()).isEqualTo(1L);
        assertThat(resp.getStatus()).isEqualTo(ApprovalStatus.PENDING_APPROVAL);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getRole()).isEqualTo(Role.CEO);
    }

    @Test
    void login_successfulWhenCompanyApproved() {
        AuthDtos.LoginRequest req = new AuthDtos.LoginRequest();
        req.setEmail("user@acme.com");
        req.setPassword("Password1!");

        Company company = Company.builder()
                .id(1L)
                .status(ApprovalStatus.APPROVED)
                .build();
        User user = User.builder()
                .id(10L)
                .email("user@acme.com")
                .password("encoded")
                .role(Role.CEO)
                .active(true)
                .firstLogin(true)
                .company(company)
                .build();

        given(userRepository.findByEmail("user@acme.com")).willReturn(Optional.of(user));
        given(passwordEncoder.matches("Password1!", "encoded")).willReturn(true);
        given(jwtUtil.generateToken(anyString(), any())).willReturn("jwt-token");

        AuthDtos.LoginResponse resp = authService.login(req);

        assertThat(resp.getToken()).isEqualTo("jwt-token");
        assertThat(resp.isFirstLogin()).isTrue();
        assertThat(resp.getCompanyStatus()).isEqualTo(ApprovalStatus.APPROVED);
    }

    @Test
    void login_failsForInvalidPassword() {
        AuthDtos.LoginRequest req = new AuthDtos.LoginRequest();
        req.setEmail("user@acme.com");
        req.setPassword("wrong");

        User user = User.builder()
                .email("user@acme.com")
                .password("encoded")
                .role(Role.CEO)
                .active(true)
                .build();

        given(userRepository.findByEmail("user@acme.com")).willReturn(Optional.of(user));
        given(passwordEncoder.matches("wrong", "encoded")).willReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void login_failsWhenCompanyNotApproved() {
        AuthDtos.LoginRequest req = new AuthDtos.LoginRequest();
        req.setEmail("user@acme.com");
        req.setPassword("Password1!");

        Company company = Company.builder()
                .id(1L)
                .status(ApprovalStatus.PENDING_APPROVAL)
                .build();
        User user = User.builder()
                .email("user@acme.com")
                .password("encoded")
                .role(Role.CEO)
                .active(true)
                .company(company)
                .build();

        given(userRepository.findByEmail("user@acme.com")).willReturn(Optional.of(user));
        given(passwordEncoder.matches("Password1!", "encoded")).willReturn(true);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(CompanyNotApprovedException.class);
    }
}

