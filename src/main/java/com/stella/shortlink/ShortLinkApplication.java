package com.stella.shortlink;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 短链服务启动类。
 *
 * <p>三个注解各自的作用（面试常问）：
 * <ul>
 *   <li>{@code @SpringBootApplication} = 配置类 + 自动装配 + 组件扫描</li>
 *   <li>{@code @ConfigurationPropertiesScan} 扫描 {@code @ConfigurationProperties} 类，
 *       比在每个类上写 {@code @EnableConfigurationProperties} 更省事</li>
 *   <li>{@code @EnableScheduling} 打开定时任务，访问计数靠它批量落库</li>
 * </ul>
 */
@SpringBootApplication
@ConfigurationPropertiesScan("com.stella.shortlink")
@EnableScheduling
public class ShortLinkApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShortLinkApplication.class, args);
    }
}
