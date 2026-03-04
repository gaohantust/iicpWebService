package com.tjpd.sortingMatching.ccs.taskAnalysisResult.thread;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.sortingMatching.ccs.taskAnalysisResult.service.SendAnalysisResultToCcs;

import java.util.Map;

public class SendAnalysisResultToCcsThread extends Thread {

    private JSONObject jsonObject;

    private String logStationNo;

    private Map<String,Object> keyFieldsMap;

    public SendAnalysisResultToCcsThread(JSONObject jsonObject,String logStationNo,Map<String,Object> keyFieldsMap){
        this.jsonObject = jsonObject;
        this.logStationNo = logStationNo;
        this.keyFieldsMap = keyFieldsMap;
    }

    @Override
    public void run() {
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        //调用像中控发送报文处理类
        SendAnalysisResultToCcs sendAnalysisResultToCcs = BeanUtil.getBean(SendAnalysisResultToCcs.class);
        sendAnalysisResultToCcs.sendAnalysisResult(jsonObject, logStationNo, keyFieldsMap);
    }
}
