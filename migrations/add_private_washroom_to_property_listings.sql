-- 2026-12-23: commercial listings can say whether the unit has a private washroom.
-- NULL = not specified, 1 = yes, 0 = no (shared).
ALTER TABLE property_listings
  ADD COLUMN private_washroom TINYINT(1) NULL AFTER furnished;
