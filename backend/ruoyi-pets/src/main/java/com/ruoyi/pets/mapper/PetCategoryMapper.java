package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.PetCategory;
import java.util.List;
import org.apache.ibatis.annotations.Select;

public interface PetCategoryMapper extends BaseMapper<PetCategory>
{
    /**
     * 读取整棵分类树（含停用项），排序稳定：先一级、再同级 sort_order。
     */
    @Select("""
            SELECT id, parent_id, level, code, name, aliases, enabled, sort_order,
                   created_by, updated_by, created_at, updated_at
              FROM pm_pet_category
             ORDER BY level ASC, sort_order ASC, id ASC
            """)
    List<PetCategory> selectTree();
}
