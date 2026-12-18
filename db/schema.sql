CREATE TABLE IF NOT EXISTS users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(100),
    "emailId" VARCHAR(100) UNIQUE,
    password VARCHAR(255),
    "userType" VARCHAR(50),
    "serviceOfInterest" VARCHAR(50),
    "isAdmin" BOOLEAN DEFAULT FALSE,
    "emailVerified" BOOLEAN DEFAULT FALSE,
    "verificationCodeHash" VARCHAR(255),
    "verificationExpiresAt" TIMESTAMP,
    "verificationSentAt" TIMESTAMP,
    "verificationAttempts" INTEGER DEFAULT 0,
    "createdAt" TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pending_registrations (
    id SERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL,
    "emailId" VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    "userType" VARCHAR(50) NOT NULL,
    "serviceOfInterest" VARCHAR(50),
    "organizationName" VARCHAR(150),
    "employeeId" VARCHAR(100),
    "verificationCodeHash" VARCHAR(255) NOT NULL,
    "verificationExpiresAt" TIMESTAMP NOT NULL,
    "verificationSentAt" TIMESTAMP NOT NULL,
    "verificationAttempts" INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS password_resets (
    id SERIAL PRIMARY KEY,
    "emailId" VARCHAR(100) NOT NULL UNIQUE,
    "codeHash" VARCHAR(255) NOT NULL,
    "expiresAt" TIMESTAMP NOT NULL,
    "sentAt" TIMESTAMP NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS login_history (
    id SERIAL PRIMARY KEY,
    username VARCHAR(100),
    "emailId" VARCHAR(100) NOT NULL,
    "loginTime" TIMESTAMP NOT NULL,
    "logoutTime" TIMESTAMP
);

CREATE TABLE IF NOT EXISTS enquiries (
    id SERIAL PRIMARY KEY,
    "fullName" VARCHAR(120) NOT NULL,
    company VARCHAR(150),
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    "serviceOfInterest" VARCHAR(80) NOT NULL,
    message VARCHAR(2000),
    "submittedBy" VARCHAR(100),
    "createdAt" TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS subscription_details (
    id SERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL,
    tagline VARCHAR(80) NOT NULL,
    description VARCHAR(500) NOT NULL,
    "maxUsers" INTEGER NOT NULL,
    "durationDays" INTEGER NOT NULL,
    coverage VARCHAR(80) NOT NULL,
    services TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    "sortOrder" INTEGER NOT NULL,
    "createdAt" TIMESTAMP NOT NULL,
    "updatedAt" TIMESTAMP NOT NULL
);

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
    tenant_id VARCHAR(255) DEFAULT NULL,
    client_id VARCHAR(255) DEFAULT NULL,
    client_secret TEXT DEFAULT NULL,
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

-- Legacy table kept for migration backfill only. New code does not write here.
CREATE TABLE IF NOT EXISTS organization_details (
    id SERIAL PRIMARY KEY,
    "organizationName" VARCHAR(150) NOT NULL,
    "employeeId" VARCHAR(100) NOT NULL,
    "userId" INTEGER NOT NULL UNIQUE REFERENCES users (id)
);
