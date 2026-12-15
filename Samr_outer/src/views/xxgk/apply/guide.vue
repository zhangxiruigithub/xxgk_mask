<template>
  <div class="app-container guide-page">
    <div class="guide-card">
      <div class="guide-title">
        <span class="title-bar"></span>
        <span class="title-text">{{ guideContent.title }}</span>
      </div>
      <div class="guide-content">
        <!-- 正文来源：同目录 guideContent.js（前端静态内容，纯文本逐段渲染，不使用 v-html） -->
        <template v-if="guideContent.pendingApproval">
          <div class="placeholder-notice">
            <i class="el-icon-document" />
            <p>{{ guideContent.placeholder }}</p>
            <p class="placeholder-sub">{{ guideContent.pendingText }}</p>
          </div>
        </template>
        <template v-else>
          <p v-for="(section, index) in guideContent.sections" :key="index" class="guide-paragraph">{{ section }}</p>
        </template>
      </div>

      <!-- 阅读确认区 -->
      <div class="guide-confirm">
        <el-checkbox v-model="agreed" class="agree-checkbox">
          我已阅读并同意以上申请须知，确认所填信息真实有效
        </el-checkbox>
      </div>

      <div class="guide-footer">
        <el-button type="primary" :disabled="!agreed" @click="handleConfirm">
          确认并进入系统
        </el-button>
      </div>
    </div>
  </div>
</template>

<script>
import { isGuideAgreed, markGuideAgreed } from '@/utils/notice-guide'
import guideContent from './guideContent'

/**
 * 申请须知页面
 *
 * 入口：登录成功后由路由守卫（permission.js）统一切到本页面，用户勾选同意后才能进入正式业务界面。
 * 已读标记存 localStorage 且标记值与当前登录 token 绑定：同一 token 下刷新、新开标签页不重复弹，
 * token 变化（重新登录）后旧标记失配，实现"每次登录弹一次"。
 * 正文由同目录 guideContent.js 静态承载，页面只做纯文本渲染，不解析 HTML。
 */
export default {
  name: 'Guide',
  data() {
    return {
      agreed: false,
      guideContent
    }
  },
  created() {
    // 本次登录已确认过须知（标记值与当前 token 一致）时直接跳过本页
    if (isGuideAgreed()) {
      this.$router.replace(this.$route.query.redirect || '/xxgk/apply')
    }
  },
  methods: {
    handleConfirm() {
      if (!this.agreed) {
        this.$message.warning('请先勾选"我已阅读并同意以上申请须知"')
        return
      }
      // 写入与当前 token 绑定的已读标记：重新登录后 token 变化，标记自动失效
      markGuideAgreed()
      const redirect = this.$route.query.redirect || '/xxgk/apply'
      this.$router.replace(redirect)
    }
  }
}
</script>

<style lang="scss" scoped>
.guide-page {
  padding: 20px;
}
.guide-card {
  background: #fff;
  border-radius: 4px;
  padding: 24px 32px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  max-width: 900px;
  margin: 0 auto;
}
.guide-title {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  .title-bar {
    display: inline-block;
    width: 3px;
    height: 18px;
    background: #026dc6;
    margin-right: 10px;
  }
  .title-text {
    font-size: 18px;
    font-weight: 600;
    color: #303133;
  }
}
.guide-content {
  color: #606266;
  font-size: 14px;
  line-height: 1.8;
  max-height: 50vh;
  overflow-y: auto;
  padding-right: 10px;
}
.guide-paragraph {
  margin: 0 0 12px;
  text-indent: 2em;
}
.placeholder-notice {
  text-align: center;
  padding: 60px 20px;
  color: #909399;
  border: 2px dashed #dcdfe6;
  border-radius: 4px;
  background: #fafafa;
  i {
    font-size: 48px;
    color: #c0c4cc;
    margin-bottom: 16px;
  }
  p {
    margin: 0;
    font-size: 16px;
    font-weight: 500;
    color: #606266;
  }
  .placeholder-sub {
    margin-top: 8px;
    font-size: 13px;
    font-weight: normal;
    color: #909399;
  }
}
.guide-confirm {
  border-top: 1px dashed #ebeef5;
  border-bottom: 1px dashed #ebeef5;
  padding: 16px 0;
  margin-top: 20px;
}
.agree-checkbox {
  font-size: 14px;
  color: #303133;
}
.guide-footer {
  margin-top: 20px;
  text-align: center;
}
</style>
