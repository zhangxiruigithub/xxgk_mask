package com.samr.xxgk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "xxgk.storage")
public class XxgkStorageConfig
{
    /**
     * 文件存储模式开关
     * true=DCS分布式存储(生产), false=本地存储(开发/测试)
     */
    private boolean enabled = false;

    private String masterUrl;
    private String bucketId;
    private String network;
    private String accessKeyId;
    private String accessKeySecret;

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public String getMasterUrl()
    {
        return masterUrl;
    }

    public void setMasterUrl(String masterUrl)
    {
        this.masterUrl = masterUrl;
    }

    public String getBucketId()
    {
        return bucketId;
    }

    public void setBucketId(String bucketId)
    {
        this.bucketId = bucketId;
    }

    public String getNetwork()
    {
        return network;
    }

    public void setNetwork(String network)
    {
        this.network = network;
    }

    public String getAccessKeyId()
    {
        return accessKeyId;
    }

    public void setAccessKeyId(String accessKeyId)
    {
        this.accessKeyId = accessKeyId;
    }

    public String getAccessKeySecret()
    {
        return accessKeySecret;
    }

    public void setAccessKeySecret(String accessKeySecret)
    {
        this.accessKeySecret = accessKeySecret;
    }

    public String getUploadUrlPath()
    {
        return masterUrl + "/rest/getStorageUrl";
    }

    public String getDownloadUrlPath()
    {
        return masterUrl + "/rest/getStorageUrlByObjectId";
    }
}
