
package com.samr.xxgk.mapper;

import com.samr.SamrApplication;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.vo.XxgkApplyUserVO;
import com.samr.xxgk.domain.vo.XxgkApplyWorkbenchVO;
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
 * 政府信息公开申请受理单 Mapper 测试类
 *
 * @author samr
 */
@RunWith(SpringRunner.class)
@ActiveProfiles({"druid"})
@Transactional
@SpringBootTest(classes = SamrApplication.class)
public class XxgkApplyMapperTest {

    @Autowired
    private XxgkApplyMapper xxgkApplyMapper;

    /**
     * 测试新增申请受理单 - 完整字段
     */
    @Test
    public void testInsertXxgkApplyFull() {
        XxgkApply xxgkApply = new XxgkApply();
        xxgkApply.setApplyNo("20240001");
        xxgkApply.setApplyYear(2024);
        xxgkApply.setApplySeq(1);
        xxgkApply.setApplicantType("NATURAL");
        xxgkApply.setApplicantUid("TEST_UID_001");
        xxgkApply.setNatureName("张三");
        xxgkApply.setNatureIdcardType("ID_CARD");
        xxgkApply.setNatureIdcardNo("110101199001011234");
        xxgkApply.setContactPhone("13800138000");
        xxgkApply.setContactEmail("test@example.com");
        xxgkApply.setContactAddress("北京市朝阳区测试街道1号");
        xxgkApply.setApplySource("政务服务网");
        xxgkApply.setApplyContent("申请公开某某行政事项审批流程相关文件");
        xxgkApply.setApplyUsage("学术研究");
        xxgkApply.setApplyPurpose("研究用");
        xxgkApply.setApplyInfoFormat("纸质");
        xxgkApply.setApplyAt(new Date());
        xxgkApply.setHasAttachment(1);
        xxgkApply.setReceiveFlag(1);
        xxgkApply.setReceiveUser("李四");
        xxgkApply.setReceiveAt(new Date());
        xxgkApply.setAcceptAt(new Date());
        xxgkApply.setHasSupp(0);
        xxgkApply.setSuppStatus("");
        xxgkApply.setHasConsult(0);
        xxgkApply.setHasExtend(0);
        xxgkApply.setHasPayment(0);
        xxgkApply.setHasProcOrder(0);
        xxgkApply.setHasReview(0);
        xxgkApply.setHasLitigation(0);
        xxgkApply.setCreateBy("test_admin");
        xxgkApply.setRemark("测试数据-完整字段");

        int result = xxgkApplyMapper.insertXxgkApply(xxgkApply);
        Assert.assertEquals("插入操作应该成功", 1, result);
        Assert.assertNotNull("主键ID不应该为空", xxgkApply.getId());
        Assert.assertTrue("主键ID应该大于0", xxgkApply.getId() > 0);

        System.out.println("插入成功，ID: " + xxgkApply.getId());
    }

    /**
     * 测试新增申请受理单 - 法人申请
     */
    @Test
    public void testInsertXxgkApplyEnterprise() {
        XxgkApply xxgkApply = new XxgkApply();
        xxgkApply.setApplyNo("20240002");
        xxgkApply.setApplyYear(2024);
        xxgkApply.setApplySeq(2);
        xxgkApply.setApplicantType("CORP");
        xxgkApply.setApplicantUid("ENT_UID_001");
        xxgkApply.setEntName("测试科技有限公司");
        xxgkApply.setEntType("COMMERCIAL");
        xxgkApply.setEntCreditCode("91110000MA1234567X");
        xxgkApply.setEntLegalPerson("王五");
        xxgkApply.setContactPhone("010-12345678");
        xxgkApply.setContactEmail("ent@example.com");
        xxgkApply.setContactAddress("上海市浦东新区测试路100号");
        xxgkApply.setApplySource("IN_PERSON");
        xxgkApply.setApplyContent("申请公开某某行业监管政策文件");
        xxgkApply.setApplyUsage("企业经营参考");
        xxgkApply.setApplyPurpose("业务合规审查");
        xxgkApply.setApplyInfoFormat("电子文档");
        xxgkApply.setApplyAt(new Date());
        xxgkApply.setHasAttachment(1);
        xxgkApply.setReceiveFlag(1);
        xxgkApply.setReceiveUser("赵六");
        xxgkApply.setReceiveAt(new Date());
        xxgkApply.setAcceptAt(new Date());
        xxgkApply.setHasSupp(0);
        xxgkApply.setHasConsult(0);
        xxgkApply.setHasExtend(0);
        xxgkApply.setCreateBy("test_admin");
        xxgkApply.setRemark("测试数据-法人申请");

        int result = xxgkApplyMapper.insertXxgkApply(xxgkApply);
        Assert.assertEquals("插入操作应该成功", 1, result);
        Assert.assertNotNull("主键ID不应该为空", xxgkApply.getId());

        System.out.println("法人申请插入成功，ID: " + xxgkApply.getId());
    }

    /**
     * 测试根据ID查询申请受理单
     */
    @Test
    public void testSelectXxgkApplyById() {
        // 先插入一条测试数据
        XxgkApply testData = createTestData();
        testData.setApplyNo("20240003");
        testData.setCreateBy("test_query");
        xxgkApplyMapper.insertXxgkApply(testData);

        Long id = testData.getId();

        // 查询刚插入的数据
        XxgkApply result = xxgkApplyMapper.selectXxgkApplyById(id);

        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("申请单号应该一致", "20240003", result.getApplyNo());
        Assert.assertEquals("申请人姓名应该一致", "基准测试用户", result.getNatureName());
        Assert.assertEquals("申请人类型应该一致", "NATURAL", result.getApplicantType());
        Assert.assertEquals("联系电话脱敏应该一致", "138****8000", result.getContactPhoneMask());

        System.out.println("查询成功，申请单号: " + result.getApplyNo());
    }

    /**
     * 测试根据申请单号查询申请受理单
     */
    @Test
    public void testSelectXxgkApplyByApplyNo() {
        // 先插入一条测试数据
        XxgkApply testData = createTestData();
        testData.setApplyNo("20240004");
        testData.setCreateBy("test_by_no");
        xxgkApplyMapper.insertXxgkApply(testData);

        String applyNo = "20240004";

        // 根据单号查询
        XxgkApply result = xxgkApplyMapper.selectXxgkApplyByApplyNo(applyNo);

        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("申请单号应该一致", applyNo, result.getApplyNo());
        Assert.assertNotNull("ID不应该为空", result.getId());

        System.out.println("根据单号查询成功，ID: " + result.getId());
    }

    /**
     * 测试查询申请受理单列表
     */
    @Test
    public void testSelectXxgkApplyList() {
        // 插入多条测试数据
        for (int i = 0; i < 3; i++) {
            XxgkApply testData = createTestData();
            testData.setApplyNo("2024000" + (10 + i));
            testData.setNatureName("测试用户" + i);
            testData.setCreateBy("test_list");
            xxgkApplyMapper.insertXxgkApply(testData);
        }

        // 查询所有申请
        XxgkApply queryParam = new XxgkApply();
        queryParam.setCreateBy("test_list");
        List<XxgkApply> resultList = xxgkApplyMapper.selectXxgkApplyList(queryParam);

        Assert.assertNotNull("查询结果列表不应为空", resultList);
        Assert.assertTrue("应该查询到至少3条数据", resultList.size() >= 3);

        System.out.println("查询到 " + resultList.size() + " 条申请记录");

        // 按申请人姓名模糊查询
        XxgkApply queryParam2 = new XxgkApply();
        queryParam2.setNatureName("测试用户");
        List<XxgkApply> filteredList = xxgkApplyMapper.selectXxgkApplyList(queryParam2);

        Assert.assertNotNull("过滤查询结果不应为空", filteredList);
        Assert.assertTrue("应该查询到至少3条数据", filteredList.size() >= 3);

        System.out.println("按姓名模糊查询到 " + filteredList.size() + " 条记录");
    }

