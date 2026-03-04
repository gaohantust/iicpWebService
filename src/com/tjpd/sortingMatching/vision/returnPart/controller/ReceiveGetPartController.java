package com.tjpd.sortingMatching.vision.returnPart.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 接收工件请求/返回钢板的工件信息的数据接口
 * @创建人 hexj
 * @创建时间 2026/1/29
 * @描述
 */
@Controller
@RequestMapping("/sortingMatching/vision/getPart")
public class ReceiveGetPartController extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveGetPartController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private ReturnPartService returnPartService;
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
//            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            Map<String, Object> temMap = new HashMap<>();
            long time = System.currentTimeMillis();
            temMap.put("time", time);
            jsonObject.put("request_log_id", UUIDGenerator.getUUID().toUpperCase());
            jsonObject.put("request_file_time", time);
            AtomicReference<String> atomicReference = new AtomicReference<>();

            map = returnPartService.visionRequestGetPart(jsonObject,"",atomicReference,keyFieldsMap,temMap);

            String jsonString = JSON.toJSONString(map);
            logStationNo = atomicReference.get();
            logMsg = "从视觉子系统接收【分拣系统返回钢板的工件信息的数据接口】接收成功";
            // log.info(logService.formatMap(logMsg, logStationNo, jsonObject+jsonString, keyFieldsMap));
        } catch (Exception e) {
            logMsg = "从视觉子系统接收【分拣系统返回钢板的工件信息的数据接口】接收失败";
            map.put("response_result","99");
            map.put("response_data",e.getMessage());
            String jsonString = JSON.toJSONString(map);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObject+jsonString, keyFieldsMap));
        }
        return JSONUtil.getJson(map);
    }
}
