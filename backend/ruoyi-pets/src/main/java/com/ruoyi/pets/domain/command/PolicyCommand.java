package com.ruoyi.pets.domain.command;

/**
 * 管理端新增或编辑协议规范的请求体（契约 §5.41）。
 *
 * <p>编辑时 `keyword` 不参与修改：请求体里的 `keyword` 只在新增时生效，
 * 改键会破坏设置页入口与外部深链。</p>
 *
 * @param keyword 稳定协议关键字，新增必填
 * @param title 展示名称
 * @param content 富文本 HTML 正文，服务端按白名单过滤
 * @param enabled 是否启用；null 按启用处理
 * @param sortOrder 列表排序，小的在前
 * @param remark 管理备注
 */
public record PolicyCommand(
        String keyword,
        String title,
        String content,
        Boolean enabled,
        Integer sortOrder,
        String remark)
{
}
