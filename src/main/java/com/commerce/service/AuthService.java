package com.commerce.service;

import com.commerce.domain.entity.CustomerProfile;
import com.commerce.domain.entity.Party;
import com.commerce.domain.entity.UserLogin;
import com.commerce.dto.LoginRequestDTO;
import com.commerce.dto.LoginResponseDTO;
import com.commerce.dto.RegisterRequestDTO;
import com.commerce.exception.ConflictException;
import com.commerce.repository.CustomerProfileRepository;
import com.commerce.repository.PartyRepository;
import com.commerce.repository.UserLoginRepository;
import com.commerce.security.DatabaseUserDetailsService;
import com.commerce.security.JwtTokenProvider;
import com.commerce.security.OfbizOrBcryptPasswordEncoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserLoginRepository userLoginRepository;
    private final PartyRepository partyRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final OfbizOrBcryptPasswordEncoder passwordEncoder;
    private final DatabaseUserDetailsService userDetailsService;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public LoginResponseDTO authenticate(LoginRequestDTO request) {
        String username = request.getUsername().trim();
        UserLogin user = userLoginRepository.findById(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        if ("N".equalsIgnoreCase(user.getEnabled())) {
            throw new DisabledException("User account is disabled");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getCurrentPassword())) {
            throw new BadCredentialsException("Invalid username or password");
        }

        // Transparently upgrade legacy OFBiz SHA hash to BCrypt upon successful login
        if (passwordEncoder.needsUpgrade(user.getCurrentPassword())) {
            user.setCurrentPassword(passwordEncoder.encode(request.getPassword()));
            user.setLastUpdatedStamp(OffsetDateTime.now());
            userLoginRepository.save(user);
            log.info("Upgraded legacy password hash to BCrypt for user={}", username);
        }

        return buildAuthResponse(user, "Login successful");
    }

    @Transactional
    public LoginResponseDTO register(RegisterRequestDTO request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userLoginRepository.existsById(username)) {
            throw new ConflictException("Username is already registered: " + username);
        }
        if (customerProfileRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered: " + email);
        }

        String partyId = "CUST_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        OffsetDateTime now = OffsetDateTime.now();

        Party party = new Party();
        party.setPartyId(partyId);
        party.setPartyTypeId("PERSON");
        party.setPreferredCurrencyUomId("INR");
        party.setStatusId("PARTY_ENABLED");
        party.setDescription(request.getFirstName().trim() + (StringUtils.hasText(request.getLastName()) ? " " + request.getLastName().trim() : ""));
        party.setCreatedStamp(now);
        party.setLastUpdatedStamp(now);
        partyRepository.save(party);

        UserLogin userLogin = new UserLogin();
        userLogin.setUserLoginId(username);
        userLogin.setCurrentPassword(passwordEncoder.encode(request.getPassword()));
        userLogin.setEnabled("Y");
        userLogin.setIsSystem("N");
        userLogin.setHasLoggedOut("N");
        userLogin.setPartyId(partyId);
        userLogin.setCreatedStamp(now);
        userLogin.setLastUpdatedStamp(now);
        userLoginRepository.save(userLogin);

        CustomerProfile profile = new CustomerProfile();
        profile.setPartyId(partyId);
        profile.setUserLoginId(username);
        profile.setFirstName(request.getFirstName().trim());
        profile.setLastName(StringUtils.hasText(request.getLastName()) ? request.getLastName().trim() : "");
        profile.setEmail(email);
        profile.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : "");
        profile.setCreatedStamp(now);
        profile.setLastUpdatedStamp(now);
        customerProfileRepository.save(profile);

        return buildAuthResponse(userLogin, "Registration successful");
    }

    @Transactional(readOnly = true)
    public LoginResponseDTO getCurrentUser(String username) {
        UserLogin user = userLoginRepository.findById(username)
                .orElseThrow(() -> new BadCredentialsException("Authenticated user not found"));
        Optional<CustomerProfile> profOpt = customerProfileRepository.findByUserLoginId(username);
        List<String> roles = userDetailsService.resolveRoleNames(user);
        return LoginResponseDTO.builder()
                .username(user.getUserLoginId())
                .partyId(user.getPartyId())
                .firstName(profOpt.map(CustomerProfile::getFirstName).orElse(user.getUserLoginId()))
                .lastName(profOpt.map(CustomerProfile::getLastName).orElse(""))
                .email(profOpt.map(CustomerProfile::getEmail).orElse(username.contains("@") ? username : ""))
                .roles(roles)
                .authenticated(true)
                .message("Authenticated")
                .build();
    }

    private LoginResponseDTO buildAuthResponse(UserLogin user, String message) {
        List<String> roles = userDetailsService.resolveRoleNames(user);
        Map<String, Object> claims = new HashMap<>();
        claims.put("partyId", user.getPartyId());
        claims.put("roles", roles);

        String jwt = jwtTokenProvider.generateToken(user.getUserLoginId(), claims);
        Optional<CustomerProfile> profOpt = customerProfileRepository.findByUserLoginId(user.getUserLoginId());

        return LoginResponseDTO.builder()
                .username(user.getUserLoginId())
                .partyId(user.getPartyId())
                .firstName(profOpt.map(CustomerProfile::getFirstName).orElse(user.getUserLoginId()))
                .lastName(profOpt.map(CustomerProfile::getLastName).orElse(""))
                .email(profOpt.map(CustomerProfile::getEmail).orElse(user.getUserLoginId().contains("@") ? user.getUserLoginId() : ""))
                .roles(roles)
                .authenticated(true)
                .message(message)
                .token(jwt)
                .tokenType("Bearer")
                .build();
    }
}
