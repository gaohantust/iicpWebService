package com.tjpd.extension.hygcfj.ccs;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.ccs.startSortTask.controller.StartSortTaskController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/hygcfj")
public class SortingSystemDataInterfaceTransitionHYGCController extends BaseController<BusinessEntity> {
    private final static Logger log = LoggerFactory.getLogger(SortingCompletedStationService.class);
    private LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private StartSortTaskController startSortTaskController;

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }

    /**
     * 反馈工位分拣完成(海工分拣)
     *
     * @param data
     * @return
     */
    @RequestMapping("/sortingCompletedStation.do")
    @ResponseBody
    public IicpResponseBody sortingCompletedStation(@RequestBody IicpRequestBody data) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();

        Map<String, Object> keyFieldsMap = new HashMap<>();
        String logStationNo = data.getStationNo1();

        String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        JSONObject requestDataJson = JSON.parseObject(requestData);
        JSONObject jsonObject = requestDataJson.getJSONObject("request_data");
        String task_no = jsonObject.getString("task_no");
        String station_no = jsonObject.getString("station_no");
        String casing_model = jsonObject.getString("casing_model");
        String end_form = jsonObject.getString("end_form");

        keyFieldsMap.put("REQUEST_ID",data.getRequest_code());
        keyFieldsMap.put("STATION_NO2",station_no);
        keyFieldsMap.put("TASK_NO",task_no);
        keyFieldsMap.put("CASING_MODEL",casing_model);
        keyFieldsMap.put("END_FORM","1".equals(end_form)?"正常结束":"强制结束");
        //获取发送URL。传入“5201”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送。
        String postUrl = stationService.getExtendInterfaceUrl("1105");
        String ID = UUIDGenerator.getUUID();
        //上报中控
        if (!StringUtils.isEmpty(postUrl)) {
            try {
                IicpResponseBody returnMap = receiveTaskService.sendMESReportPost(postUrl, data, "1105");
                String response_result = returnMap.getResponse_result();
                String responseData = JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue);

                if ("0".equals(response_result)) {
                    receiveTaskService.writeLogInfo("【转换】向中控子系统发送【反馈工位分拣完成】发送成功", logStationNo, requestData, responseData, keyFieldsMap, 0, 100L);

                } else {
                     keyFieldsMap.put("ERROR",  StringUtils.getLogErrorKey(returnMap,postUrl));
                    //发送失败
                    log.error(logService.formatMap("【转换】向中控子系统发送【反馈工位分拣完成】发送失败", logStationNo, requestData +  ("404".equals(returnMap.getResponse_result())?returnMap.getResponse_data():JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setId(ID);
                    sendFailureMessages.setSend_to_system(11);
                    sendFailureMessages.setInterface_id("1105");
                    sendFailureMessages.setBusiness_key(task_no);
                    sendFailureMessages.setPending_content(JSON.toJSONString(data));
                    sendFailureMessages.setPending_url(postUrl);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setFirst_sent_time(new Date());
                    sendFailureMessages.setSent_times(0);
                    sendFailureMessages.setLast_sent_time(new Date());
                    sendFailureMessages.setStation_no1(logStationNo);
                    keyFieldsMap.remove("ERROR");
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessagesService.save(sendFailureMessages);
                    log.debug(logService.formatMap("向中控子系统发送【反馈工位分拣完成】发送失败-存入异常重发表信息", logStationNo, JSON.toJSONString(sendFailureMessages), keyFieldsMap));
                }

            } catch (Exception e) {
                keyFieldsMap.put("ERROR",  StringUtils.getExceptionInfo(e));
                log.error(logService.formatMap("向中控子系统发送【反馈工位分拣完成】出现问题", logStationNo, requestData, keyFieldsMap));
                throw new RuntimeException(e);
            }
        }

        //(5)如果“分拣工位号（停靠位）”为桁架大件分拣码盘工位（A25A00），则为自动分拣工位分拣完成，执行以下逻辑：
        if (station_no.equals("A25A00")){
            //A.获取“未分拣成功的工件列表”，通过“托盘预分配工件实时表”查询，查询条件：任务编号为获取的“任务编号”（taskNo）
            //“分拣状态”不为“1已分拣（分拣成功）”。如果“未分拣成功的工件列表”不为空，则执行以下逻辑：
            // List<Map<String,Object>> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findByTaskNoAndNoStatus(task_no, 1);
            // if (!palletPreAllocatePartRealtimesList.isEmpty()){
                //a.组织“接收钢板就位”接口报文。其中“任务编号”为获取的“任务编号”，“套料图型号”为获取的“套料图型号”，“二级工位编号”为“A61A00”。
                IicpRequestBody sanyRequestBody = new IicpRequestBody();
                sanyRequestBody.setRequest_name("海工外挂调用接收钢板就位");
                sanyRequestBody.setRequest_code("海工外挂调用接收钢板就位");
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                sanyRequestBody.setRequest_time(sdf.format(new Date()));
                HashMap<String, Object> hashMap = new HashMap<>();
                hashMap.put("task_no", task_no);//任务组编号
                hashMap.put("casing_model", casing_model);//钢板编号
                hashMap.put("station_no", "A61A00");//停靠位
                sanyRequestBody.setRequest_data(hashMap);
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        startSortTaskController.startSortTask(sanyRequestBody);
                    }
                }).start();

            }

        // }
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data("向中控子系统发送【反馈工位分拣完成】发送成功");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setRequest_code(data.getRequest_code());
        return iicpResponseBody;
    }
}
