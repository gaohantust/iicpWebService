package com.tjpd.sortingMatching.ccs.plc.sortingCompletedStationToPLC.controller;

import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.sortingMatching.ccs.plc.sortingCompletedStationToPLC.SortingCompletedStationToPLCService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 *发送分拣工位钢板分拣完成信号（森峰）
 */
@Controller
public class SortingCompletedStationToPLCController {
    @Autowired
    private SortingCompletedStationToPLCService sortingCompletedStationToPLCService;

    @RequestMapping("/completeSorting.do")
    @ResponseBody
    public IicpResponseBody sortingCompletionReport(@RequestBody IicpRequestBody data) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        try {
            sortingCompletedStationToPLCService.process(data);
            iicpResponseBody.setResponse_result(0);
            iicpResponseBody.setResponse_data("向中控子系统发送【反馈工位分拣完成】发送成功");
        } catch (ErrorResponseException | ModbusInitException | ModbusTransportException e) {
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data("向中控子系统发送【反馈工位分拣完成】发送失败");
        }

        return iicpResponseBody;
    }
}
