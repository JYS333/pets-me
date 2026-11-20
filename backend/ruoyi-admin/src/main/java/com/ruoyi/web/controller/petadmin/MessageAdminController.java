package com.ruoyi.web.controller.petadmin;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.MessageAdminResponses.AdminMessage;
import com.ruoyi.pets.domain.result.MessageAdminResponses.MessageStats;
import com.ruoyi.pets.service.message.MessageAdminService;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内信（消息）管理：查看、统计与人工补发系统通知。
 *
 * <p>消息正文由业务事件写入，管理端不修改既有消息；人工发送只写
 * `message_type=system` 的系统通知，标题与正文必填，并写入 RuoYi 操作日志。</p>
 */
@RestController
@RequestMapping("/pet-admin/messages")
public class MessageAdminController extends BaseController
{
    private final MessageAdminService messageAdminService;

    public MessageAdminController(MessageAdminService messageAdminService)
    {
        this.messageAdminService = messageAdminService;
    }

    @PreAuthorize("@ss.hasPermi('pets:message:list')")
    @GetMapping("/list")
    public TableDataInfo list(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize)
    {
        PageResult<AdminMessage> page = messageAdminService.list(userId, type, isRead, keyword, pageNum, pageSize);
        TableDataInfo table = new TableDataInfo();
        table.setCode(200);
        table.setMsg("查询成功");
        table.setRows(page.list());
        table.setTotal(page.total());
        return table;
    }

    @PreAuthorize("@ss.hasPermi('pets:message:list')")
    @GetMapping("/stats")
    public AjaxResult stats(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String keyword)
    {
        MessageStats stats = messageAdminService.stats(userId, keyword);
        return AjaxResult.success(stats);
    }

    @PreAuthorize("@ss.hasPermi('pets:message:send')")
    @Log(title = "站内信", businessType = BusinessType.INSERT)
    @PostMapping("/send")
    public AjaxResult send(@RequestBody Map<String, Object> body)
    {
        @SuppressWarnings("unchecked")
        List<Object> rawIds = body.get("userIds") instanceof List<?> list ? (List<Object>) list : List.of();
        List<Long> userIds = rawIds.stream()
                .filter(java.util.Objects::nonNull)
                .map(Object::toString)
                .filter(text -> !text.isBlank())
                .map(Long::parseLong)
                .toList();
        boolean sendToAll = Boolean.TRUE.equals(body.get("sendToAll")) || Boolean.parseBoolean(
                String.valueOf(body.getOrDefault("sendToAll", "false")));
        int sent = messageAdminService.send(
                userIds,
                sendToAll,
                body.get("title") == null ? "" : body.get("title").toString(),
                body.get("body") == null ? "" : body.get("body").toString(),
                SecurityUtils.getUserId());
        return AjaxResult.success("已发送 " + sent + " 条站内信", sent);
    }
}
