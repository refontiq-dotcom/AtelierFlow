package com.atelierflow.security;

import com.atelierflow.domain.User;
import com.atelierflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AtelierUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public AtelierUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        User user = userRepository.findByPhoneOrEmailWithWorkshop(identifier)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable"));
        return new AtelierUserDetails(user);
    }
}
