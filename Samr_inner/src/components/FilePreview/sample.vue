<template>
  <div>
    <el-table :data="attachList">
      <el-table-column label="文件名" prop="origName" />
      <el-table-column label="操作">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-view" @click="handlePreview(scope.row)">预览</el-button>
          <el-button size="mini" type="text" icon="el-icon-download" @click="handleDownload(scope.row)">下载</el-button>
        </template>
      </el-table-column>
    </el-table>

    <file-preview
      :visible.sync="previewVisible"
      :file-id="previewFile.id"
      :file-name="previewFile.name"
      :file-type="previewFile.type"
    />
  </div>
</template>

<script>
import FilePreview from "@/components/FilePreview"

export default {
  components: { FilePreview },
  data() {
    return {
      attachList: [],
      previewVisible: false,
      previewFile: { id: null, name: "", type: "" }
    }
  },
  methods: {
    handlePreview(row) {
      this.previewFile = { id: row.id, name: row.origName, type: row.mimeType }
      this.previewVisible = true
    },
    handleDownload(row) {
      const link = document.createElement("a")
      link.href = process.env.VUE_APP_BASE_API + "/xxgk/attach/download/" + row.id
      link.download = row.origName
      link.click()
    }
  }
}
</script>
