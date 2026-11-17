package com.ruoyi.front.controller.community;

import com.ruoyi.front.security.FrontRateLimiter;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.CreatePostCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateReportCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.LikeState;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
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

/**
 * 社区 Feed、帖子、点赞与举报，契约 §5.8–5.14。
 */
@RestController
@RequestMapping("/api/v1/community")
public class CommunityController
{
    private final CommunityService communityService;
    private final FrontRateLimiter rateLimiter;

    public CommunityController(CommunityService communityService, FrontRateLimiter rateLimiter)
    {
        this.communityService = communityService;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/feed")
    public MiniApiResponse<PageResult<Object>> feed(
            @RequestParam(required = false) String contentType,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        return MiniApiResponse.success(communityService.feed(
                FrontSecurityUtils.getUserIdOrNull(),
                contentType,
                category,
                sort,
                query,
                page == null ? 1 : page,
                pageSize == null ? 10 : pageSize));
    }

    @GetMapping("/posts/{postId}")
    public MiniApiResponse<Object> detail(@PathVariable long postId)
    {
        return MiniApiResponse.success(
                communityService.detail(postId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @GetMapping("/posts/mine")
    public MiniApiResponse<PageResult<PostView>> mine(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.myPosts(
                userId, page == null ? 1 : page, pageSize == null ? 10 : pageSize));
    }

    @PostMapping("/posts")
    public MiniApiResponse<PostView> create(@Valid @RequestBody CreatePostCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        rateLimiter.checkUser("post-create", userId);
        return MiniApiResponse.success(communityService.create(userId, command));
    }

    @DeleteMapping("/posts/{postId}")
    public MiniApiResponse<DeleteResult> delete(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.delete(userId, postId));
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

    @PostMapping("/reports")
    public MiniApiResponse<ReportResult> report(@Valid @RequestBody CreateReportCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.report(userId, command));
    }

    @PostMapping("/posts/{postId}/dismiss")
    public MiniApiResponse<Success> dismissPost(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.dismiss(userId, postId, false));
    }
}
