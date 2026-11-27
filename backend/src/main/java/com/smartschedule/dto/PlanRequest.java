package com.smartschedule.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class PlanRequest {

    /** 排程日期，默认今天 */
    private LocalDate date;
}
