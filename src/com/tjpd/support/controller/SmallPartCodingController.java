package com.tjpd.support.controller;

import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.exception.BusinessException;

import com.tjpd.support.service.RobotPalletService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * 小件打码controlller
 * */
@Controller
@RequestMapping("/smallPartCodingController")
public class SmallPartCodingController {
    private final static Logger log = LoggerFactory.getLogger(SmallPartCodingController.class);
    private LogService logService = new LogService();
    @Autowired
    private RobotPalletService robotPalletService;

    /**
     * 开始打码
     * */
    @RequestMapping("/startCoding.do")
    @ResponseBody
    public void startCoding(){
        String logStation = "A52000";
        String msg = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
        log.info(logService.formatMap("【调试支持】人工点击【开始打码】按钮", logStation, keyFieldsMap));
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();

        List<String> responseFileNameList1 = new ArrayList<>();
        List<String> responseFileNameList2 = new ArrayList<>();
        String station = "A31A00";

        //发送打码和模板
        int result = robotPalletService.startCodingPallet(station,requestFileNameList,responseFileNameList,true);

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        for(String responseFileName:responseFileNameList){
            if(responseFileName.toLowerCase().indexOf("code_")!=-1){
                responseFileNameList1.add(responseFileName);
            }else{
                responseFileNameList2.add(responseFileName);
            }
        }
        String[] responseFileNameArray1 = responseFileNameList1.toArray(new String[responseFileNameList1.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray1);

        String[] responseFileNameArray2 = responseFileNameList2.toArray(new String[responseFileNameList2.size()]);
        keyFieldsMap2.put("requestFileName",requestFileNameArray);
        keyFieldsMap2.put("file",responseFileNameArray2);

        if(0 == result){
            log.info(logService.formatMap( "【调试支持】向视觉子系统成功发送【工件匹配模板】", logStation, keyFieldsMap2));
            log.info(logService.formatMap( "【调试支持】向视觉子系统成功发送【小件打码内容】", logStation, keyFieldsMap));
            return ;
        }else if(1 == result){
            msg = "【调试支持】向视觉子系统发送【工件匹配模板】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap2));
            msg = "【调试支持】向视觉子系统发送【小件打码内容】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else if(2 == result){
            msg = "【调试支持】向视觉子系统发送【工件匹配模板】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap2));
            msg = "【调试支持】向视觉子系统发送【小件打码内容】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        msg = "【调试支持】向视觉子系统发送【工件匹配模板】未知原因失败";
        log.error(logService.formatMap(msg, logStation, keyFieldsMap2));
        throw new BusinessException("errorMessage",msg);
    }
}
