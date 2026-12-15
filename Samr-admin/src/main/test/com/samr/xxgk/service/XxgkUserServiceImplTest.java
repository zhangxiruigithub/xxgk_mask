package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkUser;
import com.samr.xxgk.mapper.XxgkUserMapper;
import com.samr.xxgk.service.impl.XxgkUserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * XxgkUserServiceImpl 单元测试类
 *
 * @author samr
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("XxgkUserServiceImpl 单元测试")
class XxgkUserServiceImplTest {

    @Mock
    private XxgkUserMapper xxgkUserMapper;

    @InjectMocks
    private XxgkUserServiceImpl xxgkUserService;

    private XxgkUser testUser;

    @BeforeEach
    void setUp() {
        testUser = new XxgkUser();
        testUser.setUserId(1L);
        testUser.setAuthUserId("SSO_TEST_001");
        testUser.setAuthUserKey("KEY_TEST_001");
        testUser.setUserType("00");
        testUser.setNatureName("张三");
        testUser.setIdCardType("ID_CARD");
        testUser.setIdCardNumber("110101199001011234");
        testUser.setCertEffDate("20200101");
        testUser.setCertExpDate("20400101");
        testUser.setUserRealLvl("L2");
        testUser.setUserBirthday("19900101");
        testUser.setUserSex("男");
        testUser.setUserEdu("本科");
        testUser.setUserAlipay("test_alipay");
        testUser.setUserWeixin("test_weixin");
        testUser.setUserHomeAddress("北京市海淀区户籍地址");
        testUser.setUserLifeAddress("北京市朝阳区居住地址");
        testUser.setUserWork("测试科技有限公司");
        testUser.setUserSsiNo("SSI00123456789");
        testUser.setUserSsiLocation("北京");
        testUser.setIdCardPhotoFront("/test/id_front.jpg");
        testUser.setIdCardPhotoBack("/test/id_back.jpg");
        testUser.setContactPerson("张三");
        testUser.setPhone("13800138000");
        testUser.setFax("010-12345678");
        testUser.setAddress("北京市朝阳区测试街道1号");
        testUser.setPostalCode("100000");
        testUser.setEmail("zhangsan@example.com");
        testUser.setPhoneMask("138****8000");
        testUser.setPhoneSm("ENC_PHONE_001");
        testUser.setEmailMask("te**@example.com");
        testUser.setEmailSm("ENC_EMAIL_001");
        testUser.setIdCardNumberMask("1101**********1234");
        testUser.setIdCardNumberSm("ENC_IDCARD_001");
        testUser.setAddressMask("北京市朝阳区***");
        testUser.setAddressSm("ENC_ADDRESS_001");
        testUser.setLegalCertNoMask("");
        testUser.setLegalCertNoSm("");
        testUser.setSyncTime(new Date());
        testUser.setCreateBy("admin");
        testUser.setCreateTime(new Date());
        testUser.setUpdateBy("admin");
        testUser.setUpdateTime(new Date());
        testUser.setDeletedFlg(0);
    }

    @Test
    @DisplayName("测试 selectBySsoUserId - 正常查询")
    void testSelectBySsoUserId_WhenExists_ShouldReturnUser() {
        String ssoUserId = "SSO_TEST_001";
        when(xxgkUserMapper.selectBySsoUserId(ssoUserId)).thenReturn(testUser);

        XxgkUser result = xxgkUserService.selectBySsoUserId(ssoUserId);

        assertNotNull(result);
        assertEquals(1L, result.getUserId());
        assertEquals("SSO_TEST_001", result.getAuthUserId());
        assertEquals("张三", result.getNatureName());
        assertEquals("00", result.getUserType());
        assertEquals("13800138000", result.getPhone());
        assertEquals("zhangsan@example.com", result.getEmail());
        verify(xxgkUserMapper, times(1)).selectBySsoUserId(ssoUserId);
    }

    @Test
    @DisplayName("测试 selectBySsoUserId - 用户不存在")
    void testSelectBySsoUserId_WhenNotExists_ShouldReturnNull() {
        String ssoUserId = "NON_EXISTENT";
        when(xxgkUserMapper.selectBySsoUserId(ssoUserId)).thenReturn(null);

        XxgkUser result = xxgkUserService.selectBySsoUserId(ssoUserId);

        assertNull(result);
        verify(xxgkUserMapper, times(1)).selectBySsoUserId(ssoUserId);
    }

    @Test
    @DisplayName("测试 selectXxgkUserById - 正常查询")
    void testSelectXxgkUserById_WhenExists_ShouldReturnUser() {
        Long userId = 1L;
        when(xxgkUserMapper.selectXxgkUserById(userId)).thenReturn(testUser);

        XxgkUser result = xxgkUserService.selectXxgkUserById(userId);

        assertNotNull(result);
        assertEquals(userId, result.getUserId());
        assertEquals("张三", result.getNatureName());
        assertEquals("ID_CARD", result.getIdCardType());
        verify(xxgkUserMapper, times(1)).selectXxgkUserById(userId);
    }

