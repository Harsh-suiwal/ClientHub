package com.clienthub.user;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Spring Security calls this during login. */
@Service
public class LoginService implements UserDetailsService {

    private final UserRepository users;

    public LoginService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(email.trim().toLowerCase())
                .map(CurrentUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("No user with this email"));
    }
}
