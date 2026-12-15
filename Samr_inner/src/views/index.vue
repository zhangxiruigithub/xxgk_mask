<template>
  <div class="index-redirect-placeholder" />
</template>

<script>
/**
 * 默认首页已废弃。
 * 路由 /index 在 router/index.js 中已直接指向 xxgk/workbench/index（工作台首页），
 * 此文件仅作为历史路径的兼容兜底，实际不会渲染。
 * 若被直接访问，则重定向到工作台首页。
 */
export default {
  name: 'Index',
  created() {
    this.$router.replace('/')
  }
}
</script>

<style scoped>
.index-redirect-placeholder {
  height: 100vh;
  background: #f1f2f2;
}
</style>
