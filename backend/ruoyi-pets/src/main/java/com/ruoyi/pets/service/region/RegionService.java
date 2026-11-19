package com.ruoyi.pets.service.region;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.pets.domain.entity.PmRegion;
import com.ruoyi.pets.domain.result.RegionRef;
import com.ruoyi.pets.domain.result.RegionResponses.CityLevel;
import com.ruoyi.pets.domain.result.RegionResponses.CountyLevel;
import com.ruoyi.pets.domain.result.RegionResponses.ProvinceLevel;
import com.ruoyi.pets.mapper.PmRegionMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 省市区行政区划读写。
 *
 * <p>数据由 sql/pets-me-region.sql 灌入（省级 34、地级 366、县级 3439），管理端可维护。
 * 区域是低频变更的字典数据，整表读进内存索引后按 id 组装，避免每次请求都扫表。</p>
 */
@Service
public class RegionService
{
    private static final Logger LOG = LoggerFactory.getLogger(RegionService.class);

    public static final int LEVEL_PROVINCE = 1;
    public static final int LEVEL_CITY = 2;
    public static final int LEVEL_COUNTY = 3;

    /**
     * 省级名称归一化时去掉的行政后缀，用于把 ip2region 返回的「新疆」「广西」等
     * 简称与库里的「新疆维吾尔自治区」对齐。
     */
    private static final List<String> NAME_SUFFIXES = List.of(
            "维吾尔自治区", "壮族自治区", "回族自治区", "特别行政区", "自治区", "自治州", "地区", "省", "市");

    private final PmRegionMapper regionMapper;

    /** 整表快照；空表示未加载或已失效 */
    private volatile Snapshot snapshot;

    public RegionService(PmRegionMapper regionMapper)
    {
        this.regionMapper = regionMapper;
    }

    // ------------------------------------------------------------------ 读

    /**
     * 三级结构树。
     *
     * @param enabledOnly 小程序接口为 true（只返回启用项）；管理端为 false（停用项也要能编辑）
     */
    public List<ProvinceLevel> listTree(boolean enabledOnly)
    {
        Snapshot current = snapshot();
        List<ProvinceLevel> tree = new ArrayList<>(current.provinces.size());
        for (PmRegion province : current.provinces)
        {
            if (enabledOnly && !isEnabled(province))
            {
                continue;
            }
            List<CityLevel> cities = new ArrayList<>();
            for (PmRegion city : current.childrenOf(province.getId()))
            {
                if (enabledOnly && !isEnabled(city))
                {
                    continue;
                }
                List<CountyLevel> counties = new ArrayList<>();
                for (PmRegion county : current.childrenOf(city.getId()))
                {
                    if (enabledOnly && !isEnabled(county))
                    {
                        continue;
                    }
                    counties.add(new CountyLevel(county.getId(), county.getCode(), county.getName()));
                }
                cities.add(new CityLevel(city.getId(), city.getCode(), city.getName(), counties));
            }
            tree.add(new ProvinceLevel(province.getId(), province.getCode(), province.getName(), cities));
        }
        return tree;
    }

    /** 管理端平铺查询：按父级、层级、名称关键字过滤，不分页（区域表规模有限，前端用树表展示）。 */
    public List<PmRegion> list(Integer level, Long parentId, String keyword, Boolean enabled)
    {
        LambdaQueryWrapper<PmRegion> query = new LambdaQueryWrapper<PmRegion>()
                .eq(level != null, PmRegion::getLevel, level)
                .eq(parentId != null, PmRegion::getParentId, parentId)
                .eq(enabled != null, PmRegion::getEnabled, enabled)
                .like(keyword != null && !keyword.isBlank(), PmRegion::getName, trim(keyword))
                .orderByAsc(PmRegion::getLevel, PmRegion::getSortOrder, PmRegion::getId);
        return regionMapper.selectList(query);
    }

    public PmRegion getById(long id)
    {
        return regionMapper.selectById(id);
    }

    /** 按 id 取省份快照（内容详情要把 province_id 反查成名称时使用）。 */
    public RegionRef findRegionRef(long id)
    {
        PmRegion region = snapshot().byId.get(id);
        return region == null ? null : RegionRef.of(region.getId(), region.getCode(), region.getName());
    }

    /**
     * 按名称匹配省级行政区（IP 库返回的省名 → 库里稳定的 id/code）。
     *
     * <p>先精确匹配，再按去掉行政后缀的归一化名称匹配：ip2region v4 对自治区使用简称
     * （新疆/西藏/广西/宁夏），对直辖市带「市」，这里统一收敛到库里的全称。</p>
     */
    public RegionRef matchProvince(String rawName)
    {
        if (rawName == null || rawName.isBlank() || "0".equals(rawName))
        {
            return null;
        }
        Snapshot current = snapshot();
        String name = rawName.trim();
        PmRegion exact = current.provinceByName.get(name);
        if (exact == null)
        {
            exact = current.provinceByNormalizedName.get(normalizeName(name));
        }
        return exact == null ? null : RegionRef.of(exact.getId(), exact.getCode(), exact.getName());
    }

