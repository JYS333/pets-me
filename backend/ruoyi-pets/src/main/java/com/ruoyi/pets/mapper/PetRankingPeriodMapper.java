package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.PetRankingPeriod;

public interface PetRankingPeriodMapper extends BaseMapper<PetRankingPeriod>
{
    /**
     * 最近一个已发布批次；categoryL1Id 为空时取全站榜。
     */
    @org.apache.ibatis.annotations.Select("""
            <script>
            SELECT *
              FROM pet_ranking_periods
             WHERE status = 'published'
               AND period_type = #{periodType}
               <if test="categoryL1Id != null and categoryL1Id != ''">
                   AND category_l1_id = #{categoryL1Id}
               </if>
             ORDER BY period_start DESC, id DESC
             LIMIT 1
            </script>
            """)
    PetRankingPeriod selectLatestPublished(
            @org.apache.ibatis.annotations.Param("periodType") String periodType,
            @org.apache.ibatis.annotations.Param("categoryL1Id") String categoryL1Id);
}
