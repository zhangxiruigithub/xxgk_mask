<template>
  <el-form ref="form" :model="form" :rules="rules" label-width="110px">
    <!-- 顶部警告 -->
    <el-alert
      title="系统管理员直接修改数据模式"
      type="error"
      :closable="false"
      show-icon
      style="margin-bottom:15px;"
    >
      <div slot="default">
        <div style="line-height:1.8;">
          <el-icon-warning /> 直接修改字段将绕过状态机校验、聚合规则与工作日历自动计算，可能导致申请单/办理单数据不一致。
          <br/>请确认知晓业务影响后操作，修改后建议重新保存关联申请单触发聚合。
        </div>
      </div>
    </el-alert>

    <!-- === 分组一：基础信息（15个字段，原字段） === -->
    <div class="panel-block">
      <div class="panel-title">
        <i class="el-icon-document" /> 基础信息
      </div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="ID" prop="id" v-if="form.id">
            <el-input v-model="form.id" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="受理编号" prop="applyNo">
            <el-input v-model="form.applyNo" placeholder="请输入受理编号（最多20字符）" maxlength="20" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="办理单号" prop="orderNo">
            <el-input v-model="form.orderNo" placeholder="请输入办理单号（最多30字符）" maxlength="30" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="办理年份" prop="orderYear">
            <el-input-number v-model="form.orderYear" :min="2000" :max="2100" controls-position="right" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="流水号" prop="orderSeq">
            <el-input-number v-model="form.orderSeq" :min="1" controls-position="right" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="优先级" prop="procPriority">
            <el-select v-model="form.procPriority" placeholder="请选择优先级" style="width: 100%">
              <el-option v-for="dict in dict.type.priority" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="结转标记" prop="isCarryOver">
            <el-radio-group v-model="form.isCarryOver">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="结转来源年" prop="carryFromYear">
            <el-input-number v-model="form.carryFromYear" :min="2000" :max="2100" controls-position="right" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="办理状态" prop="procStatus">
            <el-select v-model="form.procStatus" placeholder="请选择办理状态" style="width: 100%">
              <el-option
                v-for="dict in dict.type.proc_order_status"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="综合状态" prop="overallStatus">
            <el-input v-model="form.overallStatus" placeholder="综合状态枚举值（最多30字符）" maxlength="30" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="承办司局" prop="assignDept">
            <el-input v-model="form.assignDept" placeholder="请输入承办司局（最多20字符）" maxlength="20" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="办件人" prop="assignDeptHandler">
            <el-input v-model="form.assignDeptHandler" placeholder="请输入办件人（最多64字符）" maxlength="64" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="OA工单号" prop="oaTaskId">
            <el-input v-model="form.oaTaskId" placeholder="请输入OA工单号（最多64字符）" maxlength="64" />
          </el-form-item>
        </el-col>
      </el-row>
    </div>

    <!-- === 分组二：时间信息（15个时间字段） === -->
    <div class="panel-block">
      <div class="panel-title">
        <i class="el-icon-time" /> 时间信息
      </div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="分配时间" prop="assignAt">
            <el-date-picker v-model="form.assignAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="OA开始时间" prop="startOaAt">
            <el-date-picker v-model="form.startOaAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预计办结时间" prop="deadlineAt">
            <el-date-picker v-model="form.deadlineAt" type="date" value-format="yyyy-MM-dd" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="实际办结时间" prop="finishedAt">
            <el-date-picker v-model="form.finishedAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="答复时间" prop="answerAt">
            <el-date-picker v-model="form.answerAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="sub-title">补正时间</div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="补正通知生效" prop="suppNoticeAt">
            <el-date-picker v-model="form.suppNoticeAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="通知申请人" prop="suppNotifyAt">
            <el-date-picker v-model="form.suppNotifyAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="补正提交截止" prop="suppSubmitDeadline">
            <el-date-picker v-model="form.suppSubmitDeadline" type="date" value-format="yyyy-MM-dd" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="收到材料" prop="suppReceiveAt">
            <el-date-picker v-model="form.suppReceiveAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="sub-title">征询时间</div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="征询函上传" prop="consultStartAt">
            <el-date-picker v-model="form.consultStartAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="征询截止" prop="consultDeadline">
            <el-date-picker v-model="form.consultDeadline" type="date" value-format="yyyy-MM-dd" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="第三方答复" prop="consultReplyAt">
            <el-date-picker v-model="form.consultReplyAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="sub-title">延期时间</div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="延期告知书上传" prop="extendNoticeAt">
            <el-date-picker v-model="form.extendNoticeAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="延期届满" prop="extendEndAt">
            <el-date-picker v-model="form.extendEndAt" type="date" value-format="yyyy-MM-dd" style="width:100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="sub-title">撤销时间</div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="发起撤销" prop="revokeApplyAt">
            <el-date-picker v-model="form.revokeApplyAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="确认撤销" prop="revokeConfirmAt">
            <el-date-picker v-model="form.revokeConfirmAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="撤销完成" prop="revokeAt">
            <el-date-picker v-model="form.revokeAt" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" style="width:100%" />
          </el-form-item>
        </el-col>
      </el-row>
    </div>

    <!-- === 分组三：状态与标记（12个字段） === -->
    <div class="panel-block">
      <div class="panel-title">
        <i class="el-icon-setting" /> 状态与标记
      </div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="时钟状态" prop="clockStatus">
            <el-select v-model="form.clockStatus" placeholder="请选择时钟状态" style="width: 100%">
              <el-option label="运行中" value="running" />
              <el-option label="已停钟" value="stopped" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="停钟原因" prop="clockStopReason">
            <el-input v-model="form.clockStopReason" placeholder="请输入停钟原因（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="是否补正" prop="suppFlag">
            <el-radio-group v-model="form.suppFlag">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="补正状态" prop="suppStatus">
            <el-select v-model="form.suppStatus" placeholder="请选择补正状态" clearable style="width:100%">
              <el-option v-for="dict in dict.type.supp_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="是否征询" prop="consultFlag">
            <el-radio-group v-model="form.consultFlag">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="征询状态" prop="consultStatus">
            <el-select v-model="form.consultStatus" placeholder="请选择征询状态" clearable style="width:100%">
              <el-option v-for="dict in dict.type.consult_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="是否延期" prop="extendFlag">
            <el-radio-group v-model="form.extendFlag">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="延期状态" prop="extendStatus">
            <el-select v-model="form.extendStatus" placeholder="请选择延期状态" clearable style="width:100%">
              <el-option v-for="dict in dict.type.extend_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="延期天数" prop="extendDays">
            <el-input-number v-model="form.extendDays" :min="0" controls-position="right" style="width:100%" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="撤销标记" prop="revokeFlag">
            <el-radio-group v-model="form.revokeFlag">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="撤销状态" prop="revokeStatus">
            <el-select v-model="form.revokeStatus" placeholder="请选择撤销状态" clearable style="width:100%">
              <el-option v-for="dict in dict.type.revoke_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="撤销原因" prop="revokeReason">
            <el-input v-model="form.revokeReason" type="textarea" :rows="2" :maxlength="500" show-word-limit placeholder="请输入撤销原因（最多500字）" />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="是否答复" prop="answerFlag">
            <el-radio-group v-model="form.answerFlag">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>

      <div class="sub-title">业务标记</div>
      <el-row>
        <el-col :span="8">
          <el-form-item label="是否缴费" prop="hasPayment">
            <el-radio-group v-model="form.hasPayment">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="是否复议" prop="hasReview">
            <el-radio-group v-model="form.hasReview">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="是否诉讼" prop="hasLitigation">
            <el-radio-group v-model="form.hasLitigation">
              <el-radio :label="0">否</el-radio>
              <el-radio :label="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>
    </div>

    <!-- === 分组四：答复与文书（7个字段） === -->
    <div class="panel-block">
      <div class="panel-title">
        <i class="el-icon-postcard" /> 答复与文书
      </div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="答复分类" prop="answerCategory">
            <el-select v-model="form.answerCategory" placeholder="请选择答复分类" clearable style="width:100%" @change="form.answerSubCategory = ''">
              <el-option v-for="dict in dict.type.answer_category" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <!-- updated by zhangxl on 20261030 答复子分类字典值唯一化：按所选父类前缀过滤选项 -->
          <el-form-item label="答复子分类" prop="answerSubCategory">
            <el-select
              v-model="form.answerSubCategory"
              :placeholder="form.answerCategory ? '请选择答复子分类' : '请先选择答复分类'"
              :disabled="!form.answerCategory"
              clearable
              style="width:100%"
            >
              <el-option v-for="dict in subCategoryOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="答复信息摘要" prop="answerInfo">
            <el-input v-model="form.answerInfo" type="textarea" :rows="3" :maxlength="500" show-word-limit placeholder="请输入答复信息摘要（最多500字）" />
          </el-form-item>
        </el-col>
        <el-col :span="18">
          <el-form-item label="答复书路径" prop="answerFilePath">
            <el-input v-model="form.answerFilePath" placeholder="请输入答复书PDF存储路径（最多255字符）" maxlength="255" />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="答复书页数" prop="answerPageCount">
            <el-input-number v-model="form.answerPageCount" :min="0" controls-position="right" style="width:100%" />
          </el-form-item>
        </el-col>
      </el-row>
    </div>

    <!-- === 分组五：预留扩展字段（8个字段） === -->
    <div class="panel-block">
      <div class="panel-title">
        <i class="el-icon-more" /> 预留扩展字段
      </div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="预留1" prop="bizColumn1">
            <el-input v-model="form.bizColumn1" placeholder="预留字段1（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预留2" prop="bizColumn2">
            <el-input v-model="form.bizColumn2" placeholder="预留字段2（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预留3" prop="bizColumn3">
            <el-input v-model="form.bizColumn3" placeholder="预留字段3（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预留4" prop="bizColumn4">
            <el-input v-model="form.bizColumn4" placeholder="预留字段4（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预留5" prop="bizColumn5">
            <el-input v-model="form.bizColumn5" placeholder="预留字段5（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预留6" prop="bizColumn6">
            <el-input v-model="form.bizColumn6" placeholder="预留字段6（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预留7" prop="bizColumn7">
            <el-input v-model="form.bizColumn7" placeholder="预留字段7（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预留8" prop="bizColumn8">
            <el-input v-model="form.bizColumn8" placeholder="预留字段8（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
      </el-row>
    </div>
  </el-form>
