package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.PostPet;

/**
 * 帖子关联宠物数据访问。
 *
 * <p>联合主键，只做插入和按帖子清理；聚合读取在 CommunityQueryMapper#selectLinkedPets。</p>
 */
public interface PostPetMapper extends BaseMapper<PostPet>
{
}
