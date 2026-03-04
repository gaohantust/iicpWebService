package com.tjpd.sorting.task;

import com.tjpd.platform.util.system.BeanUtil;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

@Component
public class FlowwareJob  extends WebApplicationObjectSupport implements Job {
    /**
     * 定时处理流件定时器
     * @param jobExecutionContext
     * @throws JobExecutionException
     */
    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        FlowwareService flowwareService = BeanUtil.getBean(FlowwareService.class);
        flowwareService.flowwareProcessing();
    }
}
