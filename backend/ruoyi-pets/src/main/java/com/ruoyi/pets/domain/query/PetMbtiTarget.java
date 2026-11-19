package com.ruoyi.pets.domain.query;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 性格测试需要读取的宠物 v3 字段快照。
 *
 * <p>现有 {@link com.ruoyi.pets.domain.entity.Pet} 仍是 v1 模型，性格测试只依赖
 * schema v3.0 的归属与分类列，这里用独立查询对象，避免提前改动宠物主流程。</p>
 */
@Data
public class PetMbtiTarget
{
    private Long id;
    private Long adminUserId;
    private String name;
    private String categoryL1Id;
    private String categoryId;
    private String categoryNameSnapshot;
    private String visibility;
    private String status;
    private String mbtiTypeCode;
    private String mbtiBitKey;
    private LocalDateTime mbtiTestedAt;
}
