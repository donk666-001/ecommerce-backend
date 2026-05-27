package cn.ppsnav.content.service;

import cn.ppsnav.content.model.vo.CurrentSolarTermVO;

public interface SeasonalHealthQueryService {

    CurrentSolarTermVO getCurrentSolarTermData();

    CurrentSolarTermVO getSolarTermDataByName(String termName);
}
