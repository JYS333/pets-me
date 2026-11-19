package com.ruoyi.pets.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 帖子与宠物的关联关系（一个帖子最多关联 3 只宠物）。
 *
 * <p>主键是 (post_id, pet_id) 联合主键，因此不使用 MyBatis-Plus 的单主键写法：
 * 只做插入与按帖子删除，读取统一走 CommunityQueryMapper 的联表查询。</p>
 */
@Data
@TableName("post_pets")
public class PostPet implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long postId;
    private Long petId;
    /** 关联时宠物一级分类的快照，供 Feed 按分类筛选 */
    private String categoryL1Id;
    /** 展示顺序，0 为首个关联宠物 */
    private Integer sortOrder;
    private Long createdBy;
    private Long updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
