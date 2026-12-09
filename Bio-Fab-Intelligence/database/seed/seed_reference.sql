-- =====================================================================
-- BioFab Intelligence - reference / roles seed (idempotent)
-- Application data (facilities, bioreactors, telemetry, ...) is seeded by the
-- Java DataSeeder when SEED_ENABLED=true. This file seeds stable reference data
-- that is safe to apply on every deploy.
-- =====================================================================

INSERT INTO roles (name, description) VALUES
    ('ROLE_ADMIN',    'Full platform administrator'),
    ('ROLE_MANAGER',  'Production manager'),
    ('ROLE_OPERATOR', 'Bioreactor operator'),
    ('ROLE_ANALYST',  'Process analyst'),
    ('ROLE_VIEWER',   'Read-only viewer')
ON CONFLICT (name) DO NOTHING;

-- Default admin account (username: admin / password: Admin@12345)
-- The BCrypt hash below corresponds to the development password; CHANGE IT in
-- any non-development environment.
INSERT INTO users (username, email, password_hash, full_name, department, enabled)
VALUES (
    'admin',
    'admin@biofab.io',
    '$2a$12$yq3bP8Q9x5r0m3Q1yQ8o4eJ9n6Xk0mW2V3c5r7u9s1a3d5f7g9h1i',
    'System Administrator',
    'IT',
    TRUE
)
ON CONFLICT (username) DO NOTHING;

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.username = 'admin' AND r.name = 'ROLE_ADMIN'
ON CONFLICT DO NOTHING;
