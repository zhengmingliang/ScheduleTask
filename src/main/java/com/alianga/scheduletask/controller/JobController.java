package com.alianga.scheduletask.controller;

import com.alianga.scheduletask.service.QuartzJobService;
import org.quartz.SchedulerException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/jobs")
public class JobController {

    private final QuartzJobService quartzJobService;

    public JobController(QuartzJobService quartzJobService) {
        this.quartzJobService = quartzJobService;
    }

    /**
     * 新增/修改定时任务
     */
    @PostMapping
    public String addJob(@RequestParam String jobName,
                         @RequestParam String jobGroup,
                         @RequestParam String cron,
                         @RequestParam String serviceName) {
        try {
            quartzJobService.addJob(jobName, jobGroup, cron, serviceName);
            return "Job added/updated successfully";
        } catch (SchedulerException e) {
            return "Failed to add/update job: " + e.getMessage();
        }
    }
    /**
 * 删除定时任务
 */
@DeleteMapping("/{jobName}/{jobGroup}")
public String deleteJob(@PathVariable String jobName,
                        @PathVariable String jobGroup) {
    try {
        quartzJobService.deleteJob(jobName, jobGroup);
        return "Job deleted successfully";
    } catch (SchedulerException e) {
        return "Failed to delete job: " + e.getMessage();
    }
}

/**
 * 更新定时任务（通过重新添加实现）
 */
@PutMapping
public String updateJob(@RequestParam String jobName,
                        @RequestParam String jobGroup,
                        @RequestParam String cron,
                        @RequestParam String serviceName) {
    try {
        // 在 QuartzJobService 中，addJob 方法已经实现了更新逻辑（先删除再添加）
        quartzJobService.addJob(jobName, jobGroup, cron, serviceName);
        return "Job updated successfully";
    } catch (SchedulerException e) {
        return "Failed to update job: " + e.getMessage();
    }
}


    /**
     * 暂停定时任务
     */
    @PutMapping("/{jobName}/{jobGroup}/pause")
    public String pauseJob(@PathVariable String jobName,
                           @PathVariable String jobGroup) {
        try {
            quartzJobService.pauseJob(jobName, jobGroup);
            return "Job paused successfully";
        } catch (SchedulerException e) {
            return "Failed to pause job: " + e.getMessage();
        }
    }

    /**
     * 恢复定时任务
     */
    @PutMapping("/{jobName}/{jobGroup}/resume")
    public String resumeJob(@PathVariable String jobName,
                            @PathVariable String jobGroup) {
        try {
            quartzJobService.resumeJob(jobName, jobGroup);
            return "Job resumed successfully";
        } catch (SchedulerException e) {
            return "Failed to resume job: " + e.getMessage();
        }
    }

    /**
     * 立即运行一次任务
     */
    @PostMapping("/{jobName}/{jobGroup}/run")
    public String runOnce(@PathVariable String jobName,
                          @PathVariable String jobGroup) {
        try {
            quartzJobService.runOnce(jobName, jobGroup);
            return "Job triggered successfully";
        } catch (SchedulerException e) {
            return "Failed to trigger job: " + e.getMessage();
        }
    }
}
