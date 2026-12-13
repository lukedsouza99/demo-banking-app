package com.example.demo.security;

import com.example.demo.dao.UserAccessor;
import com.example.demo.model.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserAccessor userAccessor;

    public DatabaseUserDetailsService(UserAccessor userAccessor) {
        this.userAccessor = userAccessor;
    }


    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userAccessor.findByUsername(username.toLowerCase(Locale.ROOT)).orElseThrow(() -> new UsernameNotFoundException("The user does not exist"));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles("USER")
                .build();
    }
}
