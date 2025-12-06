package com.alianga.scheduletask.job;

import com.alianga.scheduletask.common.SpringContextUtils;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.scheduling.quartz.QuartzJobBean;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Method;

/**
 * 通用任务执行器
 * 所有的定时任务都通过这个Bean入口，利用反射或SpringContext调用具体业务
 */
@Slf4j
public class DynamicJob extends QuartzJobBean {

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        // 获取参数
        String taskName = context.getJobDetail().getKey().getName();
        String serviceName = context.getJobDetail().getJobDataMap().getString("targetService");

        long startTime = System.currentTimeMillis();
        log.info(">>> 任务 [{}] 开始执行...", taskName);

        try {
            // 这里可以利用 SpringContextUtil 获取 Bean 并执行方法
             Object service = SpringContextUtils.getBean(serviceName);
             Method method = service.getClass().getMethod("run");
             method.invoke(service);

            // 模拟业务执行
            Thread.sleep(1000);

        } catch (Exception e) {
            log.error("任务执行失败", e);
            throw new JobExecutionException(e);
        }

        log.info(">>> 任务 [{}] 执行结束，耗时：{}ms", taskName, System.currentTimeMillis() - startTime);
    }
}
