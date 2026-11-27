package com.smartschedule.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友可见行程（按授权等级脱敏）
 */
@Data
public class SharedScheduleVO {

    private Long scheduleId;
    private String title;
    private String location;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 授权1为空 */
    private String remark;
    /** 1忙闲掩码 2完整行程 */
    private Integer level;
    private Boolean masked;
}
