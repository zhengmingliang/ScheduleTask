package com.alianga.scheduletask.service;

import com.alianga.scheduletask.job.DynamicJob;
import jakarta.annotation.Resource;
import org.quartz.CronScheduleBuilder;
import org.quartz.CronTrigger;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.TriggerBuilder;
import org.springframework.stereotype.Service;


@Service
public class QuartzJobService {

    @Resource
    private Scheduler scheduler;

    /**
     * 新增/修改任务
     *
     * @param jobName     任务名称
     * @param cron        Cron表达式
     * @param serviceName 调用的业务Bean名称
     */
    public void addJob(String jobName, String jobGroup, String cron, String serviceName) throws SchedulerException {
        // 1. 构建 JobDetail
        JobDetail jobDetail = JobBuilder.newJob(DynamicJob.class)
                .withIdentity(jobName, jobGroup)
                .usingJobData("targetService", serviceName) // 传递参数
                .storeDurably()
                .build();

        // 2. 构建 Trigger (Cron 类型)
        CronScheduleBuilder scheduleBuilder = CronScheduleBuilder.cronSchedule(cron)
                .withMisfireHandlingInstructionDoNothing(); // 错过执行策略

        CronTrigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(jobName, jobGroup)
                .withSchedule(scheduleBuilder)
                .build();

        // 3. 绑定并调度
        // 如果任务已存在，先删除旧的（或者使用 rescheduleJob 更新 trigger）
        if (scheduler.checkExists(JobKey.jobKey(jobName, jobGroup))) {
            scheduler.deleteJob(JobKey.jobKey(jobName, jobGroup));
        }
        scheduler.scheduleJob(jobDetail, trigger);
    }


    /**
     * 删除任务
     */
    public void deleteJob(String jobName, String jobGroup) throws SchedulerException {
        scheduler.deleteJob(JobKey.jobKey(jobName, jobGroup));
    }

    /**
     * 暂停任务
     */
    public void pauseJob(String jobName, String jobGroup) throws SchedulerException {
        scheduler.pauseJob(JobKey.jobKey(jobName, jobGroup));
    }

    /**
     * 恢复任务
     */
    public void resumeJob(String jobName, String jobGroup) throws SchedulerException {
        scheduler.resumeJob(JobKey.jobKey(jobName, jobGroup));
    }

    /**
     * 立即触发一次
     */
    public void runOnce(String jobName, String jobGroup) throws SchedulerException {
        scheduler.triggerJob(JobKey.jobKey(jobName, jobGroup));
    }
}
