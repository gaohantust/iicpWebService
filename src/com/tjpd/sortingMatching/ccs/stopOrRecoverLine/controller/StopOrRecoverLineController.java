package com.tjpd.sortingMatching.ccs.stopOrRecoverLine.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.stopOrRecoverLine.service.StopOrRecoverLineService;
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

@Controller
@RequestMapping("/sortingMatching/ccs/stopOrRecoverLine")
public class StopOrRecoverLineController extends BaseController<BusinessEntity> {

    private final static org.slf4j.Logger log = LoggerFactory.getLogger(StopOrRecoverLineController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StopOrRecoverLineService stopOrRecoverLineService;
    @Autowired
    private StationService stationService;

    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody stopOrRecoverLine(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        JSONObject jsonObject;

        //记日志用
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "";
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        String interfaceUrl = stationService.getInterfaceUrl("1117");
        data.setRESEND_URL(interfaceUrl);

        try {
            try {
                String s = JSONObject.toJSONString(data.getRequest_data());
                jsonObject = JSON.parseObject(s);
            } catch (Exception e) {
                responseBody.setResponse_result(1);
                logMsg = "从中控子系统接收【接收停线/恢复信号】报文格式错误";
                log.error(logService.formatMap(logMsg, logStationNo,
                        requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));
                return responseBody;
            }
            //数据校验
            responseBody = stopOrRecoverLineService.validate(data,logStationNo,keyFieldsMap);
            if (!responseBody.getResponse_result().equals("0")){
                return responseBody;
            }
            responseBody = stopOrRecoverLineService.process(data);

//            String s = JSON.toJSONString(jsonObject.get("request_data"));
//            JSONObject check_data = JSON.parseObject(s);
            boolean simulatedException = isSimulatedException(jsonObject);
            if (simulatedException){
                throw new Exception("模拟异常信号");
            }

            logMsg="从中控子系统接收【接收停线/恢复信号】接收成功";
            log.info(logService.formatMap(logMsg, logStationNo,
                    requestLogString + JSON.toJSONString(responseBody), keyFieldsMap));

        } catch (Exception e) {
            logMsg ="从中控子系统接收【接收停线/恢复信号】处理异常";
            logException(logStationNo,e,logMsg,1,keyFieldsMap,requestLogString,responseBody);
        }finally {
            logMsg = "从中控子系统接收【接收停线/恢复信号】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo,
                    JSON.toJSONString(data,SerializerFeature.WriteMapNullValue) + JSON.toJSONString(responseBody), keyFieldsMap));
        }
        return responseBody;
    }

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
}
