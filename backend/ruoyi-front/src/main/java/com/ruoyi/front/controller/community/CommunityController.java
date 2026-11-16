package com.ruoyi.front.controller.community;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.CreatePostCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateReportCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.CursorPage;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.LikeState;
import com.ruoyi.pets.domain.result.CommunityResponses.PostView;
import com.ruoyi.pets.domain.result.CommunityResponses.ReportResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Success;
import com.ruoyi.pets.service.post.CommunityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/community")
public class CommunityController
{
    private final CommunityService communityService;

    public CommunityController(CommunityService communityService)
    {
        this.communityService = communityService;
    }

    @GetMapping("/feed")
    public MiniApiResponse<CursorPage<PostView>> feed(
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit,
            @RequestParam(defaultValue = "all") String category,
            @RequestParam(defaultValue = "recommend") String sort,
            @RequestParam(required = false) String search)
    {
        return MiniApiResponse.success(communityService.feed(
                FrontSecurityUtils.getUserIdOrNull(),
                cursor, limit, category, sort, search));
    }

    @GetMapping("/posts/{postId}")
    public MiniApiResponse<PostView> post(
            @PathVariable long postId)
    {
        return MiniApiResponse.success(communityService.getPost(
                postId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @GetMapping("/posts/mine")
    public MiniApiResponse<CursorPage<PostView>> myPosts(
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.myPosts(userId, cursor, limit));
    }

    @PostMapping("/posts")
    public MiniApiResponse<PostView> createPost(
            @Valid @RequestBody CreatePostCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.createPost(userId, command));
    }

    @DeleteMapping("/posts/{postId}")
    public MiniApiResponse<DeleteResult> deletePost(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.deletePost(userId, postId));
    }

    @PostMapping("/posts/{postId}/like")
    public MiniApiResponse<LikeState> like(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.like(userId, postId));
    }

    @DeleteMapping("/posts/{postId}/like")
    public MiniApiResponse<LikeState> unlike(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.unlike(userId, postId));
    }

    @PostMapping("/votes/{voteId}/dismiss")
    public MiniApiResponse<Success> dismissVote(@PathVariable long voteId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.dismissVote(userId, voteId));
    }

    @PostMapping("/reports")
    public MiniApiResponse<ReportResult> report(
            @Valid @RequestBody CreateReportCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.report(userId, command));
    }
}
