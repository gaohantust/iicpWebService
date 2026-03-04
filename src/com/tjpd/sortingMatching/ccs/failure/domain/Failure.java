package com.tjpd.sortingMatching.ccs.failure.domain;

import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.sortingMatching.ccs.failure.service.FailureService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

@Component
/*
* 反馈分拣系统故障
* */
public class Failure extends WebApplicationObjectSupport implements Job {

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        FailureService failureService = BeanUtil.getBean(FailureService.class);
        failureService.failure();
    }
}
