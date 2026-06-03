package community.service;

import community.model.dto.CheckInDailyContentSaveDTO;
import community.model.dto.CheckInMonthQueryDTO;
import community.model.dto.CheckInMoodSaveDTO;
import community.model.dto.CheckInWeekQueryDTO;
import community.model.vo.CheckInDailyContentVO;
import community.model.vo.CheckInMilestoneVO;
import community.model.vo.CheckInMonthVO;
import community.model.vo.CheckInMoodVO;
import community.model.vo.CheckInTodayOverviewVO;
import community.model.vo.CheckInWeekVO;

import java.time.LocalDate;
import java.util.List;

public interface CheckInService {
    CheckInTodayOverviewVO getTodayOverview(Long userId);

    CheckInMoodVO saveTodayMood(CheckInMoodSaveDTO dto);

    CheckInMoodVO deleteTodayMood(Long userId, LocalDate date);

    CheckInWeekVO getWeekOverview(CheckInWeekQueryDTO dto);

    CheckInMonthVO getMonthOverview(CheckInMonthQueryDTO dto);

    CheckInMilestoneVO getMilestoneOverview(Long userId);

    CheckInMilestoneVO refreshMilestoneProgress(Long userId);

    List<CheckInDailyContentVO> listDailyContent(Long userId);

    CheckInDailyContentVO saveDailyContent(CheckInDailyContentSaveDTO dto);

    CheckInDailyContentVO deleteDailyContent(Long id, Long userId);
}
