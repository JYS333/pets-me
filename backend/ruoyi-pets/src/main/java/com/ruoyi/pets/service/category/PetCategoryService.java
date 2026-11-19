package com.ruoyi.pets.service.category;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.pets.domain.entity.PetCategory;
import com.ruoyi.pets.domain.result.CommunityResponses.CategoryFirstLevel;
import com.ruoyi.pets.domain.result.CommunityResponses.CategorySecondLevel;
import com.ruoyi.pets.mapper.PetCategoryMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 宠物分类树读取。
 *
 * <p>分类内容由 sql/pets-me-community-pet-categories.sql 维护，事实源为
 * backend/docs/2026/宠物分类.md；服务端只负责按层级组装，不硬编码任何品种。</p>
 */
@Service
public class PetCategoryService
{
    private static final Logger LOG = LoggerFactory.getLogger(PetCategoryService.class);

    private static final TypeReference<List<String>> ALIAS_TYPE = new TypeReference<>()
    {
    };

    private final PetCategoryMapper categoryMapper;
    private final ObjectMapper objectMapper;

    public PetCategoryService(PetCategoryMapper categoryMapper, ObjectMapper objectMapper)
    {
        this.categoryMapper = categoryMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * 完整分类树。
     *
     * <p>停用分类一并返回，由端上过滤：这样后台停用一个品种时端上不需要发版，
     * 历史上已选该分类的宠物也能反显名称。</p>
     */
    public List<CategoryFirstLevel> listTree()
    {
        List<PetCategory> rows = categoryMapper.selectTree();
        Map<String, List<PetCategory>> childrenByParent = new LinkedHashMap<>();
        List<PetCategory> firstLevels = new ArrayList<>();

        for (PetCategory row : rows)
        {
            if (row.getLevel() != null && row.getLevel() == 1)
            {
                firstLevels.add(row);
            }
            else if (row.getParentId() != null)
            {
                childrenByParent.computeIfAbsent(row.getParentId(), key -> new ArrayList<>()).add(row);
            }
        }

        List<CategoryFirstLevel> tree = new ArrayList<>(firstLevels.size());
        for (PetCategory first : firstLevels)
        {
            List<CategorySecondLevel> children = childrenByParent
                    .getOrDefault(first.getId(), List.of())
                    .stream()
                    .map(this::toSecondLevel)
                    .toList();
            tree.add(new CategoryFirstLevel(
                    first.getId(),
                    first.getCode() == null ? first.getId() : first.getCode(),
                    first.getName(),
                    readAliases(first.getAliases()),
                    Boolean.TRUE.equals(first.getEnabled()),
                    first.getSortOrder() == null ? 0 : first.getSortOrder(),
                    children));
        }
        return tree;
    }

    private CategorySecondLevel toSecondLevel(PetCategory row)
    {
        return new CategorySecondLevel(
                row.getId(),
                row.getParentId(),
                2,
                row.getCode() == null ? row.getId() : row.getCode(),
                row.getName(),
                readAliases(row.getAliases()),
                Boolean.TRUE.equals(row.getEnabled()),
                row.getSortOrder() == null ? 0 : row.getSortOrder());
    }

    private List<String> readAliases(String aliasesJson)
    {
        if (aliasesJson == null || aliasesJson.isBlank())
        {
            return List.of();
        }
        try
        {
            List<String> aliases = objectMapper.readValue(aliasesJson, ALIAS_TYPE);
            return aliases == null ? List.of() : aliases;
        }
        catch (JsonProcessingException e)
        {
            // 别名词只影响搜索，脏数据不能拖垮整个分类树。
            LOG.warn("分类别名字段不是合法 JSON 数组，已按空别名处理");
            return List.of();
        }
    }
}
