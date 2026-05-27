package cn.ppsnav.circle.service;

import cn.ppsnav.circle.model.vo.SolarTermVO;

/** 圈内首页 Service */
public interface CircleService {

    /** 根据当天日期返回当前节气信息 */
    SolarTermVO getCurrentSolarTerm();
}
