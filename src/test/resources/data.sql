-- 初始化测试数据
INSERT INTO users (id, openid, session_key, nickname, avatar_url, gender, city, province, country, created_at, updated_at) VALUES
(1, 'test_openid_1', 'test_session_key_1', 'Test User 1', 'http://example.com/avatar1.jpg', 'male', 'Test City 1', 'Test Province 1', 'Test Country 1', NOW(), NOW()),
(2, 'test_openid_2', 'test_session_key_2', 'Test User 2', 'http://example.com/avatar2.jpg', 'female', 'Test City 2', 'Test Province 2', 'Test Country 2', NOW(), NOW());

INSERT INTO payments (id, order_id, transaction_id, amount, currency, status, description, user_id, created_at, updated_at) VALUES
(1, 'test_order_1', 'test_transaction_1', 100.00, 'CNY', 'SUCCESS', 'Test Payment 1', 1, NOW(), NOW()),
(2, 'test_order_2', 'test_transaction_2', 200.00, 'CNY', 'PENDING', 'Test Payment 2', 2, NOW(), NOW());