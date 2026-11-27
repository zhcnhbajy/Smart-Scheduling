package com.smartschedule.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class ParseTextRequest {

    @NotBlank(message = "文本内容不能为空")
    private String text;
}
