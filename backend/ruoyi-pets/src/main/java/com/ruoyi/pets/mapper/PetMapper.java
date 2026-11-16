package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.Pet;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface PetMapper extends BaseMapper<Pet>
{
    @Select("SELECT id FROM pm_user WHERE id = #{userId} FOR UPDATE")
    Long lockUser(@Param("userId") Long userId);

    @Select("""
            SELECT *
            FROM pets
            WHERE status = 'normal'
              AND birthday IS NOT NULL
              AND DATE_FORMAT(birthday, '%m-%d') = DATE_FORMAT(#{date}, '%m-%d')
            """)
    List<Pet> selectBirthdayPets(@Param("date") LocalDate date);
}
