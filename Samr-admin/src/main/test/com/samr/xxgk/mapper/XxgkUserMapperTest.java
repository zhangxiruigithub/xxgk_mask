package com.samr.xxgk.mapper;

import com.samr.SamrApplication;
import com.samr.xxgk.domain.XxgkUser;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 信息公开申请用户同步表 Mapper 测试类
 *
 * @author samr
 */
@RunWith(SpringRunner.class)
@ActiveProfiles({"druid"})
@Transactional
@SpringBootTest(classes = SamrApplication.class)
public class XxgkUserMapperTest {

    @Autowired
    private XxgkUserMapper xxgkUserMapper;

    /**
     * 测试新增用户 - 自然人完整字段
     */
    @Test
    public void testInsertXxgkUserNaturalPerson() {
        XxgkUser user = createNaturalPerson();
        user.setAuthUserId("SSO_NAT_" + System.currentTimeMillis());
        user.setAuthUserKey("KEY_NAT_001");
        user.setUserType("00");
        user.setCreateBy("test_admin");
        user.setRemark("测试-自然人完整字段");

        int result = xxgkUserMapper.insertXxgkUser(user);
        Assert.assertEquals("插入操作应该成功", 1, result);
        Assert.assertNotNull("主键ID不应该为空", user.getUserId());
        Assert.assertTrue("主键ID应该大于0", user.getUserId() > 0);

        System.out.println("自然人用户插入成功，ID: " + user.getUserId());
    }

    /**
     * 测试新增用户 - 法人/组织完整字段
     */
    @Test
    public void testInsertXxgkUserLegalPerson() {
        XxgkUser user = createLegalPerson();
        user.setAuthUserId("SSO_ENT_" + System.currentTimeMillis());
        user.setAuthUserKey("KEY_ENT_001");
        user.setUserType("01");
        user.setCreateBy("test_admin");
        user.setRemark("测试-法人完整字段");

        int result = xxgkUserMapper.insertXxgkUser(user);
        Assert.assertEquals("插入操作应该成功", 1, result);
        Assert.assertNotNull("主键ID不应该为空", user.getUserId());

        System.out.println("法人用户插入成功，ID: " + user.getUserId());
    }

    /**
     * 测试根据用户ID查询
     */
    @Test
    public void testSelectXxgkUserById() {
        XxgkUser testData = createNaturalPerson();
        testData.setAuthUserId("SSO_SEL_" + System.currentTimeMillis());
        testData.setAuthUserKey("KEY_SEL_001");
        testData.setUserType("00");;
        testData.setCreateBy("test_query");
        xxgkUserMapper.insertXxgkUser(testData);

        Long userId = testData.getUserId();

        XxgkUser result = xxgkUserMapper.selectXxgkUserById(userId);

        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("用户ID应该一致", userId, result.getUserId());
        Assert.assertEquals("姓名应该一致", "张三", result.getNatureName());
        Assert.assertEquals("用户类型应该一致", "00", result.getUserType());
        Assert.assertEquals("手机号脱敏应该一致", "138****8000", result.getPhoneMask());

        System.out.println("根据ID查询成功，用户ID: " + result.getUserId());
    }

    /**
     * 测试根据SSO用户ID查询
     */
    @Test
    public void testSelectBySsoUserId() {
        String ssoUserId = "SSO_SPEC_" + System.currentTimeMillis();
        XxgkUser testData = createNaturalPerson();
        testData.setAuthUserId(ssoUserId);
        testData.setAuthUserKey("KEY_SPEC_001");
        testData.setUserType("00");;
        testData.setCreateBy("test_sso");
        xxgkUserMapper.insertXxgkUser(testData);

        XxgkUser result = xxgkUserMapper.selectBySsoUserId(ssoUserId);

        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("SSO用户ID应该一致", ssoUserId, result.getAuthUserId());
        Assert.assertEquals("姓名应该一致", "张三", result.getNatureName());

        System.out.println("根据SSO用户ID查询成功，SSO_ID: " + result.getAuthUserId());
    }