    // ------------------------------------------------------------------ 写

    @Transactional
    public PmRegion create(Long parentId, String code, String name, Integer sortOrder, Boolean enabled, Long operatorId)
    {
        long parent = parentId == null ? 0L : parentId;
        int level = resolveLevel(parent);
        String trimmedName = requireName(name);
        String trimmedCode = requireCode(code);

        PmRegion parentRegion = null;
        if (parent != 0L)
        {
            parentRegion = regionMapper.selectById(parent);
            if (parentRegion == null)
            {
                throw new IllegalArgumentException("上级区域不存在");
            }
            if (level != parentRegion.getLevel() + 1)
            {
                throw new IllegalArgumentException("区域层级不合法：只能在省下建市、市下建区县");
            }
        }
        assertCodeAvailable(level, trimmedCode, null);
        assertNameAvailable(parent, trimmedName, null);

        Integer order = sortOrder;
        if (order == null || order <= 0)
        {
            order = nextSortOrder(parent);
        }

        LocalDateTime now = LocalDateTime.now();
        PmRegion region = new PmRegion();
        region.setParentId(parent);
        region.setLevel(level);
        region.setCode(trimmedCode);
        region.setName(trimmedName);
        region.setSortOrder(order);
        region.setEnabled(enabled == null ? Boolean.TRUE : enabled);
        region.setCreatedBy(operatorId);
        region.setUpdatedBy(operatorId);
        region.setCreatedAt(now);
        region.setUpdatedAt(now);
        regionMapper.insert(region);
        invalidate();
        return region;
    }

    @Transactional
    public PmRegion update(long id, String code, String name, Integer sortOrder, Boolean enabled, Long operatorId)
    {
        PmRegion existing = regionMapper.selectById(id);
        if (existing == null)
        {
            throw new IllegalArgumentException("区域不存在");
        }
        String trimmedName = name == null ? existing.getName() : requireName(name);
        String trimmedCode = code == null ? existing.getCode() : requireCode(code);
        if (!trimmedCode.equals(existing.getCode()))
        {
            assertCodeAvailable(existing.getLevel(), trimmedCode, id);
        }
        if (!trimmedName.equals(existing.getName()))
        {
            assertNameAvailable(existing.getParentId(), trimmedName, id);
        }

        PmRegion patch = new PmRegion();
        patch.setId(id);
        patch.setCode(trimmedCode);
        patch.setName(trimmedName);
        if (sortOrder != null)
        {
            patch.setSortOrder(sortOrder);
        }
        if (enabled != null)
        {
            patch.setEnabled(enabled);
        }
        patch.setUpdatedBy(operatorId);
        patch.setUpdatedAt(LocalDateTime.now());
        regionMapper.updateById(patch);
        invalidate();
        return regionMapper.selectById(id);
    }

    /**
     * 删除区域。
     *
     * <p>有下级时拒绝：级联删除会让端上已选中的历史 id 失效，停用（enabled=0）是更安全的替代。
     * 已发布内容只存 province_id/province_name 快照，删除省级区域不会破坏历史展示。</p>
     */
    @Transactional
    public void remove(long id)
    {
        PmRegion existing = regionMapper.selectById(id);
        if (existing == null)
        {
            throw new IllegalArgumentException("区域不存在");
        }
        Long children = regionMapper.selectCount(
                new LambdaQueryWrapper<PmRegion>().eq(PmRegion::getParentId, id));
        if (children != null && children > 0)
        {
            throw new IllegalArgumentException("该区域下还有 " + children + " 个子区域，请先删除子级或改为停用");
        }
        regionMapper.deleteById(id);
        invalidate();
    }

    /** 手动失效缓存（种子 SQL 重放、后台批量改数据后可调用）。 */
    public void invalidate()
    {
        snapshot = null;
    }

    // ------------------------------------------------------------- 内部方法

    private Snapshot snapshot()
    {
        Snapshot current = snapshot;
        if (current == null)
        {
            synchronized (this)
            {
                current = snapshot;
                if (current == null)
                {
                    current = load();
                    snapshot = current;
                }
            }
        }
        return current;
    }

