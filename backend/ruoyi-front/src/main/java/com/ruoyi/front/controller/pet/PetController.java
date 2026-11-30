package com.ruoyi.front.controller.pet;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.BindMemberCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateCareRecordCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreatePetCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateTimelineEventCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.PatchPetCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.PatchTimelineEventCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.UpdateTimelineSettingsCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.UpdateVisibilityCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.WallCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.BindMemberResult;
import com.ruoyi.pets.domain.result.CommunityResponses.CareRecordView;
import com.ruoyi.pets.domain.result.CommunityResponses.CoCareView;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.PetDetail;
import com.ruoyi.pets.domain.result.CommunityResponses.PetSummary;
import com.ruoyi.pets.domain.result.CommunityResponses.PetTimeline;
import com.ruoyi.pets.domain.result.CommunityResponses.PetWallView;
import com.ruoyi.pets.domain.result.CommunityResponses.TimelineEventView;
import com.ruoyi.pets.domain.result.CommunityResponses.TimelineSpacetimeGroup;
import com.ruoyi.pets.service.pet.PetCoCareService;
import com.ruoyi.pets.service.pet.PetService;
import com.ruoyi.pets.service.pet.PetTimelineService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宠物档案、照片墙、共同养护、健康记录与时间线，契约 §5.23–5.34。
 */
@Tag(name = "宠物档案与成长", description = "宠物档案、照片墙、共同养护、健康记录与时间线")
@RestController
@RequestMapping("/api/v1/pets")
public class PetController
{
    private final PetService petService;
    private final PetCoCareService coCareService;
    private final PetTimelineService timelineService;

    public PetController(
            PetService petService,
            PetCoCareService coCareService,
            PetTimelineService timelineService)
    {
        this.petService = petService;
        this.coCareService = coCareService;
        this.timelineService = timelineService;
    }

    // ------------------------------------------------------------------ 档案

