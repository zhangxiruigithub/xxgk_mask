<template>
  <div class="app-footer">
    <span class="copyright">
      版权所有：国家市场监督管理总局信息中心&nbsp;&nbsp;&nbsp;&nbsp;京ICP备09062530号-3&nbsp;&nbsp;&nbsp;&nbsp;京公网安备11010502035380号
    </span>
    <div class="contact">
      <span class="contact-item">
        <i class="el-icon-phone-outline"></i>
        <span>010-58116300</span>
      </span>
      <span class="contact-item">
        <i class="el-icon-chat-dot-round"></i>
        <span>1079852842</span>
      </span>
      <span class="contact-item">
        <i class="el-icon-message"></i>
        <span>service@cait.com</span>
      </span>
    </div>
  </div>
</template>

<script>
export default {
  name: 'AppFooter'
}
</script>

<style lang="scss" scoped>
.app-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 24px;
  height: 40px;
  padding: 0 20px;
  background-color: #fff;
  border-top: 1px solid #e8e8e8;
  color: #999;
  font-size: 12px;
  letter-spacing: 1px;
}

.copyright {
  white-space: nowrap;
}

.contact {
  display: flex;
  align-items: center;
  gap: 24px;

  .contact-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    white-space: nowrap;

    i {
      font-size: 14px;
    }
  }
}
</style>
