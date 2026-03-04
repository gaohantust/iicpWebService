package com.tjpd.sortingMatching.ccs.failure.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.fault.damain.Fault;
import com.tjpd.common.fault.service.FaultService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class FailureService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(FailureService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private FaultService faultService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;

    private static SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
    private File logFile = new File(Global.LOG_DIR +"failure.txt");
    public void failure() {
        Date dealStartTime = new Date();
        List<Fault> faultList = faultService.findAll();
        List<EquipmentInfo> equipmentInfos = equipmentInfoService.findAll();
        //如果故障表存在故障数据，组织数据发给中控
        if (!faultList.isEmpty()&&!equipmentInfos.isEmpty()){
            Map<String, Object> map = new HashMap<>();
            EquipmentInfo equipmentInfo = equipmentInfos.get(0);
            map.put("device_code", equipmentInfo.getEquipment_code());
            map.put("status", 3);
            List<Map<String, Object>> errorList = new ArrayList<>();
            List<String> errorList_log = new ArrayList<>();
            Integer priority;            //故障等级（1：低，2：中，3高）
            String ng_type ;            //异常类型（设备状态为3时必传，由下料切割中控给出）
            String ng_message;          //故障信息（设备状态为3时必传）
            String ng_code;
            for (Fault fault : faultList) {
                priority = fault.getFault_priority();
                ng_type = fault.getFault_type();
                ng_message = fault.getFault_message();
                ng_code = fault.getId();
                Map<String, Object> faultMap = new HashMap<>();
                faultMap.put("priority",priority);
                faultMap.put("ng_type",ng_type);
                faultMap.put("ng_message",ng_message);
                faultMap.put("ng_code",ng_code);
                errorList_log.add("当前设备编码["+equipmentInfo.getEquipment_code()+"]，故障信息["+ng_message+"]，故障等级["+priority+"]");
                errorList.add(faultMap);
            }
            map.put("error_detailed",errorList);
            //准备请求体
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            IicpRequestBody sanyRequestBody = new IicpRequestBody();
            String request_code = UUID.randomUUID().toString();
            sanyRequestBody.setRequest_code(request_code);
            sanyRequestBody.setRequest_name("中控子系统接收分拣系统故障信号");
            sanyRequestBody.setRequest_time(sdf.format(new Date()));
            sanyRequestBody.setRequest_data(map);

            //获取url
            String url = faultService.getInterfaceUrl("1110");
            String logMsg;
            String logStationNo = "XTJK";
            Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("REQUEST_ID",request_code);
            keyFieldsMap.put("MODULE","心跳");
            keyFieldsMap.put("DETAIL",errorList_log.toArray());
            Date dealEndTime = new Date();
            if (StringUtils.isNotEmpty(url)) {
                try {
                    sanyRequestBody.setStationNo1(logStationNo);
                    Map<String, Object> returnMap = PostUtil.sendPost("1110",url, JSON.toJSONString(sanyRequestBody));
                    String status = StringUtils.getStringValue(returnMap.get("status"));
                    if ("200".equals(status)){
                        logMsg = "向中控子系统发送【分拣系统故障】成功";
                        log.info(logService.formatMap(logMsg, logStationNo,
                                JSON.toJSONString(sanyRequestBody)+JSON.toJSONString(returnMap), keyFieldsMap));
                        //发送成功后，清楚故障表记录
                        faultService.deleteAll();
                    }else {
                        keyFieldsMap.put("ERROR",errorList_log.toArray());
                        logMsg = "向中控子系统发送【分拣系统故障】通讯失败";
                        log.error(logService.formatMap(logMsg, logStationNo,
                                JSON.toJSONString(sanyRequestBody)+JSON.toJSONString(returnMap), keyFieldsMap));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if ("0".equals(equipmentInfoService.getParam("production_environment"))) {
                    String logStr = dateFormat.format(dealStartTime) + "向中控子系统发送【分拣系统故障】：" + JSONObject.toJSONString(sanyRequestBody,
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


