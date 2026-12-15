<template>
  <div class="apply-page">
    <!-- ===== 左右两栏 ===== -->
    <el-row :gutter="16" class="main-row">
      <!-- 左侧：搜索栏 -->
      <el-col :span="6" class="left-col">
        <div class="search-panel">
          <div class="search-title"><i class="el-icon-search" /> 筛选条件</div>
          <el-form ref="queryForm" :model="queryParams" size="small" label-width="70px" label-position="top">
            <el-form-item label="关键字" prop="keyword">
              <el-input
                v-model="queryParams.keyword"
                placeholder="请输入关键字"
                clearable
                @keyup.enter.native="handleQuery"
              />
            </el-form-item>
            <el-form-item label="个人申请编号" prop="applyNo">
              <el-input
                v-model="queryParams.applyNo"
                placeholder="请输入个人申请编号"
                clearable
                @keyup.enter.native="handleQuery"
              />
            </el-form-item>
            <el-form-item label="状态" prop="outerStatus">
              <el-select v-model="queryParams.outerStatus" placeholder="请选择状态" clearable style="width: 100%">
                <el-option
                  v-for="dict in filteredStatusOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="提交日期">
              <el-date-picker
                v-model="dateRange"
                style="width: 100%"
                value-format="yyyy-MM-dd"
                type="daterange"
                range-separator="至"
                start-placeholder="开始"
                end-placeholder="结束"
              />
            </el-form-item>
            <el-form-item style="text-align:center;">
              <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">查询</el-button>
              <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>

      <!-- 右侧：列表区 -->
      <el-col :span="18" class="right-col">
        <!-- 本月申请数收费提示横幅 -->
        <el-alert
          v-if="monthlyApplyCount > 0"
          :type="monthlyApplyCount >= 10 ? 'warning' : 'info'"
          :closable="false"
          show-icon
          :title="
            monthlyApplyCount >= 10
              ? '您本月已提交 ' + monthlyApplyCount + ' 条申请，已超过免费额度 10 条，继续申请将收费'
              : '您本月已提交 ' + monthlyApplyCount + ' 条申请（每月前 10 条免费，超过将收费）'
          "
          style="margin-bottom: 12px;"
        />

        <!-- 查询结果标题 -->
        <div class="result-header">
          <div class="result-title">
            <i class="el-icon-s-data" style="color:#409EFF;margin-right:4px;" />
            我的申请
            <span class="result-count">共 <b style="color:#f56c6c;">{{ total }}</b> 条</span>
          </div>
        </div>

        <!-- 卡片式列表 -->
        <div v-loading="loading" class="card-list">
          <div
            v-for="(item, index) in applyList"
            :key="item.id"
            class="apply-card"
            :style="{ animationDelay: index * 30 + 'ms' }"
            @click="handleDetail(item)"
          >
            <div class="card-head">
              <div class="head-left">
                <el-tag
                  :type="getStatusTagType(dict.type.outer_status, item.outerStatus)"
                  size="small"
                  effect="light"
                  class="status-tag"
                >
                  {{ getDictLabel(dict.type.outer_status, item.outerStatus) }}
                </el-tag>
                <span class="apply-no" @click.stop="handleDetail(item)">
                  <i class="el-icon-document" style="margin-right:4px;" />{{ item.userApplyNo || item.applyNo }}
                </span>
              </div>
              <div class="head-actions">
                <el-button
                  v-if="item.outerStatus === 'DRAFT'"
                  v-hasPermi="['xxgk:apply:remove']"
                  size="mini"
                  type="danger"
                  plain
                  icon="el-icon-delete"
                  @click.stop="handleDelete(item)"
                >删除</el-button>
                <el-button
                  v-if="item.outerStatus === 'ANSWERED'"
                  size="mini"
                  type="primary"
                  plain
                  icon="el-icon-download"
                  @click.stop="handleDownloadReply(item)"
                >下载答复</el-button>
                <!-- 终态（已答复/已撤销/已办结）按钮文案为"查看"，其余状态为"处理"，点击行为一致均跳详情 -->
                <el-button
                  size="mini"
                  type="primary"
                  plain
                  :icon="isFinishedStatus(item.outerStatus) ? 'el-icon-view' : 'el-icon-document'"
                  @click.stop="handleDetail(item)"
                >{{ isFinishedStatus(item.outerStatus) ? '查看' : '处理' }}</el-button>
              </div>
            </div>
            <div class="card-body">
              <div class="card-meta">
                <span class="meta-item">
                  <i class="el-icon-time" style="color:#909399" />
                  提交时间：{{ parseTime(item.applyAt, '{y}-{m}-{d} {h}:{i}:{s}') }}
                </span>
