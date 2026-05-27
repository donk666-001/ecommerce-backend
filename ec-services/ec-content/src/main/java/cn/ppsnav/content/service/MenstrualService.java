package cn.ppsnav.content.service;

import cn.ppsnav.content.model.dto.MenstrualCalendarQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualDayDetailQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualPredictQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualRecordCreateDTO;
import cn.ppsnav.content.model.vo.MenstrualCalendarVO;
import cn.ppsnav.content.model.vo.MenstrualDayDetailVO;
import cn.ppsnav.content.model.vo.MenstrualPredictVO;
import cn.ppsnav.content.model.vo.MenstrualRecordCreateVO;

public interface MenstrualService {
    MenstrualRecordCreateVO createRecord(MenstrualRecordCreateDTO dto);

    MenstrualCalendarVO getCalendar(MenstrualCalendarQueryDTO dto);

    MenstrualDayDetailVO getDayDetail(MenstrualDayDetailQueryDTO dto);

    MenstrualPredictVO predict(MenstrualPredictQueryDTO dto);
}
