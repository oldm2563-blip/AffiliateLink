CREATE TABLE participations (
                                id BIGINT NOT NULL AUTO_INCREMENT,
                                publisher_id BIGINT NOT NULL,
                                campaign_id BIGINT NOT NULL,
                                affiliate_code VARCHAR(36) NOT NULL,
                                created_at DATETIME(6) NOT NULL,

                                CONSTRAINT pk_participations PRIMARY KEY (id),

                                CONSTRAINT uk_participation_publisher_campaign
                                    UNIQUE (publisher_id, campaign_id),

                                CONSTRAINT uk_participation_affiliate_code
                                    UNIQUE (affiliate_code)
);