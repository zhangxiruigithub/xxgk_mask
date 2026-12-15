<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-title"  @click="showEmergency = !showEmergency">
        <h2>政府信息公开申请</h2>
          <p>互联网申请平台</p>
      </div>
      <div class="login-form">
        <div class="sso-entry">
          <p class="entry-desc">本系统通过统一身份认证平台登录</p>
          <el-button
            type="primary"
            class="entry-btn"
            :loading="loading"
            @click="handleSsoLogin('NATURAL')"
          >
            <span>统一平台登录</span>
          </el-button>
          <el-button
            v-show="false"
            type="primary"
            class="entry-btn entry-btn-ent"
            :loading="loading"
            @click="handleSsoLogin('CORP')"
          >
            <span>法人登录</span>
          </el-button>
        </div>

        <!-- 紧急登录（亚信不可用时使用） -->
        <div class="emergency-login" v-show="showEmergency">
          <div class="divider">
            <span class="divider-text">或</span>
          </div>
          <div class="emergency-toggle" @click="showEmergency = !showEmergency">
            <i :class="showEmergency ? 'el-icon-arrow-down' : 'el-icon-arrow-right'" />
            <span>账号密码登录（测试用）</span>
          </div>

          <el-collapse-transition>
            <div>
              <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="emergency-form">
                <el-form-item prop="username">
                  <el-input
                    v-model="loginForm.username"
                    type="text"
                    auto-complete="off"
                    placeholder="账号"
                  >
                    <svg-icon slot="prefix" icon-class="user" class="el-input__icon input-icon" />
                  </el-input>
                </el-form-item>
                <el-form-item prop="password">
                  <el-input
                    v-model="loginForm.password"
                    type="password"
                    auto-complete="off"
                    placeholder="密码"
                    @keyup.enter.native="handleLogin"
                  >
                    <svg-icon slot="prefix" icon-class="password" class="el-input__icon input-icon" />
                  </el-input>
                </el-form-item>
                <el-form-item v-if="captchaEnabled" prop="code">
                  <el-input
                    v-model="loginForm.code"
                    auto-complete="off"
                    placeholder="验证码"
                    class="code-input"
                    @keyup.enter.native="handleLogin"
                  >
                    <svg-icon slot="prefix" icon-class="validCode" class="el-input__icon input-icon" />
                  </el-input>
                  <div class="login-code" @click="getCode">
                    <img :src="codeUrl" class="login-code-img" />
                  </div>
                </el-form-item>
                <el-form-item style="width:100%;">
                  <el-button
                    :loading="loginLoading"
                    size="medium"
                    type="primary"
                    style="width:100%;"
                    @click.native.prevent="handleLogin"
                  >
                    <span v-if="!loginLoading">登 录</span>
                    <span v-else>登 录 中...</span>
                  </el-button>
                </el-form-item>
              </el-form>
            </div>
          </el-collapse-transition>
        </div>

        <!-- 亚信 SSO 调试面板（临时，联调完成后删除） -->
        <div class="sso-debug-panel" style="display:none;">
          <div class="divider">
            <span class="divider-text">调试</span>
          </div>
          <div class="emergency-toggle" @click="showDebug = !showDebug">
            <i :class="showDebug ? 'el-icon-arrow-down' : 'el-icon-arrow-right'" />
            <span>亚信 SSO 调试面板</span>
            <span class="emergency-hint">（临时，联调后删除）</span>
          </div>

          <el-collapse-transition>
            <div v-show="showDebug" class="debug-content">
              <!-- 调试按钮 -->
              <div class="debug-buttons">
                <el-button size="mini" type="info" @click="debugCertInfo" :loading="debugLoading.certInfo">
                  1. 证书信息
                </el-button>
                <el-button size="mini" type="warning" @click="debugInit" :loading="debugLoading.init">
                  2. 初始化SDK
                </el-button>
                <el-button size="mini" type="success" @click="debugHeart" :loading="debugLoading.heart">
                  3. 心跳检测
                </el-button>
                <el-button size="mini" type="primary" @click="debugAllUrls" :loading="debugLoading.allUrls">
                  4. 获取所有地址
                </el-button>
                <el-button size="mini" @click="debugFakeTicket" :loading="debugLoading.fakeTicket">
                  5. 伪造ticket测试
                </el-button>
                <el-button size="mini" type="danger" @click="debugLoginUrl" :loading="debugLoading.loginUrl">
                  6. 获取登录URL
                </el-button>
              </div>

              <!-- 调试结果 -->
              <div v-if="debugResult" class="debug-result">
                <div class="debug-result-header">
                  <span>调试结果</span>
                  <el-button size="mini" type="text" @click="debugResult = null">清除</el-button>
                </div>
                <pre class="debug-json">{{ debugResult }}</pre>
              </div>
            </div>
          </el-collapse-transition>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { getCodeImg } from "@/api/login";
