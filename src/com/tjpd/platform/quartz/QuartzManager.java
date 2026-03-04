package com.tjpd.platform.quartz;

import com.tjpd.platform.quartz.domain.Quartz;
import com.tjpd.platform.quartz.service.QuartzService;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: QuartzManager
 * @Description: TODO 定时任务管理器
 * @date 2017年11月15日 下午4:57:29
 */
@Service
@Lazy
public class QuartzManager {
    private static final Logger logger = Logger.getLogger(QuartzManager.class);
    private SchedulerFactoryBean schedulerFactory;
    private QuartzService quartzService;
    private Scheduler scheduler;
    private List<Quartz> jobs;
    private Set<String> jobKeys = new HashSet<String>();

    @Autowired
    public QuartzManager(QuartzService quartzService, SchedulerFactoryBean schedulerFactory) {
        logger.info("================任务管理器启动===================");
        this.quartzService = quartzService;
        this.schedulerFactory = schedulerFactory;
        scheduler = this.schedulerFactory.getScheduler();
        initJob();
        deploy();// 部署
    }

    private void initJob() {
        jobs = quartzService.findUsedQuartz();
    }

    private void deploy() {
        for (Quartz job : jobs) {
            deployJob(job);
        }
        startJobs();// 启动所有任务
    }

    public void deployJob(Quartz job) {
        if (!job.getValid()) {
            String key = job.getCode();
            if (jobKeys.contains(key)) {
                removeJob(key);
            }
            return;
        }
        Class<Job> jobClass = getClass(job.getTarget());
        if (jobClass == null) {
            return;
        }
        if (StringUtils.isNotEmpty(job.getType()) && StringUtils.equals(job.getType(), "1")) {
            addExtendJob(job.getCode(), jobClass, Long.parseLong(job.getFreq()));
        } else {
            addJob(job.getCode(), jobClass, job.getFreq());
        }
    }

    @SuppressWarnings("unchecked")
    private Class<Job> getClass(String classPath) {
        try {
            Class<?> clz = Class.forName(classPath);
            if (Job.class.isAssignableFrom(clz)) {
                return (Class<Job>) clz;
            }
        } catch (Exception e) {
            logger.error("无法注册" + classPath + "任务，类不存在");
        }
        return null;
    }

    /**
     * @param @param jobName
     * @param @param jobClass
     * @param @param cron
     * @return void
     * @throws
     * @Title: addJob
     * @Description: TODO 添加JOB
     * @author LZ.T
     */
    public void addJob(String jobName, Class<? extends Job> jobClass, String cron) {
        try {
            if (jobKeys.contains(jobName)) {
                removeJob(jobName);
            }
            // 任务名任务执行类
            JobDetail jobDetail = JobBuilder.newJob(jobClass).withIdentity(jobName).build();
            // 触发器
            TriggerBuilder<Trigger> triggerBuilder = TriggerBuilder.newTrigger();
            triggerBuilder.withIdentity(jobName);
            triggerBuilder.startNow();
            // 触发器时间设定
            triggerBuilder.withSchedule(CronScheduleBuilder.cronSchedule(cron));
            // 创建Trigger对象
            CronTrigger trigger = (CronTrigger) triggerBuilder.build();
            // 调度容器设置JobDetail和Trigger
            scheduler.scheduleJob(jobDetail, trigger);
            jobKeys.add(jobName);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void addExtendJob(String jobName, Class<? extends Job> jobClass, long intervalInMillis) {
        try {
            if (jobKeys.contains(jobName)) {
                removeJob(jobName);
            }
            // 任务名任务执行类
            JobDetail jobDetail = JobBuilder.newJob(jobClass).withIdentity(jobName).build();
            Date startTime = new Date();
            startTime.setTime(startTime.getTime());
            SimpleTrigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(jobName)// 定义名字和组
                    .startAt(startTime)//定义开始时间
                    .withSchedule(    //定义任务调度的时间间隔和次数
                            SimpleScheduleBuilder
                                    .simpleSchedule()
                                    .withIntervalInMilliseconds(intervalInMillis)//定义时间间隔是2秒
                                    .withRepeatCount(SimpleTrigger.REPEAT_INDEFINITELY)//定义重复执行次数是无限次
                    )
                    .build();
            // 调度容器设置JobDetail和Trigger
            scheduler.scheduleJob(jobDetail, trigger);
            jobKeys.add(jobName);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void modifyJobTime(String jobName, String cron) {
        try {
            TriggerKey triggerKey = TriggerKey.triggerKey(jobName);
            CronTrigger trigger = (CronTrigger) scheduler.getTrigger(triggerKey);
            if (trigger == null) {
                return;
            }

            String oldTime = trigger.getCronExpression();
            if (!oldTime.equalsIgnoreCase(cron)) {
                /** 方式一 ：调用 rescheduleJob 开始 */
                // 触发器
                TriggerBuilder<Trigger> triggerBuilder = TriggerBuilder.newTrigger();
                // 触发器名,触发器组
                triggerBuilder.withIdentity(jobName);
                triggerBuilder.startNow();
                // 触发器时间设定
                triggerBuilder.withSchedule(CronScheduleBuilder.cronSchedule(cron));
                // 创建Trigger对象
                trigger = (CronTrigger) triggerBuilder.build();
                // 方式一 ：修改一个任务的触发时间
                scheduler.rescheduleJob(triggerKey, trigger);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * @param jobName
     * @param jobGroupName
     * @param triggerName
     * @param triggerGroupName
     * @Description: 移除一个任务
     */
    public void removeJob(String jobName) {
        try {
            TriggerKey triggerKey = TriggerKey.triggerKey(jobName);
            scheduler.pauseTrigger(triggerKey);// 停止触发器
            scheduler.unscheduleJob(triggerKey);// 移除触发器
            scheduler.deleteJob(JobKey.jobKey(jobName));// 删除任务
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * @param
     * @return void
     * @throws
     * @Title: startJobs
     * @Description: TODO 启动所有定时任务
     * @author LZ.T
     */
    public void startJobs() {
        try {
            scheduler.startDelayed(60); //任务调度启动,延时1分钟后开始执行
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * @param
     * @return void
     * @throws
     * @Title: shutdownJobs
     * @Description: TODO 关闭所有定时任务
     * @author LZ.T
     */
    public void shutdownJobs() {
        try {
            if (scheduler.isStarted()) {
                scheduler.shutdown();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
