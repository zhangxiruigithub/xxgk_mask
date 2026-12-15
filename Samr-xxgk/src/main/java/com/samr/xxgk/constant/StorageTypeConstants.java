package com.samr.xxgk.constant;

/**
 * 附件存储类型常量
 * 用于 XXGK_ATTACH.STORAGE_TYPE 字段取值
 *
 * @author samr
 */
public class StorageTypeConstants
{
    /** 本地文件系统存储（服务器磁盘） */
    public static final String LOCAL = "L";

    /** DCS 分布式对象存储 */
    public static final String DCS = "D";

    /** MinIO 对象存储（预留） */
    public static final String MINIO = "M";
}
