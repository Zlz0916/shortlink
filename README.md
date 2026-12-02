# 短链服务（ShortLink）

![build](https://github.com/Zlz0916/shortlink/actions/workflows/ci.yml/badge.svg)

一个把长链接压缩成短码、并支持 302 跳转与访问统计的后端服务。

## 技术栈

- Java 17 / Spring Boot 3.4.10
- MyBatis-Plus 3.5.7
- Redis（缓存 + 发号 + 布隆过滤器位图）
- H2（dev 零配置启动）/ MySQL 8（mysql profile）
- Maven

## 快速开始

环境要求：JDK 17、Maven 3.8+、Redis 6+（缓存与发号都依赖它）。

```bash
# 1. 启动 Redis（默认 6379）
redis-server

# 2. 启动服务（默认 8080；dev 环境使用 H2 内存库，无需手动建表）
mvn spring-boot:run

# 3. 生成一条短链
curl -X POST http://localhost:8080/api/links \
     -H "Content-Type: application/json" \
     -d '{"originalUrl":"https://example.com","expireDays":30}'
```

返回的 `shortUrl` 直接在浏览器打开即可，会 302 跳到原始链接。

切换 MySQL：执行 `src/main/resources/db/schema-mysql.sql` 建库建表，然后以 `mysql` profile 启动。

## 文档

| 文档 | 内容 |
|---|---|
| [docs/01-设计.md](docs/01-设计.md) | 需求、链路、表结构与核心设计取舍 |
| [docs/02-实现说明.md](docs/02-实现说明.md) | 关键实现与代码位置 |



## 测试

```bash
mvn test
```

覆盖短码生成的两个核心点：Base62 编解码（含边界值、非法字符）与短码唯一性
（2 万个连续 ID 无重复、长度不超过 6 位、顺序不可推测）。共 9 个用例。

## 性能

本机压测（i5-12500H / 16G，客户端与服务端同机，因此延迟偏高），
自写多线程脚本持续请求跳转接口：

| 接口 | 并发 | 时长 | 请求数 | QPS | P95 | 错误率 |
|---|---|---|---|---|---|---|
| `GET /{code}`（302 跳转） | 200 | 30s | 87,027 | 2,895 | 96 ms | 0 |

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/links` | 生成短链 |
| POST | `/api/links/batch` | 批量生成（≤100 条，一条 SQL 插入，逐条返回结果） |
| GET | `/{code}` | 302 跳转 |
| GET | `/api/links/{code}` | 查询短链信息 |
| GET | `/api/links/{code}/stats` | 访问统计 |
| DELETE | `/api/links/{code}` | 禁用短链 |
| GET | `/api/links/groups` | 所有分组汇总 |
| GET | `/api/links/groups/{group}/stats` | 分组统计（总量 + Top5） |
| GET | `/api/links/group/{group}` | 分组下全部短链 |

## 批量导入与分组统计

```bash
# 一次导入多条，按「promo-1212」分组；非法 URL 会单独返回错误，不影响其它条
curl -X POST http://localhost:8080/api/links/batch -H "Content-Type: application/json" -d @batch.json
# batch.json: {"urls":["https://a.com","https://b.com"],"group":"promo-1212","expireDays":7}

# 看分组报表
curl http://localhost:8080/api/links/groups
curl http://localhost:8080/api/links/groups/promo-1212/stats
```
