package com.tjpd.extension.synxfj;

import com.tjpd.platform.util.system.BeanUtil;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.web.context.support.WebApplicationObjectSupport;

public class SynxfjPalletReadyServiceTask extends WebApplicationObjectSupport implements Job {
    private static boolean isRunning = false;
    public static boolean isIsRunning() {
        return isRunning;
    }
    public static synchronized void setIsRunning(boolean isRunning) {
        SynxfjPalletReadyServiceTask.isRunning = isRunning;
    }
    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        if (isIsRunning()) {
            return;
        }
        SynxfjPalletReadyService synxfjPalletReadyService = BeanUtil.getBean(SynxfjPalletReadyService.class);
        setIsRunning(true);
        try{
            synxfjPalletReadyService.noRfidInfoCallPallet();
        }catch (Exception e){
        } finally {
            setIsRunning(false);
        }
    }
}
