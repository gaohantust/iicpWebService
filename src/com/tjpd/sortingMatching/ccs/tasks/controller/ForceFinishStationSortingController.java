package com.tjpd.sortingMatching.ccs.tasks.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.sortingMatching.ccs.tasks.service.ForceFinishStationSortingService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;

@Controller
@RequestMapping("/sortingMatching/ccs/receiveForceFinishStationSorting")
public class ForceFinishStationSortingController extends BaseController<BusinessEntity> {
    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ForceFinishStationSortingController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private ForceFinishStationSortingService forceFinishStationSortingService;


    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody forceFinishStationSorting(@RequestBody IicpRequestBody data){
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        String requestJSONString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "从中控系统接收【接收强制结束工位分拣】接收成功";

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        iicpResponseBody.setResponse_data(logMsg);

        JSONObject jsonObject = null;

        try {
            try {
                jsonObject = JSON.parseObject(requestJSONString);
            } catch (Exception e) {
                logMsg = "从中控系统接收【接收强制结束工位分拣】JSON转换异常";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

            iicpResponseBody = forceFinishStationSortingService.validate(jsonObject, logStationNo, keyFieldsMap);

            JSONObject jsonObject1 = jsonObject;
            IicpResponseBody iicpResponseBody1 = iicpResponseBody;

            if ("0".equals(iicpResponseBody.getResponse_result())) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        forceFinishStationSortingService.process(jsonObject1,iicpResponseBody1.getStationNo1(),keyFieldsMap);
                    }
                }).start();

                return iicpResponseBody;
            }
        } catch (Exception e) {
            logMsg ="从中控系统接收【接收强制结束工位分拣】处理异常";
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data(logMsg);
            logException(logStationNo,e,logMsg,1,keyFieldsMap, requestJSONString, iicpResponseBody);
        }finally {
            logMsg = "从中控系统接收【接收强制结束工位分拣】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo,
                    requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        return iicpResponseBody;
    }


}
