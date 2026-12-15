package com.samr.xxgk.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.samr.xxgk.domain.XxgkUser;

/**
 * 信息公开申请用户同步表 Mapper接口
 * 存储亚信统一认证平台同步的自然人、法人实名信息
 *
 * @author samr
 */
public interface XxgkUserMapper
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
    public int deleteXxgkUserById(@Param("userId") Long userId, @Param("updateBy") String updateBy);

    /**
     * 批量删除用户
     *
     * @param userIds 用户ID数组
     * @param updateBy 更新者
     * @return 结果
     */
    public int deleteXxgkUserByIds(@Param("userIds") Long[] userIds, @Param("updateBy") String updateBy);

    /**
     * 通过用户ID查询（包含已逻辑删除的记录）
     * 用于验证逻辑删除生效：记录仍存在，但 deleted_flg = 1
     *
     * @param userId 用户ID
     * @return 信息公开用户（含已删除）
     */
    public XxgkUser selectXxgkUserByIdIncludeDeleted(Long userId);
}