<!--                 暂时隐藏受理时间-->
                <span v-if="false" class="meta-item">
                  <i class="el-icon-finished" style="color:#909399" />
                  受理日期：{{ parseTime(item.acceptAt, '{y}-{m}-{d}') }}
                </span>
                <span class="meta-item">
                  用途：{{ getDictLabel(dict.type.apply_usage, item.applyUsage) || '-' }}
                </span>
                <span class="meta-item">
                  获取信息方式：{{ getDictLabel(dict.type.apply_info_format, item.applyInfoFormat) || '-' }}
                </span>
              </div>
              <div class="card-content">
                申请摘要：{{ truncateContent(item.applyContent) }}
              </div>
            </div>
          </div>

          <div v-if="applyList.length === 0 && !loading" class="empty-wrap">
            <el-empty description="暂无申请数据" />
          </div>
        </div>

        <!-- 分页 -->
        <pagination
          v-show="total>0"
          :total="total"
          :page.sync="queryParams.pageNum"
          :limit.sync="queryParams.pageSize"
          @pagination="getList"
        />
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { listApply, delApply, countCurrentMonth, getReplyDocs } from '@/api/xxgk/apply'
import { downloadAttach } from '@/api/xxgk/attach'
import { getUserXxgkProfile } from '@/api/xxgk/user'
import { saveAs } from 'file-saver'

