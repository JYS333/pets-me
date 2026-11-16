package com.ruoyi.pets.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "pets")
public class PetsProperties
{
    private final Profile profile = new Profile();
    private final Media media = new Media();
    private final Audit audit = new Audit();
    private final Avatar avatar = new Avatar();

    public Profile getProfile()
    {
        return profile;
    }

    public Media getMedia()
    {
        return media;
    }

    public Audit getAudit()
    {
        return audit;
    }

    public Avatar getAvatar()
    {
        return avatar;
    }

    public static class Profile
    {
        private String defaultAvatarUrl = "/media/default-avatar.png";

        public String getDefaultAvatarUrl()
        {
            return defaultAvatarUrl;
        }

        public void setDefaultAvatarUrl(String defaultAvatarUrl)
        {
            this.defaultAvatarUrl = defaultAvatarUrl;
        }
    }

    public static class Media
    {
        private String localRoot = "./data/media";
        private String publicBaseUrl = "http://127.0.0.1:8081";
        private long maxFileSize = 8L * 1024 * 1024;
        private int maxPixels = 20_000_000;
        private int temporaryHours = 24;
        private int cleanupMaxRetry = 3;
        private final Oss oss = new Oss();

        public String getLocalRoot()
        {
            return localRoot;
        }

        public void setLocalRoot(String localRoot)
        {
            this.localRoot = localRoot;
        }

        public String getPublicBaseUrl()
        {
            return publicBaseUrl;
        }

        public void setPublicBaseUrl(String publicBaseUrl)
        {
            this.publicBaseUrl = publicBaseUrl;
        }

        public long getMaxFileSize()
        {
            return maxFileSize;
        }

        public void setMaxFileSize(long maxFileSize)
        {
            this.maxFileSize = maxFileSize;
        }

        public int getMaxPixels()
        {
            return maxPixels;
        }

        public void setMaxPixels(int maxPixels)
        {
            this.maxPixels = maxPixels;
        }

        public int getTemporaryHours()
        {
            return temporaryHours;
        }

        public void setTemporaryHours(int temporaryHours)
        {
            this.temporaryHours = temporaryHours;
        }

        public int getCleanupMaxRetry()
        {
            return cleanupMaxRetry;
        }

        public void setCleanupMaxRetry(int cleanupMaxRetry)
        {
            this.cleanupMaxRetry = cleanupMaxRetry;
        }

        public Oss getOss()
        {
            return oss;
        }
    }

    public static class Oss
    {
        private String endpoint;
        private String bucket;
        private String accessKey;
        private String secretKey;

        public String getEndpoint()
        {
            return endpoint;
        }

        public void setEndpoint(String endpoint)
        {
            this.endpoint = endpoint;
        }

        public String getBucket()
        {
            return bucket;
        }

        public void setBucket(String bucket)
        {
            this.bucket = bucket;
        }

        public String getAccessKey()
        {
            return accessKey;
        }

        public void setAccessKey(String accessKey)
        {
            this.accessKey = accessKey;
        }

        public String getSecretKey()
        {
            return secretKey;
        }

        public void setSecretKey(String secretKey)
        {
            this.secretKey = secretKey;
        }
    }

    public static class Audit
    {
        private boolean autoApprove;

        public boolean isAutoApprove()
        {
            return autoApprove;
        }

        public void setAutoApprove(boolean autoApprove)
        {
            this.autoApprove = autoApprove;
        }
    }

    public static class Avatar
    {
        private String manifestVersion = "2026-11-12-1";
        private String renderVersion = "local-1";

        public String getManifestVersion()
        {
            return manifestVersion;
        }

        public void setManifestVersion(String manifestVersion)
        {
            this.manifestVersion = manifestVersion;
        }

        public String getRenderVersion()
        {
            return renderVersion;
        }

        public void setRenderVersion(String renderVersion)
        {
            this.renderVersion = renderVersion;
        }
    }
}
