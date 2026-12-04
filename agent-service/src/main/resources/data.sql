INSERT INTO customers (id, name, phone, email, city, member_level, created_at) VALUES
(1,  '张伟', '13800001001', 'zhangwei@example.com',  '上海', 'GOLD',   DATEADD('DAY', -120, CURRENT_TIMESTAMP)),
(2,  '李娜', '13900001002', 'lina@example.com',      '北京', 'GOLD',   DATEADD('DAY', -110, CURRENT_TIMESTAMP)),
(3,  '王强', '13700001003', 'wangqiang@example.com', '深圳', 'SILVER', DATEADD('DAY', -100, CURRENT_TIMESTAMP)),
(4,  '刘洋', '13600001004', 'liuyang@example.com',   '杭州', 'SILVER', DATEADD('DAY', -95,  CURRENT_TIMESTAMP)),
(5,  '陈静', '13500001005', 'chenjing@example.com',  '成都', 'BRONZE', DATEADD('DAY', -90,  CURRENT_TIMESTAMP)),
(6,  '杨磊', '13400001006', 'yanglei@example.com',   '上海', 'BRONZE', DATEADD('DAY', -80,  CURRENT_TIMESTAMP)),
(7,  '赵敏', '13300001007', 'zhaomin@example.com',   '北京', 'GOLD',   DATEADD('DAY', -70,  CURRENT_TIMESTAMP)),
(8,  '周杰', '13200001008', 'zhoujie@example.com',   '深圳', 'SILVER', DATEADD('DAY', -60,  CURRENT_TIMESTAMP)),
(9,  '吴芳', '13100001009', 'wufang@example.com',    '杭州', 'BRONZE', DATEADD('DAY', -40,  CURRENT_TIMESTAMP)),
(10, '徐涛', '13000001010', 'xutao@example.com',     '成都', 'SILVER', DATEADD('DAY', -2,   CURRENT_TIMESTAMP)),
(11, '孙丽', '18800001011', 'sunli@example.com',     '上海', 'GOLD',   DATEADD('DAY', -6,   CURRENT_TIMESTAMP)),
(12, '马超', '18900001012', 'machao@example.com',    '北京', 'BRONZE', DATEADD('DAY', -1,   CURRENT_TIMESTAMP));

INSERT INTO products (id, name, category, price, stock) VALUES
(1,  '机械键盘',     '数码', 399.00,  80),
(2,  '无线鼠标',     '数码', 129.00,  200),
(3,  '4K显示器',     '数码', 1899.00, 30),
(4,  '降噪耳机',     '数码', 899.00,  60),
(5,  '人体工学椅',   '家居', 1299.00, 15),
(6,  '升降桌',       '家居', 1599.00, 10),
(7,  '咖啡机',       '家电', 699.00,  25),
(8,  '空气净化器',   '家电', 1199.00, 18),
(9,  '运动手环',     '数码', 249.00,  120),
(10, '保温杯',       '生活', 89.00,   300);

INSERT INTO orders (id, customer_id, status, channel, total_amount, created_at) VALUES
(1001, 1,  'COMPLETED', 'APP',          0, DATEADD('DAY', -88, CURRENT_TIMESTAMP)),
(1002, 2,  'COMPLETED', 'WEB',          0, DATEADD('DAY', -85, CURRENT_TIMESTAMP)),
(1003, 3,  'SHIPPED',   'MINI_PROGRAM', 0, DATEADD('DAY', -81, CURRENT_TIMESTAMP)),
(1004, 4,  'COMPLETED', 'APP',          0, DATEADD('DAY', -78, CURRENT_TIMESTAMP)),
(1005, 5,  'REFUNDED',  'WEB',          0, DATEADD('DAY', -75, CURRENT_TIMESTAMP)),
(1006, 6,  'CANCELLED', 'APP',          0, DATEADD('DAY', -72, CURRENT_TIMESTAMP)),
(1007, 7,  'COMPLETED', 'MINI_PROGRAM', 0, DATEADD('DAY', -68, CURRENT_TIMESTAMP)),
(1008, 8,  'SHIPPED',   'APP',          0, DATEADD('DAY', -65, CURRENT_TIMESTAMP)),
(1009, 9,  'PAID',      'WEB',          0, DATEADD('DAY', -62, CURRENT_TIMESTAMP)),
(1010, 10, 'COMPLETED', 'MINI_PROGRAM', 0, DATEADD('DAY', -58, CURRENT_TIMESTAMP)),
(1011, 11, 'COMPLETED', 'APP',          0, DATEADD('DAY', -55, CURRENT_TIMESTAMP)),
(1012, 12, 'REFUNDED',  'WEB',          0, DATEADD('DAY', -52, CURRENT_TIMESTAMP)),
(1013, 1,  'COMPLETED', 'MINI_PROGRAM', 0, DATEADD('DAY', -48, CURRENT_TIMESTAMP)),
(1014, 2,  'SHIPPED',   'APP',          0, DATEADD('DAY', -45, CURRENT_TIMESTAMP)),
(1015, 3,  'PAID',      'WEB',          0, DATEADD('DAY', -42, CURRENT_TIMESTAMP)),
(1016, 4,  'CANCELLED', 'MINI_PROGRAM', 0, DATEADD('DAY', -38, CURRENT_TIMESTAMP)),
(1017, 5,  'COMPLETED', 'APP',          0, DATEADD('DAY', -35, CURRENT_TIMESTAMP)),
(1018, 6,  'REFUNDED',  'WEB',          0, DATEADD('DAY', -32, CURRENT_TIMESTAMP)),
(1019, 7,  'COMPLETED', 'MINI_PROGRAM', 0, DATEADD('DAY', -28, CURRENT_TIMESTAMP)),
(1020, 8,  'COMPLETED', 'APP',          0, DATEADD('DAY', -25, CURRENT_TIMESTAMP)),
(1021, 9,  'SHIPPED',   'WEB',          0, DATEADD('DAY', -21, CURRENT_TIMESTAMP)),
(1022, 10, 'PAID',      'MINI_PROGRAM', 0, DATEADD('DAY', -18, CURRENT_TIMESTAMP)),
(1023, 11, 'COMPLETED', 'APP',          0, DATEADD('DAY', -14, CURRENT_TIMESTAMP)),
(1024, 12, 'REFUNDED',  'WEB',          0, DATEADD('DAY', -12, CURRENT_TIMESTAMP)),
(1025, 1,  'COMPLETED', 'APP',          0, DATEADD('DAY', -9,  CURRENT_TIMESTAMP)),
(1026, 2,  'SHIPPED',   'MINI_PROGRAM', 0, DATEADD('DAY', -7,  CURRENT_TIMESTAMP)),
(1027, 3,  'COMPLETED', 'WEB',          0, DATEADD('DAY', -5,  CURRENT_TIMESTAMP)),
(1028, 4,  'PAID',      'APP',          0, DATEADD('DAY', -4,  CURRENT_TIMESTAMP)),
(1029, 5,  'COMPLETED', 'MINI_PROGRAM', 0, DATEADD('DAY', -3,  CURRENT_TIMESTAMP)),
(1030, 6,  'COMPLETED', 'APP',          0, DATEADD('DAY', -2,  CURRENT_TIMESTAMP)),
(1031, 7,  'SHIPPED',   'WEB',          0, DATEADD('DAY', -1,  CURRENT_TIMESTAMP)),
(1032, 8,  'PAID',      'APP',          0, DATEADD('DAY', -1,  CURRENT_TIMESTAMP));

