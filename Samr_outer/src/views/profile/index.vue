<template>
  <div class="profile-container">
    <div class="profile-card">
      <div class="profile-header">
        <div class="header-bar"></div>
        <span class="header-title">个人中心</span>
      </div>
      <div class="profile-body">
        <el-row :gutter="20">
          <el-col :span="12">
            <div class="info-item">
              <span class="info-label">用户名：</span>
              <span class="info-value">{{ user.userName }}</span>
            </div>
          </el-col>
          <el-col :span="12">
            <div class="info-item">
              <span class="info-label">昵称：</span>
              <span class="info-value">{{ user.nickName }}</span>
            </div>
          </el-col>
          <el-col :span="12">
            <div class="info-item">
              <span class="info-label">手机号：</span>
              <span class="info-value">{{ user.phonenumber }}</span>
            </div>
          </el-col>
          <el-col :span="12">
            <div class="info-item">
              <span class="info-label">邮箱：</span>
              <span class="info-value">{{ user.email }}</span>
            </div>
          </el-col>
        </el-row>
      </div>
      <div class="profile-footer">
        <el-button @click="goBack">返回</el-button>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'Profile',
  data() {
    return {
      user: {
        userName: '',
        nickName: '',
        phonenumber: '',
        email: ''
      }
    }
  },
  created() {
    this.getUserInfo()
  },
  methods: {
    getUserInfo() {
      this.$store.dispatch('GetInfo').then(res => {
        if (res.user) {
          this.user = res.user
        }
      })
    },
    goBack() {
      this.$router.go(-1)
    }
  }
}
</script>

<style lang="scss" scoped>
.profile-container {
  padding: 20px;
}
.profile-card {
  background: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}
.profile-header {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #ebeef5;
  .header-bar {
    width: 3px;
    height: 16px;
    background: #026dc6;
    margin-right: 8px;
  }
  .header-title {
    font-size: 16px;
    font-weight: bold;
    color: #303133;
  }
}
.profile-body {
  padding: 24px 20px;
}
.info-item {
  margin-bottom: 16px;
  .info-label {
    color: #909399;
    font-size: 14px;
  }
  .info-value {
    color: #303133;
    font-size: 14px;
    margin-left: 8px;
  }
}
.profile-footer {
  padding: 16px 20px;
  text-align: right;
  border-top: 1px solid #ebeef5;
}
</style>
