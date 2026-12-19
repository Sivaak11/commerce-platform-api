package com.commerce.security;

import com.commerce.dto.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import javax.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors().and().csrf().disable()
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()
                .exceptionHandling()
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write(objectMapper.writeValueAsString(
                            ApiResponse.error("Authentication required")));
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write(objectMapper.writeValueAsString(
                            ApiResponse.error("Access denied")));
                })
                .and()
                .authorizeRequests()
                // Public API docs and health check
                .antMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                .antMatchers("/actuator/health", "/actuator/info").permitAll()
                .antMatchers("/actuator/**").hasRole("ADMIN")
                .antMatchers(HttpMethod.GET, "/api/v1/health").permitAll()
                // Public auth login & registration (auth/me requires authentication)
                .antMatchers("/api/v1/auth/login", "/api/v1/auth/register").permitAll()
                // Public catalog browsing, category tree, and guest shopping cart
                .antMatchers(HttpMethod.GET, "/api/v1/products/**", "/api/v1/categories/**", "/api/v1/search/**").permitAll()
                .antMatchers("/api/v1/cart/add-to-cart", "/api/v1/cart/add-to-cart-by-product-id",
                        "/api/v1/cart/view-cart", "/api/v1/cart/get-cart",
                        "/api/v1/cart/modify-cart", "/api/v1/cart/remove-cart",
                        "/api/v1/cart/clear",
                        "/api/rest/storefront/v1/cart/**").permitAll()
                // Razorpay webhook uses signature verification
                .antMatchers(HttpMethod.POST, "/api/v1/payment/razorpay/webhook").permitAll()
                // Smoke test endpoints (controller itself is profile-gated to smoke/dev)
                .antMatchers("/api/v1/smoke-test/**").permitAll()
                // Everything else requires valid JWT authentication
                .anyRequest().authenticated()
                .and()
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
