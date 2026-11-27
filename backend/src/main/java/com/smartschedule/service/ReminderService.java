package com.smartschedule.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.smartschedule.common.Constants;
import com.smartschedule.entity.Schedule;
import com.smartschedule.entity.User;
import com.smartschedule.mapper.ScheduleMapper;
import com.smartschedule.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 提醒扫描：到点推送，命中免打扰时段则挂起至时段结束
 */
@Slf4j
@Service
public class ReminderService {

    private final ScheduleMapper scheduleMapper;
    private final UserMapper userMapper;
    private final PushService pushService;

    public ReminderService(ScheduleMapper scheduleMapper, UserMapper userMapper, PushService pushService) {
        this.scheduleMapper = scheduleMapper;
        this.userMapper = userMapper;
        this.pushService = pushService;
    }

    @Scheduled(fixedDelayString = "${smart-schedule.reminder.scan-interval-millis:60000}", initialDelay = 20000)
    public void scan() {
        LocalDateTime now = LocalDateTime.now();
        List<Schedule> due = scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getStatus, Constants.SCHEDULE_PENDING)
                .eq(Schedule::getReminded, 0)
                .isNotNull(Schedule::getRemindTime)
                .le(Schedule::getRemindTime, now)
                .ge(Schedule::getEndTime, now));
        for (Schedule schedule : due) {
            User user = userMapper.selectById(schedule.getUserId());
            if (user == null) {
                continue;
            }
            if (inQuietHours(user, now.toLocalTime())) {
                // 免打扰：暂不推送，下一轮扫描继续判断
                continue;
            }
            pushService.push(schedule.getUserId(), "reminder", buildPayload(schedule));
            schedule.setReminded(1);
            scheduleMapper.updateById(schedule);
        }
    }

    private Map<String, Object> buildPayload(Schedule schedule) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("scheduleId", schedule.getId());
        payload.put("title", schedule.getTitle());
        payload.put("location", schedule.getLocation());
        payload.put("startTime", schedule.getStartTime());
        payload.put("message", "行程即将开始：" + schedule.getTitle());
        return payload;
    }

    private boolean inQuietHours(User user, LocalTime now) {
        LocalTime start = user.getQuietStart();
        LocalTime end = user.getQuietEnd();
        if (start == null || end == null || start.equals(end)) {
            return false;
        }
        if (start.isBefore(end)) {
            return !now.isBefore(start) && now.isBefore(end);
        }
        // 跨天，如 23:00 - 07:00
        return !now.isBefore(start) || now.isBefore(end);
    }
}