</template>

<script>
export default {
  name: "ProcOrderEdit",
  dicts: ['proc_order_status', 'priority', 'supp_status', 'consult_status', 'extend_status', 'revoke_status', 'answer_category', 'answer_sub_category'],
  computed: {
    // updated by zhangxl on 20261030 答复子分类字典值唯一化：值形如「父类编码_序号」，按所选父类前缀过滤
    subCategoryOptions() {
      if (!this.form.answerCategory) return []
      const prefix = this.form.answerCategory + '_'
      return (this.dict.type.answer_sub_category || []).filter(d => d.value.indexOf(prefix) === 0)
    }
  },
  data() {
    return {
      form: {},
      rules: {
        applyNo: [
          { required: true, message: "受理编号不能为空", trigger: "blur" },
          { max: 20, message: "受理编号不能超过20个字符", trigger: "blur" }
        ],
        orderNo: [
          { required: true, message: "办理单号不能为空", trigger: "blur" },
          { max: 30, message: "办理单号不能超过30个字符", trigger: "blur" }
        ],
        procPriority: [
          { required: true, message: "优先级不能为空", trigger: "change" }
        ],
        procStatus: [
          { required: true, message: "办理状态不能为空", trigger: "change" }
        ],
        overallStatus: [
          { max: 30, message: "综合状态不能超过30个字符", trigger: "blur" }
        ],
        assignDept: [
          { max: 20, message: "承办司局不能超过20个字符", trigger: "blur" }
        ],
        assignDeptHandler: [
          { max: 64, message: "办件人不能超过64个字符", trigger: "blur" }
        ],
        oaTaskId: [
          { max: 64, message: "OA工单号不能超过64个字符", trigger: "blur" }
        ],
        clockStopReason: [
          { max: 100, message: "停钟原因不能超过100个字符", trigger: "blur" }
        ],
        revokeReason: [
          { max: 500, message: "撤销原因不能超过500个字符", trigger: "blur" }
        ],
        answerInfo: [
          { max: 500, message: "答复信息摘要不能超过500个字符", trigger: "blur" }
        ],
        answerFilePath: [
          { max: 255, message: "答复书路径不能超过255个字符", trigger: "blur" }
        ],
        bizColumn1: [{ max: 100, message: "预留字段1不能超过100个字符", trigger: "blur" }],
        bizColumn2: [{ max: 100, message: "预留字段2不能超过100个字符", trigger: "blur" }],
        bizColumn3: [{ max: 100, message: "预留字段3不能超过100个字符", trigger: "blur" }],
        bizColumn4: [{ max: 100, message: "预留字段4不能超过100个字符", trigger: "blur" }],
        bizColumn5: [{ max: 100, message: "预留字段5不能超过100个字符", trigger: "blur" }],
        bizColumn6: [{ max: 100, message: "预留字段6不能超过100个字符", trigger: "blur" }],
        bizColumn7: [{ max: 100, message: "预留字段7不能超过100个字符", trigger: "blur" }],
        bizColumn8: [{ max: 100, message: "预留字段8不能超过100个字符", trigger: "blur" }]
      }
    };
  }
};
</script>

<style scoped>
.panel-block {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  margin-bottom: 16px;
  overflow: hidden;
}
.panel-title {
  background: #f5f7fa;
  padding: 10px 16px;
  font-weight: bold;
  font-size: 14px;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  gap: 6px;
}
.panel-title i {
  color: #409EFF;
}
.sub-title {
  padding: 8px 0 4px 12px;
  font-size: 13px;
  font-weight: bold;
  color: #606266;
  border-left: 3px solid #409EFF;
  margin: 12px 0 8px;
}
.panel-block >>> .el-row {
  padding: 10px 16px 0;
}
.panel-block >>> .el-row:last-child {
  padding-bottom: 10px;
}
</style>
