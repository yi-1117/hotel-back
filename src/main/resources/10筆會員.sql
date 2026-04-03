INSERT INTO member
(password, email, status, created_at, updated_at, is_verified)
VALUES
('123456', 'user01@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user02@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user03@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user04@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user05@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user06@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user07@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user08@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user09@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0),
('123456', 'user10@test.com', 'ACTIVE', GETDATE(), GETDATE(), 0);

-- =========================
-- 4️⃣ 建立 member_details
-- （member_id = 1~10）
-- =========================
INSERT INTO member_details
(member_id, full_name, gender, date_of_birth, phone_number, address,
 join_date, updated_at, nationality, preferred_language,
 newsletter_subscription, social_media_account, profile_picture)
VALUES
(1, '王小明', '男', '1995-01-01', '0911111111', '台北市', GETDATE(), NULL, '台灣', 'zh-TW', 1, 'LINE_001', '/img/1.jpg'),
(2, '李小華', '女', '1996-02-02', '0922222222', '新北市', GETDATE(), NULL, '台灣', 'zh-TW', 0, 'LINE_002', '/img/2.jpg'),
(3, '陳志強', '男', '1994-03-03', '0933333333', '桃園市', GETDATE(), NULL, '台灣', 'zh-TW', 1, 'LINE_003', '/img/3.jpg'),
(4, '林怡君', '女', '1997-04-04', '0944444444', '台中市', GETDATE(), NULL, '台灣', 'zh-TW', 0, 'LINE_004', '/img/4.jpg'),
(5, '黃建宏', '男', '1993-05-05', '0955555555', '台南市', GETDATE(), NULL, '台灣', 'zh-TW', 1, 'LINE_005', '/img/5.jpg'),
(6, '張雅婷', '女', '1998-06-06', '0966666666', '高雄市', GETDATE(), NULL, '台灣', 'zh-TW', 1, 'LINE_006', '/img/6.jpg'),
(7, '劉柏翰', '男', '1992-07-07', '0977777777', '新竹市', GETDATE(), NULL, '台灣', 'zh-TW', 0, 'LINE_007', '/img/7.jpg'),
(8, '蔡佩珊', '女', '1999-08-08', '0988888888', '苗栗縣', GETDATE(), NULL, '台灣', 'zh-TW', 1, 'LINE_008', '/img/8.jpg'),
(9, '吳俊豪', '男', '1991-09-09', '0999999999', '彰化縣', GETDATE(), NULL, '台灣', 'zh-TW', 0, 'LINE_009', '/img/9.jpg'),
(10,'鄭佳穎', '女', '2000-10-10','0900000000', '宜蘭縣', GETDATE(), NULL, '台灣', 'zh-TW', 1, 'LINE_010', '/img/10.jpg');

COMMIT;
