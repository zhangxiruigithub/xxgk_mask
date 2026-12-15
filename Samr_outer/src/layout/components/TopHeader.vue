<template>
  <div class="top-header">
    <!-- 左侧 Logo + 标题 -->
    <div class="header-left">
      <img class="national-emblem" src="@/assets/logo/logo.png" alt="国徽" />
      <h1 class="system-title">政府信息公开在线申请</h1>
    </div>

    <!-- 右侧：更多菜单 + 用户信息 -->
    <div class="header-right">
      <!-- 更多菜单下拉 -->
      <el-dropdown trigger="click" @command="handleMenuCommand">
        <div class="more-menu">
          <i class="el-icon-menu"></i>
          <span>更多菜单</span>
          <i class="el-icon-arrow-down"></i>
        </div>
        <el-dropdown-menu slot="dropdown">
          <el-dropdown-item command="home">首页</el-dropdown-item>
          <el-dropdown-item command="workbench">工作台管理</el-dropdown-item>
          <el-dropdown-item command="statistics">统计分析</el-dropdown-item>
        </el-dropdown-menu>
      </el-dropdown>

      <!-- 用户信息 -->
      <el-dropdown trigger="click" @command="handleUserCommand">
        <div class="user-info">
          <img class="user-avatar" :src="avatar" />
          <span class="user-role">管理端</span>
          <i class="el-icon-arrow-down"></i>
        </div>
        <el-dropdown-menu slot="dropdown">
          <el-dropdown-item command="profile">个人中心</el-dropdown-item>
          <el-dropdown-item command="setting">布局设置</el-dropdown-item>
          <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
        </el-dropdown-menu>
      </el-dropdown>
    </div>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
export default {
  name: 'TopHeader',
  computed: {
    ...mapGetters(['avatar']),
    setting: {
      get() {
        return this.$store.state.settings.showSettings
      },
      set(val) {
        this.$store.dispatch('settings/changeSetting', {
          key: 'showSettings',
          value: val
        })
      }
    }
  },
  methods: {
    handleMenuCommand(cmd) {
      this.$emit('menu-click', cmd)
    },
    handleUserCommand(cmd) {
      if (cmd === 'logout') {
        this.$confirm('确定注销并退出系统吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          this.$store.dispatch('LogOut').then(() => {
            location.href = process.env.VUE_APP_PUBLIC_PATH
          })
        }).catch(() => {})
      } else if (cmd === 'profile') {
        this.$router.push('/user/profile')
      } else if (cmd === 'setting') {
        // 打开右侧布局设置面板
        this.setting = true
      }
    }
  }
}
</script>

<style lang="scss" scoped>
.top-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 95px;
  background-color: #074FA0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 30px;
  z-index: 1000;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.header-left {
  display: flex;
  align-items: center;
}

.national-emblem {
  width: 59px;
  height: 63px;
}

.system-title {
  margin: 0 0 0 15px;
  color: #fff;
  font-size: 28px;
  font-weight: bold;
  letter-spacing: 2px;
  line-height: 95px;
}

.header-right {
  display: flex;
  align-items: center;
  height: 100%;
}

.more-menu {
  background-color: #004BAE;
  border: 1px solid #5A9BAC;
  border-radius: 4px;
  padding: 6px 12px;
  color: #fff;
  font-size: 12px;
  letter-spacing: 1px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  margin-right: 20px;
  transition: background .3s;

  &:hover {
    background-color: #0058C4;
  }
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #fff;
  font-size: 14px;
  cursor: pointer;

  .user-avatar {
    width: 32px;
    height: 32px;
    border-radius: 50%;
    border: 2px solid rgba(255, 255, 255, 0.5);
  }

  .user-role {
    margin: 0 4px;
  }
}
</style>
