<!--
  ============================================================================
  XxgkFileUpload —— 外网统一文件上传组件
  ============================================================================
  封装 el-upload + 自定义文件列表 + 预览弹窗，走后端 /xxgk/upload 接口。

  两种工作模式（tempMode prop 控制）：
    ① tempMode=true  —— 暂存模式
                         走 /xxgk/upload/temp，后端 insertTemp() 直接写 XXGK_ATTACH
                         （APPLY_NO=null, DELETE_FLG=0），返回真实 attachId。
                         用在"新建申请时 applyNo 还没生成"的场景。
                         父组件提交后由业务逻辑转正（update APPLY_NO）。

    ② tempMode=false —— 标准模式
                         走 /xxgk/upload，带 applyNo/orderNo 业务参数，
                         后端自动写 XXGK_ATTACH 表，返回真实 attachId。

  存储分叉由后端 xxgk.storage.enabled 配置决定：
    false → 本地磁盘（application.yml profile 目录）
    true  → DCS 分布式存储

  预览相关代码已标记跳过（本次仅处理上传链路）。
  ============================================================================
-->
<template>
  <div class="xxgk-upload-file">
    <!--
      el-upload 核心配置：
        action          : 上传地址（data 里根据 tempMode 自动切 /xxgk/upload 或 /xxgk/upload/temp）
        data            : 上传时附带的业务参数（applyNo/orderNo/attachType 等）
        before-upload   : 上传前拦截（组件内实现类型+大小校验）
        file-list       : 组件自己维护的文件列表（不用 el-upload 自带的）
        show-file-list  : false  → 隐藏 el-upload 默认列表，用下方 transition-group 自定义列表
        headers         : 手动带 Token（el-upload 原生 action 方式不会自动注入 axios 请求头）
        disabled        : 上传按钮 + 删除按钮 + el-upload 整体禁用（文件名预览链接不受此控制）
    -->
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
      <!-- 选取文件按钮（disabled 时变灰不可点） -->
      <el-button size="mini" type="primary"  plain :disabled="disabled">选取文件</el-button>

      <!-- 底部提示条："请上传大小不超过 XMB 格式为 doc/pdf/jpg 的文件" -->
      <div class="el-upload__tip" slot="tip" v-if="showTip" style="display:inline-block; padding-left: 2em;">
        请上传
        <template v-if="fileSize"> 大小不超过 <b style="color: #f56c6c">{{ fileSize }}MB</b> </template>
        <template v-if="fileType"> 格式为 <b style="color: #f56c6c">{{ fileType.join("/") }}</b> </template>
        的文件
      </div>

      <!-- ★ F-05-013：控件的红色业务提示（如营业执照：PDF 不做水印，建议传 JPG/PNG） -->
      <div slot="tip" v-if="tipText"
           style="display:block; color: #f56c6c; line-height: 1.6; margin-top: 4px;">
        {{ tipText }}
      </div>
    </el-upload>

    <!--
      自定义文件列表（取代 el-upload 默认的 .el-upload-list）：
        使用 transition-group 做进入/离开动画
        每项左侧是文件名（可点击预览，不受 :disabled 控制）
        每项右侧是删除链接（disabled 时隐藏）
    -->
    <transition-group class="upload-file-list el-upload-list el-upload-list--text" name="el-fade-in-linear" tag="ul">
      <li :key="file.uid" class="el-upload-list__item ele-upload-list__item-content" v-for="(file, index) in fileList">
        <!-- 文件名链接：点击触发 handlePreview（预览相关，本次跳过） -->
        <el-link :underline="false" @click="handlePreview(file)" target="_blank">
          <span class="el-icon-document"> {{ file.name }} </span>
        </el-link>
        <!-- 删除链接：disabled 时隐藏 -->
        <div class="ele-upload-list__item-content-action">
          <el-link :underline="false" @click="handleDelete(file, index)" type="danger" plain size="mini" v-if="!disabled">删除</el-link>
        </div>
      </li>
    </transition-group>

    <!-- 文件预览弹窗组件（本次分析跳过预览相关） -->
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
  // props —— 组件对外暴露的配置项
  // ============================================================================
  props: {
    // v-model 双向绑定值
    //   支持两种格式：
    //     对象数组（推荐）——保留完整元数据（attachId/objectKey/fileSize 等），供业务页面灵活使用
    //     逗号分隔字符串（兼容简单场景）——只有 attachId
    value: [String, Array],

    // ====== 业务关联参数 ======
    // 上传时通过 FormData 传给后端，后端 saveAttachIfNeed() 据此决定是否写 XXGK_ATTACH 表
    // tempMode=true 时这些参数不会附加（因为暂存模式就是"不带业务关联"的）
    applyNo: { type: String, default: "" },
    orderNo: { type: String, default: "" },
    bizOperId: { type: [Number, String], default: null },

    // ====== 附件元信息 ======
    // 后端 XXGK_ATTACH.attach_type / attach_source 字段的字典值
    attachType:   { type: String, default: "APPLY_MAT" },    // 默认"申请材料"
    attachSource: { type: String, default: "APPLICANT" },   // 默认"申请人"

    // ====== 上传限制 ======
    limit:    { type: Number, default: 5 },                                          // 数量上限
    fileSize: { type: Number, default: 10 },                                         // 单文件 MB
    // ⚠️ 外网默认只有 6 种，缺 WPS(wps/et/dps) 和 gif/webp/svg
    //    后端 XXGK_ALLOWED_EXTENSION 实际允许 20+ 种，前端白名单更严格
    fileType: { type: Array, default: () => ["doc", "docx", "pdf", "jpg", "jpeg", "png"] },

    // ★ F-05-013：控件下方红色提示文案（空则不显示），用于营业执照"PDF 不做水印"的说明
    tipText: { type: String, default: "" },

    // ====== UI 控制 ======
    isShowTip:    { type: Boolean, default: true },  // 是否显示底部提示条
    disabled:     { type: Boolean, default: false }, // 整体禁用（上传按钮、删除按钮响应；文件名预览链接不响应）

    // ====== 以下两个 prop 与上传链路强相关 ======
    // ⚠️ showFileList —— 建议始终保持 false
    //    设为 true 会显示 el-upload 自带的文件列表，与组件自定义的 transition-group 重叠
    showFileList: { type: Boolean, default: false },

    // ⭐ tempMode —— 暂存模式开关（两阶段上传第一步）
    //   true  → 上传到 /xxgk/upload/temp，后端 insertTemp() 写 XXGK_ATTACH（APPLY_NO=null），返回真实 attachId
    //            用在新建申请场景：用户选文件时 applyNo 还没生成
    //            提交申请时由父组件把所有返回的文件元数据打包传给后端统一落库
    //   false → 上传到 /xxgk/upload，带 applyNo/orderNo 业务参数，后端自动写表
    tempMode: { type: Boolean, default: false }
  },

  // ============================================================================
  // data —— 组件内部状态
  // ============================================================================
  data() {
    return {
      number: 0,              // 本次会话期望上传的文件总数（用于判断"批量上传是否全部完成"）
      uploadList: [],         // 本次会话上传成功的文件临时列表（el-upload 是并发上传，每个成功都 push）
      previewDialog: {        // 预览弹窗状态（本次跳过）
        visible: false, fileId: null, fileName: "", fileType: ""
      },
      // 防循环标记：组件内部 emit('input') 后 watch(value) 不应再重建 fileList
      // 场景：组件 emit → 父组件更新 value → watch 触发 → 重新 map 构造新对象 → 字段丢失/引用错乱
      isEmitting: false,
      // ⭐ 软删除追踪：记录本次会话中被用户删除的、已持久化的 attachId
      // 父组件在提交表单时调用 getRemovedAttachIds() 汇总，传给后端做软删除（DELETED_FLG=1）
      // tempMode 上传的文件已有真实 attachId，删除时会进此列表，父组件提交后统一软删
      removedAttachIds: [],
      // ⚠️ 已迁移到 computed.uploadFileUrl，用 this.tempMode 读取 prop 更稳定
      //    this.$options.propsData 在 Vue 2 里是构造快照，不能可靠判断当前 prop 值
      headers: {
        Authorization: "Bearer " + getToken()
      },
      fileList: []            // 当前组件展示的完整文件列表（含历史 + 本次新上传）
    };
  },

  // ============================================================================
  // computed —— 派生状态
  // ============================================================================
  computed: {

    /**
     * ★ 上传 URL：tempMode=true → /xxgk/upload/temp（后端 uploadTemp 方法）
     *             tempMode=false → /xxgk/upload（后端 uploadFile 方法）
     * 用 this.tempMode 直接读 prop，比 data() 里的 this.$options.propsData 稳定得多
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
     * 上传时附带的业务参数（通过 el-upload :data 传递）
     *
     * tempMode=true 时也传 attachType/attachSource（这两个不依赖业务关联），只跳过 applyNo/orderNo/bizOperId
     * tempMode=false 时把 applyNo/orderNo/attachType/attachSource/bizOperId 都带上
     *
     * ⚠️ 外网与内网实现差异：
     *   外网（本文件）：硬编码传全部字段 —— 即使 this.applyNo="" 也会传给后端
     *   内网：逐个 if (xxx) data.xxx = xxx 非空才追加 —— 更安全
     *   后端口径：StringUtils.isEmpty 能兜住空串，所以外网写法不会出 bug，
     *            但传无意义的空字段会增加日志噪音，建议统一为内网写法
     *
     * bizOperId 必须做非空防御：FormData 会把 null/undefined 序列化成字符串 "null"，
     * 后端 @RequestParam Long bizOperId 解析会抛 NumberFormatException
     */
    uploadData() {
      // ★ tempMode=true 也传 attachType/attachSource（这两个不依赖业务关联）
      // 只跳过 applyNo/orderNo/bizOperId（temp 模式本来就没有业务关联）
      const data = {
        attachType: this.attachType,
        attachSource: this.attachSource
      };
      if (!this.tempMode) {
        data.applyNo = this.applyNo;
        data.orderNo = this.orderNo;
        // bizOperId 有 null/undefined 防御（避免 FormData 序列化为 "null" 导致后端 Long 解析异常）
        if (this.bizOperId != null && this.bizOperId !== '') {
          data.bizOperId = this.bizOperId;
        }
      }
      return data;
    },

    /**
     * 是否显示底部提示条
     * isShowTip=false 直接隐藏；否则 fileType 或 fileSize 任一有值才显示
     */
    showTip() {
      return this.isShowTip && (this.fileType || this.fileSize);
    }
  },

  // ============================================================================
  // watch —— 监听 v-model 外部变化
  // ============================================================================
  watch: {
    /**
     * 当父组件设置 v-model 值时触发
     * 作用：把传入的 value（可能是对象数组或逗号分隔字符串）映射成组件内部维护的 fileList
     *
     * 典型场景：编辑已有申请单 → 父组件 loadDetail() 调接口拿到附件列表 → 赋值给组件
     *
     * 防循环：isEmitting=true 表示"这是我自己刚 emit 出去的"，直接跳过避免重建
     */
    value: {
      handler(val) {
        if (this.isEmitting) {
          this.isEmitting = false;
          return;
        }
        if (val) {
          let temp = 1;
          // 兼容两种输入格式：数组 或 逗号分隔字符串
          const list = Array.isArray(val) ? val : this.value.split(",");
          this.fileList = list
            .filter(item => item)
            .map(item => {
              if (typeof item === "string") {
                // 纯字符串（如 attachId 逗号串）→ 构造占位对象
                item = { name: item, uid: new Date().getTime() + temp++ };
              } else {
                // 对象 → 补 uid（el-upload 内部靠 uid 区分文件，缺失时会报错）
                item.uid = item.uid || new Date().getTime() + temp++;
              }
              return item;
            });
        } else {
          this.fileList = [];
        }
      },
      deep: true,
      immediate: true   // 组件创建时立即执行一次，把初始 value 映射到 fileList
    }
  },

  // ============================================================================
  // methods —— 核心上传逻辑
  // ============================================================================
  methods: {

    // ---------- ① 上传前校验（el-upload before-upload 回调）----------
    /**
     * 上传前拦截：文件类型白名单 + 单文件大小上限
     *
     * @param {File} file 浏览器选中的 File 对象
     * @returns {boolean} true=允许上传  false=拦截
     *
     * 校验失败时弹 msgError 提示，不触发 loading；
     * 校验通过时显示全局 Loading + number++ 计数器 + 返回 true 放行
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
      // 1) 类型校验：取最后一个 "." 后的扩展名，忽略大小写
      if (!certChecked && this.fileType && this.fileType.length > 0) {
        const fileName = file.name.split(".");
        const fileExt = fileName[fileName.length - 1].toLowerCase();
        const isTypeOk = this.fileType.indexOf(fileExt) >= 0;
        if (!isTypeOk) {
          this.$modal.msgError(`文件格式不正确, 请上传${this.fileType.join("/")}格式文件!`);
          return false;
        }
      }
      // 2) 大小校验：字节转 MB（1024*1024）；证件类已在上面按 10MB 精确判断
      if (!certChecked && this.fileSize) {
        const isLt = file.size / 1024 / 1024 <= this.fileSize;
        if (!isLt) {
          this.$modal.msgError(`文件大小不能超过 ${this.fileSize}MB，请重新上传`);
          return false;
        }
      }
      // 校验通过：显示全局 Loading + 计数器+1
      this.$modal.loading("正在上传文件，请稍候...");
      this.number++;
      return true;
    },

    // ---------- ② 超出数量限制（el-upload on-exceed 回调）----------
    handleExceed() {
      this.$modal.msgError(`上传文件数量不能超过 ${this.limit} 个!`);
    },

    // ---------- ③ 上传失败（el-upload on-error 回调，HTTP 层失败触发）----------
    /**
     * 注意：此回调与 handleUploadSuccess（后端返回非 200）是两个不同场景：
     *   on-error 触发 → HTTP 请求本身失败（网络错误、CORS、服务器直接 500 无响应体）
     *                   此时 number 已经被 handleBeforeUpload +1，但没有地方 --
     *                   → uploadedSuccessfully() 会因 number 永远 > uploadList.length 而卡死
     *   handleUploadSuccess 非 200 分支触发 → HTTP 请求成功到达后端并返回了业务错误码
     *                   此时有显式 number-- 兜住
     *
     * 建议：在 handleUploadError 里也补上 this.number-- 以修复此竞态
     */
    handleUploadError() {
      this.$modal.msgError("上传文件失败，请重试");
      this.$modal.closeLoading();
      // ⚠️ 缺失：this.number--; （导致并发上传全部失败时组件卡死）
    },

    // ---------- ④ 上传成功回调（每个文件完成上传都会触发）----------
    /**
     * el-upload 是并发上传（multiple + 无 auto-upload=false），每个文件独立完成后触发此方法。
     *
     * @param {Object} res  后端返回的 JSON（已自动 parse 为对象）
     * @param {File}   file el-upload 内部关联的 File 对象（取其 uid 用于关联）
     *
     * 后端 res 结构（由 XxgkUploadController.buildSuccessResult 组装）：
     *   code          : 200 或错误码
     *   attachId      : 持久化主键（tempMode 时为 null）
     *   objectId      : DCS objectId（本地存储时 null）
     *   objectKey     : 文件路径/键（本地=/profile/upload/xxx.pdf，DCS=存储返回的 key）
     *   bucketId      : DCS bucketId（本地 null）
     *   originalFilename : 原始文件名
     *   fileSize      : 字节数
     *   fileType      : MIME 类型
     *   url           : 本地存储时的完整 URL（DCS 时 null）
     */
    handleUploadSuccess(res, file) {
      if (res.code === 200) {
        // ✅ 后端返回成功：组装完整附件对象，push 进 uploadList
        const attachObj = {
          uid: file.uid,                        // el-upload 内部唯一标识（必须，否则列表渲染错乱）
          attachId: res.attachId,                // ⭐ 持久化主键（tempMode 时为 null）
          objectId: res.objectId,                // DCS objectId（本地存储时 null）
          objectKey: res.objectKey,              // 文件路径/键
          bucketId: res.bucketId,                // DCS bucketId（本地存储时 null）
          name: res.originalFilename,            // 展示用文件名
          fileName: res.originalFilename,        // 同上（兼容不同下游的字段名偏好）
          fileSize: res.fileSize,                // 字节数
          fileType: res.fileType,                // MIME
          url: res.url,                          // 本地存储时的完整 URL（DCS 时 null）
          previewUrl: res.url                    // 预览用 URL（同上）
        };
        this.uploadList.push(attachObj);
        this.uploadedSuccessfully();              // 检查是否所有文件都处理完了
      } else {
        // ❌ 后端返回业务错误码（如文件类型不符、存储服务异常）
        this.number--;                              // 计数器回退（避免永远等待）
        this.$modal.closeLoading();
        this.$modal.msgError(res.msg);
        // 从 el-upload 内部列表移除失败文件（让 el-upload 显示红色警告图标）
        this.$refs.fileUpload.handleRemove(file);
        this.uploadedSuccessfully();                 // 继续检查是否全部处理完
      }
    },

    // ---------- ⑤ 批量上传收尾 ----------
    /**
     * 并发上传场景下的"全部完成"判定：
     *   this.number        → 期望上传文件总数（handleBeforeUpload 每次 +1）
     *   this.uploadList.length → 后端返回成功的文件数
     *
     * 两者相等 且 number > 0 → 全部文件都已处理（成功进入 uploadList、失败走 number--）
     *
     * 完成后：
     *   合并 uploadList 进 fileList → 清空 uploadList → 重置 number
     *   isEmitting=true 防止 watch 循环
     *   $emit('input', fileList) 通知父组件 v-model 更新
     */
    uploadedSuccessfully() {
      if (this.number > 0 && this.uploadList.length === this.number) {
        this.fileList = this.fileList.concat(this.uploadList);  // 合并历史文件 + 本次新上传
        this.uploadList = [];
        this.number = 0;
        this.isEmitting = true;
        this.$emit("input", this.fileList);
        this.$modal.closeLoading();
      }
    },

    // ---------- ⑥ 删除按钮（自定义列表里的"删除"链接）----------
    /**
     * 用户点击文件右侧"删除"链接时触发
     *
     * 行为：
     *   1. 如果文件已有 attachId → 记录进 removedAttachIds（供父组件提交时统一软删除）
     *      tempMode 上传的文件已有真实 attachId，删除时会进此列表，父组件提交后统一软删
     *   2. 从 fileList 中 splice 移除
     *   3. emit('input') 通知父组件
     *
     * @param {Object} file  被点击的附件对象（含 uid/attachId/name 等）
     * @param {number} index 在 fileList 中的位置
     */
    handleDelete(file, index) {
      this._recordRemovedAttachId(file);
      this.fileList.splice(index, 1);
      this.isEmitting = true;
      this.$emit("input", this.fileList);
    },

    // ---------- ⑦ el-upload 原生删除回调 ----------
    /**
     * el-upload 内部列表发生移除时触发（比如点击了 el-upload 默认的删除图标、或 handleUploadSuccess 里显式 handleRemove）
     *
     * ⚠️ 关键设计：**不能用 el-upload 传的 fileList 覆盖组件的 this.fileList**
     * 原因：组件构造的 attachObj 没有 el-upload 期望的 status 字段，
     * el-upload 会把它们识别为"新上传的文件"而非"已上传的文件"，导致列表行为错乱。
     * 正确做法：只根据 uid 定位，精准移除对应项。
     *
     * @param {Object} file     被移除的 el-upload 内部文件对象
     * @param {Array}  fileList  el-upload 内部当前的完整文件列表（不使用）
     */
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
     * 去重记录被删除的 attachId
     * 只处理已持久化到 XXGK_ATTACH 的文件（有 attachId）
     *
     * tempMode 上传的文件已有真实 attachId，会被记录下来供父组件提交时软删
     * 目前没有定时清理机制（属于系统级隐患，见问题清单）
     */
    _recordRemovedAttachId(file) {
      if (file && file.attachId) {
        if (this.removedAttachIds.indexOf(file.attachId) === -1) {
          this.removedAttachIds.push(file.attachId);
        }
      }
    },

    /** 清空 removedAttachIds（父组件表单提交成功后调用，防止二次提交重复删除） */
    clearRemoved() {
      this.removedAttachIds = [];
    },

    /** 获取 removedAttachIds 的副本（返回新数组，防止外部直接修改内部状态） */
    getRemovedAttachIds() {
      return [...this.removedAttachIds];
    },

    // ---------- ⑨ 工具方法 ----------
    /**
     * 从文件名中提取扩展名（不含点）
     * 例：申请材料.pdf → pdf，image.tar.gz → gz
     *
     * @param {Object|string} file  附件对象（取 file.name 或 file.fileName）或文件名
     * @returns {string} 小写扩展名，无匹配返回 ""
     */
    _getFileExt(file) {
      const name = ((file && (file.name || file.fileName)) || "").toLowerCase();
      const m = name.match(/\.([a-z0-9]+)$/);
      return m ? m[1] : "";
    },

    // ---------- ⑩ 预览相关（本次跳过）----------
    async handlePreview(file) { /* 预览相关逻辑，本次分析跳过 */ },

    // ---------- ⑪ 批量获取 attachId ----------
    /**
     * 获取当前 fileList 中所有已持久化文件的 attachId
     * 父组件组装 deletedAttachIds 时可调用此方法
     */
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

/* 按钮样式*/
.xxgk-upload-file .el-button--primary.is-plain {
  color: #0650a0 !important;
  border-color: #0650a0 !important;
  background-color: #FFFFFF !important;
}
.xxgk-upload-file .el-button--primary.is-plain:hover {
  color: #fff !important;
  background-color: #0650a0 !important;
  border-color: #0650a0 !important;
}
</style>
