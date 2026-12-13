-- Run after the application has started once and Hibernate has created the tables.
-- These are sample catalog records, not hardcoded API responses.
INSERT INTO skills (name, category) VALUES
    ('Java', 'Language'),
    ('SQL', 'Database'),
    ('Spring Boot', 'Framework')
ON CONFLICT (name) DO NOTHING;

SELECT id AS skill_id, name, category FROM skills ORDER BY id;
