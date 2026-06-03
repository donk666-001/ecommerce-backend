package community.model.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class SolarTermVO {
    private Long id;
    private Integer termNo;
    private String termName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String shortDesc;
    private String longDesc;
}
