package com.tjpd.sortingMatching.ccs.changeShift.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.sortingMatching.ccs.changeShift.service.ChangeShiftService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;

@Controller
@RequestMapping("/sortingMatching/ccs/changeShift")
public class ChangeShiftController extends BaseController<BusinessEntity> {

    @Autowired
    private ChangeShiftService changeShiftService;

    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ChangeShiftController.class);//新增
    private final LogService logService = new LogService();

    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody changeShift(@RequestBody IicpRequestBody data){
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String logMsg = "";
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        iicpResponseBody.setRequest_code(data.getRequest_code());
        keyFieldsMap.put("REQUEST_ID",data.getRequest_code());
        try {
//            JSONObject jsonObject = JSON.parseObject(requestLogString);
//            iicpResponseBody = changeShiftService.dataProcessing(jsonObject);
//            String s = JSON.toJSONString(jsonObject.get("request_data"));
//            JSONObject check_data = JSON.parseObject(s);
//            boolean simulatedException = isSimulatedException(check_data);
//            if (simulatedException){
//                throw new Exception("模拟异常信号");
//            }
            logMsg ="从中控子系统接收【接收更换班次信号】接收成功";
            log.info(logService.formatMap(logMsg, logStationNo,
                    requestLogString , keyFieldsMap));
        } catch (Exception e) {
            logMsg ="从中控子系统接收【接收更换班次信号】处理异常";
            logException(logStationNo,e,logMsg,1,keyFieldsMap,requestLogString,iicpResponseBody);
        }finally {
            logMsg = "从中控子系统接收【接收更换班次信号】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo,
                    requestLogString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        return iicpResponseBody;
    }

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
}