    @Test
    @DisplayName("测试 selectXxgkUserById - 用户不存在")
    void testSelectXxgkUserById_WhenNotExists_ShouldReturnNull() {
        Long userId = 999L;
        when(xxgkUserMapper.selectXxgkUserById(userId)).thenReturn(null);

        XxgkUser result = xxgkUserService.selectXxgkUserById(userId);

        assertNull(result);
        verify(xxgkUserMapper, times(1)).selectXxgkUserById(userId);
    }

    @Test
    @DisplayName("测试 selectXxgkUserList - 正常查询")
    void testSelectXxgkUserList_WhenExists_ShouldReturnList() {
        List<XxgkUser> userList = new ArrayList<>();
        userList.add(testUser);

        XxgkUser user2 = new XxgkUser();
        user2.setUserId(2L);
        user2.setAuthUserId("SSO_TEST_002");
        user2.setAuthUserKey("KEY_TEST_002");
        user2.setUserType("01");
        user2.setEntName("测试科技有限公司");
        userList.add(user2);

        when(xxgkUserMapper.selectXxgkUserList(any(XxgkUser.class))).thenReturn(userList);

        XxgkUser queryParam = new XxgkUser();
        queryParam.setUserType("00");
        List<XxgkUser> result = xxgkUserService.selectXxgkUserList(queryParam);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("张三", result.get(0).getNatureName());
        assertEquals("测试科技有限公司", result.get(1).getEntName());
        verify(xxgkUserMapper, times(1)).selectXxgkUserList(queryParam);
    }

    @Test
    @DisplayName("测试 selectXxgkUserList - 空列表")
    void testSelectXxgkUserList_WhenEmpty_ShouldReturnEmptyList() {
        when(xxgkUserMapper.selectXxgkUserList(any(XxgkUser.class))).thenReturn(new ArrayList<>());

        XxgkUser queryParam = new XxgkUser();
        List<XxgkUser> result = xxgkUserService.selectXxgkUserList(queryParam);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(xxgkUserMapper, times(1)).selectXxgkUserList(queryParam);
    }

    @Test
    @DisplayName("测试 selectXxgkUserList - 多条件查询")
    void testSelectXxgkUserList_WithComplexQuery_ShouldReturnResult() {
        List<XxgkUser> userList = new ArrayList<>();
        userList.add(testUser);

        when(xxgkUserMapper.selectXxgkUserList(any(XxgkUser.class))).thenReturn(userList);

        XxgkUser queryParam = new XxgkUser();
        queryParam.setUserType("00");
        queryParam.setNatureName("张三");
        queryParam.setPhone("13800138000");
        queryParam.setEmail("zhangsan@example.com");

        List<XxgkUser> result = xxgkUserService.selectXxgkUserList(queryParam);

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(xxgkUserMapper, times(1)).selectXxgkUserList(queryParam);
    }

    @Test
    @DisplayName("测试 insertXxgkUser - 正常插入")
    void testInsertXxgkUser_ShouldReturnSuccess() {
        XxgkUser newUser = new XxgkUser();
        newUser.setAuthUserId("SSO_NEW_001");
        newUser.setAuthUserKey("KEY_NEW_001");
        newUser.setUserType("00");
        newUser.setNatureName("新用户");
        newUser.setIdCardNumber("110101199505055678");
        newUser.setPhone("13700137000");
        newUser.setEmail("new@example.com");

        when(xxgkUserMapper.insertXxgkUser(newUser)).thenReturn(1);

        int result = xxgkUserService.insertXxgkUser(newUser);

        assertEquals(1, result);
        verify(xxgkUserMapper, times(1)).insertXxgkUser(newUser);
    }

    @Test
    @DisplayName("测试 updateXxgkUser - 正常更新")
    void testUpdateXxgkUser_ShouldReturnSuccess() {
        XxgkUser updateUser = new XxgkUser();
        updateUser.setAuthUserId("SSO_TEST_001");
        updateUser.setPhone("13900139000");
        updateUser.setEmail("updated@example.com");
        updateUser.setAddress("更新后的地址");
        updateUser.setUpdateBy("admin");

        when(xxgkUserMapper.updateXxgkUser(updateUser)).thenReturn(1);

        int result = xxgkUserService.updateXxgkUser(updateUser);

        assertEquals(1, result);
        verify(xxgkUserMapper, times(1)).updateXxgkUser(updateUser);
    }

    @Test
    @DisplayName("测试 updateXxgkUser - 更新失败")
    void testUpdateXxgkUser_WhenNotExists_ShouldReturnZero() {
        XxgkUser updateUser = new XxgkUser();
        updateUser.setAuthUserId("NON_EXISTENT_SSO");
        updateUser.setPhone("13900139000");

        when(xxgkUserMapper.updateXxgkUser(updateUser)).thenReturn(0);

        int result = xxgkUserService.updateXxgkUser(updateUser);

        assertEquals(0, result);
        verify(xxgkUserMapper, times(1)).updateXxgkUser(updateUser);
    }

