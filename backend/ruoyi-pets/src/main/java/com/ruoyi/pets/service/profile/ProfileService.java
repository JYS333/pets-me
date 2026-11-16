package com.ruoyi.pets.service.profile;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.entity.PmUserProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.Stats;
import com.ruoyi.pets.domain.result.CommunityResponses.User;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import java.time.LocalDateTime;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class ProfileService
{
    private final PmUserProfileMapper profileMapper;
    private final PetsProperties properties;

    public ProfileService(PmUserProfileMapper profileMapper, PetsProperties properties)
    {
        this.profileMapper = profileMapper;
        this.properties = properties;
    }

    public PmUserProfile ensureProfile(long userId)
    {
        PmUserProfile existing = profileMapper.selectById(userId);
        if (existing != null)
        {
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        PmUserProfile profile = new PmUserProfile();
        profile.setUserId(userId);
        profile.setNickname("pets-me新用户");
        profile.setAvatarUrl(properties.getProfile().getDefaultAvatarUrl());
        profile.setBio("");
        profile.setPostCount(0);
        profile.setLikeCount(0);
        profile.setCreatedVoteCount(0);
        profile.setCreatedAt(now);
        profile.setUpdatedAt(now);
        try
        {
            profileMapper.insert(profile);
            return profile;
        }
        catch (DuplicateKeyException e)
        {
            return profileMapper.selectById(userId);
        }
    }

    public User getUser(long userId)
    {
        PmUserProfile profile = ensureProfile(userId);
        return new User(
                Long.toString(userId),
                profile.getNickname(),
                profile.getAvatarUrl(),
                profile.getBio(),
                new Stats(
                        value(profile.getPostCount()),
                        value(profile.getLikeCount()),
                        value(profile.getCreatedVoteCount())));
    }

    private long value(Integer value)
    {
        return value == null ? 0 : value;
    }
}
