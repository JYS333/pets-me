package com.ruoyi.front.controller.community;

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
import com.ruoyi.pets.service.post.CommunityService;
import com.ruoyi.pets.service.vote.VoteService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 投票发起、详情、参与、理由与不感兴趣，契约 §5.15–5.22。
 */
@RestController
@RequestMapping("/api/v1/community/votes")
public class VoteController
{
    private final VoteService voteService;
    private final CommunityService communityService;
    private final FrontRateLimiter rateLimiter;

    public VoteController(
            VoteService voteService,
            CommunityService communityService,
            FrontRateLimiter rateLimiter)
    {
        this.voteService = voteService;
        this.communityService = communityService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    public MiniApiResponse<VotePostView> create(@Valid @RequestBody CreateVoteCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        rateLimiter.checkUser("vote-create", userId);
        return MiniApiResponse.success(voteService.create(userId, command));
    }

    @GetMapping("/{voteId}")
    public MiniApiResponse<VotePostView> detail(@PathVariable long voteId)
    {
        return MiniApiResponse.success(
                voteService.detail(voteId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @GetMapping("/mine")
    public MiniApiResponse<PageResult<VotePostView>> mine(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.myVotes(
                userId, page == null ? 1 : page, pageSize == null ? 10 : pageSize));
    }

    @PostMapping("/{voteId}/participate")
    public MiniApiResponse<VoteView> participate(
            @PathVariable long voteId,
            @Valid @RequestBody ParticipateVoteCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.participate(userId, voteId, command));
    }

    @DeleteMapping("/{voteId}/participate")
    public MiniApiResponse<VoteView> cancel(@PathVariable long voteId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.cancel(userId, voteId));
    }

    @GetMapping("/{voteId}/reasons")
    public MiniApiResponse<PageResult<VoteReasonView>> reasons(
            @PathVariable long voteId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        return MiniApiResponse.success(voteService.reasons(
                voteId, page == null ? 1 : page, pageSize == null ? 10 : pageSize));
    }

    @PostMapping("/{voteId}/dismiss")
    public MiniApiResponse<Success> dismiss(@PathVariable long voteId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.dismiss(userId, voteId));
    }

    @DeleteMapping("/{voteId}")
    public MiniApiResponse<DeleteResult> delete(@PathVariable long voteId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.delete(userId, voteId));
    }
}
