package com.samr.xxgk.mapper;

import java.util.List;
import com.samr.xxgk.domain.XxgkAttach;
import org.apache.ibatis.annotations.Param;

public interface XxgkAttachMapper
{
    int insertAttach(XxgkAttach attach);

    int updateAttach(XxgkAttach attach);

    XxgkAttach selectAttachById(Long id);

    List<XxgkAttach> selectAttachList(XxgkAttach attach);

    int deleteAttachById(@Param("id") Long id, @Param("updateBy") String updateBy);

    int deleteAttachByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    int updateDownloadCount(Long id);

    int updatePreviewUrl(Long id, String previewUrl);

    int updatePageCount(Long id, Integer pageCount);

    /**
     * 根据ID查询附件（包含已逻辑删除的记录）
     * 用于验证逻辑删除生效：deletedFlg=1, deletedAt不为空
     *
     * @param id 附件ID
     * @return 附件信息（含已删除）
     */
    XxgkAttach selectAttachByIdIncludeDeleted(Long id);

    /**
     * 批量转正 temp 附件
     * 把 apply_no=null 的 temp 附件和正式申请单关联起来
     * 安全约束：WHERE 里必须加 APPLY_NO IS NULL AND DELETE_FLG = 0，
     *           防止把已转正的或已删除的改坏
     *
     * ★ 转正 = 把 temp 附件和 applyNo 关联起来
     *   attachType / attachSource 在 insertTemp 时已由前端配置好，转正不再改写
     *
     * @param applyNo   目标申请单号（必填）
     * @param orderNo   目标办理单号（OA文书场景填，其他场景 null）
     * @param attachIds 要转正的 temp attach ID 列表
     * @param updateBy  操作人用户名
     * @return 更新行数
     */
    int batchPromoteTemp(@Param("applyNo") String applyNo,
                         @Param("orderNo") String orderNo,
                         @Param("attachIds") List<Long> attachIds,
                         @Param("updateBy") String updateBy);

    /**
     * 物理删除 XXGK_ATTACH 记录
     * 注意：调用前必须先物理删除磁盘/DCS 上的物理文件！
     *       仅限用于 delete_flg=1 且 apply_no 为空的孤儿清理
     *
     * @param ids 要物理删的 attach ID 列表
     * @return 删除行数
     */
    int physicalDeleteByIds(@Param("ids") List<Long> ids);

    /**
     * 人工调整文书序号时，把该申请单下旧办理单号的附件关联跟随刷成新号
     *
     * ATTACH 为业务对象（办件人按现行号查看文书），改号后 ORDER_NO 跟随变更；
     * 物理文件（FILE_PATH/存储key）不动，仅改关联字段与显示名。
     *
     * @param applyNo    申请单号（限定范围，防止跨申请单误刷同号单据）
     * @param oldOrderNo 旧办理单号
     * @param newOrderNo 新办理单号
     * @return 更新行数
     */
    int updateOrderNoByApplyAndOld(@Param("applyNo") String applyNo,
                                   @Param("oldOrderNo") String oldOrderNo,
                                   @Param("newOrderNo") String newOrderNo);

    /**
     * 重算申请书 PDF 的显示文件名（改号后旧文件名含旧文书号）
     *
     * 仅更新 FILE_NAME 展示名（新 oaDocNo + ".pdf"），物理文件不动：
     * 下载时按 FILE_PATH 取物理文件、FILE_NAME 作保存名，改显示名零存储风险。
     *
     * @param applyNo     申请单号
     * @param newOrderNo  新办理单号（刷完关联后按新号定位）
     * @param newFileName 新显示文件名
     * @return 更新行数
     */
    int updateApplyPdfFileName(@Param("applyNo") String applyNo,
                               @Param("newOrderNo") String newOrderNo,
                               @Param("newFileName") String newFileName);
}