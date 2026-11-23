package com.ruoyi.front;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 固定页面分享配置公开接口（契约 v0.19）：{@code GET /api/v1/share-configs?key=}，匿名可读。
 */
@SpringBootTest
@AutoConfigureMockMvc
class ShareConfigIntegrationTest
{
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<String> createdKeys = new ArrayList<>();

    @AfterEach
    void cleanUp()
    {
        for (String key : createdKeys)
        {
            jdbcTemplate.update("DELETE FROM pm_share_config WHERE config_key = ?", key);
        }
        createdKeys.clear();
    }

    @Test
    @DisplayName("按 key 取配置：匿名可读，字段映射为 configKey/enabled/title/imageUrl/link")
    void getConfigByKey() throws Exception
    {
        String key = uniqueKey("share-home");
        insertConfig(key, "社区首页", true, "Pets Me｜小世界，大陪伴。",
                "/static/images/share-default.jpg", "/pages/community/index");

        mockMvc.perform(get("/api/v1/share-configs").param("key", key))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.configKey").value(key))
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.title").value("Pets Me｜小世界，大陪伴。"))
                .andExpect(jsonPath("$.data.imageUrl").value("/static/images/share-default.jpg"))
                .andExpect(jsonPath("$.data.link").value("/pages/community/index"));
    }

    @Test
    @DisplayName("停用配置仍返回，enabled=false；未配置的 key 返回 code=0 且不带 data 字段")
    void disabledConfigAndMissingKey() throws Exception
    {
        String disabledKey = uniqueKey("share-mine");
        insertConfig(disabledKey, "我的页", false, "", "", "/pages/mine/index");

        mockMvc.perform(get("/api/v1/share-configs").param("key", disabledKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configKey").value(disabledKey))
                .andExpect(jsonPath("$.data.enabled").value(false))
                .andExpect(jsonPath("$.data.link").value("/pages/mine/index"));

        mockMvc.perform(get("/api/v1/share-configs").param("key", uniqueKey("nothing")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                // 统一信封 @JsonInclude(NON_NULL)：data 为 null 时字段缺省，等价于契约里的 data=null
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("缺 key 参数或 key 不合规返回 400")
    void invalidKeyRejected() throws Exception
    {
        mockMvc.perform(get("/api/v1/share-configs"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));

        mockMvc.perform(get("/api/v1/share-configs").param("key", "Share_Home"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001));
    }

    private String uniqueKey(String prefix)
    {
        String key = prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
        createdKeys.add(key);
        return key;
    }

    private void insertConfig(
            String key,
            String pageName,
            boolean enabled,
            String title,
            String imageUrl,
            String link)
    {
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update("""
                INSERT INTO pm_share_config (config_key, page_name, enabled, title, image_url, link_path,
                    remark, created_by, updated_by, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, '集成测试', 1, 1, ?, ?)
                """,
                key, pageName, enabled, title, imageUrl, link, now, now);
    }
}
