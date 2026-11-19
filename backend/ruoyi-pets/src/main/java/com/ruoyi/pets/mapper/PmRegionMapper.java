package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.PmRegion;

/**
 * 省市区行政区划数据访问。
 *
 * <p>区域表规模固定（3000+ 行）且极少变更，查询一律走 RegionService 的内存索引，
 * 这里只保留最基础的 CRUD。</p>
 */
public interface PmRegionMapper extends BaseMapper<PmRegion>
{
}
