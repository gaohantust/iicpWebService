package com.tjpd.extension.gqgfj.ccs;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.heartbeat.service.HeartbeatService;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class GqgHeartbeatService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(HeartbeatService.class);//新增
    private final LogService logService = new LogService();
    public static Integer EquipmentInfoStatus = 0;//设备状态
    public static Boolean isPrintLog = false;
    public static Integer isSendSuccess = 1;//0发送成功；1发送失败

    @Autowired
    private EquipmentInfoService equipmentInfoService;
    @Autowired
    private StationService stationService;
    @Autowired
    private RedisService redisService;

    private static SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
    private File logFile = new File(Global.LOG_DIR +"heartbeat.txt");

    public void heartbeat() {
        Date dealStartTime = new Date();
        List<EquipmentInfo> equipmentInfos = equipmentInfoService.findAll();
        if(!equipmentInfos.isEmpty()){
            EquipmentInfo equipmentInfo = equipmentInfos.get(0);
            int equipmentInfoStatus = equipmentInfo.getStatus();
            List<Object> list = new ArrayList<>();
            Map<String, Object> map = new HashMap<>();
            String equipment_code = equipmentInfo.getEquipment_code();
            map.put("device_code", equipment_code);
            list.add(map);
            //准备请求体
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            IicpRequestBody sanyRequestBody = new IicpRequestBody();
            String request_code = UUID.randomUUID().toString();
            sanyRequestBody.setRequest_code(request_code);
            sanyRequestBody.setRequest_name("中控子系统接收分拣系统心跳信号");
            sanyRequestBody.setRequest_time(sdf.format(new Date()));
            sanyRequestBody.setRequest_data(list);
            //记日志用
            String logMsg;
            String logStationNo = "XTJK";
            Map<String, Object> keyFieldsMap = new LinkedHashMap<>();

            keyFieldsMap.put("REQUEST_ID", request_code);
            keyFieldsMap.put("MODULE","心跳");
            keyFieldsMap.put("DETAIL","当前设备编码["+equipment_code+"]");

            //获取发送URL。
            String postUrl = equipmentInfoService.getInterfaceUrl("1109");
            Date dealEndTime = new Date();
            String status = "500";
            Map<String, Object> returnMap = new HashMap<>();
            if (StringUtils.isNotEmpty(postUrl)) {
                boolean isFlag = false;
                try {
                    sanyRequestBody.setStationNo1(logStationNo);
                    returnMap = PostUtil.sendPost("1109",postUrl, JSON.toJSONString(sanyRequestBody));
                    status = StringUtils.getStringValue(returnMap.get("status"));
                } catch (Exception e) {
                    isFlag = true;
                }

                if(isFlag){
                    redisService.set(Global.redis_systemMoniterCcsHeartBeatOK,false);
                }else{
                    redisService.set(Global.redis_systemMoniterCcsHeartBeatOK,true);
                }


                isPrintLog = false;
                if(EquipmentInfoStatus != equipmentInfoStatus) {
                    //如果设备状态改变了需要打印日志
                    isPrintLog = true;
                }
                if("200".equals(status) && isSendSuccess != 200){
                    //如果本次发送成功了并且上次发送失败了，需要打印日志
                    isPrintLog = true;
                }
                if(!"200".equals(status) && isSendSuccess == 200){
                    //如果本次发送失败了并且上次发送成功了，需要打印日志
                    isPrintLog = true;
                }

                isSendSuccess = StringUtils.getIntegerValue(status);
                EquipmentInfoStatus = equipmentInfoStatus;

                if(isPrintLog){
                    if ("200".equals(status)) {
                        logMsg = "向中控子系统发送【反馈分拣系统心跳信号】发送成功";
                        log.info(logService.formatMap(logMsg, logStationNo,
                                JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(returnMap), keyFieldsMap));
                    } else {
                        keyFieldsMap.put("ERROR","当前设备编码["+equipment_code+"]");
                        logMsg = "向中控子系统发送【反馈分拣系统心跳信号】发送失败";
                        log.error(logService.formatMap(logMsg, logStationNo,
                                JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(returnMap), keyFieldsMap));
                    }
                }

                if ("0".equals(stationService.getParam("production_environment"))) {
                    String logStr = dateFormat.format(dealStartTime) + "向中控子系统发送【反馈分拣系统心跳信号】：" + JSONObject.toJSONString(sanyRequestBody,
                            SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty)
                            + "，耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms\n";
                    try {
                        FileUtils.writeStringToFile(logFile, logStr, true);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}
