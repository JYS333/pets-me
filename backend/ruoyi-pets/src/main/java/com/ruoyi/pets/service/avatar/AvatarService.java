package com.ruoyi.pets.service.avatar;

import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.SaveAvatarCommand;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetAvatarConfig;
import com.ruoyi.pets.domain.result.CommunityResponses.AvatarConfig;
import com.ruoyi.pets.domain.result.CommunityResponses.AvatarResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Manifest;
import com.ruoyi.pets.domain.result.CommunityResponses.ManifestAsset;
import com.ruoyi.pets.domain.result.CommunityResponses.ManifestAnimation;
import com.ruoyi.pets.domain.result.CommunityResponses.ManifestBase;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PetAvatarConfigMapper;
import com.ruoyi.pets.mapper.PetMapper;
import com.ruoyi.pets.service.pet.PetAccess;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 宠物形象合成：版本化 manifest、配置校验与本地程序化渲染。
 *
 * <p>一期按 manifest 配置用 Java2D 叠加生成静态 PNG；新增品种优先通过 manifest 与美术目录扩展，
 * 不在业务代码里写死物种分支。</p>
 */
@Service
public class AvatarService
{
    private static final int CANVAS = 640;

    private static final String MANIFEST_RESOURCE = "pets/avatar-manifest.json";
    private static final int DEFAULT_FRAME_COUNT = 6;

    private final PetMapper petMapper;
    private final PetAvatarConfigMapper configMapper;
    private final PetAccess petAccess;
    private final PetsProperties properties;
    private final ObjectMapper objectMapper;
    private volatile Manifest manifestCache;

