package com.samr.xxgk.mapper;

import com.samr.SamrApplication;
import com.samr.xxgk.domain.XxgkAttach;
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
 * 附件信息 Mapper 测试类
 * 覆盖所有实体字段：
 * - 主键与关联：id, applyNo, orderNo, bizOperId
 * - 对象存储：bucketId, objectKey, objectId, previewUrl
 * - 文件属性：fileName, fileSize, fileExt, contentType, pageCount
 * - 业务分类：attachType, attachSource
 * - 状态控制：uploadStatus, displayFlg, downloadCount
 * - 逻辑删除：deletedFlg, deletedAt
 *
 * @author samr
 */
@RunWith(SpringRunner.class)
@ActiveProfiles({"druid"})
@Transactional
@SpringBootTest(classes = SamrApplication.class)
public class XxgkAttachMapperTest {

    @Autowired
    private XxgkAttachMapper xxgkAttachMapper;

    private static final String TEST_APPLY_NO = "XXGK-2026-5001";
    private static final String TEST_ORDER_NO = "BL-2026-5001";
    private static final String TEST_APPLY_NO_2 = "XXGK-2026-5002";
    private static final String TEST_ORDER_NO_2 = "BL-2026-5002";

    /**
     * 创建完整字段的附件测试数据
     */
    private XxgkAttach createFullAttach(String uniqueSuffix, String applyNo, String orderNo) {
        XxgkAttach attach = new XxgkAttach();
        attach.setApplyNo(applyNo);
        attach.setOrderNo(orderNo);
        attach.setBizOperId(1000L + Long.parseLong(uniqueSuffix));
        attach.setBucketId("xxgk-bucket-prod");
        attach.setObjectKey("attach/" + uniqueSuffix + "/document.pdf");
        attach.setObjectId("OBJ_" + uniqueSuffix + "_" + System.currentTimeMillis());
        attach.setPreviewUrl("https://preview.example.com/" + uniqueSuffix);
        attach.setFileName("政府信息公开申请材料-" + uniqueSuffix + ".pdf");
        attach.setFileSize(2048000L + Long.parseLong(uniqueSuffix) * 1024);
        attach.setFileExt("pdf");
        attach.setContentType("application/pdf");
        attach.setPageCount(10 + Integer.parseInt(uniqueSuffix) % 50);
        attach.setAttachType("APPLY_MATERIAL");
        attach.setAttachSource("APPLICANT");
        attach.setUploadStatus(1);
        attach.setDisplayFlg(1);
        attach.setDownloadCount(5 + Integer.parseInt(uniqueSuffix));
        attach.setDeletedFlg(0);
        attach.setCreateBy("test_attach");
        attach.setCreateTime(new Date());
        attach.setRemark("附件测试数据-" + uniqueSuffix);
        return attach;
    }

    // ==================== 新增测试 ====================

    /**
     * 测试新增附件 - 完整字段覆盖
     */
    @Test
    public void testInsertAttach_FullFields() {
        XxgkAttach attach = createFullAttach("5101", TEST_APPLY_NO, TEST_ORDER_NO);

        int result = xxgkAttachMapper.insertAttach(attach);
        Assert.assertEquals("插入操作应该成功", 1, result);
        Assert.assertNotNull("主键ID不应该为空", attach.getId());
        Assert.assertTrue("主键ID应该大于0", attach.getId() > 0);

        // 验证所有字段回读
        XxgkAttach saved = xxgkAttachMapper.selectAttachById(attach.getId());
        Assert.assertNotNull("回读数据不应为空", saved);
        Assert.assertEquals("applyNo应一致", TEST_APPLY_NO, saved.getApplyNo());
        Assert.assertEquals("orderNo应一致", TEST_ORDER_NO, saved.getOrderNo());
        Assert.assertEquals("bizOperId应一致", Long.valueOf(15101L), saved.getBizOperId());
        Assert.assertEquals("bucketId应一致", "xxgk-bucket-prod", saved.getBucketId());
        Assert.assertEquals("objectKey应一致", "attach/5101/document.pdf", saved.getObjectKey());
        Assert.assertTrue("objectId应包含前缀", saved.getObjectId().startsWith("OBJ_5101_"));
        Assert.assertEquals("previewUrl应一致", "https://preview.example.com/5101", saved.getPreviewUrl());
        Assert.assertEquals("fileName应一致", "政府信息公开申请材料-5101.pdf", saved.getFileName());
        Assert.assertEquals("fileSize应一致", Long.valueOf(2048000L + 5101 * 1024), saved.getFileSize());
        Assert.assertEquals("fileExt应一致", "pdf", saved.getFileExt());
        Assert.assertEquals("contentType应一致", "application/pdf", saved.getContentType());
        Assert.assertEquals("pageCount应一致", Integer.valueOf(11), saved.getPageCount());
        Assert.assertEquals("attachType应一致", "APPLY_MATERIAL", saved.getAttachType());
        Assert.assertEquals("attachSource应一致", "APPLICANT", saved.getAttachSource());
        Assert.assertEquals("uploadStatus应一致", Integer.valueOf(1), saved.getUploadStatus());
        Assert.assertEquals("displayFlg应一致", Integer.valueOf(1), saved.getDisplayFlg());
        Assert.assertEquals("downloadCount应一致", Integer.valueOf(5106), saved.getDownloadCount());
        Assert.assertEquals("deletedFlg应一致", Integer.valueOf(0), saved.getDeletedFlg());
        Assert.assertEquals("创建人应一致", "test_attach", saved.getCreateBy());

        System.out.println("完整字段附件插入验证通过，ID: " + attach.getId());
    }

