<template>
  <div class="login">
    <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
      <!-- 标题：点击展开/收起账密登录（应急通道） -->
      <h3 class="title" @click="showPwdLogin = !showPwdLogin">政府信息公开在线申请-内网管理后台</h3>
      <!-- OA 统一认证登录（默认显示） -->
      <el-button
        type="primary"
        icon="el-icon-link"
        style="width:100%; margin-bottom: 10px;"
        @click="handleOaLogin"
      >OA统一认证登录</el-button>
      <!-- 账密登录（点击标题展开） -->
      <div v-show="showPwdLogin" class="pwd-login-panel">
        <div class="oa-login-divider">
          <span class="divider-text">账密登录（应急）</span>
        </div>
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
        <el-form-item prop="code" v-if="captchaEnabled">
          <el-input
            v-model="loginForm.code"
            auto-complete="off"
            placeholder="验证码"
            style="width: 63%"
            @keyup.enter.native="handleLogin"
          >
            <svg-icon slot="prefix" icon-class="validCode" class="el-input__icon input-icon" />
          </el-input>
          <div class="login-code">
            <img :src="codeUrl" @click="getCode" class="login-code-img"/>
          </div>
        </el-form-item>
        <el-form-item style="width:100%;">
          <el-button
            :loading="loading"
            size="medium"
            type="primary"
            style="width:100%;"
            @click.native.prevent="handleLogin"
          >
            <span v-if="!loading">登 录</span>
            <span v-else>登 录 中...</span>
          </el-button>
          <div style="float: right;" v-if="register">
            <router-link class="link-type" :to="'/register'">立即注册</router-link>
          </div>
        </el-form-item>
      </div>
    </el-form>
    <!--  底部  -->
    <div class="el-login-footer">
      <span>Copyright © 2026 政府信息公开在线申请系统 All Rights Reserved.</span>
    </div>
    <!-- updated by zhangxl on 20261027 三方安全测试 90 天强制改密：密码过期后登录页弹出改密对话框 -->
    <el-dialog title="密码已过期，请修改密码" :visible.sync="pwdDialogVisible" width="420px" :close-on-click-modal="false" center>
      <el-form ref="pwdForm" :model="pwdForm" :rules="pwdRules" label-width="90px">
        <el-form-item label="用户名">
          <el-input v-model="pwdForm.username" disabled />
        </el-form-item>
        <el-form-item label="旧密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" placeholder="请输入旧密码" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" placeholder="≥8位，含大小写/数字/特殊字符至少3种" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="再次输入新密码" show-password />
        </el-form-item>
        <!-- updated by zhangxl on 20261027 匿名改密接口防暴破：弹窗验证码，与登录页共用 getCode 刷新 -->
        <el-form-item v-if="captchaEnabled" label="验证码" prop="code">
          <el-input v-model="pwdForm.code" auto-complete="off" placeholder="验证码" style="width: 63%" @keyup.enter.native="handleForceUpdatePwd" />
          <div class="login-code" @click="getCode">
            <img :src="codeUrl" class="login-code-img" />
          </div>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button @click="pwdDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdLoading" @click="handleForceUpdatePwd">确认修改</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getCodeImg } from "@/api/login";
import request from '@/utils/request'

