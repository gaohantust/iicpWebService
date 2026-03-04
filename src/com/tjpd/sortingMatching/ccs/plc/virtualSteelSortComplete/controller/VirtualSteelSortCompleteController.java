package com.tjpd.sortingMatching.ccs.plc.virtualSteelSortComplete.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.virtualPalletReady.VirtualPalletReadyController;
import com.tjpd.sortingMatching.ccs.plc.virtualSteelSortComplete.VirtualSteelSortCompleteService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/sortingMatching/css")
public class VirtualSteelSortCompleteController {

    @Autowired
    private VirtualSteelSortCompleteService virtualSteelSortCompleteService;
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualPalletReadyController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;

    @RequestMapping("/sendVirtualSteelSortComplete.do")
    @ResponseBody
    public IicpResponseBody virtualSteelSortComplete(@RequestBody IicpRequestBody data){
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        //String sendURL = "http://127.0.0.1/clearResendRecord.do?id="+ID;
        data.setCLEAR_URL(sendURL);

        String interfaceUrl = stationService.getInterfaceUrl("5203");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("MODULE", "中控系统");
        if (StringUtils.isEmpty(interfaceUrl)){
            //（1）组装map数据，状态为1、工位编号（二级工位）、分拣批次号，调用“写入PLC数据方法”向PLC写入数据。
            //（2）根据第（1）步发送结果生成日志。
            JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
            /**
             * 入参：station_no 工位编号（二级工位）、sort_batch_no 分拣批次号
             */
            String station_no = request_data.getString("station_no");
            keyFieldsMap.put("STATION_NO2",station_no+", "+stationService.getStationByNo(station_no).getStationShortName());
            Station stationByNo = stationService.getStationByNo(station_no);
            String logStationNo = stationByNo.getStationNoL1();
            String sort_batch_no = request_data.getString("sort_batch_no");
            keyFieldsMap.put("VIRTUAL_STEEL_NO", sort_batch_no);
            iicpResponseBody.setRequest_code(data.getRequest_code());
            iicpResponseBody.setResponse_time(DateUtils.getDate2());
            try {
                virtualSteelSortCompleteService.virtualSteelSortComplete(station_no,sort_batch_no);
                iicpResponseBody.setResponse_result(0);
                String logMsg = "向PLC发送虚拟钢板码盘完成信号成功";
                iicpResponseBody.setResponse_data(logMsg);
                log.debug(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data.getRequest_data()), keyFieldsMap));
            } catch (Exception e) {
                iicpResponseBody.setResponse_result(1);
                String logMsg = "向PLC发送虚拟钢板码盘完成信号失败";
                iicpResponseBody.setResponse_data(logMsg);
                keyFieldsMap.put("ERROR", e.getStackTrace());
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(data)+JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            }
        }else {
            JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
            String station_no = request_data.getString("station_no");
            Station stationByNo = stationService.getStationByNo(station_no);
            String logStationNo = stationByNo.getStationNoL1();
            iicpResponseBody = stationService.sendMESReportPost(interfaceUrl,data,"5203");
            String response_result = iicpResponseBody.getResponse_result();
            if ("0".equals(response_result)) {
                log.info(logService.formatMap( "向PLC发送虚拟钢板码盘完成信号成功", logStationNo, JSON.toJSONString(data.getRequest_data()), keyFieldsMap));
            }else {
                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                sendFailureMessages.setId(ID);
                sendFailureMessages.setSend_to_system(11);
                sendFailureMessages.setInterface_id("5203");
                sendFailureMessages.setBusiness_key("");
                sendFailureMessages.setTrigger_interface_id("");
                sendFailureMessages.setPending_content(JSON.toJSONString(data));
                sendFailureMessages.setPending_url(interfaceUrl);
                sendFailureMessages.setNeed_send(1);
                sendFailureMessages.setLast_sent_time(new Date());
                if (stationByNo!=null){
                    sendFailureMessages.setStation_no1(stationByNo.getStationNoL1());
                }
                keyFieldsMap.remove("ERROR");
                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                sendFailureMessagesService.save(sendFailureMessages);
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,interfaceUrl));
                log.error(logService.formatMap( "向PLC发送虚拟钢板码盘完成信号失败", logStationNo, JSON.toJSONString(data.getRequest_data()), keyFieldsMap));
            }
        }

        return iicpResponseBody;
    }
}
