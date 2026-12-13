package com.bank.bank_backend.service;

import com.bank.bank_backend.config.AppProperties;
import com.bank.bank_backend.dto.auth.*;
import com.bank.bank_backend.dto.common.MessageResponse;
import com.bank.bank_backend.entity.*;
import com.bank.bank_backend.repository.*;
import com.bank.bank_backend.security.CustomUserDetails;
import com.bank.bank_backend.security.JwtService;
import com.bank.bank_backend.util.TokenUtil;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MailService mailService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final BankEmployeeRepository employeeRepository;
    private final BranchRepository branchRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AppProperties props;
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    public AuthService(AuthenticationManager authenticationManager,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       MailService mailService,
                       UserRepository userRepository,
                       CustomerRepository customerRepository,
                       BankEmployeeRepository employeeRepository,
                       BranchRepository branchRepository,
                       JdbcTemplate jdbcTemplate,
                       AppProperties props) {
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mailService = mailService;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.branchRepository = branchRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.props = props;
    }

    @Transactional
    public MessageResponse register(RegisterRequest request) {
        String username = request.username().trim().toLowerCase();
        String email = request.email().trim().toLowerCase();

        if (userRepository.findByUsernameIgnoreCase(username).isPresent()) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalArgumentException("Email already registered");
        }

        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new IllegalArgumentException("Branch not found: " + request.branchId()));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);
        user.setFailedAttempts(0);
        user = userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setBranch(branch);
        customer.setFirstName(request.firstName().trim());
        customer.setLastName(request.lastName().trim());
        customer.setPhone(request.phone());
        customer.setDateOfBirth(request.dateOfBirth());
        customer.setGender(request.gender());
        customer.setAddress(request.address().trim());
        customer.setCity(request.city().trim());
        customer.setPincode(request.pincode());
        customer.setPanNumber(request.panNumber());
        customer.setMonthlyIncome(request.monthlyIncome());
        customer.setKycStatus(KycStatus.PENDING);
        customerRepository.save(customer);

        return new MessageResponse("Registration received. You can log in once the bank verifies your KYC.");
    }

    // Deliberately NOT @Transactional so failed-attempt updates are not rolled back on exception
    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim().toLowerCase();
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, request.password()));
            CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
            recordLoginSuccess(user.getUserId());
            return buildLoginResponse(user);
        } catch (BadCredentialsException e) {
            boolean nowLocked = recordLoginFailure(username);
            if (nowLocked) {
                throw new LockedException("Locked after too many failed attempts");
            }
            throw e;
        }
    }

    private void recordLoginSuccess(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            user.setLastLogin(LocalDateTime.now());
            userRepository.save(user);
        });
    }

    private boolean recordLoginFailure(String username) {
        return userRepository.findByUsernameIgnoreCase(username).map(user -> {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
                userRepository.save(user);
                return true;
            }
            userRepository.save(user);
            return false;
        }).orElse(false);
    }

    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String email = request.email().trim().toLowerCase();
        var userOpt = userRepository.findByEmailIgnoreCase(email);
        if (userOpt.isPresent()) {
            Long userId = userOpt.get().getId();
            String token = TokenUtil.randomToken();
            log.info("PASSWORD_RESET_TOKEN => {}", token);
            String tokenHash = TokenUtil.sha256Hex(token);
            LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(props.resetTokenMinutes());

            jdbcTemplate.update(
                    "INSERT INTO password_reset_tokens (user_id, token_hash, expires_at, used) VALUES (?, ?, ?, false)",
                    userId, tokenHash, expiresAt
            );
            mailService.sendPasswordReset(email, props.frontendUrl() + "/reset-password?token=" + token);
        }
        return new MessageResponse("If that email is registered, a reset link has been sent.");
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        String tokenHash = TokenUtil.sha256Hex(request.getToken());
        Long userId = jdbcTemplate.query(
                "SELECT user_id FROM password_reset_tokens WHERE token_hash = ? AND used = false AND expires_at > NOW() LIMIT 1",
                rs -> rs.next() ? rs.getLong("user_id") : null,
                tokenHash
        );

        if (userId == null) {
            throw new IllegalArgumentException("Invalid or expired reset token");
        }

        userRepository.findById(userId).ifPresent(user -> {
            user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        });

        jdbcTemplate.update(
                "UPDATE password_reset_tokens SET used = true WHERE token_hash = ?",
                tokenHash
        );

        return new MessageResponse("Password updated. You can log in with your new password.");
    }

    private LoginResponse buildLoginResponse(CustomUserDetails user) {
        Long customerId = null;
        Long employeeId = null;
        String displayName = "Administrator";

        var customer = customerRepository.findByUser_Id(user.getUserId());
        if (customer.isPresent()) {
            customerId = customer.get().getId();
            displayName = customer.get().getFirstName() + " " + customer.get().getLastName();
        } else {
            var employee = employeeRepository.findByUser_Id(user.getUserId());
            if (employee.isPresent()) {
                employeeId = employee.get().getId();
                displayName = employee.get().getFirstName() + " " + employee.get().getLastName();
            }
        }
        return new LoginResponse(jwtService.generateToken(user), "Bearer", jwtService.getExpirationSeconds(),
                user.getUserId(), user.getUsername(), user.getRole().name(), customerId, employeeId, displayName);
    }
}