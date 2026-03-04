package com.tjpd.support.controller;

import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.exception.BusinessException;

import com.tjpd.support.service.BigPartCodingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * 中大件打码controller
 * */
@Controller
@RequestMapping("/bigPartCodingController")
public class BigPartCodingController {
    private final static Logger log = LoggerFactory.getLogger(BigPartCodingController.class);
    private LogService logService = new LogService();
    @Autowired
    private BigPartCodingService bigPartCodingService;

    /**
     * 开始打码
     * */
    @RequestMapping("/startCoding.do")
    @ResponseBody
    public void startCoding(){
        String logStation = "HJDM01";
        String msg = "【调试支持】向视觉子系统成功发送【开始分拣钢板概要信息】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        log.info(logService.formatMap("【调试支持】人工点击【开始打码】按钮", logStation, keyFieldsMap));
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();

        int result1 = 0;
        try {
            result1 = bigPartCodingService.startAndSkipCoding("C32",requestFileNameList,responseFileNameList,"startSorting.json",null);
        } catch (Exception e) {
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】"+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        int result2 = 0;
        try {
            result2 = bigPartCodingService.startAndSkipCoding("C31",requestFileNameList,responseFileNameList,"startSorting.json",null);
        } catch (Exception e) {
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】"+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);
        if(1 == result1 || 1 == result2){
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else if(1 == result2 || 2 == result2){
            msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        if(0 == result1 && 0 == result2){
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
            return ;
        }
        msg = "【调试支持】向视觉子系统发送【开始分拣钢板概要信息】未知原因失败";
        log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        throw new BusinessException("errorMessage",msg);
    }

    /**
     * 跳过当前批次
     * */
    @RequestMapping("/skipCoding.do")
    @ResponseBody
    public void skipCoding(@RequestBody String leftRight){
        String logStation = "HJDM01";
        String msg = "【调试支持】向视觉子系统成功发送【结束分拣钢板信号】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        log.info(logService.formatMap("【调试支持】人工点击【跳过当前批次】按钮", logStation, keyFieldsMap));
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();

        int result1 = 0;
        try {
            result1 = bigPartCodingService.startAndSkipCoding("C32",requestFileNameList,responseFileNameList,"finishSorting.json",leftRight);
        } catch (Exception e) {
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】"+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        int result2 = 0;
        try {
            result2 = bigPartCodingService.startAndSkipCoding("C31",requestFileNameList,responseFileNameList,"finishSorting.json",leftRight);
        } catch (Exception e) {
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】"+e.getMessage();
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);

       if(1 == result1 || 1 == result2){
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else if(2 == result1 || 2 == result2){
            msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        if(0 == result1 && 0 == result2){
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
            return ;
        }
        msg = "【调试支持】向视觉子系统发送【结束分拣钢板信号】未知原因失败";
        log.error(logService.formatMap(msg, logStation, keyFieldsMap));
        throw new BusinessException("errorMessage",msg);
    }
}
