package com.tjpd.sortingMatching.ccs.limitedTravel.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

/*
*发送行程受限异常信号处理类
*/
@Service
public class LimitedTravelService {

    protected final static Logger log = LoggerFactory.getLogger(LimitedTravelService.class);
    private LogService logService = new LogService();
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private PalletPositionService palletPositionService;

    /*
    * 反馈行程受限异常信号
    * @param task_no 任务编号，
    * casing_model 套料图型号，
    * station_no 三级工位号，
    * part_model 工件型号,
    * pallet_position_no 托盘位置编号，
    * message 受限原因
    * */
    public void limitedTravel(String task_no, String casing_model, String station_no,
                              String part_model, String pallet_position_no, String message,String url,Integer sort_number,String steel_no) {
        String request_code = UUID.randomUUID().toString();
        Station stationByNo = casingService.getStationByNo(station_no);
        boolean isVirtualSteel = stationByNo.getIsVirtualSteel();

        String log_station = stationByNo.getStationNoL1();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("REQUEST_ID",request_code);
        keyFieldsMap.put("TASK_NO",task_no);
        keyFieldsMap.put("STATION_NO3",station_no);
        keyFieldsMap.put("CASING_MODEL",casing_model);
        keyFieldsMap.put("SORT_NUMBER",sort_number);
        keyFieldsMap.put("PART_MODEL",part_model);

        StandardParts standardPartsServiceByField = standardPartsService.findByField("part_model", part_model);
        if (standardPartsServiceByField!=null){
            int size_type_no = standardPartsServiceByField.getSize_type_no();
            List<PartSizeType> partSizeTypeList = partSizeTypeService.findListByField("sizeTypeNo", size_type_no);
            if (partSizeTypeList != null && partSizeTypeList.size() > 0) {
                for (PartSizeType partSizeType : partSizeTypeList) {
                    if (1 == partSizeType.getStatus()) {
                        keyFieldsMap.put("SIZE_TYPE_NO", partSizeType.getSizeTypeName());
                        break;
                    }
                }
            }
        }
        PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no);
        keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no+ (palletPosition == null ? "" : (", " + palletPosition.getPallet_short_name())));
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
        if (palletBasic!=null){
            String ccs_pallet_no = palletBasic.getCcs_pallet_no();
            String pallet_no = palletBasic.getPallet_no();
            keyFieldsMap.put("PALLET_NO",pallet_no);
            keyFieldsMap.put("CCS_PALLET_NO",ccs_pallet_no);
        }

        //组织上报数据
        Map<String, Object> map = new HashMap<>();
        map.put("task_no", task_no);
        if (isVirtualSteel) {
            map.put("sort_batch_no", steel_no);
        }else {
            map.put("sort_batch_no", "");
        }
        map.put("casing_model", casing_model);
        map.put("station_no", station_no);
        String partModel = part_model;
        if (partModel.contains("$$")){
            partModel = part_model.split("\\$\\$")[0];
        }
        map.put("part_model", partModel);
        map.put("pallet_position_no",pallet_position_no);

        map.put("message",message);

        //准备请求体
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpRequestBody sanyRequestBody = new IicpRequestBody();

        sanyRequestBody.setRequest_code(request_code);
        sanyRequestBody.setRequest_name("中控系统接收行程受限异常信号");
        sanyRequestBody.setRequest_time(sdf.format(new Date()));
        sanyRequestBody.setRequest_data(map);
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        sanyRequestBody.setCLEAR_URL(sendURL);
        sanyRequestBody.setRESEND_URL(url);

        String toJsonString = JSON.toJSONString(sanyRequestBody);
        try {
            IicpResponseBody iicpResponseBody = palletBasicService.sendMESReportPost(url, sanyRequestBody,"1113");
            if(iicpResponseBody.getResponse_result().equals("0")){
                log.info(logService.formatMap("向中控子系统发送【反馈行程受限异常信号】发送成功", log_station, toJsonString+JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            }else {
                keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody,url));
                String msg = "向中控子系统发送【反馈行程受限异常信号】发送失败";
                log.error(logService.formatMap(msg, log_station,toJsonString + ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)) , keyFieldsMap));
                if("404".equals(iicpResponseBody.getResponse_result())) {
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setId(ID);
                    sendFailureMessages.setInterface_id("1113");
                    sendFailureMessages.setBusiness_key(request_code);
                    sendFailureMessages.setPending_url(url);
                    sendFailureMessages.setPending_content(toJsonString);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setSend_to_system(11);
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessages.setStation_no1(log_station);
                    sendFailureMessages.setLast_sent_time(new Date());
                    sendFailureMessagesService.save(sendFailureMessages);
                }
            }
        } catch (Exception e) {
            String msg = "向中控子系统发送【反馈行程受限异常信号】出现问题";
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(msg, log_station,toJsonString , keyFieldsMap));
        }
    }
}
