-- 2026-12-23: listings #184 and #185 (Commercial · Office · Ansal Corporate Park, Noida)
-- were posted today as "Sale" because the portal form had the Rent option disabled.
-- Their prices (₹2.5 L and ₹1.2 L) are monthly rents. Move them to Rent/Lease so they
-- show on /rent/properties. Guarded so it only touches the intended rows.
UPDATE property_listings
SET transaction_type = 'Rent/Lease',
    updated_at = NOW()
WHERE id IN (184, 185)
  AND transaction_type = 'Sale'
  AND sub_type = 'Office'
  AND project_name = 'Ansal Corporate Park';
