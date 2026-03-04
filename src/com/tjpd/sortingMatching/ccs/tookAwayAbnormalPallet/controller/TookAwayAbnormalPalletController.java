package com.tjpd.sortingMatching.ccs.tookAwayAbnormalPallet.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.tookAwayAbnormalPallet.service.TookAwayAbnormalPalletService;
import org.slf4j.Logger;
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
@RequestMapping("/sortingMatching/ccs/tookAwayAbnormalPallet")
public class TookAwayAbnormalPalletController extends BaseController<BusinessEntity> {

    protected final static Logger log = LoggerFactory.getLogger(TookAwayAbnormalPalletController.class);

    private LogService logService = new LogService();

    @Autowired
    private TookAwayAbnormalPalletService tookAwayAbnormalPalletService;
    @Autowired
    private StationService stationService;

    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody tookAwayAbnormalPallet(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        JSONObject jsonObject = null;

        String requestJSONString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "从中控子系统成功接收【异常件料框被拉走信号】";
        String interfaceUrl = stationService.getInterfaceUrl("1116");
        data.setRESEND_URL(interfaceUrl);

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(sdf.format(new Date()));

        iicpResponseBody.setResponse_data(logMsg);
        keyFieldsMap.put("REQUEST_ID",data.getRequest_code());
        keyFieldsMap.put("MODULE","");
        keyFieldsMap.put("STATION_NO3","");
        keyFieldsMap.put("PALLET_POSITION_NO","");
        keyFieldsMap.put("PALLET_NO","");
        keyFieldsMap.put("CCS_PALLET_NO","");

        try {
            try {
                jsonObject = JSON.parseObject(requestJSONString);
            } catch (Exception e) {
                e.printStackTrace();
                logMsg = "从中控接收【异常件料框被拉走信号】json转换异常";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestJSONString, keyFieldsMap));
                return iicpResponseBody;
            }
            iicpResponseBody = tookAwayAbnormalPalletService.validate(jsonObject, logStationNo, keyFieldsMap);
            if ("0".equals(iicpResponseBody.getResponse_result())) {
                iicpResponseBody = tookAwayAbnormalPalletService.process(jsonObject);
                String s = JSON.toJSONString(jsonObject.get("request_data"));
                JSONObject check_data = JSON.parseObject(s);
                boolean simulatedException = isSimulatedException(check_data);
                if (simulatedException){
                    throw new Exception("模拟异常信号");
                }
                keyFieldsMap.put("MODULE","托盘记录");
                logMsg="从中控子系统接收【接收异常件料框被拉走信号】接收成功";
                log.info(logService.formatMap(logMsg, logStationNo,
                        requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

        } catch (Exception e) {
            logMsg ="从中控接收【接收异常件料框被拉走信号】处理异常";
            logException(logStationNo,e,logMsg,1,keyFieldsMap, requestJSONString, iicpResponseBody);
        }finally {
            logMsg = "从中控接收【接收异常件料框被拉走信号】退出处理";
            log.debug(logService.formatMap(logMsg, logStationNo,
                    requestJSONString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        }
        return iicpResponseBody;
    }

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
}
