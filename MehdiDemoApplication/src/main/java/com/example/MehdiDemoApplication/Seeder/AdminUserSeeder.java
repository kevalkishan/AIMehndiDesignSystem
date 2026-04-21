package com.example.MehdiDemoApplication.Seeder;

import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.Role;
import com.example.MehdiDemoApplication.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminUserSeeder {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserSeeder(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public void seed() {
        if (appUserRepository.findByEmailIgnoreCase("admin@mehdi.ai").isPresent()) {
            return;
        }

        AppUser admin = new AppUser();
        admin.setEmail("admin@mehdi.ai");
        admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setRole(Role.ADMIN);
        admin.setCredits(0);
        appUserRepository.save(admin);
    }
}
