package cn.ppsnav.content.model.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class MenstrualDayDetailQueryDTO {
    private Long userId;
    private LocalDate date;
}
