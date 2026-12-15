package com.samr.xxgk.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.samr.common.utils.StringUtils;
import com.samr.xxgk.domain.XxgkUser;
import com.samr.xxgk.mapper.XxgkUserMapper;
import com.samr.xxgk.service.IXxgkUserService;
import com.samr.xxgk.utils.DesensitizeUtils;
import com.samr.xxgk.utils.SensitiveCryptoHelper;

/**
 * 信息公开申请用户同步表 Service实现
 * 存储亚信统一认证平台同步的自然人、法人实名信息
 *
 * @author samr
 */
@Service
public class XxgkUserServiceImpl implements IXxgkUserService
{
    @Autowired
    private XxgkUserMapper xxgkUserMapper;

    @Override
    public XxgkUser selectBySsoUserId(String ssoUserId)
    {
        return xxgkUserMapper.selectBySsoUserId(ssoUserId);
    }

    @Override
    public XxgkUser selectXxgkUserById(Long userId)
    {
        return xxgkUserMapper.selectXxgkUserById(userId);
    }

    @Override
    public List<XxgkUser> selectXxgkUserList(XxgkUser xxgkUser)
    {
        return xxgkUserMapper.selectXxgkUserList(xxgkUser);
    }

    @Override
    public int insertXxgkUser(XxgkUser xxgkUser)
    {
        // 20261128 敏感字段改造：内网代录同样需要加密/脱敏，与 SSO 同步、申请单写入口径一致
        fillMaskFields(xxgkUser);
        return xxgkUserMapper.insertXxgkUser(xxgkUser);
    }

    @Override
    public int updateXxgkUser(XxgkUser xxgkUser)
    {
        fillMaskFields(xxgkUser);
        return xxgkUserMapper.updateXxgkUser(xxgkUser);
    }

    @Override
    public int deleteXxgkUserById(Long userId, String updateBy)
    {
        return xxgkUserMapper.deleteXxgkUserById(userId, updateBy);
    }

    @Override
    public int deleteXxgkUserByIds(Long[] userIds, String updateBy)
    {
        return xxgkUserMapper.deleteXxgkUserByIds(userIds, updateBy);
    }

    /**
     * 内网代录用户：按明文字段自动补全 SM 密文 + MASK 脱敏
     * 仅当明文非空时覆盖，避免编辑时清空明文导致 SM/MASK 被误清
     * 脱敏口径与 SSO 同步（SamrSsoAuthController）保持一致
     */
    private void fillMaskFields(XxgkUser user)
    {
        if (user == null) return;

        if (StringUtils.isNotEmpty(user.getIdCardNumber()))
        {
            user.setIdCardNumberSm(SensitiveCryptoHelper.encrypt(user.getIdCardNumber()));
            user.setIdCardNumberMask(DesensitizeUtils.idCard(user.getIdCardNumber()));
        }
        if (StringUtils.isNotEmpty(user.getPhone()))
        {
            user.setPhoneSm(SensitiveCryptoHelper.encrypt(user.getPhone()));
            user.setPhoneMask(DesensitizeUtils.phone(user.getPhone()));
        }
        if (StringUtils.isNotEmpty(user.getEmail()))
        {
            user.setEmailSm(SensitiveCryptoHelper.encrypt(user.getEmail()));
            user.setEmailMask(DesensitizeUtils.email(user.getEmail()));
        }
        if (StringUtils.isNotEmpty(user.getAddress()))
        {
            user.setAddressSm(SensitiveCryptoHelper.encrypt(user.getAddress()));
            user.setAddressMask(DesensitizeUtils.maskMiddle(user.getAddress(), 3, 3));
        }
        if (StringUtils.isNotEmpty(user.getLegalCertNo()))
        {
            user.setLegalCertNoSm(SensitiveCryptoHelper.encrypt(user.getLegalCertNo()));
            user.setLegalCertNoMask(DesensitizeUtils.idCard(user.getLegalCertNo()));
        }
        if (StringUtils.isNotEmpty(user.getLegalMobile()))
        {
            user.setLegalMobileSm(SensitiveCryptoHelper.encrypt(user.getLegalMobile()));
            user.setLegalMobileMask(DesensitizeUtils.phone(user.getLegalMobile()));
        }
    }
}