-- Migration: Create WebUsers and SubathonConfig tables

-- 1. WebUsers table for basic dashboard authorization
CREATE TABLE IF NOT EXISTS "Angelbot"."WebUsers" (
    "UserID" SERIAL PRIMARY KEY,
    "Username" TEXT NOT NULL UNIQUE,
    "PasswordHash" TEXT NOT NULL,
    "Role" TEXT DEFAULT 'viewer',
    "CreatedOn" TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. SubathonConfig table for persistent timer and settings
CREATE TABLE IF NOT EXISTS "Angelbot"."SubathonConfig" (
    "ConfigID" SERIAL PRIMARY KEY,
    "StartTime" TIMESTAMP,
    "IsActive" BOOLEAN DEFAULT FALSE,
    "SubathonName" TEXT DEFAULT 'Subathon 2026',
    "LastUpdated" TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert a default Subathon config if none exists
INSERT INTO "Angelbot"."SubathonConfig" ("SubathonName", "IsActive")
SELECT 'Default Subathon', FALSE
WHERE NOT EXISTS (SELECT 1 FROM "Angelbot"."SubathonConfig");