import {
  getCertInfo, initSdk, getHeart, getAllUrls, fakeTicket, getLoginUrl
} from "@/api/xxgk/ssoDebug";

export default {
  name: "Login",
  data() {
    return {
      // SSO 登录 loading
      loading: false,
      // 紧急登录表单展开
      showEmergency: false,
      // 验证码
      codeUrl: "",
      captchaEnabled: true,
      // 紧急登录表单
      loginForm: {
        username: "",
        password: "",
        code: "",
        uuid: ""
      },
      loginRules: {
        username: [
          { required: true, trigger: "blur", message: "请输入您的账号" }
        ],
        password: [
          { required: true, trigger: "blur", message: "请输入您的密码" }
        ],
        code: [{ required: true, trigger: "change", message: "请输入验证码" }]
      },
      loginLoading: false,
      redirect: undefined,
      // === 亚信 SSO 调试面板 ===
      showDebug: false,
      debugResult: null,
      debugLoading: {
        certInfo: false,
        init: false,
        heart: false,
        allUrls: false,
        fakeTicket: false,
        loginUrl: false
      }
    };
  },
  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect;
      },
      immediate: true
    }
  },
  methods: {
    /**
     * 跳转亚信统一认证平台
     * 后端 SamrSsoAuthController#login / loginCorp 会 sendRedirect 到亚信登录页
     * 亚信认证完成后浏览器重定向到 redirect-uri（前端 /sso/callback）携带 ticket
     * @param userType NATURAL 自然人(ACL102) / CORP 法人(ACL202)
     */
    handleSsoLogin(userType) {
      this.loading = true;
      const baseUrl = process.env.VUE_APP_BASE_API;
      const path = "CORP" === userType
        ? "/xxgk/auth/samr/login/corp"
        : "/xxgk/auth/samr/login";
      // 跳到后端入口，后端 sendRedirect 到亚信；如携带 redirect 则带回 callback
      const target = this.redirect
        ? baseUrl + path + "?redirect=" + encodeURIComponent(this.redirect)
        : baseUrl + path;
      window.location.href = target;
    },

    /** 获取验证码 */
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled;
        if (this.captchaEnabled) {
          this.codeUrl = "data:image/gif;base64," + res.img;
          this.loginForm.uuid = res.uuid;
        }
      });
    },

    /** 紧急登录（系统自带账号密码登录） */
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (valid) {
          this.loginLoading = true;
          this.$store.dispatch("Login", this.loginForm).then(() => {
            // 登录成功后统一跳目标页，申请须知拦截交由路由守卫（permission.js）判定，与 SSO callback 保持一致
            this.$router.push({ path: this.redirect || "/" }).catch(() => {})
          }).catch(() => {
            this.loginLoading = false;
            if (this.captchaEnabled) {
              this.getCode();
            }
          });
        }
      });
    },

    // ===== 亚信 SSO 调试方法（临时，联调后删除）=====

    /** 格式化JSON输出 */
    formatDebugResult(label, res) {
      const data = res.data || res;
      const time = new Date().toLocaleTimeString();
      return `[${time}] ${label}\n${JSON.stringify(data, null, 2)}`;
    },

    /** 1. 证书信息 */
    debugCertInfo() {
      this.debugLoading.certInfo = true;
      getCertInfo().then(res => {
        this.debugResult = this.formatDebugResult('证书信息', res);
      }).catch(err => {
        this.debugResult = this.formatDebugResult('证书信息(错误)', err);
      }).finally(() => {
        this.debugLoading.certInfo = false;
      });
    },

    /** 2. 初始化SDK */
    debugInit() {
      this.debugLoading.init = true;
      initSdk().then(res => {
        this.debugResult = this.formatDebugResult('初始化SDK', res);
      }).catch(err => {
        this.debugResult = this.formatDebugResult('初始化SDK(错误)', err);
      }).finally(() => {
        this.debugLoading.init = false;
      });
    },

    /** 3. 心跳检测 */
    debugHeart() {
      this.debugLoading.heart = true;
      getHeart().then(res => {
        this.debugResult = this.formatDebugResult('心跳检测', res);
      }).catch(err => {
        this.debugResult = this.formatDebugResult('心跳检测(错误)', err);
      }).finally(() => {
        this.debugLoading.heart = false;
      });
    },

    /** 4. 获取所有地址 */
    debugAllUrls() {
      this.debugLoading.allUrls = true;
      getAllUrls().then(res => {
        this.debugResult = this.formatDebugResult('所有地址(ACL102-206)', res);
      }).catch(err => {
        this.debugResult = this.formatDebugResult('所有地址(错误)', err);
      }).finally(() => {
        this.debugLoading.allUrls = false;
      });
    },

    /** 5. 伪造ticket测试 */
    debugFakeTicket() {
      this.debugLoading.fakeTicket = true;
      fakeTicket('fake_ticket_' + Date.now()).then(res => {
        this.debugResult = this.formatDebugResult('伪造ticket测试', res);
      }).catch(err => {
        this.debugResult = this.formatDebugResult('伪造ticket测试(错误)', err);
      }).finally(() => {
        this.debugLoading.fakeTicket = false;
      });
    },

    /** 6. 获取登录URL */
    debugLoginUrl() {
      this.debugLoading.loginUrl = true;
      getLoginUrl('ACL102').then(res => {
        this.debugResult = this.formatDebugResult('登录URL', res);
        const data = (res.data && res.data.data) || res.data || {};
        if (data.fullRedirectUrl) {
          this.$message.success('登录URL已获取，可复制到浏览器打开');
          this.debugResult += '\n\n>>> 在浏览器中打开上面的 fullRedirectUrl 即可走完整登录流程 <<<';
        }
      }).catch(err => {
        this.debugResult = this.formatDebugResult('登录URL(错误)', err);
      }).finally(() => {
        this.debugLoading.loginUrl = false;
      });
    }
  }
};
</script>

