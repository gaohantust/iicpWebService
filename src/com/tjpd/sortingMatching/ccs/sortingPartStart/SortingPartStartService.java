package com.tjpd.sortingMatching.ccs.sortingPartStart;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.usedCodingContent.UsedCodingContentService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.converter.json.GsonBuilderUtils;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class SortingPartStartService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(UsedCodingContentService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private StationService stationService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private CasingPartService casingPartService;

    /**
     * 反馈工件开始分拣信号
     * @param task_no               任务编号
     * @param casing_model          套料图型号
     * @param station_no            停靠位
     * @param root_station_no       机器人/桁架工位号
     * @param sort_number           工件序号
     * @param pallet_no             托盘编号
     * @param pallet_position_no    托盘位置编号
     * @return
     */
    public boolean sortingPartStart(String task_no,String casing_model,String station_no,String root_station_no,
                                    String sort_number,String pallet_no,String pallet_position_no){
        IicpResponseBody iicpResponseBody = new IicpResponseBody();

        //(1)获取发送URL。传入“1129”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送，返回false，结束处理。
        String portUrl = receiveTaskService.getInterfaceUrl("1129");
        if (StringUtils.isEmpty(portUrl)){
            return false;
        }

        Map<String, Object> keyFieldsMap = new HashMap<>();

        Station station = stationService.getStationByNo(station_no);
        String logStationNo = station.getStationNoL1();

        // (2)组织的报文内容。
        //①　获取“托盘预分配工件实时表实体”。根据入参的任务编号和工件序号从“托盘预分配工件实时表”获取数据；
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByTaskNoAndSortNumber(task_no, StringUtils.getIntegerValue(sort_number));
        String part_no = palletPreAllocatePartRealtimes.getPart_no();
        String part_model = palletPreAllocatePartRealtimes.getPart_model();

        CasingPart casingPart = casingPartService.findByField("part_model", part_model);
        String external_part_model = casingPart.getExternal_part_model();

        Integer size_type_no = palletPreAllocatePartRealtimes.getSize_type_no();
        String part_flow = palletPreAllocatePartRealtimes.getPart_flow();

        StandardParts standardParts = standardPartsService.findByID(part_model);
        double part_weight = standardParts.getPart_weight();
        String others = standardParts.getOthers();
        JSONObject jsonObject = JSON.parseObject(others);


        //②　获取“托盘基础信息表实体”。根据入参的托盘编号和托盘位置编号从“托盘基础信息表”获取数据。
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
        String pallet_type_id = palletBasic.getPallet_type_id();

        //③　根据入参的相关参数、“托盘预分配工件实时表实体”和“托盘基础信息表实体”根据接口组织报文内容。注：开始时间为当前系统时间。
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        iicpRequestBody.setRequest_code(UUIDGenerator.getUUID());
        iicpRequestBody.setRequest_name("反馈工件开始分拣信号");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String format = sdf.format(new Date());
        iicpRequestBody.setRequest_time(format);

        JSONObject request_data = new JSONObject();
        request_data.put("task_no",task_no);
        request_data.put("casing_model",casing_model);
        request_data.put("station_no",station_no);
        request_data.put("root_station_no",root_station_no);
        request_data.put("sort_number",StringUtils.getIntegerValue(sort_number));
        request_data.put("part_no",part_no);
        request_data.put("part_model",external_part_model);
        request_data.put("size_type",size_type_no);
        request_data.put("start_time",format);
        request_data.put("weight",part_weight);
        request_data.put("others",jsonObject);
        request_data.put("sorting_type",1);
        request_data.put("process_route",part_flow);
        request_data.put("pallet_position_no",pallet_position_no);
        request_data.put("pallet_no",pallet_no);
        request_data.put("pallet_type_no",pallet_type_id);
        iicpRequestBody.setRequest_data(request_data);

        keyFieldsMap.put("task_no",task_no);
        keyFieldsMap.put("casing_model",casing_model);
        keyFieldsMap.put("STATION_NO2",station_no);
        keyFieldsMap.put("STATION_NO3",root_station_no);
        keyFieldsMap.put("sort_number",sort_number);
        keyFieldsMap.put("part_model",part_model);

        try {
            //(3)根据上面获取的发送url和报文内容，上报中控。
            iicpResponseBody = receiveTaskService.sendMESReportPost(portUrl, iicpRequestBody,"1129");
            String response_result = iicpResponseBody.getResponse_result();

            if ("0".equals(response_result)){
                log.info(logService.formatMap("向中控子系统发送【反馈工件开始分拣信号】发送成功",logStationNo, JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
            }else {
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                log.error(logService.formatMap("向中控子系统发送【反馈工件开始分拣信号】发送失败",logStationNo,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+
                        ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody,
                                SerializerFeature.WriteMapNullValue)),keyFieldsMap));
                if("404".equals(iicpResponseBody.getResponse_result())) {
                    //发送失败将当前信息存入“发送失败报文记录表”中
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setSend_to_system(11);
                    sendFailureMessages.setInterface_id("1129");
                    sendFailureMessages.setBusiness_key(task_no);
                    sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
                    sendFailureMessages.setPending_url(portUrl);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setLast_sent_time(new Date());
                    sendFailureMessages.setStation_no1(logStationNo);
                    keyFieldsMap.remove("ERROR");
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessagesService.save(sendFailureMessages);
                }
            }

        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getMessage());
            SendFailureMessages sendFailureMessages = new SendFailureMessages();
            sendFailureMessages.setSend_to_system(11);
            sendFailureMessages.setInterface_id("1129");
            sendFailureMessages.setBusiness_key(task_no);
            sendFailureMessages.setPending_content(JSON.toJSONString(iicpRequestBody));
            sendFailureMessages.setPending_url(portUrl);
            sendFailureMessages.setNeed_send(1);
            sendFailureMessages.setLast_sent_time(new Date());
            sendFailureMessages.setStation_no1(logStationNo);
            keyFieldsMap.remove("ERROR");
            sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
            sendFailureMessagesService.save(sendFailureMessages);
            log.error(logService.formatMap("向中控子系统发送【反馈工件开始分拣信号】发送失败",logStationNo,JSON.toJSONString(iicpRequestBody,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(iicpResponseBody),keyFieldsMap));
        }

        return true;
    }

}
