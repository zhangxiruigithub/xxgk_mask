<template>
  <div class="sso-callback-container">
    <div class="sso-callback-box">
      <!-- 加载中 -->
      <div v-if="loading" class="callback-status">
        <i class="el-icon-loading callback-icon"></i>
        <p class="callback-text">正在完成统一认证登录...</p>
      </div>
      <!-- 认证失败 -->
      <div v-else-if="errorMsg" class="callback-status">
        <i class="el-icon-error callback-icon callback-icon-error"></i>
        <p class="callback-text">{{ errorMsg }}</p>
        <el-button type="primary" @click="goLogin">返回登录</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { setToken } from "@/utils/auth";

/**
 * SSO 统一认证回调页面（与 OA Samr_inner callback.vue 对齐）
 *
 * 认证流程：
 * 1. 用户点击"自然人/法人登录" → 前端跳后端 /xxgk/auth/samr/login
 * 2. 后端重定向到亚信统一认证平台，亚信带 ticket 回后端 /xxgk/auth/samr/callback
 * 3. 后端完成 ticket → tokenSNO → 用户信息 → 本地 JWT 全流程
 * 4. 后端 302 重定向到本页面，URL 携带本地 JWT token 或 error
 * 5. 本页面从 URL 取 token → setToken → 跳首页（permission.js 自动拉取用户信息）
 *
 * 不再调后端 API 二次换 token，后端 callback 已完成全部认证
 */
export default {
  name: "SsoCallback",
  data() {
    return {
      loading: true,
      errorMsg: ""
    };
  },
  created() {
    this.handleCallback();
  },
  methods: {
    handleCallback() {
      const token = this.$route.query.token;
      const error = this.$route.query.error;

      if (token) {
        // 认证成功：保存本地 JWT，路由守卫会自动拉取用户信息和生成路由
        setToken(token);
        this.$store.commit("SET_TOKEN", token);
        // 统一跳目标业务页，申请须知是否拦截交由路由守卫（permission.js）判定，
        // 避免本页与守卫各判一次导致先跳业务页、再被弹回须知页
        // 默认跳到"我的申请"列表，未确认须知时守卫会自动转 /xxgk/guide 并带回 redirect
        const redirect = this.$route.query.redirect || "/xxgk/apply";
        this.$router.push({ path: redirect }).catch(() => {});
      } else if (error) {
        // 认证失败：后端已完成全流程但报错（error 被后端 encode 过）
        this.loading = false;
        this.errorMsg = decodeURIComponent(error);
      } else {
        // 异常情况：token 和 error 都没带
        this.loading = false;
        this.errorMsg = "统一认证服务未返回有效结果，请重新登录";
      }
    },
    goLogin() {
      this.$router.push({ path: "/login" });
    }
  }
};
</script>

<style rel="stylesheet/scss" lang="scss">
.sso-callback-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #026dc6 0%, #004a8a 100%);
}
.sso-callback-box {
  width: 380px;
  background: #fff;
  border-radius: 12px;
  padding: 50px 30px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  text-align: center;
}
.callback-status {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}
.callback-icon {
  font-size: 48px;
  color: #026dc6;
}
.callback-icon-error {
  color: #f56c6c;
}
.callback-text {
  font-size: 14px;
  color: #606266;
  margin: 0;
}
</style>
