package com.tjpd.sortingMatching.ccs.heartbeat.domain;

import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.sortingMatching.ccs.heartbeat.service.HeartbeatService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

@Component
public class Heartbeat extends WebApplicationObjectSupport implements Job {
    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        HeartbeatService heartbeatService = BeanUtil.getBean(HeartbeatService.class);
        heartbeatService.heartbeat();
    }
}
