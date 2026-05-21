package com.att.tdp.issueflow.security;

import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Called by JwtAuthFilter with a numeric userId string, and by AuthenticationManager with a username.
     */
    @Override
    public UserDetails loadUserByUsername(String idOrUsername) throws UsernameNotFoundException {
        User user;
        try {
            Long userId = Long.parseLong(idOrUsername);
            user = userRepository.findById(userId)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found: " + idOrUsername));
        } catch (NumberFormatException e) {
            user = userRepository.findByUsername(idOrUsername)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found: " + idOrUsername));
        }
        return buildUserDetails(user);
    }

    private UserDetails buildUserDetails(User user) {
        return new org.springframework.security.core.userdetails.User(
                String.valueOf(user.getId()),
                user.getPasswordHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
    }
}
