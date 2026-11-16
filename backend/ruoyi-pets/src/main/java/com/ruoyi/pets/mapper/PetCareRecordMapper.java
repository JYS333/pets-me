package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.PetCareRecord;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface PetCareRecordMapper extends BaseMapper<PetCareRecord>
{
    @Select("""
            SELECT *
            FROM pet_care_records
            WHERE next_due_at IS NOT NULL
              AND next_due_at <= #{until}
            ORDER BY next_due_at, id
            """)
    List<PetCareRecord> selectDueBefore(@Param("until") LocalDate until);
}
