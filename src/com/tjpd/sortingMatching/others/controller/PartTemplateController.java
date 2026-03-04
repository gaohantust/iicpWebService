package com.tjpd.sortingMatching.others.controller;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.controller.ReceiveTaskController;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.others.service.PartTemplateService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Controller
@RequestMapping("/others")
public class PartTemplateController {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTaskController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private PartTemplateService partTemplateService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private StationService stationService;

    /**
     * 接收发送工件模版信号
     * @param data
     * @return
     */
    @RequestMapping("/receiveToSendPartTemplates.do")
    @ResponseBody
    public IicpResponseBody receiveToSendPartTemplates(@RequestBody IicpRequestBody data) {
        IicpResponseBody responseBody = new IicpResponseBody();
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        AtomicReference<String> logStationNo = new AtomicReference<>();
        logStationNo.set("XTJK");
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //记日志用
        String logMsg = "";
        try {
            //组织响应头
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            responseBody.setResponse_time(sdf.format(new Date()));
            String request_code = data.getRequest_code();
            responseBody.setRequest_code(request_code);
            JSONObject jsonObject;
            try {
                String s = JSONObject.toJSONString(data,SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
                jsonObject = JSON.parseObject(s);
            } catch (Exception e) {
                logMsg = "接收【发送工件模板信号】报文格式错误";
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                responseBody.setResponse_data(logMsg);
                responseBody.setStationNo1(logStationNo.get());
                return responseBody;
            }

            responseBody = partTemplateService.validate(jsonObject,keyFieldsMap);
            //校验通过后
            if (!responseBody.getResponse_result().equals("0")) {
                responseBody.setStationNo1(logStationNo.get());
                return responseBody;
            }

            String s = JSON.toJSONString(jsonObject.get("request_data"));
            JSONObject json = JSON.parseObject(s);

            String station_no2 = json.getString("station_no2");
            String casing_model = json.getString("casing_model");
            Station station = stationService.getStationByNo(station_no2);
            String stationNoL1 = station.getStationNoL1();
            logStationNo.set(stationNoL1);

            responseBody = partTemplateService.process(jsonObject,keyFieldsMap);
            log.info(logService.formatMap("成功接收【发送工件模板信号】", logStationNo.get(),
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
        } catch (Exception e) {
            responseBody.setResponse_result(1);
            e.printStackTrace();
            responseBody.setStationNo1(logStationNo.get());
            logMsg = "接收【发送工件模板信号】处理异常";
            responseBody.setResponse_data(logMsg);
            receiveTaskService.writeLogInfo(logMsg,logStationNo.get(),requestLogString,responseBody,keyFieldsMap, 2,100L,e);
        }
        return responseBody;
    }




}
