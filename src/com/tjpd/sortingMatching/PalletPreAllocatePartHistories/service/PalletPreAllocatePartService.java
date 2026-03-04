package com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service;

import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Component
public class PalletPreAllocatePartService extends WebApplicationObjectSupport implements Job {


    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        clearPalletPreAllocatePart();
    }
    /**
     * 10.33.	定时清理“托盘预分配工件历史表”数据
     */
    public void clearPalletPreAllocatePart(){
        PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService = BeanUtil.getBean(PalletPreAllocatePartHistoriesService.class);
        GotPositionNotReturnResultService gotPositionNotReturnResultService = BeanUtil.getBean(GotPositionNotReturnResultService.class);
        //从配置文件中获取删除“托盘预分配工件历史表”数据的天数
        int palletPreAllocatePartHistoriesDays = SysConfig.getInt("palletPreAllocatePartHistoriesDays");

        String time = "";
        String sql = "select DATE_FORMAT(entity_createdate, '%Y-%m-%d %H:%i:%s') as entity_createdate from pallet_pre_allocate_part_histories ORDER BY entity_createdate desc LIMIT 1";
        List<Map<String, Object>> maxDateTimeList = palletPreAllocatePartHistoriesService.findListBySql(sql, null);
        if(maxDateTimeList.size()>0){
            String maxDateTime = StringUtils.getStringValue(maxDateTimeList.get(0).get("entity_createdate"));
            // 定义日期时间格式
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

            // 解析字符串为LocalDateTime
            LocalDateTime dateTime = LocalDateTime.parse(maxDateTime, formatter);

            // 减去天数
            LocalDateTime result = dateTime.minusDays(palletPreAllocatePartHistoriesDays);
            time = result.format(formatter);
        }else{
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            // 获取当前时间 戳
            long currentTimeMillis = System.currentTimeMillis();
            // 创建Calendar对象并设置为当前时间
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(currentTimeMillis);
            // 将日期向前调整
            calendar.add(Calendar.DATE, -palletPreAllocatePartHistoriesDays);
            // 获取新的时间戳
            long newTimestamp = calendar.getTimeInMillis();
            time = sdf.format(newTimestamp);
        }

        String sql2 = "select request_id from pallet_pre_allocate_part_histories where entity_createdate <= '"+time +"'";
        List<Map<String, Object>> listBySql = palletPreAllocatePartHistoriesService.findListBySql(sql2, null);
        for (Map<String, Object> map : listBySql) {
            String request_id = StringUtils.getStringValue(map.get("request_id"));
            if (StringUtils.isNotEmpty(request_id)){
//                gotPositionNotReturnResultService.delete(request_id);
                gotPositionNotReturnResultService.deleteById(request_id);
            }
        }
        palletPreAllocatePartHistoriesService.deleteByTime(time);
    }

}
