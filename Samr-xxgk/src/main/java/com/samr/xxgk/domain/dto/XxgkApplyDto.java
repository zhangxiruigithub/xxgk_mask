package com.samr.xxgk.domain.dto;

import com.samr.xxgk.domain.XxgkApply;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;

/**
 * 申请受理单 DTO
 * 继承 XxgkApply,扩展附件关联字段
 *
 * ★ 附件传递约定（极简版，一切围绕 XXGK_ATTACH 两阶段上传）：
 *   ① uploadTemp 先落库 XXGK_ATTACH，返回真实 attachId
 *   ② 前端把 attachId 直接塞到父类字段：
 *        natureIdcardFront = frontAttachId   (String)
 *        natureIdcardBack  = backAttachId    (String)
 *        entLicensePhoto   = licenseAttachId (String)
 *   ③ 申请材料附件列表只传 attachId：attachmentFileIds = [id1, id2, ...]
 *   ④ 后端 Service 直接从父类字段 parse Long，调 batchPromoteTemp 转正
 *
 *   证件照/营业执照不需要 DTO 额外字段！attachId 已在父类 natureIdcardFront/Back/entLicensePhoto 里。
 *   申请材料列表只需要 List<Long>，不需要 List<XxgkAttach>。
 *
 *   本 DTO 新增字段：isSubmit（意图标记）+ attachmentFileIds + deletedAttachIds
 *
 * @author samr
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class XxgkApplyDto extends XxgkApply
{
    private static final long serialVersionUID = 1L;

    /**
     * ★ 意图标记：保存还是提交？
     *   false/null → 保存草稿（insert 后结束，不触发状态机）
     *   true      → 提交（insert 后触发 SUBMIT_APPLICATION 状态机）
     *
     *   前端统一传 applyStatus=DRAFT（数据库状态），isSubmit 单独标记意图。
     *   —— 父类 applyStatus 是纯粹的数据库状态字段，不再承担"意图表达"的职责
     */
    private Boolean isSubmit;

    /**
     * 申请材料附件的 attachId 列表（APPLY_MAT 类型）
     *
     * ★ 前端传 [9001, 9002, 9003] 这样的 Long 列表，不需要整个 XxgkAttach 对象
     *   —— uploadTemp 已把完整附件信息落库 XXGK_ATTACH，这里只需要 attachId 来做转正 UPDATE
     */
    private List<Long> attachmentFileIds;

    /**
     * 本次提交中被删除的附件 attachId 列表
     * 编辑场景：用户删除已有 applyNo 关联的附件，前端收集后传给后端做软删除(DELETED_FLG=1)
     * 新建场景：暂存模式下用户删了又加，旧的 temp attachId 也放这里
     */
    private List<Long> deletedAttachIds;


}
