-- BorrowBox Peer-to-Peer Rental Marketplace
-- MySQL 8 Database Schema

CREATE DATABASE IF NOT EXISTS borrowbox
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE borrowbox;

-- 1. Roles
CREATE TABLE IF NOT EXISTS roles (
    role_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(30) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- 2. Users
CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    mobile_number VARCHAR(20) NOT NULL,
    password VARCHAR(255) NOT NULL,
    profile_image VARCHAR(500) NULL,
    city VARCHAR(100) NULL,
    area VARCHAR(150) NULL,
    preferred_role VARCHAR(20) NULL,
    account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_users_city (city),
    INDEX idx_users_status (account_status)
) ENGINE=InnoDB;

-- User-Role join table
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (role_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 3. Categories
CREATE TABLE IF NOT EXISTS categories (
    category_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255) NULL,
    icon VARCHAR(60) NOT NULL DEFAULT 'box'
) ENGINE=InnoDB;

-- 4. Products
CREATE TABLE IF NOT EXISTS products (
    product_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    daily_rent DECIMAL(10, 2) NOT NULL,
    security_deposit DECIMAL(10, 2) NULL DEFAULT 0.00,
    product_condition VARCHAR(40) NOT NULL,
    city VARCHAR(100) NOT NULL,
    area VARCHAR(150) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_owner FOREIGN KEY (owner_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (category_id),
    INDEX idx_products_city (city),
    INDEX idx_products_category (category_id),
    INDEX idx_products_status (status),
    INDEX idx_products_owner (owner_id),
    INDEX idx_products_daily_rent (daily_rent)
) ENGINE=InnoDB;

-- 5. Product Images (max 5 per product enforced in service)
CREATE TABLE IF NOT EXISTS product_images (
    image_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products (product_id) ON DELETE CASCADE,
    INDEX idx_product_images_product (product_id)
) ENGINE=InnoDB;

-- 6. Availability windows / blocked ranges
CREATE TABLE IF NOT EXISTS availability (
    availability_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_availability_product FOREIGN KEY (product_id) REFERENCES products (product_id) ON DELETE CASCADE,
    INDEX idx_availability_product_dates (product_id, start_date, end_date)
) ENGINE=InnoDB;

-- 7. Bookings
CREATE TABLE IF NOT EXISTS bookings (
    booking_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    borrower_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    rental_days INT NOT NULL,
    daily_rent DECIMAL(10, 2) NOT NULL,
    security_deposit DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_rent DECIMAL(10, 2) NOT NULL,
    borrower_message VARCHAR(500) NULL,
    booking_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bookings_product FOREIGN KEY (product_id) REFERENCES products (product_id) ON DELETE CASCADE,
    CONSTRAINT fk_bookings_owner FOREIGN KEY (owner_id) REFERENCES users (user_id),
    CONSTRAINT fk_bookings_borrower FOREIGN KEY (borrower_id) REFERENCES users (user_id),
    INDEX idx_bookings_product_dates (product_id, start_date, end_date, booking_status),
    INDEX idx_bookings_owner (owner_id, booking_status),
    INDEX idx_bookings_borrower (borrower_id, booking_status)
) ENGINE=InnoDB;

-- 8. Favourites
CREATE TABLE IF NOT EXISTS favourites (
    favourite_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_favourites_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_favourites_product FOREIGN KEY (product_id) REFERENCES products (product_id) ON DELETE CASCADE,
    CONSTRAINT uq_favourites_user_product UNIQUE (user_id, product_id)
) ENGINE=InnoDB;

-- 9. Notifications
CREATE TABLE IF NOT EXISTS notifications (
    notification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(500) NOT NULL,
    notification_type VARCHAR(40) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    reference_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    INDEX idx_notifications_user_read (user_id, is_read, created_at)
) ENGINE=InnoDB;

-- 10. Reviews
CREATE TABLE IF NOT EXISTS reviews (
    review_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    reviewed_user_id BIGINT NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_reviews_rating CHECK (rating >= 1 AND rating <= 5),
    CONSTRAINT fk_reviews_booking FOREIGN KEY (booking_id) REFERENCES bookings (booking_id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_reviewer FOREIGN KEY (reviewer_id) REFERENCES users (user_id),
    CONSTRAINT fk_reviews_reviewed_user FOREIGN KEY (reviewed_user_id) REFERENCES users (user_id),
    CONSTRAINT uq_reviews_booking_reviewer UNIQUE (booking_id, reviewer_id),
    INDEX idx_reviews_reviewed_user (reviewed_user_id)
) ENGINE=InnoDB;

-- 11. Disputes
CREATE TABLE IF NOT EXISTS disputes (
    dispute_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    raised_by BIGINT NOT NULL,
    reason VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    evidence_image VARCHAR(500) NULL,
    dispute_status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    admin_remarks VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP NULL,
    CONSTRAINT fk_disputes_booking FOREIGN KEY (booking_id) REFERENCES bookings (booking_id) ON DELETE CASCADE,
    CONSTRAINT fk_disputes_user FOREIGN KEY (raised_by) REFERENCES users (user_id),
    INDEX idx_disputes_status (dispute_status),
    INDEX idx_disputes_user (raised_by)
) ENGINE=InnoDB;

-- 12. Blacklisted JWT Tokens (Logout invalidation)
CREATE TABLE IF NOT EXISTS blacklisted_tokens (
    token_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_blacklisted_expires (expires_at)
) ENGINE=InnoDB;

-- 13. Password Reset Tokens
CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token VARCHAR(120) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pwd_reset_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Seed default roles
INSERT IGNORE INTO roles (role_name) VALUES ('USER'), ('ADMIN');

-- Seed default categories
INSERT IGNORE INTO categories (category_name, description, icon) VALUES
('Furniture', 'Sofas, tables, chairs, desks, and home furnishings', 'armchair'),
('Appliances', 'Kitchen appliances, air coolers, vacuum cleaners, and electronics', 'refrigerator'),
('Study', 'Study desks, lamps, whiteboards, monitors, and books', 'book-open'),
('Kitchen', 'Mixers, coffee makers, cookware sets, and dining gear', 'utensils'),
('Outdoor', 'Camping tents, bicycles, travel bags, and patio gear', 'tent'),
('Kids', 'Strollers, cribs, toys, kids bikes, and learning kits', 'baby'),
('Others', 'Tools, party supplies, cameras, and miscellaneous household items', 'box');
