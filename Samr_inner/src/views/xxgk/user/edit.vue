<template>
  <el-form ref="form" :model="form" :rules="rules" label-width="120px">
    <!-- 基本信息 -->
    <el-divider content-position="left"><i class="el-icon-info"></i> 基本信息</el-divider>
    <el-row :gutter="20">
      <el-col :span="12" v-if="form.userId">
        <el-form-item label="用户ID" prop="userId">
          <el-input v-model="form.userId" disabled />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="用户类型" prop="userType">
          <el-radio-group v-model="form.userType" @change="onUserTypeChange">
            <el-radio label="1">自然人</el-radio>
            <el-radio label="2">法人</el-radio>
            <el-radio label="3">其他组织</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="统一认证ID" prop="authUserId">
          <el-input v-model="form.authUserId" placeholder="亚信统一认证平台返回的用户ID（最多100字符）" maxlength="100" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="认证用户Key" prop="authUserKey">
          <el-input v-model="form.authUserKey" placeholder="AuthUserKey（最多500字符）" maxlength="500" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="同步时间" prop="syncTime">
          <el-date-picker
            v-model="form.syncTime"
            type="datetime"
            placeholder="请选择同步时间"
            value-format="yyyy-MM-dd HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 自然人信息 -->
    <template v-if="form.userType == 1">
      <el-divider content-position="left"><i class="el-icon-user"></i> 自然人身份信息</el-divider>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="姓名" prop="natureName">
            <el-input v-model="form.natureName" placeholder="请输入姓名（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="证件类型" prop="idCardType">
            <el-select v-model="form.idCardType" placeholder="请选择证件类型" style="width: 100%">
              <el-option v-for="dict in dict.type.id_card_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="证件号码" prop="idCardNumber">
            <el-input v-model="form.idCardNumber" placeholder="请输入证件号码（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="实名等级" prop="userRealLvl">
            <el-select v-model="form.userRealLvl" placeholder="请选择实名等级" style="width: 100%">
              <el-option label="L1 基础级" value="1" />
              <el-option label="L2 可信级" value="2" />
              <el-option label="L3 实名级" value="3" />
              <el-option label="L4 增强级" value="4" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="性别" prop="userSex">
            <el-radio-group v-model="form.userSex">
              <el-radio label="1">男</el-radio>
              <el-radio label="2">女</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="出生日期" prop="userBirthday">
            <el-date-picker
              v-model="form.userBirthday"
              type="date"
              placeholder="请选择出生日期"
              value-format="yyyy-MM-dd"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="证件生效日期" prop="certEffDate">
            <el-date-picker
              v-model="form.certEffDate"
              type="date"
              placeholder="请选择"
              value-format="yyyy-MM-dd"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="证件失效日期" prop="certExpDate">
            <el-date-picker
              v-model="form.certExpDate"
              type="date"
              placeholder="请选择"
              value-format="yyyy-MM-dd"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="学历" prop="userEdu">
            <el-select v-model="form.userEdu" placeholder="请选择" clearable style="width: 100%">
              <el-option label="高中及以下" value="1" />
              <el-option label="大专" value="2" />
              <el-option label="本科" value="3" />
              <el-option label="硕士" value="4" />
              <el-option label="博士" value="5" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="工作单位" prop="userWork">
            <el-input v-model="form.userWork" placeholder="请输入工作单位（最多500字符）" maxlength="500" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="户籍地址" prop="userHomeAddress">
            <el-input v-model="form.userHomeAddress" placeholder="请输入户籍地址（最多500字符）" maxlength="500" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="居住地址" prop="userLifeAddress">
            <el-input v-model="form.userLifeAddress" placeholder="请输入居住地址（最多500字符）" maxlength="500" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="身份证正面" prop="idCardPhotoFront">
            <el-upload action="#" :auto-upload="false" class="upload-demo">
              <el-button size="small" type="primary" icon="el-icon-upload2">上传</el-button>
              <span v-if="form.idCardPhotoFront" style="margin-left:8px;color:#67c23a;font-size:12px;">已上传</span>
            </el-upload>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="身份证反面" prop="idCardPhotoBack">
            <el-upload action="#" :auto-upload="false" class="upload-demo">
              <el-button size="small" type="primary" icon="el-icon-upload2">上传</el-button>
              <span v-if="form.idCardPhotoBack" style="margin-left:8px;color:#67c23a;font-size:12px;">已上传</span>
            </el-upload>
          </el-form-item>
        </el-col>
      </el-row>
    </template>

    <!-- 法人/组织信息 -->
    <template v-if="form.userType == 2 || form.userType == 3">
      <el-divider content-position="left"><i class="el-icon-office-building"></i> 组织身份信息</el-divider>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="企业/组织名称" prop="entName">
            <el-input v-model="form.entName" placeholder="请输入企业/组织名称（最多256字符）" maxlength="256" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="统一社会信用代码" prop="creditCode">
            <el-input v-model="form.creditCode" placeholder="请输入18位统一社会信用代码（最多500字符）" maxlength="500" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="组织类型" prop="entType">
            <el-select v-model="form.entType" placeholder="请选择组织类型" style="width: 100%">
              <el-option label="有限责任公司" value="llc" />
              <el-option label="股份有限公司" value="corp" />
              <el-option label="个体工商户" value="individual" />
              <el-option label="社会团体" value="sorg" />
              <el-option label="事业单位" value="inst" />
              <el-option label="民办非企业" value="civil" />
              <el-option label="其他机构" value="other" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="经营状态" prop="corpStatus">
            <el-select v-model="form.corpStatus" placeholder="请选择" clearable style="width: 100%">
              <el-option label="存续" value="存续" />
              <el-option label="在业" value="在业" />
              <el-option label="注销" value="注销" />
              <el-option label="吊销" value="吊销" />
              <el-option label="迁出" value="迁出" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="法定代表人" prop="legalPerson">
            <el-input v-model="form.legalPerson" placeholder="请输入法定代表人姓名（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="法人手机号" prop="legalMobile">
            <el-input v-model="form.legalMobile" placeholder="请输入法人手机号（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="法人证件类型" prop="legalCertType">
            <el-select v-model="form.legalCertType" placeholder="请选择" clearable style="width: 100%">
              <!-- 法人证件类型复用 id_card_type 字典：法定代表人本身即自然人（20261114 legal_cert_type 字典已合并删除） -->
              <el-option v-for="dict in dict.type.id_card_type" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="法人证件号" prop="legalCertNo">
            <el-input v-model="form.legalCertNo" placeholder="请输入法人证件号（最多100字符）" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="证件开始日期" prop="legalCertBeginDate">
            <el-date-picker
              v-model="form.legalCertBeginDate"
              type="date"
              placeholder="请选择"
              value-format="yyyy-MM-dd"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="证件结束日期" prop="legalCertEndDate">
            <el-date-picker
              v-model="form.legalCertEndDate"
              type="date"
              placeholder="请选择"
              value-format="yyyy-MM-dd"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="营业执照/登记证" prop="legalCertPath">
            <el-upload action="#" :auto-upload="false" class="upload-demo">
              <el-button size="small" type="primary" icon="el-icon-upload2">上传</el-button>
              <span v-if="form.legalCertPath" style="margin-left:8px;color:#67c23a;font-size:12px;">已上传</span>
            </el-upload>
          </el-form-item>
        </el-col>
      </el-row>
    </template>

    <!-- 通用联系方式 -->
    <el-divider content-position="left"><i class="el-icon-phone"></i> 联系方式</el-divider>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="联系人" prop="contactPerson">
          <el-input v-model="form.contactPerson" placeholder="请输入联系人（可选，最多100字符）" maxlength="100" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号（最多100字符）" maxlength="100" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="电子邮箱" prop="email">
          <el-input v-model="form.email" placeholder="请输入电子邮箱（最多100字符）" maxlength="100" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="传真" prop="fax">
          <el-input v-model="form.fax" placeholder="请输入传真号（可选，最多100字符）" maxlength="100" />
        </el-form-item>
      </el-col>
      <el-col :span="18">
        <el-form-item label="通信地址" prop="address">
          <el-input v-model="form.address" placeholder="请输入详细通信地址（最多500字符）" maxlength="500" />
        </el-form-item>
      </el-col>
      <el-col :span="6">
        <el-form-item label="邮政编码" prop="postalCode">
          <el-input v-model="form.postalCode" placeholder="邮政编码（最多100字符）" maxlength="100" />
        </el-form-item>
      </el-col>
    </el-row>
  </el-form>
