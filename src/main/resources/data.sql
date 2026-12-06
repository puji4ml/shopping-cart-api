-- Sample products so the API can be tried right away. INSERT IGNORE skips rows that already exist,
-- so restarting the app does not duplicate them or overwrite changes made through the API.
INSERT IGNORE INTO product (id, name, brand, price, inventory, description, created_at, updated_at, version) VALUES
  (1, 'Cordless Drill',   'Bosch',  129.99, 25, '18V cordless drill with two batteries',     NOW(6), NOW(6), 0),
  (2, 'Safety Helmet',    '3M',      24.50, 100, 'Hard hat with adjustable ratchet',         NOW(6), NOW(6), 0),
  (3, 'Work Gloves',      'Ansell',   9.99, 200, 'Cut-resistant gloves, size L',             NOW(6), NOW(6), 0),
  (4, 'Laser Level',      'DeWalt', 199.00, 10, 'Self-levelling cross-line laser',           NOW(6), NOW(6), 0),
  (5, 'Measuring Tape',   'Stanley', 14.75, 3, '8 m tape measure',                           NOW(6), NOW(6), 0);