INSERT INTO order_items (id, order_id, product_id, quantity, unit_price) VALUES
(5001, 1001, 1,  1, 399.00), (5002, 1001, 9,  2, 249.00),
(5003, 1002, 2,  2, 129.00), (5004, 1002, 4,  1, 899.00),
(5005, 1003, 3,  1, 1899.00),(5006, 1003, 10, 3, 89.00),
(5007, 1004, 5,  1, 1299.00),(5008, 1004, 6,  1, 1599.00),
(5009, 1005, 7,  1, 699.00), (5010, 1005, 10, 2, 89.00),
(5011, 1006, 8,  1, 1199.00),(5012, 1006, 1,  1, 399.00),
(5013, 1007, 1,  2, 399.00), (5014, 1007, 2,  1, 129.00),
(5015, 1008, 4,  1, 899.00), (5016, 1008, 9,  1, 249.00),
(5017, 1009, 3,  1, 1899.00),(5018, 1009, 7,  1, 699.00),
(5019, 1010, 6,  1, 1599.00),(5020, 1010, 5,  1, 1299.00),
(5021, 1011, 2,  3, 129.00), (5022, 1011, 10, 2, 89.00),
(5023, 1012, 8,  1, 1199.00),(5024, 1012, 7,  1, 699.00),
(5025, 1013, 3,  2, 1899.00),(5026, 1013, 1,  1, 399.00),
(5027, 1014, 4,  1, 899.00), (5028, 1014, 9,  2, 249.00),
(5029, 1015, 5,  1, 1299.00),(5030, 1015, 6,  1, 1599.00),
(5031, 1016, 7,  2, 699.00), (5032, 1016, 10, 1, 89.00),
(5033, 1017, 1,  1, 399.00), (5034, 1017, 2,  1, 129.00),
(5035, 1018, 3,  1, 1899.00),(5036, 1018, 8,  1, 1199.00),
(5037, 1019, 6,  1, 1599.00),(5038, 1019, 10, 4, 89.00),
(5039, 1020, 5,  1, 1299.00),(5040, 1020, 4,  1, 899.00),
(5041, 1021, 9,  2, 249.00), (5042, 1021, 1,  1, 399.00),
(5043, 1022, 8,  1, 1199.00),(5044, 1022, 7,  1, 699.00),
(5045, 1023, 3,  1, 1899.00),(5046, 1023, 2,  2, 129.00),
(5047, 1024, 6,  1, 1599.00),(5048, 1024, 5,  1, 1299.00),
(5049, 1025, 1,  1, 399.00), (5050, 1025, 4,  1, 899.00),
(5051, 1026, 10, 5, 89.00),  (5052, 1026, 2,  1, 129.00),
(5053, 1027, 9,  2, 249.00), (5054, 1027, 7,  1, 699.00),
(5055, 1028, 3,  1, 1899.00),(5056, 1028, 1,  1, 399.00),
(5057, 1029, 5,  1, 1299.00),(5058, 1029, 10, 3, 89.00),
(5059, 1030, 2,  2, 129.00), (5060, 1030, 4,  1, 899.00),
(5061, 1031, 8,  1, 1199.00),(5062, 1031, 9,  1, 249.00),
(5063, 1032, 6,  1, 1599.00),(5064, 1032, 7,  1, 699.00);

UPDATE orders o
SET total_amount = (
    SELECT COALESCE(SUM(i.quantity * i.unit_price), 0)
    FROM order_items i
    WHERE i.order_id = o.id
);

INSERT INTO payments (order_id, method, amount, status, paid_at)
SELECT o.id,
       CASE MOD(o.id, 3) WHEN 0 THEN 'ALIPAY' WHEN 1 THEN 'WECHAT' ELSE 'CARD' END,
       o.total_amount,
       CASE WHEN o.status = 'REFUNDED' THEN 'REFUNDED' ELSE 'PAID' END,
       DATEADD('MINUTE', 5, o.created_at)
FROM orders o
WHERE o.status <> 'CANCELLED';
