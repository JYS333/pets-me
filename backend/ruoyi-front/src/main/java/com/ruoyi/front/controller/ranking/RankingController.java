package com.ruoyi.front.controller.ranking;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.LikeState;
import com.ruoyi.pets.domain.result.CommunityResponses.PetPopularity;
import com.ruoyi.pets.domain.result.CommunityResponses.RankingView;
import com.ruoyi.pets.service.ranking.RankingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宠物人气榜与点赞，契约 §5.32–5.34。
 */
@RestController
@RequestMapping("/api/v1")
public class RankingController
{
    private final RankingService rankingService;

    public RankingController(RankingService rankingService)
    {
        this.rankingService = rankingService;
    }

    @GetMapping("/rankings/pets")
    public MiniApiResponse<RankingView> rankings(
            @RequestParam(required = false, defaultValue = "week") String period,
            @RequestParam(required = false) String category)
    {
        return MiniApiResponse.success(rankingService.rankings(period, category));
    }

    @GetMapping("/pets/{petId}/popularity")
    public MiniApiResponse<PetPopularity> popularity(@PathVariable long petId)
    {
        return MiniApiResponse.success(
                rankingService.popularity(petId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @PutMapping("/pets/{petId}/like")
    public MiniApiResponse<LikeState> like(
            @PathVariable long petId,
            @RequestParam(required = false, defaultValue = "true") boolean liked)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(rankingService.like(userId, petId, liked));
    }
}
