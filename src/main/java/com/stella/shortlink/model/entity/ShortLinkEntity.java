package com.stella.shortlink.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 短链实体，对应表 t_short_link。 */
@Data
@TableName("t_short_link")
public class ShortLinkEntity {

    @TableId(type = IdType.INPUT)
    private Long id;

    /** 短码（Base62 编码后的字符串） */
    private String code;

    private String originalUrl;

    /** 分组名，null 表示未分组 */
    private String groupName;

    private Long visitCount;

    /** 1-正常 0-禁用 */
    private Integer status;

    /** 过期时间，null 表示永久 */
    private LocalDateTime expireTime;

    private LocalDateTime createTime;
}
