package com.samr.xxgk.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.samr.common.core.domain.BaseEntity;

public class XxgkAttach extends BaseEntity
{
    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 附件自增主键 */
    @JsonAlias("attachId")   // 让前端 JSON 的 attachId 自动映射到 Java id
    private Long id;

    /** 关联申请受理单号 */
    private String applyNo;

    /** 关联办理单号 */
    private String orderNo;

    /** 关联业务操作记录ID */
    private Long bizOperId;

    /**
     * 存储类型：L-本地文件系统 D-DCS分布式对象存储 M-MinIO
     * @see com.samr.xxgk.constant.StorageTypeConstants
     */
    private String storageType;

    /** 本地存储路径（仅 STORAGE_TYPE=L 时有值） */
    private String localPath;

    /** 存储桶ID（仅 STORAGE_TYPE=D 时有值） */
    private String bucketId;

    /** 对象存储键（仅 STORAGE_TYPE=D 时有值） */
    private String objectKey;

    /** 对象存储ID（仅 STORAGE_TYPE=D 时有值） */
    private String objectId;

    /** 预览URL地址 */
    private String previewUrl;

    /** 文件名称 */
    private String fileName;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 文件扩展名 */
    private String fileExt;

    /** 内容类型（MIME类型） */
    private String contentType;

    /** 文件页数 */
    private Integer pageCount;

    /** 附件类型 */
    private String attachType;

    /** 附件来源 */
    private String attachSource;

    /** 上传状态：0-待上传 1-已上传 2-上传失败 */
    private Integer uploadStatus;

    /** 显示标志：0-不显示 1-显示 */
    private Integer displayFlg;

    /** 下载次数 */
    private Integer downloadCount;

    /** 删除标志：0-未删除 1-已删除 */
    private Integer deletedFlg;

    /** 删除时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getApplyNo()
    {
        return applyNo;
    }

    public void setApplyNo(String applyNo)
    {
        this.applyNo = applyNo;
    }

    public String getOrderNo()
    {
        return orderNo;
    }

    public void setOrderNo(String orderNo)
    {
        this.orderNo = orderNo;
    }

    public Long getBizOperId()
    {
        return bizOperId;
    }

    public void setBizOperId(Long bizOperId)
    {
        this.bizOperId = bizOperId;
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

    public String getBucketId()
    {
        return bucketId;
    }

    public void setBucketId(String bucketId)
    {
        this.bucketId = bucketId;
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

    public String getPreviewUrl()
    {
        return previewUrl;
    }

    public void setPreviewUrl(String previewUrl)
    {
        this.previewUrl = previewUrl;
    }

    public String getFileName()
    {
        return fileName;
    }

    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }

    public Long getFileSize()
    {
        return fileSize;
    }

    public void setFileSize(Long fileSize)
    {
        this.fileSize = fileSize;
    }

    public String getFileExt()
    {
        return fileExt;
    }

    public void setFileExt(String fileExt)
    {
        this.fileExt = fileExt;
    }

    public String getContentType()
    {
        return contentType;
    }

    public void setContentType(String contentType)
    {
        this.contentType = contentType;
    }

    public Integer getPageCount()
    {
        return pageCount;
    }

    public void setPageCount(Integer pageCount)
    {
        this.pageCount = pageCount;
    }

    public String getAttachType()
    {
        return attachType;
    }

    public void setAttachType(String attachType)
    {
        this.attachType = attachType;
    }

    public String getAttachSource()
    {
        return attachSource;
    }

    public void setAttachSource(String attachSource)
    {
        this.attachSource = attachSource;
    }

    public Integer getUploadStatus()
    {
        return uploadStatus;
    }

    public void setUploadStatus(Integer uploadStatus)
    {
        this.uploadStatus = uploadStatus;
    }

    public Integer getDisplayFlg()
    {
        return displayFlg;
    }

    public void setDisplayFlg(Integer displayFlg)
    {
        this.displayFlg = displayFlg;
    }

    public Integer getDownloadCount()
    {
        return downloadCount;
    }

    public void setDownloadCount(Integer downloadCount)
    {
        this.downloadCount = downloadCount;
    }

    public Integer getDeletedFlg()
    {
        return deletedFlg;
    }

    public void setDeletedFlg(Integer deletedFlg)
    {
        this.deletedFlg = deletedFlg;
    }

    public Date getDeletedAt()
    {
        return deletedAt;
    }

    public void setDeletedAt(Date deletedAt)
    {
        this.deletedAt = deletedAt;
    }

    @Override
    public String toString()
    {
        return "XxgkAttach{" +
                "id=" + id +
                ", applyNo='" + applyNo + '\'' +
                ", orderNo='" + orderNo + '\'' +
                ", bucketId='" + bucketId + '\'' +
                ", objectKey='" + objectKey + '\'' +
                ", fileName='" + fileName + '\'' +
                ", attachType='" + attachType + '\'' +
                ", attachSource='" + attachSource + '\'' +
                '}';
    }
}