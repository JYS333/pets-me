package com.ruoyi.pets.service.ranking;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetRankingPeriod;
import com.ruoyi.pets.domain.entity.PetRankingSnapshot;
import com.ruoyi.pets.domain.entity.PetCategory;
import com.ruoyi.pets.domain.entity.PetWeeklyStats;
import com.ruoyi.pets.domain.query.PetRankRow;
import com.ruoyi.pets.domain.result.CommunityResponses.LikeState;
import com.ruoyi.pets.domain.result.CommunityResponses.PetPopularity;
import com.ruoyi.pets.domain.result.CommunityResponses.RankingItem;
import com.ruoyi.pets.domain.result.CommunityResponses.RankingView;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.CommunityMutationMapper;
import com.ruoyi.pets.mapper.PetCategoryMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PetRankingPeriodMapper;
import com.ruoyi.pets.mapper.PetRankingSnapshotMapper;
import com.ruoyi.pets.mapper.PetWeeklyStatsMapper;
import com.ruoyi.pets.service.message.MessageService;
import com.ruoyi.pets.support.TimeSupport;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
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
    private final PetCategoryMapper categoryMapper;
    private final PetRankingPeriodMapper periodMapper;
    private final PetRankingSnapshotMapper snapshotMapper;
    private final PetWeeklyStatsMapper weeklyStatsMapper;
    private final CommunityMutationMapper mutationMapper;
    private final MessageService messageService;

    public RankingService(
            PetMapper petMapper,
            PetCategoryMapper categoryMapper,
            PetRankingPeriodMapper periodMapper,
            PetRankingSnapshotMapper snapshotMapper,
            PetWeeklyStatsMapper weeklyStatsMapper,
            CommunityMutationMapper mutationMapper,
            MessageService messageService)
    {
        this.petMapper = petMapper;
        this.categoryMapper = categoryMapper;
        this.periodMapper = periodMapper;
        this.snapshotMapper = snapshotMapper;
        this.weeklyStatsMapper = weeklyStatsMapper;
        this.mutationMapper = mutationMapper;
        this.messageService = messageService;
    }

    public RankingView rankings(String periodType, String categoryL1Id)
    {
        String safeType = PERIOD_TYPES.contains(periodType) ? periodType : "week";
        // 未指定分类时取全站榜（period.category_l1_id = all），避免取到任意分类的空榜批次。
        String scope = categoryL1Id == null || categoryL1Id.isBlank() || "all".equals(categoryL1Id)
                ? "all"
                : categoryL1Id.trim();
        PetRankingPeriod period = periodMapper.selectLatestPublished(safeType, scope);
        if (period == null)
        {
            return new RankingView(safeType, "all".equals(scope) ? "" : scope,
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
        PetWeeklyStats stats = ensureWeeklyStats(petId, weekStart);
        boolean isLiked = viewerId != null
                && mutationMapper.countPetLike(petId, viewerId) > 0;
        return new PetPopularity(
                Long.toString(petId),
                pet.getLikeCount() == null ? 0 : pet.getLikeCount(),
                isLiked,
                stats.getLikeCount() == null ? 0 : stats.getLikeCount(),
                weekStart.toString(),
                weekStart.plusDays(6).toString(),
                weeklyRank(petId),
                TimeSupport.toOffsetDateTime(stats.getUpdatedAt()));
    }

    /**
     * 读取本周统计；本周还没有点赞时不落库返回空值，而是补一行零值统计。
     *
     * <p>「喜爱统计」接口要求 `updatedAt` 必须非空，前端用它展示真实更新时间。</p>
     */
    private PetWeeklyStats ensureWeeklyStats(long petId, LocalDate weekStart)
    {
        PetWeeklyStats stats = weeklyStatsMapper.selectOne(new LambdaQueryWrapper<PetWeeklyStats>()
                .eq(PetWeeklyStats::getPetId, petId)
                .eq(PetWeeklyStats::getWeekStart, weekStart)
                .last("LIMIT 1"));
        if (stats != null)
        {
            return stats;
        }
        PetWeeklyStats created = new PetWeeklyStats();
        created.setPetId(petId);
        created.setWeekStart(weekStart);
        created.setLikeCount(0);
        created.setCreatedAt(LocalDateTime.now());
        created.setUpdatedAt(LocalDateTime.now());
        try
        {
            weeklyStatsMapper.insert(created);
            return created;
        }
        catch (org.springframework.dao.DuplicateKeyException e)
        {
            // 并发点赞刚插入同一行，回读即可。
            PetWeeklyStats existing = weeklyStatsMapper.selectOne(new LambdaQueryWrapper<PetWeeklyStats>()
                    .eq(PetWeeklyStats::getPetId, petId)
                    .eq(PetWeeklyStats::getWeekStart, weekStart)
                    .last("LIMIT 1"));
            return existing == null ? created : existing;
        }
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

    /**
     * 结算上一周期榜单。
     *
     * <p>按一级分类分别生成快照，并额外生成全站榜（category_l1_id=all）；
     * 重复执行按 (period_type, period_start, category_l1_id) 覆盖快照，保证幂等。</p>
     *
     * @param periodType week 或 month
     * @return 本次发布的榜单批次数量
     */
    @Transactional
    public int settlePreviousPeriod(String periodType)
    {
        String safeType = PERIOD_TYPES.contains(periodType) ? periodType : "week";
        LocalDate today = LocalDate.now();
        LocalDate periodStart;
        LocalDate periodEnd;
        if ("week".equals(safeType))
        {
            LocalDate thisMonday = today.with(DayOfWeek.MONDAY);
            periodStart = thisMonday.minusWeeks(1);
            periodEnd = thisMonday.minusDays(1);
        }
        else
        {
            LocalDate firstOfThisMonth = today.withDayOfMonth(1);
            periodStart = firstOfThisMonth.minusMonths(1);
            periodEnd = firstOfThisMonth.minusDays(1);
        }
        if (!periodEnd.isBefore(periodStart))
        {
            // 有效窗口
        }
        else
        {
            throw new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, "周期区间非法");
        }

        List<String> scope = new ArrayList<>();
        scope.add("all");
        categoryMapper.selectList(new LambdaQueryWrapper<PetCategory>()
                        .eq(PetCategory::getLevel, 1)
                        .eq(PetCategory::getEnabled, true)
                        .orderByAsc(PetCategory::getSortOrder))
                .forEach(category -> scope.add(category.getId()));

        int published = 0;
        for (String categoryL1Id : scope)
        {
            List<PetRankRow> rows = petMapper.selectPeriodRank(periodStart, periodEnd, categoryL1Id, 20);
            PetRankingPeriod period = upsertPeriod(safeType, periodStart, periodEnd, categoryL1Id);
            snapshotMapper.delete(new LambdaQueryWrapper<PetRankingSnapshot>()
                    .eq(PetRankingSnapshot::getPeriodId, period.getId()));

            int rankNo = 0;
            int lastLike = Integer.MIN_VALUE;
            int currentRank = 0;
            LocalDateTime now = LocalDateTime.now();
            for (PetRankRow row : rows)
            {
                rankNo++;
                int likeCount = row.getLikeCount() == null ? 0 : row.getLikeCount();
                if (likeCount != lastLike)
                {
                    currentRank = rankNo;
                    lastLike = likeCount;
                }
                PetRankingSnapshot snapshot = new PetRankingSnapshot();
                snapshot.setPeriodId(period.getId());
                snapshot.setRankNo(currentRank);
                snapshot.setPetId(row.getPetId());
                snapshot.setOwnerId(row.getOwnerId());
                snapshot.setNameSnapshot(row.getNameSnapshot());
                snapshot.setCategoryId(row.getCategoryId());
                snapshot.setCategoryNameSnapshot(row.getCategoryNameSnapshot());
                snapshot.setCategoryL1Id(row.getCategoryL1Id());
                snapshot.setCategoryL1NameSnapshot(row.getCategoryL1Name() == null
                        ? row.getCategoryL1Id()
                        : row.getCategoryL1Name());
                snapshot.setPhotoUrl(row.getPhotoUrl() == null ? "" : row.getPhotoUrl());
                snapshot.setLikeCount(likeCount);
                snapshot.setCreatedAt(now);
                snapshot.setUpdatedAt(now);
                snapshotMapper.insert(snapshot);
            }
            period.setStatus("published");
            period.setPublishedAt(now);
            period.setUpdatedAt(now);
            periodMapper.updateById(period);
            published++;
        }
        return published;
    }

    private PetRankingPeriod upsertPeriod(
            String periodType,
            LocalDate periodStart,
            LocalDate periodEnd,
            String categoryL1Id)
    {
        PetRankingPeriod existing = periodMapper.selectOne(new LambdaQueryWrapper<PetRankingPeriod>()
                .eq(PetRankingPeriod::getPeriodType, periodType)
                .eq(PetRankingPeriod::getPeriodStart, periodStart)
                .eq(PetRankingPeriod::getCategoryL1Id, categoryL1Id)
                .last("LIMIT 1"));
        String categoryName = "all".equals(categoryL1Id)
                ? "全部"
                : categoryMapper.selectById(categoryL1Id) == null
                        ? categoryL1Id
                        : categoryMapper.selectById(categoryL1Id).getName();
        if (existing != null)
        {
            existing.setPeriodEnd(periodEnd);
            existing.setCategoryL1NameSnapshot(categoryName);
            return existing;
        }
        PetRankingPeriod period = new PetRankingPeriod();
        period.setPeriodType(periodType);
        period.setPeriodStart(periodStart);
        period.setPeriodEnd(periodEnd);
        period.setCategoryL1Id(categoryL1Id);
        period.setCategoryL1NameSnapshot(categoryName);
        period.setStatus("draft");
        period.setCreatedAt(LocalDateTime.now());
        period.setUpdatedAt(LocalDateTime.now());
        periodMapper.insert(period);
        return period;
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
