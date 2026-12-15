package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkSeqCounter;
import com.samr.xxgk.domain.dto.SeqResult;
import com.samr.xxgk.mapper.XxgkSeqCounterMapper;
import com.samr.xxgk.service.impl.XxgkSeqServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Calendar;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 业务编号生成 Service 单元测试
 *
 * @author samr
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("XxgkSeqServiceImpl 业务编号生成测试")
class XxgkSeqServiceImplTest {

    @Mock
    private XxgkSeqCounterMapper seqCounterMapper;

    @InjectMocks
    private XxgkSeqServiceImpl seqService;

    private int currentYear;

    @BeforeEach
    void setUp() {
        currentYear = Calendar.getInstance().get(Calendar.YEAR);
    }

    private XxgkSeqCounter createCounter(String seqType, int year, int currentSeq) {
        XxgkSeqCounter counter = new XxgkSeqCounter();
        counter.setSeqType(seqType);
        counter.setSeqYear(year);
        counter.setCurrentSeq(currentSeq);
        return counter;
    }

    @Nested
    @DisplayName("申请号生成测试")
    class ApplySeqTest {

        @Test
        @DisplayName("生成申请号 - 正常流程")
        void testNextSeq_Apply_Normal() {
            XxgkSeqCounter counter = createCounter("APPLY", currentYear, 5);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 6)).thenReturn(1);

            SeqResult result = seqService.nextSeq("APPLY");

            assertNotNull(result);
            assertEquals(Integer.valueOf(currentYear), result.getYear());
            assertEquals(Integer.valueOf(6), result.getSeq());
            assertTrue(result.getFullNo().startsWith("XXGK-"));
            assertTrue(result.getFullNo().contains(String.valueOf(currentYear)));
            assertEquals(String.format("XXGK-%d-0006", currentYear), result.getFullNo());