    /**
     * 测试根据SSO用户ID查询 - 用户不存在
     */
    @Test
    public void testSelectBySsoUserId_NotFound() {
        XxgkUser result = xxgkUserMapper.selectBySsoUserId("NON_EXISTENT_SSO_ID");
        Assert.assertNull("查询不存在的用户应返回null", result);

        System.out.println("查询不存在的用户返回null，测试通过");
    }

    /**
     * 测试查询用户列表
     */
    @Test
    public void testSelectXxgkUserList() {
        for (int i = 0; i < 3; i++) {
            XxgkUser testData = createNaturalPerson();
            testData.setAuthUserId("SSO_LIST_" + i + "_" + System.currentTimeMillis());
            testData.setAuthUserKey("KEY_LIST_" + i);
            testData.setNatureName("测试用户" + i);
            testData.setUserType("00");
            testData.setCreateBy("test_list");
            xxgkUserMapper.insertXxgkUser(testData);
        }

        XxgkUser queryParam = new XxgkUser();
        queryParam.setCreateBy("test_list");
        List<XxgkUser> resultList = xxgkUserMapper.selectXxgkUserList(queryParam);

        Assert.assertNotNull("查询结果列表不应为空", resultList);
        Assert.assertTrue("应该查询到至少3条数据", resultList.size() >= 3);

        System.out.println("查询到 " + resultList.size() + " 条用户记录");
    }

    /**
     * 测试按用户类型筛选列表
     */
    @Test
    public void testSelectXxgkUserListByType() {
        XxgkUser natural = createNaturalPerson();
        natural.setAuthUserId("SSO_TYPE_N_" + System.currentTimeMillis());
        natural.setAuthUserKey("KEY_TYPE_N");
        natural.setUserType("00");;
        natural.setCreateBy("test_type");
        xxgkUserMapper.insertXxgkUser(natural);

        XxgkUser legal = createLegalPerson();
        legal.setAuthUserId("SSO_TYPE_L_" + System.currentTimeMillis());
        legal.setAuthUserKey("KEY_TYPE_L");
        legal.setUserType("01");
        legal.setCreateBy("test_type");
        xxgkUserMapper.insertXxgkUser(legal);

        XxgkUser queryParam = new XxgkUser();
        queryParam.setUserType("00");
        queryParam.setCreateBy("test_type");
        List<XxgkUser> naturalList = xxgkUserMapper.selectXxgkUserList(queryParam);

        Assert.assertTrue("应该查询到自然人用户", naturalList.size() >= 1);

        System.out.println("按用户类型筛选成功，共 " + naturalList.size() + " 条自然人记录");
    }

    /**
     * 测试按姓名模糊查询
     */
    @Test
    public void testSelectXxgkUserListByName() {
        XxgkUser testData = createNaturalPerson();
        testData.setAuthUserId("SSO_NAME_" + System.currentTimeMillis());
        testData.setAuthUserKey("KEY_NAME");
        testData.setNatureName("模糊查询测试用户");
        testData.setCreateBy("test_name");
        xxgkUserMapper.insertXxgkUser(testData);

        XxgkUser queryParam = new XxgkUser();
        queryParam.setNatureName("模糊查询");
        List<XxgkUser> resultList = xxgkUserMapper.selectXxgkUserList(queryParam);

        Assert.assertNotNull("查询结果不应为空", resultList);
        Assert.assertTrue("应该查询到匹配的用户", resultList.size() >= 1);

        System.out.println("按姓名模糊查询成功，共 " + resultList.size() + " 条记录");
    }

