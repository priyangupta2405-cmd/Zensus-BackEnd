-- Wipes transactional / user data for a fresh test run.
-- Keeps subscription plans (prerequisite catalog). Re-applies seed if plans are missing.
-- Usage: psql -U postgres -d zensus -f backend/db/scripts/reset_test_data.sql

BEGIN;

TRUNCATE TABLE
    dashboard_access,
    project_members,
    projects,
    organization_invites,
    organization_subscriptions,
    organization_users,
    organizations,
    organization_details,
    login_history,
    enquiries,
    password_resets,
    pending_registrations,
    users
RESTART IDENTITY CASCADE;

COMMIT;

\ir ../subscription_details_seed.sql