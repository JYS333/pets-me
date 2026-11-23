package com.ruoyi.pets.service.profile;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.UpdateProfileCommand;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PmUserProfile;
import com.ruoyi.pets.domain.query.PostRow;
import com.ruoyi.pets.domain.query.UserRow;
import com.ruoyi.pets.domain.result.CommunityResponses.PageResult;
import com.ruoyi.pets.domain.result.CommunityResponses.PostView;
import com.ruoyi.pets.domain.result.CommunityResponses.PublicProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.UserProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSearchItem;
import com.ruoyi.pets.domain.result.CommunityResponses.UserStats;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSummary;
import com.ruoyi.pets.domain.result.CommunityResponses.VotePostView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.CommunityQueryMapper;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PetCareMemberMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PmUserFollowMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.service.support.ViewAssembler;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 社区用户资料、统计、公开主页与用户搜索。
 *
 * <p>资料只在用户首次进入社区时创建，公开用户号一次生成后不再变化，用于用户搜索与同名区分。</p>
 */
@Service
public class ProfileService
{
    private static final Logger LOG = LoggerFactory.getLogger(ProfileService.class);

    private static final String USER_NO_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int USER_NO_LENGTH = 8;
    private static final Set<String> BINDING_STATUSES =
            Set.of("available", "already_member", "self", "full");
    private static final int PUBLIC_POST_LIMIT = 8;
    private static final int PUBLIC_PET_LIMIT = 3;
    private static final String REGISTRATION_STATUS_REGISTERED = "registered";
    private static final String REGISTRATION_STATUS_UNREGISTERED = "unregistered";

    private final PmUserProfileMapper profileMapper;
    private final PmUserFollowMapper followMapper;
    private final PetCareMemberMapper memberMapper;
    private final PetMapper petMapper;
    private final MediaFileMapper mediaFileMapper;
    private final CommunityQueryMapper queryMapper;
    private final CommunityMutationMapper mutationMapper;
    private final ViewAssembler assembler;
    private final PetsProperties properties;
    private final ObjectProvider<UserAccountPort> accountPortProvider;
    private final SecureRandom random = new SecureRandom();

    public ProfileService(
            PmUserProfileMapper profileMapper,
            PmUserFollowMapper followMapper,
            PetCareMemberMapper memberMapper,
            PetMapper petMapper,
            MediaFileMapper mediaFileMapper,
            CommunityQueryMapper queryMapper,
            CommunityMutationMapper mutationMapper,
            ViewAssembler assembler,
            PetsProperties properties,
            ObjectProvider<UserAccountPort> accountPortProvider)
    {
        this.profileMapper = profileMapper;
        this.followMapper = followMapper;
        this.memberMapper = memberMapper;
        this.petMapper = petMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.queryMapper = queryMapper;
        this.mutationMapper = mutationMapper;
        this.assembler = assembler;
        this.properties = properties;
        this.accountPortProvider = accountPortProvider;
    }

    // ------------------------------------------------------------------ 资料

