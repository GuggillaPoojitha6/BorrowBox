package com.borrowbox.config;

import com.borrowbox.entity.Category;
import com.borrowbox.entity.Role;
import com.borrowbox.entity.User;
import com.borrowbox.enums.AccountStatus;
import com.borrowbox.enums.RoleName;
import com.borrowbox.repository.CategoryRepository;
import com.borrowbox.repository.RoleRepository;
import com.borrowbox.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Component
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${borrowbox.admin.seed-enabled:true}")
    private boolean adminSeedEnabled;

    @Value("${borrowbox.admin.email:admin@borrowbox.local}")
    private String adminEmail;

    @Value("${borrowbox.admin.password:Admin@BorrowBox123}")
    private String adminPassword;

    @Value("${borrowbox.admin.full-name:BorrowBox Administrator}")
    private String adminFullName;

    public DataSeeder(
            RoleRepository roleRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role userRole = roleRepository.findByRoleName(RoleName.USER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.USER)));
        Role adminRole = roleRepository.findByRoleName(RoleName.ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ADMIN)));

        List<Category> defaults = List.of(
                new Category("Furniture", "Sofas, tables, chairs, desks, and home furnishings", "armchair"),
                new Category("Appliances", "Kitchen appliances, air coolers, vacuum cleaners, and electronics", "refrigerator"),
                new Category("Study", "Study desks, lamps, whiteboards, monitors, and books", "book-open"),
                new Category("Kitchen", "Mixers, coffee makers, cookware sets, and dining gear", "utensils"),
                new Category("Outdoor", "Camping tents, bicycles, travel bags, and patio gear", "tent"),
                new Category("Kids", "Strollers, cribs, toys, kids bikes, and learning kits", "baby"),
                new Category("Others", "Tools, party supplies, cameras, and miscellaneous household items", "box")
        );

        for (Category cat : defaults) {
            if (!categoryRepository.existsByCategoryNameIgnoreCase(cat.getCategoryName())) {
                categoryRepository.save(cat);
            }
        }

        if (adminSeedEnabled && !userRepository.existsByEmailIgnoreCase(adminEmail)) {
            User admin = new User();
            admin.setFullName(adminFullName);
            admin.setEmail(adminEmail);
            admin.setMobileNumber("9999999999");
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setCity("Bengaluru");
            admin.setArea("HQ");
            admin.setAccountStatus(AccountStatus.ACTIVE);
            admin.setRoles(Set.of(adminRole, userRole));
            userRepository.save(admin);
        }
    }
}