    public AvatarService(
            PetMapper petMapper,
            PetAvatarConfigMapper configMapper,
            PetAccess petAccess,
            PetsProperties properties,
            ObjectMapper objectMapper)
    {
        this.petMapper = petMapper;
        this.configMapper = configMapper;
        this.petAccess = petAccess;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /**
     * 版本化 manifest：优先读取 classpath 资源 `pets/avatar-manifest.json`，
     * 缺失或损坏时退回内置最小值，保证接口不因配置缺失而不可用。
     */
    public Manifest manifest()
    {
        Manifest cached = manifestCache;
        if (cached != null)
        {
            return cached;
        }
        synchronized (this)
        {
            if (manifestCache == null)
            {
                manifestCache = loadManifest();
            }
            return manifestCache;
        }
    }

    private Manifest loadManifest()
    {
        try (InputStream input = new ClassPathResource(MANIFEST_RESOURCE).getInputStream())
        {
            Manifest manifest = objectMapper.readValue(input, Manifest.class);
            if (manifest.version() == null || manifest.bases() == null || manifest.bases().isEmpty())
            {
                return fallbackManifest();
            }
            return manifest;
        }
        catch (IOException | RuntimeException e)
        {
            return fallbackManifest();
        }
    }

    private Manifest fallbackManifest()
    {
        return new Manifest(
                properties.getAvatar().getManifestVersion(),
                List.of(new ManifestBase("cat", "猫咪", "cat", "", ""),
                        new ManifestBase("dog", "狗狗", "dog", "", "")),
                List.of(asset("orange", "橘色", "cat", "#E8A15C"),
                        asset("black", "玄色", "cat", "#2F3237"),
                        asset("brown", "棕色", "dog", "#8D5B3F")),
                List.of(asset("plain", "纯色", "cat", "plain"),
                        asset("stripe", "条纹", "cat", "stripe")),
                List.of(asset("amber", "琥珀", "cat", "#C98A2B"),
                        asset("blue", "蓝色", "dog", "#4A6FA5")),
                List.of(asset("pink", "粉色", "cat", "#E7B7B7")),
                List.of(asset("short", "短尾", "cat", "short"),
                        asset("long", "长尾", "cat", "long")),
                new ManifestAnimation(DEFAULT_FRAME_COUNT, 120));
    }

    public AvatarResult config(long petId, Long viewerId)
    {
        Pet pet = requirePet(petId);
        petAccess.requireReadable(pet, petAccess.role(pet, viewerId));
        PetAvatarConfig config = configMapper.selectById(petId);
        if (config == null)
        {
            return null;
        }
        return toResult(config);
    }

    @Transactional
    public AvatarResult save(long userId, long petId, SaveAvatarCommand command)
    {
        Pet pet = petMapper.selectForUpdate(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        petAccess.requireAdmin(pet, userId);
        validate(command);

        PetAvatarConfig config = configMapper.selectById(petId);
        boolean insert = config == null;
        if (insert)
        {
            config = new PetAvatarConfig();
            config.setPetId(petId);
            config.setCreatedBy(userId);
            config.setCreatedAt(LocalDateTime.now());
        }
        config.setBaseId(command.baseId());
        config.setCoatColor(command.coatColor());
        config.setPatternId(command.patternId());
        config.setPatternColor(command.patternColor() == null ? "" : command.patternColor());
        config.setEyeColor(command.eyeColor());
        config.setPawColor(command.pawColor());
        config.setTail(command.tail());
        config.setRenderVersion(properties.getAvatar().getRenderVersion());
        config.setManifestVersion(properties.getAvatar().getManifestVersion());
        config.setRenderStatus("processing");
        config.setUpdatedBy(userId);
        config.setUpdatedAt(LocalDateTime.now());
        if (insert)
        {
            configMapper.insert(config);
        }
        else
        {
            configMapper.updateById(config);
        }

        try
        {
            List<String> frames = render(petId, config);
            config.setStaticImageUrl(frames.get(0));
            config.setFrameUrls(objectMapper.writeValueAsString(frames));
            config.setRenderStatus("ready");
            config.setLastErrorCode(null);
        }
        catch (RuntimeException | IOException e)
        {
            config.setRenderStatus("failed");
            config.setLastErrorCode("RENDER_FAILED");
        }
        config.setRenderTaskId("task-" + petId + "-" + System.currentTimeMillis());
        config.setUpdatedAt(LocalDateTime.now());
        configMapper.updateById(config);
        return toResult(config);
    }

    // ------------------------------------------------------------------ 内部

    private void validate(SaveAvatarCommand command)
    {
        Set<String> baseIds = manifest().bases().stream()
                .map(ManifestBase::id)
                .collect(Collectors.toSet());
        if (!baseIds.contains(command.baseId()))
        {
            throw invalid("基底不存在");
        }
        requireColor(command.coatColor(), "毛色格式非法");
        requireColor(command.eyeColor(), "眼睛颜色格式非法");
        requireColor(command.pawColor(), "爪垫颜色格式非法");
        if (command.patternColor() != null && !command.patternColor().isBlank())
        {
            requireColor(command.patternColor(), "花纹颜色格式非法");
        }
        Set<String> patterns = manifest().patterns().stream()
                .map(ManifestAsset::id)
                .collect(Collectors.toSet());
        if (!patterns.contains(command.patternId()))
        {
            throw invalid("花纹不存在");
        }
        Set<String> tails = manifest().tails().stream()
                .map(ManifestAsset::id)
                .collect(Collectors.toSet());
        if (!tails.contains(command.tail()))
        {
            throw invalid("尾巴样式不存在");
        }
    }

    private void requireColor(String value, String message)
    {
        if (value == null || !value.matches("^#[0-9a-fA-F]{6}$"))
        {
            throw invalid(message);
        }
    }

    /**
     * 渲染静态首帧与动画帧序列。
     *
     * <p>一期动画用程序化位移（尾巴/眼睛）模拟，帧数与时长来自 manifest.animation。</p>
     */
    private List<String> render(long petId, PetAvatarConfig config) throws IOException
    {
        int frameCount = manifest().animation() == null
                ? DEFAULT_FRAME_COUNT
                : Math.max(1, manifest().animation().frameCount());
        List<String> urls = new ArrayList<>(frameCount);
        for (int frame = 0; frame < frameCount; frame++)
        {
            BufferedImage canvas = drawFrame(config, frame, frameCount);
            Path target = rootPath().resolve("avatar").resolve(
                    petId + "-" + properties.getAvatar().getRenderVersion() + "-f" + frame + ".png");
            Files.createDirectories(target.getParent());
            ImageIO.write(canvas, "png", target.toFile());
            urls.add(properties.getMedia().getPublicBaseUrl() + "/media/avatar/" + target.getFileName());
        }
        return urls;
    }

    private BufferedImage drawFrame(PetAvatarConfig config, int frame, int frameCount) throws IOException
    {
        BufferedImage canvas = new BufferedImage(CANVAS, CANVAS, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try
        {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(0xF7F5F0));
            graphics.fillRect(0, 0, CANVAS, CANVAS);

            Color coat = Color.decode(config.getCoatColor());
            graphics.setColor(coat);
            graphics.fillOval(120, 200, 400, 360);
            graphics.fillOval(190, 120, 260, 220);

            Color pattern = config.getPatternColor() == null || config.getPatternColor().isBlank()
                    ? coat.darker()
                    : Color.decode(config.getPatternColor());
            graphics.setColor(pattern);
            if ("stripe".equals(config.getPatternId()) || "spot".equals(config.getPatternId()))
            {
                for (int index = 0; index < 5; index++)
                {
                    graphics.fillRoundRect(200 + index * 48, 250, 18, 240, 18, 18);
                }
            }
            else if ("patch".equals(config.getPatternId()))
            {
                graphics.fillOval(360, 300, 150, 150);
            }

            // 尾巴随帧摆动，形成基础动画
            graphics.setColor(coat);
            int tailSwing = (int) Math.round(18 * Math.sin(2 * Math.PI * frame / frameCount));
            graphics.fillRoundRect(470 + tailSwing, 330 - tailSwing / 2, 40, 120, 40, 40);

            // 每帧闭眼一次，模拟眨眼
            boolean blink = frame == frameCount / 2;
            graphics.setColor(Color.decode(config.getEyeColor()));
            if (blink)
            {
                graphics.fillRoundRect(250, 205, 34, 6, 6, 6);
                graphics.fillRoundRect(370, 205, 34, 6, 6, 6);
            }
            else
            {
                graphics.fillOval(250, 190, 34, 34);
                graphics.fillOval(370, 190, 34, 34);
            }

            graphics.setColor(Color.decode(config.getPawColor()));
            graphics.fillOval(200, 470, 70, 40);
            graphics.fillOval(380, 470, 70, 40);
        }
        finally
        {
            graphics.dispose();
        }

        return canvas;
    }

    private Path rootPath()
    {
        return Paths.get(properties.getMedia().getLocalRoot()).toAbsolutePath().normalize();
    }

    private Pet requirePet(long petId)
    {
        Pet pet = petMapper.selectById(petId);
        if (pet == null || !"normal".equals(pet.getStatus()))
        {
            throw petAccess.notFound();
        }
        return pet;
    }

    private AvatarResult toResult(PetAvatarConfig config)
    {
        return new AvatarResult(
                config.getRenderTaskId() == null ? "" : config.getRenderTaskId(),
                config.getRenderStatus(),
                config.getStaticImageUrl() == null ? "" : config.getStaticImageUrl(),
                readFrames(config),
                new AvatarConfig(
                        config.getBaseId(),
                        config.getCoatColor(),
                        config.getPatternId(),
                        config.getPatternColor() == null ? "" : config.getPatternColor(),
                        config.getEyeColor(),
                        config.getPawColor(),
                        config.getTail()));
    }

    private List<String> readFrames(PetAvatarConfig config)
    {
        if (config.getFrameUrls() == null || config.getFrameUrls().isBlank())
        {
            return List.of();
        }
        try
        {
            return objectMapper.readValue(config.getFrameUrls(), new com.fasterxml.jackson.core.type.TypeReference<List<String>>()
            {
            });
        }
        catch (IOException e)
        {
            return List.of();
        }
    }

    private ManifestAsset asset(String id, String name, String categoryId, String value)
    {
        return new ManifestAsset(id, name, categoryId, value);
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_AVATAR_CONFIG, message);
    }
}
