package com.ruoyi.pets.domain.query;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 投票理由聚合行。
 */
@Data
public class ReasonRow
{
    private Long id;
    private Long voteId;
    private Long optionId;
    private String optionText;
    private String reason;
    private Long userId;
    private String publicUserNo;
    private String nickname;
    private String avatarUrl;
    private LocalDateTime createdAt;
}
