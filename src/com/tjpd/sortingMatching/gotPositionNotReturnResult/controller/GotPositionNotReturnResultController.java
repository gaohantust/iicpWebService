package com.tjpd.sortingMatching.gotPositionNotReturnResult.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.codeResult.CodeResultService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author zhangyong
 * @date 2023/8/14 16:00
 */
@Controller
@RequestMapping("/gotPositionNotReturnResultController")
public class GotPositionNotReturnResultController extends BaseController<GotPositionNotReturnResult> {
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private DetectionResultService detectionResultService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private CodeResultService codeResultService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private StationService stationService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    @Override
    public BaseService<GotPositionNotReturnResult> getService() {
        return gotPositionNotReturnResultService;
    }

    protected final static Logger log = LoggerFactory.getLogger(GotPositionNotReturnResultController.class);

    private LogService logService = new LogService();

    @RequestMapping("/setUpResult.do")
    @ResponseBody
    public void setUpResult(@RequestBody JSONObject jsonObject) {
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        try {

            String logStationNo = "XTJK";
            String pallet_no = jsonObject.getString("pallet_no");
            String pallet_position_no = jsonObject.getString("pallet_position_no");
            Integer type = jsonObject.getInteger("type");//1将该托盘的已码放数量设置为预码放数量  2将该托盘的预码放数量设置为已码放数量
            String typeMes = "";
            keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no);
            keyFieldsMap.put("PALLET_NO", pallet_no);
            if (type == 1) {
                typeMes = "设置已码放为预码放";
            } else {
                typeMes = "设置预码放为已码放";
            }
            StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_no);
            if (stationPalletRelation != null) {
                String stationNo3 = stationPalletRelation.getStationId();
                Station stationByNo = stationService.getStationByNo(stationNo3);
                if (stationByNo != null) {
                    logStationNo = stationByNo.getStationNoL1();
                }
            }
            log.info(logService.formatMap("人工点击【确认码盘结果】按钮，" + typeMes, logStationNo, null, keyFieldsMap));
            //a.	更新【托盘基础信息表】。根据托盘编号更新【托盘基础信息表】
            palletBasicService.updatePtyByPalletNo(pallet_no, type);
            //b.	更新【托盘已码放工件信息表】。根据托盘编号更新【托盘已码放工件信息表】
            palletPostStackPartService.updateByPallteNoAndPalletPositionNo(pallet_no, type);
            //c.	调用更换托盘逻辑。根据托盘编号和位置编号调用页面点击【更换托盘】逻辑。
            changePalletService.changePallet(pallet_position_no, 1,null);
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.debug(logService.formatMap(e.getMessage(), "XTJK", StringUtils.getStringValue(jsonObject), keyFieldsMap));
        }
    }

    @RequestMapping("/palletConfirm.do")
    @ResponseBody
    public String palletConfirm(@RequestBody Map params) {
        String type = StringUtils.getStringValue(params.get("type"));//码放成功和码放失败标志
        List<String> idList = (List<String>) params.get("ids");
        String name = StringUtils.getStringValue(params.get("name")).equals("dm") ? "打码" : "码盘";
        if (idList != null && idList.size() > 0) {
            int sortedStatus = 5;
            if ("2".equals(type)) {//码放失败
                sortedStatus = 4;
            }
            String logMsg = "人工点击" + (sortedStatus == 5 ? "【" + name + "成功】按钮" : "【" + name + "失败】按钮"); //人工点击【码盘成功】按钮
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
            if ("打码".equals(name)) {
                for (String s : idList) {
                    GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(s);
                    if (gotPositionNotReturnResult != null) {
                        String stationNo1 = gotPositionNotReturnResult.getStation_no1();
                        String station_no3 = gotPositionNotReturnResult.getStation_no3();
                        String station_no2 = gotPositionNotReturnResult.getStation_no2();
                        String pallet_position_no = gotPositionNotReturnResult.getPallet_position_no();
                        String pallet_no = gotPositionNotReturnResult.getPallet_no();
                        // gotPositionNotReturnResultService.delete(s);
                        //①　MODULE（模块）：分拣码盘记录（仅“信息”级别显示模块，始终显示）
                        //②　MODULE（模块）：托盘记录（仅“信息”级别显示模块，仅保存成功显示）
                        //③　STATION_NO2（二级工位）：工位编号, 工位简称
                        //④　STATION_NO3（三级工位）：工位编号, 工位简称
                        //⑤　TASK_NO（任务编号）：与任务表该字段一致【钢板对应的任务号】
                        //⑥　CASING_MODEL（套料图型号）：与任务表该字段一致
                        //⑦　SORT_NUMBER（工件序号）：1
                        //⑧　PART_MODEL（工件型号）：A
                        //⑨　SIZE_TYPE_NO（工件尺寸类型）：小件
                        //⑩　SORTED_STATE（分拣状态）：分拣成功
                        //⑪　PALLET_POSITION_NO（托盘位置编号）：托盘位置编号, 托盘位置简称
                        //PALLET_NO（托盘编号）：托盘编号
                        keyFieldsMap.put("MODULE", "打码");
                        Station stationByNo2 = standardPartsService.getStationByNo(station_no2);

                        keyFieldsMap.put("STATION_NO2", station_no2 + ", " + stationByNo2.getStationShortName());
                        Station stationByNo3 = standardPartsService.getStationByNo(station_no2);
                        keyFieldsMap.put("STATION_NO3", station_no3 + ", " + stationByNo3.getStationShortName());
                        if (StringUtils.isEmpty(gotPositionNotReturnResult.getTask_no())) {
                            PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("pallet_pre_stack_part_id", gotPositionNotReturnResult.getPallet_pre_stack_part_id());
                            if (preAllocatePartRealtimes != null){
                                keyFieldsMap.put("TASK_NO", preAllocatePartRealtimes.getTask_no());
                                keyFieldsMap.put("CASING_MODEL", preAllocatePartRealtimes.getCasing_model());
                                keyFieldsMap.put("SORT_NUMBER", preAllocatePartRealtimes.getSort_number());
                            }
                            } else {
                                keyFieldsMap.put("TASK_NO", gotPositionNotReturnResult.getTask_no());
                                keyFieldsMap.put("CASING_MODEL", gotPositionNotReturnResult.getCasing_model());
                                keyFieldsMap.put("SORT_NUMBER", gotPositionNotReturnResult.getSort_number());
                            }

                        keyFieldsMap.put("PART_MODEL", gotPositionNotReturnResult.getPart_model());
                        StandardParts standardParts = standardPartsService.findByField("part_model", gotPositionNotReturnResult.getPart_model());
                        int sizeTypeNo = standardParts.getSize_type_no();
                        List<Map<String, Object>> sizeTypeNames = partSizeTypeService.findByPartSizeTypeNos(sizeTypeNo + "");
                        StringBuilder sb = new StringBuilder();
                        for (Map<String, Object> sizeTypeName : sizeTypeNames) {
                            sb.append(StringUtils.getStringValue(sizeTypeName.get("size_type_name"))).append(",");
                        }
                        keyFieldsMap.put("SIZE_TYPE_NO", sb.toString());
                        //keyFieldsMap.put("CODING_RESULT",sorted_status==1?"打码成功":"打码失败");
                        PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no);
                        keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no + (palletPosition == null ? "" : (", " + palletPosition.getPallet_short_name())));
                        keyFieldsMap.put("PALLET_NO", pallet_no);

                        log.info(logService.formatMap(logMsg, stationNo1, null, keyFieldsMap));

                        JSONObject jsonObject = new JSONObject();
                        jsonObject.put("part_model", gotPositionNotReturnResult.getPart_model());
                        //工位编号，三级工位
                        jsonObject.put("station", gotPositionNotReturnResult.getStation_no3());
                        //打码结果，0打码失败，1打码成功，2异常报警
                        jsonObject.put("coding_result", "1".equals(type) ? 1 : 0);
                        //打码时间
                        jsonObject.put("coding_time", StringUtils.getDateTimeString());
                        //打码内容
                        jsonObject.put("qr_code", "");
                        //工件序号
                        jsonObject.put("sort_no", gotPositionNotReturnResult.getSort_number());
                        //工位编号,停靠位
                        jsonObject.put("steel_station", gotPositionNotReturnResult.getStation_no2());
                        //钢板编号，即任务编号task_no
                        jsonObject.put("steel_no", gotPositionNotReturnResult.getId().split("_")[0]);
                        //套料图型号
                        jsonObject.put("model", gotPositionNotReturnResult.getCasing_model());
                        //工件SN号
                        jsonObject.put("part_no", "");
                        codeResultService.saveCodeResult(jsonObject, "manual_saveCodeResult.json",new AtomicReference<>(),new AtomicReference<>());
                    }
                }
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                String nowStr = sdf.format(System.currentTimeMillis());
                for (String s : idList) {
                    GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(s);
                    if (gotPositionNotReturnResult != null) {
                        String station_no1 = gotPositionNotReturnResult.getStation_no1();
                        String station_no2 = gotPositionNotReturnResult.getStation_no2();
                        Station stationByNo = stationService.getStationByNo(station_no2);
                        if (stationByNo.getSortingStrategy() == 13){
                            //如果是13，页面有多个结果需要确认，随意点一个，替换成redis中真实的got表数据
                            String redisId = gotPositionNotReturnResult.getRedis_id();
                            String taskNoAndSortNo = StringUtils.getStringValue( redisService.get(redisId));
                            if (taskNoAndSortNo == null){
                                continue;
                            }
                            String[] taskNoAndSortNoArray = taskNoAndSortNo.split(",");
                            String taskNo = taskNoAndSortNoArray[0];
                            String sortNo = taskNoAndSortNoArray[1];
                            gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(taskNo + "_" + sortNo);
                        }
                        String station_no3 = gotPositionNotReturnResult.getStation_no3();
                        String pallet_position_no = gotPositionNotReturnResult.getPallet_position_no();
                        String pallet_no = gotPositionNotReturnResult.getPallet_no();
                        //①　MODULE（模块）：分拣码盘记录（仅“信息”级别显示模块，始终显示）
                        //②　MODULE（模块）：托盘记录（仅“信息”级别显示模块，仅保存成功显示）
                        //③　STATION_NO2（二级工位）：工位编号, 工位简称
                        //④　STATION_NO3（三级工位）：工位编号, 工位简称
                        //⑤　TASK_NO（任务编号）：与任务表该字段一致【钢板对应的任务号】
                        //⑥　CASING_MODEL（套料图型号）：与任务表该字段一致
                        //⑦　SORT_NUMBER（工件序号）：1
                        //⑧　PART_MODEL（工件型号）：A
                        //⑨　SIZE_TYPE_NO（工件尺寸类型）：小件
                        //⑩　SORTED_STATE（分拣状态）：分拣成功
                        //⑪　PALLET_POSITION_NO（托盘位置编号）：托盘位置编号, 托盘位置简称
                        //PALLET_NO（托盘编号）：托盘编号
                        keyFieldsMap.put("MODULE", new String[]{"分拣码盘记录", "托盘记录"});
                        Station stationByNo1 = standardPartsService.getStationByNo(station_no1);
                        boolean isSortingType = stationByNo1.getIsSortingType();//是否（自动）分拣工位
                        boolean isStackType = stationByNo1.getIsStackType();//是否（自动）码盘工位
                        Station stationByNo2 = standardPartsService.getStationByNo(station_no2);
                        keyFieldsMap.put("STATION_NO2", station_no2 + ", " + stationByNo2.getStationShortName());
                        Station stationByNo3 = standardPartsService.getStationByNo(station_no3);
                        keyFieldsMap.put("STATION_NO3", station_no3 + ", " + stationByNo3.getStationShortName());
                        if (isSortingType || stationByNo1.getStationType() == Global.stationType_1102 || stationByNo1.getStationType() == Global.stationType_1203
                                || stationByNo1.getStationType() == Global.stationType_1401 || stationByNo1.getStationType() == Global.stationType_1502){
                            keyFieldsMap.put("TASK_NO", gotPositionNotReturnResult.getTask_no());
                            keyFieldsMap.put("CASING_MODEL", gotPositionNotReturnResult.getCasing_model());
                            keyFieldsMap.put("SORT_NUMBER", gotPositionNotReturnResult.getSort_number());
                        }
                        if (isStackType && stationByNo1.getStationType() != Global.stationType_1401 && stationByNo1.getStationType() != Global.stationType_1502){
                            VirtualPallets virtualPallets = virtualPalletsService.findByID(gotPositionNotReturnResult.getTask_no());
                            VirtualPalletParts virtualPalletParts = virtualPalletPartsService
                                    .getByVirtualPalletIdAndNewSortNumber(virtualPallets.getId(),gotPositionNotReturnResult.getSort_number());
                            keyFieldsMap.put("TASK_NO", virtualPallets.getTask_no());
                            keyFieldsMap.put("CASING_MODEL", virtualPallets.getCasing_model());
                            keyFieldsMap.put("SORT_NUMBER", virtualPalletParts.getSort_number());
                            keyFieldsMap.put("VIRTUAL_STEEL_NO",gotPositionNotReturnResult.getTask_no());
                            keyFieldsMap.put("VIRTUAL_STEEL_PALLET_NO",gotPositionNotReturnResult.getSort_number());
                        }

                        keyFieldsMap.put("PART_MODEL", gotPositionNotReturnResult.getPart_model());
                        StandardParts standardParts = standardPartsService.findByField("part_model", gotPositionNotReturnResult.getPart_model());
                        int sizeTypeNo = standardParts.getSize_type_no();
                        List<Map<String, Object>> sizeTypeNames = partSizeTypeService.findByPartSizeTypeNos(sizeTypeNo + "");
                        StringBuilder sb = new StringBuilder();
                        for (Map<String, Object> sizeTypeName : sizeTypeNames) {
                            sb.append(StringUtils.getStringValue(sizeTypeName.get("size_type_name"))).append(",");
                        }
                        keyFieldsMap.put("SIZE_TYPE_NO", sb.toString());
                        keyFieldsMap.put("SORTED_STATE", sortedStatus == 5 ? "分拣（码盘）成功" : "无法分拣（超出托盘）");
                        PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no);
                        keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no + (palletPosition == null ? "" : (", " + palletPosition.getPallet_short_name())));
                        keyFieldsMap.put("PALLET_NO", pallet_no);
                        //  log.info(logService.formatMap(logMsg+",开始执行", stationNo1, null, keyFieldsMap));
                        JSONObject jsonObject = new JSONObject();
                        jsonObject.put("id", gotPositionNotReturnResult.getId());
                        jsonObject.put("detection_time", nowStr);
                        jsonObject.put("station", station_no3);
                        jsonObject.put("steel_station", station_no2);
                        jsonObject.put("steel_no", gotPositionNotReturnResult.getTask_no());
                        jsonObject.put("model", gotPositionNotReturnResult.getCasing_model());
                        jsonObject.put("sort_no", gotPositionNotReturnResult.getSort_number());
                        /**
                         * bug:12300 南通象屿 页面确认码盘结果不删除redis缓存数据问题
                         */
                        if (stationByNo.getSortingStrategy() == 13){
                            String redisId = gotPositionNotReturnResult.getRedis_id();
                            String taskNoAndSortNo = StringUtils.getStringValue( redisService.get(redisId));
                            if (taskNoAndSortNo != null){
                                String[] parts = redisId.split(":");
                                String lastSecondValue = parts[parts.length - 2];
                                String lastValue = parts[parts.length - 1];
                                jsonObject.put("steel_no", lastSecondValue);
                                jsonObject.put("sort_no", lastValue);
                            }else{
                                continue;
                            }
                        }
                        jsonObject.put("part_model", gotPositionNotReturnResult.getPart_model());
                        jsonObject.put("sorted_status", sortedStatus);
                        jsonObject.put("pallet", pallet_position_no);
                        jsonObject.put("pallet_area_no", gotPositionNotReturnResult.getPallet_pre_stack_part_id());
                        jsonObject.put("pallet_id", pallet_no); //中控托盘编号E
                        //根据组织报文，调用“DetectionResultService”中的“process”方法
                        String palletDetailStr = "";
                        String palletPartStr = "";
                        String graph_code_content = "";
                        PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("request_id", gotPositionNotReturnResult.getId());
                        if(preAllocatePartRealtimes!=null){
                            graph_code_content = preAllocatePartRealtimes.getGraph_code_content();
                        }
                        jsonObject.put("qr_code", graph_code_content);
                        keyFieldsMap.put("GRAPH_CODE_CONTENT", graph_code_content);
                        // Map processData = detectionResultService.process(jsonObject, new AtomicReference<String>(station_no1), keyFieldsMap, "");
                        Map processData = detectionResultService.save(jsonObject,"" ,1,new AtomicReference<>(),new LinkedHashMap<>());
                        palletDetailStr = StringUtils.getStringValue(processData.get("palletDetailStr"));
                        palletPartStr = StringUtils.getStringValue(processData.get("palletPartStr"));
                        if(StringUtils.isEmpty(palletDetailStr)) {
                            palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_no, keyFieldsMap,"");
                        }
                        if(StringUtils.isEmpty(palletPartStr)) {
                            palletPartStr = palletPositionService.getPalletPart(pallet_position_no, gotPositionNotReturnResult.getPart_position_no() + "", gotPositionNotReturnResult.getId(),0);
                        }
                        keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
                        if(StringUtils.isNotEmpty(pallet_position_no)){
                            keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                        }

                        if(stationByNo3.getSortingStrategy() == 12){
//                            String key = "iicpWeb:" + stationByNo3.getParentId() + ":jointGrab:" + stationByNo3.getStationNo()+":"+gotPositionNotReturnResult.getTask_no()+":"+gotPositionNotReturnResult.getSort_number();
                            String grabPutTypes = stationByNo3.getGrabPutTypes();
                            if(grabPutTypes.contains(","))grabPutTypes=grabPutTypes.substring(1,grabPutTypes.length()-1);
                            String key = "iicpWeb:" + stationByNo3.getParentId() +":jointGrab:"+grabPutTypes+ ":" + stationByNo3.getStationNo()+":"+gotPositionNotReturnResult.getTask_no()+":"+gotPositionNotReturnResult.getSort_number();
                            MultiGrabPart multiGrabPart = null;
                            try {
                                ObjectMapper mapper = new ObjectMapper();
                                Object redisObject = redisService.get(key);
                                if (redisObject != null){
                                    Map<String, Object> redisMap = mapper.readValue(StringUtils.getStringValue(redisService.get(key)), Map.class);
                                    if (redisMap != null) {
                                        multiGrabPart = JSON.parseObject(JSON.toJSONString(redisMap),MultiGrabPart.class);
                                    }
                                }
                            } catch (IOException e) {
                                log.debug(logService.formatMap("获取联抓工件信息异常", station_no1, null, keyFieldsMap));
                            }
                            if(multiGrabPart != null){
                                String kvalue = "工件放置点1坐标["+multiGrabPart.getPalletPutX()+","+multiGrabPart.getPalletPutY()+"]";
                                String oldStr = palletPartStr;
                                palletPartStr = StringUtils.replaceBetween(oldStr,oldStr.indexOf("工件放置点1坐标["),oldStr.indexOf(", 工件放置点2坐标["),kvalue);
//                            palletPartStr = palletPositionService.getPalletPartForMultiGrabPart(null, null, multiGrabPart,id, 0);
                            }else{
                                log.debug(logService.formatMap("未获取到联抓工件信息", station_no1, null, keyFieldsMap));
                            }
                        }
                        keyFieldsMap.put("PALLET_PART", palletPartStr);
                        log.info(logService.formatMap(logMsg, station_no1, null, keyFieldsMap));
                    }
                }
            }


        }
        return "";
    }
}
