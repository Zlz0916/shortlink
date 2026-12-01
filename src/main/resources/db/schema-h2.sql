-- H2 开发环境建表（MODE=MySQL，语法与 MySQL 基本一致）
DROP TABLE IF EXISTS t_short_link;
CREATE TABLE t_short_link (
    id           BIGINT        NOT NULL,
    code         VARCHAR(10)   NOT NULL,
    original_url VARCHAR(2048) NOT NULL,
    group_name   VARCHAR(64)   NULL,
    visit_count  BIGINT        NOT NULL DEFAULT 0,
    status       TINYINT       NOT NULL DEFAULT 1,
    expire_time  TIMESTAMP     NULL,
    create_time  TIMESTAMP     NOT NULL,
    PRIMARY KEY (id)
);
CREATE UNIQUE INDEX uk_code ON t_short_link (code);
-- H2 不支持 MySQL 的「前缀索引」写法 original_url(191)，这里建普通索引
CREATE INDEX idx_original_url ON t_short_link (original_url);
CREATE INDEX idx_group_name ON t_short_link (group_name);
