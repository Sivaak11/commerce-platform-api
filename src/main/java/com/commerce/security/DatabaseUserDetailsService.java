package com.commerce.security;

import com.commerce.domain.entity.UserLogin;
import com.commerce.repository.UserLoginRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService {

    private static final Set<String> ADMIN_LOGINS = Set.of("admin", "bizadmin", "ltdadmin1");

    private final UserLoginRepository userLoginRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserLogin user = userLoginRepository.findById(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        boolean enabled = !"N".equalsIgnoreCase(user.getEnabled());
        List<GrantedAuthority> authorities = resolveAuthorities(user);

        return User.builder()
                .username(user.getUserLoginId())
                .password(user.getCurrentPassword() != null ? user.getCurrentPassword() : "")
                .disabled(!enabled)
                .authorities(authorities)
                .build();
    }

    public List<String> resolveRoleNames(UserLogin user) {
        List<String> roles = new ArrayList<>();
        roles.add("ROLE_USER");
        if (ADMIN_LOGINS.contains(user.getUserLoginId().toLowerCase())
                || "Y".equalsIgnoreCase(user.getIsSystem())) {
            roles.add("ROLE_ADMIN");
        }
        return roles;
    }

    private List<GrantedAuthority> resolveAuthorities(UserLogin user) {
        List<GrantedAuthority> list = new ArrayList<>();
        for (String role : resolveRoleNames(user)) {
            list.add(new SimpleGrantedAuthority(role));
        }
        return list;
    }
}
