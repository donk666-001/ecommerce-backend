package community.service;

import community.model.dto.CheckInSubmitDTO;
import community.model.vo.CheckInSubmitVO;
import community.model.vo.CheckInTodayOverviewVO;

public interface CheckInService {
    CheckInTodayOverviewVO getTodayOverview(Long userId);

    CheckInSubmitVO submitToday(CheckInSubmitDTO dto);
}
