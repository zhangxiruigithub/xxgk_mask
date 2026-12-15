
package com.samr.xxgk.dto;

public class XxgkFileDto
{
    /** XXGK_ATTACH.ID —— temp 上传后返回 */
    private Long fileId;
    private String originalFilename;

    /**
     * 存储类型：L-本地 D-DCS
     * @see com.samr.xxgk.constant.StorageTypeConstants
     */
    private String storageType;

    /** 本地存储路径（STORAGE_TYPE=L 时有值，D 模式为 null） */
    private String localPath;

    /** 对象存储键（STORAGE_TYPE=D 时有值，L 模式为 null） */
    private String objectKey;

    private String objectId;
    private String bucketId;
    private Long fileSize;
    private String fileType;
    private String storageUrl;
    private String createBy;
    private String createTime;

    public Long getFileId()
    {
        return fileId;
    }

    public void setFileId(Long fileId)
    {
        this.fileId = fileId;
    }

    public String getOriginalFilename()
    {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename)
    {
        this.originalFilename = originalFilename;
    }

    public String getStorageType()
    {
        return storageType;
    }

    public void setStorageType(String storageType)
    {
        this.storageType = storageType;
    }

    public String getLocalPath()
    {
        return localPath;
    }

    public void setLocalPath(String localPath)
    {
        this.localPath = localPath;
    }

    public String getObjectKey()
    {
        return objectKey;
    }

    public void setObjectKey(String objectKey)
    {
        this.objectKey = objectKey;
    }

    public String getObjectId()
    {
        return objectId;
    }

    public void setObjectId(String objectId)
    {
        this.objectId = objectId;
    }

    public String getBucketId()
    {
        return bucketId;
    }

    public void setBucketId(String bucketId)
    {
        this.bucketId = bucketId;
    }

    public Long getFileSize()
    {
        return fileSize;
    }

    public void setFileSize(Long fileSize)
    {
        this.fileSize = fileSize;
    }

    public String getFileType()
    {
        return fileType;
    }

    public void setFileType(String fileType)
    {
        this.fileType = fileType;
    }

    public String getStorageUrl()
    {
        return storageUrl;
    }

    public void setStorageUrl(String storageUrl)
    {
        this.storageUrl = storageUrl;
    }

    public String getCreateBy()
    {
        return createBy;
    }

    public void setCreateBy(String createBy)
    {
        this.createBy = createBy;
    }

    public String getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(String createTime)
    {
        this.createTime = createTime;
    }
}