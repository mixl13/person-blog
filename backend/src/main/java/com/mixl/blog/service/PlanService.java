package com.mixl.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mixl.blog.common.BizException;
import com.mixl.blog.common.ResultCode;
import com.mixl.blog.dto.PlanSaveRequest;
import com.mixl.blog.dto.PlanUpdateRequest;
import com.mixl.blog.entity.Plan;
import com.mixl.blog.mapper.PlanMapper;
import com.mixl.blog.vo.PlanVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 计划服务
 *
 * @author Mixl
 */
@Service
@RequiredArgsConstructor
public class PlanService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final PlanMapper planMapper;

    /** 列表（可按状态筛选 / limit 预览） */
    public List<PlanVo> list(String status, Integer limit) {
        LambdaQueryWrapper<Plan> qw = new LambdaQueryWrapper<Plan>()
                .eq(StringUtils.hasText(status), Plan::getStatus, status)
                // 时间倒序：最近开始的计划排前面（未开始/进行中在上，已结束在下）
                .orderByDesc(Plan::getStartDate)
                .orderByDesc(Plan::getId);
        if (limit != null && limit > 0) {
            qw.last("LIMIT " + limit);
        }
        return planMapper.selectList(qw).stream().map(this::toVo).collect(Collectors.toList());
    }

    /** 新建（进度联动初始状态） */
    public PlanVo create(PlanSaveRequest req, Long userId) {
        Plan plan = new Plan();
        plan.setUserId(userId);
        plan.setTitle(req.title());
        plan.setGoal(req.goal());
        plan.setStartDate(LocalDate.parse(req.start() + "-01"));
        plan.setEndDate(LocalDate.parse(req.end() + "-01"));
        int progress = req.progress() == null ? 0 : req.progress();
        plan.setProgress(progress);
        plan.setStatus(resolveStatus(req.status(), progress));
        planMapper.insert(plan);
        return toVo(plan);
    }

    /**
     * 更新（含进度）——状态联动规则见 API.md 6.3
     */
    public PlanVo update(Long id, PlanUpdateRequest req) {
        Plan plan = planMapper.selectById(id);
        if (plan == null) {
            throw new BizException(ResultCode.PLAN_NOT_FOUND);
        }

        if (StringUtils.hasText(req.title())) plan.setTitle(req.title());
        if (req.goal() != null) plan.setGoal(req.goal());
        if (StringUtils.hasText(req.start())) plan.setStartDate(LocalDate.parse(req.start() + "-01"));
        if (StringUtils.hasText(req.end())) plan.setEndDate(LocalDate.parse(req.end() + "-01"));

        Integer newProgress = req.progress();
        String newStatus = req.status();

        if (newProgress != null) {
            int p = Math.min(100, Math.max(0, newProgress));
            plan.setProgress(p);
            // 进度 100 强制完成
            if (p == 100) {
                plan.setStatus(Plan.STATUS_DONE);
                return toVo(plan);
            }
            // 已完成但进度回退 → 进行中
            if (Plan.STATUS_DONE.equals(plan.getStatus())) {
                plan.setStatus(Plan.STATUS_DOING);
            }
        }
        if (StringUtils.hasText(newStatus)) {
            // 手动选择状态（非 100% 不允许保持 done）
            if (Plan.STATUS_DONE.equals(newStatus)
                    && plan.getProgress() != null && plan.getProgress() < 100) {
                plan.setStatus(Plan.STATUS_DOING);
            } else {
                plan.setStatus(newStatus);
            }
        }
        // 有进度且未开始 → 进行中
        if (plan.getProgress() != null && plan.getProgress() > 0
                && Plan.STATUS_NOT_STARTED.equals(plan.getStatus())) {
            plan.setStatus(Plan.STATUS_DOING);
        }

        planMapper.updateById(plan);
        return toVo(plan);
    }

    // ---------- 内部 ----------

    private String resolveStatus(String status, int progress) {
        if (progress >= 100) return Plan.STATUS_DONE;
        if (StringUtils.hasText(status)) {
            if (Plan.STATUS_DONE.equals(status) && progress < 100) return Plan.STATUS_DOING;
            return status;
        }
        return progress > 0 ? Plan.STATUS_DOING : Plan.STATUS_NOT_STARTED;
    }

    private PlanVo toVo(Plan p) {
        return new PlanVo(
                p.getId(), p.getTitle(), p.getGoal(),
                p.getStartDate() == null ? "" : p.getStartDate().format(MONTH_FMT),
                p.getEndDate() == null ? "" : p.getEndDate().format(MONTH_FMT),
                p.getProgress(), p.getStatus()
        );
    }
}
