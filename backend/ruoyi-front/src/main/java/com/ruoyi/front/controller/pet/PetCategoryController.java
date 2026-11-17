package com.ruoyi.front.controller.pet;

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
@RestController
@RequestMapping("/api/v1/pet-categories")
public class PetCategoryController
{
    private final PetCategoryService categoryService;

    public PetCategoryController(PetCategoryService categoryService)
    {
        this.categoryService = categoryService;
    }

    @GetMapping
    public MiniApiResponse<List<CategoryFirstLevel>> tree()
    {
        return MiniApiResponse.success(categoryService.listTree());
    }
}
