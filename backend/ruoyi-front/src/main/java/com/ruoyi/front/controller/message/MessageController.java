package com.ruoyi.front.controller.message;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.ReadMessagesCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.CursorPage;
import com.ruoyi.pets.domain.result.CommunityResponses.Success;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.service.message.MessageService.CommunityMessage;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/messages")
public class MessageController
{
    private final MessageService messageService;

    public MessageController(MessageService messageService)
    {
        this.messageService = messageService;
    }

    @GetMapping
    public MiniApiResponse<CursorPage<CommunityMessage>> list(
            @RequestParam(defaultValue = "all") String type,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(messageService.list(userId, type, cursor, limit));
    }

    @PostMapping("/read")
    public MiniApiResponse<Success> read(@Valid @RequestBody ReadMessagesCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(new Success(
                messageService.markRead(userId, command.type())));
    }
}
