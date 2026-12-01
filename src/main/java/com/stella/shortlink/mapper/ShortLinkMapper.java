package com.stella.shortlink.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.stella.shortlink.model.dto.GroupSummary;
import com.stella.shortlink.model.entity.ShortLinkEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 短链 Mapper。
 *
 * <p>继承 {@link BaseMapper} 就自动拥有了 insert / selectById / updateById 等基础方法，
 * 只有非标准 SQL 才需要自己写。
 */
@Mapper
public interface ShortLinkMapper extends BaseMapper<ShortLinkEntity> {

    /**
     * 原子累加访问数。<b>不能写成「先查出来再 +1 写回去」</b>——并发下会丢更新。
     */
    @Update("UPDATE t_short_link SET visit_count = visit_count + #{delta} WHERE code = #{code}")
    int increaseVisitCount(@Param("code") String code, @Param("delta") long delta);

    /**
     * 批量插入。
     *
     * <p>为什么不用 for 循环调 {@code insert}？那样是 100 次网络往返；
     * 拼成一条 {@code INSERT ... VALUES (...),(...) } 只要 1 次。
     * 代价是单条 SQL 体积变大，所以接口层限制了单次最多 100 条。
     */
    @Insert("""
            <script>
            INSERT INTO t_short_link
                (id, code, original_url, group_name, visit_count, status, expire_time, create_time)
            VALUES
            <foreach collection="list" item="item" separator=",">
                (#{item.id}, #{item.code}, #{item.originalUrl}, #{item.groupName},
                 #{item.visitCount}, #{item.status}, #{item.expireTime}, #{item.createTime})
            </foreach>
            </script>
            """)
    int insertBatch(@Param("list") List<ShortLinkEntity> list);

    /**
     * 按分组聚合：每组多少条、总共被访问多少次。
     *
     * <p>一条 SQL 拿全部分组，避免「先查组名再逐个 count」的 N+1 查询。
     */
    @Select("""
            SELECT group_name, COUNT(*) AS link_count, COALESCE(SUM(visit_count), 0) AS total_visits
            FROM t_short_link
            GROUP BY group_name
            ORDER BY link_count DESC
            """)
    List<GroupSummary> selectGroupSummaries();

    /**
     * 分组内全部短码（只取 code 一列，用于把内存里未落库的访问增量算进去）。
     */
    @Select("SELECT code FROM t_short_link WHERE group_name = #{group}")
    List<String> selectCodesByGroup(@Param("group") String group);

    /**
     * 分组内访问量 Top N。
     */
    @Select("""
            SELECT id, code, original_url, group_name, visit_count, status, expire_time, create_time
            FROM t_short_link
            WHERE group_name = #{group}
            ORDER BY visit_count DESC, id DESC
            LIMIT #{limit}
            """)
    List<ShortLinkEntity> selectTopByGroup(@Param("group") String group, @Param("limit") int limit);
}
