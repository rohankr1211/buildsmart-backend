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
import com.buildsmart.service.AuditLogService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginRateLimiter loginRateLimiter;
    private final AuditLogService auditLogService;

    public AuthService(CompanyRepository companyRepository,
                       UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       LoginRateLimiter loginRateLimiter,
                       AuditLogService auditLogService) {
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.loginRateLimiter = loginRateLimiter;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthDtos.RegisterCompanyResponse registerCompany(AuthDtos.RegisterCompanyRequest request) {
        companyRepository.findByCompanyName(request.getCompanyName())
                .ifPresent(c -> {
                    throw new IllegalArgumentException("Company name already exists");
                });

        userRepository.findByEmail(request.getEmail())
                .ifPresent(u -> {
                    throw new IllegalArgumentException("Email already in use");
                });

        Company company = Company.builder()
                .companyName(request.getCompanyName())
                .ceoEmail(request.getEmail())
                .status(ApprovalStatus.PENDING_APPROVAL)
                .build();
        company = companyRepository.save(company);

        User ceo = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.CEO)
                .company(company)
                .active(true)
                .firstLogin(false)
                .build();
        userRepository.save(ceo);

        auditLogService.log(
                "COMPANY_REGISTERED",
                request.getEmail(),
                "COMPANY",
                company.getId(),
                "Company registered with name: " + company.getCompanyName()
        );

        AuthDtos.RegisterCompanyResponse response = new AuthDtos.RegisterCompanyResponse();
        response.setCompanyId(company.getId());
        response.setCompanyName(company.getCompanyName());
        response.setCeoEmail(company.getCeoEmail());
        response.setStatus(company.getStatus());
        return response;
    }

    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        loginRateLimiter.validateLoginAttempt(request.getEmail());
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new NotFoundException("Invalid email or password"));

        if (!user.isActive()) {
            throw new IllegalArgumentException("User is inactive");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new NotFoundException("Invalid email or password");
        }

        ApprovalStatus companyStatus = null;
        if (user.getCompany() != null) {
            companyStatus = user.getCompany().getStatus();
            if (companyStatus != ApprovalStatus.APPROVED && user.getRole() != Role.PLATFORM_ADMIN) {
                throw new CompanyNotApprovedException("Company is not approved");
            }
        }

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole());

        auditLogService.log(
                "LOGIN",
                user.getEmail(),
                "USER",
                user.getId(),
                "User logged in with role " + user.getRole()
        );

        return AuthDtos.LoginResponse.builder()
                .token(token)
                .role(user.getRole())
                .firstLogin(user.isFirstLogin())
                .companyStatus(companyStatus)
                .build();
    }
}

