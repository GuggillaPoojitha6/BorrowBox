-- BorrowBox Idempotent MySQL Migration & Legacy Schema Synchronization Script
-- Safe to run multiple times without dropping tables or deleting existing records.
-- Fixes the legacy bookings.product_id vs bookings.item_id mismatch and adds tracking columns.

USE borrowbox;

DELIMITER $$

DROP PROCEDURE IF EXISTS bb_add_col_if_missing $$
CREATE PROCEDURE bb_add_col_if_missing(
    IN p_table VARCHAR(64),
    IN p_col VARCHAR(64),
    IN p_definition VARCHAR(512)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = p_table
          AND column_name = p_col
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_col, '` ', p_definition);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END $$

DROP PROCEDURE IF EXISTS bb_fix_legacy_booking_product_id $$
CREATE PROCEDURE bb_fix_legacy_booking_product_id()
BEGIN
    -- If legacy bookings.product_id exists alongside item_id, copy missing item_id values and relax NOT NULL on product_id
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'bookings'
          AND column_name = 'product_id'
    ) THEN
        IF EXISTS (
            SELECT 1 FROM information_schema.columns
            WHERE table_schema = DATABASE()
              AND table_name = 'bookings'
              AND column_name = 'item_id'
        ) THEN
            UPDATE bookings SET item_id = product_id WHERE item_id IS NULL AND product_id IS NOT NULL;
        END IF;
        ALTER TABLE bookings MODIFY COLUMN product_id BIGINT NULL;
    END IF;
END $$

DELIMITER ;

CALL bb_fix_legacy_booking_product_id();

-- bookings: Stage 7 return schedule tracking
CALL bb_add_col_if_missing('bookings', 'proposed_return_date', 'DATE NULL');
CALL bb_add_col_if_missing('bookings', 'proposed_return_time', 'VARCHAR(20) NULL');
CALL bb_add_col_if_missing('bookings', 'proposed_return_location', 'VARCHAR(300) NULL');
CALL bb_add_col_if_missing('bookings', 'return_requested_at', 'DATETIME(6) NULL');

-- payment_transactions: Stage 3 & 4 manual exchange location/date/time/reporting/acknowledgement
CALL bb_add_col_if_missing('payment_transactions', 'amount_reported', 'DECIMAL(10,2) NULL');
CALL bb_add_col_if_missing('payment_transactions', 'exchange_date', 'DATE NULL');
CALL bb_add_col_if_missing('payment_transactions', 'exchange_time', 'VARCHAR(20) NULL');
CALL bb_add_col_if_missing('payment_transactions', 'exchange_location', 'VARCHAR(300) NULL');
CALL bb_add_col_if_missing('payment_transactions', 'exchange_type', 'VARCHAR(60) NULL');
CALL bb_add_col_if_missing('payment_transactions', 'reported_by', 'BIGINT NULL');
CALL bb_add_col_if_missing('payment_transactions', 'reported_at', 'DATETIME(6) NULL');
CALL bb_add_col_if_missing('payment_transactions', 'confirmed_amount', 'DECIMAL(10,2) NULL');
CALL bb_add_col_if_missing('payment_transactions', 'owner_acknowledgement_notes', 'VARCHAR(500) NULL');
CALL bb_add_col_if_missing('payment_transactions', 'acknowledged_by', 'BIGINT NULL');
CALL bb_add_col_if_missing('payment_transactions', 'acknowledged_at', 'DATETIME(6) NULL');

-- pickup_condition_reports: Stage 6 physical handover date/time/location & confirmations
CALL bb_add_col_if_missing('pickup_condition_reports', 'pickup_date', 'DATE NULL');
CALL bb_add_col_if_missing('pickup_condition_reports', 'pickup_time', 'VARCHAR(20) NULL');
CALL bb_add_col_if_missing('pickup_condition_reports', 'meeting_location', 'VARCHAR(300) NULL');
CALL bb_add_col_if_missing('pickup_condition_reports', 'owner_confirmed', 'TINYINT(1) NOT NULL DEFAULT 0');
CALL bb_add_col_if_missing('pickup_condition_reports', 'owner_confirmed_at', 'DATETIME(6) NULL');
CALL bb_add_col_if_missing('pickup_condition_reports', 'borrower_confirmed', 'TINYINT(1) NOT NULL DEFAULT 0');
CALL bb_add_col_if_missing('pickup_condition_reports', 'borrower_confirmed_at', 'DATETIME(6) NULL');

-- return_condition_reports: Stage 8 return condition/date/time/location & confirmations
CALL bb_add_col_if_missing('return_condition_reports', 'item_condition', 'VARCHAR(40) NULL');
CALL bb_add_col_if_missing('return_condition_reports', 'return_date', 'DATE NULL');
CALL bb_add_col_if_missing('return_condition_reports', 'return_time', 'VARCHAR(20) NULL');
CALL bb_add_col_if_missing('return_condition_reports', 'return_location', 'VARCHAR(300) NULL');
CALL bb_add_col_if_missing('return_condition_reports', 'owner_confirmed', 'TINYINT(1) NOT NULL DEFAULT 0');
CALL bb_add_col_if_missing('return_condition_reports', 'owner_confirmed_at', 'DATETIME(6) NULL');
CALL bb_add_col_if_missing('return_condition_reports', 'borrower_confirmed', 'TINYINT(1) NOT NULL DEFAULT 0');
CALL bb_add_col_if_missing('return_condition_reports', 'borrower_confirmed_at', 'DATETIME(6) NULL');

-- deposit_transactions: Stage 9 deposit ledger dual-confirmation settlement
CALL bb_add_col_if_missing('deposit_transactions', 'proposed_refund_amount', 'DECIMAL(10,2) NULL');
CALL bb_add_col_if_missing('deposit_transactions', 'proposed_deduction_amount', 'DECIMAL(10,2) NULL');
CALL bb_add_col_if_missing('deposit_transactions', 'settlement_date', 'DATE NULL');
CALL bb_add_col_if_missing('deposit_transactions', 'settlement_time', 'VARCHAR(20) NULL');
CALL bb_add_col_if_missing('deposit_transactions', 'settlement_location', 'VARCHAR(300) NULL');
CALL bb_add_col_if_missing('deposit_transactions', 'owner_confirmed', 'TINYINT(1) NOT NULL DEFAULT 0');
CALL bb_add_col_if_missing('deposit_transactions', 'owner_confirmed_at', 'DATETIME(6) NULL');
CALL bb_add_col_if_missing('deposit_transactions', 'borrower_confirmed', 'TINYINT(1) NOT NULL DEFAULT 0');
CALL bb_add_col_if_missing('deposit_transactions', 'borrower_confirmed_at', 'DATETIME(6) NULL');
CALL bb_add_col_if_missing('deposit_transactions', 'is_disputed', 'TINYINT(1) NOT NULL DEFAULT 0');

DROP PROCEDURE IF EXISTS bb_add_col_if_missing;
DROP PROCEDURE IF EXISTS bb_fix_legacy_booking_product_id;
