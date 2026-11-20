package com.ruoyi.pets.service.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.entity.AuditTask;
import com.ruoyi.pets.domain.entity.PmPhoneWhitelist;
import com.ruoyi.pets.domain.entity.PmRegion;
import com.ruoyi.pets.domain.entity.Report;
import com.ruoyi.pets.domain.entity.Vote;
import com.ruoyi.pets.domain.entity.VoteOption;
import com.ruoyi.pets.domain.excel.AdminContentExcel.AuditTaskRow;
import com.ruoyi.pets.domain.excel.AdminContentExcel.MediaRow;
import com.ruoyi.pets.domain.excel.AdminContentExcel.PetRow;
import com.ruoyi.pets.domain.excel.AdminContentExcel.PhoneWhitelistRow;
import com.ruoyi.pets.domain.excel.AdminContentExcel.PostRow;
import com.ruoyi.pets.domain.excel.AdminContentExcel.RegionRow;
import com.ruoyi.pets.domain.excel.AdminContentExcel.ReportRow;
import com.ruoyi.pets.domain.excel.AdminContentExcel.VoteRow;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminMedia;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPet;
import com.ruoyi.pets.domain.result.AdminContentResponses.AdminPost;
import com.ruoyi.pets.domain.result.RegisteredUserView;
import com.ruoyi.pets.mapper.AuditTaskMapper;
import com.ruoyi.pets.mapper.PmPhoneWhitelistMapper;
import com.ruoyi.pets.mapper.ReportMapper;
import com.ruoyi.pets.mapper.VoteMapper;
import com.ruoyi.pets.mapper.VoteOptionMapper;
import com.ruoyi.pets.service.profile.RegisteredUserService;
import com.ruoyi.pets.service.region.RegionService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 管理端导出：把「页面上能看到的表」转成 Excel 行。
 *
 * <p>导出字段与列表列一致；手机号一律导出脱敏值，不导出密文或明文。
 * 数据量大时按调用方传入的筛选条件全量取（不分页），由前端控制操作时机。</p>
 */
@Service
public class AdminExportService
{
    private final AdminContentService contentService;
    private final RegisteredUserService registeredUserService;
    private final RegionService regionService;
    private final AuditTaskMapper auditTaskMapper;
    private final ReportMapper reportMapper;
    private final VoteMapper voteMapper;
    private final VoteOptionMapper voteOptionMapper;
    private final PmPhoneWhitelistMapper phoneWhitelistMapper;

    public AdminExportService(
            AdminContentService contentService,
            RegisteredUserService registeredUserService,
            RegionService regionService,
            AuditTaskMapper auditTaskMapper,
            ReportMapper reportMapper,
            VoteMapper voteMapper,
            VoteOptionMapper voteOptionMapper,
            PmPhoneWhitelistMapper phoneWhitelistMapper)
    {
        this.contentService = contentService;
        this.registeredUserService = registeredUserService;
        this.regionService = regionService;
        this.auditTaskMapper = auditTaskMapper;
        this.reportMapper = reportMapper;
        this.voteMapper = voteMapper;
        this.voteOptionMapper = voteOptionMapper;
        this.phoneWhitelistMapper = phoneWhitelistMapper;
    }

    public List<PostRow> posts(String keyword, String reviewStatus, String cardType, Long provinceId)
    {
        List<PostRow> rows = new ArrayList<>();
        for (AdminPost post : contentService.posts(keyword, reviewStatus, cardType, provinceId))
        {
            PostRow row = new PostRow();
            row.setId(post.id());
            row.setCardType(post.cardType());
            row.setAuthorNickname(post.author() == null ? "" : post.author().nickname());
            row.setAuthorPublicUserNo(post.author() == null ? "" : post.author().publicUserNo());
            row.setContent(post.content());
            row.setProvinceName(post.provinceName());
            row.setCategoryL1Id(post.categoryL1Id());
            row.setPets(String.join("、", post.pets().stream().map(pet -> pet.name()).toList()));
            row.setImageCount(post.images().size());
            row.setCoverUrl(post.coverUrl());
            row.setVoteQuestion(post.vote() == null ? "" : post.vote().question());
            row.setVoteTotal(post.vote() == null ? 0 : post.vote().totalVotes());
            row.setVoteDeadline(post.vote() == null || post.vote().deadlineAt() == null
                    ? "" : post.vote().deadlineAt().toLocalDateTime().toString());
            row.setReviewStatus(post.reviewStatus());
            row.setLikeCount(post.likeCount());
            row.setPublishedAt(format(post.publishedAt() == null ? null : post.publishedAt().toLocalDateTime()));
            row.setCreatedAt(format(post.createdAt() == null ? null : post.createdAt().toLocalDateTime()));
            rows.add(row);
        }
        return rows;
    }

