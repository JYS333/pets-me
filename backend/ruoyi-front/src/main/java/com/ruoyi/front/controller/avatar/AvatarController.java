package com.ruoyi.front.controller.avatar;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.SaveAvatarCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.AvatarResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Manifest;
import com.ruoyi.pets.service.avatar.AvatarService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AvatarController
{
    private final AvatarService avatarService;
    private final AvatarRenderCoordinator renderCoordinator;

    public AvatarController(
            AvatarService avatarService,
            AvatarRenderCoordinator renderCoordinator)
    {
        this.avatarService = avatarService;
        this.renderCoordinator = renderCoordinator;
    }

    @GetMapping("/avatar/manifest")
    public MiniApiResponse<Manifest> manifest()
    {
        return MiniApiResponse.success(avatarService.manifest());
    }

    @PostMapping("/pets/{petId}/avatar")
    public MiniApiResponse<AvatarResult> save(
            @PathVariable long petId,
            @Valid @RequestBody SaveAvatarCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        AvatarResult result = avatarService.save(userId, petId, command);
        renderCoordinator.render(petId);
        return MiniApiResponse.success(result);
    }

    @GetMapping("/pets/{petId}/avatar")
    public MiniApiResponse<AvatarResult> get(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(avatarService.get(userId, petId));
    }
}
