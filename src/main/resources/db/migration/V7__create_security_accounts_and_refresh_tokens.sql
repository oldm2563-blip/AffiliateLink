CREATE TABLE security_users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    profile_id BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_security_users_email UNIQUE (email),
    CONSTRAINT uk_security_users_profile UNIQUE (profile_id),
    CONSTRAINT fk_security_users_profile FOREIGN KEY (profile_id) REFERENCES profile(id)
);

INSERT INTO security_users (email, password, role, profile_id)
SELECT p.email, p.password_hash, 'ADVERTISER', p.id
FROM profile p
JOIN profile_advertisers advertiser ON advertiser.id = p.id;

INSERT INTO security_users (email, password, role, profile_id)
SELECT p.email, p.password_hash, 'PUBLISHER', p.id
FROM profile p
JOIN profile_publishers publisher ON publisher.id = p.id;

INSERT INTO security_users (email, password, role, profile_id)
SELECT p.email, p.password_hash, 'ADMIN', p.id
FROM profile p
JOIN profile_admins admin ON admin.id = p.id;

CREATE TABLE security_refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    token VARCHAR(64) NOT NULL,
    user_id BIGINT NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_security_refresh_tokens_token UNIQUE (token),
    CONSTRAINT fk_security_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES security_users(id)
);
