<!--
  ============================================================================
  XxgkFileUpload —— 内网统一文件上传组件
  ============================================================================
  封装 el-upload + 自定义文件列表 + 预览弹窗，走后端 /xxgk/upload 接口。

  本组件与外网 Samr_outer/XxgkFileUpload 逻辑高度相似，但有两处关键差异：
    ① 默认 fileType 扩展了 WPS 格式（wps/et/dps）和更多图片格式（gif/webp/svg）
       —— 后端 XXGK_ALLOWED_EXTENSION 实际允许 20+ 种，内网默认 15 种更接近后端白名单
    ② uploadData 用"逐个 if 非空才追加"的防御式写法，外网是硬编码传全部字段
       —— 更安全，不会把空串传给后端
    ③ 多了 fileTypeDisplay computed：把扩展名归类为"文档/表格/PDF/图片"友好显示

  两种工作模式（tempMode prop 控制）：
    ① tempMode=true  —— 暂存模式（OA 文书上传场景用）
                         走 /xxgk/upload/temp，后端 insertTemp() 直接写 XXGK_ATTACH
                         （APPLY_NO=null, DELETE_FLG=0），返回真实 attachId。
                         前端点确定后由状态机 Rule.processOaAttachments() 转正。
    ② tempMode=false —— 标准模式
                         走 /xxgk/upload，带 applyNo/orderNo 业务参数，
                         后端自动写 XXGK_ATTACH 表，返回真实 attachId。

  存储分叉由后端 xxgk.storage.enabled 配置决定：
    false → 本地磁盘（application.yml profile 目录）
    true  → DCS 分布式存储
  ============================================================================
-->
<template>
  <div class="xxgk-upload-file">
    <!-- el-upload 配置（注释说明见外网组件，结构完全一致） -->
    <el-upload
      multiple
      :action="uploadFileUrl"
      :data="uploadData"
      :before-upload="handleBeforeUpload"
      :file-list="fileList"
      :limit="limit"
      :accept="acceptAttr"
      :show-file-list="showFileList"
      :on-error="handleUploadError"
      :on-exceed="handleExceed"
      :on-success="handleUploadSuccess"
      :on-remove="handleRemove"
      :headers="headers"
      :disabled="disabled"
      class="upload-file-uploader"
      ref="fileUpload"
    >
      <!-- 选取文件按钮 -->
      <el-button size="mini" type="primary" :disabled="disabled">选取文件</el-button>
      <!--
        底部提示条 —— ⭐ 内网比外网多了 fileTypeDisplay computed
        外网直接用 fileType.join("/") 显示原始扩展名（如 docx/jpg/png）
        内网用 fileTypeDisplay 归类显示（如 文档/表格/PDF/图片）
      -->
      <div class="el-upload__tip" slot="tip" v-if="showTip">
        请上传
        <template v-if="fileSize"> 大小不超过 <b style="color: #f56c6c">{{ fileSize }}MB</b> </template>
        <template v-if="fileType"> 格式为 <b style="color: #f56c6c">{{ fileTypeDisplay }}</b> </template>
        的文件
      </div>

      <!-- ★ F-05-013：控件的红色业务提示（如营业执照：PDF 不做水印，建议传 JPG/PNG） -->
      <div slot="tip" v-if="tipText"
           style="display:block; color: #f56c6c; line-height: 1.6; margin-top: 4px;">
        {{ tipText }}
      </div>
    </el-upload>

    <!-- 自定义文件列表（与外网一致） -->
    <transition-group class="upload-file-list el-upload-list el-upload-list--text" name="el-fade-in-linear" tag="ul">
      <li :key="file.uid" class="el-upload-list__item ele-upload-list__item-content" v-for="(file, index) in fileList">
        <el-link :underline="false" @click="handlePreview(file)" target="_blank">
          <span class="el-icon-document"> {{ file.name }} </span>
        </el-link>
        <div class="ele-upload-list__item-content-action">
          <el-link :underline="false" @click="handleDelete(file, index)" type="danger" v-if="!disabled">删除</el-link>
        </div>
      </li>
    </transition-group>

    <!-- 文件预览弹窗（本次分析跳过） -->
    <file-preview
      :visible.sync="previewDialog.visible"
      :file-id="previewDialog.fileId"
      :file-name="previewDialog.fileName"
      :file-type="previewDialog.fileType"
    />
  </div>
</template>

<script>
import { getToken } from "@/utils/auth";
import FilePreview from "@/components/FilePreview";
import request from "@/utils/request";

