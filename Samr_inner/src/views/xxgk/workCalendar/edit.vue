<template>
  <el-dialog
    :title="dialogTitle"
    :visible.sync="dialogVisible"
    width="520px"
    append-to-body
    :close-on-click-modal="false"
    @open="onOpen"
  >
    <div v-loading="loading" class="edit-form-wrap">
      <!-- 日期预览卡 -->
      <div class="date-preview">
        <div class="preview-left">
          <div class="preview-day">{{ previewDay }}</div>
          <div class="preview-info">
            <div class="preview-date">{{ date }}</div>
            <div class="preview-weekday">{{ weekdayText }}</div>
          </div>
        </div>
        <div class="preview-right">
          <!-- 20261121 日期类型标签改走 work_date_type 字典，替代前端硬编码映射 -->
          <dict-tag v-if="form.dateType" :options="dict.type.work_date_type" :value="form.dateType" />
          <el-tag v-else type="info" size="medium" effect="light">未设置</el-tag>
        </div>
      </div>

      <el-form ref="form" :model="form" :rules="rules" label-width="100px" size="small">
        <el-form-item label="日历日期">
          <el-input :value="date" disabled />
        </el-form-item>
        <el-form-item label="是否工作日" prop="isWorkday">
          <el-radio-group v-model="form.isWorkday">
            <el-radio :label="1">是</el-radio>
            <el-radio :label="0">否</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="日期类型" prop="dateType">
          <el-select v-model="form.dateType" placeholder="请选择日期类型" style="width: 100%" @change="onTypeChange">
            <!-- 20261121 下拉选项改从 work_date_type 字典加载 -->
            <el-option
              v-for="item in dict.type.work_date_type"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="节假日名称" prop="holidayName">
          <el-input
            v-model="form.holidayName"
            placeholder="如：元旦、春节、清明节（最多100字符）"
            maxlength="100"
            clearable
            :disabled="form.dateType !== 'HOLIDAY'"
          />
        </el-form-item>
        <el-form-item label="备注说明" prop="remark">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="3"
            placeholder="请输入备注说明（最多500字）"
            :maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
    </div>

    <span slot="footer" class="dialog-footer">
      <el-button size="medium" icon="el-icon-close" @click="close">取消</el-button>
      <el-button
        v-hasPermi="['xxgk:workCalendar:remove']"
        type="danger"
        size="medium"
        icon="el-icon-delete"
        @click="handleDelete"
      >删除</el-button>
      <el-button
        type="primary"
        size="medium"
        icon="el-icon-check"
        :loading="saving"
        @click="submit"
      >保存</el-button>
    </span>
  </el-dialog>
</template>

<script>
import { getWorkCalendar, saveWorkCalendar, delWorkCalendar } from '@/api/xxgk/workCalendar'

const WEEKDAY_TEXT = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

export default {
  name: 'WorkCalendarEdit',
  // 20261121 日期类型展示走字典，DATE_TYPE_OPTIONS 硬编码常量已删
  dicts: ['work_date_type'],
  props: {
    visible: { type: Boolean, default: false },
    date: { type: String, default: '' }
  },
  data() {
    return {
      loading: false,
      saving: false,
      form: {
        id: null,
        calendarDate: '',
        isWorkday: 1,
        dateType: 'WORKDAY',
        holidayName: '',
        remark: ''
      },
      rules: {
        isWorkday: [{ required: true, message: '请选择是否工作日', trigger: 'change' }],
        dateType: [{ required: true, message: '请选择日期类型', trigger: 'change' }],
        holidayName: [{ max: 100, message: '节假日名称不能超过100个字符', trigger: 'blur' }],
        remark: [{ max: 500, message: '备注说明不能超过500个字符', trigger: 'blur' }]
      }
    }
  },
  computed: {
    dialogVisible: {
      get() { return this.visible },
      set(val) { this.$emit('update:visible', val) }
    },
    dialogTitle() {
      return this.date ? '编辑工作日历 - ' + this.date : '编辑工作日历'
    },
    previewDay() {
      if (!this.date) return '--'
      return parseInt(this.date.substring(8, 10)) + ''
    },
    weekdayText() {
      if (!this.date) return ''
      const d = new Date(this.date)
      return WEEKDAY_TEXT[d.getDay()]
    }
  },
  methods: {
    onOpen() {
      this.loadDetail()
    },
    loadDetail() {
      if (!this.date) return
      this.loading = true
      getWorkCalendar(this.date).then(res => {
        const d = res.data || {}
        this.form = {
          id: d.id || null,
          calendarDate: d.calendarDate || this.date,
          isWorkday: d.isWorkday !== undefined ? d.isWorkday : 1,
          dateType: d.dateType || 'WORKDAY',
          holidayName: d.holidayName || '',
          remark: d.remark || ''
        }
      }).finally(() => {
        this.loading = false
      })
    },
    onTypeChange(val) {
      // 类型联动是否工作日（WORKDAY/ADJUSTED_WORKDAY 为工作日口径，与后端 DATE_TYPE 枚举值一致）
      if (val === 'WORKDAY' || val === 'ADJUSTED_WORKDAY') {
        this.form.isWorkday = 1
      } else {
        this.form.isWorkday = 0
      }
      if (val !== 'HOLIDAY') {
        this.form.holidayName = ''
      }
    },
    submit() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.saving = true
        const payload = {
          calendarDate: this.date,
          isWorkday: this.form.isWorkday,
          dateType: this.form.dateType,
          holidayName: this.form.holidayName,
          remark: this.form.remark
        }
        saveWorkCalendar(payload).then(() => {
          this.$modal.msgSuccess('保存成功')
          this.$emit('saved')
        }).finally(() => {
          this.saving = false
        })
      })
    },
    handleDelete() {
      this.$modal.confirm(`是否确认删除 ${this.date} 的工作日历记录？`, '删除确认').then(() => {
        return delWorkCalendar(this.date)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.$emit('saved')
      }).catch(() => {})
    },
    close() {
      this.dialogVisible = false
    }
  }
}
</script>

<style scoped>
.edit-form-wrap {
  padding: 0 4px;
}

/* 日期预览卡 */
.date-preview {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #f0f7ff 0%, #e8f3ff 100%);
  border: 1px solid #d9ecff;
  border-radius: 2px;
  padding: 14px 18px;
  margin-bottom: 18px;
}
.preview-left {
  display: flex;
  align-items: center;
  gap: 14px;
}
.preview-day {
  font-size: 36px;
  font-weight: 700;
  color: #026dc6;
  font-family: 'DIN Alternate', Consolas, monospace;
  line-height: 1;
  min-width: 50px;
  text-align: center;
}
.preview-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.preview-date {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.preview-weekday {
  font-size: 12px;
  color: #909399;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
.dialog-footer .el-button--primary {
  background-color: #026dc6;
  border-color: #026dc6;
}
</style>
