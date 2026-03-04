package com.tjpd.sortingMatching.ccs.flowPart.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 *发送工件流件异常信息处理类
 **/
@Service
public class FlowPartService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(FlowPartService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;


    /*
     * 反馈工件流件异常信息
     * @param station_no 机器人或桁架工位，
     * task_no 任务编号，
     * part_no 工件序号 ,
     * part_model 工件型号
     * */
    public boolean dataProcessing(String station_no,String task_no,String sort_number,String part_model){
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        //String sendURL = "http://127.0.0.1/clearResendRecord.do?id="+ID;
        //获取工件信息 通过任务编号，工件序号和工件型号从“托盘预分配工件实时表”获取工件数据
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByParams(task_no,sort_number,part_model);

        //获取发送URL。
        String url = palletPreAllocatePartRealtimesService.getInterfaceUrl("1115");
        //组织上报数据

        String log_station = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        Map<String, Object> map = new HashMap<>();
        map.put("task_no",null== task_no?"":task_no);
        map.put("casing_model", null==palletPreAllocatePartRealtimes.getCasing_model()?"":palletPreAllocatePartRealtimes.getCasing_model());
        map.put("station_no", null==station_no?"":station_no);
        map.put("part_no",null==palletPreAllocatePartRealtimes.getPart_no()?"":palletPreAllocatePartRealtimes.getPart_no());
        map.put("part_model",null==part_model?"":part_model);
        map.put("process_route",null==palletPreAllocatePartRealtimes.getPart_flow()?"":palletPreAllocatePartRealtimes.getPart_flow());
        map.put("graph_code_content",null==palletPreAllocatePartRealtimes.getGraph_code_content()?"":palletPreAllocatePartRealtimes.getGraph_code_content());
        map.put("plain_code_content",null==palletPreAllocatePartRealtimes.getPlain_code_content()?"":palletPreAllocatePartRealtimes.getPlain_code_content());

        Station stationByNo = palletPreAllocatePartRealtimesService.getStationByNo(station_no);
        log_station = stationByNo.getStationNoL1();
        //准备请求体
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        String requestCode = UUIDGenerator.getUUID();
        iicpRequestBody.setRequest_code(requestCode);
        iicpRequestBody.setRequest_name("中控系统接收工件流件异常信息");
        iicpRequestBody.setRequest_time(sdf.format(new Date()));
        iicpRequestBody.setRequest_data(map);
        iicpRequestBody.setRESEND_URL(url);
        iicpRequestBody.setCLEAR_URL(sendURL);
        keyFieldsMap.put("REQUEST_ID",requestCode);
        keyFieldsMap.put("MODULE","分拣码盘记录");
        keyFieldsMap.put("PART_MODEL",part_model);
        keyFieldsMap.put("STATION_NO3",station_no);
        keyFieldsMap.put("url",url);

        String toJSONString = JSON.toJSONString(iicpRequestBody, SerializerFeature.WriteMapNullValue);

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        try {
            iicpResponseBody = palletPreAllocatePartRealtimesService.sendMESReportPost(url, iicpRequestBody,"1115");
            String response_result = iicpResponseBody.getResponse_result();

            if ("0".equals(response_result)){
                log.info(logService.formatMap("向中控子系统发送【反馈工件流件异常信息】发送成功",log_station,toJSONString+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
            }else {
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,url));
                log.error(logService.formatMap("向中控子系统发送【反馈工件流件异常信息】发送失败",log_station,toJSONString+
                        ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)),keyFieldsMap));
                if("404".equals(iicpResponseBody.getResponse_result())) {
                    //发送失败将当前信息存入“发送失败报文记录表”中
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setId(ID);
                    sendFailureMessages.setSend_to_system(11);
                    sendFailureMessages.setInterface_id("1115");
                    //                            sendFailureMessages.setTrigger_interface_id("startSorting");
                    sendFailureMessages.setBusiness_key(palletPreAllocatePartRealtimes.getId());
                    sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
                    sendFailureMessages.setPending_url(url);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setLast_sent_time(new Date());
                    sendFailureMessages.setStation_no1(log_station);
                    keyFieldsMap.remove("ERROR");
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessagesService.save(sendFailureMessages);
                }
            }

        } catch (Exception e) {
            SendFailureMessages sendFailureMessages = new SendFailureMessages();
            sendFailureMessages.setId(ID);
            sendFailureMessages.setSend_to_system(11);
            sendFailureMessages.setInterface_id("1115");
            sendFailureMessages.setBusiness_key(palletPreAllocatePartRealtimes.getId());
            sendFailureMessages.setTrigger_interface_id("");
            sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
            sendFailureMessages.setPending_url(url);
            sendFailureMessages.setNeed_send(1);
            sendFailureMessages.setLast_sent_time(new Date());
            if (stationByNo != null){
                sendFailureMessages.setStation_no1(stationByNo.getStationNoL1());
            }
            keyFieldsMap.remove("ERROR");
            sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
            sendFailureMessagesService.save(sendFailureMessages);
            keyFieldsMap.put("ERROR",e.getMessage());
            log.info(logService.formatMap("向中控子系统发送【反馈工件流件异常信息】发送失败", log_station,
                    toJSONString, keyFieldsMap));
            e.printStackTrace();
        }
        return false;
    }
}
