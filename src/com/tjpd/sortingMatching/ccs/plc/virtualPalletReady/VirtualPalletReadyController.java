package com.tjpd.sortingMatching.ccs.plc.virtualPalletReady;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/sortingMatching/ccs/returnVirtualPalletReady")
public class VirtualPalletReadyController {

    @Autowired
    private VirtualPalletReadyService virtualPalletReadyService;

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualPalletReadyController.class);//新增
    private final LogService logService = new LogService();

    @RequestMapping("/service.do")
    public IicpResponseBody returnVirtualPalletReady(@RequestBody IicpRequestBody data){
        String interfaceUrl = virtualPalletReadyService.getInterfaceUrl("3101");
        data.setRESEND_URL(interfaceUrl);

        JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
        /**
         * 入参：pallet_position_no 托盘位置编号、error_code 异常码
         */
        String station_no = request_data.getString("station_no");
        String logStationNo = "HJFJ01";
        int error_code = request_data.getIntValue("error_code");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        try {
            virtualPalletReadyService.returnVirtualPalletReady(station_no,error_code);
            iicpResponseBody.setResponse_result(0);
            String logMsg = "向PLC反馈接收虚拟托盘就绪情况成功";
            iicpResponseBody.setResponse_data(logMsg);
            log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data)+JSON.toJSONString(iicpResponseBody), null));
        } catch (Exception e) {
            iicpResponseBody.setResponse_result(1);
            String logMsg = "向PLC反馈接收虚拟托盘就绪情况失败";
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data)+JSON.toJSONString(iicpResponseBody), null));
        }

        return iicpResponseBody;
    }
}