<style rel="stylesheet/scss" lang="scss">
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #026dc6 0%, #004a8a 100%);
}
.login-box {
  width: 420px;
  background: #fff;
  border-radius: 12px;
  padding: 40px 30px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
}
.login-title {
  text-align: center;
  margin-bottom: 30px;
  h2 { color: #026dc6; margin-bottom: 8px; }
  p { color: #909399; font-size: 14px; }
}
.sso-entry {
  text-align: center;
  .entry-desc {
    font-size: 13px;
    color: #606266;
    margin: 0 0 24px 0;
  }
  .entry-btn {
    width: 100%;
    margin-left: 0 !important;
    margin-bottom: 14px;
    height: 42px;
    font-size: 15px;
  }
  .entry-btn-ent {
    background: #fff;
    color: #026dc6;
    border-color: #026dc6;
    &:hover {
      background: #ecf5ff;
    }
  }
}
.login-tip {
  text-align: center;
  margin-top: 16px;
  span { font-size: 12px; color: #909399; }
}

/* 紧急登录区域 */
.emergency-login {

  //    暂时删除
  margin-top: 20px;
}
.divider {
  display: flex;
  align-items: center;
  text-align: center;
  margin-bottom: 16px;
  &::before,
  &::after {
    content: '';
    flex: 1;
    height: 1px;
    background: #DCDFE6;
  }
}
.divider-text {
  padding: 0 12px;
  font-size: 12px;
  color: #909399;
}
.emergency-toggle {
  text-align: center;
  cursor: pointer;
  font-size: 13px;
  color: #606266;
  user-select: none;
  margin-bottom: 16px;
  &:hover {
    color: #026dc6;
  }
  .emergency-hint {
    font-size: 11px;
    color: #C0C4CC;
  }
}
.emergency-form {
  .el-input {
    height: 38px;
    input {
      height: 38px;
    }
  }
  .input-icon {
    height: 39px;
    width: 14px;
    margin-left: 2px;
  }
  .code-input {
    width: 63%;
  }
  .login-code {
    width: 33%;
    height: 38px;
    float: right;
    img {
      cursor: pointer;
      vertical-align: middle;
    }
  }
  .login-code-img {
    height: 38px;
  }
}

/* 亚信 SSO 调试面板 */
.sso-debug-panel {
  margin-top: 20px;
}
.debug-content {
  .debug-buttons {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 12px;
    .el-button {
      margin-left: 0 !important;
      margin-bottom: 4px;
    }
  }
  .debug-result {
    border: 1px solid #DCDFE6;
    border-radius: 4px;
    background: #f5f7fa;
    margin-top: 8px;
  }
  .debug-result-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 4px 8px;
    border-bottom: 1px solid #DCDFE6;
    font-size: 12px;
    color: #606266;
    background: #fff;
  }
  .debug-json {
    margin: 0;
    padding: 8px;
    font-size: 12px;
    line-height: 1.5;
    max-height: 300px;
    overflow-y: auto;
    white-space: pre-wrap;
    word-break: break-all;
    font-family: Consolas, Monaco, monospace;
    color: #303133;
  }
}
</style>
