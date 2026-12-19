package com.commerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponseDTO {
    private String username;
    private String partyId;
    private String firstName;
    private String lastName;
    private String email;
    private List<String> roles;
    private boolean authenticated;
    private String message;
    private String token;
    private String tokenType;
}
