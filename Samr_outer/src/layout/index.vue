<template>
  <div class="app-wrapper">
    <!-- ===== 主 Header ===== -->
    <div class="fd-header">
      <div class="fd-header-con">
        <div class="fd-logo">
          <img src="@/assets/img/fd-logo.png" class="fd-logo-img" alt="Logo" />
          <span>政府信息公开申请</span>
        </div>
        <ul class="fd-menu">
          <li class="fd-menu-item" :class="{ active: isActive('/xxgk/apply') }" @click="goMyApply">
            <i class="el-icon-document" />
            <p>我的申请</p>
          </li>
          <li class="fd-menu-item" @click="goApply">
            <i class="el-icon-edit-outline" />
            <p>我要申请</p>
          </li>
          <router-link to="/user/profile" class="fd-menu-item">
            <li :class="{ active: isActive('/user/profile') }">
              <i class="el-icon-user" />
              <p>用户中心</p>
            </li>
          </router-link>
          <li class="fd-menu-item fd-menu-logout" @click="handleLogout">
            <i class="el-icon-switch-button" />
            <p>退出</p>
          </li>
        </ul>
      </div>
    </div>

    <!-- ===== 面包屑（暂时隐藏，detail 页面已有导航栏） ===== -->
    <div class="fd-crumb" style="display: none">
      <i class="el-icon-location-outline" />
      当前位置：<a @click="$router.push('/')">首页</a>
      <span v-if="crumbPath.length" class="fd-crumb-sep">-</span>
      <span v-for="(item, idx) in crumbPath" :key="idx" class="fd-crumb-item">
        <span v-if="idx > 0" class="fd-crumb-sep">-</span>
        {{ item }}
      </span>
    </div>

    <!-- ===== 主内容 ===== -->
    <app-main />

    <!-- ===== Footer ===== -->
    <div class="fd-footer">
      <div class="fd-footer-left">
        <p>版权所有：国家市场监督管理总局</p>
        <p>网站标识码 bm30000012<span class="fd-num">京ICP备18022388号-1</span>京公网安备 11040102700165号</p>
        <p>地址：北京市海淀区马甸东路9号<span class="fd-code">邮政编码：100088</span></p>
      </div>
    </div>
  </div>
</template>

<script>
import { AppMain } from './components'
import { mapGetters } from 'vuex'
import { getUserXxgkProfile } from '@/api/xxgk/user'
import { countDraft } from '@/api/xxgk/apply'

export default {
  name: 'Layout',
  components: { AppMain },
  computed: {
    ...mapGetters(['nickName', 'userType']),
    crumbPath() {
      const path = this.$route.path
      if (path.startsWith('/xxgk/apply/detail')) return ['我的申请', '申请详情']
      if (path.startsWith('/xxgk/apply/nature/add')) return ['我要申请', '自然人申请']
      if (path.startsWith('/xxgk/apply/ent/add')) return ['我要申请', '法人申请']
      if (path.startsWith('/xxgk/apply/nature/edit')) return ['我的申请', '修改申请']
      if (path.startsWith('/xxgk/apply/ent/edit')) return ['我的申请', '修改申请']
      if (path.startsWith('/xxgk/apply')) return ['我的申请']
      if (path.startsWith('/user/profile')) return ['用户中心']
      return []
    }
  },
  methods: {
    isActive(prefix) {
      return this.$route.path.startsWith(prefix)
    },
    /**
     * 顶部"我的申请"菜单点击
     *
     * 已停留在列表页时，同路由跳转不会重建页面、也不会触发 keep-alive 的 activated，
     * 列表会停留旧数据（例如刚提交申请后返回），因此改为事件通知列表页刷新数据；
     * 其他页面则正常跳转。
     */
    goMyApply() {
      if (this.$route.path === '/xxgk/apply') {
        this.$root.$emit('refresh-apply-list')
        return
      }
      this.$router.push('/xxgk/apply')
    },
    async goApply() {
      // ── 草稿数量前置检查：≥10 条拦截，不允许新建 ────────────
      // 后端 Service 层已加硬校验兜底，此处前端提前拦截体验更好
      try {
        const res = await countDraft()
        const count = res.data || 0
        if (count >= 10) {
          this.$modal.msgWarning('最多只能有 10 条草稿，请先删除或提交已有草稿后再新增。当前草稿数：' + count)
          return
        }
      } catch (e) {
        // 查失败不拦，让后端兜底
      }

      // 1. 先试 GetInfo（后端 getInfo 接口从 xxgk_user 查 userType）
      if (!this.userType) {
        try { await this.$store.dispatch('GetInfo') } catch (e) {}
      }
      // 2. 如果还没拿到，兜底调 /xxgk/user/profile（和 index.vue handleAdd 对齐）
      if (!this.userType) {
        try {
          const res = await getUserXxgkProfile()
          if (res.data && res.data.userType) {
            this.$store.commit('SET_USER_TYPE', res.data.userType)
          }
        } catch (e) {}
      }
      const path = this.userType === 'CORP'
        ? '/xxgk/apply/ent/add'
        : '/xxgk/apply/nature/add'
      this.$router.push({ path })
    },
    handleLogout() {
      this.$confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.$store.dispatch('LogOut').then(() => {
          this.$router.push('/login')
        })
      }).catch(() => {})
    }
  }
}
</script>

