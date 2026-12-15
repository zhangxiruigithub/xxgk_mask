<template>
  <div :class="classObj" class="app-wrapper" :style="{'--current-color': theme}">
    <div v-if="device==='mobile'&&sidebar.opened" class="drawer-bg" @click="handleClickOutside"/>
    <!-- 顶部通栏：固定全宽，高度 72px，国徽+标题+用户信息 -->
    <top-header/>
    <!-- 侧边栏：通过全局样式下移 72px，避免被顶栏遮挡 -->
    <sidebar v-if="!sidebar.hide" class="sidebar-container"/>
    <div :class="{hasTagsView:needTagsView,sidebarHide:sidebar.hide}" class="main-container">
      <div :class="{'fixed-header':fixedHeader}">
        <!-- <navbar/> -->
        <tags-view v-if="needTagsView"/>
      </div>
      <app-main/>
      <app-footer/>
      <right-panel>
        <settings/>
      </right-panel>
    </div>
  </div>
</template>

<script>
import RightPanel from '@/components/RightPanel'
import { AppMain, AppFooter, Navbar, Settings, Sidebar, TagsView, TopHeader } from './components'
import ResizeMixin from './mixin/ResizeHandler'
import { mapState } from 'vuex'
import variables from '@/assets/styles/variables.scss'

export default {
  name: 'Layout',
  components: {
    AppMain,
    AppFooter,
    Navbar,
    RightPanel,
    Settings,
    Sidebar,
    TagsView,
    TopHeader
  },
  mixins: [ResizeMixin],
  computed: {
    ...mapState({
      theme: state => state.settings.theme,
      sideTheme: state => state.settings.sideTheme,
      sidebar: state => state.app.sidebar,
      device: state => state.app.device,
      needTagsView: state => state.settings.tagsView,
      fixedHeader: state => state.settings.fixedHeader
    }),
    classObj() {
      return {
        hideSidebar: !this.sidebar.opened,
        openSidebar: this.sidebar.opened,
        withoutAnimation: this.sidebar.withoutAnimation,
        mobile: this.device === 'mobile'
      }
    },
    variables() {
      return variables;
    }
  },
  methods: {
    handleClickOutside() {
      this.$store.dispatch('app/closeSideBar', { withoutAnimation: false })
    }
  }
}
</script>

<style lang="scss" scoped>
  @import "~@/assets/styles/mixin.scss";
  @import "~@/assets/styles/variables.scss";

  .app-wrapper {
    @include clearfix;
    position: relative;
    height: 100%;
    width: 100%;
    /* 为固定顶栏 TopHeader(72px) 让出空间，整体内容下移 */
    padding-top: 72px;

    &.mobile.openSidebar {
      position: fixed;
      top: 0;
    }
  }

  .drawer-bg {
    background: #000;
    opacity: 0.3;
    width: 100%;
    top: 0;
    height: 100%;
    position: absolute;
    z-index: 999;
  }

  /* 固定顶栏：为 TopHeader 让出 72px 空间，Navbar 从 72px 下方开始 */
  .fixed-header {
    position: fixed;
    top: 72px;
    right: 0;
    z-index: 9;
    width: calc(100% - #{$base-sidebar-width});
    transition: width 0.28s;
  }

  .hideSidebar .fixed-header {
    width: calc(100% - 54px);
  }

  .sidebarHide .fixed-header {
    width: 100%;
  }

  .mobile .fixed-header {
    width: 100%;
  }
</style>

<!-- 全局样式：调整 sidebar-container 为 TopHeader 让出 72px 空间 -->
<style lang="scss">
#app {
  /* 侧边栏下移 72px，避免被 TopHeader 遮挡 */
  .sidebar-container {
    top: 72px;
    height: calc(100% - 72px);
  }

  /* 侧边栏有 Logo 时，滚动条高度也相应调整 */
  .sidebar-container.has-logo {
    .el-scrollbar {
      height: calc(100% - 50px);
    }
  }

  /* 主内容区背景对齐设计稿 #F1F2F2 */
  .main-container {
    background-color: #F1F2F2;
  }
}
</style>
