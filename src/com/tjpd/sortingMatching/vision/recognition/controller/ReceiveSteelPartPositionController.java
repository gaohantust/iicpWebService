package com.tjpd.sortingMatching.vision.recognition.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sortingMatching.vision.recognition.SteelPartPositionService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 接收钢板工件实际位置信息
 * @创建人 hexj
 * @创建时间 2026/2/10
 * @描述
 */
@Controller
@RequestMapping("/sortingMatching/vision/receiveSteelPartPosition")
public class ReceiveSteelPartPositionController extends BaseController<BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveSteelPartPositionController.class);//新增
    private final LogService logService = new LogService();
    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }
    @Autowired
    private SteelPartPositionService steelPartPositionService;
    @RequestMapping("/service.do")
    @ResponseBody
    public String receiveSteelPartPosition(@RequestBody String data){
        Map<String,Object> map = new HashMap<>();
        JSONObject jsonObject = new JSONObject();
        String logMsg = "";
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new HashMap<>();
        try {
            jsonObject = JSON.parseObject(data);
            AtomicReference<String> atomicReference = new AtomicReference<>();
            map = steelPartPositionService.steelPartPosition(jsonObject);

//            String jsonString = JSON.toJSONString(map);
            logStationNo = atomicReference.get();
            logMsg = "从视觉子系统【接收钢板工件实际位置信息】接收成功";
            // log.info(logService.formatMap(logMsg, logStationNo, jsonObject+jsonString, keyFieldsMap));
        } catch (Exception e) {
            logMsg = "从视觉子系统【接收钢板工件实际位置信息】接收失败";
            map.put("response_result","99");
            map.put("response_data",e.getMessage());
            String jsonString = JSON.toJSONString(map);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObject+jsonString, keyFieldsMap));
        }
        return JSONUtil.getJson(map);
    }

}
