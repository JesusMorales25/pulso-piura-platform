CREATE INDEX idx_venues_published_district_catalog ON app.venues
    (app.canonical_piura_district(district_code), name, id)
    WHERE status = 'PUBLISHED';
