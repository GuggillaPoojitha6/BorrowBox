-- BorrowBox Optional Category & Hyderabad Demo Reference SQL
-- Safe repeatable SQL aligned with the synchronized JPA `categories` table.
-- For full demo accounts + Hyderabad listings with images via API, run: .\database\seed_demo_data.ps1

USE borrowbox;

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Tools & Equipment', 'tools-equipment', 'Cordless drills, power tool kits, ladders, and DIY hardware', 'wrench', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'tools & equipment');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Electronics & Gadgets', 'electronics-gadgets', 'Laptops, 4K monitors, projectors, and smart work gear', 'laptop', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'electronics & gadgets');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Cameras & Photography', 'cameras-photography', 'DSLR cameras, mirrorless kits, tripods, and studio lighting', 'camera', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'cameras & photography');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Audio & Music', 'audio-music', 'Bluetooth party speakers, condenser microphones, and audio mixers', 'music', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'audio & music');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Sports & Fitness', 'sports-fitness', 'Adjustable dumbbells, cycles, treadmills, and home gym sets', 'dumbbell', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'sports & fitness');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Outdoor & Travel', 'outdoor-travel', 'Camping tents, trekking backpacks, and travel gear', 'tent', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'outdoor & travel');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Party & Event Equipment', 'party-event-equipment', 'Event LED par lights, projectors, PA systems, and canopies', 'party-popper', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'party & event equipment');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Study & Office', 'study-office', 'Laser printers, ergonomic chairs, whiteboards, and study desks', 'book-open', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'study & office');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Baby & Kids', 'baby-kids', 'Foldable travel strollers, baby carriers, and kids activity gear', 'baby', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'baby & kids');

INSERT INTO categories (category_name, slug, description, icon, is_active, created_at)
SELECT 'Furniture & Home', 'furniture-home', 'Sofas, dining tables, and home furnishings', 'armchair', 1, NOW(6)
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE LOWER(category_name) = 'furniture & home');
