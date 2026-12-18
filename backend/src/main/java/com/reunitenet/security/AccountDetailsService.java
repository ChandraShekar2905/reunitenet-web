package com.reunitenet.security;

import com.reunitenet.persistence.UserAccountEntity;
import com.reunitenet.persistence.UserAccountRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Tells Spring Security how to find a user: from user_account, with lockout and disabled flags. */
@Service
public class AccountDetailsService implements UserDetailsService {
    private final UserAccountRepository users;

    public AccountDetailsService(UserAccountRepository users) { this.users = users; }

    @Override
    public UserDetails loadUserByUsername(String username) {
        UserAccountEntity u = users.findById(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));
        return User.withUsername(u.getUsername())
                .password(u.getPasswordHash())
                .authorities(u.getRole().authorities())
                .accountLocked(u.isLocked())             // 5 wrong passwords: LockedException, password not even checked
                .disabled(!u.isActive())
                .build();
    }
}
