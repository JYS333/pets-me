package com.ruoyi.pets.mapper;

import com.ruoyi.pets.domain.query.RegisteredUserRow;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * 管理端注册用户查询：认证域账号 + 社区资料 + 手机号密文的聚合读模型。
 *
 * <p>SQL 位于 resources/mapper/pets/RegisteredUserMapper.xml；只读，不写业务表。</p>
 */
public interface RegisteredUserQueryMapper
{
    /**
     * 分页查询注册用户。
     *
     * @param keyword 昵称/公开用户号关键字，空表示不过滤
     * @param phoneHash 手机号 HMAC 索引：关键字是完整手机号时由服务层换算，用于精确命中手机号
     * @param cityKeyword 城市关键字，空表示不过滤
     * @param registered 注册状态：`registered`/`unregistered`，空表示全部
     * @param accountStatus `active`/`disabled`，空表示全部
     * @param offset 偏移量
     * @param limit 每页条数
     */
    List<RegisteredUserRow> selectRegisteredUsers(
            @Param("keyword") String keyword,
            @Param("phoneHash") String phoneHash,
            @Param("cityKeyword") String cityKeyword,
            @Param("registered") String registered,
            @Param("accountStatus") String accountStatus,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countRegisteredUsers(
            @Param("keyword") String keyword,
            @Param("phoneHash") String phoneHash,
            @Param("cityKeyword") String cityKeyword,
            @Param("registered") String registered,
            @Param("accountStatus") String accountStatus);

    RegisteredUserRow selectRegisteredUser(@Param("userId") long userId);
}
