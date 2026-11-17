package com.ruoyi.front.controller.pet;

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
@RestController
@RequestMapping("/api/v1")
public class MbtiController
{
    private final MbtiService mbtiService;

    public MbtiController(MbtiService mbtiService)
    {
        this.mbtiService = mbtiService;
    }

    @GetMapping("/mbti/questions")
    public MiniApiResponse<List<MbtiModels.Question>> questions(
            @RequestParam(required = false) String species)
    {
        return MiniApiResponse.success(mbtiService.listQuestions(species));
    }

    @PostMapping("/pets/{petId}/mbti-results")
    public MiniApiResponse<ResultRecord> save(
            @PathVariable long petId,
            @Valid @RequestBody SaveMbtiResultCommand command)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(mbtiService.saveResult(userId, petId, command.result()));
    }

    @GetMapping("/pets/{petId}/mbti-results")
    public MiniApiResponse<List<ResultRecord>> history(@PathVariable long petId)
    {
        long userId = FrontSecurityUtils.getLoginUser().getUserId();
        return MiniApiResponse.success(mbtiService.listResults(userId, petId));
    }
}
