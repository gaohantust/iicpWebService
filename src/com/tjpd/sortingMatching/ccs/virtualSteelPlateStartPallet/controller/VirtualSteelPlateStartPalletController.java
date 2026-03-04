package com.tjpd.sortingMatching.ccs.virtualSteelPlateStartPallet.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.virtualSteelPlateStartPallet.VirtualSteelPlateStartPalletService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Controller
@RequestMapping("/virtualSteelPlateStartPallet")
public class VirtualSteelPlateStartPalletController extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualSteelPlateStartPalletController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private VirtualSteelPlateStartPalletService virtualSteelPlateStartPalletService;
    @Autowired
    private StationService stationService;

    /*
     *接收虚拟钢板就位（第四批）
     *@param data 其中包含数据项参考“分拣子系统数据接口（与中控系统)”中“接收虚拟钢板就位”接口。
     */
    @RequestMapping("/virtualSteelReady.do")
    @ResponseBody
    public IicpResponseBody virtualSteelPlateStartPallet(@RequestBody IicpRequestBody data) {
        JSONObject jsonObject  = null;
        AtomicReference<String> logStationNo = new AtomicReference<>();
        logStationNo.set("XTJK");
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg;
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        if(data.getResend_status() == 0){
            String interfaceUrl = stationService.getInterfaceUrl("3105");
            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String ID = UUIDGenerator.getUUID();
            String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
            data.setCLEAR_URL(sendURL);
            data.setRESEND_URL(interfaceUrl);
        }
        try {
            try {
                jsonObject  = JSON.parseObject(JSON.toJSONString(data, SerializerFeature.WriteMapNullValue));
            } catch (Exception e) {
                e.printStackTrace();
                logMsg = "从中控子系统接收【虚拟钢板就位信号】json转换异常";
                log.error(logService.formatMap(logMsg, logStationNo.get(),
                        JSON.toJSONString(jsonObject), keyFieldsMap));
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setStationNo1(logStationNo.get());
                return iicpResponseBody;
            }
            keyFieldsMap.put("REQUEST_ID",data.getRequest_code());
            iicpResponseBody = virtualSteelPlateStartPalletService.validate(jsonObject, logStationNo, keyFieldsMap);
            if (!iicpResponseBody.getResponse_result().equals("0")) {
                iicpResponseBody.setStationNo1(logStationNo.get());
                return iicpResponseBody;
            }
            String dataString = JSON.toJSONString(jsonObject);
            JSONObject requestData = jsonObject.getJSONObject("request_data");
            String station_no = requestData.getString("station_no");
            Station station = stationService.getStationByNo(station_no);
            logStationNo.set(station.getStationNoL1());
//            iicpResponseBody = virtualSteelPlateStartPalletService.process(jsonObject,logStationNo.get());
            logMsg = "从中控子系统接收【虚拟钢板就位信号】接收成功";

        /*    log.info(logService.formatMap(logMsg, logStationNo.get(),
                    JSON.toJSONString(jsonObject) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/
            iicpResponseBody.setStationNo1(logStationNo.get());
            iicpResponseBody.setResponse_data(logMsg);
            String s = JSON.toJSONString(jsonObject.get("request_data"));
            JSONObject check_data = JSON.parseObject(s);
            boolean simulatedException = isSimulatedException(check_data);
            if (simulatedException){
                throw new Exception("模拟异常信号");
            }
        } catch (Exception e) {

            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            logMsg ="从中控子系统成功接收【虚拟钢板就位信号】处理异常";
            logException(logStationNo.get(),e,logMsg,1,keyFieldsMap,JSON.toJSONString(jsonObject),iicpResponseBody);
            iicpResponseBody.setStationNo1(logStationNo.get());
            iicpResponseBody.setResponse_data(logMsg);
        }finally {
            logMsg = "从中控子系统成功接收【虚拟钢板就位信号】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo.get(),
                    JSON.toJSONString(jsonObject) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        return iicpResponseBody;
    }

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
}