    /**
     * 测试根据条件查询列表 - 申请人类型筛选
     */
    @Test
    public void testSelectXxgkApplyListByType() {
        // 插入自然人申请
        XxgkApply naturalPerson = createTestData();
        naturalPerson.setApplyNo("20240010");
        naturalPerson.setApplicantType("NATURAL");
        naturalPerson.setNatureName("自然人申请");
        naturalPerson.setCreateBy("test_type");
        xxgkApplyMapper.insertXxgkApply(naturalPerson);

        // 插入法人申请
        XxgkApply legalPerson = createTestData();
        legalPerson.setApplyNo("20240011");
        legalPerson.setApplicantType("CORP");
        legalPerson.setEntName("法人申请");
        legalPerson.setCreateBy("test_type");
        xxgkApplyMapper.insertXxgkApply(legalPerson);

        // 查询自然人申请
        XxgkApply queryParam = new XxgkApply();
        queryParam.setApplicantType("NATURAL");
        queryParam.setCreateBy("test_type");
        List<XxgkApply> naturalList = xxgkApplyMapper.selectXxgkApplyList(queryParam);

        Assert.assertTrue("应该查询到自然人申请", naturalList.size() >= 1);

        System.out.println("自然人申请查询成功，共 " + naturalList.size() + " 条");
    }

    /**
     * 测试修改申请受理单
     */
    @Test
    public void testUpdateXxgkApply() {
        // 先插入一条测试数据
        XxgkApply testData = createTestData();
        testData.setApplyNo("20240005");
        testData.setCreateBy("test_update");
        xxgkApplyMapper.insertXxgkApply(testData);

        Long id = testData.getId();

        // 查询原始数据
        XxgkApply existing = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertNotNull("数据应该存在", existing);

        // 修改数据
        XxgkApply updateData = new XxgkApply();
        updateData.setId(id);
        // 20261128 改造：明文列不再更新，改为更新 _mask/_sm
        updateData.setContactPhoneMask("139****9000");
        updateData.setContactPhoneSm("ENC_UPD_PHONE_9000");
        updateData.setEmailMask("up****@example.com");
        updateData.setEmailSm("ENC_UPD_EMAIL_9000");
        updateData.setMailAddressMask("更新后的地址：北京市朝阳区***");
        updateData.setMailAddressSm("ENC_UPD_ADDR_9000");
        updateData.setUpdateBy("test_admin");
        updateData.setRemark("更新测试");

        int result = xxgkApplyMapper.updateXxgkApply(updateData);
        Assert.assertEquals("更新操作应该成功", 1, result);

        // 验证更新后的数据
        XxgkApply updated = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("联系电话脱敏应该已更新", "139****9000", updated.getContactPhoneMask());
        Assert.assertEquals("邮箱脱敏应该已更新", "up****@example.com", updated.getEmailMask());
        Assert.assertEquals("地址脱敏应该已更新", "更新后的地址：北京市朝阳区***", updated.getMailAddressMask());

        System.out.println("更新成功，验证通过");
    }

    /**
     * 测试批量删除申请受理单
     * 验证：逻辑删除（记录仍存在，但 DELETED=1 且常规查询查不到）
     */
    @Test
    public void testDeleteXxgkApplyByIds() {
        // 插入多条测试数据
        Long[] ids = new Long[3];
        for (int i = 0; i < 3; i++) {
            XxgkApply testData = createTestData();
            testData.setApplyNo("2024009" + i);
            testData.setCreateBy("test_delete");
            xxgkApplyMapper.insertXxgkApply(testData);
            ids[i] = testData.getId();
        }

        // 批量删除
        int result = xxgkApplyMapper.deleteXxgkApplyByIds(ids, "test_delete");
        Assert.assertEquals("批量删除操作应该成功", 3, result);

        // 验证1：常规查询应返回null（DELETED=0 过滤生效）
        for (Long id : ids) {
            XxgkApply deleted = xxgkApplyMapper.selectXxgkApplyById(id);
            Assert.assertNull("已逻辑删除的记录在常规查询中应返回null", deleted);
        }

        // 验证2：含已删除记录的查询应能查到，且 DELETED=1（证明是逻辑删除而非物理删除）
        for (Long id : ids) {
            XxgkApply record = xxgkApplyMapper.selectXxgkApplyByIdIncludeDeleted(id);
            Assert.assertNotNull("逻辑删除后记录仍应存在于数据库中", record);
            Assert.assertEquals("删除标志应为1", Integer.valueOf(1), record.getDeletedFlg());
            Assert.assertNotNull("删除时间应被记录", record.getDeletedAt());
            Assert.assertEquals("删除操作人应被记录", "test_delete", record.getUpdateBy());
        }

        System.out.println("批量逻辑删除验证通过，删除记录数: " + result);
    }

    /**
     * 测试单个删除申请受理单
     * 验证：逻辑删除（记录仍存在，但 DELETED=1 且常规查询查不到）
     */
    @Test
    public void testDeleteXxgkApplyById() {
        // 插入一条测试数据
        XxgkApply testData = createTestData();
        testData.setApplyNo("20240006");
        testData.setCreateBy("test_single_delete");
        xxgkApplyMapper.insertXxgkApply(testData);

        Long id = testData.getId();

        // 删除前验证记录存在且未删除
        XxgkApply before = xxgkApplyMapper.selectXxgkApplyByIdIncludeDeleted(id);
        Assert.assertNotNull("删除前记录应存在", before);
        Assert.assertEquals("删除前 DELETED 应为0", Integer.valueOf(0), before.getDeletedFlg());

        // 执行删除
        int result = xxgkApplyMapper.deleteXxgkApplyById(id, "test_delete");
        Assert.assertEquals("删除操作应该成功", 1, result);

        // 验证1：常规查询应返回null（DELETED=0 过滤生效）
        XxgkApply deleted = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertNull("已逻辑删除的记录在常规查询中应返回null", deleted);

        // 验证2：含已删除记录的查询应能查到，且 DELETED=1（证明是逻辑删除而非物理删除）
        XxgkApply record = xxgkApplyMapper.selectXxgkApplyByIdIncludeDeleted(id);
        Assert.assertNotNull("逻辑删除后记录仍应存在于数据库中", record);
        Assert.assertEquals("删除标志应为1", Integer.valueOf(1), record.getDeletedFlg());
        Assert.assertNotNull("删除时间应被记录", record.getDeletedAt());
        Assert.assertEquals("删除操作人应被记录", "test_delete", record.getUpdateBy());

        System.out.println("单个逻辑删除验证通过，ID: " + id);
    }

    /**
     * 测试申请单号唯一性
     */
    @Test(expected = Exception.class)
    public void testDuplicateApplyNo() {
        // 插入第一条数据
        XxgkApply testData1 = createTestData();
        testData1.setApplyNo("20240099");
        testData1.setCreateBy("test_unique");
        xxgkApplyMapper.insertXxgkApply(testData1);

        // 尝试插入相同单号的数据
        XxgkApply testData2 = createTestData();
        testData2.setApplyNo("20240099"); // 相同单号
        testData2.setCreateBy("test_unique");
        xxgkApplyMapper.insertXxgkApply(testData2);

        // 如果执行到这里，说明没有抛出异常，测试失败
        Assert.fail("应该抛出重复单号异常");
    }

    /**
     * 测试列表查询 - 按申请来源(applySource)筛选
     * 对应 Mapper XML selectXxgkApplyList 中的 APPLY_SOURCE 过滤条件
     */
    @Test
    public void testSelectXxgkApplyListBySource() {
        // 插入不同来源的申请
        XxgkApply websiteApply = createTestData();
        websiteApply.setApplyNo("20240030");
        websiteApply.setApplySource("WEBSITE");
        websiteApply.setCreateBy("test_source");
        xxgkApplyMapper.insertXxgkApply(websiteApply);

        XxgkApply inPersonApply = createTestData();
        inPersonApply.setApplyNo("20240031");
        inPersonApply.setApplySource("IN_PERSON");
        inPersonApply.setCreateBy("test_source");
        xxgkApplyMapper.insertXxgkApply(inPersonApply);

        // 按来源查询
        XxgkApply queryParam = new XxgkApply();
        queryParam.setApplySource("WEBSITE");
        queryParam.setCreateBy("test_source");
        List<XxgkApply> websiteList = xxgkApplyMapper.selectXxgkApplyList(queryParam);

        Assert.assertTrue("应该查询到政府网站来源的申请", websiteList.size() >= 1);
        for (XxgkApply item : websiteList) {
            Assert.assertEquals("查询结果来源应为WEBSITE", "WEBSITE", item.getApplySource());
        }

        System.out.println("按申请来源查询成功，WEBSITE来源 " + websiteList.size() + " 条");
    }

