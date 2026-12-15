<template>
  <div class="top-header">
    <!-- 左侧 Logo + 标题 + 侧边栏折叠按钮 -->
    <div class="header-left">
      <!-- 侧边栏折叠/展开按钮 -->
      <div class="sidebar-toggle" @click="toggleSideBar" :title="sidebar.opened ? '折叠菜单' : '展开菜单'">
        <svg
          :class="{'is-active': !sidebar.opened}"
          class="hamburger"
          viewBox="0 0 1024 1024"
          xmlns="http://www.w3.org/2000/svg"
          width="20"
          height="20"
        >
          <path d="M408 442h480c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8H408c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8zm-8 204c0 4.4 3.6 8 8 8h480c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8H408c-4.4 0-8 3.6-8 8v56zm504-486H120c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8h784c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8zm0 632H120c-4.4 0-8 3.6-8 8v56c0 4.4 3.6 8 8 8h784c4.4 0 8-3.6 8-8v-56c0-4.4-3.6-8-8-8zM142.4 642.1L298.7 519a8.84 8.84 0 0 0 0-13.9L142.4 381.9c-5.8-4.6-14.4-.5-14.4 6.9v246.3a8.9 8.9 0 0 0 14.4 7z" />
        </svg>
      </div>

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
    ...mapGetters(['avatar', 'sidebar']),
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
    /** 折叠/展开侧边栏 */
    toggleSideBar() {
      this.$store.dispatch('app/toggleSideBar')
    },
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
  height: 72px;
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

/* 侧边栏折叠按钮 */
.sidebar-toggle {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  cursor: pointer;
  border-radius: 4px;
  color: #fff;
  transition: background .3s;

  &:hover {
    background: rgba(255, 255, 255, 0.15);
  }

  .hamburger {
    fill: currentColor;
    transition: transform 0.3s;
  }

  .hamburger.is-active {
    transform: rotate(180deg);
  }
}

.national-emblem {
  width: 44px;
  height: 48px;
}

.system-title {
  margin: 0 0 0 15px;
  color: #fff;
  font-size: 22px;
  font-weight: bold;
  letter-spacing: 1px;
  line-height: 72px;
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
