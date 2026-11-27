package com.smartschedule.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class CopyShareRequest {

    /** 分享码，或完整链接 smartschedule://share/{code} */
    @NotBlank(message = "分享码不能为空")
    private String shareCode;
}
