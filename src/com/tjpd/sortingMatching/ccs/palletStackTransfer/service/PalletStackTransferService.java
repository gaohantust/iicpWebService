package com.tjpd.sortingMatching.ccs.palletStackTransfer.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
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
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PalletStackTransferService {
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletHalfBasicService palletHalfBasicService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    protected final static Logger log = LoggerFactory.getLogger(PalletStackTransferService.class);

    private LogService logService = new LogService();


    /**
     * 8.3.12.反馈托盘倒跺信号
     * @param pallet_position_no 托盘位置编号
     */
    public void palletStackTransfer(String pallet_position_no,String ccsPalletNo){
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        //String sendURL = "http://127.0.0.1/clearResendRecord.do?id="+ID;
        String log_station = "XTJK";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //②　组织报文发送报文。
        //获取发送URL。传入“1112”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送。
        String interfaceUrl = receiveTaskService.getInterfaceUrl("1112");
        //根据输入参数的托盘位置编号和第一步获取的托盘编号，组织数据发送给中控。
        //request_code	String		请求码 32位GUID
        //request_name	String	Y	请求名称
        //request_time	DateTime		请求时间戳
        //request_data	JSON Object		请求数据
        //	  pallets JSON Array		托盘列表
        //		pallet_position_no	String		托盘位置编号
        //		pallet_no	String		托盘编号，每个托盘的唯一编号
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        String uuid = UUIDGenerator.getUUID();
        sanyRequestBody.setRequest_code(uuid);
        sanyRequestBody.setRequest_name("");
        sanyRequestBody.setRequest_time(DateUtils.getDate());
        sanyRequestBody.setRESEND_URL(interfaceUrl);
        sanyRequestBody.setCLEAR_URL(sendURL);
        Map<String,Object> request_data = new LinkedHashMap<>();
        List<Map<String,Object>> pallets = new ArrayList();
        keyFieldsMap.put("REQUEST_ID",uuid);
        keyFieldsMap.put("MODULE","托盘记录");
        List<StationPalletRelation> relationList = stationPalletRelationService.findByPallePositionId(pallet_position_no);
        StringBuilder station_no3= new StringBuilder();
        for (int i = 0; i < relationList.size(); i++) {
            StationPalletRelation stationPalletRelation = relationList.get(i);
            String stationId = stationPalletRelation.getStationId();
            Station stationByNo = palletPreAllocatePartRealtimesService.getStationByNo(stationId);
            log_station = stationByNo.getStationNoL1();
            String stationName = stationByNo.getStationName();
            station_no3.append(stationId).append(", ").append(stationName).append(" ");
        }
        keyFieldsMap.put("STATION_NO3",station_no3.toString());
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
        if (palletBasic!=null){
            keyFieldsMap.put("PALLET_NO",palletBasic.getPallet_no());
            keyFieldsMap.put("CCS_PALLET_NO",ccsPalletNo);

        }

        //①　获取托盘信息。根据输入参数的托盘位置编号，
        // 从“托盘位置配置表”和“托盘基础信息表”联表查询出托盘编号。
        // 注：如果从“托盘位置配置表”和“托盘基础信息表”联表查询数据为空，则需要从“托盘位置配置表”和“托盘基础信息历史表”中联表查询出中控托盘编号。
        if (ccsPalletNo!=null){
            Map<String,Object> palletsItem = new LinkedHashMap<>();
            palletsItem.put("pallet_position_no",pallet_position_no);
//            palletsItem.put("pallet_no",pallet_no);
            palletsItem.put("pallet_no",ccsPalletNo);
            pallets.add(palletsItem);
            request_data.put("pallets",pallets);
        }else {
            List<PalletBasic> palletBasicList = palletBasicService.findListByField("pallet_position_id", pallet_position_no);
            if (palletBasicList.isEmpty()){
                List<PalletHalfBasic> palletBasicHistoryList = palletHalfBasicService.findListByField("pallet_position_id", pallet_position_no);
                palletBasicHistoryList.forEach(item->{
                    String pallet_no = item.getPallet_no();
                    Map<String,Object> palletsItem = new LinkedHashMap<>();
                    palletsItem.put("pallet_position_no",pallet_position_no);
//                    palletsItem.put("pallet_no",pallet_no);
                    palletsItem.put("pallet_no",item.getCcs_pallet_no());
                    pallets.add(palletsItem);
                    request_data.put("pallets",pallets);
                });

            }else {
                palletBasicList.forEach(item->{
                    String pallet_no = item.getPallet_no();
                    Map<String,Object> palletsItem = new LinkedHashMap<>();
                    palletsItem.put("pallet_position_no",pallet_position_no);
                    palletsItem.put("pallet_no",item.getCcs_pallet_no());
//                    palletsItem.put("pallet_no",ccsPalletNo);
                    pallets.add(palletsItem);
                    request_data.put("pallets",pallets);
                });
            }
        }

        sanyRequestBody.setRequest_data(request_data);
        IicpResponseBody iicpResponseBody = receiveTaskService.sendMESReportPost(interfaceUrl, sanyRequestBody, "1112");
        //TODO
        String s = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue) +  ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue));
        if (iicpResponseBody.getResponse_result().equals("0")) {
            String msg = "向中控子系统发送【反馈托盘倒跺信号】发送成功";
            log.info(logService.formatMap(msg, log_station,s, keyFieldsMap));
        } else {
            if("404".equals(iicpResponseBody.getResponse_result())) {
                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                sendFailureMessages.setId(ID);
                sendFailureMessages.setSend_to_system(11);
                sendFailureMessages.setInterface_id("1121");
                sendFailureMessages.setBusiness_key("");
                sendFailureMessages.setTrigger_interface_id("");
                sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                sendFailureMessages.setPending_url(interfaceUrl);
                sendFailureMessages.setNeed_send(1);
                sendFailureMessages.setLast_sent_time(new Date());
                sendFailureMessages.setStation_no1(log_station);
                keyFieldsMap.remove("ERROR");
                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                sendFailureMessagesService.save(sendFailureMessages);
                }
            String msg = "向中控子系统发送【反馈托盘倒跺信号】发送失败";
            keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody, interfaceUrl));
            log.error(logService.formatMap(msg, log_station,s, keyFieldsMap));
        }

    }
}
