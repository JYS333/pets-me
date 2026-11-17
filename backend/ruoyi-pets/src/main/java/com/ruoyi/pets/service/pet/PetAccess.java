package com.ruoyi.pets.service.pet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetCareMember;
import com.ruoyi.pets.domain.result.CommunityResponses.CoCarePermissions;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PetCareMemberMapper;
import org.springframework.stereotype.Component;

/**
 * 宠物访问角色与权限判定（共享开发方案 §2）。
 *
 * <ul>
 *   <li>主管理员：唯一，拥有档案、照片墙、成员和健康记录权限；</li>
 *   <li>共同养护成员：可建时间线节点，不能改档案、照片墙和健康记录；</li>
 *   <li>访客：只读公开内容，私密宠物直接按不存在处理。</li>
 * </ul>
 */
@Component
public class PetAccess
{
    public enum Role
    {
        ADMIN, MEMBER, VISITOR;

        public String wire()
        {
            return switch (this)
            {
                case ADMIN -> "admin";
                case MEMBER -> "member";
                case VISITOR -> "visitor";
            };
        }
    }

    private final PetCareMemberMapper memberMapper;

    public PetAccess(PetCareMemberMapper memberMapper)
    {
        this.memberMapper = memberMapper;
    }

    public Role role(Pet pet, Long viewerId)
    {
        if (viewerId == null)
        {
            return Role.VISITOR;
        }
        if (viewerId.equals(pet.getAdminUserId()))
        {
            return Role.ADMIN;
        }
        return isMember(pet.getId(), viewerId) ? Role.MEMBER : Role.VISITOR;
    }

    public boolean isMember(Long petId, Long userId)
    {
        if (petId == null || userId == null)
        {
            return false;
        }
        return memberMapper.selectCount(new LambdaQueryWrapper<PetCareMember>()
                .eq(PetCareMember::getPetId, petId)
                .eq(PetCareMember::getUserId, userId)) > 0;
    }

    public long memberCount(Long petId)
    {
        return memberMapper.selectCount(new LambdaQueryWrapper<PetCareMember>()
                .eq(PetCareMember::getPetId, petId));
    }

    public CoCarePermissions permissions(Pet pet, Role role)
    {
        boolean timelinePublic = Boolean.TRUE.equals(pet.getTimelinePublic());
        return switch (role)
        {
            case ADMIN -> new CoCarePermissions(true, true, false, true, true, true, true, true);
            case MEMBER -> new CoCarePermissions(false, false, true, false, false, false, true, false);
            case VISITOR -> CoCarePermissions.visitor();
        };
    }

    /** 主管理员专属操作。 */
    public void requireAdmin(Pet pet, Long userId)
    {
        if (userId == null)
        {
            throw notFound();
        }
        if (!userId.equals(pet.getAdminUserId()))
        {
            throw new PetsBusinessException(PetsErrorCode.NOT_PET_OWNER, "只有主管理员可以执行该操作");
        }
    }

    /** 主管理员或当前有效成员才能进入的共同养护上下文。 */
    public Role requireMemberOrAdmin(Pet pet, Long userId)
    {
        Role role = role(pet, userId);
        if (role == Role.VISITOR)
        {
            throw new PetsBusinessException(PetsErrorCode.NOT_PET_OWNER, "只有主管理员或共同养护成员可以查看");
        }
        return role;
    }

    /** 访客读权限：私密宠物按不存在处理。 */
    public void requireReadable(Pet pet, Role role)
    {
        if (role == Role.VISITOR && "private".equals(pet.getVisibility()))
        {
            throw notFound();
        }
    }

    public PetsBusinessException notFound()
    {
        return new PetsBusinessException(PetsErrorCode.PET_NOT_FOUND, "宠物不存在");
    }
}
