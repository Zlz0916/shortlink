package com.stella.shortlink.controller;

import com.stella.shortlink.common.Result;
import com.stella.shortlink.model.dto.BatchCreateRequest;
import com.stella.shortlink.model.dto.BatchCreateResponse;
import com.stella.shortlink.model.dto.CreateLinkRequest;
import com.stella.shortlink.model.dto.CreateLinkResponse;
import com.stella.shortlink.model.dto.GroupStatsResponse;
import com.stella.shortlink.model.dto.GroupSummary;
import com.stella.shortlink.model.dto.LinkInfoResponse;
import com.stella.shortlink.model.dto.LinkStatsResponse;
import com.stella.shortlink.service.ShortLinkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 短链管理接口（JSON）。
 *
 * <p>Controller 只做三件事：接参数、调 Service、包返回值。
 * 业务判断、异常、事务全在 Service 里——这样接口层薄，好测也好读。
 */
@RestController
@RequestMapping("/api/links")
@RequiredArgsConstructor
public class ShortLinkController {

    private final ShortLinkService shortLinkService;

    /** 生成单条短链 */
    @PostMapping
    public Result<CreateLinkResponse> create(@Valid @RequestBody CreateLinkRequest request) {
        return Result.ok(shortLinkService.create(request.originalUrl(), request.expireDays()));
    }

    /**
     * 批量生成（最多 100 条），可指定分组。
     *
     * <p>和 {@code POST /api/links} 分成两个接口而不是复用一个，
     * 是因为两者的语义不同：单条是「立即返回一个短链」，批量是「导入一批并给出逐条结果」。
     */
    @PostMapping("/batch")
    public Result<BatchCreateResponse> createBatch(@Valid @RequestBody BatchCreateRequest request) {
        return Result.ok(shortLinkService.createBatch(request));
    }

    /** 所有分组的汇总 */
    @GetMapping("/groups")
    public Result<List<GroupSummary>> groups() {
        return Result.ok(shortLinkService.listGroups());
    }

    /** 某个分组的统计报表（Top5 默认） */
    @GetMapping("/groups/{group}/stats")
    public Result<GroupStatsResponse> groupStats(
            @PathVariable String group,
            @RequestParam(defaultValue = "5") int topN) {
        return Result.ok(shortLinkService.groupStats(group, Math.min(Math.max(topN, 1), 20)));
    }

    /** 某个分组下的全部短链 */
    @GetMapping("/group/{group}")
    public Result<List<LinkInfoResponse>> listByGroup(@PathVariable String group) {
        return Result.ok(shortLinkService.listByGroup(group));
    }

    @GetMapping("/{code}")
    public Result<LinkInfoResponse> info(@PathVariable String code) {
        return Result.ok(shortLinkService.info(code));
    }

    @GetMapping("/{code}/stats")
    public Result<LinkStatsResponse> stats(@PathVariable String code) {
        return Result.ok(shortLinkService.stats(code));
    }

    @DeleteMapping("/{code}")
    public Result<Void> disable(@PathVariable String code) {
        shortLinkService.disable(code);
        return Result.ok(null);
    }
}
