package com.smartschedule.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FriendVO {

    private Long friendshipId;
    private Long friendId;
    private String nickname;
    private String phone;
    private String avatar;
    /** 0待确认 1已同意 2已拒绝 */
    private Integer status;
    private LocalDateTime createTime;
}
