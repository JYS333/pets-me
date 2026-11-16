package com.ruoyi.front.controller.pet;

import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.CommunityCommands.CreateCareRecordCommand;
import com.ruoyi.pets.domain.command.CommunityCommands.SavePetCommand;
import com.ruoyi.pets.domain.result.CommunityResponses.CareRecord;
import com.ruoyi.pets.domain.result.CommunityResponses.CursorPage;
import com.ruoyi.pets.domain.result.CommunityResponses.DeleteResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Milestone;
import com.ruoyi.pets.domain.result.CommunityResponses.PetProfile;
import com.ruoyi.pets.domain.result.CommunityResponses.TimelineItem;
import com.ruoyi.pets.service.pet.PetService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pets")
public class PetController
{
    private final PetService petService;

    public PetController(PetService petService)
    {
        this.petService = petService;
    }

    @GetMapping("/mine")
    public MiniApiResponse<List<PetProfile>> mine()
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.listMine(userId));
    }

    @GetMapping("/{petId}")
    public MiniApiResponse<PetProfile> detail(@PathVariable long petId)
    {
        return MiniApiResponse.success(petService.getPet(
                petId, FrontSecurityUtils.getUserIdOrNull()));
    }

    @PostMapping
    public MiniApiResponse<PetProfile> create(@Valid @RequestBody SavePetCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.createPet(userId, command));
    }

    @PutMapping("/{petId}")
    public MiniApiResponse<PetProfile> update(
            @PathVariable long petId,
            @Valid @RequestBody SavePetCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.updatePet(userId, petId, command));
    }

    @DeleteMapping("/{petId}")
    public MiniApiResponse<DeleteResult> delete(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.deletePet(userId, petId));
    }

    @GetMapping("/{petId}/care-records")
    public MiniApiResponse<List<CareRecord>> careRecords(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.listCareRecords(userId, petId));
    }

    @PostMapping("/{petId}/care-records")
    public MiniApiResponse<CareRecord> addCareRecord(
            @PathVariable long petId,
            @Valid @RequestBody CreateCareRecordCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.addCareRecord(userId, petId, command));
    }

    @GetMapping("/{petId}/timeline")
    public MiniApiResponse<CursorPage<TimelineItem>> timeline(
            @PathVariable long petId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.listTimeline(userId, petId, cursor, limit));
    }

    @GetMapping("/{petId}/milestones")
    public MiniApiResponse<CursorPage<Milestone>> milestones(
            @PathVariable long petId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(petService.listMilestones(userId, petId, cursor, limit));
    }
}
