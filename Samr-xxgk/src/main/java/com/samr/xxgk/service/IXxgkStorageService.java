
package com.samr.xxgk.service;

import com.samr.xxgk.dto.XxgkFileDto;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public interface IXxgkStorageService
{
    /**
     * 上传文件
     *
     * @param file 文件
     * @return 文件信息
     */
    XxgkFileDto uploadFile(MultipartFile file) throws Exception;

    /**
     * 上传文件（支持覆盖控制）
     *
     * @param file 文件
     * @param overwrite 是否覆盖同名文件
     * @return 文件信息
     */
    XxgkFileDto uploadFile(MultipartFile file, boolean overwrite) throws Exception;

    /**
     * 上传文件（支持存储类型控制）
     *
     * @param file 文件
     * @param storeType 存储类型（Standard/Archive/Cold）
     * @return 文件信息
     */
    XxgkFileDto uploadFile(MultipartFile file, String storeType) throws Exception;

    /**
     * 上传字节数组（用于系统生成的文件，如申请书PDF）
     *
     * @param data        文件字节数组
     * @param fileName    文件名（含扩展名）
     * @param contentType MIME类型
     * @return 文件信息
     */
    XxgkFileDto uploadBytes(byte[] data, String fileName, String contentType) throws Exception;

    /**
     * 根据ObjectId下载文件
     *
     * @param objectId 对象ID
     * @return 文件字节数组
     */
    byte[] downloadFileByObjectId(String objectId) throws Exception;

    /**
     * 下载文件字节数组（统一入口，自动判断DCS/本地存储）
     *
     * @param objectId 对象ID（DCS模式使用）
     * @param objectKey 对象键/相对路径（本地模式使用）
     * @return 文件字节数组
     */
    byte[] downloadBytes(String objectId, String objectKey) throws Exception;

    /**
     * 获取下载URL
     *
     * @param objectId 对象ID
     * @return 下载URL
     */
    String getDownloadUrl(String objectId) throws Exception;

    /**
     * 获取文件下载流
     *
     * @param objectId 对象ID
     * @return 输入流
     */
    InputStream downloadFileStream(String objectId) throws Exception;

}