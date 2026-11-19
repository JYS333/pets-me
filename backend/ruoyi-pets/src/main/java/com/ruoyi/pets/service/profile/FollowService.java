package com.ruoyi.pets.service.profile;

import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.query.UserRow;
import com.ruoyi.pets.domain.result.CommunityResponses.FollowState;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSummary;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.CommunityQueryMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户关注关系：写关系与计数在同一事务，重复关注/取关保持幂等。
 */
@Service
public class FollowService
{
    private final CommunityMutationMapper mutationMapper;
    private final CommunityQueryMapper queryMapper;
    private final PmUserProfileMapper profileMapper;

    public FollowService(
            CommunityMutationMapper mutationMapper,
            CommunityQueryMapper queryMapper,
            PmUserProfileMapper profileMapper)
    {
        this.mutationMapper = mutationMapper;
        this.queryMapper = queryMapper;
        this.profileMapper = profileMapper;
    }

    @Transactional
    public FollowState follow(long userId, long targetUserId)
    {
        if (userId == targetUserId)
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "不能关注自己");
        }
        var target = profileMapper.selectById(targetUserId);
        if (target == null)
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "用户不存在");
        }
        int created = mutationMapper.insertFollow(userId, targetUserId);
        if (created > 0)
        {
            mutationMapper.adjustFollowerCount(targetUserId, 1);
            mutationMapper.adjustFollowingCount(userId, 1);
        }
        long followerCount = queryMapper.countFollowers(targetUserId);
        return new FollowState(true, followerCount);
    }

    @Transactional
    public FollowState unfollow(long userId, long targetUserId)
    {
        int deleted = mutationMapper.deleteFollow(userId, targetUserId);
        if (deleted > 0)
        {
            mutationMapper.adjustFollowerCount(targetUserId, -1);
            mutationMapper.adjustFollowingCount(userId, -1);
        }
        long followerCount = queryMapper.countFollowers(targetUserId);
        return new FollowState(false, followerCount);
    }

    public PageResult<UserSummary> followers(long targetUserId, int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 50);
        List<UserRow> rows = queryMapper.selectFollowers(
                targetUserId, (safePage - 1) * safeSize, safeSize);
        long total = queryMapper.countFollowers(targetUserId);
        return PageResult.of(rows.stream().map(this::toSummary).toList(), safePage, safeSize, total);
    }

    public PageResult<UserSummary> following(long targetUserId, int page, int pageSize)
    {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 50);
        List<UserRow> rows = queryMapper.selectFollowing(
                targetUserId, (safePage - 1) * safeSize, safeSize);
        long total = queryMapper.countFollowing(targetUserId);
        return PageResult.of(rows.stream().map(this::toSummary).toList(), safePage, safeSize, total);
    }

    private UserSummary toSummary(UserRow row)
    {
        return new UserSummary(
                Long.toString(row.getUserId()),
                row.getPublicUserNo(),
                row.getNickname(),
                row.getAvatarUrl() == null ? "" : row.getAvatarUrl());
    }
}
