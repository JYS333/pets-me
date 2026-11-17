package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.MediaFile;

public interface MediaFileMapper extends BaseMapper<MediaFile>
{
    /**
     * 统计媒体文件在业务表中的引用数量，用于判断是否可回收。
     */
    @org.apache.ibatis.annotations.Select("""
            SELECT (
                SELECT COUNT(*) FROM post_images WHERE media_file_id = #{fileId}
            ) + (
                SELECT COUNT(*) FROM pet_photos WHERE media_file_id = #{fileId}
            ) + (
                SELECT COUNT(*) FROM pet_timeline_photos WHERE media_file_id = #{fileId}
            ) + (
                SELECT COUNT(*) FROM vote_images WHERE media_file_id = #{fileId}
            ) + (
                SELECT COUNT(*) FROM vote_options WHERE image_file_id = #{fileId}
            ) + (
                SELECT COUNT(*) FROM pets WHERE avatar_file_id = #{fileId}
            )
            """)
    long countReferences(@org.apache.ibatis.annotations.Param("fileId") Long fileId);
}
