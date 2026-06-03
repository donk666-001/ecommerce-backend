package community.service;

import community.model.dto.WaterTodayCupsUpdateDTO;
import community.model.dto.WaterTodayTargetUpdateDTO;
import community.model.vo.WaterTodayOverviewVO;

public interface WaterTrackingService {
    WaterTodayOverviewVO getTodayOverview(Long userId);

    WaterTodayOverviewVO updateTodayTarget(WaterTodayTargetUpdateDTO dto);

    WaterTodayOverviewVO updateTodayCups(WaterTodayCupsUpdateDTO dto);
}
