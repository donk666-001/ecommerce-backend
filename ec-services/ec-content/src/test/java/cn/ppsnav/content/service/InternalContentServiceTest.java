package cn.ppsnav.content.service;

import cn.ppsnav.api.content.dto.SleepSummaryDTO;
import cn.ppsnav.api.content.dto.UserProfileDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeDTO;
import cn.ppsnav.api.content.dto.WellnessKnowledgeQueryDTO;
import cn.ppsnav.content.mapper.*;
import cn.ppsnav.content.model.entity.*;
import cn.ppsnav.content.service.impl.InternalContentServiceImpl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * InternalContentService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class InternalContentServiceTest {

    @Mock private SolarTermMapper solarTermMapper;
    @Mock private SolarTermHealthContentMapper solarTermHealthContentMapper;
    @Mock private DietTherapyRecipeMapper dietTherapyRecipeMapper;
    @Mock private PsychologicalScaleTestRecordMapper psychologicalScaleTestRecordMapper;
    @Mock private MenstrualRecordMapper menstrualRecordMapper;
    @Mock private SleepRecordMapper sleepRecordMapper;

    private InternalContentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new InternalContentServiceImpl(
                solarTermMapper, solarTermHealthContentMapper, dietTherapyRecipeMapper,
                psychologicalScaleTestRecordMapper, menstrualRecordMapper, sleepRecordMapper);
    }

    // ────── 睡眠摘要：正常路径 ──────

    @Test
    void getSleepSummary_normalPath_returnsAggregated() {
        LocalDate today = LocalDate.now();
        SleepRecord r1 = buildSleepRecord(today, 420, 4, "deep");
        SleepRecord r2 = buildSleepRecord(today.minusDays(1), 390, 3, "core");
        SleepRecord r3 = buildSleepRecord(today.minusDays(1), 60, 2, "awake");

        when(sleepRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(List.of(r1, r2, r3));

        SleepSummaryDTO dto = service.getSleepSummary(1L, 7);

        assertThat(dto.getUserId()).isEqualTo(1L);
        assertThat(dto.getDays()).isEqualTo(7);
        assertThat(dto.getCoveredDays()).isEqualTo(2);
        assertThat(dto.getAverageSleepMinutes()).isGreaterThan(0);
        assertThat(dto.getAwakeCount()).isEqualTo(1);
        assertThat(dto.getTrend()).isNotNull();
        assertThat(dto.getDailyRecords()).hasSize(2);
    }

    // ────── 睡眠摘要：数据不足路径 ──────

    @Test
    void getSleepSummary_noData_returnsStableEmptyStructure() {
        when(sleepRecordMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.emptyList());

        SleepSummaryDTO dto = service.getSleepSummary(99L, 7);

        assertThat(dto).isNotNull();
        assertThat(dto.getCoveredDays()).isEqualTo(0);
        assertThat(dto.getAverageSleepMinutes()).isEqualTo(0);
        assertThat(dto.getTrend()).isEqualTo("UNKNOWN");
        assertThat(dto.getDailyRecords()).isEmpty();
    }

    // ────── 知识检索：空结果 ──────

    @Test
    void searchWellnessKnowledge_emptyResult_returnsEmptyList() {
        when(solarTermHealthContentMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.emptyList());
        when(dietTherapyRecipeMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenReturn(Collections.emptyList());

        WellnessKnowledgeQueryDTO req = new WellnessKnowledgeQueryDTO();
        req.setQuery("不存在的内容xyz");
        req.setLimit(5);

        List<WellnessKnowledgeDTO> result = service.searchWellnessKnowledge(req);

        assertThat(result).isNotNull().isEmpty();
    }

    // ────── 知识检索：检索异常降级 ──────

    @Test
    void searchWellnessKnowledge_mapperThrows_returnsEmptyList() {
        when(solarTermHealthContentMapper.selectList(any(LambdaQueryWrapper.class)))
                .thenThrow(new RuntimeException("DB error"));

        WellnessKnowledgeQueryDTO req = new WellnessKnowledgeQueryDTO();
        req.setQuery("立夏");

        List<WellnessKnowledgeDTO> result = service.searchWellnessKnowledge(req);

        assertThat(result).isNotNull().isEmpty();
    }

    // ────── 用户画像：无任何数据 ──────

    @Test
    void getUserProfile_noData_returnsFallbackProfile() {
        when(psychologicalScaleTestRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(solarTermMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(menstrualRecordMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());
        when(sleepRecordMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

        UserProfileDTO dto = service.getUserProfile(1L);

        assertThat(dto).isNotNull();
        assertThat(dto.getUserId()).isEqualTo(1L);
        assertThat(dto.getConstitution()).isEqualTo("未测试体质");
        assertThat(dto.getMenstrualPhase()).isEqualTo("未记录经期");
        assertThat(dto.getSleepType()).isEqualTo("未记录睡眠");
        assertThat(dto.getUsedDataDimensions()).containsExactly("节气");
    }

    // ────── 辅助方法 ──────

    private SleepRecord buildSleepRecord(LocalDate date, int minutes, int quality, String stage) {
        SleepRecord r = new SleepRecord();
        r.setUserId(1L);
        r.setRecordDate(date);
        r.setSleepTime(date.atTime(22, 0));
        r.setWakeTime(date.atTime(22, 0).plusMinutes(minutes));
        r.setSleepMinutes(minutes);
        r.setSleepQuality(quality);
        r.setSleepStage(stage);
        r.setCreatedAt(LocalDateTime.now());
        r.setUpdatedAt(LocalDateTime.now());
        return r;
    }
}
