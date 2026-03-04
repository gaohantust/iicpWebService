package com.tjpd.sortingMatching.ccs.sortingCompletedPart;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class SortingCompletedPartService {

    private final static Logger log = LoggerFactory.getLogger(SortingCompletedPartService.class);
    private LogService logService = new LogService();

    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;

    /*
    *反馈分拣单工件报工
    *入参： task_no 任务编号,
    *       casing_model 套料图型号,
    *       station_no 停靠位,
    *       root_station_no机器人/桁架工位号,
    *       sort_number	 工件序号
    *       part_no	工件编号 即原part_sn
    *       part_model 工件型号,
    *       part_sort_result 分拣结果,
    *       start_time 开始时间,
    *       end_time 结束时间,
    *       weight	 单个工件重量(单位kg)
    *       others	工件其他属性
    *       sorting_type 分拣方式（1 自动，2 人工）。
    *       pallet_id 托盘编号，托盘唯一编号，即pallet_no。如果不需要托盘或是虚拟托盘，则该值为空或null。
    *      part_flow 工件流向
    * */
    public boolean sortingCompletedPart(String task_no, String casing_model, String station_no,
                                        String root_station_no,int sort_number,String part_no, String part_model, String part_sort_result,
                                        String start_time, String end_time, double weight,String others, int sorting_type,int sorted_status,String sortedStateStr,
                                        String pallet_id,String part_flow){
        Station station = sortingResultPartsService.getStationByNo(station_no);
        if (StringUtils.isEmpty(start_time)){
            start_time = end_time;
        }
        String portUrl = sortingResultPartsService.getInterfaceUrl("1119");
        if (StringUtils.isNotEmpty(portUrl)){
            //准备请求体
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            IicpRequestBody sanyRequestBody = new IicpRequestBody();
            sanyRequestBody.setRequest_code(UUIDGenerator.getUUID());
            sanyRequestBody.setRequest_name("反馈分拣单工件报工");
            sanyRequestBody.setRequest_time(sdf.format(new Date()));


            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String ID = UUIDGenerator.getUUID();
            String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
            sanyRequestBody.setCLEAR_URL(sendURL);

            sanyRequestBody.setRESEND_URL(portUrl);
            Integer partSortResult = null;
            if(StringUtils.isNotEmpty(part_sort_result)){
                if("5".equals(part_sort_result)){
                    partSortResult = 1;
                }else{
                    partSortResult = 2;
                }
            }
            Integer sizeType = null;
            StandardParts standardPart = standardPartsService.findByField("part_model",part_model);
            if(standardPart != null){
                sizeType = standardPart.getSize_type_no();
            }

            Map<String,Object> map = new LinkedHashMap<>();
            map.put("task_no",task_no);
            map.put("casing_model",casing_model);
            map.put("station_no",station_no);
            String pallet_pre_stack_part_id = "";
            List<PalletPreAllocatePartRealtimes> all = palletPreAllocatePartRealtimesService.findAll("from PalletPreAllocatePartRealtimes where task_no = '" + task_no + "' and sort_number = '" + sort_number + "'");
            if (!all.isEmpty()){
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = all.get(0);
                root_station_no = palletPreAllocatePartRealtimes.getSort_station();
                pallet_pre_stack_part_id = palletPreAllocatePartRealtimes.getPallet_pre_stack_part_id();
            }
            map.put("root_station_no",root_station_no);
            map.put("sort_number",sort_number);
            map.put("part_no",part_no==null?"":part_no);
            String partModel = part_model;
            if (partModel.contains("$$")){
                partModel = part_model.split("\\$\\$")[0];
            }
            map.put("part_model",partModel);
            StandardParts standardParts = standardPartsService.findByField("part_model", partModel);
            map.put("part_length",standardParts.getPart_length());
            map.put("part_width",standardParts.getPart_width());
            map.put("size_type",sizeType);
            map.put("part_sort_result",partSortResult);
            map.put("start_time",start_time);
            map.put("end_time",end_time);
            map.put("weight",weight);
            JSONObject jsonObject = JSON.parseObject(others);
            map.put("others",jsonObject==null?"":jsonObject);
            map.put("sorting_type",sorting_type);
            String pallet_position_no = "";
            String ccs_pallet_no = "";
            String pallet_type_no = "";
            double palletized_height = 0;
            if(!StringUtils.isEmpty(pallet_id)){
                String sql = "select pp.pallet_position_no,pp.pallet_type_id,p.ccs_pallet_no from pallet_basic p " +
                        "LEFT JOIN pallet_positions pp on p.pallet_position_id = pp.id where p.id =:id";
                Map<String, Object> queryMap = new HashMap<String,Object>();
                queryMap.put("id",pallet_id);
                List<Map<String, Object>> mapList = sortingResultPartsService.findListBySql(sql, queryMap);
                if(!mapList.isEmpty()){
                    Map<String, Object> tempMap = mapList.get(0);
                    pallet_position_no = StringUtils.getStringValue(tempMap.get("pallet_position_no"));
                    pallet_type_no = StringUtils.getStringValue(tempMap.get("pallet_type_id"));
                    ccs_pallet_no = StringUtils.getStringValue(tempMap.get("ccs_pallet_no"));
                }

                if (StringUtils.isNotEmpty(pallet_pre_stack_part_id)){
                    PalletPostStackPart byID = palletPostStackPartService.findByID(pallet_pre_stack_part_id);
                    if (byID != null) {
                        palletized_height = byID.getPalletized_height();
                    }
                }

            }
            map.put("process_route",part_flow==null?"":part_flow);
            if (station.getHasRealPallets()&& station.getIsSortingType()) {
                map.put("pallet_position_no", pallet_position_no == null ? "" : pallet_position_no);
                map.put("pallet_no", ccs_pallet_no == null ? "" : ccs_pallet_no);
                map.put("pallet_type_no", pallet_type_no == null ? "" : pallet_type_no);
                map.put("palletized_height",palletized_height);
            }else {
                map.put("pallet_position_no",  "" );
                map.put("pallet_no", "");
                map.put("pallet_type_no", "");
                map.put("palletized_height",0);
            }
            sanyRequestBody.setRequest_data(map);

            IicpResponseBody iicpResponseBody = sortingResultPartsService.sendMESReportPost(portUrl, sanyRequestBody, "1119");

            Station station3 = standardPartsService.getStationByNo(root_station_no);
            Station station2 = null;
            if(station3 != null){
                station2 = standardPartsService.getStationByNo(station3.getParentId());
            }
            String stationNo3ForLog = "";
            String stationNo2ForLog = "";
            if(station3 != null){
                stationNo3ForLog = station3.getStationNo()+"，"+station3.getStationShortName();
            }
            if(station2 != null){
                stationNo2ForLog = station2.getStationNo()+"，"+station2.getStationShortName();
            }
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("REQUEST_ID",sanyRequestBody.getRequest_code());
            keyFieldsMap.put("TASK_NO",task_no);
            keyFieldsMap.put("CASING_MODEL",casing_model);
            keyFieldsMap.put("STATION_NO2",stationNo2ForLog);
            keyFieldsMap.put("STATION_NO3",stationNo3ForLog);
            keyFieldsMap.put("SORT_NUMBER",sort_number);
            keyFieldsMap.put("PART_MODEL",part_model);
            List<PartSizeType> partSizeTypeList = partSizeTypeService.findListByField("sizeTypeNo", standardPart.getSize_type_no());
            if (partSizeTypeList != null && partSizeTypeList.size() > 0) {
                for (PartSizeType partSizeType : partSizeTypeList) {
                    if (1 == partSizeType.getStatus()) {
                        keyFieldsMap.put("SIZE_TYPE_NO", partSizeType.getSizeTypeName());
                        break;
                    }
                }
            }
           if(StringUtils.isNotEmpty(sortedStateStr)){
                keyFieldsMap.put("SORTED_STATE", sortedStateStr);
            }else{
               String sortedStatusStr1 = dictionaryService.replace("sorted_state", part_sort_result);
                if (StringUtils.isNotEmpty(sortedStatusStr1)) {
                    keyFieldsMap.put("SORTED_STATE", sortedStatusStr1);
                } else {
                    keyFieldsMap.put("SORTED_STATE", part_sort_result);
                }
//                keyFieldsMap.put("SORTED_STATE", sorted_status == 5?"分拣（码盘）成功":"无法分拣（超出托盘）");
            }

            String s = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue) + ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue));

            String logStation = station.getStationNoL1();
            if (iicpResponseBody.getResponse_result().equals("0")) {
                String msg = "向中控子系统发送【反馈分拣单工件报工】发送成功";
                log.info(logService.formatMap(msg, logStation,s , keyFieldsMap));
            } else {
                String msg = "向中控子系统发送【反馈分拣单工件报工】发送失败";
                keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                log.error(logService.formatMap(msg, logStation,s, keyFieldsMap));
                if("404".equals(iicpResponseBody.getResponse_result())){
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setId(ID);
                    sendFailureMessages.setSend_to_system(11);
                    sendFailureMessages.setInterface_id("1119");
                    sendFailureMessages.setBusiness_key(task_no);
                    sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                    sendFailureMessages.setPending_url(portUrl);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setFirst_sent_time(new Date());
                    sendFailureMessages.setSent_times(0);
                    sendFailureMessages.setLast_sent_time(new Date());
                    sendFailureMessages.setStation_no1(logStation);
                    keyFieldsMap.remove("ERROR");
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessagesService.save(sendFailureMessages);
                    log.debug(logService.formatMap("向中控子系统发送【反馈分拣单工件报工】发送失败-存入异常重发表信息", logStation, JSON.toJSONString(sendFailureMessages), keyFieldsMap));
                }
            }
        }
        return true;
    }
}
