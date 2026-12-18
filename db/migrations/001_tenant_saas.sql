-- Tenant SaaS model: organizations own subscriptions; users belong via memberships.

CREATE TABLE IF NOT EXISTS organizations (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'active',
    owner_user_id BIGINT REFERENCES users (id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS organization_users (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations (id),
    user_id BIGINT NOT NULL REFERENCES users (id),
    role VARCHAR(30) NOT NULL DEFAULT 'member',
    status VARCHAR(20) NOT NULL DEFAULT 'active',
    employee_id VARCHAR(100),
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (organization_id, user_id)
);

CREATE TABLE IF NOT EXISTS organization_subscriptions (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations (id),
    plan_id BIGINT NOT NULL REFERENCES subscription_details (id),
    status VARCHAR(20) NOT NULL DEFAULT 'active',
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP,
    seats_assigned INTEGER NOT NULL,
    seats_used INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS organization_invites (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations (id),
    email VARCHAR(150) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'member',
    token_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    invited_by_user_id BIGINT REFERENCES users (id),
    status VARCHAR(20) NOT NULL DEFAULT 'pending',
    sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS projects (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations (id),
    name VARCHAR(150) NOT NULL,
    description TEXT,
    created_by_user_id BIGINT REFERENCES users (id),
    status VARCHAR(20) NOT NULL DEFAULT 'active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS project_members (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL REFERENCES projects (id),
    user_id BIGINT NOT NULL REFERENCES users (id),
    role VARCHAR(30) NOT NULL DEFAULT 'member',
    status VARCHAR(20) NOT NULL DEFAULT 'active',
    UNIQUE (project_id, user_id)
);

CREATE TABLE IF NOT EXISTS dashboard_access (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations (id),
    project_id BIGINT NOT NULL REFERENCES projects (id),
    user_id BIGINT NOT NULL REFERENCES users (id),
    permission VARCHAR(30) NOT NULL DEFAULT 'view',
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (project_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_org_users_user ON organization_users (user_id);
CREATE INDEX IF NOT EXISTS idx_org_users_org ON organization_users (organization_id);
CREATE INDEX IF NOT EXISTS idx_org_subs_org ON organization_subscriptions (organization_id);
CREATE INDEX IF NOT EXISTS idx_org_invites_email ON organization_invites (email);
CREATE INDEX IF NOT EXISTS idx_projects_org ON projects (organization_id);
CREATE INDEX IF NOT EXISTS idx_dashboard_user ON dashboard_access (user_id);

-- Backfill: one organization per existing user.
INSERT INTO organizations (name, status, owner_user_id, created_at)
SELECT COALESCE(od."organizationName", NULLIF(u.username, ''), u."emailId"),
       'active',
       u.id,
       COALESCE(u."createdAt", CURRENT_TIMESTAMP)
FROM users u
LEFT JOIN organization_details od ON od."userId" = u.id
WHERE NOT EXISTS (
    SELECT 1 FROM organizations o WHERE o.owner_user_id = u.id
);

INSERT INTO organization_users (organization_id, user_id, role, status, employee_id, joined_at)
SELECT o.id,
       o.owner_user_id,
       'owner',
       'active',
       od."employeeId",
       CURRENT_TIMESTAMP
FROM organizations o
LEFT JOIN organization_details od ON od."userId" = o.owner_user_id
WHERE NOT EXISTS (
    SELECT 1
    FROM organization_users ou
    WHERE ou.organization_id = o.id AND ou.user_id = o.owner_user_id
);

INSERT INTO organization_subscriptions (
    organization_id, plan_id, status, started_at, ended_at, seats_assigned, seats_used, created_at, updated_at
)
SELECT o.id,
       sd.id,
       CASE
           WHEN u."subscriptionEndAt" IS NOT NULL AND u."subscriptionEndAt" < CURRENT_TIMESTAMP THEN 'expired'
           ELSE 'active'
       END,
       COALESCE(u."subscription_createdAt", CURRENT_TIMESTAMP),
       u."subscriptionEndAt",
       COALESCE(sd."maxUsers", 1),
       1,
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM organizations o
JOIN users u ON u.id = o.owner_user_id
JOIN subscription_details sd
  ON sd.code = u.subscription_type
  OR sd.name = u."serviceOfInterest"
WHERE NOT EXISTS (
    SELECT 1 FROM organization_subscriptions os WHERE os.organization_id = o.id
)
  AND (u.subscription_type IS NOT NULL OR u."serviceOfInterest" IS NOT NULL);

-- Assign Trial when the user has an org but no subscription yet.
INSERT INTO organization_subscriptions (
    organization_id, plan_id, status, started_at, ended_at, seats_assigned, seats_used, created_at, updated_at
)
SELECT o.id,
       sd.id,
       'active',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP + (sd."durationDays" || ' days')::INTERVAL,
       COALESCE(sd."maxUsers", 1),
       1,
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM organizations o
JOIN subscription_details sd ON sd.code = 'TRIAL'
WHERE NOT EXISTS (
    SELECT 1 FROM organization_subscriptions os WHERE os.organization_id = o.id
);

-- Drop legacy user-owned subscription columns after cutover.
ALTER TABLE users DROP COLUMN IF EXISTS subscription_type;
ALTER TABLE users DROP COLUMN IF EXISTS "subscription_createdAt";
ALTER TABLE users DROP COLUMN IF EXISTS "subscription_updatedAt";
ALTER TABLE users DROP COLUMN IF EXISTS "subscriptionEndAt";