</template>

<script>
export default {
  name: "XxgkUserEdit",
  dicts: ['id_card_type'],
  data() {
    return {
      form: {
        userId: null, authUserId: '', authUserKey: '', userType: '1',
        natureName: '', idCardType: 'ID_CARD', idCardNumber: '',
        certEffDate: '', certExpDate: '', userRealLvl: '1',
        userBirthday: '', userSex: '1', userEdu: '', userWork: '',
        userAlipay: '', userWeixin: '', userHomeAddress: '', userLifeAddress: '',
        userSsiNo: '', userSsiLocation: '', idCardPhotoFront: '', idCardPhotoBack: '',
        entName: '', creditCode: '', entType: '', legalPerson: '',
        legalCertType: '111', legalCertNo: '', legalMobile: '',
        legalCertBeginDate: '', legalCertEndDate: '', corpStatus: '', legalCertPath: '',
        contactPerson: '', phone: '', fax: '', address: '', postalCode: '', email: '',
        syncTime: ''
      },
      rules: {
        userType: [
          { required: true, message: '请选择用户类型', trigger: 'change' }
        ],
        authUserId: [
          { max: 100, message: '统一认证ID不能超过100个字符', trigger: 'blur' }
        ],
        authUserKey: [
          { max: 500, message: '认证用户Key不能超过500个字符', trigger: 'blur' }
        ],
        natureName: [
          { required: true, message: '请输入姓名', trigger: 'blur' },
          { max: 100, message: '姓名不能超过100个字符', trigger: 'blur' }
        ],
        idCardNumber: [
          { required: true, message: '请输入证件号码', trigger: 'blur' },
          { max: 100, message: '证件号码不能超过100个字符', trigger: 'blur' }
        ],
        userWork: [
          { max: 500, message: '工作单位不能超过500个字符', trigger: 'blur' }
        ],
        userHomeAddress: [
          { max: 500, message: '户籍地址不能超过500个字符', trigger: 'blur' }
        ],
        userLifeAddress: [
          { max: 500, message: '居住地址不能超过500个字符', trigger: 'blur' }
        ],
        entName: [
          { required: true, message: '请输入企业/组织名称', trigger: 'blur' },
          { max: 256, message: '企业/组织名称不能超过256个字符', trigger: 'blur' }
        ],
        creditCode: [
          { required: true, message: '请输入统一社会信用代码', trigger: 'blur' },
          { max: 500, message: '统一社会信用代码不能超过500个字符', trigger: 'blur' }
        ],
        legalPerson: [
          { max: 100, message: '法定代表人不能超过100个字符', trigger: 'blur' }
        ],
        legalMobile: [
          { max: 100, message: '法人手机号不能超过100个字符', trigger: 'blur' }
        ],
        legalCertNo: [
          { max: 100, message: '法人证件号不能超过100个字符', trigger: 'blur' }
        ],
        contactPerson: [
          { max: 100, message: '联系人不能超过100个字符', trigger: 'blur' }
        ],
        phone: [
          { required: true, message: '请输入手机号', trigger: 'blur' },
          { max: 100, message: '手机号不能超过100个字符', trigger: 'blur' }
        ],
        email: [
          { max: 100, message: '电子邮箱不能超过100个字符', trigger: 'blur' }
        ],
        fax: [
          { max: 100, message: '传真不能超过100个字符', trigger: 'blur' }
        ],
        address: [
          { max: 500, message: '通信地址不能超过500个字符', trigger: 'blur' }
        ],
        postalCode: [
          { max: 100, message: '邮政编码不能超过100个字符', trigger: 'blur' }
        ]
      }
    };
  },
  methods: {
    onUserTypeChange() {
      if (this.form.userType == 1) {
        this.form.entName = '';
        this.form.creditCode = '';
        this.form.entType = '';
        this.form.legalPerson = '';
      } else {
        this.form.natureName = '';
        this.form.idCardNumber = '';
        this.form.userRealLvl = '';
      }
    }
  }
};
</script>
