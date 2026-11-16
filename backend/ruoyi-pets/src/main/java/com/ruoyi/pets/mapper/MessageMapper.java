package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.Message;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface MessageMapper extends BaseMapper<Message>
{
    @Select("""
            <script>
            SELECT *
            FROM messages
            WHERE user_id = #{userId}
              <if test="type != null and type != '' and type != 'all'">
                  AND message_type = #{type}
              </if>
              <if test="cursorScore != null and cursorId != null">
                  AND (
                      UNIX_TIMESTAMP(created_at) &lt; #{cursorScore}
                      OR (
                          UNIX_TIMESTAMP(created_at) = #{cursorScore}
                          AND id &lt; #{cursorId}
                      )
                  )
              </if>
            ORDER BY created_at DESC, id DESC
            LIMIT #{limit}
            </script>
            """)
    List<Message> selectPage(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("cursorScore") Double cursorScore,
            @Param("cursorId") Long cursorId,
            @Param("limit") int limit);
}
