package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.PetMbtiResult;
import com.ruoyi.pets.domain.query.PetMbtiTarget;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface PetMbtiResultMapper extends BaseMapper<PetMbtiResult>
{
    /**
     * 读取性格测试需要的宠物 v3 字段。
     */
    @Select("""
            SELECT id, admin_user_id, name, category_l1_id, category_id, category_name_snapshot,
                   visibility, status, mbti_type_code, mbti_bit_key, mbti_tested_at
              FROM pets
             WHERE id = #{petId}
            """)
    PetMbtiTarget selectTarget(@Param("petId") Long petId);

    /**
     * 加行锁读取，保证同一宠物的结果写入与投影更新串行。
     */
    @Select("""
            SELECT id, admin_user_id, name, category_l1_id, category_id, category_name_snapshot,
                   visibility, status, mbti_type_code, mbti_bit_key, mbti_tested_at
              FROM pets
             WHERE id = #{petId}
             FOR UPDATE
            """)
    PetMbtiTarget lockTarget(@Param("petId") Long petId);

    /**
     * 回写宠物最新结果投影，与结果记录同事务。
     */
    @Update("""
            UPDATE pets
               SET mbti_type_code = #{typeCode},
                   mbti_bit_key = #{bitKey},
                   mbti_tested_at = #{testedAt},
                   updated_by = #{userId}
             WHERE id = #{petId}
            """)
    int updateMbtiProjection(
            @Param("petId") Long petId,
            @Param("typeCode") String typeCode,
            @Param("bitKey") String bitKey,
            @Param("testedAt") LocalDateTime testedAt,
            @Param("userId") Long userId);
}