    /**
     * 测试新增附件 - 不同附件类型
     */
    @Test
    public void testInsertAttach_VariousTypes() {
        String[] types = {"APPLY_MATERIAL", "SUPPLY_DOC", "CONSULT_DOC", "ANSWER_DOC", "DELAY_NOTICE"};
        String[] sources = {"APPLICANT", "ADMIN", "THIRD_PARTY", "SYSTEM"};
        for (int i = 0; i < types.length; i++) {
            XxgkAttach attach = createFullAttach("520" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            attach.setAttachType(types[i]);
            attach.setAttachSource(sources[i % sources.length]);
            int result = xxgkAttachMapper.insertAttach(attach);
            Assert.assertEquals("插入应成功", 1, result);
        }
        Assert.assertTrue("多条插入完成", true);
    }

    /**
     * 测试新增附件 - 上传状态枚举覆盖
     */
    @Test
    public void testInsertAttach_UploadStatusEnum() {
        // 0-待上传
        XxgkAttach pending = createFullAttach("5301", TEST_APPLY_NO, TEST_ORDER_NO);
        pending.setUploadStatus(0);
        xxgkAttachMapper.insertAttach(pending);
        Assert.assertEquals(Integer.valueOf(0),
                xxgkAttachMapper.selectAttachById(pending.getId()).getUploadStatus());

        // 1-已上传
        XxgkAttach uploaded = createFullAttach("5302", TEST_APPLY_NO, TEST_ORDER_NO);
        uploaded.setUploadStatus(1);
        xxgkAttachMapper.insertAttach(uploaded);
        Assert.assertEquals(Integer.valueOf(1),
                xxgkAttachMapper.selectAttachById(uploaded.getId()).getUploadStatus());

        // 2-上传失败
        XxgkAttach failed = createFullAttach("5303", TEST_APPLY_NO, TEST_ORDER_NO);
        failed.setUploadStatus(2);
        xxgkAttachMapper.insertAttach(failed);
        Assert.assertEquals(Integer.valueOf(2),
                xxgkAttachMapper.selectAttachById(failed.getId()).getUploadStatus());
    }

    // ==================== 查询测试 ====================

    /**
     * 测试根据ID查询附件
     */
    @Test
    public void testSelectAttachById() {
        XxgkAttach attach = createFullAttach("5401", TEST_APPLY_NO, TEST_ORDER_NO);
        attach.setFileName("测试查询附件.pdf");
        attach.setFileExt("pdf");
        attach.setFileSize(102400L);
        xxgkAttachMapper.insertAttach(attach);

        XxgkAttach result = xxgkAttachMapper.selectAttachById(attach.getId());
        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("文件名应一致", "测试查询附件.pdf", result.getFileName());
        Assert.assertEquals("扩展名应一致", "pdf", result.getFileExt());
        Assert.assertEquals("文件大小应一致", Long.valueOf(102400L), result.getFileSize());
    }

    /**
     * 测试列表多条件查询
     */
    @Test
    public void testSelectAttachList() {
        for (int i = 0; i < 4; i++) {
            XxgkAttach attach = createFullAttach("590" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            attach.setDisplayFlg(i < 2 ? 1 : 0); // 前2条显示，后2条隐藏
            attach.setAttachType(i % 2 == 0 ? "ANSWER_DOC" : "SUPPLY_DOC");
            xxgkAttachMapper.insertAttach(attach);
        }

        XxgkAttach query = new XxgkAttach();
        query.setApplyNo(TEST_APPLY_NO);
        query.setDisplayFlg(1);
        query.setAttachType("ANSWER_DOC");
        List<XxgkAttach> list = xxgkAttachMapper.selectAttachList(query);

        Assert.assertTrue("组合查询至少1条", list.size() >= 1);
    }

    // ==================== 更新测试 ====================

    /**
     * 测试更新附件 - 常规字段更新
     */
    @Test
    public void testUpdateAttach() {
        XxgkAttach attach = createFullAttach("6001", TEST_APPLY_NO, TEST_ORDER_NO);
        xxgkAttachMapper.insertAttach(attach);
        Long id = attach.getId();

        XxgkAttach update = new XxgkAttach();
        update.setId(id);
        update.setFileName("更新后的文件名.pdf");
        update.setFileSize(555555L);
        update.setPageCount(99);
        update.setPreviewUrl("https://new-preview.example.com/6001");
        update.setDisplayFlg(0);
        update.setRemark("已更新附件信息");
        update.setUpdateBy("test_update");

        int result = xxgkAttachMapper.updateAttach(update);
        Assert.assertEquals("更新应成功", 1, result);

        XxgkAttach updated = xxgkAttachMapper.selectAttachById(id);
        Assert.assertEquals("文件名应更新", "更新后的文件名.pdf", updated.getFileName());
        Assert.assertEquals("文件大小应更新", Long.valueOf(555555L), updated.getFileSize());
        Assert.assertEquals("页数应更新", Integer.valueOf(99), updated.getPageCount());
        Assert.assertEquals("预览URL应更新", "https://new-preview.example.com/6001", updated.getPreviewUrl());
        Assert.assertEquals("显示标记应更新", Integer.valueOf(0), updated.getDisplayFlg());
    }

    /**
     * 测试更新下载次数
     */
    @Test
    public void testUpdateDownloadCount() {
        XxgkAttach attach = createFullAttach("6101", TEST_APPLY_NO, TEST_ORDER_NO);
        attach.setDownloadCount(0);
        xxgkAttachMapper.insertAttach(attach);
        Long id = attach.getId();

        // 第一次更新
        int result1 = xxgkAttachMapper.updateDownloadCount(id);
        Assert.assertEquals("下载次数更新应影响1行", 1, result1);
        XxgkAttach after1 = xxgkAttachMapper.selectAttachById(id);
        Assert.assertEquals("下载次数应为1", Integer.valueOf(1), after1.getDownloadCount());

        // 第二次更新
        xxgkAttachMapper.updateDownloadCount(id);
        XxgkAttach after2 = xxgkAttachMapper.selectAttachById(id);
        Assert.assertEquals("下载次数应为2", Integer.valueOf(2), after2.getDownloadCount());
    }

    /**
     * 测试更新预览URL
     */
    @Test
    public void testUpdatePreviewUrl() {
        XxgkAttach attach = createFullAttach("6201", TEST_APPLY_NO, TEST_ORDER_NO);
        attach.setPreviewUrl("");
        xxgkAttachMapper.insertAttach(attach);
        Long id = attach.getId();

        String newPreviewUrl = "https://preview-service.example.com/doc/" + id;
        int result = xxgkAttachMapper.updatePreviewUrl(id, newPreviewUrl);
        Assert.assertEquals("更新预览URL应成功", 1, result);

        XxgkAttach updated = xxgkAttachMapper.selectAttachById(id);
        Assert.assertEquals("预览URL应已设置", newPreviewUrl, updated.getPreviewUrl());
    }

    /**
     * 测试更新页数
     */
    @Test
    public void testUpdatePageCount() {
        XxgkAttach attach = createFullAttach("6301", TEST_APPLY_NO, TEST_ORDER_NO);
        attach.setPageCount(null);
        xxgkAttachMapper.insertAttach(attach);
        Long id = attach.getId();

        int result = xxgkAttachMapper.updatePageCount(id, 42);
        Assert.assertEquals("更新页数应成功", 1, result);

        XxgkAttach updated = xxgkAttachMapper.selectAttachById(id);
        Assert.assertEquals("页数应已更新为42", Integer.valueOf(42), updated.getPageCount());
    }

    // ==================== 逻辑删除测试 ====================

    /**
     * 测试单个逻辑删除附件
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteAttachById() {
        XxgkAttach attach = createFullAttach("6401", TEST_APPLY_NO, TEST_ORDER_NO);
        xxgkAttachMapper.insertAttach(attach);
        Long id = attach.getId();

        // 删除前验证：IncludeDeleted能查到，deletedFlg=0
        XxgkAttach before = xxgkAttachMapper.selectAttachByIdIncludeDeleted(id);
        Assert.assertNotNull("删除前记录应存在", before);
        Assert.assertEquals("删除前 deletedFlg 应为0", Integer.valueOf(0), before.getDeletedFlg());
        Assert.assertNull("删除前 deletedAt 应为null", before.getDeletedAt());

        // 执行删除
        int result = xxgkAttachMapper.deleteAttachById(id, "test");
        Assert.assertEquals("删除应成功", 1, result);

        // 验证1：常规查询应返回null（DELETED_FLG=0过滤生效）
        XxgkAttach deleted = xxgkAttachMapper.selectAttachById(id);
        Assert.assertNull("已逻辑删除的记录常规查询应返回null", deleted);

        // 验证2：IncludeDeleted查询能查到，deletedFlg=1，deletedAt不为空
        XxgkAttach record = xxgkAttachMapper.selectAttachByIdIncludeDeleted(id);
        Assert.assertNotNull("逻辑删除后记录仍应存在于数据库中", record);
        Assert.assertEquals("逻辑删除后 deletedFlg 应为1", Integer.valueOf(1), record.getDeletedFlg());
        Assert.assertNotNull("逻辑删除后 deletedAt 应不为空", record.getDeletedAt());

        System.out.println("单个附件逻辑删除验证通过，含deletedFlg/deletedAt字段检查");
    }

    /**
     * 测试批量逻辑删除附件
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteAttachByIds() {
        Long[] ids = new Long[3];
        for (int i = 0; i < 3; i++) {
            XxgkAttach attach = createFullAttach("650" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            xxgkAttachMapper.insertAttach(attach);
            ids[i] = attach.getId();
        }

        int result = xxgkAttachMapper.deleteAttachByIds(ids, "test");
        Assert.assertEquals("批量删除应删除3条", 3, result);

        for (Long id : ids) {
            // 验证1：常规查询返回null
            Assert.assertNull("已删除的记录常规查询应返回null, id=" + id,
                    xxgkAttachMapper.selectAttachById(id));

            // 验证2：IncludeDeleted能查到，deletedFlg=1，deletedAt不为空
            XxgkAttach record = xxgkAttachMapper.selectAttachByIdIncludeDeleted(id);
            Assert.assertNotNull("逻辑删除后记录仍应存在, id=" + id, record);
            Assert.assertEquals("逻辑删除后 deletedFlg 应为1, id=" + id,
                    Integer.valueOf(1), record.getDeletedFlg());
            Assert.assertNotNull("逻辑删除后 deletedAt 应不为空, id=" + id,
                    record.getDeletedAt());
        }

        System.out.println("批量附件逻辑删除验证通过，3条全部含deletedFlg/deletedAt字段检查");
    }

    // ==================== 业务场景测试 ====================

    /**
     * 测试完整附件生命周期：新增→更新预览→更新页数→多次下载→逻辑删除
     */
    @Test
    public void testFullAttachLifecycle() {
        // 1. 新增附件（待上传）
        XxgkAttach attach = createFullAttach("6601", TEST_APPLY_NO, TEST_ORDER_NO);
        attach.setUploadStatus(0);
        attach.setPageCount(null);
        attach.setPreviewUrl("");
        attach.setDownloadCount(0);
        xxgkAttachMapper.insertAttach(attach);
        Long id = attach.getId();

        // 2. 上传完成，标记为已上传
        XxgkAttach step2 = new XxgkAttach();
        step2.setId(id);
        step2.setUploadStatus(1);
        xxgkAttachMapper.updateAttach(step2);
        Assert.assertEquals(Integer.valueOf(1),
                xxgkAttachMapper.selectAttachById(id).getUploadStatus());

        // 3. 解析文档，设置页数
        xxgkAttachMapper.updatePageCount(id, 28);
        Assert.assertEquals(Integer.valueOf(28),
                xxgkAttachMapper.selectAttachById(id).getPageCount());

        // 4. 生成预览地址
        xxgkAttachMapper.updatePreviewUrl(id, "https://preview.example.com/doc/" + id);

        // 5. 模拟3次下载
        for (int i = 0; i < 3; i++) {
            xxgkAttachMapper.updateDownloadCount(id);
        }
        XxgkAttach afterDownloads = xxgkAttachMapper.selectAttachById(id);
        Assert.assertEquals("下载次数应为3", Integer.valueOf(3), afterDownloads.getDownloadCount());
        Assert.assertNotNull("预览URL应已存在", afterDownloads.getPreviewUrl());

        // 6. 逻辑删除
        xxgkAttachMapper.deleteAttachById(id, "test");
        Assert.assertNull("删除后常规查询应查不到", xxgkAttachMapper.selectAttachById(id));

        System.out.println("附件完整生命周期测试通过：新增→上传→解析页数→生成预览→3次下载→删除");
    }
}
