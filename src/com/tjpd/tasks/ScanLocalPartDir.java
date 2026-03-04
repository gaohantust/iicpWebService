package com.tjpd.tasks;

import com.alibaba.fastjson.JSON;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing.ReceiveLocalCasingService;
import com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing.ReceiveLocalPartDrawingService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.util.LinkedHashMap;

public class ScanLocalPartDir extends WebApplicationObjectSupport implements Job {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveLocalCasingSF.class);//新增
    private final LogService logService = new LogService();
    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {

        ReceiveLocalPartDrawingService receiveLocalPartDrawingService = BeanUtil.getBean(ReceiveLocalPartDrawingService.class);
        try {
            receiveLocalPartDrawingService.execute();
        } catch (Exception e) {
            e.printStackTrace();
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("ERROR",e.getStackTrace());
            LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
            hashMap.put("ERROR",e.getMessage());
            log.error(logService.formatMap("定时扫描图纸导入异常", "TZJX", JSON.toJSONString(linkedHashMap),hashMap));
        }
    }
}
