package com.ruoyi.pets.domain.query;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class FeedRow
{
    private Long postId;
    private Long authorId;
    private String cardType;
    private String content;
    private String coverUrl;
    private Integer imageWidth;
    private Integer imageHeight;
    private String species;
    private Long petId;
    private String reviewStatus;
    private Integer likeCount;
    private Double feedScore;
    private Integer liked;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private String nickname;
    private String avatarUrl;
    private Long voteId;
    private String question;
    private String voteStatus;
    private LocalDateTime deadlineAt;
    private Integer totalVotes;
    private Integer hasVoted;
    private Long selectedOptionId;
    private Integer reasonCount;
}
