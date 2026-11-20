package com.ruoyi.pets.service.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.pets.domain.entity.MediaFile;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetCareMember;
import com.ruoyi.pets.domain.entity.PetCareRecord;
import com.ruoyi.pets.domain.entity.PetPhoto;
import com.ruoyi.pets.domain.entity.PetPhotoWall;
import com.ruoyi.pets.domain.entity.PetTimelineEvent;
import com.ruoyi.pets.domain.entity.PetTimelinePhoto;
import com.ruoyi.pets.domain.entity.PmUserProfile;
import com.ruoyi.pets.domain.entity.Post;
import com.ruoyi.pets.domain.entity.PostImage;
import com.ruoyi.pets.domain.entity.PostPet;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.domain.entity.VoteOption;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminCareRecord;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminImage;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminMedia;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminMember;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPet;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPetDetail;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPetRef;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPhotoWall;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPost;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminTimelineEvent;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminUserRef;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminVote;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminVoteOption;
import com.ruoyi.pets.mapper.MediaFileMapper;
import com.ruoyi.pets.mapper.PetCareMemberMapper;
import com.ruoyi.pets.mapper.PetCareRecordMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetPhotoMapper;
import com.ruoyi.pets.mapper.PetPhotoWallMapper;
import com.ruoyi.pets.mapper.PetTimelineEventMapper;
import com.ruoyi.pets.mapper.PetTimelinePhotoMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.mapper.PostImageMapper;
import com.ruoyi.pets.mapper.PostMapper;
import com.ruoyi.pets.mapper.PostPetMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.mapper.VoteOptionMapper;
import com.ruoyi.pets.support.TimeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 管理端内容查看：帖子/投票（含图片、作者、关联宠物、选项）、宠物详情、媒体文件。
 *
 * <p>读取一律批量补齐关联数据（一次 IN 查询），不做逐行 N+1；写入沿用既有
 * {@code PetCommunityAdminController} 与 {@code PetCommunityModerationController}，这里只管「看」。</p>
 */
@Service
public class AdminContentService
{
    private final PostMapper postMapper;
    private final PostImageMapper postImageMapper;
    private final PostPetMapper postPetMapper;
    private final PetMapper petMapper;
    private final PetPhotoMapper petPhotoMapper;
    private final PetPhotoWallMapper petPhotoWallMapper;
    private final PetCareRecordMapper careRecordMapper;
    private final PetCareMemberMapper careMemberMapper;
    private final PetTimelineEventMapper timelineEventMapper;
    private final PetTimelinePhotoMapper timelinePhotoMapper;
    private final VoteMapper voteMapper;
    private final VoteOptionMapper voteOptionMapper;
    private final MediaFileMapper mediaFileMapper;
    private final PmUserProfileMapper profileMapper;

    public AdminContentService(
            PostMapper postMapper,
            PostImageMapper postImageMapper,
            PostPetMapper postPetMapper,
            PetMapper petMapper,
            PetPhotoMapper petPhotoMapper,
            PetPhotoWallMapper petPhotoWallMapper,
            PetCareRecordMapper careRecordMapper,
            PetCareMemberMapper careMemberMapper,
            PetTimelineEventMapper timelineEventMapper,
            PetTimelinePhotoMapper timelinePhotoMapper,
            VoteMapper voteMapper,
            VoteOptionMapper voteOptionMapper,
            MediaFileMapper mediaFileMapper,
            PmUserProfileMapper profileMapper)
    {
        this.postMapper = postMapper;
        this.postImageMapper = postImageMapper;
        this.postPetMapper = postPetMapper;
        this.petMapper = petMapper;
        this.petPhotoMapper = petPhotoMapper;
        this.petPhotoWallMapper = petPhotoWallMapper;
        this.careRecordMapper = careRecordMapper;
        this.careMemberMapper = careMemberMapper;
        this.timelineEventMapper = timelineEventMapper;
        this.timelinePhotoMapper = timelinePhotoMapper;
        this.voteMapper = voteMapper;
        this.voteOptionMapper = voteOptionMapper;
        this.mediaFileMapper = mediaFileMapper;
        this.profileMapper = profileMapper;
    }

