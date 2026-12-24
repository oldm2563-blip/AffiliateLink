CREATE TABLE affiliate_clicks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    click_id VARCHAR(36) NOT NULL,
    participation_id BIGINT NOT NULL,
    visitor_ip_hash VARCHAR(64) NOT NULL,
    billable BOOLEAN NOT NULL,
    clicked_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_affiliate_clicks PRIMARY KEY (id),
    CONSTRAINT uk_affiliate_clicks_click_id UNIQUE (click_id),
    CONSTRAINT fk_affiliate_clicks_participation
        FOREIGN KEY (participation_id) REFERENCES participations (id),
    INDEX idx_click_participation_ip_time
        (participation_id, visitor_ip_hash, billable, clicked_at)
);
