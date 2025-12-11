-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    openid VARCHAR(255) UNIQUE NOT NULL,
    session_key VARCHAR(255),
    nickname VARCHAR(255),
    avatar_url VARCHAR(512),
    gender VARCHAR(10),
    city VARCHAR(100),
    province VARCHAR(100),
    country VARCHAR(100),
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

-- 支付表
CREATE TABLE IF NOT EXISTS payments (
    id BIGSERIAL PRIMARY KEY,
    order_id VARCHAR(255) UNIQUE NOT NULL,
    transaction_id VARCHAR(255),
    amount DECIMAL(10, 2),
    currency VARCHAR(10),
    status VARCHAR(50),
    description VARCHAR(512),
    user_id BIGINT,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);