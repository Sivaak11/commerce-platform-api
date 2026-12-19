package com.commerce.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequestDTO {

    @NotBlank(message = "Username cannot be blank")
    @JsonAlias({"userLoginId", "username", "USER_LOGIN_ID", "user_login_id"})
    private String username;

    @NotBlank(message = "Password cannot be blank")
    @JsonAlias({"currentPassword", "password", "CURRENT_PASSWORD", "current_password"})
    private String password;
}

