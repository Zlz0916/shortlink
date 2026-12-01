package com.stella.shortlink.util;

import com.stella.shortlink.common.BusinessException;
import com.stella.shortlink.common.ErrorCode;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * URL 校验。
 *
 * <p>为什么要自己写而不只用 {@code @URL} 校验注解？
 * Hibernate Validator 的 URL 校验比较宽松，而且我们还要做两件事：
 * <ol>
 *   <li>只允许 http / https（挡住 javascript:、file: 这类协议）</li>
 *   <li>禁止把本服务的域名再缩短一次（否则会形成跳转环）</li>
 * </ol>
 */
public final class UrlValidator {

    private static final int MAX_LENGTH = 2048;

    private UrlValidator() {
    }

    public static void validate(String originalUrl, String selfDomain) {
        if (originalUrl == null || originalUrl.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_URL, "URL 不能为空");
        }
        if (originalUrl.length() > MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_URL, "URL 长度不能超过 " + MAX_LENGTH);
        }

        URI uri;
        try {
            uri = new URI(originalUrl.trim());
        } catch (URISyntaxException e) {
            throw new BusinessException(ErrorCode.INVALID_URL, "URL 格式不合法");
        }

        String scheme = uri.getScheme();
        if (scheme == null) {
            throw new BusinessException(ErrorCode.INVALID_URL, "URL 必须以 http:// 或 https:// 开头");
        }
        scheme = scheme.toLowerCase(Locale.ROOT);
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            throw new BusinessException(ErrorCode.INVALID_URL, "只支持 http / https 协议");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_URL, "URL 缺少主机名");
        }

        // 防止「短链指向自己」造成无限跳转
        if (selfDomain != null && !selfDomain.isBlank()) {
            String selfHost = hostOf(selfDomain);
            if (selfHost != null && selfHost.equalsIgnoreCase(uri.getHost())) {
                throw new BusinessException(ErrorCode.INVALID_URL, "不能缩短本服务自己的地址");
            }
        }
    }

    private static String hostOf(String url) {
        try {
            return new URI(url).getHost();
        } catch (URISyntaxException e) {
            return null;
        }
    }
}
