package community.service;

import community.model.dto.DietRecordSaveDTO;
import community.model.vo.DietRecordVO;
import community.model.vo.DietSleepTrendVO;

import java.util.List;

public interface DietService {

    DietRecordVO saveDietRecord(DietRecordSaveDTO dto);

    List<DietRecordVO> listDietRecords(Long userId, java.time.LocalDate date);

    DietSleepTrendVO getSleepTrend(Long userId);
}
