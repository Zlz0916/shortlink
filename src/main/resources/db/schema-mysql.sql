-- MySQL 8.0 建表脚本
-- 用法：mysql -u root -p < schema-mysql.sql
CREATE DATABASE IF NOT EXISTS shortlink DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE shortlink;

DROP TABLE IF EXISTS t_short_link;
CREATE TABLE t_short_link (
    id           BIGINT        NOT NULL                COMMENT '主键（雪花发号器生成）',
    code         VARCHAR(10)   NOT NULL                COMMENT '短码，Base62 编码',
    original_url VARCHAR(2048) NOT NULL                COMMENT '原始长链接',
    group_name   VARCHAR(64)   NULL                    COMMENT '分组名，NULL 表示未分组',
    visit_count  BIGINT        NOT NULL DEFAULT 0      COMMENT '累计访问次数',
    status       TINYINT       NOT NULL DEFAULT 1      COMMENT '1-正常 0-禁用',
    expire_time  DATETIME      NULL                    COMMENT '过期时间，NULL 表示永久',
    create_time  DATETIME      NOT NULL                COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_code (code),
    KEY idx_original_url (original_url(191)),
    KEY idx_group_name (group_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短链表';
