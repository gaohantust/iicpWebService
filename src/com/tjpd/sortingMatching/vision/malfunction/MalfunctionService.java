package com.tjpd.sortingMatching.vision.malfunction;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.stopOrRecoverLine.service.StopOrRecoverLineService;
import com.tjpd.sortingMatching.vision.stackTransfer.StackTransferService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;


@Service
public class MalfunctionService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(MalfunctionService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;

    @Autowired
    private StopOrRecoverLineService stopOrRecoverLineService;

    /* 接收桁架或机器人故障
     *
     * 入参：robot_station 机器人工位编号
     * */
    public Map<String,Object> malfunction(String robot_station, JSONObject jsonObject, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap) {
        Map<String,Object> returnMap = new HashMap<>();
        String logStationNo = "XTJK";
        String logMsg = "";

        String jsonStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);

        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //如果不是HTTP交互
        if(!"1".equals(visionInterfaceType)) {
            keyFieldsMap.put("vision_interface_type","共享文件夹");
        }else {
            keyFieldsMap.put("vision_interface_type","HTTP");
        }

        keyFieldsMap.put("MODULE", "故障");
        keyFieldsMap.put("STATION_NO3", robot_station);


        if (StringUtils.isEmpty(robot_station)) {
            logMsg = "从视觉子系统接收【接收桁架或机器人故障】三级工位编号（robot_station）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        Station stationByNo = stationService.getStationByNo(robot_station);
        if (stationByNo == null) {
            logMsg = "从视觉子系统接收【接收桁架或机器人故障】三级工位编号（robot_station）不存在";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        logStationNo = stationByNo.getStationNoL1();
        atomicReference.set(logStationNo);
        keyFieldsMap.put("STATION_NO1", logStationNo);

        if (stationByNo.getStationLevel() != 3) {
            logMsg = "从视觉子系统接收【接收桁架或机器人故障】三级工位编号（robot_station）应为三级工位";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }


        //。如果机器人分拣工位和机器人码盘工位，此参数为2（机器人小件输送线），
        // 如果桁架分拣和桁架码盘，此参数为3（桁架中大件输送线）。

        int scope = 0;
        int stationTypeL1 = stationByNo.getStationTypeL1();
        if (stationTypeL1 == 1101 || stationTypeL1 == 1102 || stationTypeL1 == 1401) {
            scope = 2;
        } else if (stationTypeL1 == 1201 || stationTypeL1 == 1202 || stationTypeL1 == 1203
                || stationTypeL1 == 1501 || stationTypeL1 == 1502) {
            scope = 3;
        }


        // 调用“启用或停用工位公共方法”公共方法。
        stopOrRecoverLineService.enableOrDisableStations(1,scope,4);
        logMsg = "从视觉子系统接收【接收桁架或机器人故障】接收成功";
        returnMap.put("response_result","0");
        returnMap.put("response_data",logMsg);
        log.info(logService.formatMap(logMsg, logStationNo, jsonStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
        return returnMap;
    }
}
