package com.ruoyi.pets.service.pet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.BindMemberCommand;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetCareMember;
import com.ruoyi.pets.domain.entity.PetCareMemberLog;
import com.ruoyi.pets.domain.entity.PmUserProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.BindMemberResult;
import com.ruoyi.pets.domain.result.CommunityResponses.CoCareMemberView;
import com.ruoyi.pets.domain.result.CommunityResponses.CoCareView;
import com.ruoyi.pets.domain.result.CommunityResponses.UserSummary;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PetCareMemberLogMapper;
import com.ruoyi.pets.mapper.PetCareMemberMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.mapper.PmUserProfileMapper;
import com.ruoyi.pets.support.TimeSupport;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 共同养护关系：主管理员绑定/移除成员，成员主动退出。
 *
 * <p>并发要点（共享开发方案 §9.1）：绑定必须在同一事务内先锁宠物行，再校验名额与唯一槽位，
 * 由数据库唯一键 (pet_id,user_id)、(pet_id,slot_no) 兜底。</p>
 */
@Service
public class PetCoCareService
{
    private final PetMapper petMapper;
    private final PetCareMemberMapper memberMapper;
    private final PetCareMemberLogMapper logMapper;
    private final PmUserProfileMapper profileMapper;
    private final PetAccess petAccess;

    public PetCoCareService(
            PetMapper petMapper,
            PetCareMemberMapper memberMapper,
            PetCareMemberLogMapper logMapper,
            PmUserProfileMapper profileMapper,
            PetAccess petAccess)
    {
        this.petMapper = petMapper;
        this.memberMapper = memberMapper;
        this.logMapper = logMapper;
        this.profileMapper = profileMapper;
        this.petAccess = petAccess;
    }

    public CoCareView view(long userId, long petId)
    {
        Pet pet = requirePet(petId);
        PetAccess.Role role = petAccess.requireMemberOrAdmin(pet, userId);
        PmUserProfile adminProfile = profileMapper.selectById(pet.getAdminUserId());
        List<PetCareMember> members = listMembers(petId);
        int memberLimit = pet.getMemberLimit() == null ? 1 : pet.getMemberLimit();
        return new CoCareView(
                Long.toString(petId),
                role.wire(),
                adminProfile == null
                        ? new UserSummary(Long.toString(pet.getAdminUserId()), "", "主管理员", "")
                        : new UserSummary(
                                Long.toString(adminProfile.getUserId()),
                                adminProfile.getPublicUserNo(),
                                adminProfile.getNickname(),
                                adminProfile.getAvatarUrl() == null ? "" : adminProfile.getAvatarUrl()),
                toMemberViews(members),
                members.size(),
                memberLimit,
                Math.max(memberLimit - members.size(), 0),
                Boolean.TRUE.equals(pet.getTimelinePublic()),
                petAccess.permissions(pet, role));
    }