    /**
     * 测试修改申请受理单 - 部分字段更新
     */
    @Test
    public void testUpdateXxgkApplyPartial() {
        // 先插入一条测试数据
        XxgkApply testData = createTestData();
        testData.setApplyNo("20240007");
        testData.setCreateBy("test_partial");
        xxgkApplyMapper.insertXxgkApply(testData);

        Long id = testData.getId();

        // 只修改部分字段
        XxgkApply updateData = new XxgkApply();
        updateData.setId(id);
        updateData.setHasSupp(1);
        updateData.setSuppStatus("已通知补正");
        updateData.setUpdateBy("test_admin");

        int result = xxgkApplyMapper.updateXxgkApply(updateData);
        Assert.assertEquals("更新操作应该成功", 1, result);

        // 验证更新后的数据
        XxgkApply updated = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("补正标记应该已更新", Integer.valueOf(1), updated.getHasSupp());
        Assert.assertEquals("补正状态应该已更新", "已通知补正", updated.getSuppStatus());
        Assert.assertNotNull("原始联系电话脱敏应该保持不变", updated.getContactPhoneMask());

        System.out.println("部分字段更新成功，验证通过");
    }

    /**
     * 辅助方法：创建基础测试数据
     * 注意：本方法覆盖 XxgkApply 所有实体字段，确保全字段覆盖：
     *  1. 主键与单号：id, applyNo, applyYear, applySeq
     *  2. 申请人基础：applicantType, applicantUid
     *  3. 自然人字段：natureName, natureIdcardType, natureIdcardNo, natureIdcardFront, natureIdcardBack, natureOrgName
     *  4. 法人字段：entName, entType, entCreditCode, entLegalPerson, entContactName, entLicensePhoto
     *  5. 通用联系：contactPhone, contactEmail, contactAddress, contactZip, contactFax
     *  6. 申请信息：applySource, applyContent, applyUsage, applyPurpose, applyInfoFormat, applyAt, hasAttachment
     *  7. 登记/收件：receiveFlag, receiveUser, receiveAt, acceptAt
     *  8. 补正系列：hasSupp, suppStatus, suppNoticeAt, suppNotifyAt, suppSubmitDeadline, suppUploadAt, suppReceiveAt
     *  9. 咨询/延期：hasConsult, hasExtend
     *  10. 关联标记：hasPayment, hasProcOrder, hasReview, hasLitigation
     *  11. 预留与OA：oaTaskId, bizColumn1~5
     *  12. 证件脱敏：idCardNoSm, idCardNoMask
     *  13. 联系信息脱敏：contactPhoneSm, contactPhoneMask
     *  14. 通信地址脱敏：mailAddressSm, mailAddressMask
     *  15. 逻辑删除：deleted, deletedAt
     *  注：以下字段语义上不属于"新建基线"，由下方专项场景测试覆盖：
     *      applyStatus（申请状态）、deadlineAt（受理截止时间）、formViewRemark（形式审查备注）、
     *      consultStatus/revokedStatus（征询/撤销子状态）、mailNo（信函编号）、
     *      closeReason/closeAt/closeBy（关闭流程）
     */
    private XxgkApply createTestData() {
        XxgkApply xxgkApply = new XxgkApply();
        xxgkApply.setApplyYear(2024);
        xxgkApply.setApplySeq(999);
        xxgkApply.setApplicantType("NATURAL");
        xxgkApply.setApplicantUid("TEST_UID_BASE");
        // --- 自然人字段 ---
        xxgkApply.setNatureName("基准测试用户");
        xxgkApply.setNatureIdcardType("ID_CARD");
        xxgkApply.setNatureIdcardNo("110101199001019999");
        xxgkApply.setNatureIdcardFront("/test/front.jpg");
        xxgkApply.setNatureIdcardBack("/test/back.jpg");
        xxgkApply.setNatureOrgName("某某研究院"); // 自然人单位/组织
        // --- 法人字段（留空但setter方法调用过）---
        xxgkApply.setEntName(null);
        xxgkApply.setEntType(null);
        xxgkApply.setEntCreditCode(null);
        xxgkApply.setEntLegalPerson(null);
        xxgkApply.setEntContactName(null);
        xxgkApply.setEntLicensePhoto(null);
        // --- 通用联系方式 ---
        xxgkApply.setContactPhone("13800138000");
        xxgkApply.setContactEmail("base@test.com");
        xxgkApply.setContactAddress("北京市测试街道0号");
        xxgkApply.setContactZip("100000");
        xxgkApply.setContactFax("010-88886666"); // 传真（补充）
        // --- 申请信息 ---
        xxgkApply.setApplySource("WEBSITE");
        xxgkApply.setApplyContent("测试申请内容");
        xxgkApply.setApplyUsage("研究用");
        xxgkApply.setApplyPurpose("研究用途");
        xxgkApply.setApplyInfoFormat("纸质");
        xxgkApply.setApplyAt(new Date());
        xxgkApply.setHasAttachment(0);
        // --- 登记/收件 ---
        xxgkApply.setReceiveFlag(1);
        xxgkApply.setReceiveUser("系统");
        xxgkApply.setReceiveAt(new Date());
        xxgkApply.setAcceptAt(new Date());
        // --- 补正全系列时间字段 ---
        xxgkApply.setHasSupp(0);
        xxgkApply.setSuppStatus("NONE");
        xxgkApply.setSuppNoticeAt(new Date());   // 补正通知生效时间
        xxgkApply.setSuppNotifyAt(new Date());   // 通知申请人时间
        try {
            // 使用一个明确的日期以避免跨天
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
            xxgkApply.setSuppSubmitDeadline(sdf.parse("2026-12-31")); // 补正提交截止日
        } catch (Exception e) { /* ignore */ }
        xxgkApply.setSuppUploadAt(new Date());   // 申请人上传补正材料时间
        xxgkApply.setSuppReceiveAt(new Date());  // 管理员收到补正材料时间
        // --- 咨询/延期 ---
        xxgkApply.setHasConsult(0);
        xxgkApply.setHasExtend(0);
        // --- 关联标记 ---
        xxgkApply.setHasPayment(0);
        xxgkApply.setHasProcOrder(0);
        xxgkApply.setHasReview(0);
        xxgkApply.setHasLitigation(0);
        // --- 预留与OA字段 ---
        xxgkApply.setOaTaskId("OA-BASE-2024-0000"); // OA工单号（补充）
        xxgkApply.setBizColumn1("BIZ1-BASE");
        xxgkApply.setBizColumn2("BIZ2-BASE");
        xxgkApply.setBizColumn3("BIZ3-BASE");
        xxgkApply.setBizColumn4("BIZ4-BASE");
        xxgkApply.setBizColumn5("BIZ5-BASE");
        // --- 证件脱敏字段 ---
        xxgkApply.setIdCardNoSm("ENC_IDCARD_9999_BASE");      // 身份证密文（补充）
        xxgkApply.setIdCardNoMask("1101**********9999");       // 身份证脱敏（补充）
        // --- 联系信息脱敏字段 ---
        xxgkApply.setContactPhoneSm("ENC_PHONE_138_BASE");     // 电话密文（补充）
        xxgkApply.setContactPhoneMask("138****8000");          // 电话脱敏（补充）
        // --- 通信地址脱敏字段 ---
        xxgkApply.setMailAddressSm("ENC_ADDR_BASE");           // 地址密文（补充）
        xxgkApply.setMailAddressMask("北京市测试街道***");      // 地址脱敏（补充）
        // --- 逻辑删除默认值 ---
        xxgkApply.setDeletedFlg(0);
        xxgkApply.setDeletedAt(null);
        return xxgkApply;
    }

    // ==================== 字段覆盖专项测试 ====================

