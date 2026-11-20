package com.ruoyi.front;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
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
 * 页面图片配置公开接口（契约 v0.17）：按 key 取一张或多张图片，匿名可读。
 */
@SpringBootTest
@AutoConfigureMockMvc
class PageAssetIntegrationTest
{
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<String> createdKeys = new ArrayList<>();

    @AfterEach
    void cleanUp()
    {
        for (String key : createdKeys)
        {
            jdbcTemplate.update("DELETE FROM pm_page_assets WHERE asset_key = ?", key);
        }
        createdKeys.clear();
    }

    @Test
    @DisplayName("按 key 取图：只返回启用项，按 sortOrder 升序，未配置的 key 返回空数组")
    void listAssetsByKeys() throws Exception
    {
        String shareKey = uniqueKey("share-home");
        String bannerKey = uniqueKey("home-banner");
        insertAsset(shareKey, 9001L, 1);
        insertAsset(bannerKey, 9002L, 2);
        insertAsset(bannerKey, 9003L, 1);
        insertAsset(bannerKey, 9004L, 0, false);

        mockMvc.perform(get("/api/v1/page-assets")
                        .param("keys", shareKey + "," + bannerKey + "，" + uniqueKey("nothing")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].key").value(shareKey))
                .andExpect(jsonPath("$.data[0].images.length()").value(1))
                .andExpect(jsonPath("$.data[1].key").value(bannerKey))
                .andExpect(jsonPath("$.data[1].images.length()").value(2))
                .andExpect(jsonPath("$.data[1].images[0].fileId").value("9003"))
                .andExpect(jsonPath("$.data[1].images[1].fileId").value("9002"))
                .andExpect(jsonPath("$.data[1].images[0].url").value("http://media.test/9003.png"))
                // 未配置的 key 也必须回空数组，前端可以直接取值。
                .andExpect(jsonPath("$.data[2].images.length()").value(0));
    }

    @Test
    @DisplayName("单 key 查询与非法 key 校验")
    void singleKeyAndValidation() throws Exception
    {
        String key = uniqueKey("share-mine");
        insertAsset(key, 9011L, 0);

        mockMvc.perform(get("/api/v1/page-assets").param("key", key))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].key").value(key))
                .andExpect(jsonPath("$.data[0].images[0].fileId").value("9011"));

        // 没有参数：至少需要一个 key
        mockMvc.perform(get("/api/v1/page-assets"))
                .andExpect(status().isBadRequest());

        // 大写/下划线不符合 key 规则
        mockMvc.perform(get("/api/v1/page-assets").param("key", "Share_Mine"))
                .andExpect(status().isBadRequest());
    }

    private String uniqueKey(String prefix)
    {
        String key = prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
        createdKeys.add(key);
        return key;
    }

    private void insertAsset(String key, long mediaFileId, int sortOrder)
    {
        insertAsset(key, mediaFileId, sortOrder, true);
    }

    private void insertAsset(String key, long mediaFileId, int sortOrder, boolean enabled)
    {
        jdbcTemplate.update("""
                INSERT INTO pm_page_assets (asset_key, media_file_id, url, width, height, title,
                    sort_order, enabled, remark, created_by, updated_by, created_at, updated_at)
                VALUES (?, ?, ?, 750, 400, '测试图', ?, ?, '', 1, 1, ?, ?)
                """,
                key,
                mediaFileId,
                "http://media.test/" + mediaFileId + ".png",
                sortOrder,
                enabled,
                LocalDateTime.now(),
                LocalDateTime.now());
    }
}