    /**
     * 测试修改用户
     */
    @Test
    public void testUpdateXxgkUser() {
        XxgkUser testData = createNaturalPerson();
        testData.setAuthUserId("SSO_UPD_" + System.currentTimeMillis());
        testData.setAuthUserKey("KEY_UPD_001");
        testData.setUserType("00");;
        testData.setCreateBy("test_update");
        xxgkUserMapper.insertXxgkUser(testData);

        String authUserId = testData.getAuthUserId();

        XxgkUser updateData = new XxgkUser();
        updateData.setAuthUserId(authUserId);
        // 20261128 改造：明文列不再更新，改为更新 _mask/_sm
        updateData.setPhoneMask("139****9000");
        updateData.setPhoneSm("ENC_UPD_PHONE_001");
        updateData.setEmailMask("up****@example.com");
        updateData.setEmailSm("ENC_UPD_EMAIL_001");
        updateData.setAddressMask("更新后的地址：北京市朝阳区***");
        updateData.setAddressSm("ENC_UPD_ADDR_001");
        updateData.setUpdateBy("test_admin");

        int result = xxgkUserMapper.updateXxgkUser(updateData);
        Assert.assertEquals("更新操作应该成功", 1, result);

        XxgkUser updated = xxgkUserMapper.selectBySsoUserId(authUserId);
        Assert.assertEquals("手机号脱敏应该已更新", "139****9000", updated.getPhoneMask());
        Assert.assertEquals("邮箱脱敏应该已更新", "up****@example.com", updated.getEmailMask());
        Assert.assertEquals("地址脱敏应该已更新", "更新后的地址：北京市朝阳区***", updated.getAddressMask());

        System.out.println("更新成功，验证通过");
    }

    /**
     * 测试修改用户 - 部分字段更新
     */
    @Test
    public void testUpdateXxgkUserPartial() {
        XxgkUser testData = createNaturalPerson();
        testData.setAuthUserId("SSO_PART_" + System.currentTimeMillis());
        testData.setAuthUserKey("KEY_PART_001");
        testData.setUserType("00");;
        testData.setCreateBy("test_partial");
        xxgkUserMapper.insertXxgkUser(testData);

        String authUserId = testData.getAuthUserId();

        XxgkUser updateData = new XxgkUser();
        updateData.setAuthUserId(authUserId);
        updateData.setUserRealLvl("L3");
        updateData.setCorpStatus("ACTIVE");
        updateData.setUpdateBy("test_admin");

        int result = xxgkUserMapper.updateXxgkUser(updateData);
        Assert.assertEquals("更新操作应该成功", 1, result);

        XxgkUser updated = xxgkUserMapper.selectBySsoUserId(authUserId);
        Assert.assertEquals("实名等级应该已更新", "L3", updated.getUserRealLvl());
        Assert.assertEquals("法人状态应该已更新", "ACTIVE", updated.getCorpStatus());
        Assert.assertNotNull("原始手机号脱敏应该保持不变", updated.getPhoneMask());

        System.out.println("部分字段更新成功，验证通过");
    }

