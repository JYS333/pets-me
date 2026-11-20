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

    /** 待异步检查的图片；fileId 用于回写媒体状态，url 交给微信。 */
    record ImageAsset(Long fileId, String url)
    {
    }

    /** 单张图片异步提交结果；error 非空表示提交失败，需转人工。 */
    record ImageCheckResult(Long fileId, String traceId, String error)
    {
    }

    /**
     * 检查文本。
     *
     * @param userId  提交人，用于取 openid 与限流
     * @param content 待检查文本
     */
    Result checkText(long userId, String content);

    /**
     * 逐张提交图片异步检查。
     *
     * @return 与入参同数量的提交结果；未接入时返回空列表
     */
    List<ImageCheckResult> submitImages(long userId, List<ImageAsset> images);
}
