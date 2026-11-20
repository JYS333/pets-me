package com.ruoyi.pets.service.message;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.Message;
import com.ruoyi.pets.domain.query.AdminMessageRow;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.MessageAdminResponses.AdminMessage;
import com.ruoyi.pets.domain.result.MessageAdminResponses.MessageStats;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.MessageAdminQueryMapper;
import com.ruoyi.pets.mapper.MessageMapper;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端站内信：查看、统计与人工补发系统消息。
 *
 * <p>消息主体由业务事件（互动/服务/审核）写入，管理端只读；人工发送仅允许写
 * `message_type=system`、`target_type=none` 的系统通知，避免伪造互动或审核回执。</p>
 */
@Service
public class MessageAdminService
{
    private static final Logger LOG = LoggerFactory.getLogger(MessageAdminService.class);

    private static final Set<String> TYPES = Set.of("interaction", "service", "system");
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_TITLE = 64;
    private static final int MAX_BODY = 500;
    private static final int MAX_RECIPIENTS = 500;

    private final MessageAdminQueryMapper queryMapper;
    private final MessageMapper messageMapper;

    public MessageAdminService(MessageAdminQueryMapper queryMapper, MessageMapper messageMapper)
    {
        this.queryMapper = queryMapper;
        this.messageMapper = messageMapper;
    }

    public PageResult<AdminMessage> list(
            Long userId,
            String type,
            Boolean isRead,
            String keyword,
            int page,
            int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
        String normalizedType = normalizeType(type);
        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        List<AdminMessage> items = queryMapper.selectMessages(
                        userId, normalizedType, isRead, normalizedKeyword, (safePage - 1) * safeSize, safeSize)
                .stream()
                .map(this::toView)
                .toList();
        long total = queryMapper.countMessages(userId, normalizedType, isRead, normalizedKeyword);
        return PageResult.of(items, safePage, safeSize, total);
    }

    public MessageStats stats(Long userId, String keyword)
    {
        Map<String, Object> row = queryMapper.selectStats(userId, keyword == null ? "" : keyword.trim());
        return new MessageStats(
                longValue(row, "total"),
                longValue(row, "unread"),
                longValue(row, "interactionCount"),
                longValue(row, "serviceCount"),
                longValue(row, "systemCount"));
    }

    /**
     * 人工发送系统站内信。
     *
     * @param userIds 指定收件人；与 {@code sendToAll} 至少填一项
     * @param sendToAll 是否发给全部小程序账号
     * @param title 标题，1-64 字
     * @param body 正文，1-500 字
     * @return 实际写入条数
     */
    @Transactional
    public int send(List<Long> userIds, boolean sendToAll, String title, String body, long operatorId)
    {
        String safeTitle = requireText(title, "标题不能为空", MAX_TITLE);
        String safeBody = requireText(body, "正文不能为空", MAX_BODY);
        Set<Long> recipients = new LinkedHashSet<>();
        if (userIds != null)
        {
            for (Long userId : userIds)
            {
                if (userId != null)
                {
                    recipients.add(userId);
                }
            }
        }
        if (sendToAll)
        {
            recipients.addAll(queryMapper.selectAllUserIds());
        }
        if (recipients.isEmpty())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "请选择收件人或勾选全部用户");
        }
        if (recipients.size() > MAX_RECIPIENTS)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "单次最多发送给 " + MAX_RECIPIENTS + " 位用户，请缩小范围");
        }

        LocalDateTime now = LocalDateTime.now();
        for (Long userId : recipients)
        {
            Message message = new Message();
            message.setUserId(userId);
            message.setMessageType("system");
            message.setTitle(safeTitle);
            message.setBody(safeBody);
            message.setPayload("{\"source\":\"admin\"}");
            message.setTargetType("none");
            message.setIsRead(false);
            message.setCreatedBy(operatorId);
            message.setUpdatedBy(operatorId);
            message.setCreatedAt(now);
            message.setUpdatedAt(now);
            messageMapper.insert(message);
        }
        LOG.info("管理端发送系统站内信 operatorId={} recipients={}", operatorId, recipients.size());
        return recipients.size();
    }

    private AdminMessage toView(AdminMessageRow row)
    {
        return new AdminMessage(
                row.id() == null ? "" : row.id().toString(),
                row.userId() == null ? "" : row.userId().toString(),
                nullToEmpty(row.userNickname()),
                nullToEmpty(row.userPublicNo()),
                nullToEmpty(row.messageType()),
                nullToEmpty(row.title()),
                nullToEmpty(row.body()),
                Boolean.TRUE.equals(row.isRead()),
                nullToEmpty(row.targetType()),
                row.targetId() == null ? "" : row.targetId().toString(),
                TimeSupport.toOffsetDateTime(row.createdAt()),
                TimeSupport.toOffsetDateTime(row.readAt()));
    }

    private String normalizeType(String type)
    {
        if (type == null || type.isBlank())
        {
            return null;
        }
        String normalized = type.trim();
        if (!TYPES.contains(normalized))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "消息类型只能是 interaction、service 或 system");
        }
        return normalized;
    }

    private String requireText(String value, String message, int max)
    {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty())
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
        }
        if (normalized.length() > max)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT,
                    "长度不能超过 " + max + " 字");
        }
        return normalized;
    }

    private long longValue(Map<String, Object> row, String key)
    {
        if (row == null)
        {
            return 0L;
        }
        Object value = row.get(key);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private String nullToEmpty(String value)
    {
        return value == null ? "" : value;
    }
}
