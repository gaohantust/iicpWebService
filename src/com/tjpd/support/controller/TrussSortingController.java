package com.tjpd.support.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.setting.param.system.service.ParamsService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.support.service.ReceiveDataService;
import com.tjpd.support.service.SortingService;
import com.tjpd.support.util.ReturnPartUtil;
import com.tjpd.support.util.SupportFileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 桁架分拣controller
 * */
@Controller
@RequestMapping("/TrussSortingController")
public class TrussSortingController {
    private final static Logger log = LoggerFactory.getLogger(TrussSortingController.class);
    private LogService logService = new LogService();
    @Autowired
    private SortingService sortingService;
    @Autowired
    private StationService stationsService;
    @Autowired
    private ReceiveDataService receiveDataService;
    @Autowired
    private ParamsService paramsService;

    /**
     * 开始分拣
     * */
    @RequestMapping("/startSorting.do")
    @ResponseBody
    public void startSorting(@RequestBody String station){
        String logStation = "A21000";
        String msg = "【调试支持】向视觉子系统成功发送【开始分拣钢板概要信息】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        log.info(logService.formatMap("【调试支持】人工点击【开始分拣】按钮", logStation, keyFieldsMap));
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();

        if(StringUtils.isEmpty(station)){
            msg = "【调试支持】人工点击【开始分拣】按钮 停靠位编号不能为空";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        int result = 0;
        try {
            result = sortingService.startSorting(station,requestFileNameList,responseFileNameList);
        } catch (Exception e) {
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】"+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);

        if(0 == result){
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
            //根据工件发送方式（1视觉请求工件;2分拣主动发送工件）发送工件return----start
            try {
                //延迟SENDPARTTIMEINTERVAL毫秒秒后发送return
                Thread.sleep(SysConfig.getInt("sendPartTimeInterval"));
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            Map<String,String> returnPartSortNoMap = ReturnPartUtil.getReturnPartSortNo(station,null,-1);
            String code = returnPartSortNoMap.get("code");
            if("0".equals(code)){
                for(Map.Entry<String,String> entry : returnPartSortNoMap.entrySet()){
                    String key = entry.getKey();
                    String value = entry.getValue();
                    if("code".equals(key) || "msg".equals(key)){
                        continue;
                    }
                    receiveDataService.getPartForGQG(station,key,value);
                }
            }else if ("999".equals(code)){
                msg = "等待视觉get请求";
            }else{
                if(returnPartSortNoMap.containsKey("msg")){
                    String returnMsg =  returnPartSortNoMap.get("msg");
                    msg = "【调试支持】向视觉子系统发送【工件信息】" + returnMsg;
                    log.error(logService.formatMap(msg, logStation, keyFieldsMap));
                    throw new BusinessException("errorMessage",msg);
                }else{
                    msg = "【调试支持】向视觉子系统发送【工件信息】未知原因异常";
                    log.error(logService.formatMap(msg, logStation, keyFieldsMap));
                }
            }
            //根据工件发送方式（1视觉请求工件;2分拣主动发送工件）发送工件return----end
        }else if(1 == result){
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else if(2 == result){
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else{
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】未知原因失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }

    }

    /**
     * 强制结束
     * */
    @RequestMapping("/forceFinishSorting.do")
    @ResponseBody
    public void forceFinishSorting(@RequestBody String station){
        String logStation = "A21000";
        String msg = "【调试支持】向视觉子系统成功发送【结束分拣钢板信号】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        log.info(logService.formatMap("【调试支持】人工点击【强制分拣完成】按钮", logStation, keyFieldsMap));
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();

        if(StringUtils.isEmpty(station)){
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】停靠位编号不能为空";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }

        int result = 0;
        try {
            result = sortingService.forceFinishSorting(station,requestFileNameList,responseFileNameList);
        } catch (Exception e) {
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】"+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);

        if(0 == result){
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
            return ;
        }else if(1 == result){
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else if(2 == result){
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】未知原因失败";
        log.error(logService.formatMap(msg, logStation, keyFieldsMap));
    }

    /**
     * 完成分拣
     * */
    @RequestMapping("/sortingComplete.do")
    @ResponseBody
    public void sortingComplete(@RequestBody String station){

        String logStation =  "A21000";
        String msg = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        log.info(logService.formatMap("【调试支持】人工点击【分拣完成】按钮", logStation, keyFieldsMap));
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();
        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);
        keyFieldsMap.put("steel_station",station);
        if(StringUtils.isEmpty(station)){
            msg = "【调试支持】人工点击【分拣完成】按钮 停靠位编号不能为空";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        //组织报文给中控发送“中控系统接收分拣工位分拣完成”信号

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String fileName =  SysConfig.getString("sortingCompleteReportFile");
        JSONObject dataJsonObject = SupportFileUtil.getFileByFileName(station,fileName);
        if(dataJsonObject == null || dataJsonObject.isEmpty()){
            msg = "【调试支持】向中控子系统发送【分拣完成信号】未找到上报JSON文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(dataJsonObject.getString("request_code"));
        sanyRequestBody.setRequest_name(dataJsonObject.getString("request_name"));
        sanyRequestBody.setRequest_time(dataJsonObject.getString("request_time"));
        sanyRequestBody.setRequest_data(dataJsonObject.getJSONObject("request_data"));
        String completePostUrl = paramsService.getInterfaceUrl("1105");
        iicpResponseBody = stationsService.sendMESReportPost(completePostUrl, sanyRequestBody, "1105");
        keyFieldsMap.put("portUrl",completePostUrl);
        if (iicpResponseBody.getResponse_result().equals("0")) {
            msg = "【调试支持】向中控子系统成功发送【分拣完成信号】";
            log.info(logService.formatMap(msg, logStation, JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody.getResponse_data()), keyFieldsMap));
        } else {
            keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,completePostUrl));
            msg = "【调试支持】向中控子系统发送【分拣完成信号】通信失败";
            log.error(logService.formatMap(msg, logStation,JSON.toJSONString(sanyRequestBody)+ ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
    }

    /**
     * 重置任务
     * */
    @RequestMapping("/resetMission.do")
    @ResponseBody
    public void resetMission(@RequestBody String station){
        Station stationByNo = stationsService.getStationByNo(station);
        String logStation =  stationByNo.getStationNoL1();
        String msg = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        log.info(logService.formatMap("【调试支持】人工点击【重置任务】按钮", logStation, keyFieldsMap));

        if(StringUtils.isEmpty(station)){
            msg = "【调试支持】人工点击【重置任务】按钮 停靠位编号不能为空";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();
        //下发给视觉finishSorting
        int forceFinishCodingResult = 0;
        try {
            forceFinishCodingResult = sortingService.forceFinishSorting(station,requestFileNameList,responseFileNameList);
        } catch (Exception e) {
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】"+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);

        if(1 == forceFinishCodingResult){
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else if(2 == forceFinishCodingResult){
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        msg = "【调试支持】向视觉子系统成功发送【结束分拣钢板信号】";
        log.info(logService.formatMap(msg, logStation, keyFieldsMap));
        //延迟500ms
        try {
           Thread.sleep(SysConfig.getInt("delaySeconds"));
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        List<String> requestFileNameList1 = new ArrayList<>();
        List<String> responseFileNameList1 = new ArrayList<>();
        //下发给视觉startSorting
        int startCodingResult = 0;
        try {
            startCodingResult = sortingService.startSorting(station,requestFileNameList1,responseFileNameList1);
        } catch (Exception e) {
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】未找到文件"+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }

        String[] requestFileNameArray1 = requestFileNameList1.toArray(new String[requestFileNameList1.size()]);
        String[] responseFileNameArray1 = responseFileNameList1.toArray(new String[responseFileNameList1.size()]);
        keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("requestFileName",requestFileNameArray1);
        keyFieldsMap.put("file",responseFileNameArray1);

        if(0 == startCodingResult){
            msg = "【调试支持】向视觉子系统成功发送【开始分拣钢板概要信息】";
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
            //根据工件发送方式（1视觉请求工件;2分拣主动发送工件）发送工件return----start
            try {
                //延迟SENDPARTTIMEINTERVAL毫秒秒后发送return
                Thread.sleep(SysConfig.getInt("sendPartTimeInterval"));
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            Map<String,String> returnPartSortNoMap = ReturnPartUtil.getReturnPartSortNo(station,null,-1);
            String code = returnPartSortNoMap.get("code");
            if("0".equals(code)){
                for(Map.Entry<String,String> entry : returnPartSortNoMap.entrySet()){
                    String key = entry.getKey();
                    String value = entry.getValue();
                    if("code".equals(key) || "msg".equals(key)){
                        continue;
                    }
                    receiveDataService.getPartForGQG(station,key,value);
                }
            }else if ("999".equals(code)){
                msg = "等待视觉get请求";
            }else{
                if(returnPartSortNoMap.containsKey("msg")){
                    String returnMsg =  returnPartSortNoMap.get("msg");
                    msg = "【调试支持】向视觉子系统发送【工件信息】" + returnMsg;
                    log.error(logService.formatMap(msg, logStation, keyFieldsMap));
                    throw new BusinessException("errorMessage",msg);
                }else{
                    msg = "【调试支持】向视觉子系统发送【工件信息】未知原因异常";
                    log.error(logService.formatMap(msg, logStation, keyFieldsMap));
                }
            }
            //根据工件发送方式（1视觉请求工件;2分拣主动发送工件）发送工件return----end
        }else if(1 == startCodingResult){
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else if(2 == startCodingResult){
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else{
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】未知原因失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        }
    }

}
