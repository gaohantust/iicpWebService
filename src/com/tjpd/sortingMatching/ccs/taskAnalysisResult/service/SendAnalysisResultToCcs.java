package com.tjpd.sortingMatching.ccs.taskAnalysisResult.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @description: 向中控发送套料图解析结果
 * @createTime: 2023-08-03 16:31
 **/
@Component
public class SendAnalysisResultToCcs {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SendAnalysisResultToCcs.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private CasingService casingService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;

    public void sendAnalysisResult(JSONObject jsonObject, String logStationNo, Map<String, Object> keyFieldsMap) {
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        //String sendURL = "http://127.0.0.1/clearResendRecord.do?id="+ID;
        String requestId = jsonObject.getString("requestId");
        String casing_model = jsonObject.getString("casingModel");
        Integer code = jsonObject.getInteger("code");
        String err_msg = jsonObject.getString("message");
        Integer source = jsonObject.getInteger("source");
        //反馈任务解析结果增加“工件列表”----start
        JSONArray partJsonArray = jsonObject.getJSONArray("parts");
        //反馈任务解析结果增加“工件列表”----end

        //②　获取“设备编码”。从“设备表”中获取。
        String equipment_code = "";
        List<EquipmentInfo> equipmentInfoList = equipmentInfoService.findAll();
        equipment_code = equipmentInfoList.isEmpty()?equipment_code:equipmentInfoList.get(0).getEquipment_code();

        //①　获取发送URL。传入“1102”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送。
        String postUrl = casingPartService.getInterfaceUrl("1102");
        String postExtendUrl = casingPartService.getExtendInterfaceUrl("1102");


        if (StringUtils.isNotEmpty(postUrl)) {
            //③　获取“打码解析结果”。
            int code_result = 0;
            // 根据入参中套料图型号从“套料图表”中获取“打码位置配置状态”。
            Casings casings = casingService.findByID(casing_model);
            int coding_status = casings.getCoding_status();
            // 如果“打码位置配置状态”为-1（无需配置）、0（配置中）、1（配置失败）则“打码解析结果”为2（解析失败）。
            if (coding_status == 0 || coding_status == 1){
                code_result = 2;
            }else if (coding_status == -1 || coding_status == 2){ // 如果“打码位置配置状态”为2（配置成功）则“打码解析结果”为0（解析成功）。
                code_result = 0;
            }else if (coding_status == 3){// 如果“打码位置配置状态”为3（部分配置成功）则“打码解析结果”为1（部分解析成功）。
                code_result = 1;
            }

            //②　获取未上报中控的任务列表。根据套料图型号从“生产任务表”查询出“任务状态”为-1（已下发），“已反馈解析成功结果”为“0（否）”的任务列表。
            List<Tasks> taskList = receiveTaskService.findByCasingAndFeedback(casing_model, -1,0);
            log.debug(logService.formatMap("向中控子系统发送【任务解析结果】未上报中控的任务列表数量为【"+taskList.size()+"】", logStationNo,
                    JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            //③　声明解析结果变量并赋值。
            Integer analysisResult = null;
            //如果套料图解析反馈结果中的code为0（解析成功）或3（部分解析配置成功），则给变量赋值0（部分解析成功）。
            if (code == 0 || code == 3) {
                analysisResult = 0;
            } else if (code == 10) {
                //如果套料图解析反馈结果中的code为10（套料图信息无变化），查询“套料图表”的“套料图状态”，
                // 如果“套料图状态”为2（解析成功）或3（部分解析成功），则为变量赋值0（解析成功），其他状态给变量赋值为2（解析失败）。

                if (casings.getStatus() == 2 || casings.getStatus() == 3) {
                    analysisResult = 0;
                } else {
                    analysisResult = 2;
                }
            } else {
                //如果套料图解析反馈结果中的code为其他值（解析或配置失败），则给变量赋值2（解析失败）。
                analysisResult = 2;
            }
            //④　遍历第②步未上报中控的任务列表。
            String task_no = "";

            //任务号集合，一个任务号可能有两条子任务，但是向中控报工同一个任务号只需要报一次就够了
            List<String> taskNoList = new ArrayList<>();
            for (Tasks task : taskList) {

                task_no = task.getTask_no();
                if (taskNoList.contains(task_no)) {
                    continue;
                } else {
                    taskNoList.add(task_no);
                }
                keyFieldsMap.put("TASK_NO",task_no);
                //根据当前任务信息和第③步获取的“解析结果变量”组织报文。
                //组织上报数据
//                requestId = task.getSub_task_no();
                keyFieldsMap.put("REQUEST_ID",requestId);
                Map<String, Object> map = new HashMap<>();
                map.put("task_no", task_no);
                map.put("casing_model", casing_model);
                map.put("steel_length", casings.getSteel_length());
                map.put("steel_width", casings.getSteel_width());
                map.put("steel_weight", casings.getSteel_weight());
                map.put("equipment_code", equipment_code);
                map.put("code_result", code_result);
                map.put("result", analysisResult);
                map.put("err_msg", err_msg);
                //反馈任务解析结果增加“工件列表”----start
                if(partJsonArray != null && !partJsonArray.isEmpty()){
                    map.put("parts", partJsonArray);
                }
                //反馈任务解析结果增加“工件列表”----end

                //准备请求体
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                IicpRequestBody sanyRequestBody = new IicpRequestBody();
                sanyRequestBody.setRequest_code(requestId);
                sanyRequestBody.setRequest_name("中控系统接收任务解析结果");
                sanyRequestBody.setRequest_time(sdf.format(new Date()));
                sanyRequestBody.setRequest_data(map);
                sanyRequestBody.setStationNo1(logStationNo);
                sanyRequestBody.setCLEAR_URL(sendURL);
                sanyRequestBody.setRESEND_URL(postUrl);
                String response = "";
                try {
                    //上报中控任务解析结果
                    log.debug(logService.formatMap("向中控子系统发送【任务解析结果】URL【"+postUrl+"】", logStationNo,
                            JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                    IicpResponseBody responseBody = receiveTaskService.sendMESReportPost(postUrl,sanyRequestBody,"1102");

                    //上报成功并且图纸是解析成功的，则修改“生产任务表”已反馈解析成功结果”为“1（是）”。
                    task.setFeedback_successful(1);
                    receiveTaskService.save(task);
                    String response_result = responseBody.getResponse_result();
                    response =  ("404".equals(responseBody.getResponse_result())?(String)responseBody.getResponse_data():JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue));
                    if ("0".equals(response_result)){
                        log.info(logService.formatMap("向中控子系统发送【反馈任务解析结果】发送成功", logStationNo,
                                JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue)
                                        + response, keyFieldsMap));
                    }else {
                        keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(responseBody,StringUtils.isNotEmpty(postExtendUrl)?postExtendUrl:postUrl));
                        log.error(logService.formatMap("向中控子系统发送【反馈任务解析结果】发送失败", logStationNo,
                                JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue)
                                        + response, keyFieldsMap));
                        if("404".equals(responseBody.getResponse_result())) {
                            String sql = "select 1 from send_failure_messages where interface_id = '1102' and need_send = 1 and business_key ='" + task_no + "'";
                            List<Map<String, Object>> mapList = casingService.findListBySql(sql, null);
                            if (mapList.isEmpty()) {
                                //发送失败插入发送失败报文记录表
                                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                                sendFailureMessages.setId(ID);
                                sendFailureMessages.setSend_to_system(11);
                                sendFailureMessages.setInterface_id("1102");
                                sendFailureMessages.setBusiness_key(task_no);
                                sendFailureMessages.setTrigger_interface_id("");
                                sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue));
                                sendFailureMessages.setPending_url(postUrl);
                                sendFailureMessages.setNeed_send(1);
                                sendFailureMessages.setStation_no1(logStationNo);
                                keyFieldsMap.remove("ERROR");
                                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                                sendFailureMessagesService.save(sendFailureMessages);
                            }
                        }
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR",e.getStackTrace());
                    log.error(logService.formatMap("向中控子系统发送【任务解析结果】异常", logStationNo,
                            JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue)
                                    + response, keyFieldsMap));
                    //发送失败插入发送失败报文记录表
                    String sql = "select 1 from send_failure_messages where interface_id = '1102' and need_send = 1 and business_key ='"+task_no+"'";
                    List<Map<String, Object>> mapList =  casingService.findListBySql(sql, null);
                    if(mapList.isEmpty()) {
                        SendFailureMessages sendFailureMessages = new SendFailureMessages();
                        sendFailureMessages.setId(ID);
                        sendFailureMessages.setSend_to_system(11);
                        sendFailureMessages.setInterface_id("1102");
                        sendFailureMessages.setBusiness_key(task_no);
                        sendFailureMessages.setTrigger_interface_id("");
                        sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue));
                        sendFailureMessages.setPending_url(postUrl);
                        sendFailureMessages.setNeed_send(1);
                        sendFailureMessages.setStation_no1(logStationNo);
                        keyFieldsMap.remove("ERROR");
                        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                        sendFailureMessagesService.save(sendFailureMessages);
                    }

                }

            }
        }else{
            log.debug(logService.formatMap("未配置反馈任务解析结果接口，不反馈解析结果给中控系统,直接修改数据库中Feedback_successful字段为1", logStationNo,
                    JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            List<Tasks> taskList = receiveTaskService.findByCasingAndFeedback(casing_model, -1,0);
            log.debug(logService.formatMap("向中控子系统发送【任务解析结果】未上报中控的任务列表数量为【"+taskList.size()+"】", logStationNo,
                    JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            for (Tasks task : taskList) {
                task.setFeedback_successful(1);
                receiveTaskService.save(task);
            }
            log.info(logService.formatMap("未配置反馈任务解析结果接口，不反馈解析结果给中控系统", logStationNo,
                    JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
        }
    }

}