    public List<PetRow> pets(String keyword, String visibility, String status)
    {
        List<PetRow> rows = new ArrayList<>();
        for (AdminPet pet : contentService.pets(keyword, visibility, status))
        {
            PetRow row = new PetRow();
            row.setId(pet.id());
            row.setAdminUserId(pet.adminUserId());
            row.setAdminNickname(pet.adminNickname());
            row.setName(pet.name());
            row.setCategoryName(pet.categoryName());
            row.setGender(pet.gender());
            row.setVisibility(pet.visibility());
            row.setLikeCount(pet.likeCount());
            row.setMbtiTypeCode(pet.mbtiTypeCode());
            row.setPhotoCount(pet.photoCount());
            row.setTimelinePublic(pet.timelinePublic());
            row.setStatus(pet.status());
            row.setAvatarUrl(pet.avatarUrl());
            row.setCreatedAt(format(pet.createdAt() == null ? null : pet.createdAt().toLocalDateTime()));
            rows.add(row);
        }
        return rows;
    }

    public List<VoteRow> votes()
    {
        List<Vote> votes = voteMapper.selectList(new LambdaQueryWrapper<Vote>().orderByDesc(Vote::getId));
        Map<Long, Long> optionCounts = new java.util.HashMap<>();
        if (!votes.isEmpty())
        {
            for (VoteOption option : voteOptionMapper.selectList(new LambdaQueryWrapper<VoteOption>()
                    .in(VoteOption::getVoteId, votes.stream().map(Vote::getId).toList())))
            {
                optionCounts.merge(option.getVoteId(), 1L, Long::sum);
            }
        }
        List<VoteRow> rows = new ArrayList<>(votes.size());
        for (Vote vote : votes)
        {
            VoteRow row = new VoteRow();
            row.setId(vote.getId().toString());
            row.setPostId(vote.getPostId() == null ? "" : vote.getPostId().toString());
            row.setQuestion(vote.getQuestion());
            row.setStatus(vote.getStatus());
            row.setTotalVotes(vote.getTotalVotes() == null ? 0 : vote.getTotalVotes());
            row.setOptionCount(optionCounts.getOrDefault(vote.getId(), 0L).intValue());
            row.setDeadlineAt(format(vote.getDeadlineAt()));
            row.setClosedAt(format(vote.getClosedAt()));
            row.setCreatedAt(format(vote.getCreatedAt()));
            rows.add(row);
        }
        return rows;
    }

    public List<MediaRow> media(String status, String mime)
    {
        List<MediaRow> rows = new ArrayList<>();
        for (AdminMedia media : contentService.media(status, mime))
        {
            MediaRow row = new MediaRow();
            row.setId(media.id());
            row.setOwnerUserId(media.ownerUserId());
            row.setOwnerNickname(media.ownerNickname());
            row.setMime(media.mime());
            row.setSize(media.size());
            row.setWidth(media.width());
            row.setHeight(media.height());
            row.setStatus(media.status());
            row.setStorageType(media.storageType());
            row.setUrl(media.url());
            row.setCreatedAt(format(media.createdAt() == null ? null : media.createdAt().toLocalDateTime()));
            row.setExpiresAt(format(media.expiresAt() == null ? null : media.expiresAt().toLocalDateTime()));
            rows.add(row);
        }
        return rows;
    }

    public List<AuditTaskRow> auditTasks(String machineStatus, String humanStatus)
    {
        LambdaQueryWrapper<AuditTask> query = new LambdaQueryWrapper<AuditTask>()
                .eq(machineStatus != null && !machineStatus.isBlank(), AuditTask::getMachineStatus, machineStatus)
                .eq(humanStatus != null && !humanStatus.isBlank(), AuditTask::getHumanStatus, humanStatus)
                .orderByDesc(AuditTask::getId);
        List<AuditTaskRow> rows = new ArrayList<>();
        for (AuditTask task : auditTaskMapper.selectList(query))
        {
            AuditTaskRow row = new AuditTaskRow();
            row.setId(task.getId().toString());
            row.setTargetType(task.getTargetType());
            row.setTargetId(task.getTargetId() == null ? "" : task.getTargetId().toString());
            row.setSource(task.getSource());
            row.setMachineStatus(task.getMachineStatus());
            row.setHumanStatus(task.getHumanStatus());
            row.setRejectReason(task.getRejectReason());
            row.setOperatorId(task.getOperatorId() == null ? "" : task.getOperatorId().toString());
            row.setCreatedAt(format(task.getCreatedAt()));
            rows.add(row);
        }
        return rows;
    }

