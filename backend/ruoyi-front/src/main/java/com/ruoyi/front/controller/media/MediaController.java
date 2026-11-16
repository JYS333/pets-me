package com.ruoyi.front.controller.media;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.Media;
import com.ruoyi.pets.service.media.MediaStorageService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController
{
    private final MediaStorageService mediaStorageService;

    public MediaController(MediaStorageService mediaStorageService)
    {
        this.mediaStorageService = mediaStorageService;
    }

    @PostMapping("/images")
    public MiniApiResponse<Media> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "width", required = false) Integer width,
            @RequestParam(value = "height", required = false) Integer height)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(mediaStorageService.upload(userId, file));
    }
}
