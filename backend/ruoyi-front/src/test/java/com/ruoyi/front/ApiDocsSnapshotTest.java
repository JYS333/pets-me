package com.ruoyi.front;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * 生成小程序 API 的 OpenAPI 快照，写入 docs 目录，作为跨端文档的机器可读版本。
 *
 * <p>快照由运行中的接口定义生成，手改无效；接口变化后重新运行本测试即可更新。</p>
 */
@SpringBootTest(properties = {
        "pets.media.local-root=target/test-media",
        "pets.media.public-base-url=http://127.0.0.1:8081"
})
@AutoConfigureMockMvc
class ApiDocsSnapshotTest
{
    private static final Path SNAPSHOT = Path.of(
            "../docs/2026/pets-me-community/2026-11-17-pets-me-community-api-openapi.json");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void dumpOpenApiSnapshot() throws Exception
    {
        MvcResult result = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        ObjectNode root = (ObjectNode) objectMapper.readTree(body);

        ObjectNode info = (ObjectNode) root.get("info");
        info.put("title", "Pets Me 小程序接口（schema v3.0）");
        info.put("x-contract-status", "in_review");
        info.put("x-implementation-status", "implemented");
        info.put("x-effective-status", "active");
        info.put("x-supersedes", "2026-11-12-pets-me-community-openapi.json");

        Path target = SNAPSHOT.toAbsolutePath().normalize();
        Files.createDirectories(target.getParent());
        Files.writeString(target, objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root),
                StandardCharsets.UTF_8);

        assertThat(target).exists();
        assertThat(root.path("paths").size()).isGreaterThan(20);
    }
}
