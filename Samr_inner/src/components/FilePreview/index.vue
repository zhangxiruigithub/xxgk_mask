<template>
  <el-dialog :title="title" :visible.sync="visible" width="85%" top="3vh" append-to-body :before-close="handleClose">
    <div style="height: 75vh; position: relative;">
      <!-- 加载中 -->
      <div v-if="loading" style="text-align: center; padding: 40px;">
        <i class="el-icon-loading" style="font-size: 32px; color: #409EFF;" />
        <p style="color: #909399; margin-top: 12px;">文件加载中...</p>
      </div>
      <!-- 图片预览 -->
      <div v-else-if="isImage" style="text-align: center; height: 100%; overflow: auto;">
        <img :src="previewUrl" :alt="fileName" style="max-width: 100%; max-height: 100%;" />
      </div>
      <!-- PDF：使用 iframe -->
      <iframe
        v-else-if="isPdf"
        :src="previewUrl"
        frameborder="0"
        style="width: 100%; height: 100%;"
        scrolling="auto"
      />
      <!-- Office 文档（DOC/DOCX/XLS/XLSX/PPT/PPTX）：提示下载后查看 -->
      <div v-else-if="isOffice" style="text-align: center; padding: 60px;">
        <i class="el-icon-warning-outline" style="font-size: 48px; color: #E6A23C;" />
        <p style="color: #606266; margin-top: 16px;">{{ fileTypeLabel }} 格式暂不支持在线预览</p>
        <p style="color: #909399; font-size: 13px;">建议下载后使用 Microsoft Office 打开</p>
        <el-button type="primary" size="small" style="margin-top: 16px;" @click="handleDownload">下载文件</el-button>
      </div>
      <!-- 其他：使用 iframe -->
      <iframe
        v-else
        :src="previewUrl"
        frameborder="0"
        style="width: 100%; height: 100%;"
        scrolling="auto"
      />
    </div>
    <span slot="footer">
      <el-button @click="handleDownload">下 载</el-button>
      <el-button @click="handleClose">关 闭</el-button>
    </span>
  </el-dialog>
</template>

<script>
import request from '@/utils/request'
import { saveAs } from 'file-saver'

export default {
  name: "FilePreview",
  props: {
    visible: {
      type: Boolean,
      default: false
    },
    fileId: {
      type: [String, Number],
      default: null
    },
    fileName: {
      type: String,
      default: ""
    },
    fileType: {
      type: String,
      default: ""
    }
  },
  data() {
    return {
      loading: false
    }
  },
  computed: {
    fileExt() {
      const name = (this.fileType || this.fileName || "").toLowerCase()
      const m = name.match(/\.([a-z0-9]+)$/)
      return m ? m[1] : ""
    },
    isImage() {
      return /\.(jpg|jpeg|png|gif|bmp|webp|svg)$/.test("." + this.fileExt)
    },
    isPdf() {
      return this.fileExt === "pdf"
    },
    isExcel() {
      return ["xls", "xlsx"].includes(this.fileExt)
    },
    isPpt() {
      return ["ppt", "pptx"].includes(this.fileExt)
    },
    isOffice() {
      return ["doc", "docx", "xls", "xlsx", "ppt", "pptx"].includes(this.fileExt)
    },
    fileTypeLabel() {
      if (this.isExcel) return "Excel 表格"
      if (this.isPpt) return "PowerPoint 演示文稿"
      if (this.fileExt === "docx" || this.fileExt === "doc") return "Word 文档"
      return "Office 文档"
    },
    previewUrl() {
      if (!this.fileId) return ""
      return process.env.VUE_APP_BASE_API + "/xxgk/attach/preview/" + this.fileId
    },
    title() {
      return this.fileName || "文件预览"
    }
  },
  methods: {
    handleClose() {
      this.$emit("update:visible", false)
    },
    async handleDownload() {
      if (!this.fileId) return
      try {
        const res = await request({
          url: "/xxgk/attach/download/" + this.fileId,
          method: "get",
          responseType: "blob"
        })
        if (res.type && res.type.indexOf("application/json") !== -1) {
          const text = await res.text()
          const obj = JSON.parse(text)
          this.$message.error(obj.msg || "下载失败")
          return
        }
        saveAs(new Blob([res]), this.fileName || "download")
      } catch (e) {
        console.error("[FilePreview] 下载失败：", e)
        // 回退：link.click
        const link = document.createElement("a")
        link.href = process.env.VUE_APP_BASE_API + "/xxgk/attach/download/" + this.fileId
        link.download = this.fileName || "download"
        link.click()
      }
    }
  }
}
</script>

<style scoped lang="scss">
</style>
