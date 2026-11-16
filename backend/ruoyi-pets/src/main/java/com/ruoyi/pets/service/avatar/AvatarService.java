package com.ruoyi.pets.service.avatar;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.pets.config.PetsProperties;
import com.ruoyi.pets.domain.PetsErrorCode;
import com.ruoyi.pets.domain.command.CommunityCommands.SaveAvatarCommand;
import com.ruoyi.pets.domain.entity.Pet;
import com.ruoyi.pets.domain.entity.PetAvatarConfig;
import com.ruoyi.pets.domain.result.CommunityResponses.AvatarConfig;
import com.ruoyi.pets.domain.result.CommunityResponses.AvatarResult;
import com.ruoyi.pets.domain.result.CommunityResponses.Manifest;
import com.ruoyi.pets.domain.result.CommunityResponses.ManifestAsset;
import com.ruoyi.pets.domain.result.CommunityResponses.ManifestBase;
import com.ruoyi.pets.exception.PetsBusinessException;
import com.ruoyi.pets.mapper.PetAvatarConfigMapper;
import com.ruoyi.pets.service.media.MediaStorageService;
import com.ruoyi.pets.service.pet.PetService;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@Service
public class AvatarService
{
    private static final Logger LOG = LoggerFactory.getLogger(AvatarService.class);
    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    private static final Set<String> PATTERNS = Set.of("none", "mask", "stripe", "socks");
    private static final Set<String> TAILS = Set.of("short", "long");
    private static final List<ManifestBase> BASES = List.of(
            new ManifestBase("dog-corgi", "柯基", "dog", "", ""),
            new ManifestBase("cat-tabby", "狸花猫", "cat", "", ""),
            new ManifestBase("cat-white", "白猫", "cat", "", ""));
    private static final List<ManifestAsset> COAT_COLORS = List.of(
            new ManifestAsset("honey", "蜂蜜色", null, "#E8A25A", null),
            new ManifestAsset("cream", "奶油色", null, "#F2E3D0", null),
            new ManifestAsset("charcoal", "炭灰色", null, "#6B625D", null),
            new ManifestAsset("sage", "鼠尾草", null, "#8EA38C", null));
    private static final List<ManifestAsset> PATTERN_ASSETS = List.of(
            new ManifestAsset("none", "纯色", null, null, null),
            new ManifestAsset("mask", "面罩纹", null, null, null),
            new ManifestAsset("stripe", "虎斑纹", null, null, null),
            new ManifestAsset("socks", "白手套", null, null, null));
    private static final List<ManifestAsset> EYE_COLORS = List.of(
            new ManifestAsset("green", "绿色", null, "#5B8C5A", null),
            new ManifestAsset("amber", "琥珀色", null, "#C9873D", null),
            new ManifestAsset("blue", "蓝色", null, "#6C91B3", null));
    private static final List<ManifestAsset> PAW_COLORS = List.of(
            new ManifestAsset("pink", "粉色", null, "#EAB8B2", null),
            new ManifestAsset("cream", "奶油", null, "#F2E3D0", null),
            new ManifestAsset("brown", "棕色", null, "#A2755A", null));
    private static final List<ManifestAsset> TAIL_ASSETS = List.of(
            new ManifestAsset("short", "短尾", "dog", null, "dog-corgi"),
            new ManifestAsset("long", "长尾", "dog", null, "dog-corgi"));

    private final PetAvatarConfigMapper avatarConfigMapper;
    private final PetService petService;
    private final MediaStorageService mediaStorageService;
    private final PetsProperties properties;
    private final ObjectMapper objectMapper;

