package com.ruoyi.front.controller.media;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.front.security.FrontRateLimiter;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.MediaView;
import com.ruoyi.pets.service.media.MediaStorageService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片上传，契约 §5.6。
 */
@Tag(name = "媒体", description = "图片上传")
@RestController
@RequestMapping("/api/v1/media")
public class MediaController
{
    private final MediaStorageService mediaStorageService;
    private final FrontRateLimiter rateLimiter;

    public MediaController(MediaStorageService mediaStorageService, FrontRateLimiter rateLimiter)
    {
        this.mediaStorageService = mediaStorageService;
        this.rateLimiter = rateLimiter;
    }

    @Operation(summary = "上传图片")
    @PostMapping("/images")
    public MiniApiResponse<MediaView> upload(@RequestParam("file") MultipartFile file)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        rateLimiter.checkUser("media-upload", userId);
        return MiniApiResponse.success(mediaStorageService.upload(userId, file));
    }
}
