package com.tjpd.sortingMatching.ccs.palletChangeRequest.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.palletReady.controller.PalletReadyController;
import com.tjpd.sortingMatching.ccs.palletChangeRequest.service.PalletChangeRequestService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @创建人 hexj
 * @创建时间 2025/9/16
 * @描述
 */
@Controller
@RequestMapping("/palletChangeRequest")
public class PalletChangeRequestController extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletReadyController.class);
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletChangeRequestService palletToBeChangedService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
    /**
     * 接收更换托盘请求
     *
     * @param data iicpResponseBody
     */
    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody palletToBeChanged(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String request_code = data.getRequest_code();
        if(StringUtils.isEmpty(request_code)){
            request_code = UUIDGenerator.getUUID();
        }
        Date returnDate = new Date();
        String returnDateStr = sdf.format(returnDate);
        String msg = "";
        if(data.getResend_status() == 0){
            String interfaceUrl = stationService.getInterfaceUrl("1107");
            data.setRESEND_URL(interfaceUrl);
        }
        //监控中心日志----start
        AtomicReference<String> logStationNo = new AtomicReference<>();
        logStationNo.set("XTJK");
        String requestDataStr = "";
        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
        //监控中心日志----end
        IicpResponseBody returnResponseBody = new IicpResponseBody(request_code, returnDateStr, 0,logStationNo.get(), msg);
        returnResponseBody.setRequest_code(data.getRequest_code());
        returnResponseBody.setResponse_result(0);// 0成功  1 失败
        String dataAllObject = "";
        JSONObject jsonObjectData = null;
        try {
            requestDataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
            dataAllObject = JSONObject.toJSONString(data, SerializerFeature.WriteMapNullValue);
            jsonObjectData = JSON.parseObject(dataAllObject);
        } catch (Exception e) {
            msg = "从中控系统接收【接收更换托盘请求】报文内容错误";
            returnResponseBody.setResponse_data(msg);
            returnResponseBody.setResponse_result(30);// 0成功  1 失败
            logException(logStationNo.get(), e, msg,30, keyMap, requestDataStr, returnResponseBody);
            returnResponseBody.setStationNo1(logStationNo.get());
        }
        JSONObject requestData = jsonObjectData.getJSONObject("request_data");
        String requester = requestData.getString("requester");
        try {
            returnResponseBody = palletToBeChangedService.validate(jsonObjectData, keyMap);
            if("0".equals(returnResponseBody.getResponse_result())){
                returnResponseBody = palletToBeChangedService.process(jsonObjectData,logStationNo.get(), keyMap);
            }
        } catch (Exception e) {
            if("PLC".equals(requester)){
                msg ="从PLC系统接收【更换托盘请求信号】处理异常";
            }else{
                msg ="从中控系统接收【更换托盘请求信号】处理异常";
            }
            returnResponseBody.setResponse_result(30);// 0成功  1 失败
            logException(logStationNo.get(), e, msg,30, keyMap, requestDataStr, returnResponseBody);
            LinkedHashMap<String, Object> logErrorMap = new LinkedHashMap<>();
            keyMap.put("异常信息",StringUtils.getExceptionInfo(e));
            log.debug(logService.formatMap(msg, logStationNo.get(), JSON.toJSONString(logErrorMap), keyMap));

        } finally {
            if("PLC".equals(requester)){
                msg = "从PLC系统接收【更换托盘请求信号】退出处理";
            }else{
                msg = "从中控系统接收【更换托盘请求信号】退出处理";
            }
            log.debug(logService.formatMap(msg, logStationNo.get(), requestDataStr + JSON.toJSONString(returnResponseBody), keyMap));
        }
        return returnResponseBody;
    }
}
