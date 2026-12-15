<template>
  <div class="sso-callback">
    <div class="sso-callback-box">
      <div v-if="loading" class="sso-loading">
        <i class="el-icon-loading"></i>
        <p>正在登录，请稍候...</p>
      </div>
      <div v-else class="sso-error">
        <i class="el-icon-warning" style="color: #E6A23C;"></i>
        <p class="error-msg">{{ errorMsg }}</p>
        <el-button type="primary" size="small" @click="goLogin">返回登录</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { setToken } from "@/utils/auth";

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
        // 认证成功，保存token并跳转首页（permission.js会自动拉取用户信息并生成路由）
        setToken(token);
        this.$store.commit("SET_TOKEN", token);
        const redirect = this.$route.query.redirect || "/";
        this.$router.push({ path: redirect }).catch(() => {});
      } else {
        // 认证失败，显示错误信息
        this.loading = false;
        this.errorMsg = error ? decodeURIComponent(error) : "SSO认证失败，请稍后重试";
      }
    },
    goLogin() {
      this.$router.push({ path: "/login" }).catch(() => {});
    }
  }
};
</script>

<style rel="stylesheet/scss" lang="scss">
.sso-callback {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  background: #f0f2f5;
}
.sso-callback-box {
  text-align: center;
  .sso-loading {
    i {
      font-size: 40px;
      color: #409EFF;
    }
    p {
      margin-top: 15px;
      color: #606266;
      font-size: 14px;
    }
  }
  .sso-error {
    i {
      font-size: 40px;
    }
    .error-msg {
      margin: 15px 0;
      color: #F56C6C;
      font-size: 14px;
    }
  }
}
</style>
