package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetRankingSnapshot;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface PetMapper extends BaseMapper<Pet>
{
    @Select("SELECT id FROM pm_user WHERE id = #{userId}")
    Long selectUserId(@Param("userId") Long userId);

    @Select("SELECT id FROM pm_user WHERE id = #{userId} FOR UPDATE")
    Long lockUser(@Param("userId") Long userId);

    /** 主管理员宠物，按 sort_order 排序。 */
    @Select("""
            SELECT *
              FROM pets
             WHERE admin_user_id = #{userId}
               AND status = 'normal'
             ORDER BY sort_order, id
            """)
    List<Pet> selectOwnedPets(@Param("userId") Long userId);

    /** 当前共同养护宠物，按加入时间倒序。 */
    @Select("""
            SELECT p.*
              FROM pets p
              JOIN pet_care_members m ON m.pet_id = p.id
             WHERE m.user_id = #{userId}
               AND p.status = 'normal'
             ORDER BY m.joined_at DESC, p.id DESC
            """)
    List<Pet> selectCarePets(@Param("userId") Long userId);

    @Select("SELECT * FROM pets WHERE id = #{petId} FOR UPDATE")
    Pet selectForUpdate(@Param("petId") Long petId);

    @Select("""
            SELECT COUNT(*)
              FROM pets
             WHERE admin_user_id = #{userId}
               AND status = 'normal'
            """)
    long countOwnedPets(@Param("userId") Long userId);

    @Select("""
            SELECT sort_order
              FROM pets
             WHERE admin_user_id = #{userId}
               AND status = 'normal'
             ORDER BY sort_order
            """)
    List<Integer> selectSortOrders(@Param("userId") Long userId);

    /** 公开主页只展示本人作为主管理员的公开宠物。 */
    @Select("""
            SELECT *
              FROM pets
             WHERE admin_user_id = #{userId}
               AND status = 'normal'
               AND visibility = 'public'
             ORDER BY sort_order, id
             LIMIT #{limit}
            """)
    List<Pet> selectPublicOwnedPets(@Param("userId") Long userId, @Param("limit") int limit);

    @Select("""
            SELECT *
              FROM pets
             WHERE status = 'normal'
               AND birthday IS NOT NULL
               AND DATE_FORMAT(birthday, '%m-%d') = DATE_FORMAT(#{date}, '%m-%d')
            """)
    List<Pet> selectBirthdayPets(@Param("date") LocalDate date);

    /** 同一分类下的其他公开宠物，用于投票详情推荐。 */
    @Select("""
            SELECT *
              FROM pets
             WHERE status = 'normal'
               AND visibility = 'public'
               AND id <> #{excludePetId}
               AND category_l1_id = #{categoryL1Id}
             ORDER BY like_count DESC, id DESC
             LIMIT #{limit}
            """)
    List<Pet> selectHotPetsOfCategory(
            @Param("categoryL1Id") String categoryL1Id,
            @Param("excludePetId") Long excludePetId,
            @Param("limit") int limit);

    @Select("""
            SELECT s.*
              FROM pet_ranking_snapshots s
              JOIN pet_ranking_periods p ON p.id = s.period_id
             WHERE p.status = 'published'
               AND p.period_type = #{periodType}
             ORDER BY p.period_start DESC, p.id DESC, s.rank_no
            """)
    List<PetRankingSnapshot> selectPublishedRanking(@Param("periodType") String periodType);
}