    public List<ReportRow> reports(String status)
    {
        List<ReportRow> rows = new ArrayList<>();
        List<Report> reports = reportMapper.selectList(new LambdaQueryWrapper<Report>()
                .eq(status != null && !status.isBlank(), Report::getStatus, status)
                .orderByDesc(Report::getId));
        for (Report report : reports)
        {
            ReportRow row = new ReportRow();
            row.setId(report.getId().toString());
            row.setTargetType(report.getTargetType());
            row.setTargetId(report.getTargetId() == null ? "" : report.getTargetId().toString());
            row.setReporterId(report.getReporterId() == null ? "" : report.getReporterId().toString());
            row.setReason(report.getReason());
            row.setDetail(report.getDetail());
            row.setStatus(report.getStatus());
            row.setHandleNote(report.getHandledBy() == null ? "" : "处理人 " + report.getHandledBy());
            row.setCreatedAt(format(report.getCreatedAt()));
            rows.add(row);
        }
        return rows;
    }

    public List<RegionRow> regions(Integer level, Long parentId, String keyword, Boolean enabled)
    {
        List<PmRegion> regions = regionService.list(level, parentId, keyword, enabled);
        List<RegionRow> rows = new ArrayList<>(regions.size());
        for (PmRegion region : regions)
        {
            RegionRow row = new RegionRow();
            row.setId(region.getId().toString());
            row.setParentId(region.getParentId() == null ? "0" : region.getParentId().toString());
            row.setLevel(region.getLevel());
            row.setCode(region.getCode());
            row.setName(region.getName());
            row.setSortOrder(region.getSortOrder());
            row.setEnabled(region.getEnabled());
            rows.add(row);
        }
        return rows;
    }

    public List<PhoneWhitelistRow> phoneWhitelist()
    {
        List<PhoneWhitelistRow> rows = new ArrayList<>();
        for (PmPhoneWhitelist entity : phoneWhitelistMapper.selectList(
                new LambdaQueryWrapper<PmPhoneWhitelist>().orderByDesc(PmPhoneWhitelist::getId)))
        {
            PhoneWhitelistRow row = new PhoneWhitelistRow();
            row.setPhoneMasked(entity.getPhoneMasked());
            row.setRemark(entity.getRemark());
            row.setEnabled(entity.getEnabled());
            row.setExpiresAt(format(entity.getExpiresAt()));
            row.setCreatedAt(format(entity.getCreatedAt()));
            rows.add(row);
        }
        return rows;
    }

    public List<com.ruoyi.pets.domain.excel.AdminContentExcel.RegisteredUserRow> registeredUsers(
            String keyword, String city, String registered, String accountStatus)
    {
        List<RegisteredUserView> users = registeredUserService
                .page(keyword, city, registered, accountStatus, 1, 10000)
                .list();
        List<com.ruoyi.pets.domain.excel.AdminContentExcel.RegisteredUserRow> rows = new ArrayList<>(users.size());
        for (RegisteredUserView view : users)
        {
            com.ruoyi.pets.domain.excel.AdminContentExcel.RegisteredUserRow row =
                    new com.ruoyi.pets.domain.excel.AdminContentExcel.RegisteredUserRow();
            row.setUserId(view.userId());
            row.setPublicUserNo(view.publicUserNo());
            row.setNickname(view.nickname());
            row.setPhoneMasked(view.phoneMasked());
            row.setRegistrationStatus(view.registrationStatus());
            row.setAccountStatus(view.accountStatus());
            row.setGender(view.gender());
            row.setCity(view.city());
            row.setPostCount((int) view.postCount());
            row.setPetCount((int) view.petCount());
            row.setFollowerCount((int) view.followerCount());
            row.setRegisteredAt(view.registeredAt());
            row.setUserCreatedAt(view.userCreatedAt());
            rows.add(row);
        }
        return rows;
    }

    private static String format(LocalDateTime value)
    {
        return value == null ? "" : value.toString().replace('T', ' ');
    }
}
