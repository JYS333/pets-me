package com.ruoyi.front.controller.user;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.UpdateProfileCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.FollowState;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.CommunityResponses.PublicProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.UserProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSearchItem;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSummary;
import com.ruoyi.pets.service.profile.FollowService;
import com.ruoyi.pets.service.profile.ProfileService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户资料、公开主页、用户搜索与关注，契约 §5.3–5.5.4。
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController
{
    private final ProfileService profileService;
    private final FollowService followService;

    public UserController(ProfileService profileService, FollowService followService)
    {
        this.profileService = profileService;
        this.followService = followService;
    }

    @GetMapping("/me")
    public MiniApiResponse<UserProfile> me()
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(profileService.getMe(userId));
    }

    @PatchMapping("/me")
    public MiniApiResponse<UserProfile> updateMe(@Valid @RequestBody UpdateProfileCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(profileService.updateMe(userId, command));
    }

    @GetMapping("/search")
    public MiniApiResponse<PageResult<UserSearchItem>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String petId)
    {
        Long viewerId = FrontSecurityUtils.getUserIdOrNull();
        Long bindingPetId = petId == null || petId.isBlank() ? null : Long.parseLong(petId.trim());
        return MiniApiResponse.success(profileService.search(
                keyword,
                page == null ? 1 : page,
                pageSize == null ? 20 : pageSize,
                viewerId,
                bindingPetId));
    }

    @GetMapping("/{userId}/profile")
    public MiniApiResponse<PublicProfile> profile(@PathVariable long userId)
    {
        return MiniApiResponse.success(
                profileService.getPublicProfile(userId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @PostMapping("/{userId}/follow")
    public MiniApiResponse<FollowState> follow(@PathVariable long userId)
    {
        long viewerId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(followService.follow(viewerId, userId));
    }

    @DeleteMapping("/{userId}/follow")
    public MiniApiResponse<FollowState> unfollow(@PathVariable long userId)
    {
        long viewerId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(followService.unfollow(viewerId, userId));
    }

    @GetMapping("/{userId}/followers")
    public MiniApiResponse<PageResult<UserSummary>> followers(
            @PathVariable long userId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        return MiniApiResponse.success(followService.followers(
                userId, page == null ? 1 : page, pageSize == null ? 20 : pageSize));
    }

    @GetMapping("/{userId}/following")
    public MiniApiResponse<PageResult<UserSummary>> following(
            @PathVariable long userId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize)
    {
        return MiniApiResponse.success(followService.following(
                userId, page == null ? 1 : page, pageSize == null ? 20 : pageSize));
    }
}