    /**
     * 幂等创建资料；公开用户号冲突时重试。
     */
    @Transactional
    public PmUserProfile ensureProfile(long userId)
    {
        PmUserProfile existing = profileMapper.selectById(userId);
        if (existing != null)
        {
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        for (int attempt = 0; attempt < 5; attempt++)
        {
            PmUserProfile profile = new PmUserProfile();
            profile.setUserId(userId);
            profile.setPublicUserNo(randomUserNo());
            profile.setNickname("pets-me新用户");
            profile.setAvatarUrl(properties.getProfile().getDefaultAvatarUrl());
            profile.setBio("");
            profile.setGender(0);
            profile.setIsGenderVisible(false);
            profile.setPostCount(0);
            profile.setLikeCount(0);
            profile.setCreatedVoteCount(0);
            profile.setPetCount(0);
            profile.setFollowerCount(0);
            profile.setFollowingCount(0);
            profile.setCreatedBy(userId);
            profile.setUpdatedBy(userId);
            profile.setCreatedAt(now);
            profile.setUpdatedAt(now);
            try
            {
                profileMapper.insert(profile);
                return profile;
            }
            catch (DuplicateKeyException e)
            {
                PmUserProfile raced = profileMapper.selectById(userId);
                if (raced != null)
                {
                    return raced;
                }
                LOG.debug("公开用户号冲突，重试生成");
            }
        }
        throw new PetsBusinessException(PetsErrorCode.INTERNAL_ERROR, "用户资料创建失败");
    }

    public UserProfile getMe(long userId)
    {
        return toProfile(ensureProfile(userId));
    }

    @Transactional
    public UserProfile updateMe(long userId, UpdateProfileCommand command)
    {
        PmUserProfile profile = ensureProfile(userId);
        LocalDateTime now = LocalDateTime.now();
        if (command.nickname() != null)
        {
            String nickname = command.nickname().trim();
            if (nickname.isEmpty() || nickname.length() > 20)
            {
                throw invalid("昵称长度需为 1-20 字符");
            }
            profile.setNickname(nickname);
        }
        if (command.bio() != null)
        {
            String bio = command.bio().trim();
            if (bio.length() > 60)
            {
                throw invalid("简介最多 60 字符");
            }
            profile.setBio(bio);
        }
        if (command.gender() != null)
        {
            if (command.gender() < 0 || command.gender() > 2)
            {
                throw invalid("性别取值非法");
            }
            profile.setGender(command.gender());
            if (command.gender() == 0)
            {
                profile.setIsGenderVisible(false);
            }
        }
        if (command.isGenderVisible() != null)
        {
            boolean visible = command.isGenderVisible() && profile.getGender() != null && profile.getGender() != 0;
            profile.setIsGenderVisible(visible);
        }
        if (command.birthday() != null)
        {
            profile.setBirthday(command.birthday().isBlank()
                    ? null
                    : LocalDate.parse(command.birthday().trim()));
        }
        if (command.avatarFileId() != null)
        {
            if (command.avatarFileId().isBlank())
            {
                profile.setAvatarUrl("");
            }
            else
            {
                MediaFile file = requireOwnedMedia(userId, command.avatarFileId());
                profile.setAvatarUrl(file.getUrl());
            }
        }
        profile.setUpdatedBy(userId);
        profile.setUpdatedAt(now);
        profileMapper.updateById(profile);
        return toProfile(profile);
    }

    // ------------------------------------------------------------------ 公开主页

    public PublicProfile getPublicProfile(long targetUserId, Long viewerId)
    {
        // 先确认是有效的小程序用户，避免为任意 ID 懒创建资料（数据污染与隐私问题）。
        if (queryMapper.selectActiveUserId(targetUserId) == null)
        {
            throw new PetsBusinessException(PetsErrorCode.USER_NOT_FOUND, "用户不存在");
        }
        PmUserProfile profile = ensureProfile(targetUserId);
        List<Pet> pets = petMapper.selectPublicOwnedPets(targetUserId, PUBLIC_PET_LIMIT);
        List<PostRow> postRows = queryMapper.selectPublicPostsOfUser(targetUserId, viewerId, PUBLIC_POST_LIMIT);
        List<PostRow> voteRows = queryMapper.selectPublicVotesOfUser(targetUserId, viewerId, PUBLIC_POST_LIMIT);
        List<PostView> posts = assembler.toPostViews(postRows, viewerId);
        List<VotePostView> votes = voteRows.stream().map(assembler::toVotePostView).toList();
        boolean isFollowing = viewerId != null
                && !viewerId.equals(targetUserId)
                && mutationMapper.countFollow(viewerId, targetUserId) > 0;

        UserProfile base = toProfile(profile);
        return new PublicProfile(
                base.id(),
                base.publicUserNo(),
                base.nickname(),
                base.avatarUrl(),
                base.bio(),
                base.gender(),
                base.isGenderVisible(),
                base.birthday(),
                base.stats(),
                pets.stream().map(this::toPetSummaryCard).toList(),
                posts,
                votes,
                isFollowing);
    }

    // ------------------------------------------------------------------ 搜索

    public PageResult<UserSearchItem> search(
            String keyword,
            int page,
            int pageSize,
            Long viewerId,
            Long bindingPetId)
    {
        String normalized = keyword == null ? "" : keyword.trim();
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 50);
        List<UserRow> rows = queryMapper.searchUsers(normalized, (safePage - 1) * safeSize, safeSize);
        long total = queryMapper.countSearchUsers(normalized);
        List<UserSearchItem> items = rows.stream()
                .map(row -> toSearchItem(row, viewerId, bindingPetId))
                .toList();
        return PageResult.of(items, safePage, safeSize, total);
    }

    private UserSearchItem toSearchItem(UserRow row, Long viewerId, Long bindingPetId)
    {
        boolean isSelf = viewerId != null && viewerId.equals(row.getUserId());
        String bindingStatus = null;
        if (bindingPetId != null)
        {
            bindingStatus = resolveBindingStatus(bindingPetId, row.getUserId(), isSelf);
        }
        return new UserSearchItem(
                Long.toString(row.getUserId()),
                row.getPublicUserNo(),
                row.getNickname(),
                row.getAvatarUrl() == null ? "" : row.getAvatarUrl(),
                row.getBio() == null ? "" : row.getBio(),
                isSelf,
                bindingStatus);
    }