    public AvatarService(
            PetAvatarConfigMapper avatarConfigMapper,
            PetService petService,
            MediaStorageService mediaStorageService,
            PetsProperties properties,
            ObjectMapper objectMapper)
    {
        this.avatarConfigMapper = avatarConfigMapper;
        this.petService = petService;
        this.mediaStorageService = mediaStorageService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public Manifest manifest()
    {
        ensureBaseAssets();
        String baseUrl = properties.getMedia().getPublicBaseUrl().replaceAll("/+$", "");
        List<ManifestBase> bases = BASES.stream()
                .map(base -> new ManifestBase(
                        base.id(),
                        base.name(),
                        base.species(),
                        baseUrl + "/media/avatars/bases/" + base.id() + ".png",
                        baseUrl + "/media/avatars/bases/" + base.id() + ".png"))
                .toList();
        return new Manifest(
                properties.getAvatar().getManifestVersion(),
                bases,
                COAT_COLORS,
                PATTERN_ASSETS,
                EYE_COLORS,
                PAW_COLORS,
                TAIL_ASSETS);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initializeAssets()
    {
        try
        {
            ensureBaseAssets();
            Path source = mediaStorageService.resolveObjectPath(
                    "avatars/bases/dog-corgi.png");
            Path target = mediaStorageService.resolveObjectPath("default-avatar.png");
            if (!Files.exists(target))
            {
                Files.createDirectories(target.getParent());
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        catch (RuntimeException | IOException e)
        {
            LOG.warn("形象静态资源初始化失败", e);
        }
    }

    @Transactional
    public AvatarResult save(long userId, long petId, SaveAvatarCommand command)
    {
        Pet pet = petService.requireOwnedPet(petId, userId);
        validateConfig(command, pet);
        String taskId = UUID.randomUUID().toString();
        String configJson = writeJson(command);
        PetAvatarConfig config = avatarConfigMapper.selectById(petId);
        boolean exists = config != null;
        LocalDateTime now = LocalDateTime.now();
        if (config == null)
        {
            config = new PetAvatarConfig();
            config.setPetId(petId);
            config.setCreatedAt(now);
        }
        applyConfig(config, command, taskId, configJson);
        config.setRenderStatus("processing");
        config.setStaticImageUrl(null);
        config.setFrameUrls("[]");
        config.setLastErrorCode(null);
        config.setUpdatedAt(now);
        if (!exists)
        {
            avatarConfigMapper.insert(config);
        }
        else
        {
            avatarConfigMapper.updateById(config);
        }
        return toResult(config);
    }

    public AvatarResult get(long userId, long petId)
    {
        petService.requireOwnedPet(petId, userId);
        PetAvatarConfig config = avatarConfigMapper.selectById(petId);
        if (config == null)
        {
            return new AvatarResult(null, "draft", null, List.of(), null);
        }
        return toResult(config);
    }

    @Transactional
    public AvatarResult render(long petId)
    {
        PetAvatarConfig config = avatarConfigMapper.selectById(petId);
        if (config == null)
        {
            throw new PetsBusinessException(
                    PetsErrorCode.INVALID_AVATAR_CONFIG, "形象配置不存在");
        }
        try
        {
            Pet pet = petService.requireNormalPet(petId);
            SaveAvatarCommand command = readConfig(config);
            String objectKey = "avatars/rendered/" + config.getRenderTaskId() + ".png";
            Path target = mediaStorageService.resolveObjectPath(objectKey);
            Files.createDirectories(target.getParent());
            ImageIO.write(renderImage(pet, command), "png", target.toFile());
            String url = properties.getMedia().getPublicBaseUrl().replaceAll("/+$", "")
                    + "/media/" + objectKey;
            config.setStaticImageUrl(url);
            config.setRenderStatus("ready");
            config.setFrameUrls("[]");
            config.setLastErrorCode(null);
            config.setUpdatedAt(LocalDateTime.now());
            avatarConfigMapper.updateById(config);
            petService.updateAvatarUrl(petId, url);
            return toResult(config);
        }
        catch (IOException | RuntimeException e)
        {
            config.setRenderStatus("failed");
            config.setLastErrorCode("RENDER_FAILED");
            config.setUpdatedAt(LocalDateTime.now());
            avatarConfigMapper.updateById(config);
            LOG.warn("宠物形象合成失败, petId={}, taskId={}",
                    petId, config.getRenderTaskId(), e);
            throw new PetsBusinessException(
                    PetsErrorCode.AVATAR_RENDER_UNAVAILABLE, "形象合成暂不可用", e);
        }
    }

    private void validateConfig(SaveAvatarCommand command, Pet pet)
    {
        ManifestBase base = BASES.stream()
                .filter(item -> item.id().equals(command.baseId()))
                .findFirst()
                .orElseThrow(() -> invalid("形象基底无效"));
        if (!base.species().equals(pet.getSpecies()))
        {
            throw invalid("形象基底与宠物物种不匹配");
        }
        if (!HEX_COLOR.matcher(command.coatColor()).matches()
                || (command.patternColor() != null
                    && !HEX_COLOR.matcher(command.patternColor()).matches())
                || !HEX_COLOR.matcher(command.eyeColor()).matches()
                || !HEX_COLOR.matcher(command.pawColor()).matches())
        {
            throw invalid("形象颜色格式无效");
        }
        if (!PATTERNS.contains(command.patternId()))
        {
            throw invalid("形象花纹无效");
        }
        if (!TAILS.contains(command.tail()))
        {
            throw invalid("尾巴样式无效");
        }
    }

    private void ensureBaseAssets()
    {
        for (ManifestBase base : BASES)
        {
            Path target = mediaStorageService.resolveObjectPath(
                    "avatars/bases/" + base.id() + ".png");
            if (Files.exists(target))
            {
                continue;
            }
            try
            {
                Files.createDirectories(target.getParent());
                Pet pet = new Pet();
                pet.setSpecies(base.species());
                SaveAvatarCommand config = new SaveAvatarCommand(
                        base.id(),
                        "dog".equals(base.species()) ? "#E8A25A" : "#8EA38C",
                        "none",
                        "#7A4A21",
                        "#5B8C5A",
                        "#F2E3D0",
                        "short");
                ImageIO.write(renderImage(pet, config), "png", target.toFile());
            }
            catch (IOException e)
            {
                throw new PetsBusinessException(
                        PetsErrorCode.AVATAR_RENDER_UNAVAILABLE, "形象基底初始化失败", e);
            }
        }
    }

    private BufferedImage renderImage(Pet pet, SaveAvatarCommand config)
    {
        BufferedImage image = new BufferedImage(768, 768, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try
        {
            graphics.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color coat = Color.decode(config.coatColor());
            Color pattern = config.patternColor() == null
                    ? coat.darker() : Color.decode(config.patternColor());
            Color eye = Color.decode(config.eyeColor());
            Color paw = Color.decode(config.pawColor());
            boolean cat = "cat".equals(pet.getSpecies());

            graphics.setColor(new Color(0xF7, 0xEC, 0xE3));
            graphics.fill(new Ellipse2D.Double(64, 64, 640, 640));
            graphics.setColor(coat);
            graphics.fill(new Ellipse2D.Double(190, 350, 388, 300));

            Path2D ears = new Path2D.Double();
            if (cat)
            {
                ears.moveTo(238, 252);
                ears.lineTo(278, 128);
                ears.lineTo(350, 236);
                ears.moveTo(530, 252);
                ears.lineTo(490, 128);
                ears.lineTo(418, 236);
            }
            else
            {
                ears.moveTo(232, 260);
                ears.lineTo(262, 156);
                ears.lineTo(350, 244);
                ears.moveTo(536, 260);
                ears.lineTo(506, 156);
                ears.lineTo(418, 244);
            }
            graphics.fill(ears);
            graphics.fill(new Ellipse2D.Double(210, 210, 348, 300));

            if ("mask".equals(config.patternId()))
            {
                graphics.setColor(pattern);
                graphics.fill(new Ellipse2D.Double(270, 270, 228, 150));
            }
            else if ("stripe".equals(config.patternId()))
            {
                graphics.setColor(pattern);
                graphics.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int x = 285; x <= 483; x += 50)
                {
                    graphics.drawLine(x, 205, x - 12, 275);
                }
            }

            graphics.setColor(eye);
            graphics.fill(new Ellipse2D.Double(292, 320, 42, 52));
            graphics.fill(new Ellipse2D.Double(434, 320, 42, 52));
            graphics.setColor(Color.WHITE);
            graphics.fill(new Ellipse2D.Double(302, 328, 12, 16));
            graphics.fill(new Ellipse2D.Double(444, 328, 12, 16));
            graphics.setColor(new Color(0x6B, 0x4B, 0x40));
            Path2D nose = new Path2D.Double();
            nose.moveTo(368, 398);
            nose.lineTo(400, 398);
            nose.lineTo(384, 414);
            nose.closePath();
            graphics.fill(nose);

            graphics.setColor(coat.brighter());
            graphics.fill(new Ellipse2D.Double(250, 560, 105, 70));
            graphics.fill(new Ellipse2D.Double(413, 560, 105, 70));
            graphics.setColor(paw);
            graphics.fill(new Ellipse2D.Double(270, 584, 65, 34));
            graphics.fill(new Ellipse2D.Double(433, 584, 65, 34));

            graphics.setColor(coat.darker());
            graphics.setStroke(new BasicStroke(32, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D tail = new Path2D.Double();
            tail.moveTo(560, 520);
            if ("long".equals(config.tail()))
            {
                tail.curveTo(710, 500, 650, 330, 590, 380);
            }
            else
            {
                tail.curveTo(660, 510, 650, 455, 610, 460);
            }
            graphics.draw(tail);
        }
        finally
        {
            graphics.dispose();
        }
        return image;
    }

    private void applyConfig(
            PetAvatarConfig target,
            SaveAvatarCommand command,
            String taskId,
            String configJson)
    {
        target.setBaseId(command.baseId());
        target.setCoatColor(command.coatColor());
        target.setPatternId(command.patternId());
        target.setPatternColor(command.patternColor());
        target.setEyeColor(command.eyeColor());
        target.setPawColor(command.pawColor());
        target.setTail(command.tail());
        target.setConfigJson(configJson);
        target.setRenderTaskId(taskId);
        target.setRenderVersion(properties.getAvatar().getRenderVersion());
        target.setManifestVersion(properties.getAvatar().getManifestVersion());
    }

    private AvatarResult toResult(PetAvatarConfig config)
    {
        return new AvatarResult(
                config.getRenderTaskId(),
                config.getRenderStatus(),
                config.getStaticImageUrl(),
                List.of(),
                new AvatarConfig(
                        config.getBaseId(),
                        config.getCoatColor(),
                        config.getPatternId(),
                        config.getPatternColor(),
                        config.getEyeColor(),
                        config.getPawColor(),
                        config.getTail()));
    }

    private String writeJson(SaveAvatarCommand command)
    {
        try
        {
            return objectMapper.writeValueAsString(new AvatarConfig(
                    command.baseId(),
                    command.coatColor(),
                    command.patternId(),
                    command.patternColor(),
                    command.eyeColor(),
                    command.pawColor(),
                    command.tail()));
        }
        catch (JsonProcessingException e)
        {
            throw invalid("形象配置格式无效");
        }
    }

    private SaveAvatarCommand readConfig(PetAvatarConfig entity)
    {
        try
        {
            AvatarConfig config = objectMapper.readValue(entity.getConfigJson(), AvatarConfig.class);
            return new SaveAvatarCommand(
                    config.baseId(),
                    config.coatColor(),
                    config.patternId(),
                    config.patternColor(),
                    config.eyeColor(),
                    config.pawColor(),
                    config.tail());
        }
        catch (JsonProcessingException e)
        {
            throw invalid("形象配置格式无效");
        }
    }

    private PetsBusinessException invalid(String message)
    {
        return new PetsBusinessException(PetsErrorCode.INVALID_AVATAR_CONFIG, message);
    }
}
