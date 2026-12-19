package com.commerce.security;

import com.commerce.domain.entity.Party;
import com.commerce.domain.entity.UserLogin;
import com.commerce.repository.PartyRepository;
import com.commerce.repository.UserLoginRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserLoginRepository userLoginRepository;

    @Autowired
    private PartyRepository partyRepository;

    @Autowired
    private OfbizOrBcryptPasswordEncoder passwordEncoder;

    @BeforeEach
    void setUpLegacyUsers() throws Exception {
        if (!partyRepository.existsById("legacy_party")) {
            Party p = new Party();
            p.setPartyId("legacy_party");
            p.setPartyTypeId("PERSON");
            p.setStatusId("PARTY_ENABLED");
            p.setCreatedStamp(OffsetDateTime.now());
            partyRepository.save(p);
        }
        if (!userLoginRepository.existsById("legacy_sha_user")) {
            // Salted OFBiz $SHA$ format
            String salt = "TestSalt99";
            byte[] digest = MessageDigest.getInstance("SHA-1")
                    .digest((salt + "secret123").getBytes(StandardCharsets.UTF_8));
            String hash = "$SHA$" + salt + "$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);

            UserLogin ul = new UserLogin();
            ul.setUserLoginId("legacy_sha_user");
            ul.setCurrentPassword(hash);
            ul.setEnabled("Y");
            ul.setIsSystem("N");
            ul.setPartyId("legacy_party");
            ul.setCreatedStamp(OffsetDateTime.now());
            userLoginRepository.save(ul);
        }
        if (!userLoginRepository.existsById("admin")) {
            Party adminParty = new Party();
            adminParty.setPartyId("admin");
            adminParty.setPartyTypeId("PERSON");
            adminParty.setStatusId("PARTY_ENABLED");
            partyRepository.save(adminParty);

            UserLogin admin = new UserLogin();
            admin.setUserLoginId("admin");
            admin.setCurrentPassword("{SHA}47b56994cbc2b6d10aa1be30f70165adb305a41a"); // "ofbiz"
            admin.setEnabled("Y");
            admin.setIsSystem("Y");
            admin.setPartyId("admin");
            userLoginRepository.save(admin);
        }
        if (!userLoginRepository.existsById("disabled_user")) {
            UserLogin disabled = new UserLogin();
            disabled.setUserLoginId("disabled_user");
            disabled.setCurrentPassword(passwordEncoder.encode("pass1234"));
            disabled.setEnabled("N");
            disabled.setPartyId("legacy_party");
            userLoginRepository.save(disabled);
        }
    }

    @Test
    void registerLoginRbacAndLegacyPasswordUpgradeWorkEndToEnd() throws Exception {
        // 1. Register a new customer
        String regPayload = """
                {
                  "username": "siva_customer",
                  "password": "StrongPassword!123",
                  "firstName": "Siva",
                  "lastName": "A",
                  "email": "siva.customer@example.com",
                  "phone": "9876543210"
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.authenticated").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String customerToken = regJson.path("data").path("token").asText();
        String customerPartyId = regJson.path("data").path("partyId").asText();

        // Duplicate registration rejected with 409 Conflict
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regPayload))
                .andExpect(status().isConflict());

        // 2. Wrong password returns 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"siva_customer\",\"password\":\"WrongPass\"}"))
                .andExpect(status().isUnauthorized());

        // 3. Disabled account returns 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"disabled_user\",\"password\":\"pass1234\"}"))
                .andExpect(status().isUnauthorized());

        // 4. Legacy OFBiz $SHA$ user logs in and transparently upgrades to BCrypt
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"legacy_sha_user\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
        assertThat(userLoginRepository.findById("legacy_sha_user").orElseThrow().getCurrentPassword())
                .startsWith("$2");

        // 5. Protected endpoints & RBAC verification
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("siva_customer"));

        // Customer cannot list all parties (403) or view another customer's party (403), but CAN view own party (200)
        mockMvc.perform(get("/api/v1/parties")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/parties/legacy_party")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/parties/" + customerPartyId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.partyId").value(customerPartyId));

        // Admin login via legacy {SHA} "ofbiz" hash accesses /api/v1/parties and /actuator/env
        MvcResult adminRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"ofbiz\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminRes.getResponse().getContentAsString())
                .path("data").path("token").asText();

        mockMvc.perform(get("/api/v1/parties")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk());
    }
}
