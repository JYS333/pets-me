package com.ruoyi.front.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 小程序 API 的 OpenAPI 元信息。
 *
 * <p>接口快照由 `ApiDocsSnapshotTest` 从 `/v3/api-docs` 导出到
 * `backend/docs/2026/pets-me-community/2026-11-17-pets-me-community-api-openapi.json`，
 * 手改 JSON 无效。这里只补充文档级元信息：契约状态、鉴权方案、错误码说明和服务器地址。</p>
 */
@Configuration
public class OpenApiConfig
{
    private static final String BEARER_SCHEME = "bearerAuth";

    private static final String DESCRIPTION = """
            宠物社区小程序接口（schema v3.0）。

            ## 约定

            - 响应信封统一为 `{ code, msg, data }`，`code=0` 表示成功；业务错误码分段：
              `1xxx` 通用、`2xxx` 社区、`3xxx` 投票、`4xxx` 个宠、`5xxx` 形象。
            - 分页统一 `page + pageSize`（默认 10，上限 50），返回 `list/page/pageSize/total/hasMore`。
            - 鉴权使用 `Authorization: Bearer <token>`；标记为“匿名可读”的 GET 接口无需 token。
            - 时间字段为 ISO 8601（`2026-11-17T10:00:00+08:00`）；日期字段为 `YYYY-MM-DD`，空值为空字符串。
            - 计数列、`isLiked`、`hasVoted`、`selectedOptionId` 等用户态字段由服务端联表计算返回。
            """;

    @Bean
    public OpenAPI petsMiniProgramOpenApi(
            @Value("${front.public-base-url:http://127.0.0.1:8081}") String publicBaseUrl)
    {
        Info info = new Info()
                .title("Pets Me 小程序接口（schema v3.0）")
                .version("1.0.0")
                .description(DESCRIPTION)
                .contact(new Contact().name("Pets Me 后端"))
                .license(new License().name("internal"));
        // 共享文档要求：状态用扩展字段显式标注，不使用“正式/已完成”这类模糊措辞。
        info.addExtension("x-contract-status", "in_review");
        info.addExtension("x-implementation-status", "implemented");
        info.addExtension("x-effective-status", "active");
        info.addExtension("x-supersedes", "2026-11-12-pets-me-community-openapi.json");

        return new OpenAPI()
                .info(info)
                .servers(List.of(new Server().url(publicBaseUrl).description("开发环境")))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("小程序登录返回的 token，形如 `Authorization: Bearer <token>`")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
