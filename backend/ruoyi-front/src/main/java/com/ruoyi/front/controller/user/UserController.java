package com.ruoyi.front.controller.user;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.User;
import com.ruoyi.pets.service.profile.ProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController
{
    private final ProfileService profileService;

    public UserController(ProfileService profileService)
    {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public MiniApiResponse<User> me()
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(profileService.getUser(userId));
    }
}
