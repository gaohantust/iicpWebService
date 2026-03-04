package com.tjpd.sortingMatching.ccs.plc.stopOrRecover;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.setting.station.service.StationService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class StopOrRecoverController {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(StopOrRecoverController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StopOrRecoverService stopOrRecoverService;
    @Autowired
    private StationService stationService;


    @RequestMapping("/plcStopOrRecoverLine.do")
    @ResponseBody
    public IicpResponseBody returnVirtualPalletReady(@RequestBody IicpRequestBody data){
        JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
        /**
         * 入参：pallet_position_no 托盘位置编号、error_code 异常码
         */

        String logStationNo = "XTJK";
        int stop_or_recover = request_data.getIntValue("stop_or_recover");
        int scope = request_data.getIntValue("scope");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        String interfaceUrl = stationService.getInterfaceUrl("3110");
        data.setRESEND_URL(interfaceUrl);

        try {
            boolean mark = stopOrRecoverService.stopOrRecover(stop_or_recover, scope);
            if (mark){
                iicpResponseBody.setResponse_result(0);
                String logMsg = "向PLC发送停线或恢复信号成功";
                iicpResponseBody.setResponse_data(logMsg);
                log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data)+JSON.toJSONString(iicpResponseBody), null));
            }else {
                iicpResponseBody.setResponse_result(1);
                String logMsg = "向PLC发送停线或恢复信号失败";
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data)+JSON.toJSONString(iicpResponseBody), null));

            }
        } catch (Exception e) {
            iicpResponseBody.setResponse_result(1);
            String logMsg = "向PLC发送停线或恢复信号失败";
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data)+JSON.toJSONString(iicpResponseBody), null));

        }

        return iicpResponseBody;
    }
}
