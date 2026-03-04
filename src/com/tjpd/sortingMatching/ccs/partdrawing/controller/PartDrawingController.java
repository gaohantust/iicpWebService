package com.tjpd.sortingMatching.ccs.partdrawing.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.matching.errorcode.CcsErrorCode;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.tasks.ReceiveLocalCasingSF;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.UnsupportedEncodingException;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author zhangyong
 * @date 2023/10/8 8:37
 */
@Controller
@RequestMapping("/sortingMatching/ccs/partdrawing")
public class PartDrawingController extends BaseController<BusinessEntity> {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveLocalCasingSF.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private LogUtil logUtil;
    @Autowired
    private StationService stationService;

    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;
    /**
     * LES向ATS发送标准工件图纸(配盘合盘)
     */
    @RequestMapping("/receivePartDrawing.do")
    @ResponseBody
    public IicpResponseBody autoReceivePartDrawing(@RequestBody IicpRequestBody data) throws Exception {
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        try {
            JSONObject jsonObject = JSONObject.parseObject(JSON.toJSONString(data));
            iicpResponseBody = process(jsonObject);
        }catch (Exception e){
            String logMsg ="LES向ATS发送标准工件图纸处理异常";
            logException("XTJK",e,logMsg,1,keyFieldsMap,JSON.toJSONString(data),iicpResponseBody);
        }
        return iicpResponseBody;
    }


    public IicpResponseBody process(JSONObject receiveJsonObject) throws Exception {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();

        JSONObject request_data = receiveJsonObject.getJSONObject("request_data");
        JSONArray parts = request_data.getJSONArray("parts");


        //（1）根据入参组织报文（其中requestId字段是入参jsonObject中request_code）。
        String requestId = receiveJsonObject.getString("request_code");//请求报文ID
        JSONObject sendJsonObject = new JSONObject();
        sendJsonObject.put("requestId",requestId);//请求报文ID
        hashMap.put("REQUEST_ID",requestId);
        //（2）调用《分拣子系统数据接口》中“2.1.下发工件图”接口，得到code和message。
        //监控中心网址前缀
        String monitorCenterUrl = stationService.getParam("monitor_center_url");
        //下发工件图路径
        String postUrl = monitorCenterUrl + "/iicp/drawing/issuePartDrawing";

        //ArrayList<Object> partsArray = new ArrayList<>();
        //ArrayList<Object> partJsonObject = new ArrayList<>();
        JSONArray partJsonObject = new JSONArray();
        String[] partModelGroup = new String[parts.size()];
        for (int i = 0; i < parts.size(); i++) {
            JSONObject partJson = (JSONObject) parts.get(i);
            JSONObject jsonObject = new JSONObject();
            String part_model = partJson.getString("part_model");
            partModelGroup[i]=part_model;
            jsonObject.put("partModel",part_model);//工件型号，工件型号名称
            jsonObject.put("partThickness",partJson.getDouble("part_thickness"));//工件厚度（mm） 用于码盘策略 默认值为0
            jsonObject.put("partWeight",partJson.getDouble("part_weight"));//工件重量（单位kg） 有些客户必须 默认值为0
            jsonObject.put("sizeType",partJson.getInteger("size_type_no"));//工件尺寸类型 未提供值则取配置表参数值
            jsonObject.put("partUrl",partJson.getString("part_file_url"));//工件图文件路径 http:// 或 ftp:// 文件扩展名必须为.dxf或.json
            Integer codingMode = Integer.parseInt(stationService.getParam("coding_mode"));
            jsonObject.put("codingMode",codingMode);//打码处理方式 具体取值参考“下发套料图”接口相关属性描述
            jsonObject.put("processRoute","");//工艺路线 用于码盘策略
            jsonObject.put("machineType","");//机型 用于码盘策略
            jsonObject.put("graphCodeContent","");//图形码打码内容
            jsonObject.put("plainCodeContent","");//明码打码内容
            jsonObject.put("partVersion",partJson.getString("part_version"));//工件版本号
            jsonObject.put("other",new HashMap<Object,Object>());//工件其它扩展字段
            partJsonObject.add(jsonObject);
        }
        hashMap.put("PART_MODEL",partModelGroup);
        sendJsonObject.put("parts",partJsonObject);
        Integer source = request_data.getInteger("source");
        if (source==null||source==0){
            sendJsonObject.put("source",1);
        }else{
            sendJsonObject.put("source",source);
        }
        String jsonString = JSON.toJSONString(sendJsonObject);
        log.info(logService.formatMap("开始调用“下发工件图接口", "TZJX", null,hashMap));
        Map<String, Object> returnMap = PostUtil.sendPost("",postUrl, jsonString);
        Object responseObject = returnMap.get("response");
        JSONObject response = JSONObject.parseObject(responseObject.toString());
        Integer code = response.getInteger("code");
        String message = response.getString("message");
        //（3）如果调用结果返回code为0或1时，向LES系统返回response_result为0、response_data为“完成接收处理，等待解析”的响应报文。否则向LES系统返回response_result为code的值、response_data为message的响应报文。
        if (code == 0 || code == 1) {
            log.info(logService.formatMap("完成调用“下发工件图接口,接口返回处理成功", "TZJX", JSON.toJSONString(receiveJsonObject, SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody),hashMap));
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String time = simpleDateFormat.format(new Date());
            iicpResponseBody.setRequest_code(UUIDGenerator.getUUID());
            iicpResponseBody.setResponse_time(time);
            iicpResponseBody.setResponse_result(0);
            iicpResponseBody.setResponse_data("工件图纸导入成功，等待解析");
            log.info(logService.formatMap("【LES向ATS发送标准工件图纸】接收成功", "TZJX", JSON.toJSONString(receiveJsonObject, SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody),hashMap));
        } else {
            hashMap.put("ERROR",message);
            log.error(logService.formatMap("完成调用“下发工件图接口,接口返回处理错误", "TZJX", JSON.toJSONString(receiveJsonObject, SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody),hashMap));

            iicpResponseBody.setResponse_result(CcsErrorCode.LES_SEND_STANDARD_PART_TO_ATS_FAILED);
            iicpResponseBody.setResponse_data(message);
            log.error(logService.formatMap(message, "TZJX", null,hashMap));
        }
        return iicpResponseBody;
    }

