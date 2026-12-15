package com.samr.xxgk.service;

import java.util.List;
import javax.servlet.http.HttpServletResponse;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.dto.XxgkFileDto;

public interface IXxgkAttachService
{
    int insertAttach(XxgkAttach attach);

    /**
     * ★ 写入 temp 附件记录（apply_no=null，delete_flg=0）
     * 供 XxgkUploadController.uploadTemp 调用
     * 根据 storageType 自动选择写 localPath 还是 objectKey
     *
     * @param fileDto     doUpload 返回的物理文件定位信息
     * @param createBy    操作人用户名
     * @param attachType  附件类型（AttachTypeEnum 字典值，如 ID_CARD / APPLY_MAT）
     * @param attachSource 附件来源（AttachSourceEnum 字典值，如 APPLICANT / HANDLER）
     * @return 新生成的 attachId
     */
    Long insertTemp(XxgkFileDto fileDto, String createBy, String attachType, String attachSource);

    /**
     * ★ 批量转正 temp 附件（通用版）
     * 把 apply_no=null 的 temp 附件和正式业务关联起来
     * 安全约束：底层 SQL 会加 (APPLY_NO IS NULL OR '') AND DELETE_FLG = 0
     *
     * 两个调用场景：
     *   ① 申请保存（insertAttachRecord 内部）：applyNo 必填，attachType 必填
     *   ② OA 文书上传（状态机 Rule 内）：applyNo + orderNo 必填，attachType/attachSource 必填
     *
     * ★ 转正 = 把 temp 附件和 applyNo 关联起来（attachType/attachSource 在 insertTemp 时已由前端配好）
     *
     * @param applyNo   目标申请单号（必填）
     * @param orderNo   目标办理单号（OA文书场景填，其他场景 null）
     * @param attachIds 要转正的 temp attach ID 列表
     * @param updateBy  操作人用户名（审计 UPDATE_BY）
     * @return 实际更新的行数（可能小于 attachIds.size，因为已转正的会被跳过）
     */
    int batchPromoteTemp(String applyNo, String orderNo, List<Long> attachIds, String updateBy);

    /**
     * ★ 物理删除 XXGK_ATTACH 记录
     * 仅限 delete_flg=1 且 apply_no 为空的孤儿清理
     * 注意：调用方必须先物理删除磁盘/DCS 上的物理文件！
     *
     * @param ids 要物理删的 attach ID 列表
     * @return 删除行数
     */
    int physicalDeleteByIds(List<Long> ids);

    /**
     * 下载附件
     * 根据 storageType 自动分发:
     *   storageType='D' -> DCS分布式存储下载（读 OBJECT_KEY）
     *   storageType='L' -> 本地存储下载（读 LOCAL_PATH）
     * 下载完成后自动更新下载次数
     *
     * @param id       附件ID
     * @param response HttpServletResponse
     */
    void downloadFile(Long id, HttpServletResponse response) throws Exception;

    /**
     * 预览附件(inline方式,浏览器内嵌显示)
     * 根据 storageType 自动分发:
     *   storageType='D' -> DCS分布式存储下载（读 OBJECT_KEY）
     *   storageType='L' -> 本地存储下载（读 LOCAL_PATH）
     *
     * @param id       附件ID
     * @param response HttpServletResponse
     */
    void previewFile(Long id, HttpServletResponse response) throws Exception;

    int updateAttach(XxgkAttach attach);

    XxgkAttach selectAttachById(Long id);

    List<XxgkAttach> selectAttachList(XxgkAttach attach);

    List<XxgkAttach> selectAttachByApplyNo(String applyNo);


    List<XxgkAttach> selectAttachByOrderNo(String orderNo);


    int deleteAttachById(Long id, String updateBy);

    int deleteAttachByIds(Long[] ids, String updateBy);

    int updateDownloadCount(Long id);

    int updatePreviewUrl(Long id, String previewUrl);

    int updatePageCount(Long id, Integer pageCount);
}