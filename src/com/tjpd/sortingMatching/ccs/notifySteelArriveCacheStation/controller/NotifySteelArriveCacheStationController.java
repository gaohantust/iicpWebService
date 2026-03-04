package com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Controller
@RequestMapping("/sortingMatching/ccs/notifySteelArriveCacheStation")
public class NotifySteelArriveCacheStationController extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(NotifySteelArriveCacheStationController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private NotifySteelArriveCacheStationService notifySteelArriveCacheStationService;


    /*
    * 通知钢板到达缓存工位
    * */
    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody notifySteelArriveCacheStation(@RequestBody IicpRequestBody data){
        AtomicReference<String> logStationNo = new AtomicReference<>();
        logStationNo.set("GBYCL");
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "";
        //数据正确性验证方法
        IicpResponseBody iicpResponseBody = new IicpResponseBody();

        JSONObject jsonObject = null;

        try {
            jsonObject= JSON.parseObject(JSON.toJSONString(data, SerializerFeature.WriteMapNullValue));
        } catch (Exception e) {
            e.printStackTrace();
            logMsg ="从中控子系统接收【通知钢板到达缓存工位】报文格式错误";
            logException(logStationNo.get(),e,logMsg,1,keyFieldsMap, null, iicpResponseBody);
            iicpResponseBody.setStationNo1(logStationNo.get());
            iicpResponseBody.setResponse_data(logMsg);
            return iicpResponseBody;
        }

        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        try {
            iicpResponseBody = notifySteelArriveCacheStationService.validate(jsonObject,logStationNo,keyFieldsMap);
            iicpResponseBody.setStationNo1(logStationNo.get());
            if (iicpResponseBody.getResponse_result().equals("0")){
                iicpResponseBody = notifySteelArriveCacheStationService.process(jsonObject);
                String s = JSON.toJSONString(jsonObject.get("request_data"));
                JSONObject check_data = JSON.parseObject(s);
                boolean simulatedException = isSimulatedException(check_data);
                if (simulatedException){
                    throw new Exception("模拟异常信号");
                }
                logMsg = "从中控子系统接收【通知钢板到达缓存工位】接收成功";
                log.info(logService.formatMap(logMsg, logStationNo.get(),
                        requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                iicpResponseBody.setStationNo1(logStationNo.get());
                iicpResponseBody.setResponse_data(logMsg);
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg ="从中控子系统【接收钢板到达缓存工位】处理异常";
            logException(logStationNo.get(),e,logMsg,1,keyFieldsMap, requestStr, iicpResponseBody);
            iicpResponseBody.setStationNo1(logStationNo.get());
            iicpResponseBody.setResponse_data(logMsg);
            logException(logStationNo.get(), e, logMsg,1, keyFieldsMap, requestStr, iicpResponseBody);
        }finally {
            logMsg = "从中控子系统【接收钢板到达缓存工位】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo.get(),
                    requestStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        return iicpResponseBody;
    }

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
}