    /*@RequestMapping("/partrawingAnalysisResult.do")
    @ResponseBody
    public JSONObject returnPartDrawingAnalysisResult(@RequestBody JSONObject data) throws Exception {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("code",0);
        jsonObject.put("message","OK");
        return jsonObject;
    }*/
    /**
     * 	ATS向LES发送工件图纸解析结果
     * @param jsonObject
     * @return
     * @throws Exception
     */
    @RequestMapping("/partrawingAnalysisResult.do")
    @ResponseBody
    public JSONObject returnPartDrawingAnalysisResult(@RequestBody JSONObject jsonObject) throws Exception {
        /*if(StringUtils.isNotEmpty(data)){
            try {
                data = new String(data.getBytes("ISO-8859-1"), "UTF-8");
            } catch (UnsupportedEncodingException e) {
                throw new RuntimeException(e);
            }
        }
        JSONObject jsonObject = JSONObject.parseObject(data);*/
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        try {
            LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
            String requestId = jsonObject.getString("requestId");
            String partModel = jsonObject.getString("partModel");
            String partVersion = jsonObject.getString("partVersion");
            hashMap.put("REQUEST_ID",requestId);
            hashMap.put("PART_MODEL",partModel);
            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String ID = UUIDGenerator.getUUID();
            String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
            sanyRequestBody.setCLEAR_URL(sendURL);

            int resultCode= 0;//（1）定义变量“解析结果代码”
            String errorMessage="";//（2）定义变量“错误详细描述”
            //（3）获取发送URL。根据接口id“1130”，调用“调取缓存数据通用方法”获取URL。如果没有取到接口URL，无需发送，结束处理。
            String interfaceUrl = stationService.getInterfaceUrl("6102","TZJX",true);
            sanyRequestBody.setRESEND_URL(interfaceUrl);
            if (interfaceUrl == null || "".equals(interfaceUrl)){
                log.error(logService.formatMap("【ATS向LES上报工件图纸解析结果】失败，接口URL为空或接口未启用,不发送", "TZJX", JSON.toJSONString(jsonObject,SerializerFeature.WriteMapNullValue),hashMap));
                JSONObject jsonError = new JSONObject();
                jsonError.put("code",1);
                jsonError.put("message","NO");
                return jsonError;
            }
            //（4）给变量“解析结果代码”和“错误详细描述”赋值。
            //如果入参JSONObject中“解析结果代码”为“0：解析或配置成功”或“9：工件信息无变化”，将变量“解析结果代码”赋值为0。
            //否则将变量“解析结果代码”赋值为1，将变量“错误详细描述”赋值为JSONObject中“解析结果描述”属性值。
            String code = jsonObject.get("code").toString();
            if ("0".equals(code) || "9".equals(code) ){
                resultCode = 0;
            }else {
                resultCode = 1;
                errorMessage = jsonObject.get("message").toString();
            }
            //（5）取得“工厂编号”。即系统参数中“系统代码”参数值。
            EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",equipmentInfoService.getParam("sys_code"));
            String factoryId = equipmentInfo.getFactory_no();
            //（6）组织报文发送给中控系统。根据“工厂编号”、入参JSONObject中“工件型号”和“工件版本号”、变量“解析结果代码”和“错误详细描述”组织报文发送给lES系统。
        /*{
             "requestId": "12",
             "partModel": "SYM5403JW-3-1-1C-2-18",
             "partVersion": "",
             "code": 1,
             "message": "解析工件成功"
         }*/
            sanyRequestBody.setFactoryId(factoryId);//工厂编号
            sanyRequestBody.setRequest_code(String.valueOf(UUID.randomUUID()));//UUID  请求码
            sanyRequestBody.setRequest_name("ATS向LES发送工件图纸解析结果");//请求名称
            Date firstSentTime = new Date();
            sanyRequestBody.setRequest_time(StringUtils.getStringValue(System.currentTimeMillis()));//请求时间戳
            JSONObject request_data = new JSONObject();//请求数据
            request_data.put("part_model",partModel);
            request_data.put("part_version",Integer.parseInt(partVersion));
            request_data.put("result_code",resultCode);
            request_data.put("error_message",errorMessage);
            sanyRequestBody.setRequest_data(request_data);

            Map<String, Object> returnMap = PostUtil.sendPost("6102",interfaceUrl, JSON.toJSONString(sanyRequestBody));
            //（7）如果给中控系统发送报文失败，将发送报文内容插入到“发送失败报文记录表”。
            JSONObject response = JSONObject.parseObject(returnMap.get("response").toString());
            String response_result = response.getString("response_result");
            hashMap.put("URL",interfaceUrl);
            if ("0".equals(response_result)){
                log.info(logService.formatMap("【ATS向LES发送工件图纸解析结果】发送成功", "TZJX", JSON.toJSONString(sanyRequestBody)+response,hashMap));
            }else {
                String message = response.getString("message");
                hashMap.put("ERROR",message);
                sendFailureMessagesService.addFailuerMessage(ID,61,JSON.toJSONString(sanyRequestBody),firstSentTime,interfaceUrl,"6102",1,0,"","","TZJX",hashMap);
                log.error(logService.formatMap("【ATS向LES发送工件图纸解析结果】通信失败", "TZJX", JSON.toJSONString(sanyRequestBody)+response,hashMap));
            }
            JSONObject resultJson = new JSONObject();
            resultJson.put("code",0);
            resultJson.put("message","OK");
            return resultJson;
        }catch (Exception e){
            String message = e.getMessage();
            HashMap<String, Object> hashMap = new HashMap<>();
            String requestId = jsonObject.getString("requestId");
            String partModel = jsonObject.getString("partModel");
            hashMap.put("REQUEST_ID",requestId);
            hashMap.put("PART_MODEL",partModel);
            hashMap.put("ERROR",message);
            logUtil.logException("TZJX",e,"【ATS向LES发送工件图纸解析结果】异常",1,hashMap,JSON.toJSONString(sanyRequestBody),new IicpResponseBody());
//            log.error(logService.formatMap("【ATS向LES发送工件图纸解析结果】异常","TZJX", hashMap));
            JSONObject jsonError = new JSONObject();
            jsonError.put("code",0);
            jsonError.put("message","OK");
            return jsonError;
        }
    }

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
}
