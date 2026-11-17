package com.ruoyi.pets.service.ranking;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetRankingPeriod;
import com.ruoyi.pets.domain.entity.PetRankingSnapshot;
import com.ruoyi.pets.domain.entity.PetWeeklyStats;
import com.ruoyi.pets.domain.result.CommunityResponses.LikeState;
import com.ruoyi.pets.domain.result.CommunityResponses.PetPopularity;
import com.ruoyi.pets.domain.result.CommunityResponses.RankingItem;
import com.ruoyi.pets.domain.result.CommunityResponses.RankingView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetRankingPeriodMapper;
import com.ruoyi.pets.mapper.PetRankingSnapshotMapper;
import com.ruoyi.pets.mapper.PetWeeklyStatsMapper;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.support.TimeSupport;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 宠物人气与榜单：点赞计数、周榜统计和已发布榜单读取。
 *
 * <p>榜单展示只读 pet_ranking_snapshots，不依赖分类表和宠物表的实时值（设计文档 §3.5）。</p>
 */
@Service
public class RankingService
{
    private static final Set<String> PERIOD_TYPES = Set.of("week", "month");

    private final PetMapper petMapper;
    private final PetRankingPeriodMapper periodMapper;
    private final PetRankingSnapshotMapper snapshotMapper;
    private final PetWeeklyStatsMapper weeklyStatsMapper;
    private final CommunityMutationMapper mutationMapper;
    private final MessageService messageService;

    public RankingService(
            PetMapper petMapper,
            PetRankingPeriodMapper periodMapper,
            PetRankingSnapshotMapper snapshotMapper,
            PetWeeklyStatsMapper weeklyStatsMapper,
            CommunityMutationMapper mutationMapper,
            MessageService messageService)
    {
        this.petMapper = petMapper;
        this.periodMapper = periodMapper;
        this.snapshotMapper = snapshotMapper;
        this.weeklyStatsMapper = weeklyStatsMapper;
        this.mutationMapper = mutationMapper;
        this.messageService = messageService;
    }

    public RankingView rankings(String periodType, String categoryL1Id)
    {
        String safeType = PERIOD_TYPES.contains(periodType) ? periodType : "week";
        PetRankingPeriod period = periodMapper.selectLatestPublished(safeType, categoryL1Id);
        if (period == null)
        {
            return new RankingView(safeType, categoryL1Id == null ? "" : categoryL1Id,
                    "", "", "", List.of());
        }
        List<RankingItem> items = snapshotMapper.selectList(new LambdaQueryWrapper<PetRankingSnapshot>()
                        .eq(PetRankingSnapshot::getPeriodId, period.getId())
                        .orderByAsc(PetRankingSnapshot::getRankNo))
                .stream()
                .map(snapshot -> new RankingItem(
                        snapshot.getRankNo() == null ? 0 : snapshot.getRankNo(),
                        Long.toString(snapshot.getPetId()),
                        Long.toString(snapshot.getOwnerId()),
                        snapshot.getNameSnapshot(),
                        snapshot.getCategoryId(),
                        snapshot.getCategoryNameSnapshot(),
                        snapshot.getCategoryL1Id(),
                        snapshot.getPhotoUrl() == null ? "" : snapshot.getPhotoUrl(),
                        snapshot.getLikeCount() == null ? 0 : snapshot.getLikeCount()))
                .toList();
        return new RankingView(
                period.getPeriodType(),
                period.getCategoryL1Id() == null ? "" : period.getCategoryL1Id(),
                period.getPeriodStart() == null ? "" : period.getPeriodStart().toString(),
                period.getPeriodEnd() == null ? "" : period.getPeriodEnd().toString(),
                String.valueOf(TimeSupport.toOffsetDateTime(period.getPublishedAt())),
                items);
    }

    public PetPopularity popularity(long petId, Long viewerId)
    {
        Pet pet = requirePet(petId);
        LocalDate weekStart = currentWeekStart();
        int weekly = weeklyCount(petId, weekStart);
        boolean isLiked = viewerId != null
                && mutationMapper.countPetLike(petId, viewerId) > 0;
        return new PetPopularity(
                Long.toString(petId),
                pet.getLikeCount() == null ? 0 : pet.getLikeCount(),
                isLiked,
                weekly,
                weekStart.toString(),
                weeklyRank(petId));
    }

