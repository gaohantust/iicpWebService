package com.tjpd.matching.ccs.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.platform.core.*;
import com.tjpd.setting.station.service.StationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * @author maohaiyang
 * @date 2023/10/23
 */
@Controller
@RequestMapping("/matching/ccs/task")
public class ReceiveMatchingTaskController {
    @Autowired
    private ReceiveMatchingTaskService receiveMatchingTaskService;
    @Autowired
    private StationService stationService;

    /**
     * 4.3.	LES向ATS发送配盘或合盘任务
     * @param requestBody
     * @return
     */
    @RequestMapping("/receiveMatchingTask.do")
    @ResponseBody
    public IicpResponseBody receiveMatchingTask(@RequestBody IicpRequestBody requestBody){
        IicpResponseBody responseBody = new IicpResponseBody();
        try {
            JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue));
            responseBody = receiveMatchingTaskService.process(jsonObject);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return responseBody;
    }

}
