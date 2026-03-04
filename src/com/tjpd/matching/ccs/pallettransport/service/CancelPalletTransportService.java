package com.tjpd.matching.ccs.pallettransport.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.pallettransportrecording.domain.PalletTransportRecording;
import com.tjpd.matching.pallettransportrecording.service.PalletTransportRecordingService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 4.14.ATS向LES申请取消托盘转运
 * */
@Service
public class CancelPalletTransportService {

    private final static org.slf4j.Logger log = LoggerFactory.getLogger(CancelPalletTransportService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletTransportRecordingService palletTransportRecordingService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;

    public int cancelPalletTransport(String ccsPalletNo){
        //日志
        String logStationNo = "XTJK";
        PalletBasic palletBasic = palletBasicService.findByField("ccs_pallet_no",ccsPalletNo);
        if(palletBasic != null){
            StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId",palletBasic.getPallet_position_id());
            if(stationPalletRelation != null){
                String stationNo3 = stationPalletRelation.getStationId();
                if(StringUtils.isNotEmpty(stationNo3)){
                    Station station3 = palletBasicService.getStationByNo(stationNo3);
                    if(station3 != null){
                        logStationNo = station3.getStationNoL1();
                    }
                }
            }
        }
        Map<String, Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("ccs_pallet_no",ccsPalletNo);

        //（1）获取“ATS向LES申请取消托盘转运”接口的URL。
        // 根据接口id“6114”，调用“调取缓存数据通用方法”获取URL。如果没有取到接口URL，
        // 记录info日志“【ATS向LES申请取消托盘转运】未配置接口URL，不再调起取消托盘转运。”，返回-2未发送报文，结束处理。
        String url = palletBasicService.getInterfaceUrl("6114",logStationNo,true);
        if (StringUtils.isEmpty(url)) {
            String msg = "【ATS向LES申请取消托盘转运】未配置接口URL，不再调起取消托盘转运";
            log.info(logService.formatMap(msg, logStationNo, "", keyFieldsMap));
            return -2;
        }

        //（2）取得“托盘转运记录实体”。从“托盘转运记录表”中查询数据，查询条件：“托盘中控编号”为入参“中控托盘编号”。
        PalletTransportRecording palletTransportRecording = palletTransportRecordingService.findByField("ccs_pallet_no",ccsPalletNo);

        //（3）如果“托盘转运记录实体”为空，记录错误日志“【ATS向LES申请取消托盘转运】没有中控托盘编号的转运记录”，返回-2，结束处理。
        if(palletTransportRecording == null){
            String msg = "【ATS向LES申请取消托盘转运】没有中控托盘编号的转运记录";
            log.info(logService.formatMap(msg, logStationNo, "", keyFieldsMap));
            return -2;
        }

        //（4）如果“托盘转运记录实体”的“托盘转运状态”不为“1等待转运到缓存区”，记录错误日志“【ATS向LES申请取消托盘转运】托盘转运记录的状态不为[1等待转运到缓存区]，不能取消托盘转运”，返回-2，结束处理。
        if(palletTransportRecording.getStatus() != 1){
            String msg = "【ATS向LES申请取消托盘转运】托盘转运记录的状态不为[1等待转运到缓存区]，不能取消托盘转运";
            log.info(logService.formatMap(msg, logStationNo, "", keyFieldsMap));
            return -2;
        }

        //（5）根据接口文档组装JSON报文并发送给中控子系统。
        JSONObject requestDataJson = new JSONObject();
        requestDataJson.put("ccs_pallet_no",ccsPalletNo);

        Date now = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String nowStr = simpleDateFormat.format(now);
        String REQUEST_ID = UUIDGenerator.getUUID();
        EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code",palletBasicService.getParam("sys_code"));
        String factoryId = equipmentInfo.getFactory_no();
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+REQUEST_ID;

        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        iicpRequestBody.setRequest_code(REQUEST_ID);
        iicpRequestBody.setRequest_name("ATS向LES申请取消托盘转运");
        iicpRequestBody.setRequest_time(nowStr);
        iicpRequestBody.setCLEAR_URL(sendURL);
        iicpRequestBody.setRESEND_URL(url);
        iicpRequestBody.setFactoryId(factoryId);
        iicpRequestBody.setRequest_data(requestDataJson);
        String jsonString = JSON.toJSONString(iicpRequestBody);

        //（6）如果给中控子系统发送报文失败，不插入重发表，记录日志“【ATS向LES申请取消托盘转运】发送失败”,在error关键字中描述具体失败原因，返回-2，结束处理。
        //（7）如果给中控子系统发送报文返回代码（response_result）为0，记录成功日志“【ATS向LES申请取消托盘转运】已成功取消托盘转运”，返回0。否则记录失败日志“【ATS向LES申请取消托盘转运】已转运不能取消”，返回1。
        keyFieldsMap.put("REQUEST_ID", REQUEST_ID);
        try {
            Map<String, Object> sendPost = PostUtil.sendPost(url, iicpRequestBody);

            String status = StringUtils.getStringValue(sendPost.get("status"));
            String responseStr = sendPost.get("response").toString();
            keyFieldsMap.put("responseBody",responseStr);
            keyFieldsMap.put("requestStatus",status);
            if("200".equals(status)){
                JSONObject response = JSONObject.parseObject(responseStr);
                int response_result = response.getIntValue("response_result");
                if(0 == response_result){
                    String msg = "【ATS向LES申请取消托盘转运】已成功取消托盘转运";
                    keyFieldsMap.remove("responseBody");
                    keyFieldsMap.remove("requestStatus");
                    log.info(logService.formatMap(msg, logStationNo, jsonString + responseStr, keyFieldsMap));
                    return 0;
                }else{
                    String msg = "【ATS向LES申请取消托盘转运】已转运不能取消";
                    keyFieldsMap.remove("responseBody");
                    keyFieldsMap.remove("requestStatus");
                    log.error(logService.formatMap(msg, logStationNo, jsonString + responseStr, keyFieldsMap));
                    return 1;
                }
            }else{
                String msg = "【ATS向LES申请取消托盘转运】发送失败";
                keyFieldsMap.remove("responseBody");
                log.error(logService.formatMap(msg, logStationNo, jsonString + responseStr, keyFieldsMap));
                return -2;
            }

        } catch (Exception e) {
            String msg = "【ATS向LES申请取消托盘转运】处理异常";
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(msg, logStationNo, jsonString , keyFieldsMap));
            e.printStackTrace();
            return -2;
        }
    }
}