    /**
     * 测试单个删除用户 - 逻辑删除验证
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteXxgkUserById() {
        XxgkUser testData = createNaturalPerson();
        testData.setAuthUserId("SSO_DEL_" + System.currentTimeMillis());
        testData.setAuthUserKey("KEY_DEL_001");
        testData.setUserType("00");;
        testData.setCreateBy("test_delete");
        xxgkUserMapper.insertXxgkUser(testData);

        Long userId = testData.getUserId();

        // 删除前验证：IncludeDeleted能查到，deletedFlg=0
        XxgkUser before = xxgkUserMapper.selectXxgkUserByIdIncludeDeleted(userId);
        Assert.assertNotNull("删除前记录应存在", before);
        Assert.assertEquals("删除前 deletedFlg 应为0", Integer.valueOf(0), before.getDeletedFlg());
        Assert.assertNull("删除前 deletedAt 应为null", before.getDeletedAt());

        int result = xxgkUserMapper.deleteXxgkUserById(userId, "test_admin");
        Assert.assertEquals("删除操作应该成功", 1, result);

        // 验证1：常规查询返回null（deleted_flg=0过滤生效）
        XxgkUser deleted = xxgkUserMapper.selectXxgkUserById(userId);
        Assert.assertNull("已删除的记录应该返回null", deleted);

        // 验证2：IncludeDeleted查询能查到，deletedFlg=1，deletedAt不为空
        XxgkUser record = xxgkUserMapper.selectXxgkUserByIdIncludeDeleted(userId);
        Assert.assertNotNull("逻辑删除后记录仍应存在", record);
        Assert.assertEquals("逻辑删除后 deletedFlg 应为1", Integer.valueOf(1), record.getDeletedFlg());
        Assert.assertNotNull("逻辑删除后 deletedAt 应不为空", record.getDeletedAt());

        System.out.println("单个逻辑删除成功，ID: " + userId + "，含deletedFlg/deletedAt验证");
    }

    /**
     * 测试批量删除用户 - 逻辑删除验证
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteXxgkUserByIds() {
        Long[] ids = new Long[3];
        for (int i = 0; i < 3; i++) {
            XxgkUser testData = createNaturalPerson();
            testData.setAuthUserId("SSO_BDEL_" + i + "_" + System.currentTimeMillis());
            testData.setAuthUserKey("KEY_BDEL_" + i);
            testData.setUserType("00");;
            testData.setCreateBy("test_batch_delete");
            xxgkUserMapper.insertXxgkUser(testData);
            ids[i] = testData.getUserId();
        }

        int result = xxgkUserMapper.deleteXxgkUserByIds(ids, "test_admin");
        Assert.assertEquals("批量删除操作应该成功", 3, result);

        for (Long id : ids) {
            // 验证1：常规查询返回null
            XxgkUser deleted = xxgkUserMapper.selectXxgkUserById(id);
            Assert.assertNull("已删除的记录应该返回null, id=" + id, deleted);

            // 验证2：IncludeDeleted能查到，deletedFlg=1，deletedAt不为空
            XxgkUser record = xxgkUserMapper.selectXxgkUserByIdIncludeDeleted(id);
            Assert.assertNotNull("逻辑删除后记录仍应存在, id=" + id, record);
            Assert.assertEquals("逻辑删除后 deletedFlg 应为1, id=" + id, Integer.valueOf(1), record.getDeletedFlg());
            Assert.assertNotNull("逻辑删除后 deletedAt 应不为空, id=" + id, record.getDeletedAt());
        }

        System.out.println("批量逻辑删除成功，删除记录数: " + result + "，含deletedFlg/deletedAt验证");
    }

    /**
     * 测试BaseEntity继承字段 - remark字段专项覆盖
     */
    @Test
    public void testRemarkField() {
        XxgkUser user = createNaturalPerson();
        user.setAuthUserId("SSO_REMARK_" + System.currentTimeMillis());
        user.setAuthUserKey("KEY_REMARK_001");
        user.setUserType("00");
        user.setCreateBy("test_remark");
        user.setRemark("这是一条测试备注信息，用于验证remark字段的存储和读取");
        xxgkUserMapper.insertXxgkUser(user);

        XxgkUser saved = xxgkUserMapper.selectXxgkUserById(user.getUserId());
        Assert.assertNotNull("remark字段应不为空", saved.getRemark());
        Assert.assertEquals("remark字段内容应一致",
                "这是一条测试备注信息，用于验证remark字段的存储和读取",
                saved.getRemark());

        System.out.println("remark字段专项覆盖测试通过");
    }