<style lang="scss" scoped>
.app-wrapper {
  min-height: 100vh;
  background: #f2f2f2;
  display: flex;
  flex-direction: column;
}

/* ===== 主 Header ===== */
.fd-header {
  width: 100%;
  height: 95px;
  background-color: #0650a0;
}
.fd-header-con {
  width: 1100px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: stretch;
}

/* Logo */
.fd-logo {
  margin-top: 22px;
  display: flex;
  align-items: center;
  gap: 12px;
}
.fd-logo-img {
  height: 40px;
  width: auto;
}
.fd-logo span {
  position: relative;
  display: inline-block;
  font-size: 22px;
  color: #fff;
  letter-spacing: 4px;
  padding-left: 16px;
  &:before {
    position: absolute;
    left: 0;
    top: 2px;
    content: '';
    display: inline-block;
    width: 1px;
    height: 32px;
    background-color: #5198e5;
  }
}

/* 导航菜单 */
.fd-menu {
  display: flex;
  list-style: none;
  margin: 0;
  padding: 0;
  height: 100%;
}
.fd-menu-item {
  width: 110px;
  height: 95px;
  padding-top: 22px;
  box-sizing: border-box;
  text-align: center;
  cursor: pointer;
  text-decoration: none;
  color: #fff;
  transition: background-color 0.2s;
  &:hover, &.active {
    background-color: #016ec6;
    text-decoration: none;
    color: #fff;
  }
  i {
    font-size: 22px;
    color: #fff;
  }
  p {
    margin: 4px 0 0;
    font-size: 14px;
    letter-spacing: 2px;
    color: #fff;
  }
}
a.fd-menu-item {
  display: inline-block;
}
/* 退出按钮：与前一个菜单之间加分隔竖线 */
.fd-menu-logout {
  border-left: 1px solid rgba(255, 255, 255, 0.2);
}

/* ===== 面包屑 ===== */
.fd-crumb {
  /*  暂时隐藏*/
  display:none;
  width: 1100px;
  margin: 0 auto;
  height: 42px;
  line-height: 42px;
  font-size: 13px;
  color: #606266;
  i {
    margin-right: 6px;
    color: #409EFF;
  }
  a {
    color: #409EFF;
    cursor: pointer;
    &:hover { text-decoration: underline; }
  }
  .fd-crumb-sep {
    margin: 0 8px;
    color: #c0c4cc;
  }
  .fd-crumb-item {
    color: #606266;
  }
}

/* ===== Footer ===== */
.fd-footer {
  height: 95px;
  line-height: 24px;
  padding-top: 14px;
  text-align: center;
  color: #bbb;
  background-color: #20242b;
  margin-top: auto;
  .fd-footer-left {
    display: inline-block;
  }
  p {
    margin: 2px 0;
    font-size: 12px;
  }
  .fd-num {
    margin: 0 16px;
  }
  .fd-code {
    margin-left: 16px;
  }
}
</style>
