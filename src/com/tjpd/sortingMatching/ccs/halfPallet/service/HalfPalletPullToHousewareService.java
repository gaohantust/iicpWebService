package com.tjpd.sortingMatching.ccs.halfPallet.service;

import java.util.stream.Collectors;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasicHistory.domain.PalletBasicHistory;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletHalfPostStackPart.domain.PalletHalfPostStackPart;
import com.tjpd.sortingMatching.palletHalfPostStackPart.service.PalletHalfPostStackPartService;
import com.tjpd.sortingMatching.palletHalfPreStackPart.service.PalletHalfPreStackPartService;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.domain.PalletPostStackPartHistory;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.service.PalletPostStackPartHistoryService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class HalfPalletPullToHousewareService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(HalfPalletPullToHousewareService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;
    @Autowired
    private PalletHalfBasicService palletHalfBasicService;
    @Autowired
    private PalletHalfPostStackPartService palletHalfPostStackPartService;
    @Autowired
    private PalletPostStackPartHistoryService palletPostStackPartHistoryService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletHalfPreStackPartService palletHalfPreStackPartService;

    /*
     * @param JSONObject 主方法RequestBody转换后的对象；
     *        stationNo 一级工位；
     *        keyFieldsMap 关键字
     * */
    public IicpResponseBody validate(JSONObject jsonObject, String logStationNo,
                                     LinkedHashMap<String, Object> keyFieldsMap) {
        String logMsg = "";
        String requestJsonString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(StringUtils.getDateStr("yyyy-MM-dd HH:mm:ss",0));
        iicpResponseBody.setResponse_result(0);



        JSONObject request_data = jsonObject.getJSONObject("request_data");
        JSONArray pallets = request_data.getJSONArray("pallets");
        String pallet_no = "";
        JSONObject palletsJsonObject;
        Set<String> temp = new HashSet<>();
        Set<String> stationNoL1s = new HashSet<>();
        if (pallets != null && pallets.size() > 0) {
            for (int i = 0; i < pallets.size(); i++) {
                palletsJsonObject = pallets.getJSONObject(i);
                pallet_no = palletsJsonObject.getString("pallet_no");

                if (StringUtils.isEmpty(pallet_no)) {
                    logMsg = "从中控子系统接收【接收半托拉到立库】托盘编号（pallet_no）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestJsonString
                            + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                }
                PalletHalfBasic palletHalfBasic = palletHalfBasicService.findByField("ccs_pallet_no", pallet_no);
                if (palletHalfBasic == null) {
                    logMsg = "从中控子系统接收【接收半托拉到立库】托盘编号（pallet_no）不存在";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestJsonString
                            + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                }
                if(temp.contains(pallet_no)){
                    logMsg = "从中控子系统接收【接收半托拉到立库】托盘编号（pallet_no）重复";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestJsonString
                            + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                }
                temp.add(pallet_no);
                String pallet_position_id = palletHalfBasic.getPallet_position_id();
                List<StationPalletRelation> relationList = stationPalletRelationService.findByPallePositionId(pallet_position_id, 1);
                for (StationPalletRelation stationPalletRelation : relationList) {
                    String stationId = stationPalletRelation.getStationId();
                    Station stationByNo = stationPalletRelationService.getStationByNo(stationId);
                    stationNoL1s.add(stationByNo.getStationNoL1());
                }
            }
        }
        iicpResponseBody.setStationNo1(stationNoL1s.stream().collect(Collectors.joining(",")));
        return iicpResponseBody;
    }

    public IicpResponseBody process(JSONObject jsonObject) {
        String logMsg = "从中控子系统接收【接收半托拉到立库】接收成功";
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(StringUtils.getDateStr("yyyy-MM-dd HH:mm:ss",0));
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data(logMsg);

        //(1)根据托盘编号（中控托盘编号），从“托盘半托基础信息”中获取半托的托盘信息。
        JSONObject request_data = jsonObject.getJSONObject("request_data");
        JSONArray pallets = request_data.getJSONArray("pallets");
        String pallet_no = "";
        JSONObject palletsJsonObject;
        PalletPostStackPartHistory palletPostStackPartHistory;
        logMsg = "从中控子系统接收【接收半托拉到立库】接收成功";
        if (pallets != null && pallets.size() > 0) {
            for (int i = 0; i < pallets.size(); i++) {
                LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
                keyFieldsMap.put("REQUEST_ID", iicpResponseBody.getRequest_code());
                keyFieldsMap.put("MODULE", "托盘记录");
                palletsJsonObject = pallets.getJSONObject(i);
                pallet_no = palletsJsonObject.getString("pallet_no");
                //(1)根据托盘编号（中控托盘编号），从“托盘半托基础信息”中获取半托的托盘信息。
                PalletHalfBasic palletHalfBasic = palletHalfBasicService.findByField("ccs_pallet_no", pallet_no);
                if(palletHalfBasic == null){
                    continue;
                }
                String pallet_position_id = palletHalfBasic.getPallet_position_id();
                List<StationPalletRelation> relationList = stationPalletRelationService.findByPallePositionId(pallet_position_id);
                StringBuilder station_no3= new StringBuilder();
                String logStationNo = "";
                for (StationPalletRelation stationPalletRelation : relationList) {
                    String stationId = stationPalletRelation.getStationId();
                    Station stationByNo = stationPalletRelationService.getStationByNo(stationId);
                    String stationName = stationByNo.getStationShortName();
                    station_no3.append(stationId).append(",").append(stationName).append(" ");
                    logStationNo = stationByNo.getStationNoL1();
                }
                PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
                if(palletPosition!=null){
                    String palletShortName = palletPosition.getPallet_short_name();
                    pallet_position_id += ","+palletShortName;
                }
                String ccs_pallet_no = palletHalfBasic.getCcs_pallet_no();
                //(2)处理托盘半托基础信息数据。
                //首先将第（1）步获取的数据拷贝到“托盘基础信息历史表”，其次将该托盘信息从“托盘半托基础信息”中删除。
                PalletBasicHistory palletBasicHistory = new PalletBasicHistory();
                BeanUtils.copyProperties(palletHalfBasic,palletBasicHistory);

                palletBasicHistoryService.save(palletBasicHistory);
                palletHalfBasicService.delete(palletBasicHistory.getId());

                //(3)根据第（1）的托盘基础表id，从“托盘半托预码放工件信息表”删除对应数据。
                palletHalfPreStackPartService.deleteByPalletBasicId(palletHalfBasic.getId());
                //(4)处理托盘半托已码放工件信息表数据。
                //根据第（1）步获取托盘编号，从“托盘半托已码放工件信息表”中获取半托数据，
                // 首先将数据拷贝到“托盘已码放工件信息历史表”，其次将该托盘信息从“托盘半托已码放工件信息表”中删除。
                List<PalletHalfPostStackPart> palletHalfPostStackPartList = palletHalfPostStackPartService.
                        findListByField("pallet_basic_id", palletHalfBasic.getId());
                for (PalletHalfPostStackPart palletHalfPostStackPart : palletHalfPostStackPartList) {
                    palletPostStackPartHistory = new PalletPostStackPartHistory();
                    BeanUtils.copyProperties(palletHalfPostStackPart,palletPostStackPartHistory);
                    palletPostStackPartHistoryService.save(palletPostStackPartHistory);
                    palletHalfPostStackPartService.delete(palletHalfPostStackPart.getId());
                }
                keyFieldsMap.put("STATION_NO3",station_no3.toString());
                keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_id);
                keyFieldsMap.put("PALLET_NO",palletHalfBasic.getPallet_no());
                keyFieldsMap.put("CCS_PALLET_NO",ccs_pallet_no);
                String requestLogString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
                log.info(logService.formatMap(logMsg, logStationNo,
                        requestLogString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            }
        }
        return iicpResponseBody;
    }
}