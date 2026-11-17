package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.MbtiQuestion;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface MbtiQuestionMapper extends BaseMapper<MbtiQuestion>
{
    /**
     * 当前生效题库版本。
     *
     * <p>题库升级时整体提升 version，因此取该物种下最大的版本号；版本号请保持
     * 可比较的写法（v1、v2…v9），不要出现 v10 与 v9 混排。</p>
     */
    @Select("""
            SELECT version
              FROM mbti_questions
             WHERE species = #{species}
               AND enabled = 1
             ORDER BY version DESC
             LIMIT 1
            """)
    String selectActiveVersion(@Param("species") String species);
}
