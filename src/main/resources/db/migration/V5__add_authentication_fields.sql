
ALTER TABLE profile
    ADD COLUMN password_hash VARCHAR(255) NOT NULL;

CREATE TABLE profile_admins (
                                id BIGINT NOT NULL,
                                PRIMARY KEY (id),
                                CONSTRAINT fk_admin_profile
                                FOREIGN KEY (id) REFERENCES profile(id)
);
