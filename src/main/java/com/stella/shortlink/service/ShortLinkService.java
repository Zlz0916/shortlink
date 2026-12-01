package com.stella.shortlink.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.stella.shortlink.cache.LinkCache;
import com.stella.shortlink.common.BusinessException;
import com.stella.shortlink.common.ErrorCode;
import com.stella.shortlink.config.ShortLinkProperties;
import com.stella.shortlink.generator.RedisIdGenerator;
import com.stella.shortlink.generator.ShortCodeGenerator;
import com.stella.shortlink.mapper.ShortLinkMapper;
import com.stella.shortlink.model.dto.BatchCreateRequest;
import com.stella.shortlink.model.dto.BatchCreateResponse;
import com.stella.shortlink.model.dto.BatchItemResult;
import com.stella.shortlink.model.dto.CreateLinkResponse;
import com.stella.shortlink.model.dto.GroupLinkItem;
import com.stella.shortlink.model.dto.GroupStatsResponse;
import com.stella.shortlink.model.dto.GroupSummary;
import com.stella.shortlink.model.dto.LinkInfoResponse;
import com.stella.shortlink.model.dto.LinkStatsResponse;
import com.stella.shortlink.model.entity.ShortLinkEntity;
import com.stella.shortlink.util.UrlValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 短链核心业务。
 *
 * <p>最值得读的几个方法：
 * <ul>
 *   <li>{@link #create} —— 单条：发号 + 编码 + 落库，含唯一键冲突重试</li>
 *   <li>{@link #createBatch} —— 批量：一条 SQL 插 100 条，部分成功</li>
 *   <li>{@link #resolve} —— 查缓存 → 查库 → 回填，含防穿透与过期判断</li>
 *   <li>{@link #groupStats} —— 分组统计，一条聚合 SQL 避免 N+1</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShortLinkService {

    /** 短码冲突时的最大重试次数（正常情况几乎不会冲突） */
    private static final int MAX_GENERATE_RETRY = 3;

    /** 分组名允许的字符：中文、字母、数字、下划线、短横线 */
    private static final Pattern GROUP_PATTERN = Pattern.compile("^[\\u4e00-\\u9fa5a-zA-Z0-9_-]{1,64}$");

    private final ShortLinkMapper shortLinkMapper;
    private final RedisIdGenerator idGenerator;
    private final ShortLinkProperties properties;
    private final LinkCache linkCache;
    private final LinkVisitCounter visitCounter;

    /**
     * 生成单条短链。
     *
     * <p>先发号再插入，而不是「插入后拿自增 ID 回写」——
     * 后者需要两条 SQL，而且分库后自增 ID 会冲突。
     */
    @Transactional
    public CreateLinkResponse create(String originalUrl, Integer expireDays) {
        UrlValidator.validate(originalUrl, properties.getDomain());

        String normalized = originalUrl.trim();
        LocalDateTime expireTime = resolveExpireTime(expireDays);

        for (int attempt = 1; attempt <= MAX_GENERATE_RETRY; attempt++) {
            long id = idGenerator.nextId();
            String code = ShortCodeGenerator.generate(id);
            ShortLinkEntity entity = buildEntity(id, code, normalized, null, expireTime);
            try {
                shortLinkMapper.insert(entity);
                // 插入后顺手写缓存，避免第一次访问回源
                linkCache.put(code, entity);
                log.info("生成短链 code={} attempt={} url={}", code, attempt, normalized);
                return new CreateLinkResponse(code, properties.getDomain() + "/" + code,
                        normalized, expireTime);
            } catch (DuplicateKeyException e) {
                // 唯一索引 uk_code 冲突：极小概率，换个 ID 重试
                log.warn("短码冲突 code={}，第 {} 次重试", code, attempt);
            }
        }
        throw new BusinessException(ErrorCode.SYSTEM_ERROR, "生成短码失败，请重试");
    }

    /**
     * 批量生成短链。
     *
     * <p>三个设计取舍：
     * <ol>
     *   <li><b>先校验再批量插入</b>：单条 SQL 插入所有合法项，而不是循环 insert（100 次网络往返）。</li>
     *   <li><b>部分成功</b>：个别 URL 不合法不影响其它条，逐条返回结果和原因。</li>
     *   <li><b>不做批内去重</b>：同一批次里重复的 URL 会生成不同短码，
     *       因为统计需要区分「不同渠道的同一目标」，去重会让数据混在一起。</li>
     * </ol>
     */
    @Transactional
    public BatchCreateResponse createBatch(BatchCreateRequest request) {
        String group = normalizeGroup(request.group());
        LocalDateTime expireTime = resolveExpireTime(request.expireDays());

        List<BatchItemResult> items = new ArrayList<>();
        List<ShortLinkEntity> toInsert = new ArrayList<>();

        for (String rawUrl : request.urls()) {
            String url = rawUrl == null ? "" : rawUrl.trim();
            try {
                UrlValidator.validate(url, properties.getDomain());
                long id = idGenerator.nextId();
                String code = ShortCodeGenerator.generate(id);
                toInsert.add(buildEntity(id, code, url, group, expireTime));
                items.add(new BatchItemResult(url, code, properties.getDomain() + "/" + code, null));
            } catch (BusinessException e) {
                items.add(new BatchItemResult(url, null, null, e.getMessage()));
            }
        }

        if (!toInsert.isEmpty()) {
            shortLinkMapper.insertBatch(toInsert);
            toInsert.forEach(entity -> linkCache.put(entity.getCode(), entity));
        }

        int success = toInsert.size();
        log.info("批量生成 group={} total={} success={} failed={}",
                group, items.size(), success, items.size() - success);
        return new BatchCreateResponse(group, items.size(), success, items.size() - success, items);
    }

    /**
     * 解析短码，返回原始长链接。跳转接口直接调用它。
     */
    public String resolve(String code) {
        ShortLinkEntity entity = loadEntity(code);

        if (entity.getStatus() != null && entity.getStatus() == 0) {
            throw new BusinessException(ErrorCode.LINK_DISABLED);
        }
        if (entity.getExpireTime() != null && entity.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.LINK_EXPIRED);
        }

        visitCounter.increment(code);
        return entity.getOriginalUrl();
    }

    public LinkInfoResponse info(String code) {
        ShortLinkEntity entity = loadEntity(code);
        return toInfo(entity);
    }

    public LinkStatsResponse stats(String code) {
        ShortLinkEntity entity = loadEntity(code);
        return new LinkStatsResponse(code, totalVisit(entity));
    }

    /**
     * 查询某个分组下的全部短链。
     */
    public List<LinkInfoResponse> listByGroup(String group) {
        List<ShortLinkEntity> entities = shortLinkMapper.selectList(
                Wrappers.<ShortLinkEntity>lambdaQuery()
                        .eq(ShortLinkEntity::getGroupName, group)
                        .orderByDesc(ShortLinkEntity::getId));
        return entities.stream().map(this::toInfo).toList();
    }

    /**
     * 所有分组的汇总（含未分组，groupName 为 null）。
     */
    public List<GroupSummary> listGroups() {
        return shortLinkMapper.selectGroupSummaries();
    }

    /**
     * 分组统计报表：链接数、总访问、Top5。
     *
     * <p>注意：总访问量 = 数据库里的值 + 内存里还没落库的增量。
     * 否则刚点了几下，报表会显示 0，用户会以为统计坏了。
     */
    public GroupStatsResponse groupStats(String group, int topN) {
        GroupSummary summary = shortLinkMapper.selectGroupSummaries().stream()
                .filter(item -> Objects.equals(item.getGroupName(), group))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.GROUP_NOT_FOUND));

        List<GroupLinkItem> topLinks = shortLinkMapper.selectTopByGroup(group, topN).stream()
                .map(entity -> new GroupLinkItem(
                        entity.getCode(),
                        entity.getOriginalUrl(),
                        totalVisit(entity)))
                // 排序必须用「含内存增量」的值：否则刚点几下、还没落库的链接会排到最后
                .sorted(Comparator.comparingLong(GroupLinkItem::visitCount).reversed())
                .toList();

        // 分组总访问量也要补上内存里还没落库的增量，否则刚点几下报表还是 0
        long pending = shortLinkMapper.selectCodesByGroup(group).stream()
                .mapToLong(visitCounter::pending)
                .sum();

        long dbTotal = summary.getTotalVisits() == null ? 0L : summary.getTotalVisits();
        return new GroupStatsResponse(group,
                summary.getLinkCount() == null ? 0L : summary.getLinkCount(),
                dbTotal + pending,
                topLinks);
    }

    /**
     * 禁用短链。更新数据库后同步刷新缓存，否则缓存里还是「正常」状态。
     */
    @Transactional
    public void disable(String code) {
        ShortLinkEntity entity = loadEntity(code);
        if (entity.getStatus() != null && entity.getStatus() == 0) {
            return;
        }
        entity.setStatus(0);
        shortLinkMapper.updateById(entity);
        linkCache.put(code, entity);
    }

    private LinkInfoResponse toInfo(ShortLinkEntity entity) {
        return new LinkInfoResponse(
                entity.getCode(),
                entity.getOriginalUrl(),
                totalVisit(entity),
                entity.getStatus() == null ? 1 : entity.getStatus(),
                entity.getExpireTime(),
                entity.getCreateTime());
    }

    /**
     * 统一的「缓存 → 数据库」读取，防穿透逻辑都在这里。
     */
    private ShortLinkEntity loadEntity(String code) {
        if (code == null || code.isBlank() || code.length() > properties.getMaxCodeLength()) {
            throw new BusinessException(ErrorCode.LINK_NOT_FOUND);
        }

        Object cached = linkCache.get(code);
        if (cached == LinkCache.NULL_MARKER) {
            // 命中空值标记：这个短码确定不存在，直接拒绝，不打数据库
            throw new BusinessException(ErrorCode.LINK_NOT_FOUND);
        }
        if (cached instanceof ShortLinkEntity entity) {
            return entity;
        }

        ShortLinkEntity entity = shortLinkMapper.selectOne(
                Wrappers.<ShortLinkEntity>lambdaQuery().eq(ShortLinkEntity::getCode, code));
        if (entity == null) {
            linkCache.putNull(code);
            throw new BusinessException(ErrorCode.LINK_NOT_FOUND);
        }
        linkCache.put(code, entity);
        return entity;
    }

    private long totalVisit(ShortLinkEntity entity) {
        long dbCount = entity.getVisitCount() == null ? 0L : entity.getVisitCount();
        return dbCount + visitCounter.pending(entity.getCode());
    }

    private LocalDateTime resolveExpireTime(Integer expireDays) {
        int days = expireDays == null ? properties.getDefaultExpireDays() : expireDays;
        return days > 0 ? LocalDateTime.now().plusDays(days) : null;
    }

    private String normalizeGroup(String group) {
        if (group == null || group.isBlank()) {
            return null;
        }
        String trimmed = group.trim();
        if (!GROUP_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException(ErrorCode.GROUP_NAME_INVALID);
        }
        return trimmed;
    }

    private ShortLinkEntity buildEntity(long id, String code, String originalUrl,
                                        String groupName, LocalDateTime expireTime) {
        ShortLinkEntity entity = new ShortLinkEntity();
        entity.setId(id);
        entity.setCode(code);
        entity.setOriginalUrl(originalUrl);
        entity.setGroupName(groupName);
        entity.setVisitCount(0L);
        entity.setStatus(1);
        entity.setExpireTime(expireTime);
        entity.setCreateTime(LocalDateTime.now());
        return entity;
    }
}
