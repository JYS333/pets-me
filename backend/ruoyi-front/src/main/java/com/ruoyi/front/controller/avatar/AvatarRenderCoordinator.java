package com.ruoyi.front.controller.avatar;

import com.ruoyi.pets.service.avatar.AvatarService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AvatarRenderCoordinator
{
    private static final Logger LOG = LoggerFactory.getLogger(AvatarRenderCoordinator.class);

    private final AvatarService avatarService;

    public AvatarRenderCoordinator(AvatarService avatarService)
    {
        this.avatarService = avatarService;
    }

    @Async
    public void render(long petId)
    {
        try
        {
            avatarService.render(petId);
        }
        catch (RuntimeException e)
        {
            LOG.warn("异步形象合成失败, petId={}", petId);
        }
    }
}
