package com.smartschedule.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ShareLinkVO {

    private String shareCode;
    /** smartschedule://share/{code} */
    private String link;
    private Integer level;
    private Integer allowRemark;
    private LocalDateTime expireTime;
}