    @Transactional
    public LikeState like(long userId, long petId, boolean liked)
    {
        Pet pet = requirePet(petId);
        if (liked)
        {
            int inserted = mutationMapper.insertPetLike(petId, userId);
            if (inserted > 0)
            {
                mutationMapper.adjustPetLikeCount(petId, 1);
                mutationMapper.adjustWeeklyLikeCount(petId, currentWeekStart(), 1);
                if (!pet.getAdminUserId().equals(userId))
                {
                    messageService.notify(
                            pet.getAdminUserId(),
                            "interaction",
                            "有人喜欢你的宠物",
                            pet.getName() + " 收到一个赞",
                            "pet",
                            petId,
                            null,
                            "pet-like:" + petId + ":" + userId);
                }
            }
        }
        else
        {
            int deleted = mutationMapper.deletePetLike(petId, userId);
            if (deleted > 0)
            {
                mutationMapper.adjustPetLikeCount(petId, -1);
                mutationMapper.adjustWeeklyLikeCount(petId, currentWeekStart(), -1);
            }
        }
        Pet latest = petMapper.selectById(petId);
        return new LikeState(
                liked,
                latest.getLikeCount() == null ? 0 : latest.getLikeCount(),
                weeklyCount(petId, currentWeekStart()));
    }

    /** 周榜起点固定为周一。 */
    public static LocalDate currentWeekStart()
    {
        return LocalDate.now().with(DayOfWeek.MONDAY);
    }

    private Integer weeklyRank(long petId)
    {
        PetRankingPeriod period = periodMapper.selectLatestPublished("week", null);
        if (period == null)
        {
            return null;
        }
        PetRankingSnapshot snapshot = snapshotMapper.selectOne(
                new LambdaQueryWrapper<PetRankingSnapshot>()
                        .eq(PetRankingSnapshot::getPeriodId, period.getId())
                        .eq(PetRankingSnapshot::getPetId, petId)
                        .last("LIMIT 1"));
        return snapshot == null ? null : snapshot.getRankNo();
    }

    private Pet requirePet(long petId)
    {
        Pet pet = petMapper.selectById(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在");
        }
        return pet;
    }

    /** pet_weekly_stats 是联合主键表，统一按条件查询，避免依赖主键顺序。 */
    private int weeklyCount(long petId, LocalDate weekStart)
    {
        PetWeeklyStats stats = weeklyStatsMapper.selectOne(new LambdaQueryWrapper<PetWeeklyStats>()
                .eq(PetWeeklyStats::getPetId, petId)
                .eq(PetWeeklyStats::getWeekStart, weekStart)
                .last("LIMIT 1"));
        return stats == null || stats.getLikeCount() == null ? 0 : stats.getLikeCount();
    }

    /** 供任务服务生成周榜统计时使用。 */
    @Transactional
    public void refreshWeeklyStats(Pet pet, int likeCount)
    {
        LocalDate weekStart = currentWeekStart();
        PetWeeklyStats stats = weeklyStatsMapper.selectOne(new LambdaQueryWrapper<PetWeeklyStats>()
                .eq(PetWeeklyStats::getPetId, pet.getId())
                .eq(PetWeeklyStats::getWeekStart, weekStart)
                .last("LIMIT 1"));
        if (stats == null)
        {
            stats = new PetWeeklyStats();
            stats.setPetId(pet.getId());
            stats.setWeekStart(weekStart);
            stats.setLikeCount(likeCount);
            stats.setCreatedAt(java.time.LocalDateTime.now());
            stats.setUpdatedAt(java.time.LocalDateTime.now());
            weeklyStatsMapper.insert(stats);
        }
        else
        {
            stats.setLikeCount(likeCount);
            stats.setUpdatedAt(java.time.LocalDateTime.now());
            weeklyStatsMapper.updateById(stats);
        }
        long days = ChronoUnit.DAYS.between(weekStart, LocalDate.now());
        if (days < 0)
        {
            throw new PetsBusinessException(PetsErrorCode.INTERNAL_ERROR, "本周统计时间异常");
        }
    }
}
