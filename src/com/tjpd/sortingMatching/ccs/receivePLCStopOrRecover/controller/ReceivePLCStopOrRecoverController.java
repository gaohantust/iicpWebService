package com.tjpd.sortingMatching.ccs.receivePLCStopOrRecover.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.sortingMatching.ccs.receivePLCStopOrRecover.service.ReceivePLCStopOrRecoverService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/receivePLCStopOrRecover")
public class ReceivePLCStopOrRecoverController {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceivePLCStopOrRecoverController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private ReceivePLCStopOrRecoverService receivePLCStopOrRecoverService;


    @RequestMapping("/sorting/receiveCCStopOrRecover.do")
    public IicpResponseBody receivePLCStopLineOrRecover(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        JSONObject jsonObject;

        //记日志用
        String logStationNo = "TZJX";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "";
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        try {
            String s = JSONObject.toJSONString(data.getRequest_data());
            jsonObject = JSON.parseObject(s);
        } catch (Exception e) {
            logMsg = "从分拣小中控【接收停线或恢复信号】json转换异常";
            log.error(logService.formatMap(logMsg, logStationNo,
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
            return responseBody;
        }

        return receivePLCStopOrRecoverService.dataProcessing(jsonObject);
    }
}
