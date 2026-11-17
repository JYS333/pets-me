package com.ruoyi.front.controller.message;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.ReadMessagesCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.MessageView;
import com.ruoyi.pets.domain.result.CommunityResponses.Success;
import com.ruoyi.pets.service.message.MessageService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内消息读取与已读，契约 §5.38–5.39。
 */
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
    public MiniApiResponse<List<MessageView>> list(@RequestParam(required = false) String type)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(messageService.list(userId, type));
    }

    @PostMapping("/read")
    public MiniApiResponse<Success> read(@Valid @RequestBody ReadMessagesCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(messageService.markRead(userId, command.type()));
    }
}
