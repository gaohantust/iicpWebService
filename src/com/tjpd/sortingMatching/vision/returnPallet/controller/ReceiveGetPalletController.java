package com.tjpd.sortingMatching.vision.returnPallet.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sortingMatching.vision.returnPallet.ReturnPalletService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 接收工件托盘位置请求
 * @创建人 hexj
 * @创建时间 2026/1/30
 * @描述
 */
@Controller
@RequestMapping("/sortingMatching/vision/getPallet")
public class ReceiveGetPalletController  extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveGetPalletController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private ReturnPalletService returnPalletService;
    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }

    @RequestMapping("/service.do")
    @ResponseBody
    public String receiveGetPart(@RequestBody String data){
        Map<String,Object> map = new HashMap<>();

        JSONObject jsonObject = new JSONObject();
        String logMsg = "";
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        try {
            jsonObject = JSON.parseObject(data);
            long time = System.currentTimeMillis();
            jsonObject.put("request_log_id", UUIDGenerator.getUUID().toUpperCase());
            jsonObject.put("request_file_time", time);
            AtomicReference<String> atomicReference = new AtomicReference<>();
            map = returnPalletService.receivePartPalletLocationRequest(jsonObject, "", atomicReference,keyFieldsMap);

            String jsonString = JSON.toJSONString(map);
            logStationNo = atomicReference.get();
            logMsg = "从视觉子系统【接收工件托盘位置请求数据接口】接收成功";
            // log.info(logService.formatMap(logMsg, logStationNo, jsonObject+jsonString, keyFieldsMap));
        } catch (Exception e) {
            logMsg = "从视觉子系统【接收工件托盘位置请求数据接口】接收失败";
            map.put("response_result","99");
            map.put("response_data",e.getMessage());
            String jsonString = JSON.toJSONString(map);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObject+jsonString, keyFieldsMap));
        }
        return JSONUtil.getJson(map);
    }
}
