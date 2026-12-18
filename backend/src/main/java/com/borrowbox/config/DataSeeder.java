
package com.borrowbox.config;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.borrowbox.entity.Category;
import com.borrowbox.entity.Role;
import com.borrowbox.entity.User;
import com.borrowbox.enums.AccountStatus;
import com.borrowbox.enums.RoleName;
import com.borrowbox.repository.CategoryRepository;
import com.borrowbox.repository.RoleRepository;
import com.borrowbox.repository.UserRepository;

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

        seedRoles();
        seedCategories();

        if (adminSeedEnabled) {
            seedAdmin();
        }
    }

    private void seedRoles() {

        roleRepository.findByRoleName(RoleName.USER)
                .orElseGet(() ->
                        roleRepository.save(new Role(RoleName.USER)));

        roleRepository.findByRoleName(RoleName.ADMIN)
                .orElseGet(() ->
                        roleRepository.save(new Role(RoleName.ADMIN)));
    }

    private void seedCategories() {

        List<Category> categories = List.of(

                new Category(
                        "Furniture",
                        "Sofas, tables, chairs, desks and home furnishings",
                        "armchair"
                ),

                new Category(
                        "Appliances",
                        "Refrigerators, washing machines and home appliances",
                        "refrigerator"
                ),

                new Category(
                        "Study",
                        "Study desks, office chairs, lamps and learning equipment",
                        "book-open"
                ),

                new Category(
                        "Kitchen",
                        "Mixers, microwave ovens, cookware and kitchen equipment",
                        "utensils"
                ),

                new Category(
                        "Outdoor",
                        "Camping tents, bicycles, travel and outdoor equipment",
                        "tent"
                ),

                new Category(
                        "Kids",
                        "Strollers, toys, kids bicycles and learning kits",
                        "baby"
                )
        );

        for (Category category : categories) {

            boolean exists =
                    categoryRepository.existsByCategoryNameIgnoreCase(
                            category.getCategoryName()
                    );

            if (!exists) {
                categoryRepository.save(category);
            }
        }
    }

    private void seedAdmin() {

        if (userRepository.existsByEmailIgnoreCase(adminEmail)) {
            return;
        }

        Role adminRole = roleRepository
                .findByRoleName(RoleName.ADMIN)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "ADMIN role was not initialized"
                        ));

        Role userRole = roleRepository
                .findByRoleName(RoleName.USER)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "USER role was not initialized"
                        ));

        User admin = new User();

        admin.setFullName(adminFullName);
        admin.setEmail(adminEmail);
        admin.setMobileNumber("9999999999");

        admin.setPassword(
                passwordEncoder.encode(adminPassword)
        );

        admin.setCity("Hyderabad");
        admin.setArea("Headquarters");

        admin.setAccountStatus(AccountStatus.ACTIVE);

        admin.setRoles(Set.of(adminRole, userRole));

        userRepository.save(admin);
    }
}
