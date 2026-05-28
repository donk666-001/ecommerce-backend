package cn.ppsnav.content.service;

import cn.ppsnav.content.model.dto.AppleWatchSleepImportDTO;
import cn.ppsnav.content.model.dto.SleepRecordCreateDTO;
import cn.ppsnav.content.model.dto.SleepRecordUpdateDTO;
import cn.ppsnav.content.model.vo.AppleWatchSleepImportVO;
import cn.ppsnav.content.model.vo.SleepRecordVO;
import cn.ppsnav.content.model.vo.WeeklySleepStatsVO;

public interface SleepRecordService {

    SleepRecordVO createSleepRecord(SleepRecordCreateDTO dto);

    SleepRecordVO updateSleepRecord(SleepRecordUpdateDTO dto);

    java.util.List<SleepRecordVO> getSleepRecordsByDate(Long userId, java.time.LocalDate date);

    WeeklySleepStatsVO getWeeklyStats(Long userId);

    AppleWatchSleepImportVO importAppleWatchSleep(AppleWatchSleepImportDTO dto);
}
