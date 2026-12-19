-- BorrowBox MySQL Schema (Synchronized 1:1 with Spring Boot JPA Entities)
-- Engine: MySQL 8.0+ | Charset: utf8mb4
-- Safe for repeatable execution: uses CREATE DATABASE / CREATE TABLE IF NOT EXISTS without destructive drops.

CREATE DATABASE IF NOT EXISTS borrowbox
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE borrowbox;

CREATE TABLE IF NOT EXISTS roles (
  role_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  role_name VARCHAR(30) NOT NULL,
  CONSTRAINT uq_roles_name UNIQUE (role_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS users (
  user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(150) NOT NULL,
  mobile_number VARCHAR(20) NOT NULL,
  password VARCHAR(255) NOT NULL,
  profile_image VARCHAR(500) NULL,
  city VARCHAR(100) NULL,
  area VARCHAR(150) NULL,
  latitude DECIMAL(10,7) NULL,
  longitude DECIMAL(10,7) NULL,
  preferred_role VARCHAR(20) NULL,
  is_verified TINYINT(1) NOT NULL DEFAULT 0,
  account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_users_email UNIQUE (email),
  INDEX idx_user_city (city),
  INDEX idx_user_account_status (account_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_roles (
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, role_id),
  CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
  CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles(role_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS blacklisted_tokens (
  token_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  token_hash VARCHAR(128) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_blacklisted_tokens_hash UNIQUE (token_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS password_reset_tokens (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  token VARCHAR(120) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  used TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_password_reset_token UNIQUE (token),
  INDEX idx_password_reset_user (user_id),
  INDEX idx_password_reset_expiry (expires_at),
  CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS categories (
  category_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  category_name VARCHAR(80) NOT NULL,
  slug VARCHAR(80) NULL,
  description VARCHAR(255) NULL,
  icon VARCHAR(60) NOT NULL DEFAULT 'box',
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_categories_name UNIQUE (category_name),
  CONSTRAINT uq_categories_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS locations (
  location_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  city VARCHAR(100) NOT NULL,
  area VARCHAR(150) NOT NULL,
  pincode VARCHAR(20) NULL,
  latitude DECIMAL(10,7) NOT NULL,
  longitude DECIMAL(10,7) NOT NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS items (
  item_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  category_id BIGINT NOT NULL,
  location_id BIGINT NULL,
  title VARCHAR(160) NOT NULL,
  description TEXT NOT NULL,
  highlights VARCHAR(600) NULL,
  daily_rent DECIMAL(10,2) NOT NULL,
  weekly_rent DECIMAL(10,2) NULL,
  pricing_period VARCHAR(15) NOT NULL DEFAULT 'DAY',
  security_deposit DECIMAL(10,2) NULL DEFAULT 0.00,
  item_condition VARCHAR(40) NOT NULL,
  city VARCHAR(100) NOT NULL,
  area VARCHAR(150) NOT NULL,
  pickup_address VARCHAR(255) NULL,
  latitude DECIMAL(10,7) NULL,
  longitude DECIMAL(10,7) NULL,
  instant_booking TINYINT(1) NOT NULL DEFAULT 0,
  approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  INDEX idx_items_owner (owner_id),
  INDEX idx_items_category_status (category_id, status, approval_status),
  INDEX idx_items_city_area (city, area),
  INDEX idx_items_created (created_at),
  CONSTRAINT fk_items_owner FOREIGN KEY (owner_id) REFERENCES users(user_id),
  CONSTRAINT fk_items_category FOREIGN KEY (category_id) REFERENCES categories(category_id),
  CONSTRAINT fk_items_location FOREIGN KEY (location_id) REFERENCES locations(location_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS item_images (
  image_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id BIGINT NOT NULL,
  image_url VARCHAR(500) NOT NULL,
  is_primary TINYINT(1) NOT NULL DEFAULT 0,
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_item_images_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS item_availability (
  availability_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id BIGINT NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  is_available TINYINT(1) NOT NULL DEFAULT 1,
  notes VARCHAR(255) NULL,
  CONSTRAINT fk_item_availability_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS booking_requests (
  request_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id BIGINT NOT NULL,
  owner_id BIGINT NOT NULL,
  borrower_id BIGINT NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  rental_days INT NOT NULL,
  pricing_period VARCHAR(15) NOT NULL DEFAULT 'DAY',
  unit_price DECIMAL(10,2) NOT NULL,
  rental_amount DECIMAL(10,2) NOT NULL,
  platform_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  security_deposit DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  total_amount DECIMAL(10,2) NOT NULL,
  borrower_message VARCHAR(500) NULL,
  request_status VARCHAR(25) NOT NULL DEFAULT 'PENDING',
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  INDEX idx_request_item_dates (item_id, start_date, end_date),
  INDEX idx_request_owner_status (owner_id, request_status),
  INDEX idx_request_borrower_status (borrower_id, request_status),
  CONSTRAINT fk_booking_requests_item FOREIGN KEY (item_id) REFERENCES items(item_id),
  CONSTRAINT fk_booking_requests_owner FOREIGN KEY (owner_id) REFERENCES users(user_id),
  CONSTRAINT fk_booking_requests_borrower FOREIGN KEY (borrower_id) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS bookings (
  booking_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  request_id BIGINT NULL,
  item_id BIGINT NOT NULL,
  owner_id BIGINT NOT NULL,
  borrower_id BIGINT NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  rental_days INT NOT NULL,
  pricing_period VARCHAR(15) NOT NULL DEFAULT 'DAY',
  unit_price DECIMAL(10,2) NOT NULL,
  daily_rent DECIMAL(10,2) NOT NULL,
  rental_amount DECIMAL(10,2) NOT NULL,
  platform_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  security_deposit DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  total_rent DECIMAL(10,2) NOT NULL,
  total_amount DECIMAL(10,2) NOT NULL,
  borrower_message VARCHAR(500) NULL,
  booking_status VARCHAR(25) NOT NULL DEFAULT 'PENDING',
  pickup_code VARCHAR(20) NULL,
  proposed_return_date DATE NULL,
  proposed_return_time VARCHAR(20) NULL,
  proposed_return_location VARCHAR(300) NULL,
  return_requested_at DATETIME(6) NULL,
  requested_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  INDEX idx_booking_item_status_dates (item_id, booking_status, start_date, end_date),
  INDEX idx_booking_borrower_status (borrower_id, booking_status, requested_at),
  INDEX idx_booking_owner_status (owner_id, booking_status, requested_at),
  CONSTRAINT fk_bookings_item FOREIGN KEY (item_id) REFERENCES items(item_id),
  CONSTRAINT fk_bookings_owner FOREIGN KEY (owner_id) REFERENCES users(user_id),
  CONSTRAINT fk_bookings_borrower FOREIGN KEY (borrower_id) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS booking_status_history (
  history_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  from_status VARCHAR(25) NULL,
  to_status VARCHAR(25) NOT NULL,
  changed_by BIGINT NULL,
  notes VARCHAR(500) NULL,
  changed_at DATETIME(6) NOT NULL,
  INDEX idx_booking_history_booking (booking_id, changed_at),
  INDEX idx_booking_history_changed_by (changed_by),
  CONSTRAINT fk_booking_history_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE,
  CONSTRAINT fk_booking_history_user FOREIGN KEY (changed_by) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pickup_condition_reports (
  report_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  recorded_by BIGINT NOT NULL,
  condition_notes VARCHAR(1000) NOT NULL,
  photo_urls VARCHAR(1500) NULL,
  handover_verified TINYINT(1) NOT NULL DEFAULT 0,
  pickup_date DATE NULL,
  pickup_time VARCHAR(20) NULL,
  meeting_location VARCHAR(300) NULL,
  owner_confirmed TINYINT(1) NOT NULL DEFAULT 0,
  owner_confirmed_at DATETIME(6) NULL,
  borrower_confirmed TINYINT(1) NOT NULL DEFAULT 0,
  borrower_confirmed_at DATETIME(6) NULL,
  recorded_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_pickup_report_booking UNIQUE (booking_id),
  INDEX idx_pickup_report_recorded_by (recorded_by),
  CONSTRAINT fk_pickup_report_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE,
  CONSTRAINT fk_pickup_report_user FOREIGN KEY (recorded_by) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS return_condition_reports (
  report_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  verified_by BIGINT NOT NULL,
  condition_notes VARCHAR(1000) NOT NULL,
  item_condition VARCHAR(40) NULL,
  return_date DATE NULL,
  return_time VARCHAR(20) NULL,
  return_location VARCHAR(300) NULL,
  damage_found TINYINT(1) NOT NULL DEFAULT 0,
  deduction_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  photo_urls VARCHAR(1500) NULL,
  owner_confirmed TINYINT(1) NOT NULL DEFAULT 0,
  owner_confirmed_at DATETIME(6) NULL,
  borrower_confirmed TINYINT(1) NOT NULL DEFAULT 0,
  borrower_confirmed_at DATETIME(6) NULL,
  verified_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_return_report_booking UNIQUE (booking_id),
  CONSTRAINT fk_return_report_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE,
  CONSTRAINT fk_return_report_user FOREIGN KEY (verified_by) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payment_transactions (
  transaction_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  payer_id BIGINT NOT NULL,
  payee_id BIGINT NOT NULL,
  rental_amount DECIMAL(10,2) NOT NULL,
  platform_fee DECIMAL(10,2) NOT NULL,
  security_deposit DECIMAL(10,2) NOT NULL,
  total_amount DECIMAL(10,2) NOT NULL,
  payment_method VARCHAR(50) NOT NULL DEFAULT 'MANUAL',
  payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
  transaction_reference VARCHAR(80) NOT NULL,
  is_simulated TINYINT(1) NOT NULL DEFAULT 0,
  notes VARCHAR(500) NULL,
  amount_reported DECIMAL(10,2) NULL,
  exchange_date DATE NULL,
  exchange_time VARCHAR(20) NULL,
  exchange_location VARCHAR(300) NULL,
  exchange_type VARCHAR(60) NULL,
  reported_by BIGINT NULL,
  reported_at DATETIME(6) NULL,
  confirmed_amount DECIMAL(10,2) NULL,
  owner_acknowledgement_notes VARCHAR(500) NULL,
  acknowledged_by BIGINT NULL,
  acknowledged_at DATETIME(6) NULL,
  transaction_date DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_payment_tx_reference UNIQUE (transaction_reference),
  INDEX idx_payment_booking (booking_id),
  INDEX idx_payment_payer (payer_id),
  INDEX idx_payment_payee (payee_id),
  INDEX idx_payment_status (payment_status),
  CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE,
  CONSTRAINT fk_payment_payer FOREIGN KEY (payer_id) REFERENCES users(user_id),
  CONSTRAINT fk_payment_payee FOREIGN KEY (payee_id) REFERENCES users(user_id),
  CONSTRAINT fk_payment_reported_by FOREIGN KEY (reported_by) REFERENCES users(user_id),
  CONSTRAINT fk_payment_acknowledged_by FOREIGN KEY (acknowledged_by) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS deposit_transactions (
  deposit_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  borrower_id BIGINT NOT NULL,
  owner_id BIGINT NOT NULL,
  deposit_amount DECIMAL(10,2) NOT NULL,
  deducted_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  refunded_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  refund_status VARCHAR(30) NOT NULL DEFAULT 'HELD',
  reason VARCHAR(500) NULL,
  transaction_reference VARCHAR(80) NOT NULL,
  processed_at DATETIME(6) NULL,
  proposed_refund_amount DECIMAL(10,2) NULL,
  proposed_deduction_amount DECIMAL(10,2) NULL,
  settlement_date DATE NULL,
  settlement_time VARCHAR(20) NULL,
  settlement_location VARCHAR(300) NULL,
  owner_confirmed TINYINT(1) NOT NULL DEFAULT 0,
  owner_confirmed_at DATETIME(6) NULL,
  borrower_confirmed TINYINT(1) NOT NULL DEFAULT 0,
  borrower_confirmed_at DATETIME(6) NULL,
  is_disputed TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_deposit_tx_reference UNIQUE (transaction_reference),
  INDEX idx_deposit_booking (booking_id),
  INDEX idx_deposit_borrower (borrower_id),
  INDEX idx_deposit_owner (owner_id),
  INDEX idx_deposit_status (refund_status),
  CONSTRAINT fk_deposit_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE,
  CONSTRAINT fk_deposit_borrower FOREIGN KEY (borrower_id) REFERENCES users(user_id),
  CONSTRAINT fk_deposit_owner FOREIGN KEY (owner_id) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS favorites (
  favorite_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  item_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_favorites_user_item UNIQUE (user_id, item_id),
  INDEX idx_favorites_user (user_id),
  INDEX idx_favorites_item (item_id),
  CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
  CONSTRAINT fk_favorites_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS conversations (
  conversation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id BIGINT NOT NULL,
  booking_id BIGINT NULL,
  owner_id BIGINT NOT NULL,
  borrower_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  INDEX idx_conversation_item (item_id),
  INDEX idx_conversation_owner_borrower (owner_id, borrower_id),
  INDEX idx_conversation_booking (booking_id),
  CONSTRAINT fk_conversation_item FOREIGN KEY (item_id) REFERENCES items(item_id),
  CONSTRAINT fk_conversation_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id),
  CONSTRAINT fk_conversation_owner FOREIGN KEY (owner_id) REFERENCES users(user_id),
  CONSTRAINT fk_conversation_borrower FOREIGN KEY (borrower_id) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS messages (
  message_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id BIGINT NOT NULL,
  sender_id BIGINT NOT NULL,
  content VARCHAR(2000) NOT NULL,
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  INDEX idx_messages_conversation_created (conversation_id, created_at),
  INDEX idx_messages_sender (sender_id),
  CONSTRAINT fk_messages_conversation FOREIGN KEY (conversation_id) REFERENCES conversations(conversation_id) ON DELETE CASCADE,
  CONSTRAINT fk_messages_sender FOREIGN KEY (sender_id) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notifications (
  notification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(160) NOT NULL,
  message VARCHAR(500) NOT NULL,
  notification_type VARCHAR(40) NOT NULL,
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  reference_id BIGINT NULL,
  created_at DATETIME(6) NOT NULL,
  INDEX idx_notifications_user_read_created (user_id, is_read, created_at),
  INDEX idx_notifications_reference (reference_id),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reviews (
  review_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  reviewer_id BIGINT NOT NULL,
  reviewed_user_id BIGINT NOT NULL,
  item_id BIGINT NULL,
  rating INT NOT NULL,
  comment VARCHAR(1000) NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_reviews_booking_reviewer UNIQUE (booking_id, reviewer_id),
  CONSTRAINT fk_reviews_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id),
  CONSTRAINT fk_reviews_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(user_id),
  CONSTRAINT fk_reviews_reviewed_user FOREIGN KEY (reviewed_user_id) REFERENCES users(user_id),
  CONSTRAINT fk_reviews_item FOREIGN KEY (item_id) REFERENCES items(item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS disputes (
  dispute_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  raised_by BIGINT NOT NULL,
  reason VARCHAR(160) NOT NULL,
  description TEXT NOT NULL,
  evidence_image VARCHAR(500) NULL,
  dispute_status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
  admin_remarks VARCHAR(1000) NULL,
  resolution_notes VARCHAR(1000) NULL,
  refund_adjustment DECIMAL(10,2) NULL DEFAULT 0.00,
  resolved_by BIGINT NULL,
  created_at DATETIME(6) NOT NULL,
  resolved_at DATETIME(6) NULL,
  INDEX idx_dispute_booking (booking_id),
  INDEX idx_dispute_status (dispute_status),
  INDEX idx_dispute_raised_by (raised_by),
  CONSTRAINT fk_disputes_booking FOREIGN KEY (booking_id) REFERENCES bookings(booking_id),
  CONSTRAINT fk_disputes_raised_by FOREIGN KEY (raised_by) REFERENCES users(user_id),
  CONSTRAINT fk_disputes_resolved_by FOREIGN KEY (resolved_by) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS dispute_evidence (
  evidence_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  dispute_id BIGINT NOT NULL,
  uploaded_by BIGINT NOT NULL,
  file_url VARCHAR(500) NOT NULL,
  caption VARCHAR(300) NULL,
  uploaded_at DATETIME(6) NOT NULL,
  INDEX idx_evidence_dispute (dispute_id),
  INDEX idx_evidence_uploaded_by (uploaded_by),
  CONSTRAINT fk_evidence_dispute FOREIGN KEY (dispute_id) REFERENCES disputes(dispute_id) ON DELETE CASCADE,
  CONSTRAINT fk_evidence_user FOREIGN KEY (uploaded_by) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS audit_logs (
  log_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  actor_id BIGINT NULL,
  actor_email VARCHAR(150) NULL,
  action VARCHAR(100) NOT NULL,
  target_type VARCHAR(60) NOT NULL,
  target_id BIGINT NULL,
  details VARCHAR(1000) NULL,
  ip_address VARCHAR(60) NULL,
  created_at DATETIME(6) NOT NULL,
  INDEX idx_audit_actor (actor_id),
  INDEX idx_audit_action (action),
  INDEX idx_audit_target (target_type, target_id),
  INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
