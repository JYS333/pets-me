package com.ruoyi.front.controller.avatar;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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

/**
 * 形象 manifest、配置与渲染结果。
 */
@Tag(name = "形象", description = "形象 manifest、配置与渲染结果")
@RestController
@RequestMapping("/api/v1/avatar")
public class AvatarController
{
    private final AvatarService avatarService;

    public AvatarController(AvatarService avatarService)
    {
        this.avatarService = avatarService;
    }

    @Operation(summary = "形象 manifest（匿名可读）")
    @SecurityRequirements
    @GetMapping("/manifest")
    public MiniApiResponse<Manifest> manifest()
    {
        return MiniApiResponse.success(avatarService.manifest());
    }

    @Operation(summary = "读取形象配置")
    @GetMapping("/pets/{petId}/config")
    public MiniApiResponse<AvatarResult> config(@PathVariable long petId)
    {
        return MiniApiResponse.success(
                avatarService.config(petId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @Operation(summary = "保存形象配置并渲染")
    @PostMapping("/pets/{petId}")
    public MiniApiResponse<AvatarResult> save(
            @PathVariable long petId,
            @Valid @RequestBody SaveAvatarCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(avatarService.save(userId, petId, command));
    }
}