export default {
  name: 'Apply',
  dicts: ['outer_status', 'apply_usage', 'apply_info_format'],
  data() {
    return {
      loading: true,
      total: 0,
      applyList: [],
      monthlyApplyCount: 0,
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        keyword: null,
        applyNo: null,
        outerStatus: null
      }
    }
  },
  computed: {
    userType() {
      return this.$store.state.user.userType
    },
    // 筛选下拉框：隐藏 NEGO_REVOKE（待撤销），合并到 PROCESSING（办理中）
    filteredStatusOptions() {
      // 聚合态 4 选项：草稿 / 已提交 / 办理中 / 已办结
      // 办理中包含：PROCESSING / ACCEPTED / NEED_MODIFY / WAIT_SUPP / NEGO_REVOKE
      // 已办结包含：ANSWERED / REVOKED
      return [
        { value: 'DRAFT',      label: '草稿' },
        { value: 'SUBMITTED',  label: '已提交' },
        { value: 'PROCESSING', label: '办理中' },
        { value: 'FINISHED',   label: '已办结' },
      ]
    }
  },
  created() {
    this.loadUserType()
    this.getList()
    this.loadMonthlyCount()
    // 顶部"我的申请"在已停留本页时点击，触发列表刷新
    this.$root.$on('refresh-apply-list', this.refreshApplyList)
  },
  // keep-alive 缓存后重新激活时刷新列表（点"我的申请"菜单返回时触发）
  activated() {
    this.getList()
  },
  beforeDestroy() {
    this.$root.$off('refresh-apply-list', this.refreshApplyList)
  },
  methods: {
    // 刷新列表与本月统计：保留当前筛选条件，不整页重载
    refreshApplyList() {
      this.getList()
      this.loadMonthlyCount()
    },
    loadUserType() {
      if (this.$store.state.user.userType) {
        return
      }
      getUserXxgkProfile().then(res => {
        this.$store.commit('SET_USER_TYPE', (res.data && res.data.userType) || '')
      }).catch(() => {})
    },
    loadMonthlyCount() {
      countCurrentMonth().then(res => {
        this.monthlyApplyCount = (res.data || 0)
      }).catch(() => {})
    },
    getList() {
      this.loading = true
      listApply(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.applyList = response.rows || []
        this.total = response.total || 0
        this.loading = false
      })
    },
    getStatusTagType(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item && item.raw && item.raw.listClass ? item.raw.listClass : 'info'
    },
    getDictLabel(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item ? item.label : value
    },
    async handleDownloadReply(item) {
      try {
        const res = await getReplyDocs(item.applyNo)
        const docs = (res.data || []).filter(d => d.attachType === 'ANSWER_DOC')
        if (docs.length === 0) {
          this.$modal.msgWarning('未找到答复文件，请联系工作人员')
          return
        }
        for (const doc of docs) {
          try {
            const blobRes = await downloadAttach(doc.id)
            if (blobRes.type && blobRes.type.indexOf('application/json') !== -1) {
              const text = await blobRes.text()
              const rspObj = JSON.parse(text)
              this.$modal.msgError(rspObj.msg || '文件下载失败')
              continue
            }
            const fileName = doc.fileName || doc.name || '答复文件'
            saveAs(new Blob([blobRes]), fileName)
          } catch (e) {
            console.error('[handleDownloadReply] 单个文件下载失败：', e)
          }
        }
      } catch (e) {
        console.error('[handleDownloadReply] 下载答复文件失败：', e)
        this.$modal.msgError('下载答复文件失败')
      }
    },
    truncateContent(content) {
      if (!content) return '暂无内容'
      return content.length > 200 ? content.substring(0, 200) + '...' : content
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.dateRange = []
      this.resetForm('queryForm')
      this.getList()
    },
    handleDetail(row) {
      this.$router.push({
        path: '/xxgk/apply/detail',
        query: { id: row.id, back: this.$route.fullPath }
      })
    },
    /**
     * 终态判断：控制卡片按钮文案"查看/处理"切换。
     * 依据外网展示状态 OUTER_STATUS：ANSWERED（含外网合并显示的已办结 FINISHED/已关闭 CLOSED）、REVOKED 为终态。
     */
    isFinishedStatus(outerStatus) {
      return outerStatus === 'ANSWERED' || outerStatus === 'REVOKED'
    },
    handleDelete(row) {
      this.$modal.confirm('是否确认删除选中的申请数据项？').then(() => {
        return delApply(row.id)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.apply-page {
  padding: 16px 0;
}

/* ===== 左右两栏 ===== */
.main-row {
  align-items: flex-start;
}
.left-col {
  position: sticky;
  top: 16px;
}
.right-col {
  min-height: 400px;
}

/* ===== 左侧搜索面板 ===== */
.search-panel {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 16px;
}
.search-title {
  font-size: 14px;
  font-weight: 600;
  color: #1e3a8a;
  padding-bottom: 10px;
  margin-bottom: 14px;
  border-bottom: 1px solid #ebeef5;
}
.search-title i {
  margin-right: 6px;
  color: #409EFF;
}
.search-panel .el-form-item {
  margin-bottom: 16px;
}
.search-panel .el-form-item__label {
  padding-bottom: 4px;
  color: #606266;
  font-size: 13px;
}
.search-btns {
  display: flex;
  justify-content: space-between;
}

/* ===== 右侧结果区 ===== */
.result-header {
  /*  暂时隐藏 */
  display: none;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.result-title {
  font-size: 15px;
  font-weight: 500;
  color: #303133;
  padding-left: 10px;
  border-left: 3px solid #409EFF;
}
.result-count {
  margin-left: 8px;
  font-size: 13px;
  color: #909399;
  font-weight: normal;
}

/* ===== 卡片列表（保留原有样式） ===== */
.card-list {
  background: transparent;
}
.apply-card {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  margin-bottom: 12px;
  transition: all 0.25s ease;
  cursor: pointer;
  animation: fadeInUp 0.4s ease both;
}
.apply-card:hover {
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.12);
  border-color: #c6e2ff;
  transform: translateY(-1px);
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(10px); }
  to   { opacity: 1; transform: translateY(0); }
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 20px;
  border-bottom: 1px solid #f0f2f5;
  background: #fafbfc;
  border-radius: 4px 4px 0 0;
}
.head-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.head-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}
/* 卡片操作按钮：统一深蓝边框 + hover 深蓝底白字 */
.head-actions .el-button--primary.is-plain {
  color: #0650a0 !important;
  border-color: #0650a0 !important;
  background-color: #FFFFFF;
}
.head-actions .el-button--primary.is-plain:hover {
  color: #fff !important;
  background-color: #0650a0 !important;
  border-color: #0650a0 !important;
}
/* 卡片操作按钮(删除）：统一红色边框 + hover 红色底白字 */
.head-actions .el-button--danger.is-plain {
  color: #f56c6c !important;
  border-color: #f56c6c !important;
  background-color: #FFFFFF;
}
.head-actions .el-button--danger.is-plain:hover {
  color: #fff !important;
  background-color: #f56c6c !important;
  border-color: #f56c6c !important;
}
.apply-no {
  font-size: 16px;
  font-weight: 600;
  color: #1e3a8a;
  letter-spacing: 0.5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.status-tag {
  font-weight: 500;
  border-radius: 3px;
  padding: 0 10px;
  height: 24px;
  line-height: 22px;
  flex-shrink: 0;
}
.card-body {
  padding: 16px 20px;
}
.card-meta {
  font-size: 12px;
  color: #606266;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 24px;
  line-height: 1.8;
}
.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.card-content {
  font-size: 13px;
  color: #606266;
  line-height: 1.7;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px dashed #ebeef5;
  word-break: break-all;
}
.empty-wrap {
  background: #fff;
  padding: 60px 0;
  border-radius: 4px;
  border: 1px dashed #dcdfe6;
}
</style>
