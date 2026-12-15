package com.samr.xxgk.dto;

import com.alibaba.fastjson2.JSONObject;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.Serializable;

/**
 * 竹云 OA SSO 用户信息响应对象
 * 对应 v0.1 文档 getUserInfo 接口返回值
 *
 * @author samr
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OaUserInfoDto implements Serializable
{
    private static final long serialVersionUID = 1L;

    // ===== 核心字段（对应 v0.1 getUserInfo 返回值）=====

    /** 用户唯一标识 → 存 sys_user.auth_user_id */
    private String uid;

    /** 登录名 → sys_user.user_name（自动注册时加 oa_ 前缀） */
    private String loginName;

    /** 显示名/中文姓名 → sys_user.nick_name */
    private String displayName;

    /** 手机号 → sys_user.phonenumber */
    private String mobile;

    /** 邮箱（可能为 null）→ sys_user.email */
    private String mail;

    /** 工号（当前返回空字符串） */
    private String employeeNumber;

    // ===== 组织机构字段 =====

    /** 组织编码，如 test001 */
    private String orgNumber;

    /** 组织路径（最适合展示），如 /国家市场监督管理总局/测试部门/ */
    private String orgNamePath;

    /** 组织编码路径，如 /100000000/test001/ */
    private String orgCodePath;

    /**
     * 组织名称（嵌套 JSON 字符串，需解析）
     * 示例：{"code":"test001","name":"测试部门","guid":"..."}
     */
    private String givenName;

    /** 角色列表 JSON 字符串，如 ["jiazhikai"] */
    private String spRoleList;

    // ===== 以下为其他字段（按需扩展）=====

    /** 出生日期 */
    private String birthDay;

    /** 性别 */
    private String gender;

    /** 身份证号 */
    private String identityNumber;

    /** 证件类型 */
    private String identityType;

    /** 职务 */
    private String title;

    /** 岗位号 */
    private String positionNumber;

    /** 微信 */
    private String wechatNo;

    /** 拼音缩写 */
    private String pinyinShortName;

    /** 应用名称列表 */
    private String spNameList;

    /** 更新时间 */
    private String updateDate;

    /** 改密码时间 */
    private String changePwdAt;

    /** 密码策略 */
    private String pwdPolicy;

    /** 安全账号有效 */
    private Integer secAccValid;

    /** 上次登录 */
    private String lastLogin;

    // ===== 兼容旧代码的 getter 别名 =====

    /**
     * @deprecated 请直接使用 getUid()
     */
    @Deprecated
    public String getId()
    {
        return uid;
    }

    /**
     * @deprecated 请直接使用 getDisplayName()
     */
    @Deprecated
    public String getName()
    {
        return displayName;
    }

    /**
     * @deprecated 请直接使用 getMobile()
     */
    @Deprecated
    public String getPhone()
    {
        return mobile;
    }

    /**
     * @deprecated 请直接使用 getMail()
     */
    @Deprecated
    public String getEmail()
    {
        return mail;
    }

    /**
     * @deprecated 请直接使用 getOrgNamePath()
     */
    @Deprecated
    public String getOrganization()
    {
        return orgNamePath;
    }

    // ===== 工具方法：解析 givenName 取组织名称 =====

    /**
     * 从 givenName 嵌套 JSON 中解析出组织名称
     * givenName 示例：{"code":"test001","name":"测试部门","guid":"..."}
     *
     * @return 组织名称，如 "测试部门"；解析失败或 givenName 为空返回 null
     */
    public String getOrgName()
    {
        if (givenName == null || givenName.isEmpty())
        {
            return null;
        }
        try
        {
            JSONObject json = JSONObject.parseObject(givenName);
            return json.getString("name");
        }
        catch (Exception e)
        {
            return null;
        }
    }

    // ===== standard getters and setters =====

    public String getUid()
    {
        return uid;
    }

    public void setUid(String uid)
    {
        this.uid = uid;
    }

    public String getLoginName()
    {
        return loginName;
    }

    public void setLoginName(String loginName)
    {
        this.loginName = loginName;
    }

    public String getDisplayName()
    {
        return displayName;
    }

    public void setDisplayName(String displayName)
    {
        this.displayName = displayName;
    }

    public String getMobile()
    {
        return mobile;
    }

    public void setMobile(String mobile)
    {
        this.mobile = mobile;
    }

    public String getMail()
    {
        return mail;
    }

    public void setMail(String mail)
    {
        this.mail = mail;
    }

    public String getEmployeeNumber()
    {
        return employeeNumber;
    }

    public void setEmployeeNumber(String employeeNumber)
    {
        this.employeeNumber = employeeNumber;
    }

    public String getOrgNumber()
    {
        return orgNumber;
    }

    public void setOrgNumber(String orgNumber)
    {
        this.orgNumber = orgNumber;
    }

    public String getOrgNamePath()
    {
        return orgNamePath;
    }

    public void setOrgNamePath(String orgNamePath)
    {
        this.orgNamePath = orgNamePath;
    }

    public String getOrgCodePath()
    {
        return orgCodePath;
    }

    public void setOrgCodePath(String orgCodePath)
    {
        this.orgCodePath = orgCodePath;
    }

    public String getGivenName()
    {
        return givenName;
    }

    public void setGivenName(String givenName)
    {
        this.givenName = givenName;
    }

    public String getSpRoleList()
    {
        return spRoleList;
    }

    public void setSpRoleList(String spRoleList)
    {
        this.spRoleList = spRoleList;
    }

    public String getBirthDay()
    {
        return birthDay;
    }

    public void setBirthDay(String birthDay)
    {
        this.birthDay = birthDay;
    }

    public String getGender()
    {
        return gender;
    }

    public void setGender(String gender)
    {
        this.gender = gender;
    }

    public String getIdentityNumber()
    {
        return identityNumber;
    }

    public void setIdentityNumber(String identityNumber)
    {
        this.identityNumber = identityNumber;
    }

    public String getIdentityType()
    {
        return identityType;
    }

    public void setIdentityType(String identityType)
    {
        this.identityType = identityType;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public String getPositionNumber()
    {
        return positionNumber;
    }

    public void setPositionNumber(String positionNumber)
    {
        this.positionNumber = positionNumber;
    }

    public String getWechatNo()
    {
        return wechatNo;
    }

    public void setWechatNo(String wechatNo)
    {
        this.wechatNo = wechatNo;
    }

    public String getPinyinShortName()
    {
        return pinyinShortName;
    }

    public void setPinyinShortName(String pinyinShortName)
    {
        this.pinyinShortName = pinyinShortName;
    }

    public String getSpNameList()
    {
        return spNameList;
    }

    public void setSpNameList(String spNameList)
    {
        this.spNameList = spNameList;
    }

    public String getUpdateDate()
    {
        return updateDate;
    }

    public void setUpdateDate(String updateDate)
    {
        this.updateDate = updateDate;
    }

    public String getChangePwdAt()
    {
        return changePwdAt;
    }

    public void setChangePwdAt(String changePwdAt)
    {
        this.changePwdAt = changePwdAt;
    }

    public String getPwdPolicy()
    {
        return pwdPolicy;
    }

    public void setPwdPolicy(String pwdPolicy)
    {
        this.pwdPolicy = pwdPolicy;
    }

    public Integer getSecAccValid()
    {
        return secAccValid;
    }

    public void setSecAccValid(Integer secAccValid)
    {
        this.secAccValid = secAccValid;
    }

    public String getLastLogin()
    {
        return lastLogin;
    }

    public void setLastLogin(String lastLogin)
    {
        this.lastLogin = lastLogin;
    }
}