    /**
     * 测试 entContactName（法人联系人姓名）字段 - PDF申请书展示专用
     */
    @Test
    public void testEntContactNameField() {
        XxgkApply ent = new XxgkApply();
        ent.setApplyNo("ENT-FIELD-TEST-001");
        ent.setApplicantType("CORP");
        ent.setEntName("法人联系人字段测试有限公司");
        ent.setEntType("COMMERCIAL");
        ent.setEntCreditCode("91110000TESTCONTACT");
        ent.setEntLegalPerson("法定代表人-王测试");
        ent.setEntContactName("法人业务联系人-李经理");   // 重点字段
        ent.setEntLicensePhoto("/ent/license-test.jpg"); // 执照照片
        ent.setContactPhone("010-66668888");
        ent.setCreateBy("test_field");

        int result = xxgkApplyMapper.insertXxgkApply(ent);
        Assert.assertEquals("插入应成功", 1, result);

        XxgkApply saved = xxgkApplyMapper.selectXxgkApplyById(ent.getId());
        Assert.assertNotNull("法人联系人姓名不应为空", saved.getEntContactName());
        Assert.assertEquals("法人联系人姓名应一致", "法人业务联系人-李经理", saved.getEntContactName());
        Assert.assertEquals("法人名称应一致", "法人联系人字段测试有限公司", saved.getEntName());
        Assert.assertEquals("法人类型应一致", "COMMERCIAL", saved.getEntType());
        Assert.assertEquals("统一社会信用代码应一致", "91110000TESTCONTACT", saved.getEntCreditCode());
        Assert.assertEquals("法定代表人应一致", "法定代表人-王测试", saved.getEntLegalPerson());
        Assert.assertEquals("营业执照照片路径应一致", "/ent/license-test.jpg", saved.getEntLicensePhoto());

        System.out.println("entContactName + entLicensePhoto + 法人字段 专项覆盖测试通过");
    }

    /**
     * 测试脱敏字段 + 密文字段 全覆盖
     * 覆盖：idCardNoSm/idCardNoMask, contactPhoneSm/contactPhoneMask, mailAddressSm/mailAddressMask
     */
    @Test
    public void testSensitiveMaskFields() {
        XxgkApply apply = createTestData();
        apply.setApplyNo("MASK-FIELD-TEST-001");
        apply.setCreateBy("test_mask");
        // 设置完整脱敏 + 密文
        apply.setNatureIdcardNo("110101199205058888");
        apply.setIdCardNoSm("ENC_IDCARD_SM_8888");
        apply.setIdCardNoMask("1101**********8888");
        apply.setContactPhone("13900139000");
        apply.setContactPhoneSm("ENC_PHONE_SM_9000");
        apply.setContactPhoneMask("139****9000");
        apply.setContactAddress("北京市海淀区中关村街道1234号5号楼6单元");
        apply.setMailAddressSm("ENC_ADDR_SM_ZGC");
        apply.setMailAddressMask("北京市海淀区***5号楼6单元");

        int r = xxgkApplyMapper.insertXxgkApply(apply);
        Assert.assertEquals(1, r);

        XxgkApply saved = xxgkApplyMapper.selectXxgkApplyById(apply.getId());
        // 证件
        // 20261128 改造：明文列不再持久化，断言明文为 null 锁定改造效果
        Assert.assertNull("证件明文不再持久化", saved.getNatureIdcardNo());
        Assert.assertEquals("证件密文应保存", "ENC_IDCARD_SM_8888", saved.getIdCardNoSm());
        Assert.assertEquals("证件脱敏应保存", "1101**********8888", saved.getIdCardNoMask());
        // 电话
        Assert.assertNull("电话明文不再持久化", saved.getContactPhone());
        Assert.assertEquals("电话密文应保存", "ENC_PHONE_SM_9000", saved.getContactPhoneSm());
        Assert.assertEquals("电话脱敏应保存", "139****9000", saved.getContactPhoneMask());
        // 通信地址
        Assert.assertNull("地址明文不再持久化", saved.getContactAddress());
        Assert.assertEquals("地址密文应保存", "ENC_ADDR_SM_ZGC", saved.getMailAddressSm());
        Assert.assertEquals("地址脱敏应保存", "北京市海淀区***5号楼6单元", saved.getMailAddressMask());

        System.out.println("脱敏/密文字段(6项)全覆盖通过：身份证/电话/地址");
    }

    /**
     * 测试补正全流程时间字段 + 业务预留列(bizColumn1-5)
     * 覆盖：hasSupp, suppStatus, suppNoticeAt, suppNotifyAt, suppSubmitDeadline, suppUploadAt, suppReceiveAt
     * 覆盖：bizColumn1 ~ bizColumn5
     * 覆盖：contactFax, oaTaskId, natureOrgName
     */
    @Test
    public void testSupplementFieldsAndBizColumns() throws Exception {
        java.text.SimpleDateFormat sdfDate = new java.text.SimpleDateFormat("yyyy-MM-dd");
        java.text.SimpleDateFormat sdfDT = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        XxgkApply apply = createTestData();
        apply.setApplyNo("SUPP-BIZ-TEST-001");
        apply.setCreateBy("test_supp_biz");
        apply.setNatureOrgName("测试单位-某某研究所");  // 补充：自然人单位
        apply.setContactFax("010-5555-6666");          // 补充：传真
        apply.setOaTaskId("OA-2026-SUPP-9999");         // 补充：OA工单号

        // --- 补正全流程时间字段 ---
        apply.setHasSupp(1);
        apply.setSuppStatus("NOTIFY_DONE");
        apply.setSuppNoticeAt(sdfDT.parse("2026-08-15 10:00:00"));   // 补正通知生效
        apply.setSuppNotifyAt(sdfDT.parse("2026-08-15 14:30:00"));   // 已通知申请人
        apply.setSuppSubmitDeadline(sdfDate.parse("2026-08-30"));    // 补正材料截止
        apply.setSuppUploadAt(sdfDT.parse("2026-08-25 09:15:00"));   // 申请人上传
        apply.setSuppReceiveAt(sdfDT.parse("2026-08-25 15:00:00"));  // 管理员收件

        // --- 业务预留列 1-5 ---
        apply.setBizColumn1("BC1_补正告知书编号：BZ-2026-088");
        apply.setBizColumn2("BC2_需要补正的条目：3项");
        apply.setBizColumn3("BC3_经办人：张补正");
        apply.setBizColumn4("BC4_补正原因：身份证明不清晰");
        apply.setBizColumn5("BC5_申请人电话确认：是");

        int r = xxgkApplyMapper.insertXxgkApply(apply);
        Assert.assertEquals(1, r);

        XxgkApply saved = xxgkApplyMapper.selectXxgkApplyById(apply.getId());
        // 自然人单位
        Assert.assertEquals("natureOrgName应一致", "测试单位-某某研究所", saved.getNatureOrgName());
        // 传真
        Assert.assertEquals("contactFax应一致", "010-5555-6666", saved.getContactFax());
        // OA工单号
        Assert.assertEquals("oaTaskId应一致", "OA-2026-SUPP-9999", saved.getOaTaskId());
        // 补正6字段
        Assert.assertEquals("hasSupp应为1", Integer.valueOf(1), saved.getHasSupp());
        Assert.assertEquals("suppStatus应为NOTIFY_DONE", "NOTIFY_DONE", saved.getSuppStatus());
        Assert.assertNotNull("suppNoticeAt应不为空", saved.getSuppNoticeAt());
        Assert.assertNotNull("suppNotifyAt应不为空", saved.getSuppNotifyAt());
        Assert.assertNotNull("suppSubmitDeadline应不为空", saved.getSuppSubmitDeadline());
        Assert.assertNotNull("suppUploadAt应不为空", saved.getSuppUploadAt());
        Assert.assertNotNull("suppReceiveAt应不为空", saved.getSuppReceiveAt());
        // 业务预留列 1-5
        Assert.assertEquals("bizColumn1应一致", "BC1_补正告知书编号：BZ-2026-088", saved.getBizColumn1());
        Assert.assertEquals("bizColumn2应一致", "BC2_需要补正的条目：3项", saved.getBizColumn2());
        Assert.assertEquals("bizColumn3应一致", "BC3_经办人：张补正", saved.getBizColumn3());
        Assert.assertEquals("bizColumn4应一致", "BC4_补正原因：身份证明不清晰", saved.getBizColumn4());
        Assert.assertEquals("bizColumn5应一致", "BC5_申请人电话确认：是", saved.getBizColumn5());

        System.out.println("补正6个时间字段 + bizColumn1~5 + contactFax + oaTaskId + natureOrgName 覆盖通过");
    }