    @Transactional
    public BindMemberResult bind(long userId, long petId, BindMemberCommand command)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);

        long targetUserId = parseUserId(command.userId());
        if (targetUserId == pet.getAdminUserId())
        {
            throw invalid("主管理员不能重复绑定为成员");
        }
        PmUserProfile targetProfile = profileMapper.selectById(targetUserId);
        if (targetProfile == null)
        {
            throw new PetsBusinessException(PetsErrorCode.USER_NOT_FOUND, "目标用户不存在");
        }

        PetCareMember existing = memberMapper.selectOne(new LambdaQueryWrapper<PetCareMember>()
                .eq(PetCareMember::getPetId, petId)
                .eq(PetCareMember::getUserId, targetUserId)
                .last("LIMIT 1"));
        int memberLimit = pet.getMemberLimit() == null ? 1 : pet.getMemberLimit();
        if (existing != null)
        {
            List<PetCareMember> members = listMembers(petId);
            return result(petId, targetUserId, existing.getId(), existing.getJoinedAt(), false,
                    members.size(), memberLimit);
        }

        List<PetCareMember> members = listMembers(petId);
        if (members.size() >= memberLimit)
        {
            throw new PetsBusinessException(PetsErrorCode.PET_MEMBER_LIMIT_REACHED, "共同养护名额已满");
        }
        int slotNo = firstFreeSlot(members, memberLimit);
        LocalDateTime now = LocalDateTime.now();
        PetCareMember member = new PetCareMember();
        member.setPetId(petId);
        member.setUserId(targetUserId);
        member.setSlotNo(slotNo);
        member.setBoundBy(userId);
        member.setJoinedAt(now);
        member.setCreatedBy(userId);
        member.setUpdatedBy(userId);
        memberMapper.insert(member);

        writeLog(member.getId(), petId, targetUserId, "bound", userId, now);
        return result(petId, targetUserId, member.getId(), now, true,
                members.size() + 1, memberLimit);
    }

    @Transactional
    public void remove(long userId, long petId, long targetUserId)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);
        if (targetUserId == pet.getAdminUserId())
        {
            throw invalid("不能移除主管理员");
        }
        PetCareMember member = memberMapper.selectOne(new LambdaQueryWrapper<PetCareMember>()
                .eq(PetCareMember::getPetId, petId)
                .eq(PetCareMember::getUserId, targetUserId)
                .last("LIMIT 1"));
        if (member == null)
        {
            // 已无有效关系时按幂等成功处理。
            return;
        }
        memberMapper.deleteById(member.getId());
        writeLog(member.getId(), petId, targetUserId, "removed", userId, LocalDateTime.now());
    }

    @Transactional
    public void leave(long userId, long petId)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        if (userId == pet.getAdminUserId())
        {
            throw new PetsBusinessException(PetsErrorCode.ADMIN_CANNOT_LEAVE, "主管理员不能退出共同养护");
        }
        PetCareMember member = memberMapper.selectOne(new LambdaQueryWrapper<PetCareMember>()
                .eq(PetCareMember::getPetId, petId)
                .eq(PetCareMember::getUserId, userId)
                .last("LIMIT 1"));
        if (member == null)
        {
            return;
        }
        memberMapper.deleteById(member.getId());
        writeLog(member.getId(), petId, userId, "left", userId, LocalDateTime.now());
    }

    // ------------------------------------------------------------------ 内部

    private Pet requirePet(long petId)
    {
        Pet pet = petMapper.selectById(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        return pet;
    }

    private List<PetCareMember> listMembers(long petId)
    {
        return memberMapper.selectList(new LambdaQueryWrapper<PetCareMember>()
                .eq(PetCareMember::getPetId, petId)
                .orderByAsc(PetCareMember::getSlotNo));
    }

    private List<CoCareMemberView> toMemberViews(List<PetCareMember> members)
    {
        List<CoCareMemberView> views = new ArrayList<>(members.size());
        for (PetCareMember member : members)
        {
            PmUserProfile profile = profileMapper.selectById(member.getUserId());
            views.add(new CoCareMemberView(
                    Long.toString(member.getId()),
                    Long.toString(member.getUserId()),
                    profile == null ? "共同养护成员" : profile.getNickname(),
                    profile == null || profile.getAvatarUrl() == null ? "" : profile.getAvatarUrl(),
                    TimeSupport.toOffsetDateTime(member.getJoinedAt()),
                    member.getBoundBy() == null ? "" : Long.toString(member.getBoundBy())));
        }
        return views;
    }

    private int firstFreeSlot(List<PetCareMember> members, int memberLimit)
    {
        List<Integer> used = members.stream().map(PetCareMember::getSlotNo).toList();
        for (int slot = 1; slot <= memberLimit; slot++)
        {
            if (!used.contains(slot))
            {
                return slot;
            }
        }
        throw new PetsBusinessException(PetsErrorCode.PET_MEMBER_LIMIT_REACHED, "共同养护名额已满");
    }

    private void writeLog(Long relationId, long petId, long targetUserId, String action, long operatorId, LocalDateTime now)
    {
        PetCareMemberLog log = new PetCareMemberLog();
        log.setRelationId(relationId);
        log.setPetId(petId);
        log.setUserId(targetUserId);
        log.setAction(action);
        log.setOperatorId(operatorId);
        log.setCreatedBy(operatorId);
        log.setUpdatedBy(operatorId);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        logMapper.insert(log);
    }

    private BindMemberResult result(
            long petId,
            long targetUserId,
            Long membershipId,
            LocalDateTime joinedAt,
            boolean created,
            int memberCount,
            int memberLimit)
    {
        return new BindMemberResult(
                Long.toString(membershipId),
                Long.toString(petId),
                Long.toString(targetUserId),
                "member",
                TimeSupport.toOffsetDateTime(joinedAt),
                created,
                memberCount,
                memberLimit,
                Math.max(memberLimit - memberCount, 0));
    }

    private long parseUserId(String value)
    {
        try
        {
            return Long.parseLong(value.trim());
        }
        catch (RuntimeException e)
        {
            throw invalid("用户 ID 格式非法");
        }
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_ARGUMENT, message);
    }
}
