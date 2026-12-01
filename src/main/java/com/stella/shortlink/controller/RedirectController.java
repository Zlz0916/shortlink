package com.stella.shortlink.controller;

import com.stella.shortlink.common.BusinessException;
import com.stella.shortlink.service.ShortLinkService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.net.URI;
import java.util.Map;

/** 跳转接口：GET /{code} → 302 到原始长链接。 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class RedirectController {

    private final ShortLinkService shortLinkService;

    @GetMapping("/{code:[0-9a-zA-Z]{1,10}}")
    public ResponseEntity<?> redirect(@PathVariable String code) {
        try {
            String target = shortLinkService.resolve(code);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .cacheControl(CacheControl.noStore())
                    .location(URI.create(target))
                    .build();
        } catch (BusinessException e) {
            // 跳转场景不能返回 JSON 包裹的成功体，要回真正的 404/410
            log.debug("短码跳转失败 code={} reason={}", code, e.getMessage());
            return ResponseEntity.status(e.getErrorCode().getHttpStatus())
                    .body(Map.of(
                            "code", e.getErrorCode().getCode(),
                            "message", e.getMessage(),
                            "shortCode", code));
        }
    }
}
