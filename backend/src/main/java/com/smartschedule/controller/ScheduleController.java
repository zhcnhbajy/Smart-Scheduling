package com.smartschedule.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.smartschedule.common.Result;
import com.smartschedule.dto.PlanRequest;
import com.smartschedule.dto.ScheduleCreateRequest;
import com.smartschedule.dto.ScheduleQuery;
import com.smartschedule.entity.Schedule;
import com.smartschedule.service.ScheduleService;
import com.smartschedule.vo.ConflictSolutionVO;
import com.smartschedule.vo.PlanItemVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @PostMapping
    public Result<Schedule> create(@Valid @RequestBody ScheduleCreateRequest request) {
        return Result.ok(scheduleService.create(StpUtil.getLoginIdAsLong(), request));
    }

    @GetMapping
    public Result<List<Schedule>> list(ScheduleQuery query) {
        return Result.ok(scheduleService.list(StpUtil.getLoginIdAsLong(), query));
    }

    @GetMapping("/{id}")
    public Result<Schedule> get(@PathVariable Long id) {
        return Result.ok(scheduleService.get(StpUtil.getLoginIdAsLong(), id));
    }

    @PutMapping("/{id}")
    public Result<Schedule> update(@PathVariable Long id,
                                   @Valid @RequestBody ScheduleCreateRequest request) {
        return Result.ok(scheduleService.update(StpUtil.getLoginIdAsLong(), id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        scheduleService.delete(StpUtil.getLoginIdAsLong(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/complete")
    public Result<Schedule> complete(@PathVariable Long id) {
        return Result.ok(scheduleService.complete(StpUtil.getLoginIdAsLong(), id));
    }

    @PostMapping("/{id}/cancel")
    public Result<Schedule> cancel(@PathVariable Long id) {
        return Result.ok(scheduleService.cancel(StpUtil.getLoginIdAsLong(), id));
    }

    /**
     * AI 排程建议（不落库）
     */
    @PostMapping("/plan")
    public Result<List<PlanItemVO>> plan(@RequestBody(required = false) PlanRequest request) {
        LocalDate date = request == null ? null : request.getDate();
        return Result.ok(scheduleService.plan(StpUtil.getLoginIdAsLong(), date));
    }

    /**
     * 用户确认排程建议后落库
     */
    @PostMapping("/confirm")
    public Result<List<Schedule>> confirm(@RequestBody List<PlanItemVO> items) {
        return Result.ok(scheduleService.confirm(StpUtil.getLoginIdAsLong(), items));
    }

    /**
     * 冲突改期方案（提前/延后/次日）
     */
    @GetMapping("/{id}/conflicts")
    public Result<List<ConflictSolutionVO>> conflicts(@PathVariable Long id) {
        return Result.ok(scheduleService.conflictSolutions(StpUtil.getLoginIdAsLong(), id));
    }
}
