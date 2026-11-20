package com.ruoyi.pets.service.message;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.entity.Message;
import com.ruoyi.pets.domain.result.CommunityResponses.MessageView;
import com.ruoyi.pets.domain.result.CommunityResponses.Success;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.MessageMapper;
import com.ruoyi.pets.support.TimeSupport;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 站内消息：互动、服务、系统三类统一入 messages 表。
 *
 * <p>服务事件由业务 Service 调用 {@link #notify} 写入，dedupeKey 保证重复事件只落一条；
 * 微信订阅消息由调用方决定是否顺带发送，失败不影响站内消息。</p>
 */
@Service
public class MessageService
{
    private static final Logger LOG = LoggerFactory.getLogger(MessageService.class);

    private static final Set<String> TYPES = Set.of("interaction", "service", "system");
    private static final Set<String> TARGET_TYPES = Set.of(
            "post", "vote", "post_review", "vote_review", "pet", "user", "none");
    private static final int MAX_LIST = 100;

    private final MessageMapper messageMapper;
    private final CommunityMutationMapper mutationMapper;
    private final SubscribeMessagePort subscribeMessagePort;

    public MessageService(
            MessageMapper messageMapper,
            CommunityMutationMapper mutationMapper,
            SubscribeMessagePort subscribeMessagePort)
    {
        this.messageMapper = messageMapper;
        this.mutationMapper = mutationMapper;
        this.subscribeMessagePort = subscribeMessagePort;
    }

    public List<MessageView> list(long userId, String type)
    {
        String normalized = normalizeType(type);
        List<Message> rows = messageMapper.selectList(new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(normalized != null, Message::getMessageType, normalized)
                .orderByDesc(Message::getCreatedAt)
                .orderByDesc(Message::getId)
                .last("LIMIT " + MAX_LIST));
        return rows.stream().map(this::toView).toList();
    }

    @Transactional
    public Success markRead(long userId, String type)
    {
        String normalized = normalizeType(type);
        // 未指定分类时按“全部”处理，与契约 type=all 语义一致。
        mutationMapper.markMessagesRead(userId, normalized);
        return new Success(true);
    }

    /**
     * 写入一条站内消息；dedupeKey 相同且已存在时静默跳过。
     */
    @Transactional
    public void notify(
            long userId,
            String type,
            String title,
            String body,
            String targetType,
            Long targetId,
            String payload,
            String dedupeKey)
    {
        notify(userId, type, title, body, targetType, targetId, payload, dedupeKey, null);
    }

    /**
     * 站内消息 + 可选订阅消息；订阅消息失败不影响站内消息。
     *
     * @param subscribeTemplateKey 订阅模板键，null 表示不发送订阅消息
     */
    public void notify(
            long userId,
            String type,
            String title,
            String body,
            String targetType,
            Long targetId,
            String payload,
            String dedupeKey,
            String subscribeTemplateKey)
    {
        if (type == null || !TYPES.contains(type))
        {
            LOG.warn("忽略未知消息类型 {}", type);
            return;
        }
        String normalizedTarget = targetType != null && TARGET_TYPES.contains(targetType)
                ? targetType
                : "none";
        Message message = new Message();
        message.setUserId(userId);
        message.setMessageType(type);
        message.setTitle(truncate(title, 100));
        message.setBody(truncate(body, 500));
        message.setPayload(payload);
        message.setTargetType(normalizedTarget);
        message.setTargetId("none".equals(normalizedTarget) ? null : targetId);
        message.setDedupeKey(dedupeKey);
        message.setIsRead(false);
        try
        {
            messageMapper.insert(message);
        }
        catch (DuplicateKeyException e)
        {
            LOG.debug("消息已存在，跳过重复写入：{}", dedupeKey);
            return;
        }
        if (subscribeTemplateKey != null)
        {
            boolean sent = subscribeMessagePort.send(
                    userId,
                    subscribeTemplateKey,
                    subscribePage(normalizedTarget, targetId),
                    Map.of("thing1", Map.of("value", truncate(title, 20)),
                            "thing2", Map.of("value", truncate(body, 20))));
            if (!sent)
            {
                LOG.debug("订阅消息未发送：{} {} {}", userId, subscribeTemplateKey, dedupeKey);
            }
        }
    }

    private String subscribePage(String targetType, Long targetId)
    {
        String id = targetId == null ? "" : Long.toString(targetId);
        return switch (targetType)
        {
            case "post" -> "/packages/community/pages/post-detail/index";
            case "vote" -> "/packages/community/pages/vote-detail/index";
            case "post_review" -> "/packages/profile/pages/audit-result/index?contentType=post&contentId=" + id;
            case "vote_review" -> "/packages/profile/pages/audit-result/index?contentType=vote&contentId=" + id;
            case "pet" -> "/packages/pet/pages/detail/index";
            case "user" -> "/packages/profile/pages/user/index";
            default -> "";
        };
    }

    private MessageView toView(Message message)
    {
        return new MessageView(
                Long.toString(message.getId()),
                message.getMessageType(),
                message.getTitle(),
                message.getBody(),
                TimeSupport.toOffsetDateTime(message.getCreatedAt()),
                Boolean.TRUE.equals(message.getIsRead()),
                message.getTargetType(),
                message.getTargetId() == null ? "" : Long.toString(message.getTargetId()));
    }

    private String normalizeType(String type)
    {
        if (type == null || type.isBlank() || "all".equals(type))
        {
            return null;
        }
        return TYPES.contains(type) ? type : null;
    }

    private String truncate(String value, int max)
    {
        if (value == null)
        {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
