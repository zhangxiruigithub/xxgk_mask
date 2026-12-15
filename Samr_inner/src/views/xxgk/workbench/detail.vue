<template>
  <div class="workbench-detail-page">
    <!-- 页头面包屑 + 顶部状态栏 -->
    <div class="page-header">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item :to="{ path: '/xxgk/workbench' }">工作台首页</el-breadcrumb-item>
        <el-breadcrumb-item>申请单详情</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <!-- 顶部状态信息卡 -->
    <div class="status-card">
      <div class="status-row">
        <div class="status-left">
          <dict-tag  :options="dict.type.inner_status" :value="detail.procStatus" />
          <div class="info-item">
            <span class="info-label">申请单</span>
            <span class="info-value">{{ detail.userApplyNo }} | {{ detail.applyNo }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">提交日期</span>
            <span class="info-value">{{ parseDateTime(detail.applyAt) }}</span>
          </div>
          <div v-if="detail.acceptAt" class="info-item">
            <span class="info-label">受理日期</span>
            <span class="info-value">{{ parseDateTime(detail.acceptAt) }}</span>
          </div>
          <div v-if="detail.deadlineAt" class="info-item">
            <span class="info-label">办结日期</span>
            <span class="info-value" :class="{ 'text-danger': detail.remainDays <= 5 && detail.procStatus !== 'FINISHED' }">
              {{ parseDateTime(detail.deadlineAt) }}
            </span>
          </div>
          <div v-if="detail.remainDays == null || detail.remainDays === ''" class="info-item">
            <span class="info-label">剩余时限</span>
            <span class="info-value">--</span>
          </div>
          <div v-else-if="detail.remainDays !== 0" class="info-item">
            <span class="info-label">剩余时限</span>
            <el-tag size="small" :type="detail.procStatus === 'FINISHED' ? 'success' : (detail.remainDays <= 5 ? 'danger' : (detail.remainDays <= 7 ? 'warning' : 'info'))">
              {{ detail.procStatus === 'FINISHED' ? '已办结' : (detail.remainDays + ' 天') }}
            </el-tag>
          </div>
        </div>
        <div class="status-right">
          <el-button icon="el-icon-refresh" plain size="small" @click="loadDetail">刷新</el-button>
          <el-button icon="el-icon-back" plain size="small" @click="goBack">返回</el-button>
        </div>
      </div>
    </div>

    <!-- 主内容区 -->
    <div class="content-card">
      <!-- 申请人基本信息（根据 applicantType 动态显示个人/企业信息）-->
    <div class="panel-block">
      <div class="panel-title panel-title-collapsible" @click="collapsed.applicant = !collapsed.applicant">
        <i class="el-icon-user-solid" style="color:#409EFF;" /> 申请人信息
        <i :class="collapsed.applicant ? 'el-icon-arrow-right' : 'el-icon-arrow-down'" class="collapse-icon" />
      </div>
      <el-descriptions v-show="!collapsed.applicant" :column="3" border size="small" class="info-descriptions">
        <!-- ===== 个人申请（NATURAL 自然人）字段 ===== -->
        <template v-if="detail.applicantType === 'NATURAL'">
          <el-descriptions-item label="姓名">
            {{ detail.natureName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="证件类型">
            <dict-tag :options="dict.type.id_card_type" :value="detail.natureIdcardType" />
          </el-descriptions-item>
          <el-descriptions-item label="证件号码">
            {{ detail.natureIdcardNo || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="工作单位">
            {{ detail.natureOrgName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="证件照片">
            <el-link
              v-if="detail.natureIdcardFront"
              type="primary"
              icon="el-icon-view"
              size="mini"
              @click="previewImage(detail.natureIdcardFront)"
            >正面</el-link>
            <span v-else style="color:#c0c4cc;">(正面未上传)</span>
            <span style="margin:0 6px;color:#dcdfe6;">|</span>
            <el-link
              v-if="detail.natureIdcardBack"
              type="primary"
              icon="el-icon-view"
              size="mini"
              @click="previewImage(detail.natureIdcardBack)"
            >反面</el-link>
            <span v-else style="color:#c0c4cc;">(反面未上传)</span>
          </el-descriptions-item>
        </template>

        <!-- ===== 企业申请（CORP）字段 ===== -->
        <template v-else-if="detail.applicantType === 'CORP'">
          <el-descriptions-item label="企业名称">
            {{ detail.entName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="企业类型">
            <dict-tag :options="dict.type.ent_type" :value="detail.entType" />
          </el-descriptions-item>
          <el-descriptions-item label="统一社会信用代码">
            {{ detail.entCreditCode || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="法定代表人">
            {{ detail.entLegalPerson || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="联系人">
            {{ detail.entContactName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="营业执照">
            <el-link
              v-if="detail.entLicensePhoto"
              type="primary"
              icon="el-icon-view"
              size="mini"
              @click="previewImage(detail.entLicensePhoto)"
            >查看营业执照</el-link>
            <span v-else style="color:#c0c4cc;">(未上传)</span>
          </el-descriptions-item>
        </template>

        <!-- ===== 其他组织（OTHER）字段 ===== -->
        <template v-else>
          <el-descriptions-item label="组织名称">
            {{ detail.entName || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="统一社会信用代码">
            {{ detail.entCreditCode || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="负责人">
            {{ detail.entLegalPerson || '-' }}
          </el-descriptions-item>
        </template>

        <!-- ===== 公共联系信息（个人/企业通用）===== -->
        <el-descriptions-item label="联系电话">
          {{ detail.contactPhone || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="答复邮箱">
          <i class="el-icon-message" style="margin-right:4px;color:#67c23a;" />
          {{ detail.contactEmail || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="传真">
          {{ detail.contactFax || '-' }}
        </el-descriptions-item>
        <el-descriptions-item :span="3" label="通信地址和邮编">
          {{ detail.mailAddress || detail.contactAddress || '-' }}
          <span v-if="detail.contactZip" style="margin-left:20px;">邮政编码：{{ detail.contactZip }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </div>

      <!-- 申请信息 -->
      <div class="panel-block">
        <div class="panel-title panel-title-collapsible" @click="collapsed.apply = !collapsed.apply">
          <i class="el-icon-edit-outline" style="color:#E6A23C;" /> 申请信息
          <i :class="collapsed.apply ? 'el-icon-arrow-right' : 'el-icon-arrow-down'" class="collapse-icon" />
        </div>
        <el-descriptions v-show="!collapsed.apply" :column="2" border size="small" class="info-descriptions">
          <!-- 第一行：申请类型、答复方式、提交日期 -->
          <el-descriptions-item label="申请类型">
            <dict-tag :options="dict.type.apply_source" :value="detail.applySource" />
          </el-descriptions-item>
          <el-descriptions-item label="答复方式">
            <dict-tag :options="dict.type.apply_info_format" :value="detail.applyInfoFormat" />
          </el-descriptions-item>
          <!-- 第二行：所需信息用途、具体用途（占2列） -->
          <el-descriptions-item label="所需信息的用途">
            <dict-tag :options="dict.type.apply_usage" :value="detail.applyUsage" />
          </el-descriptions-item>
          <el-descriptions-item :span="2" label="具体用途">
            <div class="long-text">{{ detail.applyPurpose || '-' }}</div>
          </el-descriptions-item>
          <!-- 第三行：申请内容（占整行） -->
          <el-descriptions-item :span="3" label="申请内容">
            <div class="long-text">{{ detail.applyContent || '暂无内容' }}</div>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 附件区 -->
      <div v-if="attachments.length > 0" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-folder-opened" style="color:#F56C6C;" /> 附件
        </div>
        <div class="file-list">
          <div v-for="(file, idx) in attachments" :key="'att_'+idx" class="file-item">
            <dict-tag :options="dict.type.attach_type" :value="file.attachType" />
            <i class="el-icon-document" style="color:#67c23a;font-size:16px;" />
            <span class="file-name">{{ file.fileName || file.name }}</span>
            <span class="file-size">{{ formatFileSize(file.fileSize || file.size) }}</span>
            <div class="file-ops">
              <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(file)">下载</el-button>
              <el-button v-if="canPreview(file)" type="text" size="mini" icon="el-icon-view" @click="previewFile(file)">查看</el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 补正材料区：仅当存在补正材料附件时显示 -->
      <div v-if="supplements.length > 0" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-warning-outline" style="color:#E6A23C;" /> 补正材料

          <el-tag v-if="detail.suppStatus" :option="dict.type.supp_status" :value="detail.suppStatus"
            size="mini"
            plain
            style="margin-left:8px;" />
        </div>
        <div class="file-list">
          <div v-for="(file, idx) in supplements" :key="'sup_'+idx" class="file-item">
            <i class="el-icon-document" style="color:#E6A23C;font-size:16px;" />
            <span class="file-name">{{ file.fileName || file.name }}</span>
            <span class="file-size">{{ formatFileSize(file.fileSize || file.size) }}</span>
            <span v-if="file.createTime" class="file-time">提交时间：{{ parseDateTime(file.createTime) }}</span>
            <div class="file-ops">
              <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(file)">下载</el-button>
              <el-button v-if="canPreview(file)" type="text" size="mini" icon="el-icon-view" @click="previewFile(file)">查看</el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- F-04-047 前置补正通知书区（场合1：补正挂申请单，ORDER_NO 为空，全办理单共享） -->
      <div v-if="suppDocNotices.length > 0" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-document" style="color:#E6A23C;" /> 补正通知书（分拨前）
          <el-tag v-if="detail.suppStatus" :option="dict.type.supp_status" :value="detail.suppStatus"
            size="mini" plain style="margin-left:8px;" />
        </div>
        <div class="file-list">
          <div v-for="(file, idx) in suppDocNotices" :key="'supdoc_'+idx" class="file-item">
            <i class="el-icon-document" style="color:#E6A23C;font-size:16px;" />
            <span class="file-name">{{ file.fileName || file.name }}</span>
            <span class="file-size">{{ formatFileSize(file.fileSize || file.size) }}</span>
            <span v-if="file.createTime" class="file-time">上传时间：{{ parseDateTime(file.createTime) }}</span>
            <div class="file-ops">
              <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(file)">下载</el-button>
              <el-button v-if="canPreview(file)" type="text" size="mini" icon="el-icon-view" @click="previewFile(file)">查看</el-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 办理单区域（方案B：状态摘要条 + 折叠分区） -->
      <div v-if="procOrders.length > 0" class="panel-block">
        <div class="panel-title">
          <i class="el-icon-s-cooperation" style="color:#409EFF;" /> 办理单（{{ procOrders.length }}）
        </div>

        <!-- 统一用 el-collapse：单办理单隐藏箭头且不可折叠，多办理单可折叠默认展开第一个 -->
        <el-collapse v-model="collapsed.procOrders" :class="{ 'single-proc-order': procOrders.length === 1 }" class="proc-order-collapse">
          <el-collapse-item
            v-for="(order, oIdx) in procOrders"
            :key="'order_'+oIdx"
            :name="oIdx"
          >
            <!-- ===== 折叠标题：状态dict-tag + 优先级dict-tag + 状态摘要tag（延期/征询/补正/答复）+ 办理单号 + 司局 ===== -->
            <template slot="title">
              <dict-tag :options="dict.type.proc_overall_status" :value="order.overallStatus || order.procStatus" />
              <!-- 状态摘要tag：方案B核心，有值才显示 -->
              <el-tag v-if="order.procStatus === 'PROCESSING' && order.extendFlag === 1 " size="mini" effect="plain" class="collapse-status-tag">
                <i class="el-icon-warning-outline" /> 延期{{ order.extendDays ? order.extendDays + '天' : '' }}
              </el-tag>
              <el-tag v-if="order.procStatus === 'PROCESSING' && order.consultFlag === 1" size="mini" :type="order.consultStatus === 'CONSULT_OVERDUE' ? 'danger' : 'info'" effect="plain" class="collapse-status-tag">
                <!--                <i class="el-icon-chat-dot-round" />-->
                {{ order.consultStatus === 'CONSULTING' ? '征询中' : (order.consultStatus === 'CONSULT_REPLIED' ? '已答复' : '征询逾期') }}
              </el-tag>
              <el-tag v-if="order.procStatus === 'PROCESSING' && order.suppFlag === 1" size="mini" :type="order.suppStatus === 'SUPP_OVERDUE' ? 'danger' : (order.suppStatus === 'SUPP_COMPLETED' ? 'success' : 'warning')" effect="plain" class="collapse-status-tag">
                <!--                <i class="el-icon-document-add" />-->
                {{ order.suppStatus === 'SUPP_COMPLETED' ? '已补正' : (order.suppStatus === 'SUPP_OVERDUE' ? '补正逾期' : '待补正') }}
              </el-tag>
              <span class="collapse-order-no">{{ order.oaDocNo || '-' }}</span>
              <span v-if="order.assignDept" class="collapse-order-dept">{{ order.assignDept }}</span>
            </template>

            <!-- ===== 办理单卡片主体 ===== -->
            <div class="proc-order-card">
              <!-- Header：基本信息行（精简，办结截止/延期届满 替代原处理时间） -->
              <div class="proc-order-header">
<!--                <div class="proc-info-item">-->
<!--                  <span class="proc-info-label">申请编号</span>-->
<!--                  <span class="proc-info-value">{{ order.applyNo || '-' }}</span>-->
<!--                </div>-->
<!--                <div class="proc-info-item">-->
<!--                  <span class="proc-info-label">办理编号</span>-->
<!--                  <span class="proc-info-value">{{ order.orderNo || '-' }}</span>-->
<!--                </div>-->
<!--                <div v-if="order.assignDept" class="proc-info-item">-->
<!--                  <span class="proc-info-label">办理司局</span>-->
<!--                  <span class="proc-info-value">{{ order.assignDept }}</span>-->
<!--                </div>-->
                <div v-if="order.startOaAt" class="proc-info-item">
                  <span class="proc-info-label">开始办理</span>
                  <span class="proc-info-value">{{ parseTime(order.startOaAt, '{y}-{m}-{d}') }}</span>
                </div>
                <div v-if="order.deadlineAt" class="proc-info-item">
                  <span class="proc-info-label">预计截止</span>
                  <span class="proc-info-value">{{ parseTime(order.deadlineAt, '{y}-{m}-{d}') }}</span>
                </div>
                <!-- 右上角：办结按钮 -->
                <div class="proc-order-actions">
                  <el-button
                    v-if="order.procStatus === 'ANSWERED' || order.procStatus === 'REVOKED'"
                    v-hasPermi="['xxgk:workbench:edit']"
                    type="success"
                    size="mini"
                    icon="el-icon-checked"
                    @click="handleFinish(order)"
                  >办结</el-button>

                  <el-button
                    v-hasPermi="['xxgk:procOrder:edit']"
                    :disabled="!canGenerateApplyDoc(order) || generatingApplyDoc[order.orderNo]"
                    :loading="generatingApplyDoc[order.orderNo]"
                    type="primary"
                    size="mini"
                    icon="el-icon-document"
                    @click="handleGenerateApplyDoc(order)"
                  >生成申请文书</el-button>
                  <el-button
                    v-hasPermi="['xxgk:procOrder:edit']"
                    :disabled="!canUploadOaDoc(order)"
                    type="primary"
                    size="mini"
                    icon="el-icon-upload2"
                    @click="handleUploadOaDoc(order)"
                  >上传OA文书</el-button>
                  <el-button
                    v-hasPermi="['xxgk:procOrder:edit']"
                    :disabled="!canStatusMaintain(order)"
                    type="warning"
                    size="mini"
                    icon="el-icon-set-up"
                    @click="handleStatusMaintain(order)"
                  >状态维护</el-button>
                  <el-button
                    v-if ="false"
                    v-hasPermi="['xxgk:procOrder:export']"
                    :disabled="!canDownloadApplyPdf(order)"
                    type="success"
                    size="mini"
                    icon="el-icon-download"
                    @click="handleDownloadApplyPdf(order)"
                  >下载申请书PDF</el-button>
                </div>
              </div>

              <!-- Body：方案B — 相关文书（默认展开） + 办理详情（有延期/征询/补正/答复时显示） -->
              <div class="proc-order-body">
                <!-- ▼ 相关文书 — 默认展开，主区域 -->
                <div class="sub-section-title">
                  <i class="el-icon-office-building" style="color:#8E44AD;" /> 相关文书
                  <span v-if="order.oaDocs && order.oaDocs.length > 0" class="sub-section-count">（{{ order.oaDocs.length }}）</span>
                </div>
                <div v-if="order.oaDocs && order.oaDocs.length > 0" class="file-list">
                  <div v-for="(doc, dIdx) in order.oaDocs" :key="'oa_'+oIdx+'_'+dIdx" class="file-item">
                    <i class="el-icon-tickets" style="color:#8E44AD;font-size:16px;" />
                    <span class="file-name">{{ doc.fileName || doc.name }}</span>
                    <span class="file-size">{{ formatFileSize(doc.fileSize || doc.size) }}</span>
                    <span v-if="doc.createTime" class="file-meta">上传时间 {{ parseDateTime(doc.createTime) }}</span>
                    <span v-if="doc.createBy" class="file-meta">上传人 {{ doc.createBy }}</span>
                    <div class="file-ops">
                      <el-button type="text" size="mini" icon="el-icon-download" @click="downloadFile(doc)">下载</el-button>
                      <el-button v-if="canPreview(doc)" type="text" size="mini" icon="el-icon-view" @click="previewFile(doc)">查看</el-button>
                    </div>
                  </div>
                </div>
                <div v-else class="empty-text">
                  <i class="el-icon-tickets" style="color:#c0c4cc;" />
                  <span style="color:#909399;margin-left:6px;">暂无OA文书</span>
                </div>

                <!-- ▶ 办理详情 — 方案B新增：延期/征询/补正/答复 详情（任一有值时显示） -->
                <div v-if="order.extendFlag === 1 || order.consultFlag === 1 || order.suppFlag === 1 || order.answerFlag === 1  || order.revokeFlag === 1" class="proc-order-detail-block">
                  <div class="sub-section-title" style="margin-top:16px;">
                    <i class="el-icon-document-copy" style="color:#026dc6;" /> 办理详情
                  </div>
                  <el-descriptions
                    :column="2"
                    border
                    size="small"
                    class="proc-detail-descriptions"
                  >
                    <!-- 延期详情 -->
                    <template v-if="order.extendFlag === 1">
                      <el-descriptions-item label="是否延期">是</el-descriptions-item>
                      <el-descriptions-item label="延期天数">{{ order.extendDays || '-' }} 天</el-descriptions-item>
                      <el-descriptions-item label="延期告知书上传">{{ order.extendNoticeAt ? parseDateTime(order.extendNoticeAt) : '-' }}</el-descriptions-item>
                      <el-descriptions-item label="延期届满日">{{ order.extendEndAt ? parseTime(order.extendEndAt, '{y}-{m}-{d}') : '-' }}</el-descriptions-item>
                    </template>

                    <!-- 征询详情 -->
                    <template v-if="order.consultFlag === 1">
                      <el-descriptions-item label="征询状态">
                        <el-tag
                          size="mini"
                          :type="order.consultStatus === 'CONSULT_OVERDUE' ? 'danger' : (order.consultStatus === 'CONSULT_REPLIED' ? 'success' : 'info')"
                        >
                          {{ order.consultStatus === 'CONSULTING' ? '征询中' : (order.consultStatus === 'CONSULT_REPLIED' ? '已答复' : (order.consultStatus === 'CONSULT_OVERDUE' ? '征询逾期' : '-')) }}
                        </el-tag>
                      </el-descriptions-item>
                      <el-descriptions-item label="征询截止日">{{ order.consultDeadline ? parseTime(order.consultDeadline, '{y}-{m}-{d}') : '-' }}</el-descriptions-item>
                      <el-descriptions-item label="征询函上传时间">{{ order.consultStartAt ? parseDateTime(order.consultStartAt) : '-' }}</el-descriptions-item>
                      <el-descriptions-item label="第三方回复时间">{{ order.consultReplyAt ? parseDateTime(order.consultReplyAt) : '-' }}</el-descriptions-item>
                    </template>

                    <!-- 补正详情 -->
                    <template v-if="order.suppFlag === 1">
                      <el-descriptions-item label="补正状态">
                        <dict-tag :options="dict.type.supp_status" :value="order.suppStatus" />
<!--                        <el-tag-->
<!--                          size="mini"-->
<!--                          :type="order.suppStatus === 'SUPP_OVERDUE' ? 'danger' : (order.suppStatus === 'SUPP_COMPLETED' ? 'success' : 'warning')"-->
<!--                        >-->
<!--                          {{ order.suppStatus === 'SUPP_COMPLETED' ? '已补正' : (order.suppStatus === 'SUPP_OVERDUE' ? '补正逾期' : '待补正') }}-->
<!--                        </el-tag>-->
                      </el-descriptions-item>
                      <el-descriptions-item label="补正提交截止">{{ order.suppSubmitDeadline ? parseTime(order.suppSubmitDeadline, '{y}-{m}-{d}') : '-' }}</el-descriptions-item>
                      <el-descriptions-item label="通知申请人时间">{{ order.suppNotifyAt ? parseDateTime(order.suppNotifyAt) : '-' }}</el-descriptions-item>
                      <el-descriptions-item label="收到补正材料时间">{{ order.suppReceiveAt ? parseDateTime(order.suppReceiveAt) : '-' }}</el-descriptions-item>
                      <el-descriptions-item label="补正通知生效时间">{{ order.suppNoticeAt ? parseDateTime(order.suppNoticeAt) : '-' }}</el-descriptions-item>
                    </template>

                    <!-- 答复详情 -->
                    <template v-if="order.answerFlag === 1">
                      <el-descriptions-item label="答复分类">
                        <dict-tag :options="dict.type.answer_category" :value="order.answerCategory" />
                      </el-descriptions-item>
                      <el-descriptions-item label="答复时间">{{ order.answerAt ? parseDateTime(order.answerAt) : '-' }}</el-descriptions-item>
                      <el-descriptions-item label="答复子分类">{{ getSubCategoryLabel(order.answerSubCategory) }}</el-descriptions-item>
                      <el-descriptions-item v-if="order.mailNo" label="邮寄单号">{{ order.mailNo }}</el-descriptions-item>
                    </template>



                    <!-- 撤销详情 -->
                    <template v-if="order.revokeFlag === 1">
                       <el-descriptions-item label="答复分类">
                    <dict-tag :options="dict.type.answer_category" :value="order.answerCategory" />
                    </el-descriptions-item>
                    <el-descriptions-item label="撤销时间">{{ order.revokeAt ? parseDateTime(order.revokeAt) : '-' }}</el-descriptions-item>
                    <el-descriptions-item label="答复子分类">{{ getSubCategoryLabel(order.answerSubCategory) }}</el-descriptions-item>
                    </template>

                  </el-descriptions>
                </div>

                <!-- 底部操作按钮 -->
                <div class="proc-order-actions" v-if="falses">
                  <el-button
                    v-hasPermi="['xxgk:procOrder:edit']"
                    :disabled="!canGenerateApplyDoc(order) || generatingApplyDoc[order.orderNo]"
                    :loading="generatingApplyDoc[order.orderNo]"
                    type="primary"
                    size="small"
                    icon="el-icon-document"
                    @click="handleGenerateApplyDoc(order)"
                  >生成申请文书</el-button>
                  <el-button
                    v-hasPermi="['xxgk:procOrder:edit']"
                    :disabled="!canUploadOaDoc(order)"
                    type="primary"
                    size="small"
                    icon="el-icon-upload2"
                    @click="handleUploadOaDoc(order)"
                  >上传OA文书</el-button>
                  <el-button
                    v-hasPermi="['xxgk:procOrder:edit']"
                    :disabled="!canStatusMaintain(order)"
                    type="warning"
                    size="small"
                    icon="el-icon-set-up"
                    @click="handleStatusMaintain(order)"
                  >状态维护</el-button>
                  <el-button
                    v-hasPermi="['xxgk:procOrder:export']"
                    :disabled="!canDownloadApplyPdf(order)"
                    type="success"
                    size="small"
                    icon="el-icon-download"
                    @click="handleDownloadApplyPdf(order)"
                  >下载申请书PDF</el-button>
                </div>
              </div>
            </div>
          </el-collapse-item>
        </el-collapse>
      </div>
      <!-- /办理单区域 -->

      <!-- 办理流程时间轴 -->
      <div class="panel-block">
        <div class="panel-title" style="display:flex;justify-content:space-between;align-items:center;">
          <span><i class="el-icon-time" style="color:#909399;" /> 办理进度</span>
          <el-button type="text" size="small" icon="el-icon-document" @click="openTimelineDrawer">查看详情</el-button>
        </div>
        <el-steps :active="activeStep" finish-status="success" align-center class="progress-steps">
          <el-step title="提交申请" :description="stepText(0)" icon="el-icon-edit-outline" />
          <el-step title="受理登记" :description="stepText(1)" icon="el-icon-circle-check" />
          <el-step title="OA办理" :description="stepText(2)" icon="el-icon-set-up" />
          <el-step :title="stepTitle(3)" :description="stepText(3)" icon="el-icon-postcard" />
          <el-step title="办结归档" :description="stepText(4)" icon="el-icon-finished" />
        </el-steps>
      </div>
    </div>

    <!-- 办理流程详情抽屉（右侧） -->
    <el-drawer
      title="办理流程详情"
      :visible.sync="drawer.timeline"
      direction="rtl"
      size="420px"
      :with-header="true"
      class="timeline-drawer"
    >
      <div v-if="!bizOperGrouped" class="empty-text" style="padding:40px 0;text-align:center;">
        <i class="el-icon-loading" style="font-size:24px;color:#909399;" />
        <div style="color:#909399;margin-top:8px;">加载中...</div>
      </div>
      <template v-else>
        <!-- 申请单级操作日志 -->
        <div v-if="bizOperGrouped.applyLogs.length > 0" class="biz-log-section">
          <div class="biz-log-section-title">
            <i class="el-icon-document" /> 申请单操作（{{ bizOperGrouped.applyLogs.length }}）
          </div>
          <el-timeline class="biz-log-timeline">
            <el-timeline-item
              v-for="(log, idx) in bizOperGrouped.applyLogs"
              :key="'apply_'+idx"
              :timestamp="log.operAt ? parseDateTime(log.operAt) : '-'"
              placement="top"
              type="primary"
            >
              <div class="biz-log-head">
                <el-tag size="mini" :type="log.displayFlg === 1 ? 'primary' : 'warning'" effect="plain">
                  {{ log.displayFlg === 1 ? '信息公开办件管理员' : '申请用户' }}
                </el-tag>
                <span class="biz-log-user">{{ log.operUserName || '-' }}</span>
              </div>
              <div class="biz-log-remark" v-html="log.remark || '-'" />
            </el-timeline-item>
          </el-timeline>
        </div>
        <!-- 办理单级操作日志（按办理单分组，可折叠） -->
        <div v-if="bizOperGrouped.orderGroups.length > 0">
          <el-collapse v-model="orderLogCollapsed" class="biz-order-collapse">
            <el-collapse-item
              v-for="(group, idx) in bizOperGrouped.orderGroups"
              :key="'order_'+idx"
              :name="group.orderNo"
            >
              <template slot="title">
                <i class="el-icon-s-cooperation" style="color:#8E44AD;margin-right:6px;" />
                办理单 {{ group.orderNo }}（{{ group.logs.length }}）
              </template>
              <el-timeline class="biz-log-timeline">
                <el-timeline-item
                  v-for="(log, lIdx) in group.logs"
                  :key="'order_'+idx+'_'+lIdx"
                  :timestamp="log.operAt ? parseDateTime(log.operAt) : '-'"
                  placement="top"
                  type="success"
                >
                  <div class="biz-log-head">
                    <el-tag size="mini" :type="log.displayFlg === 1 ? 'primary' : 'warning'" effect="plain">
                      {{ log.displayFlg === 1 ? '信息公开办件管理员' : '申请用户' }}
                    </el-tag>
                    <span class="biz-log-user">{{ log.operUserName || '-' }}</span>
                  </div>
                  <div class="biz-log-remark" v-html="log.remark || '-'" />
                </el-timeline-item>
              </el-timeline>
            </el-collapse-item>
          </el-collapse>
        </div>
        <!-- 空数据 -->
        <div v-if="bizOperGrouped.applyLogs.length === 0 && bizOperGrouped.orderGroups.length === 0" class="empty-text" style="padding:40px 0;text-align:center;">
          <i class="el-icon-document" style="font-size:24px;color:#c0c4cc;" />
          <div style="color:#909399;margin-top:8px;">暂无操作日志</div>
        </div>
      </template>
    </el-drawer>

    <!-- 底部操作栏 -->
    <div class="footer-bar">
      <el-button size="medium" icon="el-icon-back" @click="goBack">返回列表</el-button>
      <div>
        <!-- 录入中：去修改 -->
        <el-button
          v-hasPermi="['xxgk:apply:edit']"
          :disabled="detail.canEditApply !== 1"
          type="primary"
          size="medium"
          icon="el-icon-edit"
          @click="handleEditApply"
        >去修改</el-button>
        <!-- 形式审查：已提交时可审核（通过→已受理 / 驳回→需修改）-->
        <el-button
          v-hasPermi="['xxgk:workbench:review']"
          :disabled="detail.canFormalReview !== 1"
          type="primary"
          size="small"
          icon="el-icon-reading"
          @click="openFormalReview"
        >形式审查</el-button>
        <!-- 分拨司局：已受理时可分拨司局（→办理中）-->
        <el-button
          v-hasPermi="['xxgk:procOrder:edit']"
          :disabled="detail.canOaTransfer !== 1"
          type="primary"
          size="small"
          icon="el-icon-s-operation"
          @click="openOaTransfer"
        >分拨司局</el-button>
        <!-- F-04-047 发起补正通知：受理后分拨前无办理单，补正挂申请单（canStartSupp 由 VO getter 计算） -->
        <el-button
          v-hasPermi="['xxgk:workbench:edit']"
          v-if="detail.canStartSupp === 1"
          type="warning"
          size="small"
          icon="el-icon-warning-outline"
          @click="openPreTransferSupplementDoc"
        >发起补正</el-button>
        <!-- 新增办理单：已受理/办理中时可追加办理单 -->
        <el-button
          v-hasPermi="['xxgk:procOrder:add']"
          :disabled="detail.canAddProcOrder !== 1"
          type="primary"
          size="small"
          icon="el-icon-plus"
          @click="handleAddProcOrder"
        >新增办理单</el-button>
        <!-- 人工处理：调用状态机 MANUAL_ADJUST 事件（方案 A：永远允许，不依赖状态） -->
        <el-button
          v-hasPermi="['xxgk:workbench:edit']"
          type="primary"
          size="small"
          icon="el-icon-set-up"
          @click="openManualAdjust"
        >人工处理</el-button>
      </div>
    </div>

    <!-- 形式审查 对话框 (lanhu_xingshishenchaduihuakuang) -->
    <el-dialog
      :visible.sync="dialogs.formalReview.visible"
      title="形式审查"
      width="680px"
      :close-on-click-modal="false"
      append-to-body
      class="formal-review-dialog"
    >
      <div class="dialog-header-info">
        <div class="info-row">
          <span class="info-label">申请编号</span>
          <span class="info-value apply-no-text">{{ detail.applyNo || '-' }}</span>
        </div>
      </div>
      <el-form
        ref="formalReviewForm"
        :model="dialogs.formalReview.form"
        :rules="formalReviewRules"
        label-width="100px"
        size="small"
        class="review-form"
      >
        <el-form-item label="审查结果" prop="result">
          <el-radio-group v-model="dialogs.formalReview.form.result">
            <el-radio label="PASS"><i class="el-icon-circle-check" style="color:#67c23a;margin-right:4px;" />通过</el-radio>
            <el-radio label="REJECT"><i class="el-icon-circle-close" style="color:#F56C6C;margin-right:4px;" />驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item
          v-if="dialogs.formalReview.form.result === 'REJECT'"
          label="驳回原因"
          prop="rejectReason"
        >
          <el-input
            v-model="dialogs.formalReview.form.rejectReason"
            type="textarea"
            :rows="5"
            maxlength="500"
            show-word-limit
            placeholder="请填写驳回原因，将通知申请人进行补正"
          />
        </el-form-item>
        <el-form-item
          v-if="dialogs.formalReview.form.result === 'PASS'"
          label="备注"
          prop="remark"
        >
          <el-input
            v-model="dialogs.formalReview.form.remark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="可选，填写审查说明"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button v-hasPermi="['xxgk:workbench:review']" type="primary" size="medium" @click="submitFormalReview">
          <i class="el-icon-check" />确定
        </el-button>
        <el-button size="medium" @click="dialogs.formalReview.visible = false">关闭</el-button>
      </div>
    </el-dialog>

    <!-- 分拨司局 / 办理司局录入 对话框 (lanhu_oaxinxiluruduihuakuang) -->
    <el-dialog
      :visible.sync="dialogs.oaTransfer.visible"
      title="办理司局录入"
      width="780px"
      :close-on-click-modal="false"
      append-to-body
      class="oa-transfer-dialog"
    >
      <div class="dialog-header-info">
        <div class="info-row" style="justify-content:flex-start;">
          <i class="el-icon-info" style="color:#026dc6;margin-right:6px;" />
          <span>您现在正在为</span>
          <span class="apply-no-text" style="margin:0 4px;">申请单（申请编号：{{ detail.applyNo || '-' }} 申请人：{{ (detail.applicantType === 'NATURAL') ? (detail.natureName || '-') : (detail.entName || '-') }}）</span>
          <span>分拨办理司局，当前系统在办文书号为：</span>
          <span class="apply-no-text">{{ nextDocNo }}</span>
        </div>
      </div>
      <div class="sub-title">办理单分配（文书号 + 办理司局）</div>
      <el-table
        :data="dialogs.oaTransfer.orders"
        size="small"
        border
        style="width:100%;margin-bottom:12px;"
      >
        <el-table-column label="文书号" prop="docNo" min-width="180">
          <template slot-scope="sc">
            <span>{{ sc.row.docNo }}</span>
          </template>
        </el-table-column>
        <el-table-column label="办理司局" prop="assignDept" min-width="280">
          <template slot-scope="sc">
            <el-select
              v-model="sc.row.assignDept"
              placeholder="请选择办理司局（支持搜索）"
              size="mini"
              filterable
              style="width:100%;"
            >
              <el-option-group label="机关单位">
                <el-option
                  v-for="dict in dict.type.dept_bureau"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.label"
                />
              </el-option-group>
              <el-option-group label="直属单位">
                <el-option
                  v-for="dict in dict.type.dept_center"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.label"
                />
              </el-option-group>
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="编辑" width="90" align="center">
          <template slot-scope="sc">
            <el-button type="text" size="mini" icon="el-icon-delete" style="color:#F56C6C;" @click="removeOaOrder(sc.$index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-button size="small" icon="el-icon-plus" @click="addOaOrder">添加办理单</el-button>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" size="medium" @click="submitOaTransfer">确定</el-button>
        <el-button size="medium" @click="dialogs.oaTransfer.visible = false">关闭</el-button>
      </div>
    </el-dialog>

    <!-- 上传文书 对话框-->
    <el-dialog
      :visible.sync="dialogs.uploadDoc.visible"
      title="文书上传"
      width="680px"
      :close-on-click-modal="false"
      append-to-body
      class="upload-doc-dialog"
    >
      <div class="dialog-header-info">
        <div class="info-row">
          <span class="info-label">申请编号</span>
          <span class="info-value apply-no-text">{{ detail.applyNo || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">办理单号</span>
          <span class="info-value apply-no-text">{{ (dialogs.uploadDoc.orderRef && dialogs.uploadDoc.orderRef.orderNo) || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">办理单位</span>
          <span class="info-value">{{ (dialogs.uploadDoc.orderRef && dialogs.uploadDoc.orderRef.assignDept) || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">状态</span>
          <dict-tag :options="dict.type.inner_status" :value="detail.procStatus" />
        </div>
      </div>
      <el-form
        ref="uploadDocForm"
        :model="dialogs.uploadDoc.form"
        :rules="uploadDocRules"
        label-width="100px"
        size="small"
      >
        <el-form-item label="文书类型" prop="docType">
          <el-radio-group
            v-model="dialogs.uploadDoc.form.docType"
            @change="onDocTypeChange"
            class="doc-type-radio-grid"
          >
            <el-radio
              v-for="dict in dict.type.oa_doc_type"
              :key="dict.value"
              :label="dict.value"
            >{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <!-- 仅延期文书 显示延期时间(工作日) -->
        <el-form-item
          v-if="dialogs.uploadDoc.form.docType === 'EXTEND_DOC'"
          label="延期时间"
          prop="delayWorkdays"
        >
          <el-input-number
            v-model="dialogs.uploadDoc.form.delayWorkdays"
            :min="1"
            :max="365"
            placeholder="请输入延期工作日数"
            style="width:30%;"
          />
          <div class="form-tip">(工作日) 默认20个工作日</div>
        </el-form-item>
        <!-- 仅补正文书 显示已通知申请用户 -->
        <el-form-item
          v-if="dialogs.uploadDoc.form.docType === 'SUPPLEMENT_DOC'"
          label="通知状态"
        >
          <el-checkbox v-model="dialogs.uploadDoc.form.suppNotified" disabled>
            已通知申请用户
          </el-checkbox>
        </el-form-item>
        <el-form-item label="文件上传" prop="files">
          <XxgkFileUpload
            ref="uploadDocFileUpload"
            v-model="dialogs.uploadDoc.fileList"
            temp-mode
            :attach-type="dialogs.uploadDoc.form.docType"
            attach-source="HANDLER"
            :file-type="['doc', 'docx', 'wps', 'xls', 'xlsx', 'et', 'ppt', 'pptx', 'dps', 'pdf', 'jpg', 'jpeg', 'png']"
            :limit="5"
            :file-size="10"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" size="medium" @click="submitUploadDoc">确定</el-button>
        <el-button size="medium" @click="dialogs.uploadDoc.visible = false">关闭</el-button>
      </div>
    </el-dialog>

    <!-- 状态维护 对话框 (lanhu_zhuangtaiweihuduihuakuang_1) -->
    <el-dialog
      :visible.sync="dialogs.statusMaintain.visible"
      title="状态维护"
      width="640px"
      :close-on-click-modal="false"
      append-to-body
      class="status-maintain-dialog"
    >
      <div class="dialog-header-info">
        <div class="info-row">
          <span class="info-label">申请编号</span>
          <span class="info-value apply-no-text">{{ detail.applyNo || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">办理单号</span>
          <span class="info-value apply-no-text">{{ (dialogs.statusMaintain.orderRef && dialogs.statusMaintain.orderRef.orderNo) || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">办理单位</span>
          <span class="info-value">{{ (dialogs.statusMaintain.orderRef && dialogs.statusMaintain.orderRef.assignDept) || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="info-label">当前状态</span>
          <dict-tag :options="dict.type.proc_overall_status" :value="(dialogs.statusMaintain.orderRef && (dialogs.statusMaintain.orderRef.overallStatus || dialogs.statusMaintain.orderRef.procStatus)) || ''" />
        </div>
      </div>
      <el-form
        ref="statusMaintainForm"
        :model="dialogs.statusMaintain.form"
        :rules="statusMaintainRules"
        label-width="110px"
        size="small"
      >
        <el-form-item label="办理文书号" prop="docNo" v-show="false">
          <el-input v-model="dialogs.statusMaintain.form.docNo" placeholder="请输入办理文书号" style="width:320px;" />
        </el-form-item>
        <!-- 文书序号调整（可选）：修改后 ORDER_NO 联动重算，oaDocNo 动态拼接自动跟变；已生成的申请书 PDF 文件名保留旧号 -->
        <el-form-item label="文书序号调整" prop="newOrderSeq">
          <el-input-number
            v-model="dialogs.statusMaintain.form.newOrderSeq"
            :min="1"
            :step="1"
            step-strictly
            controls-position="right"
            placeholder="留空则不调整"
            style="width:320px;"
          />
          <div v-if="dialogs.statusMaintain.form.newOrderSeq && statusMaintainOrderYear"
               style="font-size:12px;color:#409EFF;margin-top:4px;">
            新文书号预览：公开办字〔{{ statusMaintainOrderYear }}〕{{ dialogs.statusMaintain.form.newOrderSeq }}号申请单
          </div>
          <div style="font-size:12px;color:#909399;margin-top:4px;">
            序号在同年办理单内必须唯一；已生成的申请书 PDF 文件名将保留旧号
          </div>
        </el-form-item>
        <el-form-item label="办理单状态" prop="procStatus">
          <el-select v-model="dialogs.statusMaintain.form.procStatus" placeholder="请选择办理单状态" style="width:320px;">
            <!-- 主流程状态（proc_order_status 字典） -->
            <el-option
              v-for="dict in dict.type.proc_order_status"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
            />
            <!-- 硬编码：协商撤销（设置 revoke 子状态，主状态保持 PROCESSING；属于 revoke_status/overallStatus 范畴） -->
            <el-option label="协商撤销" value="NEGO_REVOKE" />
          </el-select>
        </el-form-item>
<!--        <el-form-item label="办理单级别" prop="orderLevel">-->
<!--          <el-select v-model="dialogs.statusMaintain.form.orderLevel" placeholder="请选择优先级" style="width:320px;">-->
<!--            <el-option-->
<!--              v-for="dict in dict.type.priority"-->
<!--              :key="dict.value"-->
<!--              :label="dict.label"-->
<!--              :value="dict.value"-->
<!--            />-->
<!--          </el-select>-->
<!--        </el-form-item>-->
        <el-form-item label="预计办结时间" prop="expectDate">
          <el-date-picker
            v-model="dialogs.statusMaintain.form.expectDate"
            type="date"
            value-format="yyyy-MM-dd"
            placeholder="请选择预计办结时间"
            @change="val => { if (!val) dialogs.statusMaintain.form.expectDate = null }"
            style="width:320px;"
          />
        </el-form-item>
        <el-form-item label="维护原因" prop="reason">
          <el-input
            v-model="dialogs.statusMaintain.form.reason"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="请填写状态维护的原因，将记录到操作日志"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" size="medium" @click="submitStatusMaintain">提交</el-button>
        <el-button size="medium" @click="dialogs.statusMaintain.visible = false">关闭</el-button>
      </div>
    </el-dialog>

    <!-- 人工处理对话框 -->
    <el-dialog
      :visible.sync="dialogs.manualAdjust.visible"
      title="人工处理"
      width="600px"
      :close-on-click-modal="false"
      append-to-body
    >
      <el-form ref="manualAdjustForm" :model="dialogs.manualAdjust.form" :rules="manualAdjustRules" label-width="120px" size="small">
        <el-form-item label="申请编号">
          <span>{{ detail.applyNo }}</span>
        </el-form-item>
        <el-form-item label="当前状态">
          <dict-tag :options="dict.type.inner_status" :value="detail.procStatus" />
        </el-form-item>
        <el-form-item label="调整后状态" prop="targetApplyStatus">
          <el-select v-model="dialogs.manualAdjust.form.targetApplyStatus" placeholder="请选择调整后状态（可选）" clearable style="width:100%;">
            <el-option v-for="item in dict.type.apply_status" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <!-- 优先级、预计办结日期：仅办理单级范畴。受理前（无办理单）此对话框仅用于申请单级调整，因此隐藏。
             不移除字段代码，保持 data/form 结构不变，后续如需恢复可快速改回。 -->
<!--        <el-form-item label="优先级" prop="targetPriority" v-show="false">-->
<!--          <el-select v-model="dialogs.manualAdjust.form.targetPriority" placeholder="请选择优先级（可选）" clearable style="width:100%;">-->
<!--            <el-option v-for="item in dict.type.priority" :key="item.value" :label="item.label" :value="item.value" />-->
<!--          </el-select>-->
<!--        </el-form-item>-->
        <el-form-item label="预计办结日期" prop="targetDeadlineAt" v-show="false">
          <el-date-picker
            v-model="dialogs.manualAdjust.form.targetDeadlineAt"
            type="date"
            value-format="yyyy-MM-dd"
            placeholder="选择预计办结日期（可选）"
            style="width:100%;"
          />
        </el-form-item>
        <el-form-item label="变更原因" prop="remarkContent">
          <el-input
            v-model="dialogs.manualAdjust.form.remarkContent"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="请填写变更原因说明（必填），将记录到操作日志"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" size="medium" @click="submitManualAdjust">确定</el-button>
        <el-button size="medium" @click="dialogs.manualAdjust.visible = false">取消</el-button>
      </div>
    </el-dialog>
    <!-- 办结对话框：选择答复分类（一级+二级联动） -->
    <el-dialog
      :visible.sync="finishDialog.visible"
      title="办结归档"
      width="500px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-form ref="finishForm" :model="finishForm" :rules="finishRules" label-width="100px">
        <el-form-item label="办理单号">
          <span>{{ finishDialog.orderNo }}</span>
        </el-form-item>
        <el-form-item label="办结类型" prop="answerCategory">
          <el-select
            v-model="finishForm.answerCategory"
            placeholder="请选择办结类型"
            style="width: 100%;"
            clearable
            @change="handleCategoryChange"
          >
            <el-option
              v-for="dict in dict.type.answer_category"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="子类型" prop="answerSubCategory">
          <el-select
            v-model="finishForm.answerSubCategory"
            :placeholder="finishForm.answerCategory ? '请选择子类型' : '请先选择办结类型'"
            :disabled="!finishForm.answerCategory"
            style="width: 100%;"
            clearable
          >
            <el-option
              v-for="dict in subCategoryOptions"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
            />
          </el-select>
        </el-form-item>
        <!-- 邮寄单号：仅答复获取方式=MAIL 时显示 -->
        <el-form-item v-if="finishDialog.applyInfoFormat === 'MAIL'" label="邮寄单号" prop="mailNo">
          <el-input
            v-model="finishForm.mailNo"
            placeholder="请输入挂号信/快递单号"
            clearable
            style="width: 100%;"
            maxlength="64"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" size="medium" :loading="finishDialog.submitting" @click="submitFinish">确 认</el-button>
        <el-button size="medium" @click="finishDialog.visible = false">取 消</el-button>
      </div>
    </el-dialog>
    <!-- 文件预览弹窗（DOCX 渲染、PDF/图片 iframe/img） -->
    <file-preview
      :visible.sync="filePreview.visible"
      :file-id="filePreview.fileId"
      :file-name="filePreview.fileName"
      :file-type="filePreview.fileType"
    />
  </div>
</template>

<script>
import { getWorkbench, exportApplyPdf } from '@/api/xxgk/workbench'
import { dispatchState } from '@/api/xxgk/state'
import { getMaxOrderSeq } from '@/api/xxgk/procOrder'
import { downloadAttach } from '@/api/xxgk/attach'
import { getBizOperByApplyNo } from '@/api/xxgk/bizOper'
import request from '@/utils/request'
import { saveAs } from 'file-saver'
import XxgkFileUpload from '@/components/XxgkFileUpload'
import FilePreview from '@/components/FilePreview'

export default {
  name: 'WorkbenchDetail',
  components: { XxgkFileUpload, FilePreview },
  // updated by zhangxl on 20261030 答复子分类字典值唯一化：6 套 answer_sub_category_N 合并为单一 answer_sub_category
  dicts: ['inner_status', 'proc_order_status', 'proc_overall_status', 'consult_status', 'applicant_type', 'ent_type', 'apply_source', 'apply_info_format', 'apply_usage', 'supp_status', 'answer_category', 'answer_sub_category', 'oa_doc_type', 'id_card_type', 'apply_status', 'sys_param', 'attach_type', 'status_event', 'dept_bureau', 'dept_center'],
  data() {
    return {
      loading: false,
      // 禁止二次提交：生成申请文书loading（按orderNo锁定）
      generatingApplyDoc: {},
      // 区块折叠状态（申请人信息 / 申请信息）
      collapsed: { applicant: false, apply: false, procOrders: [0] },
      // 右侧抽屉：办理流程详情
      drawer: { timeline: false },
      // 业务操作日志（按申请单号查询的全部日志）
      bizOperLogs: [],
      // 分组后的操作日志：{ applyLogs: [], orderGroups: [{ orderNo, logs, collapsed }] }
      bizOperGrouped: null,
      // 办理单日志折叠状态
      orderLogCollapsed: [],
      // 工作台基础信息（workbench）字段名与后端 XxgkApplyWorkbenchVO 对齐
      detail: {
        id: null,
        applyNo: '', orderNo: '', docNo: '', applyStatus:'',
        procStatus: '', priority: '1',
        applyAt: '', acceptAt: '', remainDays: 0,
        // 视图聚合时间字段（来自办理单 MIN/MAX 聚合）
        firstStartOaAt: '', latestAnswerAt: '', latestFinishedAt: '', latestRevokeAt: '',
        assignDept: '', assignDeptHandler: '',
        // 申请人类型 NATURAL-个人 CORP-企业 OTHER-其他
        applicantType: 'NATURAL',
        // 个人字段
        natureName: '', natureIdcardType: '', natureIdcardNo: '',
        natureIdcardFront: '', natureIdcardBack: '', natureOrgName: '',
        // 企业字段
        entName: '', entType: '', entCreditCode: '',
        entLegalPerson: '', entContactName: '', entLicensePhoto: '',
        // 公共联系字段
        contactPhone: '', contactEmail: '',
        contactAddress: '', contactZip: '', contactFax: '',
        mailAddress: '',
        // 申请信息字段
        applySource: '', applyInfoFormat: '',
        applyContent: '', applyUsage: '', applyPurpose: '',
        remark: '',
        suppStatus: '', mailNo: '',
        // can* 按钮位由后端 VO getter 计算，首屏默认 0 防 undefined
        canEditApply: 0, canFormalReview: 0, canOaTransfer: 0, canStartSupp: 0, canAddProcOrder: 0
      },
      attachments: [],
      supplements: [],
      // F-04-047 前置补正通知书（场合1，ORDER_NO 为空），集中展示在申请单级
      suppDocNotices: [],
      // 办理单列表（一个台账可能对应多个承办司局的办理单）
      procOrders: [],
      activeStep: 0,
      timelineNodes: [],
      // 办结对话框状态
      finishDialog: {
        visible: false,
        orderNo: '',
        orderId: null,
        applyInfoFormat: '',  // 从 detail 带入，判断是否显示 mailNo 输入
        submitting: false
      },
      finishForm: {
        answerCategory: '',
        answerSubCategory: '',
        mailNo: ''
      },
      finishRules: {
        answerCategory: [{ required: true, message: '请选择办结类型', trigger: 'change' }],
        answerSubCategory: [{ required: true, message: '请选择子类型', trigger: 'change' }]
      },
      // 文件预览弹窗状态
      filePreview: {
        visible: false,
        fileId: null,
        fileName: '',
        fileType: ''
      },
      // 四个对话框状态
      dialogs: {
        formalReview: {
          visible: false,
          form: { result: 'PASS', rejectReason: '', remark: '' }
        },
        oaTransfer: {
          visible: false,
          orders: [],
          globalMaxSeq: 0
        },
        uploadDoc: {
          visible: false,
          form: { docType: '', orderId: null },
          fileList: [],
          orderRef: null
        },
        statusMaintain: {
          visible: false,
          form: {
            docNo: '',
            procStatus: '',
            orderLevel: '1',
            expectDate: '',
            reason: '',
            newOrderSeq: null
          },
          orderRef: null
        },
        manualAdjust: {
          visible: false,
          form: {
            targetApplyStatus: '',
            targetPriority: '',
            targetDeadlineAt: '',
            remarkContent: ''
          }
        }
      },
      // 表单校验规则
      formalReviewRules: {
        result: [{ required: true, message: '请选择审查结果', trigger: 'change' }],
        rejectReason: [
          { required: true, message: '请填写驳回原因', trigger: 'blur' },
          { max: 500, message: '驳回原因不能超过500个字符', trigger: 'blur' }
        ],
        remark: [
          { max: 200, message: '备注不能超过200个字符', trigger: 'blur' }
        ]
      },
      uploadDocRules: {
        docType: [{ required: true, message: '请选择文书类型', trigger: 'change' }],
        delayWorkdays: [{ required: true, message: '请输入延期工作日数', trigger: 'change' }]
      },
      statusMaintainRules: {
        reason: [
          { required: true, message: '请填写维护原因', trigger: 'blur' },
          { max: 500, message: '维护原因不能超过500个字符', trigger: 'blur' }
        ]
      },
      manualAdjustRules: {
        remarkContent: [
          { required: true, message: '请填写变更原因说明', trigger: 'blur' },
          { max: 500, message: '变更原因说明不能超过500个字符', trigger: 'blur' }
        ]
      }
    }
  },
  computed: {
    // updated by zhangxl on 20261030 答复子分类字典值唯一化：字典值形如「父类编码_序号」（如 DISCLOSE_1），
    // 直接按所选一级分类前缀过滤，不再依赖 answer_category 的 dictSort 拼字典类型名
    subCategoryOptions() {
      if (!this.finishForm.answerCategory) return []
      const prefix = this.finishForm.answerCategory + '_'
      return (this.dict.type.answer_sub_category || []).filter(d => d.value.indexOf(prefix) === 0)
    },
    // 当前最大序号：优先取数据库全局最大序号，否则取当前申请单已存在办理单的最大序号
    currentMaxSeq() {
      if (this.dialogs.oaTransfer.globalMaxSeq > 0) {
        return this.dialogs.oaTransfer.globalMaxSeq
      }
      if (!this.procOrders || this.procOrders.length === 0) return 0
      return this.procOrders.reduce((max, o) => {
        const s = parseInt(o.orderSeq)
        return isNaN(s) ? max : Math.max(max, s)
      }, 0)
    },
    // 当前办理年份：优先取数据字典配置的当前办理年份，否则取当前年份
    currentOrderYear() {
      const dictYear = this.getSysParam('current_year')
      if (dictYear) return parseInt(dictYear)
      return new Date().getFullYear()
    },
    // 状态维护弹窗的办理年份：取被维护办理单自身的 orderYear，兜底当前办理年份（用于文书号预览）
    statusMaintainOrderYear() {
      const ref = this.dialogs.statusMaintain.orderRef
      return (ref && ref.orderYear) ? parseInt(ref.orderYear) : this.currentOrderYear
    },
    // 系统在办文书号（顶部显示）：公开办字[2026]001号（基于 currentMaxSeq + 1）
    nextDocNo() {
      const year = this.currentOrderYear
      const seq = this.currentMaxSeq + 1
      return `公开办字[${year}]${String(seq).padStart(3, '0')}号`
    },
    // can* 按钮位已迁至后端 XxgkApplyWorkbenchVO getter 计算，前端只读 detail.canXxx（1/0）
  },
  created() {
    this.loadDetail()
  },
  methods: {
    async loadDetail() {
      const id = (this.$route && (this.$route.params.id || this.$route.query.id))
      if (!id) {
        this.$modal.msgWarning('缺少台账ID参数')
        return
      }
      this.loading = true
      try {
        // 加载台账详情（后端返回结构：{ apply, procOrders, attachs }）
        const res = await getWorkbench(id)
        if (res && res.data) {
          // 1. 申请受理单主信息
          const applyData = res.data.apply || res.data
          this.detail = Object.assign(this.detail, applyData)
          // 同步 innerStatus → procStatus，兼容页面原有状态判断逻辑
          this.detail.procStatus = applyData.innerStatus || applyData.applyStatus
          // 2. 附件列表（按 attachType 区分申请材料/补正材料）
          const attachs = res.data.attachs || []
          this.attachments = attachs.filter(a => a.attachType === 'APPLY_MAT')
          this.supplements = attachs.filter(a => a.attachType === 'SUPPLEMENT_MAT')
          // F-04-047 前置补正通知书（场合1）：补正挂申请单，ORDER_NO 为空，申请单级集中展示
          this.suppDocNotices = attachs.filter(a => a.attachType === 'SUPPLEMENT_DOC' && !a.orderNo)
          // 3. 办理单列表（后端已返回 procOrders，直接使用）
          if (res.data.procOrders && res.data.procOrders.length > 0) {
            this.procOrders = res.data.procOrders.map(row => this.enrichProcOrder(row))
          }
        }
        // 构建时间轴
        this.buildTimeline()
      } catch (e) {
        console.error('[workbench/detail] 加载详情失败：', e)
        this.$modal.msgError('加载详情失败')
      } finally {
        this.loading = false
      }
    },
    enrichProcOrder(row) {
      // 补全办理单展示所需的默认字段
      // 办理单仅在「初审通过 + 分拨司局」后创建，默认状态 = OA办理中 (IN_PROGRESS)
      const base = Object.assign({
        priority: '1',
        procStatus: 'PROCESSING',
        expectDate: '',
        remainDays: 0
      }, row)
      // OA文书附件列表（后端 XxgkAttach 字段与模板一致，直接使用）
      base.oaDocs = row.oaDocs || []
      // 操作日志字段映射：后端 operType/operAt/remark/operUserName -> 前端 opType/opTime/opContent/opUser
      base.opLogs = (row.opLogs || []).map(log => Object.assign({}, log, {
        opType: log.operType,
        opTime: log.operAt,
        opContent: log.remark,
        opUser: log.operUserName
      }))
      return base
    },
    // === 办理时间轴 + steps 点亮（纯时间字段驱动，零 procStatus 判断）===
    buildTimeline() {
      const d = this.detail
      const nodes = []
      // 节点1: 提交申请 → applyAt
      nodes.push({
        title: '提交申请',
        time: d.applyAt ? this.parseDateTimeShort(d.applyAt) : '-',
        desc: '申请人提交政府信息公开申请。',
        actor: this.getApplicantName(d),
        type: 'primary', hollow: false, color: '#409EFF'
      })
      // 节点2: 受理登记 → acceptAt
      if (d.acceptAt) {
        nodes.push({
          title: '受理登记',
          time: d.acceptAt ? this.parseDateTimeShort(d.acceptAt) : '-',
          desc: `已分配承办司局${d.assignDept ? '【' + d.assignDept + '】' : ''}，予以受理。`,
          actor: '管理员',
          type: 'success', hollow: false, color: '#67C23A'
        })
      }
      // 节点3: OA办理 → firstStartOaAt（视图聚合 MIN(startOa_at)）
      if (d.firstStartOaAt) {
        const finished = !!d.latestFinishedAt || !!d.latestAnswerAt
        nodes.push({
          title: 'OA办理',
          time: d.firstStartOaAt ? this.parseDateTimeShort(d.firstStartOaAt) : '-',
          desc: finished ? '承办司局已完成对相关信息的检索、审核。' : '承办司局正在对相关信息进行检索、审核。',
          actor: d.assignDeptHandler ? '承办人：' + d.assignDeptHandler : '承办司局',
          type: finished ? 'success' : '',
          hollow: !finished,
          color: finished ? '#67C23A' : '#909399'
        })
      }
      // 节点4: 动态标题 — 有 latestRevokeAt → 用户撤销；有 latestAnswerAt → 出具答复
      if (d.latestRevokeAt || d.latestAnswerAt) {
        if (d.latestRevokeAt) {
          // 撤销优先级更高（用户主动终止流程）
          nodes.push({
            title: '用户撤销',
            time: d.latestRevokeAt ? this.parseDateTimeShort(d.latestRevokeAt) : '-',
            desc: '申请人撤销申请，办理流程终止。',
            actor: '申请人',
            type: 'info', hollow: false, color: '#909399'
          })
        } else {
          nodes.push({
            title: '出具答复',
            time: d.latestAnswerAt ? this.parseDateTimeShort(d.latestAnswerAt) : '-',
            desc: '已出具答复书，将通过约定方式送达申请人。',
            actor: '司局负责人审批',
            type: 'success', hollow: false, color: '#67C23A'
          })
        }
      }
      // 节点5: 办结归档 → latestFinishedAt（视图聚合 MAX(finished_at)）
      if (d.latestFinishedAt) {
        nodes.push({
          title: '办结归档',
          time: d.latestFinishedAt ? this.parseDateTimeShort(d.latestFinishedAt) : '-',
          desc: '本申请办理流程结束，所有材料已归档。',
          actor: '系统',
          type: 'success', hollow: false, color: '#13ce66'
        })
      }
      this.timelineNodes = nodes

      // steps 激活索引（5步：0=提交 1=受理 2=OA办理 3=答复/撤销 4=办结）
      // ★ 纯时间字段驱动：哪个时间点落库了就推进到哪一步
      let step = 0
      if (d.applyAt)                              step = 0   // 提交申请总有
      if (d.acceptAt)                             step = 1
      if (d.firstStartOaAt)                       step = 2
      if (d.latestRevokeAt || d.latestAnswerAt)   step = 3   // 撤销 or 答复
      if (d.latestFinishedAt)                     step = 4
      this.activeStep = step
    },
    // === 打开办理流程抽屉 ===
    openTimelineDrawer() {
      this.drawer.timeline = true
      this.loadBizOperLogs()
    },
    // === 加载业务操作日志并按 申请单级 / 办理单级 分组 ===
    async loadBizOperLogs() {
      const applyNo = this.detail.applyNo
      if (!applyNo) {
        this.bizOperGrouped = null
        return
      }
      try {
        const res = await getBizOperByApplyNo(applyNo)
        const logs = res.data || []
        this.bizOperLogs = logs
        // 分组：orderNo 为空 → 申请单级；否则按 orderNo 分组
        const applyLogs = logs.filter(l => !l.orderNo)
        const orderMap = {}
        logs.filter(l => l.orderNo).forEach(l => {
          if (!orderMap[l.orderNo]) orderMap[l.orderNo] = []
          orderMap[l.orderNo].push(l)
        })
        const orderGroups = Object.keys(orderMap).map((no, idx) => ({
          orderNo: no,
          logs: orderMap[no],
          collapsed: idx !== 0 // 默认展开第一个办理单
        }))
        this.bizOperGrouped = { applyLogs, orderGroups }
        // 初始化办理单折叠状态（默认展开第一个）
        this.orderLogCollapsed = orderGroups.map((g, idx) => idx === 0 ? g.orderNo : '')
      } catch (e) {
        console.error('加载操作日志失败:', e)
        this.bizOperGrouped = null
      }
    },
    stepTitle(i) {
      const d = this.detail
      if (i === 3) {
        // 动态标题：有 latestRevokeAt → 用户撤销；有 latestAnswerAt → 出具答复；都没有 → 出具答复（默认）
        if (d.latestRevokeAt) return '用户撤销'
        return '出具答复'
      }
      return ''
    },
    stepText(i) {
      const d = this.detail
      // 节点0: 提交申请 → applyAt
      if (i === 0) return d.applyAt ? this.parseDateTimeShort(d.applyAt) : ''
      // 节点1: 受理登记 → acceptAt
      if (i === 1) {
        return d.acceptAt ? this.parseDateTimeShort(d.acceptAt) : '待受理'
      }
      // 节点2: OA办理 → firstStartOaAt
      if (i === 2) {
        return d.firstStartOaAt ? this.parseDateTimeShort(d.firstStartOaAt) : '未开始'
      }
      // 节点3: 动态 — 有 latestRevokeAt → 显示撤销时间；有 latestAnswerAt → 显示答复时间
      if (i === 3) {
        if (d.latestRevokeAt) return this.parseDateTimeShort(d.latestRevokeAt)
        if (d.latestAnswerAt) return this.parseDateTimeShort(d.latestAnswerAt)
        return ''
      }
      // 节点4: 办结归档 → latestFinishedAt
      if (i === 4) {
        return d.latestFinishedAt ? this.parseDateTimeShort(d.latestFinishedAt) : ''
      }
      return ''
    },

    // === 工具方法 ===
    getApplicantName(d) {
      // 根据申请人类型返回对应名称：个人返回姓名，企业返回企业名称
      if (d.applicantType === 'NATURAL') return d.natureName || d.entName
      if (d.applicantType === 'CORP') return d.entName
      return d.entName || d.natureName || '-'
    },
    getDictLabel(dictOptions, value) {
      const item = (dictOptions || []).find(d => d.value === value)
      return item ? item.label : value
    },
    suppStatusText(s) {
      const map = {
        'WAIT_SUPP': '等待补正',
        'PENDING': '等待补正',
        'SUPP_COMPLETED': '已补正',
        'SUPP_OVERDUE': '补正逾期'
      }
      return map[s] || s
    },
    formatFileSize(bytes) {
      if (!bytes) return '-'
      if (bytes < 1024) return bytes + 'B'
      if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + 'KB'
      return (bytes / 1024 / 1024).toFixed(2) + 'MB'
    },
    // 读取系统参数字典（sys_param）的值，例如 current_year / current_stat_month
    getSysParam(paramKey) {
      const list = (this.dict && this.dict.type && this.dict.type.sys_param) || []
      const item = list.find(d => d.dictLabel === paramKey || d.remark === paramKey)
      return item ? item.dictValue : null
    },
    parseDateTime(time) {
      if (!time) return '-'
      return String(time).substring(0, 19)
    },
    /** 短日期：yyyy-MM-dd（截取前 10 位，兼容 Date/ISO 字符串/timestamp） */
    parseDateTimeShort(t) {
      if (!t) return ''
      return String(t).substring(0, 10)
    },
    /** 短时间：HH:mm（截取 11-16 位） */
    parseTimeShort(t) {
      if (!t) return ''
      return String(t).substring(11, 16)
    },
    goBack() {
      if (this.$route && this.$route.query && this.$route.query.back) {
        this.$router.push(this.$route.query.back)
      } else if (window.history.length > 1) {
        this.$router.back()
      } else {
        this.$router.push('/xxgk/workbench')
      }
    },
    // 获取文件扩展名
    getFileExt(f) {
      const name = ((f && (f.fileName || f.name)) || "").toLowerCase()
      const m = name.match(/\.([a-z0-9]+)$/)
      return m ? m[1] : ""
    },
    // 是否可在线预览：仅图片和 PDF 提供查看按钮，其他类型只提供下载
    canPreview(f) {
      const ext = this.getFileExt(f)
      return ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp', 'svg', 'pdf'].includes(ext)
    },
    // 文件预览：DOCX 用 FilePreview 组件(docx-preview渲染)，DOC/XLS/XLSX/PPT/PPTX 用 FilePreview(提示下载)，其他用 window.open
    previewFile(f) {
      if (!f || !f.id) {
        this.$modal.msgWarning('文件信息不完整，无法预览')
        return
      }
      const ext = this.getFileExt(f)
      const needDialog = ["doc", "docx", "xls", "xlsx", "ppt", "pptx"].includes(ext)
      if (needDialog) {
        // 需要 docx-preview 渲染或 格式提示的：走 FilePreview 组件弹窗
        this.filePreview = {
          visible: true,
          fileId: f.id,
          fileName: f.fileName || f.name || "",
          fileType: ext
        }
        return
      }
      // 图片/PDF/其他：blob URL + window.open
      this.previewByWindowOpen(f)
    },
    async previewByWindowOpen(f) {
      try {
        const res = await request({
          url: '/xxgk/attach/preview/' + f.id,
          method: 'get',
          responseType: 'blob'
        })
        if (res.type && res.type.indexOf('application/json') !== -1) {
          const text = await res.text()
          const rspObj = JSON.parse(text)
          this.$modal.msgError(rspObj.msg || '文件预览失败')
          return
        }
        const blob = new Blob([res], { type: res.type })
        const url = window.URL.createObjectURL(blob)
        window.open(url, '_blank')
        setTimeout(() => window.URL.revokeObjectURL(url), 60000)
      } catch (e) {
        console.error('[previewFile] 预览失败：', e)
        this.$modal.msgError('文件预览失败')
      }
    },
    // 文件下载：通过 axios 携带 Token 获取文件流，用 file-saver 触发下载
    async downloadFile(f) {
      if (!f || !f.id) {
        this.$modal.msgWarning('文件信息不完整，无法下载')
        return
      }
      try {
        const res = await downloadAttach(f.id)
        // 后端返回错误时可能是 JSON
        if (res.type && res.type.indexOf('application/json') !== -1) {
          const text = await res.text()
          const rspObj = JSON.parse(text)
          this.$modal.msgError(rspObj.msg || '文件下载失败')
          return
        }
        const fileName = f.fileName || f.name || '下载文件'
        saveAs(new Blob([res]), fileName)
      } catch (e) {
        console.error('[downloadFile] 下载失败：', e)
        this.$modal.msgError('文件下载失败')
      }
    },
    // 证件照片预览：natureIdcardFront/Back、entLicensePhoto 字段存的是 XXGK_ATTACH 的 attachId
    // 复用 previewFile 逻辑：图片走 previewByWindowOpen（blob URL + window.open）
    previewImage(attachId) {
      if (!attachId) {
        this.$modal.msgWarning('证件照片未上传')
        return
      }
      // 构造临时文件对象，复用 previewFile 的图片分支
      const fakeFile = { id: attachId, fileName: '证件照片.jpg' }
      this.previewFile(fakeFile)
    },
    // 下载申请书PDF（传入办理单对象）
    // 使用 axios 携带 token 请求 blob，再通过 file-saver 触发下载
    async handleDownloadApplyPdf(order) {
      if (!order || !order.id) {
        this.$modal.msgWarning('未找到可下载的办理单')
        return
      }
      try {
        const data = await exportApplyPdf(order.id)
        // 后端错误时返回 JSON，成功时返回 PDF 二进制流
        if (data.type && data.type.indexOf('application/json') !== -1) {
          const text = await data.text()
          const rspObj = JSON.parse(text)
          this.$modal.msgError(rspObj.msg || '申请书PDF生成失败')
          return
        }
        // 文件名：公开办字[年号]序列号.pdf
        const year = order.orderYear || new Date().getFullYear()
        const seq = order.orderSeq ? String(order.orderSeq).padStart(3, '0') : '001'
        const fileName = `公开办字[${year}]${seq}.pdf`
        const blob = new Blob([data], { type: 'application/pdf' })
        saveAs(blob, fileName)
      } catch (e) {
        console.error('下载申请书PDF失败', e)
        this.$modal.msgError('下载申请书PDF失败，请联系管理员')
      }
    },
    // 生成申请文书：将当前时间写入start_oa_at，生成申请书PDF存入附件，办理单状态流转到处理中
    handleGenerateApplyDoc(order) {
      if (!order || !order.orderNo) {
        this.$modal.msgWarning('未找到可生成文书的办理单')
        return
      }
      // 禁止二次提交：loading中直接返回
      if (this.generatingApplyDoc[order.orderNo]) {
        return
      }
      this.$modal.confirm(
        `确认对办理单【${order.orderNo}】生成申请文书？\n\n系统将生成申请书PDF，可能花费较长时间，请耐心等待。办理单状态将变更为"处理中"。`,
        '生成申请文书确认'
      ).then(() => {
        this.$set(this.generatingApplyDoc, order.orderNo, true)
        dispatchState({
          eventCode: 'GENERATE_UPLOAD_PDF',
          applyNo: this.detail.applyNo,
          orderNo: order.orderNo
        }).then(() => {
          this.$modal.msgSuccess('申请文书生成成功')
          this.loadDetail()
        }).catch(() => {
          // 异常已由 request 拦截器统一提示
        }).finally(() => {
          this.$set(this.generatingApplyDoc, order.orderNo, false)
        })
      }).catch(() => {})
    },
    handleUploadOaDoc(order) {
      // oa_doc_type 字典默认项=ANSWER_DOC；EXTEND_DOC 默认延期20个工作日；SUPPLEMENT_DOC 默认已通知
      this.dialogs.uploadDoc = {
        visible: true,
        form: {
          docType: 'ANSWER_DOC',
          orderId: order ? order.id : null,
          delayWorkdays: 20,
          suppNotified: true
        },
        fileList: [],
        orderRef: order || null
      }
      this.$nextTick(() => {
        if (this.$refs.uploadDocForm) this.$refs.uploadDocForm.clearValidate()
        // ★ 清空组件的软删除追踪，防止上一次打开对话框的 deletedAttachIds 串到这一次
        if (this.$refs.uploadDocFileUpload) {
          this.$refs.uploadDocFileUpload.removedAttachIds = []
        }
      })
    },
    // F-04-047 受理后分拨前发起补正通知：复用上传文书对话框，orderRef=null → 后端走申请单级场合1
    openPreTransferSupplementDoc() {
      this.handleUploadOaDoc(null)
      this.$nextTick(() => {
        // 场合1 仅允许补正通知书，强制文书类型（默认是 ANSWER_DOC）
        this.dialogs.uploadDoc.form.docType = 'SUPPLEMENT_DOC'
      })
    },
    // 文书类型切换事件：切到 EXTEND_DOC 时，若未填工作日则默认20
    onDocTypeChange(val) {
      if (val === 'EXTEND_DOC' && !this.dialogs.uploadDoc.form.delayWorkdays) {
        this.dialogs.uploadDoc.form.delayWorkdays = 20
      }
    },
    handleStatusMaintain(order) {
      // 状态维护：单办理单操作，传入 applyNo 和 orderNo
      this.dialogs.statusMaintain = {
        visible: true,
        form: {
          docNo: order.orderTitle || order.orderNo || '',
          procStatus: order.procStatus || '',
          orderLevel: order.priority || '1',
          expectDate: order.deadlineAt || '',
          reason: '',
          newOrderSeq: order.orderSeq || null
        },
        orderRef: order || null
      }
      this.$nextTick(() => {
        if (this.$refs.statusMaintainForm) this.$refs.statusMaintainForm.clearValidate()
      })
    },
    // === 形式审查对话框 ===
    openFormalReview() {
      this.dialogs.formalReview = {
        visible: true,
        form: { result: 'PASS', rejectReason: '', remark: '' }
      }
      this.$nextTick(() => {
        if (this.$refs.formalReviewForm) this.$refs.formalReviewForm.clearValidate()
      })
    },
    submitFormalReview() {
      const dlg = this.dialogs.formalReview
      this.$refs.formalReviewForm.validate(valid => {
        if (!valid) return
        if (dlg.form.result === 'REJECT' && !dlg.form.rejectReason.trim()) {
          this.$modal.msgWarning('请填写驳回原因')
          return
        }
        const action = dlg.form.result === 'PASS' ? '通过' : '驳回'
        this.$modal.confirm(`确认对【${this.detail.applyNo}】执行形式审查【${action}】操作？`, '形式审查确认').then(() => {
          // 调用状态机统一入口
          const eventCode = dlg.form.result === 'PASS' ? 'FORMAL_REVIEW_PASS' : 'FORMAL_REVIEW_REJECT'
          const params = {
            eventCode: eventCode,
            applyNo: this.detail.applyNo
          }
          // 驳回时传驳回原因；通过时传备注作为 remarkContent
          if (dlg.form.result === 'REJECT') {
            params.rejectReason = dlg.form.rejectReason
          } else if (dlg.form.remark) {
            params.remarkContent = dlg.form.remark
          }
          dispatchState(params).then(res => {
            this.$modal.msgSuccess(`形式审查${action}成功`)
            // 状态变更后重新加载详情（VO 计算的 canXxx / 视图派生的 innerStatus 等全量刷新）
            this.loadDetail()
            dlg.visible = false
          }).catch(() => {
            // 异常已由 request 拦截器统一提示
          })
        }).catch(() => {})
      })
    },
    // === 分拨司局/办理司局录入对话框 ===
    openOaTransfer() {
      const year = this.currentOrderYear
      // 从数据库查询当前年份已存在办理单的全局最大序号
      getMaxOrderSeq(year).then(res => {
        const globalMaxSeq = (res.data != null ? Number(res.data) : 0) || 0
        this.dialogs.oaTransfer = {
          visible: true,
          globalMaxSeq: globalMaxSeq,
          orders: [{
            selected: false,
            docNo: `公开办字[${year}]${String(globalMaxSeq + 1).padStart(3, '0')}号`,
            assignDept: ''
          }]
        }
      })
    },
    addOaOrder() {
      const year = this.currentOrderYear
      const baseSeq = this.currentMaxSeq
      const nextSeq = baseSeq + this.dialogs.oaTransfer.orders.length + 1
      this.dialogs.oaTransfer.orders.push({
        selected: false,
        docNo: `公开办字[${year}]${String(nextSeq).padStart(3, '0')}号`,
        assignDept: ''
      })
    },
    removeOaOrder(idx) {
      if (this.dialogs.oaTransfer.orders.length <= 1) {
        this.$modal.msgWarning('至少保留一条办理单记录')
        return
      }
      this.dialogs.oaTransfer.orders.splice(idx, 1)
      // 删除后重新计算文书号，保持序号连续
      const year = this.currentOrderYear
      const baseSeq = this.currentMaxSeq
      this.dialogs.oaTransfer.orders.forEach((o, i) => {
        o.docNo = `公开办字[${year}]${String(baseSeq + 1 + i).padStart(3, '0')}号`
      })
    },
    submitOaTransfer() {
      const orders = this.dialogs.oaTransfer.orders
      if (orders.length === 0) {
        this.$modal.msgWarning('请至少添加一条办理单')
        return
      }
      for (let i = 0; i < orders.length; i++) {
        if (!orders[i].assignDept) {
          this.$modal.msgWarning(`第 ${i + 1} 行请选择办理司局`)
          return
        }
      }
      this.$modal.confirm(`确认对【${this.detail.applyNo}】执行分拨司局操作，共生成 ${orders.length} 条办理单？`, '分拨司局确认').then(() => {
        // 构造办理单数据：优先级继承申请优先级，分配时间为当前时间
        const year = this.currentOrderYear
        const baseSeq = this.currentMaxSeq
        const procOrders = orders.map((o, idx) => {
          const seq = baseSeq + 1 + idx
          return {
            applyNo: this.detail.applyNo,
            orderYear: year,
            orderSeq: seq,
            orderNo: `BL-${year}-${String(seq).padStart(4, '0')}`,
            procPriority: this.detail.priority || '1',
            assignDept: o.assignDept
          }
        })
        dispatchState({
          eventCode: 'TRANSFER_OA',
          applyNo: this.detail.applyNo,
          extraParams: { procOrders }
        }).then(() => {
          this.$modal.msgSuccess('分拨司局成功')
          this.loadDetail()
          this.dialogs.oaTransfer.visible = false
        }).catch(() => {
          // 异常已由 request 拦截器统一提示
        })
      }).catch(() => {})
    },
    // === 上传文书对话框辅助方法 ===
    // 两阶段上传:
    //   阶段1 (选文件即时): XxgkFileUpload tempMode 调 POST /xxgk/upload/temp
    //                       后端 insertTemp() 直接写 XXGK_ATTACH（APPLY_NO=null, DELETE_FLG=0）
    //                       返回真实 attachId，组件 fileList 里每个 file 都有 attachId
    //   阶段2 (点确定):
    //       ① 从 fileList 提取 validAttachIds（当前保留的 temp 文件）
    //       ② 从组件 removedAttachIds 拿 deletedAttachIds（已被用户删掉的 temp 文件）
    //       ③ 调状态机 POST /xxgk/state/dispatch，把以上 ids + attachType + attachSource 塞进 extraParams
    //       ④ 状态机 Rule.execute() 内部 processOaAttachments() 做软删 + 转正
    //       ⑤ 关对话框 + loadDetail() 刷新详情
    submitUploadDoc() {
      this.$refs.uploadDocForm.validate(valid => {
        if (!valid) return
        const dlg = this.dialogs.uploadDoc
        // 优先通过 ref 直接读取组件内部 fileList(避免 v-model 同步时序问题)
        const uploadRef = this.$refs.uploadDocFileUpload
        const refFileList = (uploadRef && uploadRef.fileList) || dlg.fileList || []
        if (!refFileList || refFileList.length === 0) {
          this.$modal.msgWarning('请先选择并上传至少一个文件')
          return
        }
        // 过滤已成功上传的：attachId 必须有值（后端 insertTemp 现在一定返回真实 attachId）
        const validItems = refFileList.filter(f => f && f.attachId)
        if (validItems.length === 0) {
          this.$modal.msgWarning('仍有文件正在上传中，请稍候或等待文件上传完成')
          return
        }
        const docType = dlg.form.docType
        const applyNo = this.detail.applyNo
        const orderNo = (dlg.orderRef && dlg.orderRef.orderNo) || ''
        if (!applyNo) { this.$modal.msgWarning('申请单号丢失'); return }
        // F-04-047：受理后分拨前发起补正（orderRef=null）时 orderNo 为空，属合法场合1；
        // 其余文书类型必须有办理单号
        if (!orderNo && docType !== 'SUPPLEMENT_DOC') { this.$modal.msgWarning('办理单号丢失，请在办理单行点击【上传OA文书】'); return }
        // EXTEND_DOC 校验：延期工作日数必填
        if (docType === 'EXTEND_DOC' && !dlg.form.delayWorkdays) {
          this.$modal.msgWarning('请输入延期工作日数')
          return
        }

        // ====== ① 提取 validAttachIds & deletedAttachIds ======
        const validAttachIds = validItems.map(f => f.attachId)
        // 组件软删除追踪已被用户删掉的 temp 文件 attachId
        const deletedAttachIds = (uploadRef && uploadRef.removedAttachIds) || []

        // ====== ② 状态机参数（文书类型 → 事件码 映射） ======
        const DOC_TYPE_EVENT_MAP = {
          ANSWER_DOC:  'UPLOAD_REPLY_DOC',       // 答复书
          CONSULT_DOC: 'UPLOAD_CONSULT_DOC',     // 征求第三方意见告知书
          CO_ISSUE_CONSULT_DOC: 'UPLOAD_CONSULT_DOC', // 联合发文征求意见函（复用征询状态机逻辑）
          EXTEND_DOC:  'UPLOAD_DELAY_DOC',       // 延期告知书
          SUPPLEMENT_DOC: 'UPLOAD_SUPPLEMENT_DOC'   // 补正通知书
        }
        const eventCode = DOC_TYPE_EVENT_MAP[docType]
        const docTypeLabel = ((this.dict.type.oa_doc_type || []).find(d => d.value === docType) || {}).label || docType
        const requireStateDispatch = !!eventCode
        if (!requireStateDispatch) {
          const vals = (this.dict.type.oa_doc_type || []).map(d => d.value).join('、')
          this.$modal.msgWarning(
            `【注意】文书类型 ${docTypeLabel}(${docType}) 尚未配置对应状态机事件，请联系后端。支持：${vals}`
          )
          return  // 新方案：没有状态机事件就不提交（避免产生孤儿 temp 附件）
        }

        // ★ extraParams 带附件 id 列表，状态机 Rule.processOaAttachments() 内部转正 + 软删
        const extraParams = {
          validAttachIds,
          deletedAttachIds,
          attachType:   docType,
          attachSource: 'HANDLER'
        }
        if (docType === 'EXTEND_DOC') {
          extraParams.delayWorkdays = dlg.form.delayWorkdays
        }

        // docType 已随 extraParams.attachType 传递，DTO 无此字段不再冗余传
        const stateReq = {
          eventCode, applyNo, orderNo,
          extraParams
        }

        // ====== ③ 执行状态机（内部自动软删孤儿 + 转正 valid temp 附件）======
        this.$modal.loading('正在保存文书...')
        dispatchState(stateReq).then(() => {
          this._finalizeUploadSuccess(dlg, docTypeLabel, { attachIds: validAttachIds })
        }).catch(err => {
          console.error('[submitUploadDoc] 失败:', err)
        }).finally(() => {
          this.$modal.closeLoading()
        })
      })
    },
    _finalizeUploadSuccess(dlg, docTypeLabel, info) {
      const ids = (info && info.attachIds) ? info.attachIds.join(',') : '-'
      const stateTxt = info && info.stateSkipped ? '，未推进状态' : ''
      this.$modal.msgSuccess(`【${docTypeLabel}】保存成功${stateTxt}，附件ID：${ids}`)
      dlg.visible = false
      this.loadDetail()
    },
    // === 状态维护对话框提交 ===
    submitStatusMaintain() {
      this.$refs.statusMaintainForm.validate(valid => {
        if (!valid) return
        const dlg = this.dialogs.statusMaintain
        const form = dlg.form
        const orderRef = dlg.orderRef
        if (!orderRef || !orderRef.orderNo) {
          this.$modal.msgWarning('办理单信息丢失，请重新打开')
          return
        }
        // 文书序号调整：与原序号相同视为未调整（后端同值跳过），只把真实变更传给后端
        const oldSeq = orderRef.orderSeq ? parseInt(orderRef.orderSeq) : null
        const newSeq = form.newOrderSeq ? parseInt(form.newOrderSeq) : null
        const seqChanged = newSeq != null && oldSeq != null && newSeq !== oldSeq
        // 协商撤销已从 proc_order_status 字典删除（NEGO_REVOKE 属 revoke_status 子状态，仅上方下拉硬编码保留），
        // getDictLabel 兜底返回原始码，此处特判保证确认框显示中文
        const statusLabel = form.procStatus === 'NEGO_REVOKE'
          ? '协商撤销'
          : this.getDictLabel(this.dict.type.proc_order_status, form.procStatus)
        const levelLabel = this.getDictLabel(this.dict.type.priority, form.orderLevel)
        // 序号变更时确认框明确提示联动效果（新 BL 单号 + 新文书号），PDF 文件名保留旧号
        const seqConfirmLine = seqChanged
          ? `\n文书序号：${oldSeq} → ${newSeq}（单号联动改为 BL-${this.statusMaintainOrderYear}-${String(newSeq).padStart(4, '0')}，申请书PDF文件名保留旧号）`
          : ''
        this.$modal.confirm(
          `确认对办理单【${orderRef.orderNo}】执行状态维护？\n` +
          `状态：${statusLabel}，OA文书序号：${orderRef.oaDocNo}，预计办结：${form.expectDate || '-'}` +
          seqConfirmLine
        ).then(() => {
          // 序号变更时把旧→新自动拼入变更原因，保证审计流水里新旧号可追溯
          const remarkContent = seqChanged
            ? `${form.reason}；文书序号 ${oldSeq}→${newSeq}`
            : form.reason
          // 调用状态机 MANUAL_ADJUST 事件，传入 applyNo + orderNo + 维护参数
          // 统一命名：targetStatus(办理单目标状态/含 NEGO_REVOKE) / targetDeadlineAt / targetPriority / newOrderSeq
          dispatchState({
            eventCode: 'MANUAL_ADJUST',
            applyNo: this.detail.applyNo,
            orderNo: orderRef.orderNo,
            remarkContent: remarkContent,
            extraParams: {
              targetStatus: form.procStatus,
              targetPriority: form.orderLevel,
              targetDeadlineAt: form.expectDate,
              newOrderSeq: seqChanged ? newSeq : null
            }
          }).then(() => {
            this.$modal.msgSuccess('状态维护成功')
            this.loadDetail()
            dlg.visible = false
          }).catch(() => {
            // 异常已由 request 拦截器统一提示
          })
        }).catch(() => {})
      })
    },
    // === 人工处理 ===
    openManualAdjust() {
      // 已生成办理单时，先弹风险提示，引导用户走状态维护
      if (this.procOrders && this.procOrders.length > 0) {
        this.$modal.confirm(
          `当前申请单已生成 ${this.procOrders.length} 条办理单。\n` +
          `【人工处理】是直接修改申请单最顶层数据的入口，可能导致申请单状态与办理单状态不一致。\n` +
          `【建议】请在上方各办理单卡片点击【状态维护】逐条调整办理单状态，系统会自动聚合回申请单。\n\n` +
          `确认仍要进入【人工处理】对话框吗？`,
          '人工处理使用提示',
          { confirmButtonText: '仍进入', cancelButtonText: '去状态维护', type: 'warning' }
        ).then(() => {
          this._openManualAdjustForm()
        }).catch(() => {
          // 用户选择"去状态维护"：滚动到第一条办理单卡片
          this.$nextTick(() => {
            const firstCard = document.querySelector('.proc-order-card')
            if (firstCard) firstCard.scrollIntoView({ behavior: 'smooth', block: 'start' })
          })
        })
      } else {
        this._openManualAdjustForm()
      }
    },
    _openManualAdjustForm() {
      // 重置表单（targetPriority/targetDeadlineAt 已在模板 v-show=false 隐藏，保留 form 字段结构）
      this.dialogs.manualAdjust.form = {
        targetApplyStatus: '',
        targetPriority: '',
        targetDeadlineAt: '',
        remarkContent: ''
      }
      this.dialogs.manualAdjust.visible = true
    },
    submitManualAdjust() {
      this.$refs.manualAdjustForm.validate(valid => {
        if (!valid) return
        const form = this.dialogs.manualAdjust.form
        // 构造扩展参数，仅传递有值的字段（统一命名：targetStatus）
        const extraParams = {}
        if (form.targetApplyStatus) {
          extraParams.targetStatus = form.targetApplyStatus
        }
        if (form.targetPriority) {
          extraParams.targetPriority = form.targetPriority
        }
        if (form.targetDeadlineAt) {
          extraParams.targetDeadlineAt = form.targetDeadlineAt
        }
        this.$modal.confirm(`确认对【${this.detail.applyNo}】执行人工处理操作？`, '人工处理确认').then(() => {
          dispatchState({
            eventCode: 'MANUAL_ADJUST',
            applyNo: this.detail.applyNo,
            remarkContent: form.remarkContent,
            extraParams: extraParams
          }).then(() => {
            this.$modal.msgSuccess('人工处理成功')
            this.loadDetail()
            this.dialogs.manualAdjust.visible = false
          }).catch(() => {
            // 异常已由 request 拦截器统一提示
          })
        }).catch(() => {})
      })
    },
    handleAddProcOrder() {
      this.$router.push({ path: '/xxgk/procOrder/add', query: { workbenchId: this.detail.id, back: this.$route.fullPath }})
    },
    // 录入中状态：跳转申请编辑页
    handleEditApply() {
      const path = this.detail.applicantType === 'CORP'
        ? '/xxgk/apply/ent/edit'
        : '/xxgk/apply/nature/edit'
      this.$router.push({ path, query: { id: this.detail.id, back: this.$route.fullPath }})
    },
    // === 办理单按钮可点击状态（依据 /doc/输入-操作与状态变更.md 内网状态部分）===
    // 办理单处于处理中（PROCESSING）时可上传OA文书
    canUploadOaDoc(order) {
      return order && order.procStatus === 'PROCESSING'
    },
    // 状态维护（人工干预）：非已答复/已撤销/已办结时可调整优先级/预计办结/状态
    canStatusMaintain(order) {
      return !['ANSWERED', 'REVOKED', 'FINISHED'].includes(order.procStatus)
    },
    // 下载申请书PDF：仅当办理单状态为已分拨（TRANSFERRED）时可下载
    canDownloadApplyPdf(order) {
      return order && order.procStatus === 'TRANSFERRED'
    },
    // 生成申请文书：仅当办理单状态为已分拨（TRANSFERRED）时可生成
    canGenerateApplyDoc(order) {
      return order && order.procStatus === 'TRANSFERRED'
    },
    // 办结办理单：打开办结对话框，选择答复分类（一级+二级联动）+ 邮寄单号（MAIL 方式才显示）
    handleFinish(order) {
      this.finishDialog.orderNo = order.orderNo
      this.finishDialog.orderId = order.id
      this.finishDialog.applyInfoFormat = this.detail.applyInfoFormat || ''
      this.finishForm.answerCategory = order.answerCategory || ''
      this.finishForm.answerSubCategory = order.answerSubCategory || ''
      this.finishForm.mailNo = ''  // 每次打开重置邮寄单号
      this.finishDialog.visible = true
      this.$nextTick(() => {
        this.$refs.finishForm && this.$refs.finishForm.clearValidate()
      })
    },
    // 一级分类变更：清空二级已选值
    handleCategoryChange() {
      this.finishForm.answerSubCategory = ''
    },
    /**
     * 答复子分类 label 翻译：子分类字典值自带父类前缀（如 DISCLOSE_1），
     * 查单一字典 answer_sub_category 即可，无需一级分类参与
     *
     * @param {string} answerSubCategory 子分类 dict_value（如 "DISCLOSE_1"）
     * @returns {string} 子分类 label（如 "予以公开"），找不到时原样返回 value 或 "-"
     */
    getSubCategoryLabel(answerSubCategory) {
      if (!answerSubCategory) return '-'
      const sub = (this.dict.type.answer_sub_category || []).find(d => d.value === answerSubCategory)
      return sub ? sub.label : answerSubCategory
    },
    // 提交办结：调用状态机 FINISH_ARCHIVE 事件
    submitFinish() {
      this.$refs.finishForm.validate(valid => {
        if (!valid) return
        this.finishDialog.submitting = true
        dispatchState({
          eventCode: 'FINISH_ARCHIVE',
          applyNo: this.detail.applyNo,
          extraParams: {
            orderNos: [this.finishDialog.orderNo],
            answerCategory: this.finishForm.answerCategory,
            answerSubCategory: this.finishForm.answerSubCategory,
            // 邮寄单号：仅 MAIL 方式填写，空字符串不传（后端只处理非空值）
            ...(this.finishForm.mailNo ? { mailNo: this.finishForm.mailNo } : {})
          }
        }).then(() => {
          this.$modal.msgSuccess('办结归档成功')
          this.finishDialog.visible = false
          this.loadDetail()
        }).catch(() => {
          // 异常已由 request 拦截器统一提示
        }).finally(() => {
          this.finishDialog.submitting = false
        })
      })
    }
  }
}
</script>

<style scoped lang="scss">
/* 文书类型 radio 网格自适应：每行最多 3 个，空间不够自动折行 */
.doc-type-radio-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 24px;
  width: 100%;
}
.doc-type-radio-grid ::v-deep .el-radio {
  margin-right: 0;
  margin-bottom: 0;
  min-width: 200px;
}

.workbench-detail-page {
  padding: 12px 16px 96px 16px;
  background: #f1f2f2;
  min-height: 100vh;
}

/* ===== 页头面包屑 ===== */
.page-header {
  margin-bottom: 12px;
  padding: 10px 14px;
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  border-bottom: 1px solid #e8e8e8;
  display:none;
}

/* ===== 顶部状态信息卡（对齐设计稿 box_6）===== */
.status-card {
  background: #fff;
  border-radius: 2px;
  border: 1px solid #e8e8e8;
  padding: 14px 20px;
  margin-bottom: 12px;
  box-shadow: 0 1px 4px rgba(7, 79, 160, 0.06);
}
.status-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}
.status-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 20px;
}
.info-item {
  display: flex;
  flex-direction: column;
  line-height: 1.5;
}
.info-label {
  font-size: 12px;
  color: #909399;
  text-align: center;
}
.info-value {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

/* ===== 主内容卡片 ===== */
.content-card {
  background: #fff;
  border-radius: 2px;
  padding: 20px 24px 8px;
  border: 1px solid #e8e8e8;
  box-shadow: 0 1px 4px rgba(7, 79, 160, 0.06);
}

/* ===== 分区块 ===== */
.panel-block {
  margin-bottom: 24px;
}
.panel-title {
  font-size: 15px;
  font-weight: 700;
  color: #1f2d3d;
  padding-left: 10px;
  border-left: 3px solid #026dc6;
  margin-bottom: 14px;
  display: flex;
  align-items: center;
  line-height: 16px;
}
.panel-title i {
  margin-right: 6px;
}
/* 可折叠标题 */
.panel-title-collapsible {
  cursor: pointer;
  user-select: none;
  transition: background 0.2s;
  padding-right: 10px;
}
.panel-title-collapsible:hover {
  background: #f5f7fa;
}
.panel-title-collapsible .collapse-icon {
  margin-left: auto;
  margin-right: 0;
  font-size: 14px;
  color: #909399;
  transition: transform 0.2s;
}

/* ===== 描述列表样式 ===== */
.info-descriptions >>> .el-descriptions__label {
  width: 130px;
  background: #f5f7fa;
  color: #606266;
  font-weight: 500;
}
.info-descriptions >>> .el-descriptions__body .el-descriptions__table .el-descriptions__cell {
  padding: 10px 12px;
}
.long-text {
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-all;
}

/* ===== 文件列表 ===== */
.file-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.file-item {
  display: flex;
  align-items: center;
  padding: 10px 14px;
  background: #fafbfc;
  border: 1px solid #ebeef5;
  border-radius: 2px;
  transition: all 0.2s;
}
.file-item:hover {
  border-color: #c6e2ff;
  background: #f0f7ff;
}
.file-name {
  margin-left: 10px;
  font-size: 13px;
  color: #303133;
  font-weight: 500;
}
.file-size, .file-time, .file-meta {
  margin-left: 20px;
  font-size: 12px;
  color: #909399;
}
.file-ops {
  margin-left: auto;
}
.empty-text {
  padding: 18px;
  text-align: center;
  background: #fafbfc;
  border: 1px dashed #ebeef5;
  border-radius: 2px;
}

/* ===== 办理流程步骤条 + 时间线 ===== */
.progress-steps {
  margin: 20px 0 30px 0;
  padding: 0 10px;
}
.progress-steps >>> .el-step__icon.is-text {
  width: 44px;
  height: 44px;
  font-size: 18px;
  border-width: 2px;
}
/* 抽屉内时间轴：去掉页面上紧跟 el-steps 的边框和间距 */
.timeline-drawer ::v-deep .el-drawer__body { padding: 20px; overflow-y: auto; }
.timeline-drawer .detail-timeline {
  margin-top: 0;
  padding-left: 12px;
  border-top: none;
  padding-top: 0;
}
/* 业务操作日志分组 */
.biz-log-section { margin-bottom: 20px; }
.biz-log-section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  padding-bottom: 8px;
  border-bottom: 2px solid #409EFF;
  margin-bottom: 12px;
}
.biz-log-timeline { padding-left: 12px; }
.biz-log-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}
.biz-log-user {
  font-size: 12px;
  color: #909399;
}
.biz-log-remark {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  word-break: break-all;
}
/* 办理单日志折叠面板 */
.biz-order-collapse { border: none; }
.biz-order-collapse ::v-deep .el-collapse-item__header {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
}
.biz-order-collapse ::v-deep .el-collapse-item__wrap { border-bottom: none; }
.biz-order-collapse ::v-deep .el-collapse-item__content { padding: 12px 0; }
.detail-timeline {
  margin-top: 20px;
  padding-left: 12px;
  border-top: 1px dashed #ebeef5;
  padding-top: 20px;
}
.timeline-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f2d3d;
}
.timeline-desc {
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
  margin-top: 4px;
}
.timeline-actor {
  font-size: 12px;
  color: #909399;
  margin-top: 6px;
}

/* ===== 办理单卡片（核心管理内容，对齐设计稿 box_9 / box_10）===== */
/* el-collapse 容器：去除默认边框，与 panel-block 风格对齐 */
.proc-order-collapse ::v-deep .el-collapse-item__header {
  height: 48px;
  line-height: 48px;
  padding: 0 16px;
  background: linear-gradient(90deg, #f5f9ff 0%, #ffffff 60%);
  border: 1px solid #e8e8e8;
  border-bottom: none;
  border-radius: 2px 2px 0 0;
  font-weight: 600;
  color: #1f2d3d;
  /* 方案B：强制标题行不折行，所有子元素在一行内 */
  display: flex;
  align-items: center;
  flex-wrap: nowrap;
  overflow: hidden;
  white-space: nowrap;
}
.proc-order-collapse ::v-deep .el-collapse-item__header > * {
  /* 所有直接子元素（dict-tag、el-tag、span）不压缩、不折行 */
  flex-shrink: 0;
  white-space: nowrap;
}
.proc-order-collapse ::v-deep .el-collapse-item__header:hover {
  background: linear-gradient(90deg, #ecf5ff 0%, #ffffff 60%);
}
.proc-order-collapse ::v-deep .el-collapse-item__wrap {
  border: 1px solid #e8e8e8;
  border-top: none;
  border-radius: 0 0 2px 2px;
  background: #fff;
}
.proc-order-collapse ::v-deep .el-collapse-item__content {
  padding: 0;
}
.proc-order-collapse ::v-deep .el-collapse-item__arrow {
  color: #026dc6;
  font-size: 16px;
}
/* 折叠头部摘要信息 */
.collapse-order-no {
  margin-left: 12px;
  font-size: 14px;
  font-weight: 600;
  color: #026dc6;
  white-space: nowrap;
}
.collapse-order-dept {
  margin-left: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #026dc6;
  white-space: nowrap;
}
/* 单办理单：隐藏折叠箭头，头部不可点击折叠 */
.single-proc-order ::v-deep .el-collapse-item__header {
  cursor: default;
  background: linear-gradient(90deg, #f5f9ff 0%, #ffffff 60%);
}
.single-proc-order ::v-deep .el-collapse-item__header .el-collapse-item__arrow {
  display: none;
}
.single-proc-order ::v-deep .el-collapse-item__wrap {
  border-radius: 0 0 2px 2px;
}

.proc-order-card {
  border: 1px solid #e8e8e8;
  border-radius: 2px;
  background: #fff;
  overflow: hidden;
  margin-bottom: 16px;
  transition: all 0.25s;
  box-shadow: 0 1px 3px rgba(7, 79, 160, 0.05);
}
.proc-order-card:hover {
  box-shadow: 0 3px 10px rgba(7, 79, 160, 0.12);
  border-color: #026dc6;
}
.proc-order-header {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 20px;
  padding: 14px 20px;
  background: linear-gradient(90deg, #f5f9ff 0%, #ffffff 60%);
  border-bottom: 1px solid #ebeef5;
}
.proc-info-item {
  display: flex;
  flex-direction: column;
  line-height: 1.5;
}
.proc-info-label {
  font-size: 12px;
  color: #909399;
  text-align: center;
}
.proc-info-value {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}
/* 办结按钮区：靠右对齐 */
.proc-order-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
}
.proc-order-body {
  padding: 16px 20px 20px;
}
.sub-section-title {
  font-size: 14px;
  font-weight: 600;
  color: #1f2d3d;
  margin-bottom: 10px;
  padding-left: 8px;
  border-left: 2px solid #026dc6;
  line-height: 14px;
}
.sub-section-title i {
  margin-right: 6px;
}
.proc-order-actions {
  border-top: 1px dashed #ebeef5;
  display: flex;
  justify-content: flex-end;
}

/* ===== 方案B新增：状态摘要tag + 办理详情样式 ===== */
/* 折叠标题里的状态摘要tag（延期/征询/补正/答复）— header 已 flex nowrap，这里只需不压缩 + 子元素不换行 */
.collapse-status-tag {
  margin-left: 6px;
  flex-shrink: 0;
  white-space: nowrap;
  display: inline-flex;
  align-items: center;
}
.collapse-status-tag i {
  margin-right: 2px;
}
/* 关键：已答复 tag 内部嵌的 <dict-tag> 渲染成 inline-block el-tag，强制不换行 + 垂直居中 */
.collapse-status-tag ::v-deep .el-tag {
  display: inline-flex;
  align-items: center;
  vertical-align: middle;
  white-space: nowrap;
  margin: 0;
  height: auto;
  padding: 0 4px;
  font-size: 12px;
}
/* 相关文书计数 */
.sub-section-count {
  color: #909399;
  font-size: 13px;
  font-weight: normal;
}
/* 办理详情块容器 */
.proc-order-detail-block {
  padding-top: 4px;
}
.proc-order-detail-block .proc-detail-descriptions {
  margin-top: 8px;
}
/* 办理详情 el-descriptions 内标签稍调间距 */
.proc-detail-descriptions ::v-deep .el-descriptions__label {
  width: 120px;
  min-width: 120px;
  font-weight: 600;
  color: #606266;
}

/* ===== 底部操作栏 ===== */
.footer-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 100;
  background: #fff;
  border-top: 1px solid #ebeef5;
  padding: 12px 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.06);
}

/* 通用危险文本色 */
.text-danger {
  color: #ff0000;
  font-weight: 700;
}

/* ===== 对话框通用样式 ===== */
.dialog-header-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  border-radius: 2px;
  margin-bottom: 16px;
}
.dialog-header-info .info-row {
  display: flex;
  align-items: center;
}
.dialog-header-info .info-label {
  color: #909399;
  font-size: 13px;
  margin-right: 8px;
}
.dialog-header-info .info-value {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}
.apply-no-text {
  color: #026dc6;
  letter-spacing: 0.3px;
}
.sub-title {
  font-size: 13px;
  color: #606266;
  font-weight: 600;
  margin: 14px 0 10px;
  padding-left: 8px;
  border-left: 3px solid #026dc6;
  line-height: 14px;
}
.doc-no-banner {
  padding: 10px 16px;
  background: linear-gradient(90deg, #eaf3ff 0%, #f4faff 100%);
  border: 1px solid #c6e2ff;
  border-radius: 2px;
  margin-bottom: 14px;
  font-size: 14px;
  color: #1d66a6;
  font-weight: 600;
}

/* ===== 形式审查对话框 ===== */
.formal-review-dialog >>> .el-dialog__header {
  background: linear-gradient(90deg, #026dc6, #1e88e5);
  padding: 14px 20px;
}
.formal-review-dialog >>> .el-dialog__title {
  color: #fff;
  font-weight: 600;
}
.formal-review-dialog >>> .el-dialog__headerbtn .el-dialog__close {
  color: #fff;
}
.review-form {
  padding: 0 8px;
}

/* ===== 上传文书对话框 ===== */
.upload-doc-dialog >>> .el-dialog__header {
  background: linear-gradient(90deg, #67c23a, #85ce61);
  padding: 14px 20px;
}
.upload-doc-dialog >>> .el-dialog__title {
  color: #fff;
  font-weight: 600;
}
.upload-doc-dialog >>> .el-dialog__headerbtn .el-dialog__close {
  color: #fff;
}
.uploaded-list {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.uploaded-item {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  background: #fafbfc;
  border: 1px solid #ebeef5;
  border-radius: 2px;
  gap: 10px;
}
.uploaded-item .fname {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
}
.uploaded-item .fsize {
  font-size: 12px;
  color: #909399;
  margin-left: 8px;
}

/* ===== 转办OA对话框 ===== */
.oa-transfer-dialog >>> .el-dialog__header {
  background: linear-gradient(90deg, #8e44ad, #9b59b6);
  padding: 14px 20px;
}
.oa-transfer-dialog >>> .el-dialog__title {
  color: #fff;
  font-weight: 600;
}
.oa-transfer-dialog >>> .el-dialog__headerbtn .el-dialog__close {
  color: #fff;
}

/* ===== 状态维护对话框 ===== */
.status-maintain-dialog >>> .el-dialog__header {
  background: linear-gradient(90deg, #e6a23c, #f1b456);
  padding: 14px 20px;
}
.status-maintain-dialog >>> .el-dialog__title {
  color: #fff;
  font-weight: 600;
}
.status-maintain-dialog >>> .el-dialog__headerbtn .el-dialog__close {
  color: #fff;
}

.dialog-footer {
  padding-top: 8px;
}

@media print {
  .footer-bar { display: none !important; }
  .workbench-detail-page { background: #fff; padding: 0; }
}
</style>