    @Operation(summary = "我的宠物列表（scope=owned|care）")
    @GetMapping
    public MiniApiResponse<List<PetSummary>> mine(
            @RequestParam(required = false, defaultValue = "owned") String scope)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.listMine(userId, scope));
    }

    @Operation(summary = "宠物详情（匿名可读）")
    @SecurityRequirements
    @GetMapping("/{petId}")
    public MiniApiResponse<PetDetail> detail(@PathVariable long petId)
    {
        return MiniApiResponse.success(petService.getPet(
                petId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @Operation(summary = "创建宠物档案")
    @PostMapping
    public MiniApiResponse<PetDetail> create(@Valid @RequestBody CreatePetCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.create(userId, command));
    }

    @Operation(summary = "部分更新宠物档案")
    @PatchMapping("/{petId}")
    public MiniApiResponse<PetDetail> patch(
            @PathVariable long petId,
            @Valid @RequestBody PatchPetCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.patch(userId, petId, command));
    }

    @Operation(summary = "替换照片墙配置")
    @PutMapping("/{petId}/wall")
    public MiniApiResponse<PetWallView> updateWall(
            @PathVariable long petId,
            @Valid @RequestBody WallCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.updateWall(userId, petId, command));
    }

    @Operation(summary = "删除宠物")
    @DeleteMapping("/{petId}")
    public MiniApiResponse<DeleteResult> delete(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.delete(userId, petId));
    }

    // ------------------------------------------------------------------ 共同养护

    @Operation(summary = "共同养护信息")
    @GetMapping("/{petId}/co-care")
    public MiniApiResponse<CoCareView> coCare(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(coCareService.view(userId, petId));
    }

    @Operation(summary = "绑定共同养护成员")
    @PostMapping("/{petId}/members")
    public ResponseEntity<MiniApiResponse<BindMemberResult>> bindMember(
            @PathVariable long petId,
            @Valid @RequestBody BindMemberCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        BindMemberResult result = coCareService.bind(userId, petId, command);
        return ResponseEntity
                .status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(MiniApiResponse.success(result));
    }

    @Operation(summary = "移除共同养护成员")
    @DeleteMapping("/{petId}/members/{memberUserId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable long petId,
            @PathVariable long memberUserId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        coCareService.remove(userId, petId, memberUserId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "成员主动退出共同养护")
    @PostMapping("/{petId}/co-care/leave")
    public ResponseEntity<Void> leave(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        coCareService.leave(userId, petId);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ 健康记录

    @Operation(summary = "健康记录列表")
    @GetMapping("/{petId}/care-records")
    public MiniApiResponse<List<CareRecordView>> careRecords(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.listCareRecords(userId, petId));
    }

    @Operation(summary = "新增健康记录")
    @PostMapping("/{petId}/care-records")
    public MiniApiResponse<CareRecordView> addCareRecord(
            @PathVariable long petId,
            @Valid @RequestBody CreateCareRecordCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.createCareRecord(userId, petId, command));
    }

    @Operation(summary = "修改健康记录")
    @PutMapping("/{petId}/care-records/{recordId}")
    public MiniApiResponse<CareRecordView> updateCareRecord(
            @PathVariable long petId,
            @PathVariable long recordId,
            @Valid @RequestBody CreateCareRecordCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(
                petService.updateCareRecord(userId, petId, recordId, command));
    }

    @Operation(summary = "删除健康记录")
    @DeleteMapping("/{petId}/care-records/{recordId}")
    public MiniApiResponse<DeleteResult> deleteCareRecord(
            @PathVariable long petId,
            @PathVariable long recordId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        petService.deleteCareRecord(userId, petId, recordId);
        return MiniApiResponse.success(new DeleteResult(Long.toString(recordId)));
    }

    // ------------------------------------------------------------------ 时间线

    @Operation(summary = "时间线列表（匿名可读公开节点）")
    @SecurityRequirements
    @GetMapping("/{petId}/timeline")
    public MiniApiResponse<PetTimeline> timeline(@PathVariable long petId)
    {
        return MiniApiResponse.success(
                timelineService.list(petId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @Operation(summary = "时间线节点详情")
    @SecurityRequirements
    @GetMapping("/{petId}/timeline/nodes/{nodeId}")
    public MiniApiResponse<TimelineEventView> timelineNode(
            @PathVariable long petId,
            @PathVariable long nodeId)
    {
        return MiniApiResponse.success(
                timelineService.node(petId, nodeId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @Operation(summary = "错位时空整组读取",
            description = "返回当前查看者可见的同组手写记录，按发生时间倒序；可见记录不足 2 条或组不属于该宠物时返回"
                    + " TIMELINE_SPACETIME_GROUP_NOT_FOUND。")
    @SecurityRequirements
    @GetMapping("/{petId}/timeline/spacetime-groups/{groupId}")
    public MiniApiResponse<TimelineSpacetimeGroup> timelineSpacetimeGroup(
            @PathVariable long petId,
            @PathVariable String groupId)
    {
        return MiniApiResponse.success(
                timelineService.spacetimeGroup(petId, groupId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @Operation(summary = "新增时间线节点")
    @PostMapping("/{petId}/timeline/nodes")
    public MiniApiResponse<TimelineEventView> createTimelineNode(
            @PathVariable long petId,
            @Valid @RequestBody CreateTimelineEventCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(timelineService.create(userId, petId, command));
    }

    @Operation(summary = "修改时间线节点")
    @PatchMapping("/{petId}/timeline/nodes/{nodeId}")
    public MiniApiResponse<TimelineEventView> patchTimelineNode(
            @PathVariable long petId,
            @PathVariable long nodeId,
            @Valid @RequestBody PatchTimelineEventCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(timelineService.patch(userId, petId, nodeId, command));
    }

    @Operation(summary = "修改节点可见性")
    @PatchMapping("/{petId}/timeline/nodes/{nodeId}/visibility")
    public MiniApiResponse<TimelineEventView> updateNodeVisibility(
            @PathVariable long petId,
            @PathVariable long nodeId,
            @Valid @RequestBody UpdateVisibilityCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(
                timelineService.updateVisibility(userId, petId, nodeId, command.visibility()));
    }

    @Operation(summary = "删除时间线节点")
    @DeleteMapping("/{petId}/timeline/nodes/{nodeId}")
    public MiniApiResponse<DeleteResult> deleteTimelineNode(
            @PathVariable long petId,
            @PathVariable long nodeId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        timelineService.delete(userId, petId, nodeId);
        return MiniApiResponse.success(new DeleteResult(Long.toString(nodeId)));
    }

    @Operation(summary = "修改整条时间线对外开关")
    @PatchMapping("/{petId}/timeline/settings")
    public MiniApiResponse<DeleteResult> updateTimelineSettings(
            @PathVariable long petId,
            @Valid @RequestBody UpdateTimelineSettingsCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        timelineService.updateSettings(userId, petId, command.timelinePublic());
        return MiniApiResponse.success(new DeleteResult(Long.toString(petId)));
    }
}
