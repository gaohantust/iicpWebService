package com.tjpd.sortingMatching.ccs.plc.virtualPalletStep.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.plc.virtualPalletStep.VirtualPalletStepService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;

@Controller
public class VirtualPalletStepController {
    @Autowired
    private VirtualPalletStepService virtualPalletStepService;
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualPalletStepController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private StationService stationService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private RedisService redisService;

    /**
     * 向PLC发送虚拟托盘步进
     *
     * @param data
     * @return
     */
    @RequestMapping("/css/sendVirtualPalletStep.do")
    @ResponseBody
    public IicpResponseBody virtualPalletStep(@RequestBody IicpRequestBody data) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logStationNo = "XTJK";
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        JSONArray requestDataArray = JSON.parseArray(JSON.toJSONString(data.getRequest_data()));
        JSONObject request_data = null;
        if(requestDataArray != null && requestDataArray.size() > 0){
            request_data = requestDataArray.getJSONObject(0);
        }

        /**
         * 入参：pallet_position_nos 托盘位置编号（多个以逗号分割）、
         * sort_batch_nos 分拣批次号（多个以逗号分割）
         */
        //（1）组装map数据，状态为1、托盘位置编号、分拣批次号，调用“写入PLC数据方法”向PLC写入数据。
        //（2）根据第（2）步的结果生成日志。
        //（3）发送成功返回true，发送失败返回false。
        String pallet_position_nos = request_data.getString("pallet_position_nos");
        String sort_batch_nos = request_data.getString("sort_batch_nos");

        VirtualPallets virtualPallet = virtualPalletsService.findByID(sort_batch_nos);
        if (virtualPallet != null) {
                boolean mark = virtualPalletStepService.virtualPalletStep(pallet_position_nos, sort_batch_nos);
                iicpResponseBody.setRequest_code(data.getRequest_code());
                iicpResponseBody.setResponse_result(mark ? 0 : 1);
                iicpResponseBody.setResponse_time(DateUtils.getDate2());
                String logMsg = "向PLC发送虚拟托盘步进" + (mark ? "成功" : "失败");
                iicpResponseBody.setResponse_data(logMsg);
                //修改虚拟托盘数据。修改上一步得到虚拟托盘状态为2（分拣已完成），结束时间为当前系统时间。
                String sort_station_no = virtualPallet.getSort_station_no();
                Station stationByNoL1 = virtualPalletsService.getStationByNo(sort_station_no);
                logStationNo = stationByNoL1.getStationNoL1();
                if (mark) {
                    log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), null));

                } else {
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), null));

                }
        }
        return iicpResponseBody;
    }
}
