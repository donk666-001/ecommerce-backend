package cn.ppsnav.content.model.dto;

import lombok.Data;

@Data
public class MenstrualCalendarQueryDTO {
    private Long userId;
    private Integer year;
    private Integer month;
}
