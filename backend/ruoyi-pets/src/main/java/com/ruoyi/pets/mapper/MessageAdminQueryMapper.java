package com.ruoyi.pets.mapper;

import com.ruoyi.pets.domain.query.AdminMessageRow;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * 管理端站内信查询：消息本体左连收件人资料，避免前端再查一次昵称。
 */
public interface MessageAdminQueryMapper
{
    /**
     * 分页查询消息。
     *
     * @param userId 收件人用户 ID，空表示全部
     * @param messageType interaction/service/system，空表示全部
     * @param isRead 是否已读，null 表示全部
     * @param keyword 标题/正文关键字，空表示不过滤
     * @param offset 偏移量
     * @param limit 每页条数
     */
    List<AdminMessageRow> selectMessages(
            @Param("userId") Long userId,
            @Param("messageType") String messageType,
            @Param("isRead") Boolean isRead,
            @Param("keyword") String keyword,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countMessages(
            @Param("userId") Long userId,
            @Param("messageType") String messageType,
            @Param("isRead") Boolean isRead,
            @Param("keyword") String keyword);

/** 全部小程序账号 ID，供「发送给全部用户」使用。 */
    java.util.List<Long> selectAllUserIds();

    /** 按类型统计总量与未读数（与列表同样的过滤条件）。 */
    java.util.Map<String, Object> selectStats(
            @Param("userId") Long userId,
            @Param("keyword") String keyword);
}
