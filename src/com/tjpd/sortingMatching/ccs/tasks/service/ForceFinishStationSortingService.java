package com.tjpd.sortingMatching.ccs.tasks.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.controller.StationController;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.tookAwayAbnormalPallet.controller.TookAwayAbnormalPalletController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;

@Service
public class ForceFinishStationSortingService {
    private final static Logger log = LoggerFactory.getLogger(TookAwayAbnormalPalletController.class);
    private LogService logService = new LogService();

    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private StationController stationController;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private StationService stationService;

    /**
     * 数据正确性验证
     * @param requestJsonObject
     * @param stationNo
     * @param keyFieldsMap
     * @return
     */
    public IicpResponseBody validate(JSONObject requestJsonObject, String stationNo, LinkedHashMap<String, Object> keyFieldsMap){
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        stationNo = "XTJK";
        String logMsg = "";
        String requestJSONString = JSON.toJSONString(requestJsonObject, SerializerFeature.WriteMapNullValue);

        String requestCode = requestJsonObject.getString("request_code");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setRequest_code(requestCode);
        iicpResponseBody.setStationNo1(stationNo);
        iicpResponseBody.setResponse_result(0);

        JSONObject jsonObject = requestJsonObject.getJSONObject("request_data");
        if(jsonObject.isEmpty()){
            logMsg = "从中控系统接收【接收强制结束工位分拣】request_data不能为空";
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        //验证“任务编号”是否为空。
        String taskNo =  jsonObject.getString("task_no");
        if(StringUtils.isNotEmpty(taskNo)){
            keyFieldsMap.put("task_no",taskNo);
        }
        String requester = jsonObject.getString("requester");
        //验证“分拣工位号”是否为空。
        String stationNo2 = jsonObject.getString("station_no");
        if(StringUtils.isEmpty(stationNo2)){
            if("PLC".equals(requester)){
                logMsg = "从PLC系统接收【接收强制结束工位分拣】分拣工位号（station_no）不能为空";
            }else{
                logMsg = "从中控系统接收【接收强制结束工位分拣】分拣工位号（station_no）不能为空";
            }
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }

        //验证“分拣工位号”是否存在。
        Station station2 = receiveTaskService.getStationByNo(stationNo2);
        if(station2 == null){
            if("PLC".equals(requester)){
                logMsg = "从PLC系统接收【接收强制结束工位分拣】分拣工位号（station_no）不存在";
            }else{
                logMsg = "从中控系统接收【接收强制结束工位分拣】分拣工位号（station_no）不存在";
            }
            iicpResponseBody.setResponse_result(2);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }
        stationNo = station2.getStationNoL1();
        iicpResponseBody.setStationNo1(stationNo);
        keyFieldsMap.put("station_no2",stationNo2 + "，" + station2.getStationShortName());
        //验证分拣工位类型是否为停靠位
        int stationLevel = station2.getStationLevel();
        if(2 != stationLevel){
            if("PLC".equals(requester)){
                logMsg = "从PLC系统接收【接收强制结束工位分拣】分拣工位号（station_no）工位类型不是停靠位";
            }else{
                logMsg = "从中控系统接收【接收强制结束工位分拣】分拣工位号（station_no）工位类型不是停靠位";
            }
            iicpResponseBody.setResponse_result(3);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }

        //验证“分拣工位号”是否禁用。
        int stationStaus = station2.getStatus();
        if(1 != stationStaus){
            if("PLC".equals(requester)){
                logMsg = "从PLC系统接收【接收强制结束工位分拣】分拣工位号（station_no）已禁用";
            }else{
                logMsg = "从中控系统接收【接收强制结束工位分拣】分拣工位号（station_no）已禁用";
            }
            iicpResponseBody.setResponse_result(4);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }


        if(StringUtils.isEmpty(taskNo)){
            if("PLC".equals(requester)){
                logMsg = "从PLC系统接收【接收强制结束工位分拣】任务编号（task_no）不能为空";
            }else{
                logMsg = "从中控系统接收【接收强制结束工位分拣】任务编号（task_no）不能为空";
            }
            iicpResponseBody.setResponse_result(5);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }

        //验证“任务编号”是否存在。
        Tasks tasks = receiveTaskService.findByField("task_no",taskNo);
        if(tasks == null){
            if("PLC".equals(requester)){
                logMsg = "从PLC系统接收【接收强制结束工位分拣】任务编号（task_no）不存在";
            }else{
                logMsg = "从中控系统接收【接收强制结束工位分拣】任务编号（task_no）不存在";
            }
            iicpResponseBody.setResponse_result(6);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }

        //验证当前任务是否正在执行。
        int taskStatus = tasks.getTask_status();
        if(1 != taskStatus){
            if("PLC".equals(requester)){
                logMsg = "从PLC系统接收【接收强制结束工位分拣】当前任务不是执行中的任务，无法强制结束";
            }else{
                logMsg = "从中控系统接收【接收强制结束工位分拣】当前任务不是执行中的任务，无法强制结束";
            }
            iicpResponseBody.setResponse_result(7);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }

        String taskStationNo2 = tasks.getStation_no();
        if(!stationNo2.equals(taskStationNo2)){
            if("PLC".equals(requester)){
                logMsg = "从PLC系统接收【接收强制结束工位分拣】任务编号（task_no）与工位号不对应";
            }else{
                logMsg = "从中控系统接收【接收强制结束工位分拣】任务编号（task_no）与工位号不对应";
            }
            iicpResponseBody.setResponse_result(8);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            return iicpResponseBody;
        }

        List<Station> stationList = stationService.findListByField("parentId", stationNo2);
        //修改工位运行状态表工位运行状态表为3
        StationRunStatus stationRunStatus = stationRunStatusService.findByID(stationList.get(0).getId());
        stationRunStatus.setSafety_mark_status(3);
        stationRunStatusService.save(stationRunStatus);

        return iicpResponseBody;
    }

    /**
     * 业务逻辑处理
     * @param requestJsonObject
     * @param stationNo
     * @param keyFieldsMap
     * @return
     */
    public IicpResponseBody process(JSONObject requestJsonObject, String stationNo, LinkedHashMap<String, Object> keyFieldsMap){
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        String requestJSONString = JSON.toJSONString(requestJsonObject, SerializerFeature.WriteMapNullValue);

        String requestCode = requestJsonObject.getString("request_code");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setRequest_code(requestCode);
        iicpResponseBody.setResponse_result(0);
        JSONObject jsonObject = requestJsonObject.getJSONObject("request_data");
        String stationNo2 = jsonObject.getString("station_no");
        String requester = jsonObject.getString("requester");
        String logMsg = "从中控系统接收【接收强制结束工位分拣】接收成功";
        if("PLC".equals(requester)){
            logMsg = "从PLC系统接收【接收强制结束工位分拣】接收成功";
        }
        iicpResponseBody.setResponse_data(logMsg);
        log.info(logService.formatMap(logMsg, stationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        //调用“StationController”类中的“stopsorting”方法（入参二级停靠位，结束方式为“2”）进行强制结束。
        stationController.stopSorting(stationNo2,2);
        return iicpResponseBody;
    }
}
