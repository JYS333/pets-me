package com.ruoyi.pets.domain.excel;

import com.ruoyi.common.annotation.Excel;
import lombok.Data;

/**
 * 管理端内容导出用的扁平模型（Excel 列定义）。
 *
 * <p>导出只放运营需要看的字段：图片给「图片地址」或数量，隐私字段（手机号、疫苗细节）不进表。</p>
 */
public final class AdminContentExcel
{
    private AdminContentExcel()
    {
    }

    @Data
    public static class PostRow
    {
        @Excel(name = "帖子ID", width = 12)
        private String id;

        @Excel(name = "类型", readConverterExp = "image=晒图,vote=投票")
        private String cardType;

        @Excel(name = "作者昵称")
        private String authorNickname;

        @Excel(name = "作者公开号")
        private String authorPublicUserNo;

        @Excel(name = "内容", width = 40)
        private String content;

        @Excel(name = "IP属地")
        private String provinceName;

        @Excel(name = "分类")
        private String categoryL1Id;

        @Excel(name = "关联宠物")
        private String pets;

        @Excel(name = "图片数")
        private Integer imageCount;

        @Excel(name = "封面地址", width = 50)
        private String coverUrl;

        @Excel(name = "投票问题", width = 30)
        private String voteQuestion;

        @Excel(name = "投票票数")
        private Integer voteTotal;

        @Excel(name = "投票截止")
        private String voteDeadline;

        @Excel(name = "审核状态")
        private String reviewStatus;

        @Excel(name = "点赞数")
        private Integer likeCount;

        @Excel(name = "发布时间")
        private String publishedAt;

        @Excel(name = "创建时间")
        private String createdAt;
    }

    @Data
    public static class PetRow
    {
        @Excel(name = "宠物ID", width = 12)
        private String id;

        @Excel(name = "主管理员ID")
        private String adminUserId;

        @Excel(name = "主管理员昵称")
        private String adminNickname;

        @Excel(name = "宠物昵称")
        private String name;

        @Excel(name = "分类")
        private String categoryName;

        @Excel(name = "性别")
        private String gender;

        @Excel(name = "可见性")
        private String visibility;

        @Excel(name = "获赞")
        private Integer likeCount;

        @Excel(name = "MBTI")
        private String mbtiTypeCode;

        @Excel(name = "照片数")
        private Integer photoCount;

        @Excel(name = "时间线公开")
        private Boolean timelinePublic;

        @Excel(name = "状态")
        private String status;

        @Excel(name = "头像地址", width = 50)
        private String avatarUrl;

        @Excel(name = "创建时间")
        private String createdAt;
    }

    @Data
    public static class VoteRow
    {
        @Excel(name = "投票ID", width = 12)
        private String id;

        @Excel(name = "帖子ID")
        private String postId;

        @Excel(name = "问题", width = 40)
        private String question;

        @Excel(name = "状态")
        private String status;

        @Excel(name = "总票数")
        private Integer totalVotes;

        @Excel(name = "选项数")
        private Integer optionCount;

        @Excel(name = "截止时间")
        private String deadlineAt;

        @Excel(name = "关闭时间")
        private String closedAt;

        @Excel(name = "创建时间")
        private String createdAt;
    }

    @Data
    public static class MediaRow
    {
        @Excel(name = "媒体ID", width = 12)
        private String id;

        @Excel(name = "上传人ID")
        private String ownerUserId;

        @Excel(name = "上传人昵称")
        private String ownerNickname;

        @Excel(name = "类型")
        private String mime;

        @Excel(name = "大小(字节)")
        private Long size;

        @Excel(name = "宽")
        private Integer width;

        @Excel(name = "高")
        private Integer height;

        @Excel(name = "状态")
        private String status;

        @Excel(name = "存储")
        private String storageType;

        @Excel(name = "地址", width = 60)
        private String url;

        @Excel(name = "创建时间")
        private String createdAt;

        @Excel(name = "过期时间")
        private String expiresAt;
    }

    @Data
    public static class AuditTaskRow
    {
        @Excel(name = "任务ID", width = 12)
        private String id;

        @Excel(name = "目标类型")
        private String targetType;

        @Excel(name = "目标ID")
        private String targetId;

        @Excel(name = "来源")
        private String source;

        @Excel(name = "机审状态")
        private String machineStatus;

        @Excel(name = "人工状态")
        private String humanStatus;

        @Excel(name = "驳回原因", width = 40)
        private String rejectReason;

        @Excel(name = "操作人")
        private String operatorId;

        @Excel(name = "创建时间")
        private String createdAt;
    }

    @Data
    public static class ReportRow
    {
        @Excel(name = "举报ID", width = 12)
        private String id;

        @Excel(name = "目标类型")
        private String targetType;

        @Excel(name = "目标ID")
        private String targetId;

        @Excel(name = "举报人")
        private String reporterId;

        @Excel(name = "原因")
        private String reason;

        @Excel(name = "补充说明", width = 40)
        private String detail;

        @Excel(name = "状态")
        private String status;

        @Excel(name = "处理结果", width = 30)
        private String handleNote;

        @Excel(name = "创建时间")
        private String createdAt;
    }

    @Data
    public static class RegionRow
    {
        @Excel(name = "区域ID", width = 12)
        private String id;

        @Excel(name = "父级ID")
        private String parentId;

        @Excel(name = "层级", readConverterExp = "1=省,2=市,3=区县")
        private Integer level;

        @Excel(name = "行政区划代码")
        private String code;

        @Excel(name = "名称")
        private String name;

        @Excel(name = "排序")
        private Integer sortOrder;

        @Excel(name = "启用")
        private Boolean enabled;
    }

    @Data
    public static class PhoneWhitelistRow
    {
        @Excel(name = "脱敏手机号")
        private String phoneMasked;

        @Excel(name = "备注", width = 30)
        private String remark;

        @Excel(name = "启用")
        private Boolean enabled;

        @Excel(name = "过期时间")
        private String expiresAt;

        @Excel(name = "创建时间")
        private String createdAt;
    }

    @Data
    public static class RegisteredUserRow
    {
        @Excel(name = "用户ID", width = 12)
        private String userId;

        @Excel(name = "公开号")
        private String publicUserNo;

        @Excel(name = "昵称")
        private String nickname;

        @Excel(name = "脱敏手机号")
        private String phoneMasked;

        @Excel(name = "注册状态")
        private String registrationStatus;

        @Excel(name = "账号状态")
        private String accountStatus;

        @Excel(name = "性别")
        private Integer gender;

        @Excel(name = "城市")
        private String city;

        @Excel(name = "帖子数")
        private Integer postCount;

        @Excel(name = "宠物数")
        private Integer petCount;

        @Excel(name = "粉丝数")
        private Integer followerCount;

        @Excel(name = "注册时间")
        private String registeredAt;

        @Excel(name = "创建时间")
        private String userCreatedAt;
    }
}
