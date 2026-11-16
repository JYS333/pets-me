package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.PetMilestone;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface PetMilestoneMapper extends BaseMapper<PetMilestone>
{
    @Select("""
            SELECT *
            FROM pet_milestones
            WHERE pet_id = #{petId}
              AND (
                  #{cursorScore} IS NULL
                  OR UNIX_TIMESTAMP(happened_at) < #{cursorScore}
                  OR (
                      UNIX_TIMESTAMP(happened_at) = #{cursorScore}
                      AND id < #{cursorId}
                  )
              )
            ORDER BY happened_at DESC, id DESC
            LIMIT #{limit}
            """)
    List<PetMilestone> selectPage(
            @Param("petId") Long petId,
            @Param("cursorScore") Double cursorScore,
            @Param("cursorId") Long cursorId,
            @Param("limit") int limit);
}