    private Snapshot load()
    {
        List<PmRegion> rows = regionMapper.selectList(new LambdaQueryWrapper<PmRegion>()
                .orderByAsc(PmRegion::getLevel, PmRegion::getSortOrder, PmRegion::getId));
        Map<Long, List<PmRegion>> children = new HashMap<>();
        Map<Long, PmRegion> byId = new HashMap<>(rows.size() * 2);
        List<PmRegion> provinces = new ArrayList<>();
        Map<String, PmRegion> provinceByName = new LinkedHashMap<>();
        Map<String, PmRegion> provinceByNormalizedName = new LinkedHashMap<>();
        for (PmRegion row : rows)
        {
            byId.put(row.getId(), row);
            children.computeIfAbsent(row.getParentId(), key -> new ArrayList<>()).add(row);
            if (row.getLevel() != null && row.getLevel() == LEVEL_PROVINCE)
            {
                provinces.add(row);
                // 同名省份以 id 小的为准，保证匹配结果稳定
                provinceByName.putIfAbsent(row.getName(), row);
                provinceByNormalizedName.putIfAbsent(normalizeName(row.getName()), row);
            }
        }
        LOG.debug("省市区索引加载完成：{} 行，省级 {} 个", rows.size(), provinces.size());
        return new Snapshot(rows, byId, children, provinces, provinceByName, provinceByNormalizedName);
    }

    private int resolveLevel(long parentId)
    {
        if (parentId == 0L)
        {
            return LEVEL_PROVINCE;
        }
        PmRegion parent = regionMapper.selectById(parentId);
        if (parent == null)
        {
            throw new IllegalArgumentException("上级区域不存在");
        }
        int level = parent.getLevel() == null ? 0 : parent.getLevel() + 1;
        if (level > LEVEL_COUNTY)
        {
            throw new IllegalArgumentException("省市区最多三级，区县下不能再建子级");
        }
        return level;
    }

    private String requireName(String name)
    {
        String trimmed = trim(name);
        if (trimmed.isEmpty())
        {
            throw new IllegalArgumentException("区域名称不能为空");
        }
        if (trimmed.length() > 64)
        {
            throw new IllegalArgumentException("区域名称不能超过 64 个字符");
        }
        return trimmed;
    }

    private String requireCode(String code)
    {
        String trimmed = trim(code);
        if (!trimmed.matches("\\d{2,12}"))
        {
            throw new IllegalArgumentException("行政区划代码必须是 2~12 位数字");
        }
        return trimmed;
    }

    private void assertCodeAvailable(int level, String code, Long selfId)
    {
        LambdaQueryWrapper<PmRegion> query = new LambdaQueryWrapper<PmRegion>()
                .eq(PmRegion::getLevel, level)
                .eq(PmRegion::getCode, code)
                .ne(selfId != null, PmRegion::getId, selfId);
        Long count = regionMapper.selectCount(query);
        if (count != null && count > 0)
        {
            throw new IllegalArgumentException("同层级已存在行政区划代码 " + code);
        }
    }

    private void assertNameAvailable(long parentId, String name, Long selfId)
    {
        LambdaQueryWrapper<PmRegion> query = new LambdaQueryWrapper<PmRegion>()
                .eq(PmRegion::getParentId, parentId)
                .eq(PmRegion::getName, name)
                .ne(selfId != null, PmRegion::getId, selfId);
        Long count = regionMapper.selectCount(query);
        if (count != null && count > 0)
        {
            throw new IllegalArgumentException("同一上级下已存在同名区域：" + name);
        }
    }

    private int nextSortOrder(long parentId)
    {
        List<PmRegion> siblings = regionMapper.selectList(new LambdaQueryWrapper<PmRegion>()
                .eq(PmRegion::getParentId, parentId));
        return siblings.stream()
                .map(PmRegion::getSortOrder)
                .filter(value -> value != null)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0) + 1;
    }

    private boolean isEnabled(PmRegion region)
    {
        return Boolean.TRUE.equals(region.getEnabled());
    }

    private static String trim(String value)
    {
        return value == null ? "" : value.trim();
    }

    /**
     * 名称归一化：去掉行政后缀再比对，「新疆」与「新疆维吾尔自治区」视为同一省级行政区。
     */
    static String normalizeName(String name)
    {
        if (name == null)
        {
            return "";
        }
        String value = name.trim().toLowerCase(Locale.ROOT);
        boolean stripped = true;
        while (stripped && !value.isEmpty())
        {
            stripped = false;
            for (String suffix : NAME_SUFFIXES)
            {
                if (value.endsWith(suffix) && value.length() > suffix.length())
                {
                    value = value.substring(0, value.length() - suffix.length());
                    stripped = true;
                    break;
                }
            }
        }
        return value;
    }

    /** 区域整表快照 + 派生索引。 */
    private record Snapshot(
            List<PmRegion> rows,
            Map<Long, PmRegion> byId,
            Map<Long, List<PmRegion>> childrenByParent,
            List<PmRegion> provinces,
            Map<String, PmRegion> provinceByName,
            Map<String, PmRegion> provinceByNormalizedName)
    {
        List<PmRegion> childrenOf(Long parentId)
        {
            return childrenByParent.getOrDefault(parentId, List.of());
        }
    }
}
