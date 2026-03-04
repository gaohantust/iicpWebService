package com.tjpd.coding.receiveCodingResult.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.coding.receiveCodingResult.service.ReceiveCodingResultService;

import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Controller
@RequestMapping("/coding")
public class ReceiveCodingResultController {
    @Autowired
    private ReceiveCodingResultService receiveCodingResultService;

    /**
     * 打码系统向分拣系统反馈任务执行结果
     * @param data
     * @return
     */
    @RequestMapping("/receiveCodingResult.do")
    @ResponseBody
    public String receiveCodingResult (@RequestBody String data){
        AtomicReference<String> atomicReference = new AtomicReference<>();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        JSONObject jsonObject = JSONObject.parseObject(data);
        JSONObject validate = receiveCodingResultService.validate(jsonObject, atomicReference, keyFieldsMap);
        if (validate.getBooleanValue("success")){
            return receiveCodingResultService.process(jsonObject, atomicReference, keyFieldsMap);
        }else {
            return JSONUtil.getJson(validate);
        }


    }

}
