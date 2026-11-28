package cl.lowcost.ufs.users.Config;

import cl.lowcost.ufs.users.Models.Roles;
import cl.lowcost.ufs.users.Models.User;
import cl.lowcost.ufs.users.Repos.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

// Crea el único admin al arrancar (si ADMIN_EMAIL y ADMIN_PASSWORD están definidos y todavía no hay ningún admin).
@Configuration
public class AdminSeeder {

    @Bean
    CommandLineRunner seedAdmin(UserRepository users, PasswordEncoder encoder,
                                @Value("${app.admin.email:}") String email,
                                @Value("${app.admin.password:}") String password) {
        return args -> {
            if (email.isBlank() || password.isBlank()) {
                return;
            }
            String normalized = email.trim().toLowerCase(Locale.ROOT);
            if (users.existsByRole(Roles.ADMIN) || users.existsByEmail(normalized)) {
                return;
            }
            User admin = new User();
            admin.setEmail(normalized);
            admin.setPasswordHash(encoder.encode(password));
            admin.setNickname("admin");
            admin.setRole(Roles.ADMIN);
            users.save(admin);
        };
    }
}
