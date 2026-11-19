package com.ruoyi.pets.domain.query;

import lombok.Data;

/**
 * 榜单结算聚合行：周期内获赞数 + 展示快照字段。
 */
@Data
public class PetRankRow
{
    private Long petId;
    private Long ownerId;
    private String nameSnapshot;
    private String categoryId;
    private String categoryNameSnapshot;
    private String categoryL1Id;
    private String categoryL1Name;
    private String photoUrl;
    private Integer likeCount;
}
