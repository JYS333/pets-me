package com.ruoyi.front.controller.community;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.front.security.FrontRateLimiter;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateVoteCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.ParticipateVoteCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Success;
import com.ruoyi.pets.domain.result.CommunityResponses.VotePostView;
import com.ruoyi.pets.domain.result.CommunityResponses.VoteReasonView;
import com.ruoyi.pets.domain.result.CommunityResponses.VoteView;
import com.ruoyi.front.service.region.ContentRegionResolver;
import com.ruoyi.pets.service.post.CommunityService;
import com.ruoyi.pets.service.vote.VoteService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 投票发起、详情、参与、理由与不感兴趣，契约 §5.15–5.22。
 */
@Tag(name = "投票", description = "投票发布、参与、理由与不感兴趣")
@RestController
@RequestMapping("/api/v1/community/votes")
public class VoteController
{
    private final VoteService voteService;
    private final CommunityService communityService;
    private final FrontRateLimiter rateLimiter;
    private final ContentRegionResolver contentRegionResolver;

    public VoteController(
            VoteService voteService,
            CommunityService communityService,
            FrontRateLimiter rateLimiter,
            ContentRegionResolver contentRegionResolver)
    {
        this.voteService = voteService;
        this.communityService = communityService;
        this.rateLimiter = rateLimiter;
        this.contentRegionResolver = contentRegionResolver;
    }

    @Operation(summary = "发起投票")
    @PostMapping
    public MiniApiResponse<VotePostView> create(@Valid @RequestBody CreateVoteCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        rateLimiter.checkUser("vote-create", userId);
        // 发布地省份与帖子同一口径：按真实客户端 IP 解析后随内容落快照
        return MiniApiResponse.success(
                voteService.create(userId, command, contentRegionResolver.currentProvince()));
    }

    @Operation(summary = "修改并重新提交已驳回投票")
    @PutMapping("/{voteId}/resubmit")
    public MiniApiResponse<VotePostView> resubmit(
            @PathVariable long voteId,
            @Valid @RequestBody CreateVoteCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        rateLimiter.checkUser("vote-create", userId);
        return MiniApiResponse.success(
                voteService.resubmit(
                        userId,
                        voteId,
                        command,
                        contentRegionResolver.currentProvince()));
    }

    @Operation(summary = "投票详情（匿名可读）")
    @SecurityRequirements
    @GetMapping("/{voteId}")
    public MiniApiResponse<VotePostView> detail(@PathVariable long voteId)
    {
        return MiniApiResponse.success(
                voteService.detail(voteId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @Operation(summary = "我的投票", description = "`data.list` 为 `VotePostView` 数组，按发帖时间倒序。")
    @GetMapping("/mine")
    public MiniApiResponse<PageResult<VotePostView>> mine(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.myVotes(
                userId, page == null ? 1 : page, pageSize == null ? 10 : pageSize));
    }

    @Operation(
            summary = "我参与的投票",
            description = "按本人提交选票的时间倒序分页返回；只要提交过选票即算参与，不要求是发起人，"
                    + "已截止的投票仍保留在历史里。只返回已发布的投票。")
    @GetMapping("/participated")
    public MiniApiResponse<PageResult<VotePostView>> participated(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.participatedVotes(
                userId, page == null ? 1 : page, pageSize == null ? 10 : pageSize));
    }

    @Operation(summary = "提交投票与理由")
    @PostMapping("/{voteId}/participate")
    public MiniApiResponse<VoteView> participate(
            @PathVariable long voteId,
            @Valid @RequestBody ParticipateVoteCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.participate(userId, voteId, command));
    }

    @Operation(summary = "取消已提交投票")
    @DeleteMapping("/{voteId}/participate")
    public MiniApiResponse<VoteView> cancel(@PathVariable long voteId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.cancel(userId, voteId));
    }

    @Operation(summary = "投票理由列表（匿名可读）")
    @SecurityRequirements
    @GetMapping("/{voteId}/reasons")
    public MiniApiResponse<PageResult<VoteReasonView>> reasons(
            @PathVariable long voteId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        return MiniApiResponse.success(voteService.reasons(
                voteId, page == null ? 1 : page, pageSize == null ? 10 : pageSize));
    }

    @Operation(summary = "对投票不感兴趣")
    @PostMapping("/{voteId}/dismiss")
    public MiniApiResponse<Success> dismiss(@PathVariable long voteId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.dismiss(userId, voteId));
    }

    @Operation(summary = "删除本人投票")
    @DeleteMapping("/{voteId}")
    public MiniApiResponse<DeleteResult> delete(@PathVariable long voteId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.delete(userId, voteId));
    }
}