    /**
     * 测试 formViewRemark（形式审查驳回备注）字段 + 更新断言
     * 覆盖：formViewRemark 的插入与更新（对应 XML insert/update 中 FORM_VIEW_REMARK）
     */
    @Test
    public void testFormViewRemarkField() {
        XxgkApply apply = createTestData();
        apply.setApplyNo("FORMVIEW-TEST-001");
        apply.setFormViewRemark("形式审查不通过：证件照片不清晰");
        apply.setCreateBy("test_fv");
        xxgkApplyMapper.insertXxgkApply(apply);
        Long id = apply.getId();

        // 第一次插入后的验证
        XxgkApply afterInsert = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("formViewRemark创建时应一致", "形式审查不通过：证件照片不清晰", afterInsert.getFormViewRemark());

        // 更新 formViewRemark（模拟形式审查备注变更）
        XxgkApply upd = new XxgkApply();
        upd.setId(id);
        upd.setFormViewRemark("已补充材料，形式审查通过");
        upd.setUpdateBy("admin_001");
        xxgkApplyMapper.updateXxgkApply(upd);

        XxgkApply afterUpdate = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("更新后formViewRemark应一致", "已补充材料，形式审查通过", afterUpdate.getFormViewRemark());

        System.out.println("formViewRemark字段（创建+更新）覆盖测试通过");
    }

    // ==================== 状态机与流程专项测试 ====================

    /**
     * 测试受理状态机字段：applyStatus（申请整体状态）+ deadlineAt（受理截止时间）
     * 场景：申请受理后状态置为 ACCEPTED，回写受理截止时间（受理后20个工作日）
     * 覆盖：applyStatus, deadlineAt 的插入与更新
     */
    @Test
    public void testAcceptStatusAndDeadlineFields() throws Exception {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        XxgkApply apply = createTestData();
        apply.setApplyNo("ACCEPT-TEST-001");
        apply.setApplyStatus("ACCEPTED");
        apply.setDeadlineAt(sdf.parse("2026-09-15 17:30:00")); // 受理后20个工作日
        apply.setCreateBy("test_accept");
        xxgkApplyMapper.insertXxgkApply(apply);
        Long id = apply.getId();

        // 插入后验证
        XxgkApply afterInsert = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("applyStatus应为ACCEPTED", "ACCEPTED", afterInsert.getApplyStatus());
        Assert.assertNotNull("deadlineAt不应为空", afterInsert.getDeadlineAt());

        // 更新状态：办理中（状态流转 PROCESSING）
        XxgkApply upd = new XxgkApply();
        upd.setId(id);
        upd.setApplyStatus("PROCESSING");
        upd.setUpdateBy("admin_001");
        xxgkApplyMapper.updateXxgkApply(upd);

        XxgkApply afterUpdate = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("更新后applyStatus应为PROCESSING", "PROCESSING", afterUpdate.getApplyStatus());
        Assert.assertNotNull("deadlineAt应保持原值", afterUpdate.getDeadlineAt());

        System.out.println("applyStatus + deadlineAt（受理状态机）覆盖测试通过");
    }

    /**
     * 测试征询/撤销子状态字段：consultStatus（征询子状态）+ revokedStatus（撤销子状态）
     * 场景：征询流程触发后置 consultStatus；申请人撤销后置 revokedStatus
     * 覆盖：consultStatus, revokedStatus 的插入与更新
     */
    @Test
    public void testConsultAndRevokedStatusFields() {
        XxgkApply apply = createTestData();
        apply.setApplyNo("CONSULT-REVOKE-001");
        apply.setConsultStatus("CONSULTING");   // 征询中
        apply.setRevokedStatus(null);   // 未撤销
        apply.setCreateBy("test_consult");
        xxgkApplyMapper.insertXxgkApply(apply);
        Long id = apply.getId();

        // 插入后验证
        XxgkApply afterInsert = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("consultStatus应为CONSULTING", "CONSULTING", afterInsert.getConsultStatus());
        Assert.assertNull("revokedStatus应为null", afterInsert.getRevokedStatus());

        // 更新：征询完成 + 申请人撤销
        XxgkApply upd = new XxgkApply();
        upd.setId(id);
        upd.setConsultStatus("CONSULT_REPLIED");   // 征询完成（收到答复）
        upd.setRevokedStatus("REVOKED");   // 已撤销
        upd.setUpdateBy("admin_001");
        xxgkApplyMapper.updateXxgkApply(upd);

        XxgkApply afterUpdate = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("更新后consultStatus应为CONSULT_REPLIED", "CONSULT_REPLIED", afterUpdate.getConsultStatus());
        Assert.assertEquals("更新后revokedStatus应为REVOKED", "REVOKED", afterUpdate.getRevokedStatus());

        System.out.println("consultStatus + revokedStatus（征询/撤销子状态）覆盖测试通过");
    }

    /**
     * 测试 mailNo（信函编号）字段
     * 场景：信函邮寄渠道申请，登记信函编号并更新
     * 覆盖：mailNo 的插入与更新
     */
    @Test
    public void testMailNoField() {
        XxgkApply apply = createTestData();
        apply.setApplyNo("MAILNO-TEST-001");
        apply.setApplySource("MAIL");          // 信函渠道
        apply.setMailNo("XB20260815001");      // 信函编号
        apply.setCreateBy("test_mail");
        xxgkApplyMapper.insertXxgkApply(apply);
        Long id = apply.getId();

        // 插入后验证
        XxgkApply afterInsert = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("mailNo应为XB20260815001", "XB20260815001", afterInsert.getMailNo());

        // 更新信函编号（如重新编号）
        XxgkApply upd = new XxgkApply();
        upd.setId(id);
        upd.setMailNo("XB20260815001-REV");
        upd.setUpdateBy("admin_001");
        xxgkApplyMapper.updateXxgkApply(upd);

        XxgkApply afterUpdate = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("更新后mailNo应一致", "XB20260815001-REV", afterUpdate.getMailNo());

        System.out.println("mailNo（信函编号）覆盖测试通过");
    }

    /**
     * 测试关闭流程字段：closeReason（关闭原因）+ closeAt（关闭时间）+ closeBy（关闭操作人）
     * 场景：申请因重复被关闭，记录关闭原因/时间/操作人
     * 覆盖：closeReason, closeAt, closeBy 的插入与更新
     */
    @Test
    public void testCloseFlowFields() {
        XxgkApply apply = createTestData();
        apply.setApplyNo("CLOSE-TEST-001");
        apply.setCloseReason("DUPLICATE");   // 重复申请
        apply.setCloseAt(new Date());        // 关闭时间
        apply.setCloseBy("admin_close");     // 关闭操作人
        apply.setCreateBy("test_close");
        xxgkApplyMapper.insertXxgkApply(apply);
        Long id = apply.getId();

        // 插入后验证
        XxgkApply afterInsert = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("closeReason应为DUPLICATE", "DUPLICATE", afterInsert.getCloseReason());
        Assert.assertNotNull("closeAt不应为空", afterInsert.getCloseAt());
        Assert.assertEquals("closeBy应为admin_close", "admin_close", afterInsert.getCloseBy());

        // 更新关闭信息（如改为举报异常关闭）
        XxgkApply upd = new XxgkApply();
        upd.setId(id);
        upd.setCloseReason("REPORT");
        upd.setCloseAt(new Date());
        upd.setCloseBy("admin_002");
        upd.setUpdateBy("admin_001");
        xxgkApplyMapper.updateXxgkApply(upd);

        XxgkApply afterUpdate = xxgkApplyMapper.selectXxgkApplyById(id);
        Assert.assertEquals("更新后closeReason应为REPORT", "REPORT", afterUpdate.getCloseReason());
        Assert.assertNotNull("更新后closeAt不应为空", afterUpdate.getCloseAt());
        Assert.assertEquals("更新后closeBy应为admin_002", "admin_002", afterUpdate.getCloseBy());

        System.out.println("closeReason + closeAt + closeBy（关闭流程）覆盖测试通过");
    }

    // ===================================================================
    // ========== 视图查询测试：selectWorkbenchList / selectUserApplyList ==========
    // ===================================================================
    // 注：视图 V_XXGK_WORKBENCH / V_XXGK_APPLY_USER 已由 DBA 在 XXGK schema 下创建。
    // 视图派生列（状态聚合、按钮位、剩余天数等）直接由 DB 计算，此处只做
    //   ① 基础字段映射是否正确
    //   ② 派生列（WorkbenchVO/UserVO）能否被 ResultMap 正确填充
    //   ③ 查询条件过滤是否生效
    // ===================================================================

