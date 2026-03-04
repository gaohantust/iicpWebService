package com.tjpd.matching.ccs.standardpart;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;

import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 *4.16.ATS向LES同步标准工件接口
 * */
@Service
public class SynchronizeStandardPartService {
    protected final static Logger log = LoggerFactory.getLogger(SynchronizeStandardPartService.class);
    private LogService logService = new LogService();
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    /**
     * @param standardParts List<StandardParts> 标准工件实体列表
     * @param operationType int 操作类型
     *
     * */
    public void synchronizeStandardPart(List<StandardParts> standardParts,int operationType){
        String logStationNo = "TZJX";
        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        //（2）获取“ATS向LES同步标准工件”接口的URL和状态。
        // 根据接口id“”，调用“调取缓存数据通用方法”获取接口URL和状态。
        // 如果没有取到接口URL，记录信息日志“【ATS向LES同步标准工件】接口URL为空，不发送”，结束处理。
        // 如果状态为“0未启用”，记录信息日志“【ATS向LES同步标准工件】接口未启用，不发送”，结束处理。
        String interfaceUrl = standardPartsService.getInterfaceUrl("6116");
        if(StringUtils.isEmpty(interfaceUrl)){
            String logMsg = "【ATS向LES同步标准工件】接口URL为空，不发送";
            JSONObject requestJson = new JSONObject();
            requestJson.put("parts",standardParts);
            requestJson.put("operationType",operationType);
            log.error(logService.formatMap(logMsg, logStationNo, JSONObject.toJSONString(requestJson, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            return;
        }
        //（3）取得“工厂编号”。从“设备表”查询“设备编码（equipment_code）”为系统参数中“系统代码”参数值的记录，然后取得该记录的“工厂编号”属性值。
        EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code", standardPartsService.getParam("sys_code"));
        String factoryId = equipmentInfo.getFactory_no();

        //（4）根据“工厂编号”、入参“操作类型”、入参“标准工件实体列表”，组织“ATS向LES同步标准工件”的接口报文发送给LES系统。
        IicpRequestBody requestBody = new IicpRequestBody();
        requestBody.setRequest_code(UUID.randomUUID().toString());
        requestBody.setRequest_name("ATS向LES同步标准工件接口");
        requestBody.setRequest_time(String.valueOf(System.currentTimeMillis()));
        requestBody.setFactoryId(factoryId);
        JSONArray partsJsonArray = new JSONArray();
        String partModes = "";
        for(StandardParts sp : standardParts){
            String partModel = sp.getPart_model();
            String partFileName = sp.getImage_path();
            double partLength = sp.getPart_length();
            double partWidth = sp.getPart_width();
            double paetThickness = sp.getPart_thickness();
            double partWeight = sp.getPart_weight();
            int sizeTypeNo = sp.getSize_type_no();
            int partVersion = sp.getVersion();
            JSONObject partJsonObject = new JSONObject();
            partJsonObject.put("operation_type",operationType);
            partJsonObject.put("part_model",partModel);
            partModes = partModes+partModel+",";
            if (operationType!=3){
                partJsonObject.put("part_file_name",partFileName);
                partJsonObject.put("part_length",partLength);
                partJsonObject.put("part_width",partWidth);
                partJsonObject.put("part_thickness",paetThickness);
                partJsonObject.put("part_weight",partWeight);
                partJsonObject.put("size_type_no",sizeTypeNo);
                partJsonObject.put("part_version",partVersion);
            }
            partsJsonArray.add(partJsonObject);
        }
        requestBody.setRequest_data(partsJsonArray);

        String requestBodyStr = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue);
        Map<String, Object> returnMap = null;
        JSONObject response = null;
        keyFieldsMap.put("PART_MODEL",partModes);
        try {
            returnMap = PostUtil.sendPost("6116",interfaceUrl, requestBodyStr);
            Object responseObj = returnMap.get("response");
            response = JSONObject.parseObject(StringUtils.getStringValue(responseObj));
            String status = returnMap.get("status").toString();
            if("200".equals(status)){
                String logMsg = "【ATS向LES同步标准工件】发送成功";
                log.info(logService.formatMap(logMsg, logStationNo, requestBodyStr + JSONObject.toJSONString(response, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
            }else{
                String logMsg = "【ATS向LES同步标准工件】发送失败";
                log.error(logService.formatMap(logMsg, logStationNo, requestBodyStr + JSONObject.toJSONString(response, SerializerFeature.WriteMapNullValue) , keyFieldsMap));
                sendFailureMessagesService.addFailuerMessage(11, requestBodyStr,new Date(),interfaceUrl,"6116",1,0,"","",logStationNo,keyFieldsMap);
            }
        } catch (Exception e) {
            keyFieldsMap.put("ERROR", e.getMessage());
            log.error(logService.formatMap("【ATS向LES同步标准工件】出现异常", logStationNo, requestBodyStr, keyFieldsMap));
            sendFailureMessagesService.addFailuerMessage(11, requestBodyStr,new Date(),interfaceUrl,"6116",1,0,"","",logStationNo,keyFieldsMap);
        }
    }
}
