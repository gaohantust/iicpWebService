package com.tjpd.sortingMatching.ccs.halfPallet.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.halfPallet.service.HalfPalletPullToHousewareService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;

@Controller
@RequestMapping("/sortingMatching/ccs/halfPalletPullToHouseware")
public class HalfPalletPullToHousewareController extends BaseController<BusinessEntity> {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(HalfPalletPullToHousewareController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private HalfPalletPullToHousewareService halfPalletPullToHousewareService;
    @Autowired
    private StationService stationService;


    /*
     * 接收半托拉到立库
     * */
    @RequestMapping("/service.do")
    @ResponseBody
    public IicpResponseBody halfPalletPullToHouseware(@RequestBody IicpRequestBody data) {

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(StringUtils.getDateTimeString());
        iicpResponseBody.setResponse_result(0);

        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        String interfaceUrl = stationService.getInterfaceUrl("1120");
        data.setRESEND_URL(interfaceUrl);

        JSONObject jsonObject;
        String logMsg;
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        try {
            try {
                jsonObject = JSON.parseObject(requestLogString);
            } catch (Exception e) {
                logMsg = "从中控子系统接收【接收半托拉到立库】报文内容错误";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestLogString
                        + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());


            iicpResponseBody = halfPalletPullToHousewareService.validate(jsonObject, logStationNo, keyFieldsMap);
            if (!"0".equals(iicpResponseBody.getResponse_result())) {
                return iicpResponseBody;
            }
            iicpResponseBody = halfPalletPullToHousewareService.process(jsonObject);
            String s = JSON.toJSONString(jsonObject.get("request_data"));
            JSONObject check_data = JSON.parseObject(s);
            boolean simulatedException = isSimulatedException(check_data);
            if (simulatedException) {
                throw new Exception("模拟异常信号");
            }
        } catch (Exception e) {
            logMsg = "从中控子系统接收【接收半托拉到立库】处理异常";
            logException(logStationNo, e, logMsg,1, keyFieldsMap, requestLogString, iicpResponseBody);
        } finally {
            logMsg = "从中控子系统接收【接收半托拉到立库】退出处理";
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