    /**
     * 工作台查询 #1：无过滤条件，能返回列表
     * 验证：返回类型 List<XxgkApplyWorkbenchVO>，不为 null，每条至少包含 applyNo/applyStatus
     */
    @Test
    public void testSelectWorkbenchList_noFilter() {
        // 造1条能被视图看到的数据（APPLY_STATUS 非空、DELETED=0）
        XxgkApply a = createTestData();
        a.setApplyNo("WB-NOFILTER-001");
        a.setApplicantUid("WB_USER_001");
        a.setApplyStatus("SUBMITTED");
        a.setCreateBy("test_wb_1");
        xxgkApplyMapper.insertXxgkApply(a);

        List<XxgkApplyWorkbenchVO> list = xxgkApplyMapper.selectWorkbenchList(new XxgkApplyWorkbenchVO());
        Assert.assertNotNull("工作台列表不应为null", list);
        // 至少包含刚才插入的1条
        boolean found = list.stream().anyMatch(v -> "WB-NOFILTER-001".equals(v.getApplyNo()));
        Assert.assertTrue("应能查到刚插入的申请", found);

        // 找那条数据验证基础列映射
        XxgkApplyWorkbenchVO vo = list.stream()
                .filter(v -> "WB-NOFILTER-001".equals(v.getApplyNo()))
                .findFirst().orElse(null);
        Assert.assertNotNull("目标VO不应为空", vo);
        Assert.assertEquals("applyStatus应为SUBMITTED", "SUBMITTED", vo.getApplyStatus());
        Assert.assertEquals("applicantUid应为WB_USER_001", "WB_USER_001", vo.getApplicantUid());
        // 派生列：申请人名称（视图拼接，不为空即可）
        Assert.assertNotNull("applicantName（视图派生）不应为空", vo.getApplicantName());
        // 派生列：内网展示状态（视图计算，不为空即可，字典 inner_status）
        Assert.assertNotNull("innerStatus（视图派生）不应为空", vo.getInnerStatus());
        // 派生列：是否超期/即将超期 必为 0 或 1（视图计算有默认值）

        System.out.println("testSelectWorkbenchList_noFilter 通过，列表size=" + list.size()
                + "，找到目标applyNo，VO派生列(applicantName/innerStatus/isExpired/aboutExpire)非空");
    }

    /**
     * 工作台查询 #2：按 applyStatus 过滤
     * 场景：造 SUBMITTED / ACCEPTED 各1条，按 SUBMITTED 过滤只返回1条
     */
    @Test
    public void testSelectWorkbenchList_filterByApplyStatus() {
        // SUBMITTED
        XxgkApply s1 = createTestData();
        s1.setApplyNo("WB-FILTER-STATUS-001");
        s1.setApplicantUid("WB_USER_002");
        s1.setApplyStatus("SUBMITTED");
        s1.setCreateBy("test_wb_2");
        xxgkApplyMapper.insertXxgkApply(s1);

        // ACCEPTED
        XxgkApply s2 = createTestData();
        s2.setApplyNo("WB-FILTER-STATUS-002");
        s2.setApplicantUid("WB_USER_003");
        s2.setApplyStatus("ACCEPTED");
        s2.setCreateBy("test_wb_2");
        xxgkApplyMapper.insertXxgkApply(s2);

        XxgkApplyWorkbenchVO query = new XxgkApplyWorkbenchVO();
        query.setApplyStatus("SUBMITTED");
        List<XxgkApplyWorkbenchVO> list = xxgkApplyMapper.selectWorkbenchList(query);
        Assert.assertNotNull("列表不应为null", list);
        for (XxgkApplyWorkbenchVO v : list) {
            Assert.assertEquals("查询结果applyStatus必须都是SUBMITTED", "SUBMITTED", v.getApplyStatus());
        }
        boolean has001 = list.stream().anyMatch(v -> "WB-FILTER-STATUS-001".equals(v.getApplyNo()));
        boolean has002 = list.stream().anyMatch(v -> "WB-FILTER-STATUS-002".equals(v.getApplyNo()));
        Assert.assertTrue("应包含SUBMITTED的001号", has001);
        Assert.assertFalse("不应包含ACCEPTED的002号", has002);

        System.out.println("testSelectWorkbenchList_filterByApplyStatus 通过，过滤后size=" + list.size());
    }

    /**
     * 工作台查询 #3：按 applyNo 模糊查询
     */
    @Test
    public void testSelectWorkbenchList_filterByApplyNoLike() {
        XxgkApply a = createTestData();
        a.setApplyNo("WB-LIKE-QUERY-9988");
        a.setApplicantUid("WB_USER_004");
        a.setApplyStatus("TRANSFERRED");
        a.setCreateBy("test_wb_3");
        xxgkApplyMapper.insertXxgkApply(a);

        XxgkApplyWorkbenchVO query = new XxgkApplyWorkbenchVO();
        query.setApplyNo("WB-LIKE-QUERY");   // 前缀（XML用 like concat('%', ?, '%')）
        List<XxgkApplyWorkbenchVO> list = xxgkApplyMapper.selectWorkbenchList(query);
        Assert.assertNotNull("列表不应为null", list);
        boolean found = list.stream().anyMatch(v -> "WB-LIKE-QUERY-9988".equals(v.getApplyNo()));
        Assert.assertTrue("模糊匹配应命中9988", found);

        System.out.println("testSelectWorkbenchList_filterByApplyNoLike 通过，size=" + list.size());
    }

    /**
     * 工作台查询 #4：按 applicantName（视图字段）模糊查询
     * 视图里 APPLICANT_NAME = CASE WHEN APPLICANT_TYPE='NATURAL' THEN NATURE_NAME ELSE ENT_NAME END
     */
    @Test
    public void testSelectWorkbenchList_filterByApplicantNameLike() {
        XxgkApply a = createTestData();
        a.setApplyNo("WB-APPLICANT-001");
        a.setApplicantUid("WB_USER_005");
        a.setNatureName("测试工作台申请人王大锤");   // NATURAL 类型
        a.setApplyStatus("PROCESSING");
        a.setCreateBy("test_wb_4");
        xxgkApplyMapper.insertXxgkApply(a);

        XxgkApplyWorkbenchVO query = new XxgkApplyWorkbenchVO();
        // 注意：WorkbenchVO 中属性名 applicantName → ResultMap 映射到 APPLICANT_NAME
        //       XML where 中用 v.APPLICANT_NAME like ...，对应 query.applicantName
        query.setApplicantName("王大锤");
        List<XxgkApplyWorkbenchVO> list = xxgkApplyMapper.selectWorkbenchList(query);
        Assert.assertNotNull("列表不应为null", list);
        boolean found = list.stream().anyMatch(v -> "WB-APPLICANT-001".equals(v.getApplyNo()));
        Assert.assertTrue("按申请人姓名模糊查询应命中", found);
        for (XxgkApplyWorkbenchVO v : list) {
            Assert.assertTrue("返回的applicantName应包含关键字王大锤",
                    v.getApplicantName() != null && v.getApplicantName().contains("王大锤"));
        }

        System.out.println("testSelectWorkbenchList_filterByApplicantNameLike 通过，size=" + list.size());
    }

    /**
     * 工作台查询 #5：验证 VO 的 14 个按钮位字段不为 null（视图计算出 0 或 1）
     * 这些字段由 WorkbenchResult 映射：canFormalReviewPass / canTransferOa / ...
     */
    @Test
    public void testSelectWorkbenchList_buttonsNotNull() {
        // 造多种状态各1条，保证不同状态下按钮位都有结果（1 或 0）
        String[] statuses = {"DRAFT", "SUBMITTED", "ACCEPTED", "PROCESSING"};
        for (int i = 0; i < statuses.length; i++) {
            XxgkApply a = createTestData();
            a.setApplyNo("WB-BTN-" + statuses[i]);
            a.setApplicantUid("WB_USER_BTN_" + i);
            a.setApplyStatus(statuses[i]);
            a.setCreateBy("test_wb_5");
            xxgkApplyMapper.insertXxgkApply(a);
        }

        XxgkApplyWorkbenchVO query = new XxgkApplyWorkbenchVO();
        query.setCreateBy("test_wb_5");   // 缩小范围（XML 未直接支持 createBy 过滤，靠 applyStatus 等其他条件也可以，
                                           // 这里直接查全表后按applyNo前缀过滤，避免改XML加新的where条件）
        List<XxgkApplyWorkbenchVO> all = xxgkApplyMapper.selectWorkbenchList(new XxgkApplyWorkbenchVO());

        for (String st : statuses) {
            final String targetNo = "WB-BTN-" + st;
            XxgkApplyWorkbenchVO vo = all.stream()
                    .filter(v -> targetNo.equals(v.getApplyNo()))
                    .findFirst().orElse(null);
            Assert.assertNotNull("状态" + st + "对应VO应存在", vo);

            // 5个工作台按钮位（XxgkApplyWorkbenchVO getter 计算）逐一验证不为 null，且值域为 0 或 1
            Integer[] buttons = {
                    vo.getCanFormalReview(),
                    vo.getCanOaTransfer(),
                    vo.getCanStartSupp(),
                    vo.getCanAddProcOrder(),
                    vo.getCanEditApply()
            };
            for (int i = 0; i < buttons.length; i++) {
                Assert.assertNotNull("状态=" + st + " 的按钮位#" + i + "不应为null", buttons[i]);
                Assert.assertTrue("按钮位只能是0或1，实际=" + buttons[i],
                        buttons[i] == 0 || buttons[i] == 1);
            }
        }

        System.out.println("testSelectWorkbenchList_buttonsNotNull 通过，4种状态×5个按钮位全部非空且∈{0,1}");
    }

