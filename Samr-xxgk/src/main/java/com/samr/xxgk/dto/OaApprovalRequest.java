package com.samr.xxgk.dto;

import lombok.Data;

import java.util.List;

/**
 * @author zhang
 * @since 2026/5/15 09:53
 */

@Data
public class OaApprovalRequest {

    /** 业务系统申请编号 */
    private String applicationNo;

    /** 申请人类型（个人/企业） */
    private String applicantType;

    /** 申请人名称 */
    private String applicantName;

    /** 电子邮箱 */
    private String email;

    /** 地址及邮编 */
    private String address;

    /** 联系电话 */
    private String phone;

    /** 联系人 */
    private String contactPerson;

    /** 传真 */
    private String fax;

    /** 证件名称 */
    private String idCardType;

    /** 证件号码 */
    private String idCardNumber;

    /** 所需信息描述 */
    private String infoDescription;

    /** 用途类型 */
    private String purposeType;

    /** 具体用途 */
    private String specificPurpose;

    /** 获取方式 */
    private String obtainMethod;

    /** 附件列表（可选） */
    private List<AttachmentInfo> attachments;

    @Data
    public static class AttachmentInfo {
        private String fileName;
        private String fileUrl;
    }
}