    /**
     * 测试法人完整字段 - 专项覆盖验证
     * 覆盖法人专用字段：entName/creditCode/entType/legalPerson/legalCertType/legalCertNo/
     *                    legalMobile/legalCertBeginDate/legalCertEndDate/corpStatus/legalCertPath
     */
    @Test
    public void testLegalPersonFieldsFullCoverage() {
        XxgkUser user = new XxgkUser();
        user.setAuthUserId("SSO_ENT_FULL_" + System.currentTimeMillis());
        user.setAuthUserKey("KEY_ENT_FULL");
        user.setUserType("01");
        // 法人完整字段
        user.setEntName("法人完整字段测试股份有限公司");
        user.setCreditCode("91110000MAENTFULL01");
        user.setEntType("JOINT_STOCK");          // 股份有限公司（字典编码）
        user.setLegalPerson("法定代表人-赵法人");
        user.setLegalCertType("PASSPORT");        // 护照类型
        user.setLegalCertNo("E12345678");
        user.setLegalMobile("13700137000");
        user.setLegalCertBeginDate("20150615");
        user.setLegalCertEndDate("20350615");
        user.setCorpStatus("NORMAL");             // 正常经营
        user.setLegalCertPath("/ent/full_legal_cert.jpg");
        // 联系字段
        user.setContactPerson("法人联系人-刘经理");
        user.setPhone("021-88889999");
        user.setFax("021-88889998");
        user.setAddress("上海市浦东新区法人测试路888号");
        user.setPostalCode("200120");
        user.setEmail("ent_full@example.com");
        // 脱敏字段
        user.setPhoneMask("021-8****999");
        user.setPhoneSm("ENC_ENT_PHONE_001");
        user.setEmailMask("en****@example.com");
        user.setEmailSm("ENC_ENT_EMAIL_001");
        user.setLegalCertNoMask("E12****78");
        user.setLegalCertNoSm("ENC_ENT_LEGAL_001");
        user.setAddressMask("上海市浦东新区***");
        user.setAddressSm("ENC_ENT_ADDR_001");
        user.setLegalMobileMask("137****7000");
        user.setLegalMobileSm("ENC_ENT_LEGALMOB_FULL");
        // 同步字段
        user.setSyncTime(new Date());
        user.setCreateBy("test_ent_full");

        int result = xxgkUserMapper.insertXxgkUser(user);
        Assert.assertEquals("插入应成功", 1, result);

        XxgkUser saved = xxgkUserMapper.selectXxgkUserById(user.getUserId());
        // 法人字段验证
        Assert.assertEquals("entName应一致", "法人完整字段测试股份有限公司", saved.getEntName());
        Assert.assertEquals("creditCode应一致", "91110000MAENTFULL01", saved.getCreditCode());
        Assert.assertEquals("entType应一致", "JOINT_STOCK", saved.getEntType());
        Assert.assertEquals("legalPerson应一致", "法定代表人-赵法人", saved.getLegalPerson());
        Assert.assertEquals("legalCertType应一致", "PASSPORT", saved.getLegalCertType());
        Assert.assertEquals("legalCertNoSm应一致", "ENC_ENT_LEGAL_001", saved.getLegalCertNoSm());
        Assert.assertEquals("legalMobileMask应一致", "137****7000", saved.getLegalMobileMask());
        Assert.assertEquals("legalCertBeginDate应一致", "20150615", saved.getLegalCertBeginDate());
        Assert.assertEquals("legalCertEndDate应一致", "20350615", saved.getLegalCertEndDate());
        Assert.assertEquals("corpStatus应一致", "NORMAL", saved.getCorpStatus());
        Assert.assertEquals("legalCertPath应一致", "/ent/full_legal_cert.jpg", saved.getLegalCertPath());
        // 联系字段验证
        Assert.assertEquals("contactPerson应一致", "法人联系人-刘经理", saved.getContactPerson());
        Assert.assertEquals("fax应一致", "021-88889998", saved.getFax());
        Assert.assertEquals("postalCode应一致", "200120", saved.getPostalCode());
        // 脱敏字段验证
        Assert.assertEquals("phoneMask应一致", "021-8****999", saved.getPhoneMask());
        Assert.assertEquals("phoneSm应一致", "ENC_ENT_PHONE_001", saved.getPhoneSm());
        Assert.assertEquals("emailMask应一致", "en****@example.com", saved.getEmailMask());
        Assert.assertEquals("legalCertNoMask应一致", "E12****78", saved.getLegalCertNoMask());

        System.out.println("法人完整字段(11项法人专用+4联系+5脱敏)专项覆盖测试通过");
    }

