package com.smartschedule.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.smartschedule.common.BusinessException;
import com.smartschedule.common.Constants;
import com.smartschedule.config.SmartScheduleProperties;
import com.smartschedule.dto.ScheduleCreateRequest;
import com.smartschedule.dto.ScheduleQuery;
import com.smartschedule.entity.Schedule;
import com.smartschedule.entity.Todo;
import com.smartschedule.mapper.ScheduleMapper;
import com.smartschedule.algo.SchedulingEngine;
import com.smartschedule.vo.ConflictSolutionVO;
import com.smartschedule.vo.PlanItemVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 行程业务：增删改查、AI 排程建议、冲突多方案
 */
@Service
public class ScheduleService {

    private final ScheduleMapper scheduleMapper;
    private final TodoService todoService;
    private final SchedulingEngine schedulingEngine;
    private final SmartScheduleProperties properties;

    public ScheduleService(ScheduleMapper scheduleMapper, TodoService todoService,
                           SchedulingEngine schedulingEngine, SmartScheduleProperties properties) {
        this.scheduleMapper = scheduleMapper;
        this.todoService = todoService;
        this.schedulingEngine = schedulingEngine;
        this.properties = properties;
    }

    public Schedule create(Long userId, ScheduleCreateRequest request) {
        validateTime(request.getStartTime(), request.getEndTime());
        Schedule schedule = new Schedule();
        schedule.setUserId(userId);
        applyFields(schedule, request);
        schedule.setStatus(Constants.SCHEDULE_PENDING);
        scheduleMapper.insert(schedule);
        return schedule;
    }

    public List<Schedule> list(Long userId, ScheduleQuery query) {
        LocalDate start = query.getStartDate() == null ? LocalDate.now() : query.getStartDate();
        LocalDate end = query.getEndDate() == null ? start : query.getEndDate();
        if (end.isBefore(start)) {
            throw new BusinessException("结束日期不能早于开始日期");
        }
        return scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getUserId, userId)
                .ge(Schedule::getStartTime, start.atStartOfDay())
                .lt(Schedule::getStartTime, end.plusDays(1).atStartOfDay())
                .orderByAsc(Schedule::getStartTime));
    }

    public Schedule get(Long userId, Long id) {
        Schedule schedule = scheduleMapper.selectById(id);
        if (schedule == null || !Objects.equals(schedule.getUserId(), userId)) {
            throw new BusinessException("行程不存在");
        }
        return schedule;
    }

    public Schedule update(Long userId, Long id, ScheduleCreateRequest request) {
        validateTime(request.getStartTime(), request.getEndTime());
        Schedule schedule = get(userId, id);
        applyFields(schedule, request);
        scheduleMapper.updateById(schedule);
        return schedule;
    }

    public void delete(Long userId, Long id) {
        get(userId, id);
        scheduleMapper.deleteById(id);
    }

    public Schedule complete(Long userId, Long id) {
        Schedule schedule = get(userId, id);
        schedule.setStatus(Constants.SCHEDULE_DONE);
        scheduleMapper.updateById(schedule);
        return schedule;
    }

    public Schedule cancel(Long userId, Long id) {
        Schedule schedule = get(userId, id);
        schedule.setStatus(Constants.SCHEDULE_CANCELED);
        scheduleMapper.updateById(schedule);
        return schedule;
    }

    /**
     * AI 排程建议（只返回建议，用户确认后才写入）
     */
    public List<PlanItemVO> plan(Long userId, LocalDate date) {
        LocalDate planDate = date == null ? LocalDate.now() : date;
        List<Todo> todos = todoService.listByDate(userId, planDate);
        List<Schedule> existing = listByDay(userId, planDate);
        return schedulingEngine.plan(todos, existing, planDate);
    }

    /**
     * 用户确认排程建议，批量落库为软约束行程
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Schedule> confirm(Long userId, List<PlanItemVO> items) {
        List<Schedule> created = new ArrayList<>();
        for (PlanItemVO item : items) {
            if (item.getStartTime() == null || item.getEndTime() == null) {
                continue;
            }
            Schedule schedule = new Schedule();
            schedule.setUserId(userId);
            schedule.setTitle(item.getTitle());
            schedule.setLocation(item.getLocation());
            schedule.setStartTime(item.getStartTime());
            schedule.setEndTime(item.getEndTime());
            schedule.setHardConstraint(0);
            schedule.setStatus(Constants.SCHEDULE_PENDING);
            schedule.setSource(1);
            schedule.setSourceTodoId(item.getTodoId());
            schedule.setRemarkLocalOnly(0);
            int offset = properties.getReminder().getDefaultOffsetMinutes();
            schedule.setRemindOffsetMinutes(offset);
            schedule.setRemindTime(item.getStartTime().minusMinutes(offset));
            schedule.setReminded(0);
            scheduleMapper.insert(schedule);
            created.add(schedule);
        }
        return created;
    }

    /**
     * 冲突改期方案
     */
    public List<ConflictSolutionVO> conflictSolutions(Long userId, Long id) {
        Schedule target = get(userId, id);
        List<Schedule> sameDay = listByDay(userId, target.getStartTime().toLocalDate());
        return schedulingEngine.conflictSolutions(target, sameDay);
    }

    private List<Schedule> listByDay(Long userId, LocalDate date) {
        return scheduleMapper.selectList(Wrappers.<Schedule>lambdaQuery()
                .eq(Schedule::getUserId, userId)
                .ne(Schedule::getStatus, Constants.SCHEDULE_CANCELED)
                .ge(Schedule::getStartTime, date.atStartOfDay())
                .lt(Schedule::getStartTime, date.plusDays(1).atStartOfDay())
                .orderByAsc(Schedule::getStartTime));
    }

    private void applyFields(Schedule schedule, ScheduleCreateRequest request) {
        schedule.setTitle(request.getTitle());
        schedule.setLocation(request.getLocation());
        schedule.setLongitude(request.getLongitude());
        schedule.setLatitude(request.getLatitude());
        schedule.setStartTime(request.getStartTime());
        schedule.setEndTime(request.getEndTime());
        schedule.setHardConstraint(request.getHardConstraint() == null ? 0 : request.getHardConstraint());
        schedule.setSource(request.getSource() == null ? 2 : request.getSource());
        // 敏感备注仅存本机，云端留空
        if (Objects.equals(request.getRemarkLocalOnly(), 1)) {
            schedule.setRemark(null);
            schedule.setRemarkLocalOnly(1);
        } else {
            schedule.setRemark(request.getRemark());
            schedule.setRemarkLocalOnly(0);
        }
        int offset = request.getRemindOffsetMinutes() == null
                ? properties.getReminder().getDefaultOffsetMinutes() : request.getRemindOffsetMinutes();
        schedule.setRemindOffsetMinutes(offset);
        schedule.setRemindTime(request.getStartTime() == null ? null : request.getStartTime().minusMinutes(offset));
        schedule.setReminded(0);
    }

    private void validateTime(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            throw new BusinessException("行程开始与结束时间不能为空");
        }
        if (!end.isAfter(start)) {
            throw new BusinessException("结束时间必须晚于开始时间");
        }
    }
}
