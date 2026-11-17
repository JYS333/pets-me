package com.ruoyi.pets.service.audit;

import java.util.List;

/**
 * 内容安全端口：文本与图片的机审能力。
 *
 * <p>领域层只依赖本接口；微信实现位于 `ruoyi-front`，避免业务域耦合外部 SDK。
 * 未接入时使用 {@link NoopContentSecurity}，审核按放行处理。</p>
 */
public interface ContentSecurityPort
{
    enum Verdict
    {
        /** 通过 */
        PASS,
        /** 疑似，需人工复核 */
        REVIEW,
        /** 命中风险内容，直接拒绝 */
        RISKY
    }

    record Result(Verdict verdict, String label, String traceId)
    {
        public static Result pass()
        {
            return new Result(Verdict.PASS, null, null);
        }
    }

    /**
     * 检查文本。
     *
     * @param userId  提交人，用于取 openid 与限流
     * @param content 待检查文本
     */
    Result checkText(long userId, String content);

    /**
     * 提交图片异步检查。
     *
     * @return 微信 traceId，未接入时返回 null
     */
    String submitImages(long userId, List<String> imageUrls);
}
