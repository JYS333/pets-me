package com.ruoyi.front.controller.ranking;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "宠物榜单", description = "已结算榜单、人气与点赞")
@RestController
@RequestMapping("/api/v1")
public class RankingController
{
    private final RankingService rankingService;

    public RankingController(RankingService rankingService)
    {
        this.rankingService = rankingService;
    }

    @Operation(summary = "已结算周榜/月榜（匿名可读）")
    @SecurityRequirements
    @GetMapping("/rankings/pets")
    public MiniApiResponse<RankingView> rankings(
            @RequestParam(required = false, defaultValue = "week") String period,
            @RequestParam(required = false) String category)
    {
        return MiniApiResponse.success(rankingService.rankings(period, category));
    }

    @Operation(summary = "宠物人气与周榜信息")
    @SecurityRequirements
    @GetMapping("/pets/{petId}/popularity")
    public MiniApiResponse<PetPopularity> popularity(@PathVariable long petId)
    {
        return MiniApiResponse.success(
                rankingService.popularity(petId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @Operation(summary = "点赞或取消点赞宠物")
    @PutMapping("/pets/{petId}/like")
    public MiniApiResponse<LikeState> like(
            @PathVariable long petId,
            @RequestParam(required = false, defaultValue = "true") boolean liked)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(rankingService.like(userId, petId, liked));
    }
}
