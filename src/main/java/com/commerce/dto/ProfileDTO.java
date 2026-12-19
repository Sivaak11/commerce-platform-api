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
public class ProfileDTO {
    private String partyId;
    private String username;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private List<String> roles;
}
