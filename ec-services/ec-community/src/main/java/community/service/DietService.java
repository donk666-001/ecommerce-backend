package community.service;

import community.model.dto.DietRecordSaveDTO;
import community.model.vo.DietRecordVO;
import community.model.vo.DietSleepTrendVO;

import java.time.LocalDate;
import java.util.List;

public interface DietService {

    DietRecordVO saveDietRecord(DietRecordSaveDTO dto);

    List<DietRecordVO> listDietRecords(Long userId, LocalDate date);

    DietRecordVO deleteDietRecord(Long id, Long userId);

    DietSleepTrendVO getSleepTrend(Long userId);
}