    /**
     * 测试自然人证件与教育工作字段专项覆盖
     * 覆盖：idCardType/certEffDate/certExpDate/userRealLvl/userBirthday/userSex/
     *       userEdu/userAlipay/userWeixin/userHomeAddress/userLifeAddress/userWork/
     *       userSsiNo/userSsiLocation/idCardPhotoFront/idCardPhotoBack
     */
    @Test
    public void testNaturalPersonCertAndEduFields() {
        XxgkUser user = new XxgkUser();
        user.setAuthUserId("SSO_NAT_CERT_" + System.currentTimeMillis());
        user.setAuthUserKey("KEY_NAT_CERT");
        user.setUserType("00");
        // 身份信息
        user.setNatureName("证件教育测试-钱测试");
        user.setIdCardType("PASSPORT");                        // 护照类型
        user.setIdCardNumber("G88886666");
        user.setCertEffDate("20190301");                       // 证件生效日期
        user.setCertExpDate("20290301");                       // 证件失效日期
        user.setUserRealLvl("L4");                             // 高实名等级
        // 个人属性
        user.setUserBirthday("19881225");
        user.setUserSex("女");
        user.setUserEdu("硕士研究生");
        // 网络身份
        user.setUserAlipay("alipay_cert_test");
        user.setUserWeixin("weixin_cert_test");
        // 地址与工作
        user.setUserHomeAddress("天津市河西区户籍地址测试");
        user.setUserLifeAddress("天津市南开区居住地址测试");
        user.setUserWork("天津证件教育测试研究院");
        user.setUserSsiNo("SSI_TJ_000999888");                 // 社保号
        user.setUserSsiLocation("天津");
        // 证件照
        user.setIdCardPhotoFront("/nat/passport_front_cert.jpg");
        user.setIdCardPhotoBack("/nat/passport_back_cert.jpg");
        // 联系
        user.setContactPerson("钱测试");
        user.setPhone("13600136000");
        user.setAddress("天津市和平区测试街道99号");
        user.setEmail("nat_cert@example.com");
        // 脱敏字段
        user.setIdCardNumberMask("G888****66");
        user.setIdCardNumberSm("ENC_NAT_IDCERT_001");
        user.setSyncTime(new Date());
        user.setCreateBy("test_nat_cert");

        int result = xxgkUserMapper.insertXxgkUser(user);
        Assert.assertEquals("插入应成功", 1, result);

        XxgkUser saved = xxgkUserMapper.selectXxgkUserById(user.getUserId());
        // 证件字段
        Assert.assertEquals("idCardType应一致(PASSPORT)", "PASSPORT", saved.getIdCardType());
        Assert.assertEquals("certEffDate应一致", "20190301", saved.getCertEffDate());
        Assert.assertEquals("certExpDate应一致", "20290301", saved.getCertExpDate());
        Assert.assertEquals("userRealLvl应一致(L4)", "L4", saved.getUserRealLvl());
        // 个人属性
        Assert.assertEquals("userBirthday应一致", "19881225", saved.getUserBirthday());
        Assert.assertEquals("userSex应一致(女)", "女", saved.getUserSex());
        Assert.assertEquals("userEdu应一致(硕士研究生)", "硕士研究生", saved.getUserEdu());
        // 网络身份
        Assert.assertEquals("userAlipay应一致", "alipay_cert_test", saved.getUserAlipay());
        Assert.assertEquals("userWeixin应一致", "weixin_cert_test", saved.getUserWeixin());
        // 地址与工作
        Assert.assertEquals("userHomeAddress应一致", "天津市河西区户籍地址测试", saved.getUserHomeAddress());
        Assert.assertEquals("userLifeAddress应一致", "天津市南开区居住地址测试", saved.getUserLifeAddress());
        Assert.assertEquals("userWork应一致", "天津证件教育测试研究院", saved.getUserWork());
        Assert.assertEquals("userSsiNo应一致", "SSI_TJ_000999888", saved.getUserSsiNo());
        Assert.assertEquals("userSsiLocation应一致", "天津", saved.getUserSsiLocation());
        // 证件照
        Assert.assertEquals("idCardPhotoFront应一致", "/nat/passport_front_cert.jpg", saved.getIdCardPhotoFront());
        Assert.assertEquals("idCardPhotoBack应一致", "/nat/passport_back_cert.jpg", saved.getIdCardPhotoBack());
        // 身份证脱敏
        Assert.assertEquals("idCardNumberMask应一致", "G888****66", saved.getIdCardNumberMask());
        Assert.assertEquals("idCardNumberSm应一致", "ENC_NAT_IDCERT_001", saved.getIdCardNumberSm());

        System.out.println("自然人证件+教育+工作(16项)专项覆盖测试通过");
    }