    @Test
    @DisplayName("测试 deleteXxgkUserById - 正常删除")
    void testDeleteXxgkUserById_ShouldReturnSuccess() {
        Long userId = 1L;
        when(xxgkUserMapper.deleteXxgkUserById(userId, "test_admin")).thenReturn(1);

        int result = xxgkUserService.deleteXxgkUserById(userId, "test_admin");

        assertEquals(1, result);
        verify(xxgkUserMapper, times(1)).deleteXxgkUserById(userId, "test_admin");
    }

    @Test
    @DisplayName("测试 deleteXxgkUserById - 删除不存在的用户")
    void testDeleteXxgkUserById_WhenNotExists_ShouldReturnZero() {
        Long userId = 999L;
        when(xxgkUserMapper.deleteXxgkUserById(userId, "test_admin")).thenReturn(0);

        int result = xxgkUserService.deleteXxgkUserById(userId, "test_admin");

        assertEquals(0, result);
        verify(xxgkUserMapper, times(1)).deleteXxgkUserById(userId, "test_admin");
    }

    @Test
    @DisplayName("测试 deleteXxgkUserByIds - 批量删除")
    void testDeleteXxgkUserByIds_ShouldReturnSuccess() {
        Long[] ids = {1L, 2L, 3L};
        when(xxgkUserMapper.deleteXxgkUserByIds(ids, "test_admin")).thenReturn(3);

        int result = xxgkUserService.deleteXxgkUserByIds(ids, "test_admin");

        assertEquals(3, result);
        verify(xxgkUserMapper, times(1)).deleteXxgkUserByIds(ids, "test_admin");
    }

    @Test
    @DisplayName("测试 deleteXxgkUserByIds - 空数组")
    void testDeleteXxgkUserByIds_WhenEmptyArray_ShouldReturnZero() {
        Long[] ids = {};
        when(xxgkUserMapper.deleteXxgkUserByIds(ids, "test_admin")).thenReturn(0);

        int result = xxgkUserService.deleteXxgkUserByIds(ids, "test_admin");

        assertEquals(0, result);
        verify(xxgkUserMapper, times(1)).deleteXxgkUserByIds(ids, "test_admin");
    }

    @Test
    @DisplayName("测试自然人用户完整性")
    void testNaturalUserCompleteFields() {
        assertNotNull(testUser.getNatureName(), "姓名不应为空");
        assertNotNull(testUser.getIdCardType(), "证件类型不应为空");
        assertNotNull(testUser.getIdCardNumber(), "证件号码不应为空");
        assertNotNull(testUser.getPhone(), "手机号不应为空");
        assertNotNull(testUser.getEmail(), "邮箱不应为空");
        assertEquals("00", testUser.getUserType(), "用户类型应为1(自然人)");
        assertTrue(testUser.getUserId() > 0, "ID应大于0");
    }

    @Test
    @DisplayName("测试法人用户数据")
    void testLegalUserFields() {
        XxgkUser legalUser = new XxgkUser();
        legalUser.setUserId(2L);
        legalUser.setAuthUserId("SSO_LEGAL_001");
        legalUser.setAuthUserKey("KEY_LEGAL_001");
        legalUser.setUserType("01");
        legalUser.setEntName("测试科技有限公司");
        legalUser.setCreditCode("91110000MA1234567X");
        legalUser.setEntType("有限责任公司");
        legalUser.setLegalPerson("王五");
        legalUser.setLegalCertType("身份证");
        legalUser.setLegalCertNo("110101198505059999");
        legalUser.setLegalMobile("13900139000");
        legalUser.setLegalCertBeginDate("20180101");
        legalUser.setLegalCertEndDate("20380101");
        legalUser.setCorpStatus("ACTIVE");
        legalUser.setLegalCertPath("/test/legal_cert.jpg");
        legalUser.setContactPerson("王五");
        legalUser.setPhone("010-87654321");

        assertEquals("01", legalUser.getUserType(), "用户类型应为2(法人)");
        assertNotNull(legalUser.getEntName(), "法人名称不应为空");
        assertNotNull(legalUser.getCreditCode(), "统一社会信用代码不应为空");
        assertNotNull(legalUser.getLegalPerson(), "法定代表人不应为空");
        assertNotNull(legalUser.getLegalMobile(), "法定代表人手机不应为空");
    }

    @Test
    @DisplayName("测试脱敏与加密字段")
    void testSensitiveFields() {
        assertNotNull(testUser.getPhoneMask(), "手机号脱敏值不应为空");
        assertNotNull(testUser.getPhoneSm(), "手机号加密值不应为空");
        assertNotNull(testUser.getEmailMask(), "邮箱脱敏值不应为空");
        assertNotNull(testUser.getEmailSm(), "邮箱加密值不应为空");
        assertNotNull(testUser.getIdCardNumberMask(), "身份证脱敏值不应为空");
        assertNotNull(testUser.getIdCardNumberSm(), "身份证加密值不应为空");
    }
}