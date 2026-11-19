package com.ruoyi.front.controller.pet;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruoyi.front.web.MiniApiResponse;
import com.ruoyi.pets.domain.result.CommunityResponses.CategoryFirstLevel;
import com.ruoyi.pets.service.category.PetCategoryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宠物分类树，契约 §5.7。
 *
 * <p>分类由后台维护、端上不硬编码；停用分类也返回，由端上过滤。</p>
 */
@Tag(name = "宠物分类", description = "一二级分类树")
@RestController
@RequestMapping("/api/v1/pet-categories")
public class PetCategoryController
{
    private final PetCategoryService categoryService;

    public PetCategoryController(PetCategoryService categoryService)
    {
        this.categoryService = categoryService;
    }

    @Operation(summary = "宠物一二级分类树（匿名可读）")
    @SecurityRequirements
    @GetMapping
    public MiniApiResponse<List<CategoryFirstLevel>> tree()
    {
        return MiniApiResponse.success(categoryService.listTree());
    }
}
