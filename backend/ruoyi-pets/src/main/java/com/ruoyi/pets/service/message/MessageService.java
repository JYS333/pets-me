package com.ruoyi.pets.service.message;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.Message;
import com.ruoyi.pets.domain.result.CommunityResponses.CursorPage;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.MessageMapper;
import com.ruoyi.pets.support.CursorCodec;
import com.ruoyi.pets.support.PageSupport;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageService
{
    private static final Set<String> TYPES = Set.of("interaction", "service", "system");

    private final MessageMapper messageMapper;

    public MessageService(MessageMapper messageMapper)
    {
        this.messageMapper = messageMapper;
    }

    public CursorPage<CommunityMessage> list(
            long userId, String type, String cursor, Integer limit)
    {
        String normalizedType = type == null || type.isBlank() ? "all" : type;
        if (!"all".equals(normalizedType) && !TYPES.contains(normalizedType))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "消息类型无效");
        }
        CursorCodec.Cursor decoded = CursorCodec.decode(cursor);
        int pageSize = PageSupport.normalizeLimit(limit);
        List<Message> rows = messageMapper.selectPage(
                userId,
                normalizedType,
                decoded == null ? null : decoded.score(),
                decoded == null ? null : decoded.id(),
                pageSize + 1);
        boolean hasMore = rows.size() > pageSize;
        if (hasMore)
        {
            rows = new ArrayList<>(rows.subList(0, pageSize));
        }
        List<CommunityMessage> items = rows.stream()
                .map(row -> new CommunityMessage(
                        Long.toString(row.getId()),
                        row.getMessageType(),
                        row.getTitle(),
                        row.getBody(),
                        TimeSupport.toOffsetDateTime(row.getCreatedAt()),
                        Boolean.TRUE.equals(row.getIsRead())))
                .toList();
        String nextCursor = "";
        if (!rows.isEmpty())
        {
            Message last = rows.get(rows.size() - 1);
            nextCursor = CursorCodec.encode(
                    last.getCreatedAt().atZone(ZoneId.of("Asia/Shanghai"))
                            .toEpochSecond(),
                    last.getId());
        }
        return new CursorPage<>(items, hasMore ? nextCursor : "", hasMore);
    }

    @Transactional
    public boolean markRead(long userId, String type)
    {
        String normalizedType = type == null || type.isBlank() ? "all" : type;
        if (!"all".equals(normalizedType) && !TYPES.contains(normalizedType))
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "消息类型无效");
        }
        LocalDateTime now = LocalDateTime.now();
        messageMapper.update(null, new LambdaUpdateWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(Message::getIsRead, false)
                .eq(!"all".equals(normalizedType), Message::getMessageType, normalizedType)
                .set(Message::getIsRead, true)
                .set(Message::getReadAt, now));
        return true;
    }

    public void create(
            long userId,
            String type,
            String title,
            String body,
            String payload,
            String dedupeKey)
    {
        if (!TYPES.contains(type))
        {
            throw new IllegalArgumentException("invalid message type");
        }
        Message message = new Message();
        message.setUserId(userId);
        message.setMessageType(type);
        message.setTitle(title);
        message.setBody(body);
        message.setPayload(payload);
        message.setDedupeKey(dedupeKey);
        message.setIsRead(false);
        message.setCreatedAt(LocalDateTime.now());
        try
        {
            messageMapper.insert(message);
        }
        catch (DuplicateKeyException ignored)
        {
            // 通知幂等键已存在。
        }
    }

    public void createInteraction(long userId, String title, String body, String payload)
    {
        create(userId, "interaction", title, body, payload, null);
    }

    public void createService(
            long userId, String title, String body, String payload, String dedupeKey)
    {
        create(userId, "service", title, body, payload, dedupeKey);
    }

    public record CommunityMessage(
            String id,
            String type,
            String title,
            String body,
            java.time.OffsetDateTime createdAt,
            boolean isRead)
    {
    }
}
