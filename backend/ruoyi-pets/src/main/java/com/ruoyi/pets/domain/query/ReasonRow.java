package com.ruoyi.pets.domain.query;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ReasonRow
{
    private Long ballotId;
    private Long voteId;
    private Long optionId;
    private String optionText;
    private String reason;
    private Long userId;
    private String nickname;
    private String avatarUrl;
    private LocalDateTime createdAt;
    private Double cursorScore;
}
