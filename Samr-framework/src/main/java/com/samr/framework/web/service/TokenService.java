package com.samr.framework.web.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.samr.common.constant.CacheConstants;
import com.samr.common.constant.Constants;
import com.samr.common.core.domain.model.LoginUser;
import com.samr.common.core.redis.RedisCache;
import com.samr.common.utils.ServletUtils;
import com.samr.common.utils.StringUtils;
import com.samr.common.utils.ip.AddressUtils;
import com.samr.common.utils.ip.IpUtils;
import com.samr.common.utils.uuid.IdUtils;
import eu.bitwalker.useragentutils.UserAgent;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

/**
 * token验证处理
 *
 * @author samr
 */
@Component
public class TokenService
{
    // 令牌自定义标识
    @Value("${token.header}")
    private String header;

    // 令牌秘钥
    @Value("${token.secret}")
    private String secret;

    // 令牌有效期（默认30分钟）
    @Value("${token.expireTime}")
    private int expireTime;

    // 是否允许并发登录（false=新登录踢掉旧会话，三方安全测试要求）
    // updated by zhangxl on 20261027
    @Value("${token.is-concurrent:true}")
    private boolean isConcurrent;

    protected static final long MILLIS_SECOND = 1000;

    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    private static final Long MILLIS_MINUTE_TEN = 20 * 60 * 1000L;

    @Autowired
    private RedisCache redisCache;

    /**
     * 获取用户身份信息
     *
     * @return 用户信息
     */
    public LoginUser getLoginUser(HttpServletRequest request)
    {
        // 获取请求携带的令牌
        String token = getToken(request);
        if (StringUtils.isNotEmpty(token))
        {
            try
            {
                Claims claims = parseToken(token);
                // 解析对应的权限以及用户信息
                String uuid = (String) claims.get(Constants.LOGIN_USER_KEY);
                String userKey = getTokenKey(uuid);
                LoginUser user = redisCache.getCacheObject(userKey);
                return user;
            }
            catch (Exception e)
            {
            }
        }
        return null;
    }

