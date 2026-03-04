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
 * 机器人码盘controller
 * */
@Controller
@RequestMapping("/robotPalletController")
public class RobotPalletController {
    private final static Logger log = LoggerFactory.getLogger(RobotPalletController.class);
    private LogService logService = new LogService();
    @Autowired
    private RobotPalletService robotPalletService;

    /**
     * 开始码盘
     * */
    @RequestMapping("/startPallet.do")
    @ResponseBody
    public void startPallet(){
        String logStation =  "A31000";
        String msg = "【调试支持】向视觉子系统成功发送【工件匹配模板】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        log.info(logService.formatMap("【调试支持】人工点击【开始码盘】按钮", logStation, keyFieldsMap));
        List<String> requestFileNameList = new ArrayList<>();
        List<String> responseFileNameList = new ArrayList<>();
        String station = "A31A00";
        //发送模板
        int result = robotPalletService.startCodingPallet(station,requestFileNameList,responseFileNameList,false);

        String[] requestFileNameArray = requestFileNameList.toArray(new String[requestFileNameList.size()]);
        String[] responseFileNameArray = responseFileNameList.toArray(new String[responseFileNameList.size()]);
        keyFieldsMap.put("requestFileName",requestFileNameArray);
        keyFieldsMap.put("file",responseFileNameArray);

        if(0 == result){
            log.info(logService.formatMap(msg, logStation, keyFieldsMap));
            return ;
        }else if(1 == result){
            msg = "【调试支持】向视觉子系统发送【工件匹配模板】未找到文件";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }else if(2 == result){
            msg = "【调试支持】向视觉子系统发送【工件匹配模板】下发失败";
            log.error(logService.formatMap(msg, logStation, keyFieldsMap));
            throw new BusinessException("errorMessage",msg);
        }
        msg = "【调试支持】向视觉子系统发送【工件匹配模板】未知原因失败";
        log.error(logService.formatMap(msg, logStation, keyFieldsMap));
    }
}