    /**
     * 测试用户唯一性约束
     */
    @Test(expected = Exception.class)
    public void testDuplicateAuthUserId() {
        String authUserId = "SSO_UNIQUE_" + System.currentTimeMillis();

        XxgkUser user1 = createNaturalPerson();
        user1.setAuthUserId(authUserId);
        user1.setAuthUserKey("KEY_UNIQUE_1");
        user1.setUserType("00");;
        user1.setCreateBy("test_unique");
        xxgkUserMapper.insertXxgkUser(user1);

        XxgkUser user2 = createLegalPerson();
        user2.setAuthUserId(authUserId);
        user2.setAuthUserKey("KEY_UNIQUE_2");
        user2.setUserType("01");
        user2.setCreateBy("test_unique");
        xxgkUserMapper.insertXxgkUser(user2);

        Assert.fail("应该抛出重复authUserId异常");
    }

    /**
     * 测试脱敏与加密字段存储
     */
    @Test
    public void testSensitiveFieldsStorage() {
        XxgkUser user = createNaturalPerson();
        user.setAuthUserId("SSO_SENS_" + System.currentTimeMillis());
        user.setAuthUserKey("KEY_SENS_001");
        user.setUserType("00");;
        user.setPhone("13800138000");
        user.setPhoneMask("138****8000");
        user.setPhoneSm("ENC_PHONE_001");
        user.setEmail("test@example.com");
        user.setEmailMask("te**@example.com");
        user.setEmailSm("ENC_EMAIL_001");
        user.setIdCardNumber("110101199001011234");
        user.setIdCardNumberMask("1101**********1234");
        user.setIdCardNumberSm("ENC_IDCARD_001");
        user.setAddress("北京市朝阳区测试街道1号");
        user.setAddressMask("北京市朝阳区***");
        user.setAddressSm("ENC_ADDRESS_001");
        user.setLegalCertNo("110101199001019999");
        user.setLegalCertNoMask("1101**********9999");
        user.setLegalCertNoSm("ENC_LEGAL_001");
        user.setCreateBy("test_sensitive");

        int result = xxgkUserMapper.insertXxgkUser(user);
        Assert.assertEquals("插入操作应该成功", 1, result);

        XxgkUser queried = xxgkUserMapper.selectXxgkUserById(user.getUserId());
        Assert.assertNotNull("查询结果不应为空", queried);
        // 20261128 改造：明文列不再持久化/映射，断言明文为 null 锁定改造效果
        Assert.assertNull("手机号明文不再持久化", queried.getPhone());
        Assert.assertNull("邮箱明文不再持久化", queried.getEmail());
        Assert.assertNull("身份证号明文不再持久化", queried.getIdCardNumber());
        Assert.assertEquals("手机号脱敏一致", "138****8000", queried.getPhoneMask());
        Assert.assertEquals("手机号加密一致", "ENC_PHONE_001", queried.getPhoneSm());

        System.out.println("脱敏与加密字段存储验证通过");
    }

