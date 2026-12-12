-- 可重复使用的样例数据：应用每次启动（内存库重建）时自动初始化
INSERT INTO plan (id, activity_type, title, participant_count, duration_minutes,
                  budget_limit, location, special_requirement, status, created_at, updated_at)
VALUES
(1, '主题班会', '诚信考试主题班会', 45, 45, 200.00, '教学楼A301', '需包含案例讨论',
 'CONFIRMED', '2026-12-08 10:00:00', '2026-12-08 11:00:00'),
(2, '社团活动', '社团招新嘉年华', 200, 180, 1500.00, '学生活动中心广场', '需要舞台和音响',
 'DRAFT', '2026-12-09 14:00:00', '2026-12-09 15:30:00');

INSERT INTO plan_section (id, plan_id, section_type, content)
VALUES
(1, 1, '流程', '1. 开场导入5分钟；2. 案例讨论20分钟；3. 总结承诺20分钟。'),
(2, 1, '物资预算', '宣传海报2张40元，矿泉水45瓶90元，签到表打印10元，合计140元。'),
(3, 2, '流程', '1. 场地布置30分钟；2. 节目表演60分钟；3. 互动招新90分钟。');
