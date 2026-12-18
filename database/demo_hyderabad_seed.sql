-- BorrowBox Optional Category & Hyderabad Demo Reference SQL
-- IMPORTANT:
-- 1. Do NOT run blindly on production databases.
-- 2. For full demo users (BCrypt passwords) and product image uploads via FileStorageService,
--    prefer running: .\database\seed_demo_data.ps1 while the backend is running.
-- 3. This file documents the prioritized categories (Furniture at lowest priority)
--    without modifying backend Java entities or DataSeeder.java.

USE borrowbox;

-- Ensure prioritized categories exist without duplicating names
INSERT INTO categories (category_name, description, icon, active)
SELECT 'Tools & Equipment', 'Cordless drills, power tool kits, ladders, and DIY hardware', 'wrench', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'tools & equipment');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Electronics & Gadgets', 'Laptops, 4K monitors, projectors, and smart work gear', 'laptop', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'electronics & gadgets');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Cameras & Photography', 'DSLR cameras, mirrorless kits, tripods, and studio lighting', 'camera', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'cameras & photography');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Audio & Music', 'Bluetooth party speakers, condenser microphones, and audio mixers', 'music', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'audio & music');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Sports & Fitness', 'Adjustable dumbbells, cycles, treadmills, and home gym sets', 'dumbbell', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'sports & fitness');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Outdoor & Travel', 'Camping tents, trekking backpacks, and travel gear', 'tent', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'outdoor & travel');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Party & Event Equipment', 'Event LED par lights, projectors, PA systems, and canopies', 'party-popper', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'party & event equipment');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Study & Office', 'Laser printers, ergonomic chairs, whiteboards, and study desks', 'book-open', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'study & office');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Baby & Kids', 'Foldable travel strollers, baby carriers, and kids activity gear', 'baby', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'baby & kids');

INSERT INTO categories (category_name, description, icon, active)
SELECT 'Furniture & Home', 'Sofas, dining tables, and home furnishings', 'armchair', TRUE
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'furniture & home');