    // ------------------------------------------------------------------ 帖子

    /**
     * 帖子/投票列表：分页由调用方（管理端 PageHelper）控制，这里只做条件与聚合。
     */
    public List<AdminPost> posts(String keyword, String reviewStatus, String cardType, Long provinceId)
    {
        QueryWrapper<Post> query = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank())
        {
            String value = keyword.trim();
            query.and(wrapper -> wrapper.like("content", value)
                    .or().like("CAST(id AS CHAR)", value)
                    .or().like("CAST(user_id AS CHAR)", value));
        }
        if (reviewStatus != null && !reviewStatus.isBlank())
        {
            query.eq("review_status", reviewStatus.trim());
        }
        if (cardType != null && !cardType.isBlank())
        {
            query.eq("card_type", cardType.trim());
        }
        if (provinceId != null)
        {
            query.eq("province_id", provinceId);
        }
        query.orderByDesc("id");
        List<Post> posts = postMapper.selectList(query);
        return enrich(posts);
    }

    public AdminPost post(long postId)
    {
        Post post = postMapper.selectById(postId);
        return post == null ? null : enrich(List.of(post)).get(0);
    }

    /** 用户管理页：查看该用户发布的全部帖子与投票，不按审核状态隐藏。 */
    public List<AdminPost> postsOfUser(long userId)
    {
        List<Post> posts = postMapper.selectList(new QueryWrapper<Post>()
                .eq("user_id", userId)
                .orderByDesc("id"));
        return enrich(posts);
    }

    /** 帖子删除：级联清理图片、关联宠物、投票与选票，并回收媒体引用。 */
    public void deletePost(long postId)
    {
        postImageMapper.delete(new LambdaQueryWrapper<PostImage>().eq(PostImage::getPostId, postId));
        postPetMapper.delete(new LambdaQueryWrapper<PostPet>().eq(PostPet::getPostId, postId));
        List<Vote> votes = voteMapper.selectList(new LambdaQueryWrapper<Vote>().eq(Vote::getPostId, postId));
        for (Vote vote : votes)
        {
            voteOptionMapper.delete(new LambdaQueryWrapper<VoteOption>().eq(VoteOption::getVoteId, vote.getId()));
            voteMapper.deleteById(vote.getId());
        }
        postMapper.deleteById(postId);
    }

    private List<AdminPost> enrich(List<Post> posts)
    {
        if (posts.isEmpty())
        {
            return List.of();
        }
        List<Long> postIds = posts.stream().map(Post::getId).toList();
        Map<Long, List<PostImage>> imagesByPost = new HashMap<>();
        for (PostImage image : postImageMapper.selectList(new LambdaQueryWrapper<PostImage>()
                .in(PostImage::getPostId, postIds)
                .orderByAsc(PostImage::getSortOrder, PostImage::getId)))
        {
            imagesByPost.computeIfAbsent(image.getPostId(), key -> new ArrayList<>()).add(image);
        }

        Map<Long, List<Long>> petIdsByPost = new LinkedHashMap<>();
        for (PostPet row : postPetMapper.selectList(new LambdaQueryWrapper<PostPet>()
                .in(PostPet::getPostId, postIds)
                .orderByAsc(PostPet::getSortOrder)))
        {
            petIdsByPost.computeIfAbsent(row.getPostId(), key -> new ArrayList<>()).add(row.getPetId());
        }
        Map<Long, Pet> petsById = new HashMap<>();
        List<Long> allPetIds = petIdsByPost.values().stream().flatMap(List::stream).distinct().toList();
        if (!allPetIds.isEmpty())
        {
            petMapper.selectBatchIds(allPetIds).forEach(pet -> petsById.put(pet.getId(), pet));
        }

        Map<Long, Vote> voteByPost = new HashMap<>();
        for (Vote vote : voteMapper.selectList(new LambdaQueryWrapper<Vote>().in(Vote::getPostId, postIds)))
        {
            voteByPost.put(vote.getPostId(), vote);
        }
        Map<Long, List<VoteOption>> optionsByVote = new HashMap<>();
        if (!voteByPost.isEmpty())
        {
            for (VoteOption option : voteOptionMapper.selectList(new LambdaQueryWrapper<VoteOption>()
                    .in(VoteOption::getVoteId, voteByPost.values().stream().map(Vote::getId).toList())
                    .orderByAsc(VoteOption::getSortOrder, VoteOption::getId)))
            {
                optionsByVote.computeIfAbsent(option.getVoteId(), key -> new ArrayList<>()).add(option);
            }
        }

        Map<Long, PmUserProfile> profiles = profilesOf(posts.stream().map(Post::getUserId).toList());

        List<AdminPost> views = new ArrayList<>(posts.size());
        for (Post post : posts)
        {
            List<AdminImage> images = imagesByPost.getOrDefault(post.getId(), List.of()).stream()
                    .map(image -> new AdminImage(
                            image.getMediaFileId() == null ? "" : image.getMediaFileId().toString(),
                            image.getImageUrl(),
                            image.getWidth() == null ? 0 : image.getWidth(),
                            image.getHeight() == null ? 0 : image.getHeight(),
                            image.getSortOrder() == null ? 0 : image.getSortOrder()))
                    .toList();
            List<AdminPetRef> petRefs = petIdsByPost.getOrDefault(post.getId(), List.of()).stream()
                    .map(petsById::get)
                    .filter(java.util.Objects::nonNull)
                    .map(pet -> new AdminPetRef(
                            pet.getId().toString(),
                            pet.getName(),
                            pet.getAvatarUrl() == null ? "" : pet.getAvatarUrl(),
                            pet.getCategoryNameSnapshot() == null ? "" : pet.getCategoryNameSnapshot(),
                            pet.getCategoryL1Id() == null ? "" : pet.getCategoryL1Id()))
                    .toList();
            Vote vote = voteByPost.get(post.getId());
            AdminVote voteView = vote == null ? null : new AdminVote(
                    vote.getId().toString(),
                    vote.getQuestion(),
                    vote.getStatus(),
                    vote.getTotalVotes() == null ? 0 : vote.getTotalVotes(),
                    TimeSupport.toOffsetDateTime(vote.getDeadlineAt()),
                    TimeSupport.toOffsetDateTime(vote.getClosedAt()),
                    optionsByVote.getOrDefault(vote.getId(), List.of()).stream()
                            .map(option -> new AdminVoteOption(
                                    option.getId().toString(),
                                    option.getText(),
                                    option.getImageUrl() == null ? "" : option.getImageUrl(),
                                    option.getVoteCount() == null ? 0 : option.getVoteCount(),
                                    option.getSortOrder() == null ? 0 : option.getSortOrder()))
                            .toList());

            views.add(new AdminPost(
                    post.getId().toString(),
                    post.getCardType(),
                    post.getContent() == null ? "" : post.getContent(),
                    post.getCoverUrl() == null ? "" : post.getCoverUrl(),
                    post.getReviewStatus(),
                    post.getCategoryL1Id() == null ? "" : post.getCategoryL1Id(),
                    post.getProvinceId() == null ? "" : post.getProvinceId().toString(),
                    post.getProvinceName() == null ? "" : post.getProvinceName(),
                    post.getPetId() == null ? "" : post.getPetId().toString(),
                    userRef(post.getUserId(), profiles),
                    post.getLikeCount() == null ? 0 : post.getLikeCount(),
                    images,
                    petRefs,
                    voteView,
                    TimeSupport.toOffsetDateTime(post.getCreatedAt()),
                    TimeSupport.toOffsetDateTime(post.getPublishedAt())));
        }
        return views;
    }

    // ------------------------------------------------------------------ 宠物

    public List<AdminPet> pets(String keyword, String visibility, String status)
    {
        return pets(keyword, visibility, status, null);
    }

    /** 用户管理页：查看该用户作为主管理员的宠物。 */
    public List<AdminPet> petsOfOwner(long userId)
    {
        return pets(null, null, null, userId);
    }

    private List<AdminPet> pets(String keyword, String visibility, String status, Long adminUserId)
    {
        QueryWrapper<Pet> query = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank())
        {
            String value = keyword.trim();
            query.and(wrapper -> wrapper.like("name", value)
                    .or().like("CAST(id AS CHAR)", value)
                    .or().like("CAST(admin_user_id AS CHAR)", value));
        }
        if (visibility != null && !visibility.isBlank())
        {
            query.eq("visibility", visibility.trim());
        }
        if (status != null && !status.isBlank())
        {
            query.eq("status", status.trim());
        }
        if (adminUserId != null)
        {
            query.eq("admin_user_id", adminUserId);
        }
        query.orderByDesc("id");
        List<Pet> pets = petMapper.selectList(query);
        if (pets.isEmpty())
        {
            return List.of();
        }
        Map<Long, Integer> photoCounts = new HashMap<>();
        for (PetPhoto photo : petPhotoMapper.selectList(new LambdaQueryWrapper<PetPhoto>()
                .in(PetPhoto::getPetId, pets.stream().map(Pet::getId).toList())))
        {
            photoCounts.merge(photo.getPetId(), 1, Integer::sum);
        }
        Map<Long, PmUserProfile> profiles = profilesOf(pets.stream().map(Pet::getAdminUserId).toList());

        List<AdminPet> views = new ArrayList<>(pets.size());
        for (Pet pet : pets)
        {
            PmUserProfile owner = profiles.get(pet.getAdminUserId());
            views.add(new AdminPet(
                    pet.getId().toString(),
                    pet.getAdminUserId() == null ? "" : pet.getAdminUserId().toString(),
                    owner == null ? "" : owner.getNickname(),
                    pet.getName(),
                    pet.getCategoryId() == null ? "" : pet.getCategoryId(),
                    pet.getCategoryNameSnapshot() == null ? "" : pet.getCategoryNameSnapshot(),
                    pet.getCategoryL1Id() == null ? "" : pet.getCategoryL1Id(),
                    pet.getGender() == null ? "" : pet.getGender(),
                    pet.getNeutered(),
                    pet.getNeuteredVisible(),
                    pet.getWallPublic(),
                    pet.getVisibility() == null ? "" : pet.getVisibility(),
                    pet.getLikeCount() == null ? 0 : pet.getLikeCount(),
                    pet.getMbtiTypeCode() == null ? "" : pet.getMbtiTypeCode(),
                    pet.getAvatarUrl() == null ? "" : pet.getAvatarUrl(),
                    photoCounts.getOrDefault(pet.getId(), 0),
                    pet.getTimelinePublic(),
                    pet.getStatus() == null ? "" : pet.getStatus(),
                    TimeSupport.toOffsetDateTime(pet.getCreatedAt())));
        }
        return views;
    }

    public AdminPetDetail petDetail(long petId)
    {
        Pet pet = petMapper.selectById(petId);
        if (pet == null)
        {
            return null;
        }
        AdminPet petView = toPetView(pet);

        List<AdminImage> photos = petPhotoMapper.selectList(new LambdaQueryWrapper<PetPhoto>()
                        .eq(PetPhoto::getPetId, petId)
                        .orderByAsc(PetPhoto::getSortOrder, PetPhoto::getId))
                .stream()
                .map(photo -> new AdminImage(
                        photo.getMediaFileId() == null ? "" : photo.getMediaFileId().toString(),
                        photo.getUrl(),
                        photo.getWidth() == null ? 0 : photo.getWidth(),
                        photo.getHeight() == null ? 0 : photo.getHeight(),
                        photo.getSortOrder() == null ? 0 : photo.getSortOrder()))
                .toList();

        PetPhotoWall wallRow = petPhotoWallMapper.selectById(petId);
        AdminPhotoWall wall = wallRow == null ? null : new AdminPhotoWall(
                wallRow.getLayoutId(),
                wallRow.getMode(),
                readIdList(wallRow.getPhotoIds()),
                wallRow.getSinglePhotoId() == null ? "" : wallRow.getSinglePhotoId().toString(),
                wallRow.getGap() == null ? 0 : wallRow.getGap());

        List<AdminCareRecord> careRecords = careRecordMapper.selectList(new LambdaQueryWrapper<PetCareRecord>()
                        .eq(PetCareRecord::getPetId, petId)
                        .orderByDesc(PetCareRecord::getHappenedAt, PetCareRecord::getId))
                .stream()
                .map(record -> new AdminCareRecord(
                        record.getId().toString(),
                        record.getType(),
                        record.getTitle(),
                        record.getProductName() == null ? "" : record.getProductName(),
                        record.getHappenedAt() == null ? "" : record.getHappenedAt().toString(),
                        record.getNextDueAt() == null ? "" : record.getNextDueAt().toString(),
                        TimeSupport.toOffsetDateTime(record.getCreatedAt())))
                .toList();

        List<PetTimelineEvent> events = timelineEventMapper.selectList(new LambdaQueryWrapper<PetTimelineEvent>()
                .eq(PetTimelineEvent::getPetId, petId)
                .orderByDesc(PetTimelineEvent::getOccurredAt, PetTimelineEvent::getId));
        Map<Long, List<PetTimelinePhoto>> photosByEvent = new HashMap<>();
        if (!events.isEmpty())
        {
            for (PetTimelinePhoto photo : timelinePhotoMapper.selectList(new LambdaQueryWrapper<PetTimelinePhoto>()
                    .in(PetTimelinePhoto::getTimelineEventId, events.stream().map(PetTimelineEvent::getId).toList())
                    .orderByAsc(PetTimelinePhoto::getSortOrder, PetTimelinePhoto::getId)))
            {
                photosByEvent.computeIfAbsent(photo.getTimelineEventId(), key -> new ArrayList<>()).add(photo);
            }
        }
        Map<Long, PmUserProfile> eventAuthors = profilesOf(
                events.stream().map(PetTimelineEvent::getCreatedBy).filter(java.util.Objects::nonNull).toList());
        List<AdminTimelineEvent> timeline = events.stream()
                .map(event -> new AdminTimelineEvent(
                        event.getId().toString(),
                        event.getTitle(),
                        event.getBody() == null ? "" : event.getBody(),
                        TimeSupport.toOffsetDateTime(event.getOccurredAt()),
                        event.getVisibility(),
                        event.getOrigin(),
                        event.getCareType() == null ? "" : event.getCareType(),
                        photosByEvent.getOrDefault(event.getId(), List.of()).stream()
                                .map(photo -> new AdminImage(
                                        photo.getMediaFileId() == null ? "" : photo.getMediaFileId().toString(),
                                        photo.getUrl(),
                                        photo.getWidth() == null ? 0 : photo.getWidth(),
                                        photo.getHeight() == null ? 0 : photo.getHeight(),
                                        photo.getSortOrder() == null ? 0 : photo.getSortOrder()))
                                .toList(),
                        event.getCreatedBy() == null ? ""
                                : eventAuthors.getOrDefault(event.getCreatedBy(), new PmUserProfile()).getNickname(),
                        TimeSupport.toOffsetDateTime(event.getCreatedAt())))
                .toList();

        List<PetCareMember> memberRows = careMemberMapper.selectList(new LambdaQueryWrapper<PetCareMember>()
                .eq(PetCareMember::getPetId, petId)
                .orderByAsc(PetCareMember::getSlotNo));
        Map<Long, PmUserProfile> memberProfiles = profilesOf(
                memberRows.stream().map(PetCareMember::getUserId).toList());
        List<AdminMember> members = memberRows.stream()
                .map(member -> {
                    PmUserProfile profile = memberProfiles.get(member.getUserId());
                    return new AdminMember(
                            member.getId().toString(),
                            member.getUserId().toString(),
                            profile == null ? "" : profile.getNickname(),
                            profile == null ? "" : profile.getPublicUserNo(),
                            member.getSlotNo() == null ? 0 : member.getSlotNo(),
                            TimeSupport.toOffsetDateTime(member.getJoinedAt()));
                })
                .toList();

        return new AdminPetDetail(petView, photos, wall, careRecords, timeline, members);
    }

    private AdminPet toPetView(Pet pet)
    {
        PmUserProfile owner = pet.getAdminUserId() == null ? null : profileMapper.selectById(pet.getAdminUserId());
        int photoCount = petPhotoMapper.selectList(new LambdaQueryWrapper<PetPhoto>()
                .eq(PetPhoto::getPetId, pet.getId())).size();
        return new AdminPet(
                pet.getId().toString(),
                pet.getAdminUserId() == null ? "" : pet.getAdminUserId().toString(),
                owner == null ? "" : owner.getNickname(),
                pet.getName(),
                pet.getCategoryId() == null ? "" : pet.getCategoryId(),
                pet.getCategoryNameSnapshot() == null ? "" : pet.getCategoryNameSnapshot(),
                pet.getCategoryL1Id() == null ? "" : pet.getCategoryL1Id(),
                pet.getGender() == null ? "" : pet.getGender(),
                pet.getNeutered(),
                pet.getNeuteredVisible(),
                pet.getWallPublic(),
                pet.getVisibility() == null ? "" : pet.getVisibility(),
                pet.getLikeCount() == null ? 0 : pet.getLikeCount(),
                pet.getMbtiTypeCode() == null ? "" : pet.getMbtiTypeCode(),
                pet.getAvatarUrl() == null ? "" : pet.getAvatarUrl(),
                photoCount,
                pet.getTimelinePublic(),
                pet.getStatus() == null ? "" : pet.getStatus(),
                TimeSupport.toOffsetDateTime(pet.getCreatedAt()));
    }

    // ------------------------------------------------------------------ 媒体

    public List<AdminMedia> media(String status, String mime)
    {
        QueryWrapper<MediaFile> query = new QueryWrapper<>();
        if (status != null && !status.isBlank())
        {
            query.eq("status", status.trim());
        }
        if (mime != null && !mime.isBlank())
        {
            query.like("mime", mime.trim());
        }
        query.orderByDesc("id");
        List<MediaFile> files = mediaFileMapper.selectList(query);
        Map<Long, PmUserProfile> profiles = profilesOf(
                files.stream().map(MediaFile::getOwnerUserId).filter(java.util.Objects::nonNull).toList());
        return files.stream()
                .map(file -> new AdminMedia(
                        file.getId().toString(),
                        file.getOwnerUserId() == null ? "" : file.getOwnerUserId().toString(),
                        file.getOwnerUserId() == null ? ""
                                : profiles.getOrDefault(file.getOwnerUserId(), new PmUserProfile()).getNickname(),
                        file.getUrl(),
                        file.getMime(),
                        file.getSize() == null ? 0L : file.getSize(),
                        file.getWidth(),
                        file.getHeight(),
                        file.getStatus(),
                        file.getStorageType(),
                        TimeSupport.toOffsetDateTime(file.getCreatedAt()),
                        TimeSupport.toOffsetDateTime(file.getExpiresAt())))
                .toList();
    }

    // ------------------------------------------------------------- 内部方法

    private Map<Long, PmUserProfile> profilesOf(Collection<Long> userIds)
    {
        List<Long> ids = userIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty())
        {
            return Map.of();
        }
        Map<Long, PmUserProfile> profiles = new HashMap<>();
        profileMapper.selectBatchIds(ids).forEach(profile -> profiles.put(profile.getUserId(), profile));
        return profiles;
    }

    private AdminUserRef userRef(Long userId, Map<Long, PmUserProfile> profiles)
    {
        if (userId == null)
        {
            return null;
        }
        PmUserProfile profile = profiles.get(userId);
        return new AdminUserRef(
                userId.toString(),
                profile == null ? "" : profile.getNickname(),
                profile == null ? "" : profile.getPublicUserNo(),
                profile == null || profile.getAvatarUrl() == null ? "" : profile.getAvatarUrl());
    }

    private List<String> readIdList(String json)
    {
        List<String> ids = new ArrayList<>();
        if (json == null || json.isBlank())
        {
            return ids;
        }
        for (String part : json.replace("[", "").replace("]", "").replace("\"", "").split(","))
        {
            String value = part.trim();
            if (!value.isEmpty())
            {
                ids.add(value);
            }
        }
        return ids;
    }
}
