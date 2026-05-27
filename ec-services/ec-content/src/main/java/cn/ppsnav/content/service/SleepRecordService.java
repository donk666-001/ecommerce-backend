package cn.ppsnav.content.service;

import cn.ppsnav.content.model.dto.SleepRecordCreateDTO;
import cn.ppsnav.content.model.dto.SleepRecordUpdateDTO;
import cn.ppsnav.content.model.dto.WeeklySleepStatsQueryDTO;
import cn.ppsnav.content.model.vo.SleepRecordVO;
import cn.ppsnav.content.model.vo.WeeklySleepStatsVO;

public interface SleepRecordService {

    SleepRecordVO createSleepRecord(SleepRecordCreateDTO dto);

    SleepRecordVO updateSleepRecord(SleepRecordUpdateDTO dto);

    SleepRecordVO getTodaySleepRecord(WeeklySleepStatsQueryDTO dto);

    WeeklySleepStatsVO getWeeklyStats(WeeklySleepStatsQueryDTO dto);
}
