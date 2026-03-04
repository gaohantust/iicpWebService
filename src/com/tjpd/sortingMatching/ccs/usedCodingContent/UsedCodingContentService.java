package com.tjpd.sortingMatching.ccs.usedCodingContent;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class UsedCodingContentService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(UsedCodingContentService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;

    /*
     * 反馈已使用打码内容
     * @param station_no 分拣停靠位，
     *        task_no 任务编号。
     * */
    public void usedCodingContent(String station_no, String task_no) {
        //①　获取工位信息。根据停靠位，调用“调取缓存数据通用方法”接口中的getStationByNo方法，从缓存中获取一级工位信息
        Station station = stationService.getStationByNo(station_no);
        //②　判断是否最后一个分拣工位。根据第步获取的一级工位的“是否最后分拣工位”字段，如果为1，则执行第③步，否则终止逻辑。
        Station stationL1 = stationService.getStationByNo(station.getStationNoL1());
        boolean isLastStation = stationL1.getIsLastStation()==1;//0否，1是
        //③　组织报文，给中控发送已使用打码内容。
        if (isLastStation) {
            String interfaceUrl = stationService.getInterfaceUrl("1111");
            if (StringUtils.isNotEmpty(interfaceUrl)) {
                //通过任务编号从【生产任务表】和【生产任务子表】联表查询，获取已下发的工件列表中的打码内容。
                Tasks tasks = receiveTaskService.findByField("task_no", task_no);
                String casing_model = tasks.getCasing_model();

                String partType = null;
                String sql = "select station_no,task_no from debugs where data_index = 1";
                List<Map<String, Object>> debugs =  receiveTaskService.findListBySql(sql, null);
                if (!debugs.isEmpty()){
                    for (Map<String, Object> debug : debugs) {
                        String stationNo = StringUtils.getStringValue("station_no");
                        String taskNo = StringUtils.getStringValue("task_no");
                        if (stationL1.getStationNo().equals(stationNo) && task_no.equals(taskNo)){
                            List<PartSizeSucker> partSizeSuckers = partSizeSuckerService.findListByField("station_no", stationNo);
                            if (partSizeSuckers != null && partSizeSuckers.size()>0){
                                partType += "(";
                                for (PartSizeSucker partSizeSucker : partSizeSuckers) {
                                    int size_type_no = partSizeSucker.getSize_type_no();
                                    partType+= size_type_no+",";
                                }
                                partType = partType.substring(0,partType.length()-1);
                                partType += ")";
                            }
                            break;
                        }
                    }
                }

                List<Map<String, Object>> useCodeContent = receiveTaskService.findUseCodeContent(task_no,partType);

                SimpleDateFormat sdf = new SimpleDateFormat();
                IicpRequestBody sanyRequestBody = new IicpRequestBody();
                String request_code = UUIDGenerator.getUUID();
                sanyRequestBody.setRequest_code(request_code);
                sanyRequestBody.setRequest_name("向中控反馈已使用打码内容");
                sanyRequestBody.setRequest_time(sdf.format(new Date()));
                Map<String, Object> dataMap = new HashMap<>();
                dataMap.put("task_no", task_no);
                dataMap.put("casing_model", casing_model);
                dataMap.put("code_contents", useCodeContent);
                sanyRequestBody.setRequest_data(dataMap);

                String log_station = station.getStationNoL1();
                sanyRequestBody.setStationNo1(log_station);

                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getJQRDMKeyFieldsMap();
                keyFieldsMap.put("REQUEST_ID",request_code);
                keyFieldsMap.put("MODULE","打码");
                keyFieldsMap.put("TASK_NO",task_no);
                keyFieldsMap.put("CASING_MODEL",casing_model);
                String toJSONString = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
                try {
                    IicpResponseBody responseBody = stationService.sendMESReportPost(interfaceUrl,sanyRequestBody,"1111");
                    if (responseBody.getResponse_result().equals("0")) {
                        log.info(logService.formatMap("向中控子系统发送【反馈已使用打码内容】发送成功", log_station,
                                toJSONString, keyFieldsMap));
                    }else {
                        keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(responseBody,interfaceUrl));
                        log.error(logService.formatMap("向中控子系统发送【反馈已使用打码内容】发送失败", log_station,
                                toJSONString+("404".equals(responseBody.getResponse_result())?(String)responseBody.getResponse_data():JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                        if("404".equals(responseBody.getResponse_result())){
                            SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            sendFailureMessages.setId(UUIDGenerator.getUUID());
                            sendFailureMessages.setSend_to_system(11);
                            sendFailureMessages.setInterface_id("1111");
                            sendFailureMessages.setBusiness_key(task_no);
                            sendFailureMessages.setTrigger_interface_id("");
                            sendFailureMessages.setPending_content(toJSONString);
                            sendFailureMessages.setPending_url(interfaceUrl);
                            sendFailureMessages.setNeed_send(1);
                            sendFailureMessages.setFirst_sent_time(new Date());
                            sendFailureMessages.setLast_sent_time(new Date());
                            sendFailureMessages.setSent_times(0);
                            sendFailureMessages.setStation_no1(log_station);
                            keyFieldsMap.remove("ERROR");
                            sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                            sendFailureMessagesService.save(sendFailureMessages);
                        }
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
                    log.error(logService.formatMap("向中控子系统发送【反馈已使用打码内容】出现问题", log_station,
                            toJSONString, keyFieldsMap));
                }
            }
        }
    }
}
