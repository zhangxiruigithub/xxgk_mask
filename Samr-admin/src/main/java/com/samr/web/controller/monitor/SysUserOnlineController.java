package com.samr.web.controller.monitor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.samr.common.annotation.Log;
import com.samr.common.constant.CacheConstants;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.domain.model.LoginUser;
import com.samr.common.core.page.TableDataInfo;
import com.samr.common.core.redis.RedisCache;
import com.samr.common.enums.BusinessType;
import com.samr.common.utils.StringUtils;
import com.samr.system.domain.SysUserOnline;
import com.samr.system.service.ISysUserOnlineService;

/**
 * 在线用户监控
 * 
 * @author samr
 */
@RestController
@RequestMapping("/monitor/online")
public class SysUserOnlineController extends BaseController
{
    @Autowired
    private ISysUserOnlineService userOnlineService;

    @Autowired
    private RedisCache redisCache;

    @PreAuthorize("@ss.hasPermi('monitor:online:list')")
    @GetMapping("/list")
    public TableDataInfo list(String ipaddr, String userName)
    {
        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        List<SysUserOnline> userOnlineList = new ArrayList<SysUserOnline>();
        for (String key : keys)
        {
            // updated by zhangxl on 20261029 双保险：跳过单会话索引 Set（兼容旧前缀 login_tokens:user: 和新前缀 login_user_index:），避免 WRONGTYPE
            if (key.startsWith(CacheConstants.LOGIN_TOKEN_USER_KEY)
                || key.startsWith(CacheConstants.LOGIN_TOKEN_KEY + "user:"))
            {
                continue;
            }
            LoginUser user = redisCache.getCacheObject(key);
            if (StringUtils.isNotEmpty(ipaddr) && StringUtils.isNotEmpty(userName))
            {
                userOnlineList.add(userOnlineService.selectOnlineByInfo(ipaddr, userName, user));
            }
            else if (StringUtils.isNotEmpty(ipaddr))
            {
                userOnlineList.add(userOnlineService.selectOnlineByIpaddr(ipaddr, user));
            }
            else if (StringUtils.isNotEmpty(userName) && StringUtils.isNotNull(user.getUser()))
            {
                userOnlineList.add(userOnlineService.selectOnlineByUserName(userName, user));
            }
            else
            {
                userOnlineList.add(userOnlineService.loginUserToUserOnline(user));
            }
        }
        Collections.reverse(userOnlineList);
        userOnlineList.removeAll(Collections.singleton(null));
        return getDataTable(userOnlineList);
    }

    /**
     * 强退用户
     */
    @PreAuthorize("@ss.hasPermi('monitor:online:forceLogout')")
    @Log(title = "在线用户", businessType = BusinessType.FORCE)
    // updated by zhangxl on 20261027 三方安全测试：DELETE 改 POST，路径参数改为 RequestBody Map
    @PostMapping("/forceLogout")
    public AjaxResult forceLogout(@RequestBody Map<String, String> params)
    {
        String tokenId = params.get("tokenId");
        String userKey = CacheConstants.LOGIN_TOKEN_KEY + tokenId;
        // updated by zhangxl on 20261029 与 TokenService.delLoginUser 对齐：先查 LoginUser 拿 userId，删正文后同步清索引 Set
        LoginUser loginUser = redisCache.getCacheObject(userKey);
        redisCache.deleteObject(userKey);
        if (loginUser != null && loginUser.getUser() != null)
        {
            String userIndexKey = CacheConstants.LOGIN_TOKEN_USER_KEY + loginUser.getUser().getUserId();
            redisCache.removeFromSet(userIndexKey, tokenId);
        }
        return success();
    }
}
