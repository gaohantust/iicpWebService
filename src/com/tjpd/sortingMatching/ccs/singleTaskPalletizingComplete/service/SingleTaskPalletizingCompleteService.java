package com.tjpd.sortingMatching.ccs.singleTaskPalletizingComplete.service;

import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.steelRealtimes.service.SteelRealTimesService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 *发送单张钢板码盘完成报工处理类
 **/
@Service
public class SingleTaskPalletizingCompleteService {
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private SteelRealTimesService steelRealTimesService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    /*
    * 反馈单张钢板码盘完成报工
    * @param task_no 任务编号（批次号）。
    * */
    public void singleTaskPalletizingComplete(String task_no){
//        //获取发送URL
//        String url = palletPreAllocatePartRealtimesService.getInterfaceUrl("1114");
//        //托盘预分配工件实时表数据
//        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByTaskNo(task_no);
//        if (palletPreAllocatePartRealtimes.isEmpty()){
//            //组织上报数据
//            List<Map<String, Object>> tasks = new ArrayList<>();
//            Map<String, Object> dataMap = new HashMap<>();
//            Map<String, Object> map = new HashMap<>();
//            Tasks task = receiveTaskService.findByField("task_no", task_no);
//            map.put("task_no", task_no);
//            map.put("casing_model", task.getCasing_model());
//            tasks.add(map);
//            dataMap.put("tasks",tasks);
//            //准备请求体
//            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//            SanyRequestBody sanyRequestBody = new SanyRequestBody();
//            sanyRequestBody.setRequest_code(UUID.randomUUID().toString());
//            sanyRequestBody.setRequest_name("中控系统接收任务解析结果");
//            sanyRequestBody.setRequest_time(sdf.format(new Date()));
//            sanyRequestBody.setRequest_data(dataMap);
//            Map<String, Object> returnMap = new HashMap<>();
//            try {
//                returnMap = PostUtil.sendPost(url, JSONUtil.getJson(sanyRequestBody));
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
//            //(3)处理业务数据
//            //删除“钢板信息实时表”
//            steelRealTimesService.deleteByTaskNo(task_no);
//        }


    }
}
