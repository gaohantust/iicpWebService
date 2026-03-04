package com.tjpd.common.visionAbnormalResend.controller;

import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sortingMatching.ccs.receiveTask.controller.ReceiveTaskController;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * @author hanyubao
 */
@RestController
@RequestMapping("/")
public class ClearResendRecordController {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ClearResendRecordController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @GetMapping("/clearResendRecord.do")
    public String deleteData(String id) {
        try {
            sendFailureMessagesService.delete(id);
            log.debug(logService.formatMap("根据id从异常重发表中删除数据","XTJK",null,null));
        } catch (Exception e) {
            HashMap<String, Object> hashMap = new HashMap<>();
            hashMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.debug(logService.formatMap("根据id从异常重发表中删除数据删除失败","XTJK",null,hashMap));
        }
        return "操作成功。";
    }
}
