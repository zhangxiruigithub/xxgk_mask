<template>
  <div id="app" @click="onUserActivity" @keydown="onUserActivity" @mousemove="onUserActivityThrottled">
    <router-view />
    <theme-picker />
  </div>
</template>

<script>
import ThemePicker from "@/components/ThemePicker";
import { updateLastActiveTime } from "@/utils/session-timeout";

export default {
  name: "App",
  components: { ThemePicker },
    metaInfo() {
        return {
            title: this.$store.state.settings.dynamicTitle && this.$store.state.settings.title,
            titleTemplate: title => {
                return title ? `${title} - ${process.env.VUE_APP_TITLE}` : process.env.VUE_APP_TITLE
            }
        }
    },
  created() {
    // 初始化记录操作时间
    updateLastActiveTime()
  },
  methods: {
    // 点击/键盘事件：立即更新
    onUserActivity() {
      updateLastActiveTime()
    },
    // 鼠标移动：节流处理，避免频繁写入 localStorage
    onUserActivityThrottled() {
      const now = Date.now()
      if (!this._lastMoveTime || now - this._lastMoveTime > 10000) {
        this._lastMoveTime = now
        updateLastActiveTime()
      }
    }
  }
};
</script>
<style scoped>
#app .theme-picker {
  display: none;
}
</style>