    /**
     * 辅助方法：创建自然人测试数据
     */
    private XxgkUser createNaturalPerson() {
        XxgkUser user = new XxgkUser();
        user.setNatureName("张三");
        user.setUserType("00");;
        user.setIdCardType("ID_CARD");
        user.setIdCardNumber("110101199001011234");
        user.setCertEffDate("20200101");
        user.setCertExpDate("20400101");
        user.setUserRealLvl("L2");
        user.setUserBirthday("19900101");
        user.setUserSex("男");
        user.setUserEdu("本科");
        user.setUserAlipay("test_alipay");
        user.setUserWeixin("test_weixin");
        user.setUserHomeAddress("北京市海淀区户籍地址");
        user.setUserLifeAddress("北京市朝阳区居住地址");
        user.setUserWork("测试科技有限公司");
        user.setUserSsiNo("SSI00123456789");
        user.setUserSsiLocation("北京");
        user.setIdCardPhotoFront("/test/id_front.jpg");
        user.setIdCardPhotoBack("/test/id_back.jpg");
        user.setContactPerson("张三");
        user.setPhone("13800138000");
        user.setFax("010-12345678");
        user.setAddress("北京市朝阳区测试街道1号");
        user.setPostalCode("100000");
        user.setEmail("zhangsan@example.com");
        // 20261128 改造：明文列不再持久化，Mapper 测试直接构造 _mask/_sm 验证存储链路
        user.setIdCardNumberMask("1101**********1234");
        user.setIdCardNumberSm("ENC_NAT_ID_001");
        user.setPhoneMask("138****8000");
        user.setPhoneSm("ENC_NAT_PHONE_001");
        user.setEmailMask("zh****@example.com");
        user.setEmailSm("ENC_NAT_EMAIL_001");
        user.setAddressMask("北京市朝阳区***");
        user.setAddressSm("ENC_NAT_ADDR_001");
        user.setSyncTime(new Date());
        return user;
    }

    /**
     * 辅助方法：创建法人/组织测试数据
     */
    private XxgkUser createLegalPerson() {
        XxgkUser user = new XxgkUser();
        user.setEntName("测试科技有限公司");
        user.setUserType("01");;
        user.setCreditCode("91110000MA1234567X");
        user.setEntType("有限责任公司");
        user.setLegalPerson("王五");
        user.setLegalCertType("身份证");
        user.setLegalCertNo("110101198505059999");
        user.setLegalMobile("13900139000");
        user.setLegalCertBeginDate("20180101");
        user.setLegalCertEndDate("20380101");
        user.setCorpStatus("ACTIVE");
        user.setLegalCertPath("/test/legal_cert.jpg");
        user.setContactPerson("王五");
        user.setPhone("010-87654321");
        user.setFax("010-87654321");
        user.setAddress("上海市浦东新区测试路100号");
        user.setPostalCode("200000");
        user.setEmail("ent@example.com");
        // 20261128 改造：明文列不再持久化，构造 _mask/_sm 验证存储链路
        user.setLegalCertNoMask("1101**********9999");
        user.setLegalCertNoSm("ENC_ENT_LEGAL_001");
        user.setLegalMobileMask("139****9000");
        user.setLegalMobileSm("ENC_ENT_LEGALMOB_001");
        user.setPhoneMask("010-8****321");
        user.setPhoneSm("ENC_ENT_PHONE_001");
        user.setEmailMask("en****@example.com");
        user.setEmailSm("ENC_ENT_EMAIL_001");
        user.setAddressMask("上海市浦东新区***");
        user.setAddressSm("ENC_ENT_ADDR_001");
        user.setSyncTime(new Date());
        return user;
    }
}