export default {
  name: "Login",
  data() {
    return {
      // 账密登录是否展开（默认隐藏，点击标题展开，作为应急通道）
      showPwdLogin: false,
      codeUrl: "",
      loginForm: {
        username: "admin",
        password: "admin123",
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
      loading: false,
      // 验证码开关
      captchaEnabled: true,
      // 注册开关
      register: false,
      redirect: undefined,
      // updated by zhangxl on 20261027 三方安全测试 90 天强制改密对话框
      pwdDialogVisible: false,
      pwdLoading: false,
      pwdForm: {
        username: '',
        oldPassword: '',
        newPassword: '',
        confirmPassword: '',
        // updated by zhangxl on 20261027 匿名改密接口防暴破，弹窗携带验证码（与登录页共用验证码状态）
        code: ''
      },
      pwdRules: {
        oldPassword: [{ required: true, trigger: 'blur', message: '请输入旧密码' }],
        newPassword: [{ required: true, trigger: 'blur', message: '请输入新密码' }],
        confirmPassword: [{ required: true, trigger: 'blur', message: '请再次输入新密码' }],
        code: [{ required: true, trigger: 'blur', message: '请输入验证码' }]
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
  created() {
    this.getCode();
  },
  methods: {
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled;
        if (this.captchaEnabled) {
          this.codeUrl = "data:image/gif;base64," + res.img;
          this.loginForm.uuid = res.uuid;
        }
      });
    },
    handleOaLogin() {
      // 跳转到后端竹云OA SSO登录接口，后端会重定向到竹云OA授权页
      window.location.href = process.env.VUE_APP_BASE_API + '/xxgk/auth/oa/login';
    },
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (valid) {
          this.loading = true;
          this.$store.dispatch("Login", this.loginForm).then(() => {
            this.$router.push({ path: this.redirect || "/" }).catch(()=>{});
          }).catch((err) => {
            this.loading = false;
            // updated by zhangxl on 20261027 三方安全测试 90 天强制改密：后端返回 4011，弹出改密对话框
            if (err && err.code === 4011) {
              this.pwdForm.username = this.loginForm.username;
              this.pwdForm.oldPassword = this.loginForm.password;
              // updated by zhangxl on 20261027 登录尝试已消费当前验证码，弹窗打开前刷新新图
              this.getCode();
              this.pwdDialogVisible = true;
              this.$message.warning(err.msg || '密码已超过90天有效期，请修改密码后登录');
              return;
            }
            if (this.captchaEnabled) {
              this.getCode();
            }
          });
        }
      });
    },
    // updated by zhangxl on 20261027 三方安全测试 90 天强制改密：调后端免登录接口改密，成功后自动回登录
    handleForceUpdatePwd() {
      this.$refs.pwdForm.validate((valid) => {
        if (!valid) return;
        this.pwdLoading = true;
        request({
          url: '/system/user/profile/forceUpdatePwd',
          method: 'post',
          data: {
            username: this.pwdForm.username,
            oldPassword: this.pwdForm.oldPassword,
            newPassword: this.pwdForm.newPassword,
            confirmPassword: this.pwdForm.confirmPassword,
            // updated by zhangxl on 20261027 验证码随匿名改密请求提交，uuid 与登录页共用
            code: this.pwdForm.code,
            uuid: this.loginForm.uuid
          },
          headers: { isToken: false }
        }).then(() => {
          this.pwdLoading = false;
          this.pwdDialogVisible = false;
          this.$message.success('密码修改成功，请重新登录');
          // 重置改密表单
          this.pwdForm = { username: '', oldPassword: '', newPassword: '', confirmPassword: '', code: '' };
          this.$refs.pwdForm.resetFields();
          // 刷新登录验证码
          if (this.captchaEnabled) {
            this.getCode();
          }
        }).catch(() => {
          this.pwdLoading = false;
        });
      });
    }
  }
};
</script>

<style rel="stylesheet/scss" lang="scss">
.login {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  background-image: url("../assets/images/login-background.jpg");
  background-size: cover;
}
.title {
  margin: 0px auto 30px auto;
  text-align: center;
  color: #707070;
}

.login-form {
  border-radius: 6px;
  background: #ffffff;
  width: 400px;
  padding: 25px 25px 5px 25px;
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
}
.oa-login-divider {
  display: flex;
  align-items: center;
  text-align: center;
  margin: 15px 0;
}
.oa-login-divider::before,
.oa-login-divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #DCDFE6;
}
.divider-text {
  padding: 0 12px;
  font-size: 12px;
  color: #909399;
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
.el-login-footer {
  height: 40px;
  line-height: 40px;
  position: fixed;
  bottom: 0;
  width: 100%;
  text-align: center;
  color: #fff;
  font-family: Arial;
  font-size: 12px;
  letter-spacing: 1px;
}
.login-code-img {
  height: 38px;
}
</style>