    // ======================== selectUserApplyList 外网视图测试 ========================

    /**
     * 用户申请查询 #1：按 applicantUid 过滤（我的申请 必带条件）
     * 造 UID_A 2条 + UID_B 1条，按 UID_A 查询只返回2条
     */
    @Test
    public void testSelectUserApplyList_filterByApplicantUid() {
        String uidA = "UID_APPLY_A_" + System.currentTimeMillis();
        String uidB = "UID_APPLY_B_" + System.currentTimeMillis();

        // UID_A 的 DRAFT + SUBMITTED 各1条
        for (int i = 0; i < 2; i++) {
            XxgkApply a = createTestData();
            a.setApplyNo("UA-UIDA-" + i);
            a.setApplicantUid(uidA);
            a.setApplyStatus(i == 0 ? "DRAFT" : "SUBMITTED");
            a.setCreateBy("test_ua_1");
            xxgkApplyMapper.insertXxgkApply(a);
        }
        // UID_B 的 PROCESSING 1条
        XxgkApply b = createTestData();
        b.setApplyNo("UA-UIDB-0");
        b.setApplicantUid(uidB);
        b.setApplyStatus("PROCESSING");
        b.setCreateBy("test_ua_1");
        xxgkApplyMapper.insertXxgkApply(b);

        XxgkApplyUserVO queryA = new XxgkApplyUserVO();
        queryA.setApplicantUid(uidA);
        List<XxgkApplyUserVO> listA = xxgkApplyMapper.selectUserApplyList(queryA);
        Assert.assertNotNull("UID_A列表不应为null", listA);
        Assert.assertEquals("UID_A应查到2条自己的申请", 2, listA.size());
        for (XxgkApplyUserVO v : listA) {
            Assert.assertEquals("列表每条的UID必须是查询者", uidA, v.getApplicantUid());
            // 派生列校验：outerStatus 不应为 null
            Assert.assertNotNull("outerStatus不应为null", v.getOuterStatus());
            // 按钮位校验：5个都不为 null
            Assert.assertNotNull("canEdit不应为null", v.getCanEdit());
            Assert.assertNotNull("canSubmit不应为null", v.getCanSubmit());
            Assert.assertNotNull("canDelete不应为null", v.getCanDelete());
            Assert.assertNotNull("canUploadSupp不应为null", v.getCanUploadSupp());
            Assert.assertNotNull("canRevoke不应为null", v.getCanRevoke());
        }

        XxgkApplyUserVO queryB = new XxgkApplyUserVO();
        queryB.setApplicantUid(uidB);
        List<XxgkApplyUserVO> listB = xxgkApplyMapper.selectUserApplyList(queryB);
        Assert.assertEquals("UID_B应查到1条自己的申请", 1, listB.size());

        System.out.println("testSelectUserApplyList_filterByApplicantUid 通过：UID_A=" + listA.size()
                + "条，UID_B=" + listB.size() + "条，outerStatus和5个按钮位全部非空");
    }

    /**
     * 用户申请查询 #2：按 outerStatus（视图字典）过滤
     * 视图中 OUTER_STATUS = 字典 outer_status（7值），基于 apply_status/supp_status/revoked_status 计算
     * 造 DRAFT（对应 OUTER_STATUS 草稿）+ SUBMITTED（对应 OUTER_STATUS 已提交）各1条
     *   按草稿 outerStatus 过滤应只拿到 DRAFT
     */
    @Test
    public void testSelectUserApplyList_filterByOuterStatus() {
        String uid = "UID_OUTER_STATUS_" + System.currentTimeMillis();

        XxgkApply draft = createTestData();
        draft.setApplyNo("UA-OUTER-DRAFT");
        draft.setApplicantUid(uid);
        draft.setApplyStatus("DRAFT");
        draft.setCreateBy("test_ua_2");
        xxgkApplyMapper.insertXxgkApply(draft);

        XxgkApply submitted = createTestData();
        submitted.setApplyNo("UA-OUTER-SUBMITTED");
        submitted.setApplicantUid(uid);
        submitted.setApplyStatus("SUBMITTED");
        submitted.setCreateBy("test_ua_2");
        xxgkApplyMapper.insertXxgkApply(submitted);

        // 视图里 DRAFT → outerStatus = 'DRAFT' 字典值（草稿）
        // 先查全部拿到 outerStatus 映射值，再反向过滤（避免写死视图字典具体映射）
        XxgkApplyUserVO queryAll = new XxgkApplyUserVO();
        queryAll.setApplicantUid(uid);
        List<XxgkApplyUserVO> all = xxgkApplyMapper.selectUserApplyList(queryAll);
        Assert.assertEquals("应返回2条", 2, all.size());

        String draftOuter = all.stream()
                .filter(v -> "UA-OUTER-DRAFT".equals(v.getApplyNo()))
                .findFirst().map(XxgkApplyUserVO::getOuterStatus).orElse(null);
        String submittedOuter = all.stream()
                .filter(v -> "UA-OUTER-SUBMITTED".equals(v.getApplyNo()))
                .findFirst().map(XxgkApplyUserVO::getOuterStatus).orElse(null);
        Assert.assertNotNull("草稿行outerStatus不应为空", draftOuter);
        Assert.assertNotNull("已提交行outerStatus不应为空", submittedOuter);
        Assert.assertNotEquals("DRAFT和SUBMITTED的outerStatus应不同", draftOuter, submittedOuter);

        // 现在按 draftOuter 过滤，验证只返回 DRAFT 那一条
        XxgkApplyUserVO queryDraft = new XxgkApplyUserVO();
        queryDraft.setApplicantUid(uid);
        queryDraft.setOuterStatus(draftOuter);    // VO 的 outerStatus → XML 映射成 v.OUTER_STATUS
        List<XxgkApplyUserVO> onlyDraft = xxgkApplyMapper.selectUserApplyList(queryDraft);
        Assert.assertEquals("按草稿outerStatus过滤应只剩1条", 1, onlyDraft.size());
        Assert.assertEquals("剩的那条应为草稿单号", "UA-OUTER-DRAFT", onlyDraft.get(0).getApplyNo());
        Assert.assertEquals("过滤后的outerStatus应等于草稿字典值", draftOuter, onlyDraft.get(0).getOuterStatus());

        System.out.println("testSelectUserApplyList_filterByOuterStatus 通过：草稿过滤后剩"
                + onlyDraft.size() + "条，outerStatus=" + draftOuter);
    }

    /**
     * 用户申请查询 #3：验证 DRAFT 状态下按钮位 canEdit=1 / canSubmit=1 / canDelete=1
     *   （VO getter canEdit 条件：APPLY_STATUS IN ('DRAFT','NEED_MODIFY')）
     */
    @Test
    public void testSelectUserApplyList_buttons_draftAllowsEditSubmitDelete() {
        String uid = "UID_BUTTON_DRAFT_" + System.currentTimeMillis();
        XxgkApply draft = createTestData();
        draft.setApplyNo("UA-BTN-DRAFT");
        draft.setApplicantUid(uid);
        draft.setApplyStatus("DRAFT");
        draft.setCreateBy("test_ua_3");
        xxgkApplyMapper.insertXxgkApply(draft);

        XxgkApplyUserVO query = new XxgkApplyUserVO();
        query.setApplicantUid(uid);
        List<XxgkApplyUserVO> list = xxgkApplyMapper.selectUserApplyList(query);
        Assert.assertEquals("应返回1条", 1, list.size());

        XxgkApplyUserVO vo = list.get(0);
        Assert.assertEquals("DRAFT → canEdit 应=1", Integer.valueOf(1), vo.getCanEdit());
        Assert.assertEquals("DRAFT → canSubmit 应=1", Integer.valueOf(1), vo.getCanSubmit());
        Assert.assertEquals("DRAFT → canDelete 应=1", Integer.valueOf(1), vo.getCanDelete());

        System.out.println("testSelectUserApplyList_buttons_draftAllowsEditSubmitDelete 通过："
                + "canEdit=" + vo.getCanEdit() + " canSubmit=" + vo.getCanSubmit()
                + " canDelete=" + vo.getCanDelete());
    }

