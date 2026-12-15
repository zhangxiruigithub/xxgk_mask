package com.samr.xxgk.service;

import java.util.List;
import com.samr.xxgk.domain.XxgkUser;

/**
 * 信息公开申请用户同步表 Service接口
 * 存储亚信统一认证平台同步的自然人、法人实名信息
 * 
 * @author samr
 */
public interface IXxgkUserService
{
    /**
     * 通过SSO用户ID查询
     * 
     * @param ssoUserId 统一认证平台用户ID
     * @return 信息公开用户
     */
    public XxgkUser selectBySsoUserId(String ssoUserId);

    /**
     * 通过用户ID查询
     *
     * @param userId 用户ID
     * @return 信息公开用户
     */
    public XxgkUser selectXxgkUserById(Long userId);

    /**
     * 查询用户列表
     *
     * @param xxgkUser 信息公开用户
     * @return 信息公开用户集合
     */
    public List<XxgkUser> selectXxgkUserList(XxgkUser xxgkUser);

    /**
     * 新增信息公开用户
     * 
     * @param xxgkUser 信息公开用户
     * @return 结果
     */
    public int insertXxgkUser(XxgkUser xxgkUser);

    /**
     * 修改信息公开用户
     * 
     * @param xxgkUser 信息公开用户
     * @return 结果
     */
    public int updateXxgkUser(XxgkUser xxgkUser);

    /**
     * 通过用户ID删除
     *
     * @param userId 用户ID
     * @param updateBy 更新者
     * @return 结果
     */
    public int deleteXxgkUserById(Long userId, String updateBy);

    /**
     * 批量删除用户
     *
     * @param userIds 用户ID数组
     * @param updateBy 更新者
     * @return 结果
     */
    public int deleteXxgkUserByIds(Long[] userIds, String updateBy);
}