            verify(seqCounterMapper, times(1)).selectForUpdate("APPLY", currentYear);
            verify(seqCounterMapper, times(1)).updateSeq("APPLY", currentYear, 6);
            verify(seqCounterMapper, never()).insertCounter(anyString(), anyInt(), anyInt());
        }

        @Test
        @DisplayName("生成申请号 - 新年份首次生成")
        void testNextSeq_Apply_NewYear() {
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(null);
            when(seqCounterMapper.insertCounter("APPLY", currentYear, 0)).thenReturn(1);

            XxgkSeqCounter newCounter = createCounter("APPLY", currentYear, 0);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(newCounter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 1)).thenReturn(1);

            SeqResult result = seqService.nextSeq("APPLY");

            assertNotNull(result);
            assertEquals(Integer.valueOf(1), result.getSeq());
            assertEquals(String.format("XXGK-%d-0001", currentYear), result.getFullNo());

            verify(seqCounterMapper, times(2)).selectForUpdate("APPLY", currentYear);
            verify(seqCounterMapper, times(1)).insertCounter("APPLY", currentYear, 0);
        }

        @Test
        @DisplayName("生成申请号 - 流水号格式验证")
        void testNextSeq_Apply_FormatCheck() {
            XxgkSeqCounter counter = createCounter("APPLY", currentYear, 99);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 100)).thenReturn(1);

            SeqResult result = seqService.nextSeq("APPLY");

            assertEquals(String.format("XXGK-%d-0100", currentYear), result.getFullNo());
            assertTrue(result.getFullNo().matches("XXGK-\\d{4}-\\d{4}"));
        }

        @Test
        @DisplayName("生成申请号 - 大流水号")
        void testNextSeq_Apply_LargeSeq() {
            XxgkSeqCounter counter = createCounter("APPLY", currentYear, 9998);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 9999)).thenReturn(1);

            SeqResult result = seqService.nextSeq("APPLY");

            assertEquals(Integer.valueOf(9999), result.getSeq());
            assertEquals(String.format("XXGK-%d-9999", currentYear), result.getFullNo());
        }
    }

    @Nested
    @DisplayName("办理单号生成测试")
    class OrderSeqTest {

        @Test
        @DisplayName("生成办理单号 - 正常流程")
        void testNextSeq_Order_Normal() {
            XxgkSeqCounter counter = createCounter("ORDER", currentYear, 10);
            when(seqCounterMapper.selectForUpdate("ORDER", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("ORDER", currentYear, 11)).thenReturn(1);

            SeqResult result = seqService.nextSeq("ORDER");

            assertNotNull(result);
            assertEquals(Integer.valueOf(currentYear), result.getYear());
            assertEquals(Integer.valueOf(11), result.getSeq());
            assertTrue(result.getFullNo().startsWith("BL-"));
            assertEquals(String.format("BL-%d-0011", currentYear), result.getFullNo());

            verify(seqCounterMapper, times(1)).selectForUpdate("ORDER", currentYear);
            verify(seqCounterMapper, times(1)).updateSeq("ORDER", currentYear, 11);
        }

        @Test
        @DisplayName("生成办理单号 - 新年份首次生成")
        void testNextSeq_Order_NewYear() {
            when(seqCounterMapper.selectForUpdate("ORDER", currentYear)).thenReturn(null);
            when(seqCounterMapper.insertCounter("ORDER", currentYear, 0)).thenReturn(1);

            XxgkSeqCounter newCounter = createCounter("ORDER", currentYear, 0);
            when(seqCounterMapper.selectForUpdate("ORDER", currentYear)).thenReturn(newCounter);
            when(seqCounterMapper.updateSeq("ORDER", currentYear, 1)).thenReturn(1);

            SeqResult result = seqService.nextSeq("ORDER");

            assertNotNull(result);
            assertEquals(Integer.valueOf(1), result.getSeq());
            assertEquals(String.format("BL-%d-0001", currentYear), result.getFullNo());
        }

        @Test
        @DisplayName("生成办理单号 - 流水号格式验证")
        void testNextSeq_Order_FormatCheck() {
            XxgkSeqCounter counter = createCounter("ORDER", currentYear, 123);
            when(seqCounterMapper.selectForUpdate("ORDER", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("ORDER", currentYear, 124)).thenReturn(1);

            SeqResult result = seqService.nextSeq("ORDER");

            assertEquals(String.format("BL-%d-0124", currentYear), result.getFullNo());
            assertTrue(result.getFullNo().matches("BL-\\d{4}-\\d{4}"));
        }
    }

    @Nested
    @DisplayName("边界场景测试")
    class BoundaryTest {

        @Test
        @DisplayName("连续生成多个编号")
        void testNextSeq_Continuous() {
            XxgkSeqCounter counter1 = createCounter("APPLY", currentYear, 0);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter1);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 1)).thenReturn(1);

            SeqResult result1 = seqService.nextSeq("APPLY");
            assertEquals(Integer.valueOf(1), result1.getSeq());

            XxgkSeqCounter counter2 = createCounter("APPLY", currentYear, 1);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter2);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 2)).thenReturn(1);

            SeqResult result2 = seqService.nextSeq("APPLY");
            assertEquals(Integer.valueOf(2), result2.getSeq());

            XxgkSeqCounter counter3 = createCounter("APPLY", currentYear, 2);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter3);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 3)).thenReturn(1);

            SeqResult result3 = seqService.nextSeq("APPLY");
            assertEquals(Integer.valueOf(3), result3.getSeq());
        }

        @Test
        @DisplayName("不同类型编号独立计数")
        void testNextSeq_DifferentTypes() {
            XxgkSeqCounter applyCounter = createCounter("APPLY", currentYear, 5);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(applyCounter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 6)).thenReturn(1);

            SeqResult applyResult = seqService.nextSeq("APPLY");
            assertEquals("XXGK", applyResult.getFullNo().substring(0, 4));

            XxgkSeqCounter orderCounter = createCounter("ORDER", currentYear, 20);
            when(seqCounterMapper.selectForUpdate("ORDER", currentYear)).thenReturn(orderCounter);
            when(seqCounterMapper.updateSeq("ORDER", currentYear, 21)).thenReturn(1);

            SeqResult orderResult = seqService.nextSeq("ORDER");
            assertEquals("BL", orderResult.getFullNo().substring(0, 2));
        }

        @Test
        @DisplayName("流水号从0开始递增")
        void testNextSeq_StartFromZero() {
            XxgkSeqCounter counter = createCounter("APPLY", currentYear, 0);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 1)).thenReturn(1);

            SeqResult result = seqService.nextSeq("APPLY");

            assertEquals(Integer.valueOf(1), result.getSeq());
        }
    }

    @Nested
    @DisplayName("SeqResult DTO 测试")
    class SeqResultDtoTest {

        @Test
        @DisplayName("SeqResult 构造函数测试")
        void testSeqResult_Constructor() {
            SeqResult result = new SeqResult(2024, 100, "XXGK-2024-0100");

            assertEquals(Integer.valueOf(2024), result.getYear());
            assertEquals(Integer.valueOf(100), result.getSeq());
            assertEquals("XXGK-2024-0100", result.getFullNo());
        }

        @Test
        @DisplayName("SeqResult setter/getter 测试")
        void testSeqResult_SetterGetter() {
            SeqResult result = new SeqResult(2024, 1, "XXGK-2024-0001");

            result.setYear(2025);
            result.setSeq(2);
            result.setFullNo("XXGK-2025-0002");

            assertEquals(Integer.valueOf(2025), result.getYear());
            assertEquals(Integer.valueOf(2), result.getSeq());
            assertEquals("XXGK-2025-0002", result.getFullNo());
        }
    }

    @Nested
    @DisplayName("编号格式验证测试")
    class FormatValidationTest {

        @Test
        @DisplayName("申请号格式验证 - XXGK前缀")
        void testApplyNo_Format() {
            XxgkSeqCounter counter = createCounter("APPLY", currentYear, 1);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 2)).thenReturn(1);

            SeqResult result = seqService.nextSeq("APPLY");

            String fullNo = result.getFullNo();
            assertTrue(fullNo.startsWith("XXGK-"), "申请号应以XXGK-开头");
            assertTrue(fullNo.contains(String.valueOf(currentYear)), "申请号应包含年份");
            String[] parts = fullNo.split("-");
            assertEquals(3, parts.length, "申请号应由3部分组成");
            assertEquals("XXGK", parts[0]);
            assertEquals(String.valueOf(currentYear), parts[1]);
            assertTrue(parts[2].matches("\\d{4}"), "流水号应为4位数字");
        }

        @Test
        @DisplayName("办理单号格式验证 - BL前缀")
        void testOrderNo_Format() {
            XxgkSeqCounter counter = createCounter("ORDER", currentYear, 1);
            when(seqCounterMapper.selectForUpdate("ORDER", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("ORDER", currentYear, 2)).thenReturn(1);

            SeqResult result = seqService.nextSeq("ORDER");

            String fullNo = result.getFullNo();
            assertTrue(fullNo.startsWith("BL-"), "办理单号应以BL-开头");
            assertTrue(fullNo.contains(String.valueOf(currentYear)), "办理单号应包含年份");
            String[] parts = fullNo.split("-");
            assertEquals(3, parts.length, "办理单号应由3部分组成");
            assertEquals("BL", parts[0]);
            assertEquals(String.valueOf(currentYear), parts[1]);
            assertTrue(parts[2].matches("\\d{4}"), "流水号应为4位数字");
        }

        @Test
        @DisplayName("流水号补零验证")
        void testSeqPadding() {
            XxgkSeqCounter counter = createCounter("APPLY", currentYear, 0);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 1)).thenReturn(1);

            SeqResult result = seqService.nextSeq("APPLY");
            assertTrue(result.getFullNo().endsWith("-0001"));

            counter.setCurrentSeq(9);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 10)).thenReturn(1);

            result = seqService.nextSeq("APPLY");
            assertTrue(result.getFullNo().endsWith("-0010"));

            counter.setCurrentSeq(99);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 100)).thenReturn(1);

            result = seqService.nextSeq("APPLY");
            assertTrue(result.getFullNo().endsWith("-0100"));

            counter.setCurrentSeq(999);
            when(seqCounterMapper.selectForUpdate("APPLY", currentYear)).thenReturn(counter);
            when(seqCounterMapper.updateSeq("APPLY", currentYear, 1000)).thenReturn(1);

            result = seqService.nextSeq("APPLY");
            assertTrue(result.getFullNo().endsWith("-1000"));
        }
    }
}