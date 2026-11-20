package com.ruoyi.front.controller.community;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import com.ruoyi.front.service.region.ContentRegionResolver;
import com.ruoyi.pets.service.post.CommunityService;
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
 * 社区 Feed、帖子、点赞与举报，契约 §5.8–5.14。
 */
@Tag(name = "社区帖子", description = "Feed、帖子、点赞与举报")
@RestController
@RequestMapping("/api/v1/community")
public class CommunityController
{
    private final CommunityService communityService;
    private final FrontRateLimiter rateLimiter;
    private final ContentRegionResolver contentRegionResolver;

    public CommunityController(CommunityService communityService, FrontRateLimiter rateLimiter,
            ContentRegionResolver contentRegionResolver)
    {
        this.communityService = communityService;
        this.rateLimiter = rateLimiter;
        this.contentRegionResolver = contentRegionResolver;
    }

    @Operation(
            summary = "社区信息流与搜索（匿名可读）",
            description = "`data.list` 为多态数组：晒图帖为 `PostView`（cardType=image），投票为 "
                    + "`VotePostView`（cardType=vote，内嵌 vote 主体）。用 cardType 区分，不要依赖字段是否为空。")
    @SecurityRequirements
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

    @Operation(
            summary = "帖子详情（匿名可读）",
            description = "`data` 为多态对象：晒图帖返回 `PostView`，投票返回 `VotePostView`，按 `cardType` 区分。")
    @SecurityRequirements
    @GetMapping("/posts/{postId}")
    public MiniApiResponse<Object> detail(@PathVariable long postId)
    {
        return MiniApiResponse.success(
                communityService.detail(postId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @Operation(summary = "我的帖子")
    @GetMapping("/posts/mine")
    public MiniApiResponse<PageResult<PostView>> mine(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.myPosts(
                userId, page == null ? 1 : page, pageSize == null ? 10 : pageSize));
    }

    @Operation(summary = "发布帖子")
    @PostMapping("/posts")
    public MiniApiResponse<PostView> create(@Valid @RequestBody CreatePostCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        rateLimiter.checkUser("post-create", userId);
        // 发布地省份按真实客户端 IP 解析后随帖子落快照，解析不到写 NULL
        return MiniApiResponse.success(
                communityService.create(userId, command, contentRegionResolver.currentProvince()));
    }

    @Operation(summary = "修改并重新提交已驳回帖子")
    @PutMapping("/posts/{postId}/resubmit")
    public MiniApiResponse<PostView> resubmit(
            @PathVariable long postId,
            @Valid @RequestBody CreatePostCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        rateLimiter.checkUser("post-create", userId);
        return MiniApiResponse.success(
                communityService.resubmit(
                        userId,
                        postId,
                        command,
                        contentRegionResolver.currentProvince()));
    }

    @Operation(summary = "删除帖子")
    @DeleteMapping("/posts/{postId}")
    public MiniApiResponse<DeleteResult> delete(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.delete(userId, postId));
    }

    @Operation(summary = "点赞帖子")
    @PostMapping("/posts/{postId}/like")
    public MiniApiResponse<LikeState> like(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.like(userId, postId));
    }

    @Operation(summary = "取消点赞")
    @DeleteMapping("/posts/{postId}/like")
    public MiniApiResponse<LikeState> unlike(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.unlike(userId, postId));
    }

    @Operation(summary = "举报帖子或投票")
    @PostMapping("/reports")
    public MiniApiResponse<ReportResult> report(@Valid @RequestBody CreateReportCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.report(userId, command));
    }

    @Operation(summary = "对帖子不感兴趣")
    @PostMapping("/posts/{postId}/dismiss")
    public MiniApiResponse<Success> dismissPost(@PathVariable long postId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(communityService.dismiss(userId, postId, false));
    }
}
