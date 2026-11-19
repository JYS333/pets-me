package com.ruoyi.pets.domain.query;

import lombok.Data;

/**
 * 帖子关联宠物的一行聚合结果（post_pets × pets × pm_pet_category）。
 */
@Data
public class PostPetRow
{
    private Long postId;
    private Long petId;
    private String petName;
    private String petCategoryId;
    private String petCategoryName;
    private String petCategoryL1Id;
    private String petCategoryL1Name;
    private String petAvatarUrl;
    private Integer sortOrder;
}
