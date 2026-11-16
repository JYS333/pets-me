package com.ruoyi.pets.domain.query;

import lombok.Data;

@Data
public class FeedQuery
{
    private Long viewerId;
    private String category;
    private String sort;
    private String search;
    private Double cursorScore;
    private Long cursorId;
    private Integer limit;
}
