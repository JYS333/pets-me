package com.ruoyi.pets.domain.query;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * Feed 与帖子/投票列表的聚合行。
 *
 * <p>一行既可能是晒图帖也可能是投票帖，用 cardType 区分；投票专有字段为 null 时表示不是投票。</p>
 */
@Data
public class PostRow
{
    private Long id;
    private Long userId;
    private String cardType;
    private String content;
    private String coverUrl;
    private Integer imageWidth;
    private Integer imageHeight;
    private String categoryL1Id;
    private String tags;
    private Long petId;
    /** 发布地省份ID（pm_region.id） */
    private Long provinceId;
    /** 发布地省份名称快照 */
    private String provinceName;
    private String reviewStatus;
    /** 当前作者最近一次被驳回的原因，仅作者读取自己的 rejected 内容时输出 */
    private String reviewRejectionReason;
    /** 当前内容最近一次审核完成时间 */
    private LocalDateTime reviewedAt;
    private Integer likeCount;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;

    /** 当前访问者是否已点赞 */
    private Boolean liked;

    /** 作者信息 */
    private String authorPublicNo;
    private String authorNickname;
    private String authorAvatarUrl;

    /** 关联宠物摘要 */
    private String petName;
    private String petCategoryId;
    private String petCategoryName;
    private String petCategoryL1Id;
    private String petCategoryL1Name;
    private String petAvatarUrl;

    /** 投票信息 */
    private Long voteId;
    private String question;
    private String voteStatus;
    private LocalDateTime deadlineAt;
    private LocalDateTime closedAt;
    private Integer totalVotes;
    private Long selectedOptionId;

    /** 推荐排序用的分类匹配标记，1 表示命中当前用户宠物分类 */
    private Integer matchBoost;
}