    /**
     * 设置用户身份信息
     */
    public void setLoginUser(LoginUser loginUser)
    {
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken()))
        {
            refreshToken(loginUser);
        }
    }

    /**
     * 删除用户身份信息
     * updated by zhangxl on 20261027 同步清理 userId→uuid 索引 Set，避免脏数据
     */
    public void delLoginUser(String token)
    {
        if (StringUtils.isNotEmpty(token))
        {
            String userKey = getTokenKey(token);
            // 先查 LoginUser 拿到 userId（del 之后就取不到了）
            LoginUser loginUser = redisCache.getCacheObject(userKey);
            redisCache.deleteObject(userKey);
            // 从 userId 索引 Set 中移除这个 uuid，避免下次踢下线时引用已过期的 token
            if (loginUser != null && loginUser.getUser() != null)
            {
                String userIndexKey = CacheConstants.LOGIN_TOKEN_USER_KEY + loginUser.getUser().getUserId();
                redisCache.removeFromSet(userIndexKey, token);
            }
        }
    }

    /**
     * 创建令牌
     *
     * @param loginUser 用户信息
     * @return 令牌
     */
    // updated by zhangxl on 20261027 移除 checkPasswordExpired 拦截，原放在此会同时拦 SSO（OA/亚信）用户，已移回 SysLoginService.login() 仅拦原生密码登录
    // updated by zhangxl on 20261027 三方安全测试：同一用户单会话，用双 key 索引踢下线（login_tokens:{uuid} 正文 + login_tokens:user:{userId} Set 索引）
    public String createToken(LoginUser loginUser)
    {
        // 禁止并发登录时，先踢掉 Redis 中同一 userId 的所有旧 token（双 key 索引，O(1) 定位）
        if (!isConcurrent)
        {
            kickOutOldSessions(loginUser.getUser().getUserId());
        }

        String token = IdUtils.fastUUID();
        loginUser.setToken(token);
        setUserAgent(loginUser);
        refreshToken(loginUser);

        // updated by zhangxl on 20261028 索引 Set 仅单会话模式维护：允许并发时无人消费此索引，
        // 写入只会随登录次数累积脏数据（Set 无 TTL 无清理），故收进同一开关分支
        if (!isConcurrent)
        {
            addToUserIndex(loginUser.getUser().getUserId(), token);
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.LOGIN_USER_KEY, token);
        return createToken(claims);
    }

    /**
     * 验证令牌有效期，相差不足20分钟，自动刷新缓存
     *
     * @param loginUser
     * @return 令牌
     */
    public void verifyToken(LoginUser loginUser)
    {
        long expireTime = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireTime - currentTime <= MILLIS_MINUTE_TEN)
        {
            refreshToken(loginUser);
        }
    }

    /**
     * 刷新令牌有效期
     *
     * @param loginUser 登录信息
     */
    public void refreshToken(LoginUser loginUser)
    {
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
        // 根据uuid将loginUser缓存
        String userKey = getTokenKey(loginUser.getToken());
        redisCache.setCacheObject(userKey, loginUser, expireTime, TimeUnit.MINUTES);
    }

    /**
     * 设置用户代理信息
     *
     * @param loginUser 登录信息
     */
    public void setUserAgent(LoginUser loginUser)
    {
        UserAgent userAgent = UserAgent.parseUserAgentString(ServletUtils.getRequest().getHeader("User-Agent"));
        String ip = IpUtils.getIpAddr();
        loginUser.setIpaddr(ip);
        loginUser.setLoginLocation(AddressUtils.getRealAddressByIP(ip));
        loginUser.setBrowser(userAgent.getBrowser().getName());
        loginUser.setOs(userAgent.getOperatingSystem().getName());
    }

    /**
     * 从数据声明生成令牌
     *
     * @param claims 数据声明
     * @return 令牌
     */
    private String createToken(Map<String, Object> claims)
    {
        String token = Jwts.builder()
                .setClaims(claims)
                .signWith(SignatureAlgorithm.HS512, secret).compact();
        return token;
    }

    /**
     * 从令牌中获取数据声明
     *
     * @param token 令牌
     * @return 数据声明
     */
    private Claims parseToken(String token)
    {
        return Jwts.parser()
                .setSigningKey(secret)
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 从令牌中获取用户名
     *
     * @param token 令牌
     * @return 用户名
     */
    public String getUsernameFromToken(String token)
    {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * 获取请求token
     *
     * @param request
     * @return token
     */
    private String getToken(HttpServletRequest request)
    {
        String token = request.getHeader(header);
        if (StringUtils.isNotEmpty(token) && token.startsWith(Constants.TOKEN_PREFIX))
        {
            token = token.replace(Constants.TOKEN_PREFIX, "");
        }
        return token;
    }

    private String getTokenKey(String uuid)
    {
        return CacheConstants.LOGIN_TOKEN_KEY + uuid;
    }

    /**
     * 踢掉 Redis 中同一 userId 的所有旧登录态
     * updated by zhangxl on 20261027 双 key 索引方案：通过 login_tokens:user:{userId} Set O(1) 定位所有旧 uuid
     * 比 KEYS 全库遍历高效，不阻塞 Redis
     *
     * @param userId 用户 ID
     */
    private void kickOutOldSessions(Long userId)
    {
        String userIndexKey = CacheConstants.LOGIN_TOKEN_USER_KEY + userId;
        Set<String> oldUuids = redisCache.getCacheSet(userIndexKey);
        if (oldUuids == null || oldUuids.isEmpty())
        {
            return; // 新用户首次登录，没有旧会话
        }
        // 逐个删除旧 token 正文
        for (String uuid : oldUuids)
        {
            redisCache.deleteObject(CacheConstants.LOGIN_TOKEN_KEY + uuid);
        }
        // 清旧索引 Set，新 token 创建后 addToUserIndex 会重建
        redisCache.deleteObject(userIndexKey);
    }

    /**
     * 将新 token uuid 加入 userId → uuid 索引 Set
     * updated by zhangxl on 20261027 双 key 索引的写入端
     */
    private void addToUserIndex(Long userId, String tokenUuid)
    {
        String userIndexKey = CacheConstants.LOGIN_TOKEN_USER_KEY + userId;
        redisCache.addToSet(userIndexKey, tokenUuid);
    }
}
