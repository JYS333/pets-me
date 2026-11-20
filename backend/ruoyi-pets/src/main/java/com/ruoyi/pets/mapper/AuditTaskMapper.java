package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.AuditTask;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface AuditTaskMapper extends BaseMapper<AuditTask>
{
    @Select("SELECT * FROM audit_tasks WHERE id = #{id} FOR UPDATE")
    AuditTask selectByIdForUpdate(@Param("id") Long id);

    @Select("""
            SELECT id
              FROM audit_tasks
             WHERE target_type = #{targetType}
               AND target_id = #{targetId}
               AND source = 'publish'
             ORDER BY id DESC
             LIMIT 1
            """)
    Long selectLatestPublishTaskId(
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId);

    /** 审核终态允许显式清空 reject_reason / finished_at。 */
    @Update("""
            UPDATE audit_tasks
               SET machine_status = #{task.machineStatus},
                   human_status = #{task.humanStatus},
                   reject_reason = #{task.rejectReason},
                   operator_id = #{task.operatorId},
                   updated_by = #{task.updatedBy},
                   updated_at = #{task.updatedAt},
                   finished_at = #{task.finishedAt}
             WHERE id = #{task.id}
            """)
    int updateFinalState(@Param("task") AuditTask task);
}