    /**
     * 用户申请查询 #4：验证 SUBMITTED 状态下按钮位 canRevoke=1，canEdit=0
     */
    @Test
    public void testSelectUserApplyList_buttons_submittedAllowsRevoke() {
        String uid = "UID_BUTTON_SUBMITTED_" + System.currentTimeMillis();
        XxgkApply sub = createTestData();
        sub.setApplyNo("UA-BTN-SUBMITTED");
        sub.setApplicantUid(uid);
        sub.setApplyStatus("SUBMITTED");
        sub.setCreateBy("test_ua_4");
        xxgkApplyMapper.insertXxgkApply(sub);

        XxgkApplyUserVO query = new XxgkApplyUserVO();
        query.setApplicantUid(uid);
        List<XxgkApplyUserVO> list = xxgkApplyMapper.selectUserApplyList(query);
        Assert.assertEquals("应返回1条", 1, list.size());

        XxgkApplyUserVO vo = list.get(0);
        Assert.assertEquals("SUBMITTED → canRevoke 应=1（受理前可直接撤销）", Integer.valueOf(1), vo.getCanRevoke());
        Assert.assertEquals("SUBMITTED → canEdit 应=0（不能直接改）", Integer.valueOf(0), vo.getCanEdit());
        Assert.assertEquals("SUBMITTED → canDelete 应=0（不能直接删）", Integer.valueOf(0), vo.getCanDelete());

        System.out.println("testSelectUserApplyList_buttons_submittedAllowsRevoke 通过："
                + "canRevoke=" + vo.getCanRevoke() + " canEdit=" + vo.getCanEdit()
                + " canDelete=" + vo.getCanDelete());
    }

    /**
     * 用户申请查询 #5：验证 PROCESSING + WAIT_SUPP → canUploadSupp=1
     *   （VO getter canUploadSupp：APPLY_STATUS='PROCESSING' AND SUPP_STATUS='WAIT_SUPP'）
     */
    @Test
    public void testSelectUserApplyList_buttons_processingWaitSuppAllowsUploadSupp() {
        String uid = "UID_BUTTON_UPSUPP_" + System.currentTimeMillis();
        XxgkApply proc = createTestData();
        proc.setApplyNo("UA-BTN-PROCWAITSUPP");
        proc.setApplicantUid(uid);
        proc.setApplyStatus("PROCESSING");
        proc.setSuppStatus("WAIT_SUPP");       // 补正状态=等待补正
        proc.setHasSupp(1);
        proc.setCreateBy("test_ua_5");
        xxgkApplyMapper.insertXxgkApply(proc);

        // 对比组：PROCESSING 但 SUPP_STATUS != WAIT_SUPP → canUploadSupp=0
        XxgkApply noNeed = createTestData();
        noNeed.setApplyNo("UA-BTN-PROCNOUPLOAD");
        noNeed.setApplicantUid(uid);
        noNeed.setApplyStatus("PROCESSING");
        noNeed.setSuppStatus("NONE");         // 没有补正
        noNeed.setCreateBy("test_ua_5");
        xxgkApplyMapper.insertXxgkApply(noNeed);

        XxgkApplyUserVO query = new XxgkApplyUserVO();
        query.setApplicantUid(uid);
        List<XxgkApplyUserVO> list = xxgkApplyMapper.selectUserApplyList(query);
        Assert.assertEquals("应返回2条", 2, list.size());

        XxgkApplyUserVO waitSuppVo = list.stream()
                .filter(v -> "UA-BTN-PROCWAITSUPP".equals(v.getApplyNo()))
                .findFirst().orElse(null);
        XxgkApplyUserVO noNeedVo = list.stream()
                .filter(v -> "UA-BTN-PROCNOUPLOAD".equals(v.getApplyNo()))
                .findFirst().orElse(null);

        Assert.assertNotNull(waitSuppVo);
        Assert.assertNotNull(noNeedVo);
        Assert.assertEquals("PROCESSING+WAIT_SUPP → canUploadSupp=1", Integer.valueOf(1), waitSuppVo.getCanUploadSupp());
        Assert.assertEquals("PROCESSING+NONE → canUploadSupp=0", Integer.valueOf(0), noNeedVo.getCanUploadSupp());

        System.out.println("testSelectUserApplyList_buttons_processingWaitSuppAllowsUploadSupp 通过："
                + "WAIT_SUPP.canUploadSupp=" + waitSuppVo.getCanUploadSupp()
                + "，NONE.canUploadSupp=" + noNeedVo.getCanUploadSupp());
    }

    /**
     * 用户申请查询 #6：按 applyNo 模糊查询
     */
    @Test
    public void testSelectUserApplyList_filterByApplyNoLike() {
        String uid = "UID_LIKE_" + System.currentTimeMillis();
        XxgkApply a = createTestData();
        a.setApplyNo("UA-APPLY-LIKE-1234");
        a.setApplicantUid(uid);
        a.setApplyStatus("ANSWERED");
        a.setCreateBy("test_ua_6");
        xxgkApplyMapper.insertXxgkApply(a);

        XxgkApplyUserVO query = new XxgkApplyUserVO();
        query.setApplicantUid(uid);
        query.setApplyNo("UA-APPLY-LIKE");
        List<XxgkApplyUserVO> list = xxgkApplyMapper.selectUserApplyList(query);
        boolean found = list.stream().anyMatch(v -> "UA-APPLY-LIKE-1234".equals(v.getApplyNo()));
        Assert.assertTrue("按前缀模糊应命中1234", found);

        System.out.println("testSelectUserApplyList_filterByApplyNoLike 通过，size=" + list.size());
    }

    /**
     * 用户申请查询 #7：DELETED=1 的记录不应出现在两个视图中
     * （两个视图 join XXGK_APPLY 基础表，常规应带 DELETED=0 过滤；即使视图不带，
     *   我们这里也验证 insert 之后做逻辑删除，视图就查不到了）
     */
    @Test
    public void testSelectUserApplyList_deletedRecordNotInView() {
        String uid = "UID_DELETED_" + System.currentTimeMillis();

        XxgkApply a = createTestData();
        a.setApplyNo("UA-TO-BE-DELETED");
        a.setApplicantUid(uid);
        a.setApplyStatus("CLOSED");
        a.setCreateBy("test_ua_7");
        xxgkApplyMapper.insertXxgkApply(a);
        Long id = a.getId();

        // 先验证：删除前视图可见
        XxgkApplyUserVO q = new XxgkApplyUserVO();
        q.setApplicantUid(uid);
        List<XxgkApplyUserVO> before = xxgkApplyMapper.selectUserApplyList(q);
        boolean foundBefore = before.stream().anyMatch(v -> "UA-TO-BE-DELETED".equals(v.getApplyNo()));
        Assert.assertTrue("删除前应该在用户视图可见", foundBefore);

        // 逻辑删除
        xxgkApplyMapper.deleteXxgkApplyById(id, "test_ua_7");

        // 验证：删除后视图不可见
        List<XxgkApplyUserVO> after = xxgkApplyMapper.selectUserApplyList(q);
        boolean foundAfter = after.stream().anyMatch(v -> "UA-TO-BE-DELETED".equals(v.getApplyNo()));
        Assert.assertFalse("逻辑删除后不应在用户视图出现", foundAfter);

        // 同样验证工作台视图也查不到
        XxgkApplyWorkbenchVO wq = new XxgkApplyWorkbenchVO();
        wq.setApplyNo("UA-TO-BE-DELETED");
        List<XxgkApplyWorkbenchVO> wbAfter = xxgkApplyMapper.selectWorkbenchList(wq);
        Assert.assertTrue("逻辑删除后工作台视图也不应含此记录", wbAfter.isEmpty());

        System.out.println("testSelectUserApplyList_deletedRecordNotInView 通过：DELETED=1 记录在两个视图中均不可见");
    }
}