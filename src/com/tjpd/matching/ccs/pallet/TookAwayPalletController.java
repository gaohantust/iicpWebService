package com.tjpd.matching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicReference;

@RequestMapping("/matching/ccs/pallet")
@Controller
public class TookAwayPalletController {
    @Autowired
    private TookAwayPalletService tookAwayPalletService;
    @Autowired
    private LogUtil logUtil;

    protected final static Logger log = LoggerFactory.getLogger(NotifySteelArriveCacheStationService.class);
    private final LogService logService = new LogService();

    /**
     * @author maohaiyang
     * @date 2023/11/08
     * @description LES向ATS发送托盘已拉走信号
     */
    @RequestMapping("/tookAwayPallet.do")
    @ResponseBody
    public IicpResponseBody tookAwayPallet(@RequestBody IicpRequestBody requestBody) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        AtomicReference<String> logStationNo = new AtomicReference<>();
        logStationNo.set("XTJK");
        //返回值变量属性赋初始值
        IicpResponseBody responseBody = new IicpResponseBody();
        String responseData = "";
        int responseResult = 1;
        try {
            responseBody.setRequest_code(requestBody.getRequest_code());
            responseBody.setResponse_time(DateUtils.getDate2());
            JSONObject requestBodyJsonObj = JSON.parseObject(JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue));
            JSONObject request_data = JSON.parseObject(JSON.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue));
            responseBody.setRequest_code(requestBody.getRequest_code());
            responseBody.setResponse_time(DateUtils.getDate2());
            //调用数据验证方法
            responseBody = tookAwayPalletService.validate(requestBodyJsonObj,logStationNo);
            if (responseBody.getResponse_result().equals("0")) {
                //数据正确性验证成功----调用业务处理方法
                String ccs_pallet_no = request_data.getString("ccs_pallet_no");
                responseBody = tookAwayPalletService.process(ccs_pallet_no, responseBody);
                return responseBody;
            }
        }catch (Exception e) {
            e.printStackTrace();
            responseData = "【LES向ATS发送托盘已拉走信号】处理异常";
            responseResult = 1;
            responseBody.setResponse_data(responseData);
            responseBody.setResponse_result(responseResult);
            String jsonStringReq = JSONObject.toJSONString(requestBody, SerializerFeature.WriteMapNullValue);
            logUtil.logException(logStationNo.get(), e, responseData, responseResult, keyFieldsMap, jsonStringReq, responseBody);
            return responseBody;
        }
        return responseBody;
    }
}