export default {
  name: "XxgkFileUpload",
  components: { FilePreview },

  // ============================================================================
  // props —— 与外网组件基本一致，两个差异点已标注
  // ============================================================================
  props: {
    // v-model 支持对象数组（推荐）或逗号分隔字符串（兼容）
    value: [String, Array],

    // ====== 业务关联参数 ======
    applyNo:      { type: String, default: "" },
    orderNo:      { type: String, default: "" },
    bizOperId:    { type: [Number, String], default: null },

    // ====== 附件元信息 ======
    attachType:   { type: String, default: "APPLY_MAT" },
    attachSource: { type: String, default: "APPLICANT" },

    // ====== 上传限制 ======
    limit:    { type: Number, default: 5 },
    fileSize: { type: Number, default: 10 },
    // ⭐ 内网默认 15 种：扩展了 WPS(wps/et/dps) + 更多图片(gif/bmp/webp/svg)
    //    比外网更宽松，更接近后端 XXGK_ALLOWED_EXTENSION（20+ 种）
    //    外网只有 6 种，是两个组件行为漂移的体现
    fileType: {
      type: Array,
      default: () => ["doc", "docx", "wps", "xls", "xlsx", "et", "ppt", "pptx", "dps", "pdf", "jpg", "jpeg", "png"]
    },

    isShowTip:    { type: Boolean, default: true },
    // ★ F-05-013：控件下方红色提示文案（空则不显示），用于营业执照"PDF 不做水印"的说明
    tipText:      { type: String, default: "" },
    disabled:     { type: Boolean, default: false },
    showFileList: { type: Boolean, default: false },  // 建议始终 false
    tempMode:     { type: Boolean, default: false }   // ⭐ 暂存模式（两阶段上传第一步）
  },

  // ============================================================================
  // data —— 与外网一致
  // ============================================================================
  data() {
    return {
      number: 0,              // 期望上传文件总数（用于判断批量上传是否全部完成）
      uploadList: [],         // 本次成功的临时列表
      previewDialog: { visible: false, fileId: null, fileName: "", fileType: "" },
      isEmitting: false,      // 防循环标记
      // ⭐ 软删除追踪：已持久化但被用户删除的 attachId
      // 父组件提交时调用 getRemovedAttachIds() 汇总传给后端
      removedAttachIds: [],
      // ⚠️ 已迁移到 computed.uploadFileUrl，用 this.tempMode 读取 prop 更稳定
      headers: { Authorization: "Bearer " + getToken() },
      fileList: []
    };
  },

  // ============================================================================
  // computed —— 内网与外网的两处关键差异都在这里
  // ============================================================================
  computed: {

    /**
     * ★ 上传 URL：tempMode=true → /xxgk/upload/temp（后端 uploadTemp 方法）
     *             tempMode=false → /xxgk/upload（后端 uploadFile 方法）
     * 用 this.tempMode 直接读取 prop，比 data() 里的 this.$options.propsData 稳定得多
     * （propsData 是构造函数快照，实例化后不一定反映真实 prop 值，导致永远走 uploadFile）
     */
    /**
     * ★ F-05-013：证件类附件的可选扩展名（按 attachType 收敛）
     *   身份证 ID_CARD      → 仅 jpg/jpeg/png（图片才能加注水印）
     *   营业执照 ENT_LICENSE → jpg/jpeg/png/pdf（PDF 不加水印，页面以红色提示引导）
     *   其它类型            → 沿用页面传入的 fileType
     */
    acceptExtList() {
      const type = (this.attachType || "").trim().toUpperCase();
      if (type === "ID_CARD") {
        return ["jpg", "jpeg", "png"];
      }
      if (type === "ENT_LICENSE") {
        return ["jpg", "jpeg", "png", "pdf"];
      }
      return this.fileType || [];
    },

    /** el-upload 的 accept 属性值，形如 ".jpg,.jpeg,.png" */
    acceptAttr() {
      return this.acceptExtList.map(ext => "." + ext).join(",");
    },

    uploadFileUrl() {
      return process.env.VUE_APP_BASE_API
        + (this.tempMode ? "/xxgk/upload/temp" : "/xxgk/upload");
    },

    /**
     * ⭐ 差异点①：防御式写法 —— 逐个 if 非空才追加
     * 外网是硬编码全部传（即使空串），内网更安全
     *
     * 防御原因：FormData 会把 null/undefined 序列化为字符串 "null"/"undefined"
     *   - bizOperId 数值型(Long)：传 "null" 会导致 Spring 类型转换异常
     *   - applyNo/orderNo 字符串型：传空串虽然后端 StringUtils.isEmpty 能兜住，
     *     但会增加日志噪音（无意义的空字段）
     *   - attachType/attachSource：虽然后端有默认值回退，但前端不传更干净
     */
    uploadData() {
      const data = {};
      // ★ tempMode=true 也传 attachType/attachSource（这两个不依赖业务关联）
      if (this.attachType)    data.attachType    = this.attachType;
      if (this.attachSource)  data.attachSource  = this.attachSource;
      if (!this.tempMode) {
        // 业务关联字段只在非 temp 模式传
        if (this.applyNo)       data.applyNo       = this.applyNo;
        if (this.orderNo)       data.orderNo       = this.orderNo;
        if (this.bizOperId !== null && this.bizOperId !== undefined && this.bizOperId !== '') {
          data.bizOperId = this.bizOperId;
        }
      }
      return data;
    },

    showTip() {
      return this.isShowTip && (this.fileType || this.fileSize);
    },

    /**
     * ⭐ 差异点②：把扩展名数组聚合为友好分类名
     * 用于底部提示和报错，提升用户体验
     *
     * 例：['doc','docx','wps','pdf','jpg','png'] → "文档、PDF、图片"
     *     ['doc','docx','wps','xls','xlsx','et','pdf'] → "文档、表格、PDF"
     *
     * 校验逻辑仍用原始扩展名数组 fileType（在 handleBeforeUpload 里），
     * 这里只管展示
     */
    fileTypeDisplay() {
      if (!this.fileType || this.fileType.length === 0) return '';
      const exts = new Set(this.fileType.map(e => e.toLowerCase()));
      // 预设的分组 —— 可按需扩展
      const groups = [
        { label: '文档', keys: ['doc', 'docx', 'wps'] },
        { label: '表格', keys: ['xls', 'xlsx', 'et'] },
        { label: '演示', keys: ['ppt', 'pptx', 'dps'] },
        { label: 'PDF', keys: ['pdf'] },
        { label: '图片', keys: ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp', 'svg'] }
      ];
      // 命中的分组 label 用顿号拼接
      const hit = groups.filter(g => g.keys.some(k => exts.has(k))).map(g => g.label);
      if (hit.length > 0) return hit.join('、');
      // 不在预设组里的扩展名（如 txt/html），直接 join 原始扩展名
      return [...exts].join('/');
    }
  },

  // ============================================================================
  // watch —— 与外网一致，把外部 value 映射为内部 fileList
  // ============================================================================
  watch: {
    value: {
      handler(val) {
        if (this.isEmitting) { this.isEmitting = false; return; }
        if (val) {
          let temp = 1;
          const list = Array.isArray(val) ? val : this.value.split(",");
          this.fileList = list.filter(item => item).map(item => {
            if (typeof item === "string") {
              item = { name: item, uid: new Date().getTime() + temp++ };
            } else {
              item.uid = item.uid || new Date().getTime() + temp++;
            }
            return item;
          });
        } else {
          this.fileList = [];
        }
      },
      deep: true,
      immediate: true
    }
  },

  // ============================================================================
  // methods —— 上传核心逻辑（与外网结构一致，差异点在注释中说明）
  // ============================================================================
  methods: {

    // ---------- ① 上传前校验 ----------
    /**
     * 上传前拦截：文件类型白名单 + 单文件大小上限
     * 与外网差异：错误提示文案更友好，用 fileTypeDisplay 归类显示
     */
    handleBeforeUpload(file) {
      // ★ F-05-013：证件类按类型 + 10MB 边界统一拦截（文案与后端完全一致），通过后跳过通用校验
      let certChecked = false;
      const certType = (this.attachType || "").trim().toUpperCase();
      if (certType === "ID_CARD" || certType === "ENT_LICENSE") {
        const certMsg = certType === "ID_CARD"
          ? "身份证仅支持 JPG/PNG 格式图片，单文件不超过 10MB"
          : "营业执照仅支持 JPG/PNG/PDF，单文件不超过 10MB、PDF 不超过 10 页";
        const extList = certType === "ID_CARD"
          ? ["jpg", "jpeg", "png"]
          : ["jpg", "jpeg", "png", "pdf"];
        const certExt = file.name.split(".").pop().toLowerCase();
        // 边界统一：>10MB 才算超限（恰好 10MB 放行，与后端一致）
        if (extList.indexOf(certExt) < 0 || file.size > 10 * 1024 * 1024) {
          this.$modal.msgError(certMsg);
          return false;
        }
        certChecked = true;
      }
      if (!certChecked && this.fileType && this.fileType.length > 0) {
        const fileName = file.name.split(".");
        const fileExt = fileName[fileName.length - 1].toLowerCase();
        const isTypeOk = this.fileType.indexOf(fileExt) >= 0;
        if (!isTypeOk) {
          // ⭐ 内网：用 fileTypeDisplay 归类提示（如"文档/PDF/图片"），外网是原始扩展名
          this.$modal.msgError(`文件格式不正确，请上传 ${this.fileTypeDisplay} 格式的文件！`);
          return false;
        }
      }
      if (!certChecked && this.fileSize) {
        const isLt = file.size / 1024 / 1024 <= this.fileSize;
        if (!isLt) {
          this.$modal.msgError(`文件大小不能超过 ${this.fileSize}MB，请重新上传`);
          return false;
        }
      }
      this.$modal.loading("正在上传文件，请稍候...");
      this.number++;
      return true;
    },

    // ---------- ② 超出数量限制 ----------
    handleExceed() {
      this.$modal.msgError(`上传文件数量不能超过 ${this.limit} 个!`);
    },

    // ---------- ③ 上传失败（HTTP 层）----------
    // ⚠️ 与外网同问题：缺失 this.number-- 可能导致并发全部失败时组件卡死
    handleUploadError() {
      this.$modal.msgError("上传文件失败，请重试");
      this.$modal.closeLoading();
    },

    // ---------- ④ 上传成功回调（每个文件完成后触发）----------
    handleUploadSuccess(res, file) {
      if (res.code === 200) {
        const attachObj = {
          uid: file.uid,
          attachId: res.attachId,
          objectId: res.objectId,
          objectKey: res.objectKey,
          bucketId: res.bucketId,
          name: res.originalFilename,
          fileName: res.originalFilename,
          fileSize: res.fileSize,
          fileType: res.fileType,
          url: res.url,
          previewUrl: res.url
        };
        this.uploadList.push(attachObj);
        this.uploadedSuccessfully();
      } else {
        this.number--;                              // 计数器回退
        this.$modal.closeLoading();
        this.$modal.msgError(res.msg);
        this.$refs.fileUpload.handleRemove(file);   // 从 el-upload 内部移除
        this.uploadedSuccessfully();
      }
    },

    // ---------- ⑤ 批量上传收尾 ----------
    /**
     * number 与 uploadList.length 相等 → 全部文件处理完
     *（成功进 uploadList、失败走 number--）
     */
    uploadedSuccessfully() {
      if (this.number > 0 && this.uploadList.length === this.number) {
        this.fileList = this.fileList.concat(this.uploadList);
        this.uploadList = [];
        this.number = 0;
        this.isEmitting = true;
        this.$emit("input", this.fileList);
        this.$modal.closeLoading();
      }
    },

    // ---------- ⑥ 删除按钮 ----------
    handleDelete(file, index) {
      this._recordRemovedAttachId(file);
      this.fileList.splice(index, 1);
      this.isEmitting = true;
      this.$emit("input", this.fileList);
    },

    // ---------- ⑦ el-upload 原生删除回调 ----------
    // ⚠️ 关键：不能用 el-upload 传的 fileList 覆盖组件 this.fileList
    handleRemove(file, fileList) {
      if (file && file.uid) {
        const index = this.fileList.findIndex(f => f.uid === file.uid);
        if (index > -1) {
          this._recordRemovedAttachId(this.fileList[index]);
          this.fileList.splice(index, 1);
        }
      }
      this.isEmitting = true;
      this.$emit("input", this.fileList);
    },

    // ---------- ⑧ 软删除追踪 ----------
    /**
     * 只记录已持久化（有 attachId）的文件
     * tempMode 上传的文件现在也有真实 attachId（后端 insertTemp() 写 XXGK_ATTACH），
     * 删除时会进此列表，父组件提交后统一软删
     */
    _recordRemovedAttachId(file) {
      if (file && file.attachId) {
        if (this.removedAttachIds.indexOf(file.attachId) === -1) {
          this.removedAttachIds.push(file.attachId);
        }
      }
    },

    clearRemoved() { this.removedAttachIds = []; },
    getRemovedAttachIds() { return [...this.removedAttachIds]; },

    // ---------- ⑨ 工具方法 ----------
    /** 从文件名取扩展名（小写，不含点） */
    _getFileExt(file) {
      const name = ((file && (file.name || file.fileName)) || "").toLowerCase();
      const m = name.match(/\.([a-z0-9]+)$/);
      return m ? m[1] : "";
    },

    // ---------- ⑩ 预览相关（本次跳过）----------
    async handlePreview(file) { /* 预览相关逻辑，本次分析跳过 */ },

    // ---------- ⑪ 批量获取 attachId ----------
    getAttachIds() {
      return this.fileList.filter(f => f.attachId).map(f => f.attachId);
    }
  }
};
</script>

<style scoped lang="scss">
.upload-file-uploader {
  margin-bottom: 5px;
}
.upload-file-list .el-upload-list__item {
  border: 1px solid #e4e7ed;
  line-height: 2;
  margin-bottom: 10px;
  position: relative;
}
.upload-file-list .ele-upload-list__item-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: inherit;
}
.ele-upload-list__item-content-action .el-link {
  margin-right: 10px;
}
</style>
