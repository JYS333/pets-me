package com.ruoyi.front.controller.community;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateVoteCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.ParticipateVoteCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.CursorPage;
import com.ruoyi.pets.domain.result.CommunityResponses.PostView;
import com.ruoyi.pets.domain.result.CommunityResponses.Reason;
import com.ruoyi.pets.service.vote.VoteService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/community/votes")
public class VoteController
{
    private final VoteService voteService;

    public VoteController(VoteService voteService)
    {
        this.voteService = voteService;
    }

    @PostMapping
    public MiniApiResponse<PostView> create(@Valid @RequestBody CreateVoteCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.createVote(userId, command));
    }

    @GetMapping("/{voteId}")
    public MiniApiResponse<PostView> detail(@PathVariable long voteId)
    {
        return MiniApiResponse.success(voteService.detail(
                voteId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @PostMapping("/{voteId}/participate")
    public MiniApiResponse<PostView> participate(
            @PathVariable long voteId,
            @Valid @RequestBody ParticipateVoteCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.participate(userId, voteId, command));
    }

    @GetMapping("/{voteId}/reasons")
    public MiniApiResponse<CursorPage<Reason>> reasons(
            @PathVariable long voteId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit)
    {
        return MiniApiResponse.success(voteService.reasons(
                voteId, FrontSecurityUtils.getUserIdOrNull(), cursor, limit));
    }

    @GetMapping("/mine")
    public MiniApiResponse<CursorPage<PostView>> mine(
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(voteService.mine(userId, cursor, limit));
    }
}
