CREATE TABLE affiliate_conversions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    click_id BIGINT NOT NULL,
    advertiser_id BIGINT NOT NULL,
    order_number VARCHAR(120) NOT NULL,
    conversion_type VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_affiliate_conversions PRIMARY KEY (id),
    CONSTRAINT uk_conversion_advertiser_order UNIQUE (advertiser_id, order_number),
    CONSTRAINT fk_conversion_click FOREIGN KEY (click_id) REFERENCES affiliate_clicks (id),
    INDEX idx_conversion_click (click_id)
);
