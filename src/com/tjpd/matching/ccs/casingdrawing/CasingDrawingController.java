package com.tjpd.matching.ccs.casingdrawing;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.ReceivePalletReadyController;
import com.tjpd.matching.errorcode.CcsErrorCode;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;

import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * @author hanyubao
 */
@Controller
@RequestMapping("/matching/ccs/casingdrawing")
public class CasingDrawingController {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(CasingDrawingController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReceiveCasingDrawingService receiveCasingDrawingService;
    @Autowired
    private StationService stationService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;

    /**
     * 4.11.	LES向ATS发送合盘结构件信息
     * @param requestBody
     * @return
     */
    @RequestMapping("/receiveCasingDrawing.do")
    @ResponseBody
    public IicpResponseBody autoReceiveCasingDrawing(@RequestBody IicpRequestBody requestBody){
        IicpResponseBody responseBody = new IicpResponseBody();
        String requestId = "";
        try {
            //（1）将入参“requestBody”转换为jsonObject。
            JSONObject jsonObject = JSONObject.parseObject(JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue));
            requestId = jsonObject.getString("request_code");
            responseBody = receiveCasingDrawingService.process(jsonObject);
        }catch (Exception e){
            Date date = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String time = dateFormat.format(date);
            responseBody.setResponse_time(time);
            responseBody.setRequest_code(requestId);
            HashMap<String, Object> keyFieldsMap = new HashMap<>();
            e.printStackTrace();
            keyFieldsMap.put("ERROR",e.getStackTrace());
            log.error(logService.formatMap("【LES向ATS发送合盘结构件信息】处理异常","TZJX",JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            responseBody.setResponse_result(41102);
            responseBody.setResponse_data("【LES向ATS发送合盘结构件信息】处理异常");
            stationService.writeLogInfo("【LES向ATS发送合盘结构件信息】处理异常","TZJX",JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue),responseBody,keyFieldsMap,2,20l,e);

        }
        return responseBody;
    }

    /**
     * 4.12.	ATS向LES发送合盘结构件图纸解析结果
     * @param jsonObject
     * @return
     */
    @RequestMapping("/casingDrawingAnalysisResult.do")
    @ResponseBody
    public JSONObject returnCasingDrawingAnalysisResult(@RequestBody JSONObject jsonObject){
        JSONObject returnJson = new JSONObject();
        IicpRequestBody requestBody = new IicpRequestBody();
        try {

            String logStationNo = "TZJX";
            String requestId = jsonObject.getString("requestId");
            String casingModel = jsonObject.getString("casingModel");
            Integer code = jsonObject.getInteger("code");
            String message = jsonObject.getString("message");
            Integer source = jsonObject.getInteger("source");
            HashMap<String, Object> keyFieldsMap = new HashMap<>();
            //（1）定义变量“解析结果代码”：int resultCode= 0;。
            int resultCode= 0;
            //（2）定义变量“错误详细描述”：String errorMessage= “”;。
            String errorMessage= "";
            //（3）TODO 获取发送URL。根据接口id“ ”，调用“调取缓存数据通用方法”获取URL。如果没有取到接口URL，无需发送，结束处理。
            String urlId = "6112";
            String interfaceUrl = stationService.getInterfaceUrl(urlId,logStationNo,true);
            if (StringUtils.isEmpty(interfaceUrl)){
                log.error(logService.formatMap("【ATS向LES发送合盘结构件图纸解析结果】接口URL为空或者接口未启用，不发送",logStationNo,JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return new JSONObject();
            }
            /**
             * （4）给变量“解析结果代码”和“错误详细描述”赋值。
             * 如果入参JSONObject中“解析结果代码”为“0：解析并配置成功”，将变量“解析结果代码”赋值为0。
             * 否则将变量“解析结果代码”赋值为1，将变量“错误详细描述”赋值为JSONObject中“解析结果描述”属性值。
             */
            if (code == 0){
                resultCode = 0;
            }else {
                resultCode = 1;
                errorMessage = message;
            }
            //（5）取得“工厂编号”。即系统参数中“系统代码”参数值。从“设备表”查询“设备编码（equipment_code）”为系统参数中“系统代码”参数值的记录，然后取得该记录的“工厂编号”属性值 。
            EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",equipmentInfoService.getParam("sys_code"));
            String factoryId = equipmentInfo.getFactory_no();
            /**
             * （6）取得“结构件型号”和“层号”。
             * 从入参JSONObject中取得“套料图型号”，“套料图型号”中“$$”前面的为“结构件型号”，“套料图型号”中“$$”后面的为“层号”。将“层号”由字符串转换为整数。
             */
            String[] split = casingModel.split("\\$\\$");
            String structure_model = split[0];
            int layer_number = Integer.parseInt(split[1]);
            //（7）组织报文发送给中控系统。根据“工厂编号”、“套料图型号”、“层号”、变量“解析结果代码”和“错误详细描述”组织报文发送给lES系统。\
            requestBody.setRequest_code(requestId);
            requestBody.setRequest_name("ATS向LES发送合盘结构件图纸解析结果");
            Date date = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String time = dateFormat.format(date);
            requestBody.setRequest_time(time);
            requestBody.setFactoryId(factoryId);
            JSONObject requestData = new JSONObject();
            requestData.put("structure_model",structure_model);
            requestData.put("layer_number",layer_number);
            requestData.put("result_code",resultCode);
            requestData.put("error_message",errorMessage);
            requestBody.setRequest_data(requestData);
            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String ID = UUIDGenerator.getUUID();
            String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
            requestBody.setCLEAR_URL(sendURL);
            requestBody.setRESEND_URL(interfaceUrl);
            Map<String, Object> returnMap = new HashMap<String,Object>();
            try {
                returnMap = PostUtil.sendPost(interfaceUrl, requestBody);
            }catch (Exception e){
                e.printStackTrace();
            }
            //（8）如果给中控系统发送报文失败，将发送报文内容插入到“发送失败报文记录表”，60秒发一次，无限重试。
            JSONObject response = JSON.parseObject(StringUtils.getStringValue(returnMap.get("response")));
            String response_result = response.getString("response_result");
            if ("0".equals(response_result)){
                //（9） 记录成功或失败日志。
                log.info(logService.formatMap("【ATS向LES发送合盘结构件图纸解析结果】解析成功",logStationNo,JSON.toJSONString(requestBody,SerializerFeature.WriteMapNullValue)+response,keyFieldsMap));
                returnJson.put("code",0);
                returnJson.put("message","OK");
            }else {
                sendFailureMessagesService.addFailuerMessage(ID,61,JSON.toJSONString(requestBody),date,interfaceUrl,urlId,1,0,null,null,logStationNo,keyFieldsMap);
                log.error(logService.formatMap("【ATS向LES发送合盘结构件图纸解析结果】通信失败",logStationNo,JSON.toJSONString(requestBody,SerializerFeature.WriteMapNullValue)+response,keyFieldsMap));
                returnJson.put("code",CcsErrorCode.ATS_SEND_COMBINE_TO_LES_FAILED);
                returnJson.put("message","发送失败");
            }
        }catch (Exception e){
            returnJson.put("code", CcsErrorCode.ATS_SEND_COMBINE_TO_LES_FAILED);
            returnJson.put("message","发送失败");
            e.printStackTrace();
            HashMap<String, Object> keyFieldsMap = new HashMap<>();
            keyFieldsMap.put("ERROR",e.getStackTrace());
            log.error(logService.formatMap("【ATS向LES发送合盘结构件图纸解析结果】处理异常","TZJX",null,keyFieldsMap));
            stationService.writeLogInfo("【ATS向LES发送合盘结构件图纸解析结果】处理异常","TZJX",JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue),JSON.toJSONString(returnJson),keyFieldsMap,2,20l,e);

        }
        return returnJson;
    }
}
