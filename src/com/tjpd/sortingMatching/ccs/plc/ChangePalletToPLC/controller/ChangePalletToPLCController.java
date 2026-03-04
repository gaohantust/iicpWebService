package com.tjpd.sortingMatching.ccs.plc.ChangePalletToPLC.controller;

import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.sortingMatching.ccs.plc.ChangePalletToPLC.ChangePalletToPLCService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 *1.20.通知PLC更换/呼叫托盘（森峰）
 */
@Controller
public class ChangePalletToPLCController {
    @Autowired
    private ChangePalletToPLCService changePalletToPLCService;


    @RequestMapping("/changePalletToPLC.do")
    @ResponseBody
    public IicpResponseBody changePallet(@RequestBody IicpRequestBody data) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_time(DateUtils.getDate2());

        try {
            changePalletToPLCService.process(data);
            iicpResponseBody.setResponse_result(0);
            iicpResponseBody.setResponse_data("通知PLC【更换/呼叫托盘】发送成功");
        } catch (ErrorResponseException | ModbusTransportException | ModbusInitException e) {
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data("通知PLC【更换/呼叫托盘】发送失败");
        }

        return iicpResponseBody;
    }
}
