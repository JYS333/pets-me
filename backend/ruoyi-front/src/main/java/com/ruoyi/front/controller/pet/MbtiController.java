package com.ruoyi.front.controller.pet;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.front.security.FrontSecurityUtils;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.command.MbtiCommands.SaveMbtiResultCommand;
import com.ruoyi.pets.domain.mbti.MbtiModels;
import com.ruoyi.pets.domain.result.MbtiResponses.ResultRecord;
import com.ruoyi.pets.service.mbti.MbtiService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宠物性格测试接口，契约 §5.35–5.37。
 *
 * <p>结果由端上按题库计算后上传，服务端只做结构、位键和归属校验并落库。</p>
 */
@Tag(name = "性格测试", description = "MBTI 题库、结果保存与历史")
@RestController
@RequestMapping("/api/v1")
public class MbtiController
{
    private final MbtiService mbtiService;

    public MbtiController(MbtiService mbtiService)
    {
        this.mbtiService = mbtiService;
    }

    @Operation(summary = "获取猫/狗性格测试题库")
    @GetMapping("/mbti/questions")
    public MiniApiResponse<List<MbtiModels.Question>> questions(
            @RequestParam(required = false) String species)
    {
        return MiniApiResponse.success(mbtiService.listQuestions(species));
    }

    @Operation(summary = "保存性格测试结果")
    @PostMapping("/pets/{petId}/mbti-results")
    public MiniApiResponse<ResultRecord> save(
            @PathVariable long petId,
            @Valid @RequestBody SaveMbtiResultCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(mbtiService.saveResult(userId, petId, command.result()));
    }

    @Operation(summary = "性格测试历史")
    @GetMapping("/pets/{petId}/mbti-results")
    public MiniApiResponse<List<ResultRecord>> history(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(mbtiService.listResults(userId, petId));
    }
}
