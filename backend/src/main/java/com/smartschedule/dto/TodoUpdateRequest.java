package com.smartschedule.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TodoUpdateRequest {

    private String title;
    private String description;
    private String location;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private LocalDateTime startTime;
    private LocalDateTime deadline;
    private String tag;
    private Integer priority;
    private Integer status;
    private String rrule;
}