    private String resolveBindingStatus(Long petId, Long candidateId, boolean isSelf)
    {
        Pet pet = petMapper.selectById(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在");
        }
        if (isSelf || candidateId.equals(pet.getAdminUserId()))
        {
            return "self";
        }
        if (memberMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.ruoyi.pets.domain.entity.PetCareMember>()
                .eq(com.ruoyi.pets.domain.entity.PetCareMember::getPetId, petId)
                .eq(com.ruoyi.pets.domain.entity.PetCareMember::getUserId, candidateId)) > 0)
        {
            return "already_member";
        }
        int memberLimit = pet.getMemberLimit() == null ? 1 : pet.getMemberLimit();
        long memberCount = memberMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.ruoyi.pets.domain.entity.PetCareMember>()
                .eq(com.ruoyi.pets.domain.entity.PetCareMember::getPetId, petId));
        return memberCount >= memberLimit ? "full" : "available";
    }

    // ------------------------------------------------------------------ 统计

    public UserStats stats(long userId)
    {
        PmUserProfile profile = ensureProfile(userId);
        return new UserStats(
                queryMapper.countPublishedPosts(userId),
                queryMapper.sumReceivedLikes(userId),
                queryMapper.countCreatedVotes(userId),
                queryMapper.countParticipatedVotes(userId),
                petMapper.sumOwnedPetLikes(userId),
                profile.getFollowerCount() == null ? 0 : profile.getFollowerCount(),
                profile.getFollowingCount() == null ? 0 : profile.getFollowingCount());
    }

    /** 宠物创建/删除后同步资料上的宠物数（上限 3，由约束兜底）。 */
    @Transactional
    public void syncPetCount(long userId)
    {
        long owned = petMapper.countOwnedPets(userId);
        mutationMapper.updatePetCount(userId, (int) Math.min(owned, 3));
    }

    private UserProfile toProfile(PmUserProfile profile)
    {
        UserAccountPort.AccountInfo account = accountInfo(profile.getUserId());
        boolean registered = profile.getRegisteredAt() != null || account.phoneBound();
        return new UserProfile(
                Long.toString(profile.getUserId()),
                profile.getPublicUserNo(),
                profile.getNickname(),
                profile.getAvatarUrl() == null ? "" : profile.getAvatarUrl(),
                profile.getBio() == null ? "" : profile.getBio(),
                profile.getGender() == null ? 0 : profile.getGender(),
                Boolean.TRUE.equals(profile.getIsGenderVisible()),
                profile.getBirthday() == null ? "" : profile.getBirthday().toString(),
                profile.getCity() == null ? "" : profile.getCity(),
                account.phoneBound(),
                account.phoneMasked(),
                registered ? REGISTRATION_STATUS_REGISTERED : REGISTRATION_STATUS_UNREGISTERED,
                account.accountStatus(),
                timestamp(profile.getCreatedAt()),
                timestamp(profile.getUpdatedAt()),
                new UserStats(
                        profile.getPostCount() == null ? 0 : profile.getPostCount(),
                        profile.getLikeCount() == null ? 0 : profile.getLikeCount(),
                        profile.getCreatedVoteCount() == null ? 0 : profile.getCreatedVoteCount(),
                        queryMapper.countParticipatedVotes(profile.getUserId()),
                        petMapper.sumOwnedPetLikes(profile.getUserId()),
                        profile.getFollowerCount() == null ? 0 : profile.getFollowerCount(),
                        profile.getFollowingCount() == null ? 0 : profile.getFollowingCount()));
    }

    private UserAccountPort.AccountInfo accountInfo(long userId)
    {
        UserAccountPort port = accountPortProvider.getIfAvailable();
        if (port == null)
        {
            return UserAccountPort.AccountInfo.unboundActive();
        }
        try
        {
            UserAccountPort.AccountInfo info = port.describe(userId);
            return info == null ? UserAccountPort.AccountInfo.unboundActive() : info;
        }
        catch (RuntimeException e)
        {
            // 认证域查询失败不能拖垮资料读取；按未绑定处理并告警
            LOG.warn("读取用户认证信息失败, userId={}", userId, e);
            return UserAccountPort.AccountInfo.unboundActive();
        }
    }

    private String timestamp(LocalDateTime value)
    {
        return value == null ? "" : value.toString();
    }

    /**
     * 完成手机号注册时的资料写入：昵称必填，性别与城市选填。
     *
     * <p>昵称、性别、城市来自注册浮层；`registered_at` 只在首次注册时写入，重复调用保持幂等。</p>
     *
     * @param userId 用户 ID
     * @param nickname 昵称，1-20 字符
     * @param gender 性别，0 不公开、1 男、2 女，null 表示不修改（按不公开处理）
     * @param city 城市，可空
     * @return 注册后的完整资料
     */
    @Transactional
    public UserProfile completeRegistration(long userId, String nickname, Integer gender, String city)
    {
        String normalizedNickname = nickname == null ? "" : nickname.trim();
        if (normalizedNickname.isEmpty() || normalizedNickname.length() > 20)
        {
            throw invalid("昵称长度需为 1-20 字符");
        }
        int normalizedGender = gender == null ? 0 : gender;
        if (normalizedGender < 0 || normalizedGender > 2)
        {
            throw invalid("性别取值非法");
        }
        String normalizedCity = city == null ? "" : city.trim();
        if (normalizedCity.length() > 32)
        {
            throw invalid("城市最多 32 字符");
        }

        PmUserProfile profile = ensureProfile(userId);
        LocalDateTime now = LocalDateTime.now();
        profile.setNickname(normalizedNickname);
        profile.setGender(normalizedGender);
        profile.setIsGenderVisible(normalizedGender != 0 && Boolean.TRUE.equals(profile.getIsGenderVisible()));
        profile.setCity(normalizedCity);
        if (profile.getRegisteredAt() == null)
        {
            profile.setRegisteredAt(now);
        }
        profile.setUpdatedBy(userId);
        profile.setUpdatedAt(now);
        profileMapper.updateById(profile);
        return toProfile(profile);
    }

    /** 公开主页的宠物卡片：只给公开摘要字段，详情由宠物接口按权限返回。 */
    private com.ruoyi.pets.domain.result.CommunityResponses.PetSummary toPetSummaryCard(Pet pet)
    {
        PmUserProfile owner = profileMapper.selectById(pet.getAdminUserId());
        return new com.ruoyi.pets.domain.result.CommunityResponses.PetSummary(
                Long.toString(pet.getId()),
                Long.toString(pet.getAdminUserId()),
                owner == null
                        ? null
                        : new UserSummary(
                                Long.toString(owner.getUserId()),
                                owner.getPublicUserNo(),
                                owner.getNickname(),
                                owner.getAvatarUrl() == null ? "" : owner.getAvatarUrl()),
                "visitor",
                0,
                pet.getMemberLimit() == null ? 1 : pet.getMemberLimit(),
                pet.getName(),
                pet.getCategoryId(),
                assembler.categoryRef(pet.getCategoryId(), pet.getCategoryNameSnapshot(),
                        pet.getCategoryL1Id(), null),
                pet.getGender(),
                pet.getBirthday() == null ? "" : pet.getBirthday().toString(),
                pet.getHomeDate() == null ? "" : pet.getHomeDate().toString(),
                Boolean.TRUE.equals(pet.getNeuteredVisible())
                        ? Boolean.valueOf(Boolean.TRUE.equals(pet.getNeutered()))
                        : null,
                Boolean.TRUE.equals(pet.getNeuteredVisible()),
                assembler.readStringList(pet.getPersonality()),
                pet.getIntro() == null ? "" : pet.getIntro(),
                null,
                pet.getAvatarUrl() == null ? "" : pet.getAvatarUrl(),
                List.of(),
                pet.getSortOrder() == null ? 0 : pet.getSortOrder(),
                !Boolean.FALSE.equals(pet.getWallPublic()),
                Boolean.TRUE.equals(pet.getTimelinePublic()),
                com.ruoyi.pets.domain.result.CommunityResponses.CoCarePermissions.visitor());
    }

    private MediaFile requireOwnedMedia(long userId, String fileId)
    {
        Long id = parseId(fileId);
        MediaFile file = mediaFileMapper.selectById(id);
        if (file == null || !userIdEquals(file.getOwnerUserId(), userId))
        {
            throw invalid("头像文件无效");
        }
        if (!"published".equals(file.getStatus()))
        {
            mutationMapper.publishMedia(id);
            file.setStatus("published");
        }
        return file;
    }

    private boolean userIdEquals(Long left, long right)
    {
        return left != null && left == right;
    }

    private Long parseId(String value)
    {
        try
        {
            return Long.parseLong(value.trim());
        }
        catch (RuntimeException e)
        {
            throw invalid("ID 格式非法");
        }
    }

    private String randomUserNo()
    {
        StringBuilder builder = new StringBuilder(USER_NO_LENGTH);
        for (int index = 0; index < USER_NO_LENGTH; index++)
        {
            builder.append(USER_NO_ALPHABET.charAt(random.nextInt(USER_NO_ALPHABET.length())));
        }
        return builder.toString();
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
    }
}
