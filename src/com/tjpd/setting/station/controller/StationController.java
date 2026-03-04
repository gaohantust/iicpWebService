package com.tjpd.setting.station.controller;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.matching.ccs.pallet.RequestTakeAwayPalletService;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.structureparts.service.StructurePartsService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.matching.vision.pallet.MatchingResultService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.ccs.tasks.service.TrayTasksService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;


@Controller
@RequestMapping("/stations")
public class StationController extends BaseController<Station> {
    private final static org.slf4j.Logger logger = LoggerFactory.getLogger(StationController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private StationService stationsService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StartSortTaskService startSortTaskService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;

    @Autowired
    private TrayTasksService trayTasksService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private RequestTakeAwayPalletService requestTakeAwayPalletService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private MatchingResultService matchingResultService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private StandardPartsService    standardPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private DetectionResultService detectionResultService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;
    @Autowired
    private StructurePartsService structurePartsService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Override
    public BaseService<Station> getService() {
        return stationsService;
    }
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationRunStatusService stationRunStatusService;

    /**
     * 工位管理界面获取数据字典数据
     *
     * @return
     */
    @RequestMapping("/getDicData.do")
    @ResponseBody
    public String getDicData() {
        return stationsService.getDicData();
    }

    /**
     * 根据二级工位获取套料图型号
     *
     * @return  套料图型号
     */
    @RequestMapping("/getCasingModel.do")
    @ResponseBody
    public String getCasingModel(@RequestBody String station_no) {
        Map<String, String> map = new HashMap<>();
        List<Tasks> tasksList = receiveTaskService.findListByField("station_no", station_no);
        for (Tasks tasks : tasksList) {
            int task_status = tasks.getTask_status();
            if (task_status == 1) {
                map.put("casingModel", tasks.getCasing_model());
                break;
            }
        }

        return JSONUtil.getJson(map);
    }

    /**
     * 获取工位编辑界面中"上级工位"下拉内容
     *
     * @return
     */
    @RequestMapping("/getEditParams.do")
    @ResponseBody
    public String getEditParams(@RequestBody String stationLevel) {
        return stationsService.getEditParams(stationLevel);
    }

    /**
     * 保存工位信息
     *
     * @param station
     * @return
     */
    @RequestMapping("/saveStation.do")
    @ResponseBody
    public String saveStation(@RequestBody Station station) {

        /**
         * 如果“识别钢板方式”
         * 为“1 先识别钢板位置再识别工件位置后多工件同时抓取”，
         * 则验证“分拣策略”不为“13 联抓多工件同时抓取多次码放”，
         * 提示“识别钢板方式为先识别钢板位置再识别工件位置后多工件同时抓取（1）,分拣策略必须为联抓多工件同时抓取多次码放（13）
         */
        int identifySteelPlateType = station.getIdentifySteelPlateType();
        int sortingStrategy = station.getSortingStrategy();
        if (identifySteelPlateType == 1 && sortingStrategy != 13) {
            Map<String, Object> map = new HashMap<String, Object>();
            map.put("code", 1);
            map.put("message", "识别钢板方式为先识别钢板位置再识别工件位置后多工件同时抓取（1）,分拣策略必须为联抓多工件同时抓取多次码放（13）");
            return JSONUtil.getJson(map);
        }
        String id = station.getId();
        Station station_old = null;
        if (StringUtils.isNotEmpty(id)) {
            station_old = stationsService.findByID(station.getId());
        }
        List<Station> stations3Temps = new ArrayList<Station>();
        if (station.getSteelLength() != null && station.getSteelWidth() != null) {
            List<Station> stations2 = stationsService.cloudStations(-3, station.getStationNo(),null, null);
            for (Station s2 : stations2) {
                List<Station> stations3 = stationsService.cloudStations(-3, s2.getStationNo(),null, null);
                for (Station s3temp : stations3) {
                    stations3Temps.add(s3temp);
                }
            }
        }
        String str = stationsService.saveStation(station, stations3Temps, station_old == null ? null : station_old.getOriginPosition());
        JSONObject respnseObject = stationsService.notifyConfigTableDataChanged();
        if (StringUtils.getIntegerValue(respnseObject.getString("code")) != 0) {
            if (StringUtils.isNotEmpty(id)) { // 更新回退
                station_old.setVersion(station_old.getVersion() + 1);
                stationsService.update(station_old);

                for (Station s3temp : stations3Temps) {
                    stationsService.update(s3temp);
                }
            } else {
                id = station.getId();
                stationsService.batchUpdate("delete from stations where id = '" + id + "'", null); // 新增删除
            }
            stationsService.notifyConfigTableDataChanged();
            Map<String, Object> map = new HashMap<String, Object>();
            map.put("code", 1);
            map.put("message", StringUtils.getStringValue(respnseObject.getString("message")));
            return JSONUtil.getJson(map);
        }
        return str;
    }

    /**
     * 删除工位信息
     *
     * @param id
     * @return
     */
    @RequestMapping("/deleteStation.do")
    @ResponseBody
    public String delete(@RequestBody String id) {
        Station station = stationsService.findByField("parentId", id);
        if (station != null) {
            throw new BusinessException("code", "当前工位下还存在其他工位，不允许删除。");
        }
        PartSizeSucker partSizeSuckers = partSizeSuckerService.findByField("station_no", id);
        if (partSizeSuckers != null) {
            throw new BusinessException("code", "当前工位已存在磁吸关系，需要先清除再删除。");
        }
        String sql = "delete from station_pallet_relations where station_id = '" + id + "'";
        stationPalletRelationService.batchUpdate(sql, null);
        stationsService.delete(id);
        stationsService.notifyConfigTableDataChanged();
        partSizeSuckerService.notifySuckerTableDataChanged();
        return "";
    }

    /**
     * 启用、禁用工位
     *
     * @param id
     * @param status
     * @return
     */
    @RequestMapping("/changeStatus/{status}.do")
    @ResponseBody
    public String changeStatus(@RequestBody String id, @PathVariable("status") String status) {
        Station station = stationsService.findByID(id);
        String name = status.equals("0")?"启用":"禁用";
        String name1 = status.equals("1")?"启用":"禁用";
        int new_state = "1".equals(status) ? 0 : 1;
        logger. warn(logService.formatDetail(name+"工位"+id , "XTJK", "工位管理",
                "参数名称（工位状态）原值为【" +name1 + "】，修改为【" +name+ "】"));
        station.setStatus("1".equals(status) ? 0 : 1);
        stationsService.update(station);
        stationsService.notifyConfigTableDataChanged();
        return "";
    }

    /**
     * 刷新缓存
     */
    @RequestMapping("/refreshCach.do")
    @ResponseBody
    public String refreshCach() {
        stationsService.refreshCach();
        String monitorCenterUrl = stationsService.getParam("monitor_center_url");
        return JSONUtil.getJson(monitorCenterUrl);
    }

    /**
     * 获取 工位管理  “配置工件尺寸与端拾器页面”数据
     *
     * @param jsonObject
     * @return
     */
    @RequestMapping("/getPartConfigSucker.do")
    @ResponseBody
    public String getPartConfigSucker(@RequestBody JSONObject jsonObject) {
        String station_no = jsonObject.getString("stationNo");
        String sizeType = jsonObject.getString("sizeType");
        return partSizeSuckerService.getPartConfigSucker(station_no,sizeType);
    }

    /**
     * 保存 工位管理 “配置工件尺寸与端拾器页面”数据
     *
     * @param configs
     * @return
     */
    @RequestMapping("/savePartConfigSucker/{station}.do")
    @ResponseBody
    public String savePartConfigSucker(@PathVariable("station") String station, @RequestBody List<Map<String, Object>> configs) {
        partSizeSuckerService.savePartConfigSucker(station, configs);
        partSizeSuckerService.notifySuckerTableDataChanged();
        return "";
    }

    /**
     * 工位管理  “配置托盘位置” 界面获取数据
     *
     * @param
     * @return
     */
    @RequestMapping("/getPalletPositions.do")
    @ResponseBody
    public String getPalletPositions(@RequestBody Map data) {
        Map<String, Object> returnData = new HashMap<String,Object>();
        String station_id = data.get("station_id").toString();
        String ready_status = StringUtils.getStringValue(data.get("ready_status"));
        String pallet_state = StringUtils.getStringValue(data.get("pallet_state"));
        String pallet_type_id = StringUtils.getStringValue(data.get("pallet_type"));
        Integer is_sub_pallet = null;
        Integer is_standby_station = null;
        Object isSubPallet = data.get("is_sub_pallet");
        if (isSubPallet != null){
            is_sub_pallet = StringUtils.getIntegerValue(isSubPallet);//是否子托盘
        }
        Object isStandbyStation = data.get("is_standby_station");
        List<Map<String, Object>> mapList = new ArrayList<>();
        Map<String, Object> mapTemp = new HashMap<String, Object>();
        if ("all".equals(station_id)) {
            List<Map<String, Object>> palletPositions = palletPositionService.getPalletPositionsByStationId(null, null,pallet_type_id,is_sub_pallet,isStandbyStation,ready_status,pallet_state);
            for (Map<String, Object> map : palletPositions) {
                String id = map.get("id").toString();
                String pallet_position_no = map.get("pallet_position_no").toString();
                station_id = StringUtils.getStringValue(map.get("station_id"));
                if(StringUtils.isEmpty(station_id))
                    continue;
                Station station = stationsService.getStationByNo(station_id);
                if (mapTemp.containsKey(pallet_position_no)) continue;
                mapTemp.put(pallet_position_no, "");
                List<Map<String, Object>> palletPositionsSub = palletPositionService.getPalletPositionsByStationId(station_id, id,pallet_type_id,is_sub_pallet,isStandbyStation,ready_status,pallet_state);
                map.put("isSortingType", station.getIsSortingType() ? 1 : 0);
                map.put("isStackType", station.getIsStackType() ? 1 : 0);
                map.put("station_name",station.getStationNameL1());
                mapList.add(map);
                palletPositionsSub.forEach(item -> {
                    item.put("parent_status", map.get("ready_status").toString());
                    String pallet_position_no2 = item.get("pallet_position_no").toString();
                    if (!mapTemp.containsKey(pallet_position_no2)) {
                        item.put("station_name",station.getStationNameL1());
                        mapList.add(item);
                        mapTemp.put(pallet_position_no2, "");
                    }
                });

            }
        } else {
            Station station = stationsService.getStationByNo(station_id);
            List<Map<String, Object>> palletPositions = palletPositionService.getPalletPositionsByStationId(station_id, null,pallet_type_id,is_sub_pallet,isStandbyStation,ready_status,pallet_state);
            for (Map<String, Object> map : palletPositions) {
                String id = map.get("id").toString();
                String pallet_position_no = map.get("pallet_position_no").toString();
                if (mapTemp.containsKey(pallet_position_no)) continue;
                map.put("isSortingType", station.getIsSortingType() ? 1 : 0);
                map.put("isStackType", station.getIsStackType() ? 1 : 0);
                map.put("station_name",station.getStationNameL1());
                mapList.add(map);
                mapTemp.put(pallet_position_no, "");
                List<Map<String, Object>> palletPositionsSub = palletPositionService.getPalletPositionsByStationId(station_id, id,pallet_type_id,is_sub_pallet,isStandbyStation,ready_status,pallet_state);
                palletPositionsSub.forEach(item -> {
                    item.put("parent_status", map.get("ready_status").toString());
                    String pallet_position_no2 = item.get("pallet_position_no").toString();
                    if (!mapTemp.containsKey(pallet_position_no2)) {
                        mapList.add(item);
                        item.put("station_name",station.getStationNameL1());
                        mapTemp.put(pallet_position_no2, "");
                    }
                });

            }
        }
        returnData.put("palletPositions",mapList);
        returnData.put("change_pallet_type",stationsService.getParam("change_pallet_type"));
        return JSONUtil.getJson(returnData);
    }

    /**
     * 工位管理  “配置托盘位置” 获取 某条托盘位置数据
     *
     * @param palletPositionId
     * @return
     */
    @RequestMapping("/getPalletPosition/{sortNum}.do")
    @ResponseBody
    public String getPalletPosition(@RequestBody String palletPositionId, @PathVariable("sortNum") Integer sortNum) {
        PalletPosition palletPosition = palletPositionService.findByID(palletPositionId);
/*        String pallet_position_no = palletPosition.getPallet_position_no();
        String sql = "select sort_number from STATION_PALLET_RELATIONS where station_id = '"+station_id+"' and pallet_position_id = '"+pallet_position_no+"'";
        List<Map<String, Object>> mapList =  palletPositionService.findListBySql(sql, null);
        if(mapList.isEmpty()){
            palletPosition.setSort_number(1);
        }else{
            palletPosition.setSort_number(Integer.valueOf(mapList.get(0).get("sort_number").toString()));
        }*/
        palletPosition.setSort_number(sortNum);
        return JSONUtil.getJson(palletPosition);
    }

    /**
     * 启用、禁用托盘位置信息
     *
     * @param id
     * @param
     * @return
     */
    @RequestMapping("/changePalletPositionStatus/{pallet_state}.do")
    @ResponseBody
    public String changePalletPositionStatus(@RequestBody String id, @PathVariable("pallet_state") String pallet_state) {
      /*  if("1".equals(pallet_state)){ //改为禁用时验证当前托盘位置是否已被放过件或者预码放过件
            PalletBasic palletPositionId = palletBasicService.findByField("pallet_position_id", id);
            if(palletPositionId!=null){
                List<Map<String, Object>> mapList1 =  palletBasicService.findListBySql("select 1 from  PALLET_PRE_STACK_PART where pallet_basic_id = '"+palletPositionId.getId()+"'", null);
                List<Map<String, Object>> mapList2 =  palletBasicService.findListBySql("select 1 from  PALLET_POST_STACK_PART where pallet_basic_id = '"+palletPositionId.getId()+"'", null);
                if(!mapList1.isEmpty() || !mapList2.isEmpty())
                    throw new BusinessException("code", "当前托盘位置"+palletPositionId.getPallet_position_id()+"已被放过件或者预码放过件，不允许禁用。");
            }
        }*/
        PalletPosition palletPosition = palletPositionService.findByID(id);
        String name = pallet_state.equals("0")?"启用":"禁用";
        String name1 = pallet_state.equals("1")?"启用":"禁用";
        int new_pallet_state = "1".equals(pallet_state) ? 0 : 1;
        logger. warn(logService.formatDetail(name+"托盘"+id , "XTJK", "配置托盘位置",
                "参数名称（托盘状态）原值为【"  +name1+ "】，修改为【" + name+"】"));
        palletPosition.setPallet_state(new_pallet_state);
        palletPositionService.update(palletPosition);

        //判断是否存在子托盘，如果父托盘禁用所有子托盘都禁用，如果父托盘启用，所有子托盘都启用
       /* List<StationPalletRelation> palletRelationServiceListByField = stationPalletRelationService.findListByField("parentPalletPositionId", id);
        if (!palletRelationServiceListByField.isEmpty()){
            for (StationPalletRelation stationPalletRelation : palletRelationServiceListByField) {
                stationPalletRelation.setPalletState("1".equals(pallet_state) ? 0 : 1);
                palletPositionService.updatePalletStatuById(stationPalletRelation.getPalletPositionId(),"1".equals(pallet_state) ? 0 : 1);
                stationPalletRelationService.save(stationPalletRelation);
            }
        }*/
        //更新托盘工位关系表
        stationPalletRelationService.updatePalletStateByPalletStationId(id, "1".equals(pallet_state) ? 0 : 1);
        ArrayList<PalletPosition> list = new ArrayList<>();
        list.add(palletPosition);
        palletPositionService.syncToCCS(list,2);
        palletPositionService.notifyPalletTableDataChanged();
        return "";
    }

    /**
     * 删除托盘位置信息
     *
     * @param
     * @return
     */
    @RequestMapping("/deletePalletPosition/{station_id}.do")
    @ResponseBody
    public String deletePalletPosition(@RequestBody JSONObject jsonObject, @PathVariable("station_id") String station_id) {
        String id = jsonObject.getString("id");
        Integer isStandbyStation = jsonObject.getInteger("is_standby_station");//是否备用工位
        boolean isMatchingCombiningType = jsonObject.getBoolean("isMatchingCombiningType");//一级工位是否为配盘合盘
        PalletPosition palletPosition = palletPositionService.findByField("parent_position_id", id);
        PalletPosition palletPositionNew = palletPositionService.findByID(id);
        if (palletPosition != null) {
            throw new BusinessException("code", "当前托盘下还存在子托盘，不允许删除");
        }
        if (isMatchingCombiningType && isStandbyStation == 1){
            String sql = "delete from station_pallet_relations where is_standby_station = 1 and pallet_position_id = '" + id + "'"; // station_id = '"+station_id+"' and
            palletPositionService.batchUpdate(sql, null);
        }else {
        String sql = "delete from station_pallet_relations where  pallet_position_id = '" + id + "'"; // station_id = '"+station_id+"' and
        palletPositionService.batchUpdate(sql, null);
        palletPositionService.delete(id);
        }
        //通知中控重新加载“托盘类型配置表（PALLET_TYPES）”、“托盘位置配置表（PALLET_POSITIONS）”或“工位托盘关系表（STATION_PALLET_RELATIONS）”
        palletPositionService.notifyPalletTableDataChanged();

        ArrayList<PalletPosition> list = new ArrayList<>();

        list.add(palletPositionNew);
        palletPositionService.syncToCCS(list,3);
        return "";
    }

    /**
     * 删除托盘位置信息
     *
     * @param param
     * @return
     */
    @RequestMapping("/removeSharePallet.do")
    @ResponseBody
    public String removeSharePallet(@RequestBody Map<String, String> param) {
        String palletPositionId = param.get("palletPositionId");
        String stationId = param.get("stationId");
        List<PalletPosition> palletPositionList = palletPositionService.findListByField("parent_position_id",
                palletPositionId);
        List<String> removePalletPositionIdList = new ArrayList<>();
        removePalletPositionIdList.add(palletPositionId);
        if (palletPositionList != null && palletPositionList.size() > 0) {
            for (PalletPosition pp : palletPositionList) {
                removePalletPositionIdList.add(pp.getId());
            }
        }
        stationPalletRelationService.deleteByStationIdAndPalletPositionId(stationId, removePalletPositionIdList);
        return "";
    }


    /**
     * 工位管理  “配置托盘位置”数据 编辑界面
     * 获取托盘类型下拉数据
     * 获取托盘位置下拉数据
     *
     * @return
     */
    @RequestMapping("/getEditSelectData/{createAndUpdateSubPallet}.do")
    @ResponseBody
    public String getEditSelectData(@PathVariable("createAndUpdateSubPallet") boolean createAndUpdateSubPallet) {
        JSONObject returnObj = new JSONObject();
        returnObj.put("palletTypes", palletTypeService.getPalletTypes(createAndUpdateSubPallet));
        returnObj.put("palletPositions", palletPositionService.getPalletPositions());
        returnObj.put("processRouteParams",palletPositionService.getProcessRouteParams());
        return JSONUtil.getJson(returnObj);
    }

    @RequestMapping("/getEditSelectData.do")
    @ResponseBody
    public String getEditSelectData() {
        JSONObject returnObj = new JSONObject();
        returnObj.put("palletTypes", palletTypeService.getPalletTypes(false));
        return JSONUtil.getJson(returnObj);
    }

    /**
     * 保存 工位管理  “配置托盘位置”数据
     *
     * @param palletPosition
     * @param station_id
     * @return
     */
    @RequestMapping("/savePalletPosition/{station_id}.do")
    @ResponseBody
    public String savePalletPosition(@RequestBody PalletPosition palletPosition, @PathVariable("station_id") String station_id) {
        palletPositionService.savePalletPosition(station_id, palletPosition);
        return "";
    }

    /**
     * 根据托盘位置编号查看数据库是否存在该编号的数据查询
     *
     * @return
     */
    @RequestMapping("/checkStationByNo.do")
    @ResponseBody
    public String checkStationByNo(@RequestBody String pallet_position_no) {
        PalletPosition palletPositionNo = palletPositionService.findByField("pallet_position_no", pallet_position_no);
        return JSONUtil.getJson(palletPositionNo);
    }

    /**
     * 工位管理  “配置托盘位置”数据 共用托盘
     * 获取托盘位置下拉数据
     *
     * @param pallet_position_id
     * @return
     */
    @RequestMapping("/getShareData.do")
    @ResponseBody
    public String getShareData(@RequestBody String pallet_position_id) {
        JSONObject returnObj = new JSONObject();
        List<Map<String, Object>> palletPositions = palletPositionService.getPalletPositions(pallet_position_id);
        for (Map<String, Object> map : palletPositions) {
            String stationId = map.get("station_id").toString();
            String sql = "select m.pallet_position_no,ifnull((select 1 from station_pallet_relations s  " +
                    " where s.is_sub_pallet = 1 and s.station_id = '" + stationId + "' and s.pallet_position_id = m.pallet_position_no limit 1),0) sel," +
                    " (case when m.parent_position_id = '" + pallet_position_id + "' then 1 else 0 end) sel2,ifnull((select sort_number from station_pallet_relations s  " +
                    " where s.is_sub_pallet = 1 and s.station_id = '" + stationId + "' and s.pallet_position_id = m.pallet_position_no limit 1),1) sort_number " +
                    " from pallet_positions m where parent_position_id = '" + pallet_position_id + "'";
            List<Map<String, Object>> pallets = palletPositionService.findListBySql(sql, null);
            map.put("subList", pallets);
        }
        returnObj.put("palletPositions", palletPositions);
        String sql = "select m.pallet_position_no,0 sel  from pallet_positions m where parent_position_id = '" + pallet_position_id + "'";
        List<Map<String, Object>> pallets = palletPositionService.findListBySql(sql, null);
        returnObj.put("pallets", pallets);
        return JSONUtil.getJson(returnObj);
    }

/*
    //废弃不用
    @RequestMapping("/delPalletPositionShare/{pallet_position_id}.do")
    @ResponseBody
    public String delPalletPositionShare(@RequestBody String id, @PathVariable("pallet_position_id") String pallet_position_id) {
        List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionIdWithoutSub(pallet_position_id);
        if(stationPalletRelations.size() == 1){
            throw new BusinessException("code","当前托盘位置仅关联一个三级工位，不能继续删除。");
        }
        stationPalletRelationService.delete(id);
        return "";
    }*/


    /**
     * 工位管理  “配置托盘位置” 共用托盘 保存
     *
     * @param
     * @return
     */
    @RequestMapping("/savePalletPositionShare/{pallet_position_id}/{pallet_position_state}.do")
    @ResponseBody
    public String savePalletPositionShare(@RequestBody List<Map> list, @PathVariable("pallet_position_id") String pallet_position_id,
                                          @PathVariable("pallet_position_state") int pallet_position_state) {
        palletPositionService.savePalletPositionShare(list, pallet_position_id, pallet_position_state);
        return "";
    }

    /**
     * 工位管理  “配置托盘位置” 删除托盘验证是否是共用托盘
     *
     * @param pallet_position_id
     * @return
     */
    @RequestMapping("/getStationPalletRelations")
    @ResponseBody
    public String getStationPalletRelations(@RequestBody String pallet_position_id) {
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField(
                "palletPositionId", pallet_position_id);
        return JSONUtil.getJson(stationPalletRelationList);
    }

    /**
     * 首页 点击【强制报工】按钮
     *
     * @param
     * @return 0成功1失败
     *//*
    @RequestMapping("/coerceReportWork.do")
    @ResponseBody
    public String coerceReportWork(@RequestBody String station_id) {
        JSONObject dataMap = new JSONObject();
        Map<String, Object> stationMap = new HashMap<>();
        stationMap.put("station_no", station_id);
        dataMap.put("data", stationMap);
        dataMap.put("status", 0);
        dataMap.put("message", "强制报工");
        // boolean isSendFinishFile = receiveTaskService.estimateStation(station_id);
        // if (isSendFinishFile) {
//            JSONObject json = new JSONObject();
//            json.put("station_no",station_id);
//            json.put("REQUEST_ID","");
        deviceSecurityService.receiveSafetyMark(dataMap, "");
        // receiveDataService.deviceSecurity("deviceSecurity.json", new JSONObject(dataMap));
//         } else {
// //            logger.info(logService.formatMap("未发送finishsorting文件不能强制报工", logStationNo, keyFieldsMap));
//             return "1";
//         }
        return "0";
    }*/

    @RequestMapping("/getStationPalletCount.do")
    @ResponseBody
    public Map<String, Object> getStationPalletCount() {
        return stationPalletRelationService.getStationPalletCount();
    }


    @RequestMapping("/stopSortingFJ.do")
    @ResponseBody
    public String stopSortingFJ(@RequestBody String station_id) {
        Map<String, String> result = new HashMap<>();
        result.put("code", "1");
        result.put("msg", "强制结束钢板分拣成功。");

        Station secondLayerStation = stationPalletRelationService.getStationByNo(station_id);
        String logStationNo = secondLayerStation.getStationNoL1();
        String logMsg = "人工点击【强制结束钢板分拣】按钮";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATION_NO2", station_id);
        keyFieldsMap.put("DETAIL", "请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。");
        List<Tasks> tasksList = receiveTaskService.getByStationNoAndStatus(station_id, 1);
        if (!tasksList.isEmpty()) {
            if (tasksList.size() > 1) {
                StringBuilder task_no = new StringBuilder();
                for (int i = 0; i < tasksList.size(); i++) {
                    Tasks tasks = tasksList.get(i);
                    Integer pauseStatus = tasks.getPause_status();//暂停任务状态
                    Integer forceFinishStatus = tasks.getForce_finish_status();//强制结束任务状态
                    String startSoringFilename = tasks.getStart_soring_filename();
                    if (pauseStatus != 0){//任务[P8767-1]的状态为需暂停或已暂停，不能点击强制结束钢板分拣按钮
                        // throw new BusinessException("code", "任务["+tasks.getTask_no()+"]的状态为需暂停或已暂停，不能点击结束任务按钮。");
                        throw new BusinessException("code", "任务["+tasks.getTask_no()+"]已在暂停处理中，不能结束任务！");

                    }
                    // if (forceFinishStatus != 0){
                    //     throw new BusinessException("code", "正在结束["+tasks.getTask_no()+"]任务，请耐心等待返回安全标志信号。");
                    // }
                    if (StringUtils.isEmpty(startSoringFilename)){
                        Object redisValue = redisService.get("iicpWeb:"+station_id+":underPlanningCount");
                        int underPlanningCount = redisValue==null?0:(int)redisValue;
                        if(underPlanningCount>0){
                            throw new BusinessException("code", "系统正在对托盘进行规划，请耐心等待。在此过程中，请暂时不要点击结束任务按钮，待规划完成后即可操作。");
                        }else {
                            throw new BusinessException("code", "已向视觉发送了结束信号，请耐心等待视觉反馈安全信号，系统自动结束分拣任务。在此过程中，请暂时不要点击结束任务按钮。");
                        }
                    }



                    String sub_task_no = tasks.getTask_no();
                    if (!task_no.toString().isEmpty() && !sub_task_no.isEmpty()) {
                        task_no.append(" ,").append(sub_task_no);
                    } else {
                        task_no.append(sub_task_no);
                    }

                }
                keyFieldsMap.put("TASK_NO", task_no.toString());
            } else {
                Tasks tasks = tasksList.get(0);
                String startSoringFilename = tasks.getStart_soring_filename();
                Integer forceFinishStatus = tasks.getForce_finish_status();//强制结束任务状态
                Integer pauseStatus = tasks.getPause_status();//暂停任务状态
                if (pauseStatus != 0){
                    // throw new BusinessException("code", "任务["+tasks.getTask_no()+"]的状态为需暂停或已暂停，不能点击结束任务按钮。");
                    throw new BusinessException("code", "任务["+tasks.getTask_no()+"]已在暂停处理中，不能结束任务！");
                }
                // if (forceFinishStatus != 0){
                //     throw new BusinessException("code",  "正在结束["+tasks.getTask_no()+"]任务，请耐心等待返回安全标志信号。");
                // }
                if (StringUtils.isEmpty(startSoringFilename)){
                    Object redisValue = redisService.get("iicpWeb:"+station_id+":underPlanningCount");
                    int underPlanningCount = redisValue==null?0:(int)redisValue;
                    if(underPlanningCount>0){
                        throw new BusinessException("code", "系统正在对托盘进行规划，请耐心等待。在此过程中，请暂时不要点击结束任务按钮，待规划完成后即可操作。");
                    }else {
                        throw new BusinessException("code", "已向视觉发送了结束信号，请耐心等待视觉反馈安全信号，系统自动结束分拣任务。在此过程中，请暂时不要点击结束任务按钮。");
                    }
                }

                String task_no = tasks.getTask_no();
                keyFieldsMap.put("TASK_NO", task_no);
            }
        }
        boolean boo = true;
        if (tasksList != null && tasksList.size() > 0) {
            for (Tasks tasks : tasksList) {
                //②　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
                // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的修改为99（强制结束）。
                List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(tasks.getTask_no(), station_id, -1);
//                sortingResultPartsList.forEach(sortingResultPart -> {
//                    sortingResultPart.setSorted_state(99);
//                    sortingResultPartsService.save(sortingResultPart);
//                });
                //④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
                Set<String> detailPalletOrStationL3 = new HashSet<>();
                AtomicBoolean hasPallet = new AtomicBoolean(true);
                List<GotPositionNotReturnResult> gotPositionNotReturnResultServiceByTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(tasks.getTask_no(), station_id);
                sortingResultPartsList.forEach(sortingResultPart -> {
                    int sort_number_result = sortingResultPart.getSort_number();
                    AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                    gotPositionNotReturnResultServiceByTaskNumberAndStation2.forEach(item -> {
                        int sort_number = item.getSort_number();
                        String palletPositionNo = item.getPallet_position_no();
                        String palletNo = item.getPallet_no();
                        String stationNo3 = item.getStation_no3();
                        if(StringUtils.isNotEmpty(palletPositionNo)){
                            detailPalletOrStationL3.add(palletPositionNo+"（"+palletNo+"）");
                        }else{
                            hasPallet.set(false);
                            detailPalletOrStationL3.add(stationNo3);
                        }
                        if (sort_number_result == sort_number) {
                            atomicBoolean.set(true);
                        }
                    });
                    if (!atomicBoolean.get()) {
                        sortingResultPart.setSorted_state(99);
                        Date startTime = sortingResultPart.getStart_time();
                        Date endTime = new Date();
                        if (startTime == null) {
                            sortingResultPart.setStart_time(endTime);
                        }

                        sortingResultPart.setEnd_time(endTime);
                        sortingResultPartsService.save(sortingResultPart);
                    }
                });
                if (gotPositionNotReturnResultServiceByTaskNumberAndStation2 != null && gotPositionNotReturnResultServiceByTaskNumberAndStation2.size() > 0) {
                    //如果有数据首先根据第①步获取的任务编号，修改“生产任务表”中“强制结束任务状态”为1（需结束）。
                    tasks.setForce_finish_status(1);
                    receiveTaskService.save(tasks);
                    result.put("code", "1");
                    result.put("msg", "托盘已码放数量不等于预码放数量，无法强制结束任务。请耐心等待，工件码放完成后，自动发送结束信号。<br />" +
                            "若长时间未结束钢板分拣，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
                    logMsg = "人工点击【强制结束钢板分拣】按钮，托盘已码放数量≠预码放数量，无法强制结束钢板分拣";
                    String detailPalletOrStationL3Str = detailPalletOrStationL3.stream().collect(Collectors.joining(", "));
                    keyFieldsMap.put("DETAIL", "请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。"
                            +"涉及到的"+(hasPallet.get() ?"托盘":"三级工位")+"："+detailPalletOrStationL3Str);
                    logger.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
                    boo = false;

                } else {
                    //TODO 20240307没有发finishsorting，拦截安全标志----start
                    tasks.setForce_finish_status(2);
                    receiveTaskService.save(tasks);
                    //TODO 20240307没有发finishsorting，拦截安全标志----end


                }
            }
            if (boo) {
                logMsg = "人工点击【强制结束钢板分拣】按钮，调用“发送结束分拣钢板信号”接口";
                keyFieldsMap.put("DETAIL", "请耐心等待视觉反馈安全信号，系统自动结束分拣任务");
                logger.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
                //只调用一次   调用的方法有查询任务组处理逻辑   进入必定代表taskList.size()>0
                startSortTaskService.endSortingDispose(tasksList.get(0).getTask_no(), station_id, secondLayerStation.getStationTypeL1(), 0, null, null, null);
            }
        }

        return JSONUtil.getJson(result);
    }

    public String stopSortingFJ_ForceFinish(@RequestBody String station_id) {
        Map<String, String> result = new HashMap<>();
        result.put("code", "1");
        result.put("msg", "强制结束钢板分拣成功。");

        try {
            Station secondLayerStation = stationPalletRelationService.getStationByNo(station_id);
            String logStationNo = secondLayerStation.getStationNoL1();
            String logMsg = "人工点击【强制结束钢板分拣】按钮";
            Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("STATION_NO2", station_id);
            keyFieldsMap.put("DETAIL", "请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。");
            List<Tasks> tasksList = receiveTaskService.getByStationNoAndStatus(station_id, 1);
            if (!tasksList.isEmpty()) {
                if (tasksList.size() > 1) {
                    StringBuilder task_no = new StringBuilder();
                    for (int i = 0; i < tasksList.size(); i++) {
                        Tasks tasks = tasksList.get(i);
                        String sub_task_no = tasks.getTask_no();
                        if (!task_no.toString().isEmpty() && !sub_task_no.isEmpty()) {
                            task_no.append(" ,").append(sub_task_no);
                        } else {
                            task_no.append(sub_task_no);
                        }

                    }
                    keyFieldsMap.put("TASK_NO", task_no.toString());
                } else {
                    Tasks tasks = tasksList.get(0);
                    String task_no = tasks.getTask_no();
                    keyFieldsMap.put("TASK_NO", task_no);
                }
            }
            if (tasksList != null && tasksList.size() > 0) {
                for (Tasks tasks : tasksList) {
                    //②　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
                    // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的修改为99（强制结束）。
                    List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(tasks.getTask_no(), station_id, -1);
    //                sortingResultPartsList.forEach(sortingResultPart -> {
    //                    sortingResultPart.setSorted_state(99);
    //                    sortingResultPartsService.save(sortingResultPart);
    //                });
                    //④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
                    List<GotPositionNotReturnResult> gotPositionNotReturnResultServiceByTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(tasks.getTask_no(), station_id);
                    sortingResultPartsList.forEach(sortingResultPart -> {
                        int sort_number_result = sortingResultPart.getSort_number();
                        AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                        gotPositionNotReturnResultServiceByTaskNumberAndStation2.forEach(item -> {
                            int sort_number = item.getSort_number();
                            if (sort_number_result == sort_number) {
                                atomicBoolean.set(true);
                            }
                        });
                        if (!atomicBoolean.get()) {
                            sortingResultPart.setSorted_state(99);
                            Date startTime = sortingResultPart.getStart_time();
                            Date endTime = new Date();
                            if (startTime == null) {
                                sortingResultPart.setStart_time(endTime);
                            }

                            sortingResultPart.setEnd_time(endTime);
                            sortingResultPartsService.save(sortingResultPart);
                        }
                    });

                    if (gotPositionNotReturnResultServiceByTaskNumberAndStation2 != null && gotPositionNotReturnResultServiceByTaskNumberAndStation2.size() > 0) {
    //                    //如果有数据首先根据第①步获取的任务编号，修改“生产任务表”中“强制结束任务状态”为1（需结束）。
                        tasks.setForce_finish_status(1);
                        receiveTaskService.save(tasks);
    //                    result.put("code", "1");
    //                    result.put("msg", "托盘已码放数量不等于预码放数量，无法强制结束钢板分拣。请耐心等待，工件码放完成后，自动发送结束信号。<br />" +
    //                            "若长时间未结束钢板分拣，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
    //                    logMsg = "人工点击【强制结束钢板分拣】按钮，托盘已码放数量≠预码放数量，无法强制结束钢板分拣";
                        for (GotPositionNotReturnResult gotPositionNotReturnResult : gotPositionNotReturnResultServiceByTaskNumberAndStation2) {
                            String stationNo1 = gotPositionNotReturnResult.getStation_no1();
                            String station_no3 = gotPositionNotReturnResult.getStation_no3();
                            String station_no2 = gotPositionNotReturnResult.getStation_no2();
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
                            keyFieldsMap.put("MODULE","分拣码盘记录");
                            Station stationByNo2 = standardPartsService.getStationByNo(station_no2);

                            keyFieldsMap.put("STATION_NO2", station_no2+", "+stationByNo2.getStationShortName());
                            Station stationByNo3 = standardPartsService.getStationByNo(station_no2);
                            keyFieldsMap.put("STATION_NO3", station_no3+", "+stationByNo3.getStationShortName());
                            keyFieldsMap.put("TASK_NO",gotPositionNotReturnResult.getTask_no());
                            keyFieldsMap.put("CASING_MODEL",gotPositionNotReturnResult.getCasing_model());
                            keyFieldsMap.put("SORT_NUMBER",gotPositionNotReturnResult.getSort_number());
                            keyFieldsMap.put("PART_MODEL",gotPositionNotReturnResult.getPart_model());
                            StandardParts standardParts = standardPartsService.findByField("part_model", gotPositionNotReturnResult.getPart_model());
                            int sizeTypeNo = standardParts.getSize_type_no();
                            List<Map<String, Object>> sizeTypeNames = partSizeTypeService.findByPartSizeTypeNos(sizeTypeNo+"");
                            StringBuilder sb = new StringBuilder();
                            for (Map<String, Object> sizeTypeName : sizeTypeNames) {
                                sb.append(StringUtils.getStringValue(sizeTypeName.get("size_type_name"))).append(",");
                            }
                            keyFieldsMap.put("SIZE_TYPE_NO",sb.toString());
                            keyFieldsMap.put("SORTED_STATE","分拣失败");
                            PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no);
                            keyFieldsMap.put("PALLET_POSITION_NO",pallet_position_no+(palletPosition==null?"":(", "+palletPosition.getPallet_short_name())));
                            keyFieldsMap.put("PALLET_NO", pallet_no);
                            logger.info(logService.formatMap(logMsg+",开始执行", stationNo1, null, keyFieldsMap));

                            JSONObject jsonObject = new JSONObject();
                            jsonObject.put("id",gotPositionNotReturnResult.getId());
                            jsonObject.put("detection_time", DateUtils.getDate2());
                            jsonObject.put("station", station_no3);
                            jsonObject.put("steel_station", station_no2);
                            jsonObject.put("steel_no",gotPositionNotReturnResult.getTask_no());
                            jsonObject.put("model",gotPositionNotReturnResult.getCasing_model());
                            jsonObject.put("sort_no",gotPositionNotReturnResult.getSort_number());
                            jsonObject.put("part_model",gotPositionNotReturnResult.getPart_model());
                            jsonObject.put("sorted_status",4);
                            jsonObject.put("pallet", pallet_position_no);
                            jsonObject.put("pallet_area_no",gotPositionNotReturnResult.getPallet_pre_stack_part_id());
                            //  PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
                            jsonObject.put("pallet_id", pallet_no); //中控托盘编号
                            //根据组织报文，调用“DetectionResultService”中的“process”方法
                            LinkedHashMap<String, Object> keyFieldsMap2 =  new LinkedHashMap<String, Object>();
                            detectionResultService.process(jsonObject,new AtomicReference<String>(stationNo1),keyFieldsMap2,"",0);
                            logger.info(logService.formatMap(logMsg+",执行成功", stationNo1, null, keyFieldsMap));
                        }
                        logMsg = "人工点击【强制结束钢板分拣】按钮，调用“发送结束分拣钢板信号”接口";
                        keyFieldsMap.put("DETAIL", "请耐心等待视觉反馈安全信号，系统自动结束分拣任务");
                        startSortTaskService.endSortingDispose(tasks.getTask_no(), station_id, secondLayerStation.getStationTypeL1(), 0, null, null, null);


                    } else {
                        tasks.setForce_finish_status(2);
                        receiveTaskService.save(tasks);
                        logMsg = "人工点击【强制结束钢板分拣】按钮，调用“发送结束分拣钢板信号”接口";
                        keyFieldsMap.put("DETAIL", "请耐心等待视觉反馈安全信号，系统自动结束分拣任务");
                        startSortTaskService.endSortingDispose(tasks.getTask_no(), station_id, secondLayerStation.getStationTypeL1(), 0, null, null, null);

                    }
                }
            }
            logger.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JSONUtil.getJson(result);
    }

    public String stopSorting(@RequestBody String station_id,Integer end_type) {
        Map<String, String> result = new HashMap<>();
        result.put("code", "1");
        result.put("msg", "强制结束钢板分拣成功。");

        Station secondLayerStation = stationPalletRelationService.getStationByNo(station_id);
        String logStationNo = secondLayerStation.getStationNoL1();
        String logMsg = "停线或恢复【强制结束钢板分拣】";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATION_NO2", station_id);
        List<Tasks> tasksList = receiveTaskService.getByStationNoAndStatus(station_id, 1);
        if (!tasksList.isEmpty()) {
            if (tasksList.size() > 1) {
                StringBuilder task_no = new StringBuilder();
                for (int i = 0; i < tasksList.size(); i++) {
                    Tasks tasks = tasksList.get(i);
                    String sub_task_no = tasks.getTask_no();
                    if (!task_no.toString().isEmpty() && !sub_task_no.isEmpty()) {
                        task_no.append(" ,").append(sub_task_no);
                    } else {
                        task_no.append(sub_task_no);
                    }

                }
                keyFieldsMap.put("TASK_NO", task_no.toString());
            } else {
                Tasks tasks = tasksList.get(0);
                String task_no = tasks.getTask_no();
                keyFieldsMap.put("TASK_NO", task_no);
            }
        }
        boolean flag = true;
        if (tasksList != null && tasksList.size() > 0) {
            for (Tasks tasks : tasksList) {
                //②　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
                // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的修改为99（强制结束）。
                List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(tasks.getTask_no(), station_id, -1);
//                sortingResultPartsList.forEach(sortingResultPart -> {
//                    sortingResultPart.setSorted_state(99);
//                    sortingResultPartsService.save(sortingResultPart);
//                });
                //④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
                List<GotPositionNotReturnResult> gotPositionNotReturnResultServiceByTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(tasks.getTask_no(), station_id);
                sortingResultPartsList.forEach(sortingResultPart -> {
                    int sort_number_result = sortingResultPart.getSort_number();
                    AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                    gotPositionNotReturnResultServiceByTaskNumberAndStation2.forEach(item -> {
                        int sort_number = item.getSort_number();
                        if (sort_number_result == sort_number) {
                            atomicBoolean.set(true);
                        }
                    });
                    if (!atomicBoolean.get()) {
                        if (end_type==2){
                            sortingResultPart.setSorted_state(98);
                        }else {
                            sortingResultPart.setSorted_state(99);
                        }

                        Date startTime = sortingResultPart.getStart_time();
                        Date endTime = new Date();
                        if (startTime == null) {
                            sortingResultPart.setStart_time(endTime);
                        }

                        sortingResultPart.setEnd_time(endTime);
                        sortingResultPartsService.save(sortingResultPart);
                    }
                });

                if (gotPositionNotReturnResultServiceByTaskNumberAndStation2 != null && gotPositionNotReturnResultServiceByTaskNumberAndStation2.size() > 0) {
                    //如果有数据首先根据第①步获取的任务编号，修改“生产任务表”中“强制结束任务状态”为1（需结束）。
                    tasks.setForce_finish_status(1);
                    receiveTaskService.save(tasks);
                    result.put("code", "1");
                    result.put("msg", "托盘已码放数量不等于预码放数量，无法强制结束钢板分拣。请耐心等待，工件码放完成后，自动发送结束信号。<br />" +
                            "若长时间未结束钢板分拣，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
                    logMsg = "停线或恢复【强制结束钢板分拣】，托盘已码放数量≠预码放数量，无法强制结束钢板分拣";
                    keyFieldsMap.put("DETAIL", "请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。");
                } else {
                    flag = false;
                    if(tasks.getForce_finish_status() == 2){
                        logMsg = "停线或恢复【强制结束钢板分拣】";
                        logger.debug(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
                    }else{
                        tasks.setForce_finish_status(2);
                        receiveTaskService.save(tasks);
                        logMsg = "停线或恢复【强制结束钢板分拣】，调用“发送结束分拣钢板信号”接口";
                        logger.debug(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
                        if (end_type==2){
                            startSortTaskService.endSortingDispose(tasks.getTask_no(), station_id, secondLayerStation.getStationTypeL1(), end_type, null, null, null);
                        }else {
                            startSortTaskService.endSortingDispose(tasks.getTask_no(), station_id, secondLayerStation.getStationTypeL1(), 0, null, null, null);
                        }
                    }

                }
            }
        }
        if(flag)
            logger.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
        return JSONUtil.getJson(result);
    }

    /**
     * 桁架码盘强制结束
     * @param station_id
     * @param current_batch
     * @return
     */
    @RequestMapping("/stopSortingMP/{current_batch}.do")
    @ResponseBody
    public String stopSortingMP(@RequestBody String station_id, @PathVariable("current_batch") String current_batch) {
        //TODO:太重修改实时表问题，强制结束之前先看看实时表里有没有工件数据，如果没有从历史表里迁移
        List<VirtualPalletParts> virtualPalletParts = virtualPalletPartsService.findListByField("virtual_pallet_id", current_batch);
        if (virtualPalletParts!=null && virtualPalletParts.size()>0){
            for (VirtualPalletParts virtualPalletPart : virtualPalletParts) {
                String station_no2 = virtualPalletPart.getStation_no2();
                if (StringUtils.isEmpty(station_no2))continue;
                //首先判断入参中批次号和二级工位号是不是正确的对应的值
                if (!station_id.equals(station_no2)){
                    throw new BusinessException("code", "所选批次不是当前工位的任务，不能强制结束。");
                }

                String task_no = virtualPalletPart.getTask_no();
                int sort_number = virtualPalletPart.getSort_number();
                PalletPreAllocatePartHistories palletPreAllocatePartHistories = palletPreAllocatePartHistoriesService.findByTaskNoAndSortNumber(task_no,sort_number);
                if (palletPreAllocatePartHistories != null){
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes1 = new PalletPreAllocatePartRealtimes();
                    BeanUtils.copyProperties(palletPreAllocatePartHistories, palletPreAllocatePartRealtimes1);
                    palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes1);
                    palletPreAllocatePartHistoriesService.delete(palletPreAllocatePartHistories.getId());
                }
            }
        }


        Map<String, String> result = new HashMap<>();
        result.put("code", "1");
        result.put("msg", "强制结束成功。");

        Station secondLayerStation = stationPalletRelationService.getStationByNo(station_id);
        String logStationNo = secondLayerStation.getStationNoL1();
        String logMsg = "人工点击【强制结束】按钮。";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATION_NO2", station_id);
        keyFieldsMap.put("DETAIL", "请耐心等待，工件码放完成后，自动发送结束信号。若长时间未结束钢板分拣，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
        keyFieldsMap.put("TASK_NO", current_batch);
        if(secondLayerStation.getIsCodingType() && StringUtils.isNotEmpty(current_batch)){
            String sql = "delete from got_position_not_return_result where id like '"+current_batch+"_%' and station_no2 = '"+station_id+"'";
            gotPositionNotReturnResultService.execteSql(sql,null);
            logMsg = "人工点击【强制结束】按钮，调用“发送结束分拣钢板信号”接口。";
            startSortTaskService.endSortingDispose(current_batch, station_id, secondLayerStation.getStationTypeL1(), 0, null, null, null);
            logger.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
        }else{
            //②　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
            // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的修改为99（强制结束）。
            List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(current_batch, station_id, -1);
            //④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
            String sql = "select sort_number from got_position_not_return_result where id like '"+current_batch+"_%' and station_no2 = '"+station_id+"'";
            List<Map<String, Object>> gotPositionNotReturnResultServiceByTaskNumberAndStation2 =  gotPositionNotReturnResultService.findListBySql(sql, null);
            Map<String, Object> mapTemp = new HashMap<String,Object>();
            for(Map<String, Object> map : gotPositionNotReturnResultServiceByTaskNumberAndStation2){
                mapTemp.put(StringUtils.getStringValue(map.get("sort_number")),"");
            }
          //  List<GotPositionNotReturnResult> gotPositionNotReturnResultServiceByTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(current_batch, station_id);
            sortingResultPartsList.forEach(sortingResultPart -> {
                int sort_number_result = sortingResultPart.getSort_number();
                AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                if (mapTemp.containsKey(sort_number_result)) {
                    atomicBoolean.set(true);
                }
                if (!atomicBoolean.get()) {
                    sortingResultPart.setSorted_state(99);
                    Date startTime = sortingResultPart.getStart_time();
                    Date endTime = new Date();
                    if (startTime == null) {
                        sortingResultPart.setStart_time(endTime);
                    }

                    sortingResultPart.setEnd_time(endTime);
                    sortingResultPartsService.save(sortingResultPart);
                }
            });
            // for(SortingResultParts sortingResultPart :sortingResultPartsList){
            //     sortingResultPart.setSorted_state(99);
            //     sortingResultPartsService.save(sortingResultPart);
            // }

            //④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
            // List<GotPositionNotReturnResult> gotPositionNotReturnResultServiceByTaskNumberAndStation2 = gotPositionNotReturnResultService.findByTaskNumberAndStation2(current_batch, station_id);
            if (gotPositionNotReturnResultServiceByTaskNumberAndStation2 != null && gotPositionNotReturnResultServiceByTaskNumberAndStation2.size() > 0) {
                //如果有数据首先根据第①步获取的任务编号，修改“生产任务表”中“强制结束任务状态”为1（需结束）。
                VirtualPallets virtualPallets = virtualPalletsService.findByID(current_batch);
                virtualPallets.setForce_finish_status(1);
                virtualPalletsService.save(virtualPallets);
                result.put("code", "1");
                result.put("msg", "托盘已码放数量不等于预码放数量，无法强制结束钢板分拣。请耐心等待，工件码放完成后，自动发送结束信号。<br />" +
                        "若长时间未结束钢板分拣，请进入该工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
                logMsg = "人工点击【强制结束】按钮，托盘已码放数量≠预码放数量，无法强制结束钢板分拣";
            } else {
                logMsg = "人工点击【强制结束】按钮，调用“发送结束分拣钢板信号”接口。";
                startSortTaskService.endSortingDispose(current_batch, station_id, secondLayerStation.getStationTypeL1(), 0, null, null, null);
            }
            logger.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
        }
        return JSONUtil.getJson(result);
    }

    /**
     * 工位的托盘位置管理 点击【更换托盘】按钮，调用更换托盘逻辑
     *
     * @param pallet_position_ids 托盘位置编号
     */
    @RequestMapping("/changePallet/{flag}.do")
    @ResponseBody
    public void changePallet(@RequestBody String pallet_position_ids, @PathVariable("flag") int flag) {
        changePalletService.changePallet(pallet_position_ids, flag,null);
    }

    /**
     *  初始化、批量初始化托盘
     * @param pallet_position_nos 逗号分隔的托盘位置编号
     * @param flag  1：初始化托盘 其他：批量初始化托盘
     * @return
     */
    @RequestMapping("/clearPallet/{flag}.do")
    @ResponseBody
    public String clearPallet(@RequestBody String pallet_position_nos, @PathVariable("flag") int flag) {
        Map<String, Object> data = new HashMap<String,Object>();
        data.put("status",0);
        data.put("message","success");
        data.put("got_nums",0);
        String mes = flag == 1 ? "初始化托盘" : "批量初始化托盘";
        String[] pallet_position_no_group = pallet_position_nos.split(",");
        String log_station = "XTJK";
        String stationNo2 = "";
        String threeStationNo="";
        List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(pallet_position_no_group[0]);
        if (stationPalletRelations != null && stationPalletRelations.size() > 0) {
            String stationId = stationPalletRelations.get(0).getStationId();
            Station stationByNo = palletTypeService.getStationByNo(stationId);
            stationNo2 = stationByNo.getParentId();
            threeStationNo=stationId;
            log_station = StringUtils.isEmpty(stationByNo.getStationNoL1()) ? log_station : stationByNo.getStationNoL1();
        }
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getJQRDMKeyFieldsMap();
        keyFieldsMap.put("MODULE", "托盘记录");
        Map<String, String> map1 = new LinkedHashMap<>();
        List<Map<String, Object>> mapList = palletPositionService.getInitPalletInfo2(pallet_position_no_group[0]);
        String finalStationNo2 = stationNo2;
        String finalThreeStationNo = threeStationNo;
        new Thread(new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < pallet_position_no_group.length; i++) {
                    String pallet_id = pallet_position_no_group[i];
                    long currentTime = System.currentTimeMillis();
                    stationsService.clearPallet(pallet_id, flag, currentTime + i);

                }
                //(13)设置redis中key为：“iicpWeb:{“二级工位编号”变量}:jointGrab:2:newReadyPalletNo”，值为：托盘位置编号。
                redisService.set(Global.redis_stationPallet+finalStationNo2+":jointGrab:2:newReadyPalletNo",pallet_position_no_group[0],0);
                //清理托盘位置对应三级工位returnPart的redis数据
                for(StationPalletRelation spr:stationPalletRelations){
                    if(pallet_position_no_group[0].equals(spr.getPalletPositionId())){
                        //清理返回工件信息的redis，key为“iicpWeb:{“二级工位编号”变量}:returnPartInfo:{“三级工位实体”的“工位编号”}*”
                        redisService.delPrefix("iicpWeb:"+finalStationNo2+":returnPartInfo:"+ finalThreeStationNo +":*");
                    }
                }
            }
        }).start();

        if (!mapList.isEmpty()) {
            Map<String, Object> map = mapList.get(0);
            Integer palletized_qty = StringUtils.getIntegerValue(map.get("palletized_qty"));
            Integer pre_qty = StringUtils.getIntegerValue(map.get("pre_qty"));
            String pallet_no = StringUtils.getStringValue(map.get("pallet_no"));
            keyFieldsMap.put("PALLET_POSITION_NO", map.get("pallet_position_no") + "," + map.get("pallet_short_name"));
            keyFieldsMap.put("PALLET_NO", pallet_no);
            logger.debug(logService.formatMap("人工点击【" + mes + "】按钮", log_station, keyFieldsMap));
            if (flag == 1 && palletized_qty != pre_qty){ //单个托盘初始化时，如果预码放不等于已码放，打开确认码盘结果页面
                data.put("status",-1);
                data.put("palletized_qty",palletized_qty);
                data.put("pre_qty",pre_qty);
                data.put("pallet_no",pallet_no);
                data.put("got_nums",gotPositionNotReturnResultService.findByPalletPositionNo((String) map.get("pallet_position_no"),null));
            }
        }
        return JSONUtil.getJson(data);
    }

    @RequestMapping("/getClearPallet.do")
    @ResponseBody
    public Map<String, String> getClearPallet(@RequestBody String pallet_id) {
        String log_station = "XTJK";
        List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(pallet_id);
        if (stationPalletRelations != null && stationPalletRelations.size() > 0) {
            String stationId = stationPalletRelations.get(0).getStationId();
            Station stationByNo = palletTypeService.getStationByNo(stationId);
            log_station = stationByNo.getStationNoL1();
        }
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getJQRDMKeyFieldsMap();
        keyFieldsMap.put("MODULE", "托盘记录");
        Map<String, String> map1 = new LinkedHashMap<>();
        //联表查询
        // “托盘位置配置表”、
        // “托盘基础信息表”、
        // “托盘已码放工件信息表
        // ”获取
        // 当前托盘的就绪状态、
        // 已码放工件数量、
        // 预码放工件数量。
        List<Map<String, Object>> mapList = palletPositionService.getInitPalletInfo(pallet_id);
        if (!mapList.isEmpty()) {
            Map<String, Object> map = mapList.get(0);
            //0未就绪，1已就绪，2待更换（插入待更换表中），
            // 3更换中（发送成功），4发送更换报文失败，5需更换
            // （父托盘有多个子托盘时，某一子托盘需要更换但是其它子托盘还未达到更换条件时，
            // 设置该子托盘状态为“5需更换”；如果其它子托盘状态已经为“5需更换”则立即更换，设置父托盘状态为“2待更换”）
            Integer status = StringUtils.getIntegerValue(map.get("status"));
            Integer palletized_qty = StringUtils.getIntegerValue(map.get("palletized_qty"));
            Integer pre_palletized_qty = StringUtils.getIntegerValue(map.get("pre_palletized_qty"));
            // 当就绪状态为已就绪且当前托盘已预码放工件（托盘预码放工件数量大于已码放工件数量）时，
            // 不允许更换托盘给出提示“当前托盘正在使用，不允许更换托盘。”，
            if (status == 1 && palletized_qty < pre_palletized_qty) {
                map1.put("message", "当前托盘正在使用，不允许更换托盘。");
            }
            // 或者当就绪状态为已就绪且为空托盘（已码放数量和预码放数量都为0）时，不允许更换托盘给出提示“空托盘无需更换。”。
         /*   if (status == 1 && (palletized_qty.equals(pre_palletized_qty)) && pre_palletized_qty == 0) {
                map1.put("message", "空托盘无需更换");
            }*/
          /*  if (status!=1){
                map1.put("message","当前托盘未就绪，不能进行更换托盘。");
            }*/
            keyFieldsMap.put("PALLET_POSITION_NO", map.get("pallet_position_no") + "," + map.get("pallet_short_name"));
            keyFieldsMap.put("PALLET_NO", map.get("pallet_no"));
        }
        logger.info(logService.formatMap("人工点击【初始化托盘】按钮", log_station, keyFieldsMap));
        return map1;
    }

    @RequestMapping("/getInitPalletInfo.do")
    @ResponseBody
    public Map<String, String> getInitPalletInfo(@RequestBody String pallet_id) {
        String log_station = "";
        List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(pallet_id);
        if (!stationPalletRelations.isEmpty()) {
            String stationId = stationPalletRelations.get(0).getStationId();
            Station stationByNo = palletTypeService.getStationByNo(stationId);
            log_station = stationByNo.getStationNoL1();
        }
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getJQRDMKeyFieldsMap();
        Map<String, String> map1 = new LinkedHashMap<>();
        //联表查询
        // “托盘位置配置表”、
        // “托盘基础信息表”、
        // “托盘已码放工件信息表
        // ”获取
        // 当前托盘的就绪状态、
        // 已码放工件数量、
        // 预码放工件数量。
        List<Map<String, Object>> mapList = palletPositionService.getInitPalletInfo(pallet_id);
        if (!mapList.isEmpty()) {
            Map<String, Object> map = mapList.get(0);
            //0未就绪，1已就绪，2待更换（插入待更换表中），
            // 3更换中（发送成功），4发送更换报文失败，5需更换
            // （父托盘有多个子托盘时，某一子托盘需要更换但是其它子托盘还未达到更换条件时，
            // 设置该子托盘状态为“5需更换”；如果其它子托盘状态已经为“5需更换”则立即更换，设置父托盘状态为“2待更换”）
            Integer status = StringUtils.getIntegerValue(map.get("status"));
            Integer palletized_qty = StringUtils.getIntegerValue(map.get("palletized_qty"));
            Integer pre_palletized_qty = StringUtils.getIntegerValue(map.get("pre_palletized_qty"));
            // 当就绪状态为已就绪且当前托盘已预码放工件（托盘预码放工件数量大于已码放工件数量）时，
            // 不允许更换托盘给出提示“当前托盘正在使用，不允许更换托盘。”，
            if (status == 1 && palletized_qty < pre_palletized_qty) {
                map1.put("message", "当前托盘正在使用，不允许更换托盘。");
            }
            // 或者当就绪状态为已就绪且为空托盘（已码放数量和预码放数量都为0）时，不允许更换托盘给出提示“空托盘无需更换。”。
            if (status == 1 && (palletized_qty.equals(pre_palletized_qty)) && pre_palletized_qty == 0) {
                map1.put("message", "空托盘无需更换");
            }
            if (status != 1) {
                map1.put("message", "当前托盘未就绪，不能进行更换托盘。");
            }
            keyFieldsMap.put("PALLET_POSITION_NO", map.get("pallet_position_no"));
            keyFieldsMap.put("PALLET_NO", map.get("pallet_no"));
        }
        if (log_station.isEmpty()) {
            log_station = "A21000";
        }
        logger.info(logService.formatMap("人工点击【更换托盘】按钮", log_station, keyFieldsMap));
        return map1;
    }

    @RequestMapping("/estimateIsCoerceReportWork.do")
    @ResponseBody
    public String estimateIsCoerceReportWork(@RequestBody String station_id) {
        boolean isSendFinishFile = receiveTaskService.estimateStation(station_id);
        if (!isSendFinishFile) {
            return "1";
        }
        return "0";
    }

    /**
     * 强制报工
     *
     * @param station_id
     * @return
     */
    @RequestMapping("/forcedEndOfWorkReporting.do")
    @ResponseBody
    public String forcedEndOfWorkReporting(@RequestBody String station_id) {
        Station secondLayerStation = stationPalletRelationService.getStationByNo(station_id);
        String logStationNo = secondLayerStation.getStationNoL1();
        String logMsg = "人工点击【强制报工】按钮";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String stationShortName = stationsService.getStationByNo(station_id).getStationShortName();
        keyFieldsMap.put("STATION_NO2", station_id + ", " + stationShortName);


        List<Tasks> tasksList = receiveTaskService.getByStationNoAndStatus(station_id, 1);
        Tasks nowTask = null;
        if (!tasksList.isEmpty()) {
            nowTask = tasksList.get(0);

            // 2024/3/21调整 判断是否点击过强制结束，如果没有点击过，则做拦截处理。如果生产任务的“钢板就位报文文件名”不为空，则提示“请先点击强制结束钢板分拣”。
            if(StringUtils.isNotEmpty(nowTask.getStart_soring_filename())){
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("status", -1);
                linkedHashMap.put("message", "请先点击强制结束钢板分拣。");
                return JSONUtil.getJson(linkedHashMap);
            }

            List<StationRunStatus> list = stationRunStatusService.findListByField("parent_id", station_id);
            int count = 0;
            for (StationRunStatus stationRunStatus : list) {
                int safetyMarkStatus = stationRunStatus.getSafety_mark_status();
                if (safetyMarkStatus != 1){
                    count++;

                }
            }
            if (count == list.size()){
                Object redisValue = redisService.get("iicpWeb:"+station_id+":underPlanningCount");
                int underPlanningCount = redisValue==null?0:(int)redisValue;
                if(underPlanningCount>0){
                    throw new BusinessException("code", "系统正在对托盘进行规划，请耐心等待。在此过程中，请暂时不要点击强制报工按钮，待规划完成后即可操作。");
                }
            }

            if (tasksList.size() > 1) {
                StringBuilder task_no = new StringBuilder();
                for (int i = 0; i < tasksList.size(); i++) {
                    Tasks tasks = tasksList.get(i);

                    String sub_task_no = tasks.getTask_no();
                    if (!task_no.toString().isEmpty() && !sub_task_no.isEmpty()) {
                        task_no.append(" ,").append(sub_task_no);
                    } else {
                        task_no.append(sub_task_no);
                    }
                }
                keyFieldsMap.put("TASK_NO", task_no.toString());
            } else {
                Tasks tasks = tasksList.get(0);
                String task_no = tasks.getTask_no();
                keyFieldsMap.put("TASK_NO", task_no);
            }
            keyFieldsMap.put("CASING_MODEL", tasksList.get(0).getCasing_model());
            for (Tasks tasks : tasksList) {
                //④　修改“分拣结果工位记录表”中结束时间为当前时间。
                sortingResultStationsService.updateEndTime(tasks.getTask_no(), station_id);
                tasks.setReport_status(1);

                //TODO:由于需要考虑强制结束任务或暂停任务发送finish文件之后不接收安全标志文件直接点击强制报工按钮的情况这里需要把强制结束状态或暂停任务状态改成2已在听或已结束
                if (tasks.getForce_finish_status() == 1) {
                    tasks.setForce_finish_status(2);
                }
                if (tasks.getPause_status() == 1) {
                    tasks.setPause_status(2);
                }
                receiveTaskService.update(tasks);

            }
        }

        String sql = "select task_no,casing_model,sort_number from got_position_not_return_result ";
        List<Map<String, Object>> mapList =  sortingResultStationsService.findListBySql(sql, null);
        Map<String, Object> mapTemp = new HashMap<String,Object>();
        for (Map<String, Object> map:mapList){
            mapTemp.put(StringUtils.getStringValue(map.get("task_no"))+"_"+StringUtils.getStringValue(map.get("casing_model"))+"_"+StringUtils.getStringValue(map.get("sort_number")),null);
        }
        /**
         * 强制报工更新结果表分拣开始时间 和 分拣结束时间
         */
        if (tasksList != null && tasksList.size() > 0) {
            for (Tasks tasks : tasksList) {
                //②　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
                // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的修改为99（强制结束）。
                List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(tasks.getTask_no(), station_id, -1);
                //④　根据任务号和停靠位从“已请求托盘位置未返回码盘结果表”查询数据。
                sortingResultPartsList.forEach(sortingResultPart -> {
                    if(!mapTemp.containsKey(tasks.getTask_no()+"_"+tasks.getCasing_model()+"_"+sortingResultPart.getSort_number())){
                        sortingResultPart.setSorted_state(99);
                        Date startTime = sortingResultPart.getStart_time();
                        Date endTime = new Date();
                        if (startTime == null) {
                            sortingResultPart.setStart_time(endTime);
                        }
                        sortingResultPart.setEnd_time(endTime);
                        sortingResultPartsService.save(sortingResultPart);
                    }
                });
            }
        }
        Set<String> detailPalletOrStationL3 = new HashSet<>();
        boolean hasPallet = true;
        List<GotPositionNotReturnResult> gotList = new ArrayList<>();
        if(nowTask != null){
            gotList = gotPositionNotReturnResultService.findByTaskNumberAndStation2(nowTask.getTask_no(), station_id);
        }else {
            gotList = gotPositionNotReturnResultService.findListByField("station_no2", station_id);
        }
        for (GotPositionNotReturnResult gotPositionNotReturnResult : gotList) {
            String palletPositionNo = gotPositionNotReturnResult.getPallet_position_no();
            String palletNo = gotPositionNotReturnResult.getPallet_no();
            String stationNo3 = gotPositionNotReturnResult.getStation_no3();
            if (StringUtils.isNotEmpty(palletPositionNo)) {
                detailPalletOrStationL3.add(palletPositionNo+"（"+palletNo+"）");
            } else {
                hasPallet = false;
                detailPalletOrStationL3.add(stationNo3);
            }
        }
        if (!gotList.isEmpty()){
            String detailPalletOrStationL3Str = detailPalletOrStationL3.stream().collect(Collectors.joining(", "));
            logMsg+="，托盘已码放数量≠预码放数量，当前停靠位无法强制报工";
            keyFieldsMap.put("DETAIL","请耐心等待，工件码放完成后，自动发送结束信号。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。"
                    +"涉及到的"+(hasPallet?"托盘":"三级工位")+"："+detailPalletOrStationL3Str);
        }

        logger.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));

        //TODO:太重步进逻辑中需要再桁架分拣2工位考虑1工位是否需要一起步进
        startSortTaskService.isTriggerStep(station_id);


        Map<String, Object> map = receiveTaskService.forcedEndOfWorkReporting(station_id);
        /*if ("0".equals(StringUtils.getStringValue(map.get("status")))) {
             coerceReportWork(station_id);
        }*/
        return JSONUtil.getJson(map);
    }

    /**
     * 钢板打码强制报工
     * @param station_id
     * @return
     */
    @RequestMapping("/forcedEndOfWorkReportingCode.do")
    @ResponseBody
    public String forcedEndOfWorkReportingCode(@RequestBody String station_id) {
        stationsService.forcedEndOfWorkReportingCode(station_id,1);

        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put("status", "0");
        map.put("message", "强制报工成功");

        return JSONUtil.getJson(map);
    }


    @RequestMapping("/queryStationName.do")
    @ResponseBody
    public Map<String, String> queryStationName(@RequestBody String station_name) {//传入一级工位名称
        Map<String, String> stationNameList = stationsService.queryStationName(station_name);
        return stationNameList;
    }


    /**
     * 来料托盘信息
     *
     * @param stationNo3
     * @return
     */
    @RequestMapping("/queryInfo.do")
    @ResponseBody
    public List<Map<String, Object>> queryInfo(@RequestBody String stationNo3) {
        List<Map<String, Object>> mapList = trayTasksService.queryInfo(stationNo3);
        return mapList;
    }

    /**
     * 	拉走托盘按钮。
     *
     * @param source_pallet_no
     * @return
     */
    @RequestMapping("/takenAway.do")
    @ResponseBody
    public boolean takenAway(@RequestBody String source_pallet_no) {
        String logStationNo = "XTJK";
        HashMap<String, Object> keyFieldMaps = new HashMap<>();
        TaskSourcePallets taskSourcePallets = taskSourcePalletsService.findByField("source_pallet_no", source_pallet_no);
        if (taskSourcePallets != null) {
            String station_no3 = taskSourcePallets.getStation_no3();
            Station station = stationsService.getStationByNo(station_no3);
            if (station != null) {
                logStationNo = station.getStationNoL1();
                keyFieldMaps.put("STATION_NO3", station_no3 + "," + station.getStationShortName());
            }
            String task_no = StringUtils.getStringValue(taskSourcePallets.getTask_no());
            Integer source_pallet_status = taskSourcePallets.getSource_pallet_status();
            String sourcePalletNo = taskSourcePallets.getSource_pallet_no();
            keyFieldMaps.put("PALLET_POSITION_NO", taskSourcePallets.getSource_pallet_position_no());
            keyFieldMaps.put("PALLET_NO", sourcePalletNo);
            keyFieldMaps.put("CCS_PALLET_NO",taskSourcePallets.getSource_ccs_pallet_no());
            keyFieldMaps.put("PALLET_USAGE", "来料托盘");
            PalletBasic palletBasic = palletBasicService.findByField("pallet_no", source_pallet_no);
            if (palletBasic != null) {
                PalletType palletType = palletTypeService.findByField("id", palletBasic.getPallet_type_id());
                keyFieldMaps.put("PALLET_SIZE_TYPE", palletType.getSize_type_name());
            }

            if (source_pallet_status == 0 && ("".equals(task_no) || task_no == null)) {
                logger.info(logService.formatMap("点击【拉走来料托盘】，已申请拉走来料托盘", logStationNo, keyFieldMaps));
                //调用“ATS申请拉走托盘接口”
                requestTakeAwayPalletService.requestTakeAwayPallet(sourcePalletNo, null);
                return true;
            } else {
                logger.error(logService.formatMap("点击【拉走来料托盘】，托盘使用中", logStationNo, keyFieldMaps));
                return false;
            }
        }
        return false;
    }

    /**
     * 目标托盘信息
     *
     * @param stationNo3
     * @return
     */
    @RequestMapping("/queryInfo2.do")
    @ResponseBody
    public List<Map<String, Object>> queryInfo2(@RequestBody String stationNo3) {
        List<Map<String, Object>> mapList = trayTasksService.queryInfo2(stationNo3);
        return mapList;
    }

    /**
     * 验证是否显示按钮
     * @return
     */
    @RequestMapping("/confirmResultButShow.do")
    @ResponseBody
    public boolean confirmResultButShow(@RequestBody JSONObject jsonObject) {
        boolean isShow = false;
        String task_no = jsonObject.getString("task_no");
        String station_no3 = jsonObject.getString("station_no3");
        MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.queryByTaskNoAndStationNo3(null, station_no3);
        if (matchingPartRealtimes != null){
            isShow = true;
        }
        return isShow;
    }

    /**
     * 查询数据
     * @return
     */
    @RequestMapping("/queryCodingPart.do")
    @ResponseBody
    public String queryCodingPart(@RequestBody QueryCondition condition) {
        Page<Map<String, Object>> mapPage = matchingPartRealtimesService.queryCodingPart(condition);
        return mapPage.toJson();
    }

    @RequestMapping("/codingDisk.do")
    @ResponseBody
    public void codingDisk(@RequestBody JSONObject data) {
        JSONArray jsonArray = data.getJSONArray("data");
        for (int i = 0; i < jsonArray.size(); i++) {
            HashMap<String, Object> keyFieldMaps = new HashMap<>();
            JSONObject jsonObject = JSONObject.parseObject(JSON.toJSONString(jsonArray.get(i)));
            String task_no = jsonObject.getString("task_no");
            keyFieldMaps.put("TASK_NO",task_no);
            int sortNumber = jsonObject.getIntValue("sort_number");
            keyFieldMaps.put("SORT_NUMBER", sortNumber);
            keyFieldMaps.put("PART_MODEL",jsonObject.getString("part_model"));
            keyFieldMaps.put("SIZE_TYPE_NO",jsonObject.getString("size_type_name"));
            String sourcePalletPositionNo = jsonObject.getString("source_pallet_position_no");
            PalletPosition sourcePalletPosition = palletPositionService.findByField("pallet_position_no", sourcePalletPositionNo);
            if (sourcePalletPosition != null){
                keyFieldMaps.put("SOURCE_PALLET_POSITION_NO", sourcePalletPositionNo+","+sourcePalletPosition.getPallet_short_name());
            }
            String targetPalletPositionNo = jsonObject.getString("target_pallet_position_no");
            PalletPosition targetPalletPosition = palletPositionService.findByField("pallet_position_no", targetPalletPositionNo);
            if (targetPalletPosition != null){
                keyFieldMaps.put("PALLET_POSITION_NO", targetPalletPositionNo+","+targetPalletPosition.getPallet_short_name());
                TaskTargetPallets taskTargetPallets1 = taskTargetPalletsService.findByField("target_pallet_position_no", targetPalletPositionNo == null ? "" : targetPalletPositionNo);
                if (taskTargetPallets1 != null){
                    keyFieldMaps.put("PALLET_NO", taskTargetPallets1.getTarget_pallet_no());
                    keyFieldMaps.put("CCS_PALLET_NO", taskTargetPallets1.getTarget_ccs_pallet_no());
                }

            }

            String logStationNo = "XTJK";
            Integer type = data.getInteger("type");
            String mes = "人工点击【码盘成功】按钮";
            if (type == 2){
                mes = "人工点击【码盘失败】按钮";
            }
            String station_no3 = jsonObject.getString("station_no3");
            if (StringUtils.isNotEmpty(station_no3)){
                Station stationByNo = stationsService.getStationByNo(station_no3);
                if (stationByNo != null){
                    logStationNo = stationByNo.getStationNoL1();
                    keyFieldMaps.put("STATION_NO3", station_no3 + "," + stationByNo.getStationShortName());
                    Station station2 = stationsService.getStationByNo(stationByNo.getParentId());
                    keyFieldMaps.put("STATION_NO2",stationByNo.getParentId()+","+station2.getStationShortName());
                }
            }
            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", sourcePalletPositionNo == null ? "" : sourcePalletPositionNo);

            if (StringUtils.isNotEmpty(station_no3) && palletPosition != null) {//如果此if没有进去，则会根据station_no3和sort_number在后面有一个if中进行查询，若还无法查到，则无法提供相关关键字。
                TaskSourcePallets taskSourcePallets = taskSourcePalletsService.queryByStationAndStatus(station_no3, 1);
                if (taskSourcePallets != null) {
                    PalletPosition position = palletPositionService.findByField("pallet_position_no", taskSourcePallets.getSource_pallet_position_no());
                    keyFieldMaps.put("SOURCE_PALLET_NO", taskSourcePallets.getSource_pallet_no());
                    keyFieldMaps.put("SOURCE_CCS_PALLET_NO", taskSourcePallets.getSource_ccs_pallet_no());
                    keyFieldMaps.put("SOURCE_PALLET_POSITION_NO", taskSourcePallets.getSource_pallet_position_no() + "," + position.getPallet_short_name());

                }
            }

            String id = jsonObject.getString("id");
            MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.findByID(id);
            Integer layerNumber = matchingPartRealtimes.getLayer_number();
            Tasks task = receiveTaskService.findByField("id", task_no);
            keyFieldMaps.put("TASK_TYPE",task.getTask_type()==1?"配盘":"合盘");
            String structureModel = task.getStructure_model();
            if(StringUtils.isNotEmpty(structureModel)){
                StructureParts structureParts = structurePartsService.findByField("structure_model", structureModel);
                int casingForm = structureParts.getCasing_form();
                String casing_model = "";
                if (casingForm == 1){
                    casing_model = structureParts.getStructure_model() + "$$00";
                }else if (casingForm == 2){
                    String layerNumberStr = StringUtils.getStringValue(layerNumber);
                    if (layerNumber < 10){
                        layerNumberStr = "0"+layerNumberStr;
                    }
                    casing_model = structureParts.getStructure_model() + "$$" + layerNumberStr;
                }
                keyFieldMaps.put("CASING_MODEL",casing_model);
            }
            int status = matchingPartRealtimes.getStatus();
            if (type == 2){
                keyFieldMaps.put("SORTED_STATE",dictionaryService.replace("sorted_state","4"));
            }else {
                keyFieldMaps.put("SORTED_STATE",dictionaryService.replace("sorted_state","5"));
            }
            String part_model = jsonObject.getString("part_model");
            Integer sort_no = jsonObject.getInteger("sort_number");
            String pallet_position_no = targetPalletPositionNo;
            String pallet_post_stack_part_id = "";
            String pallet_no = jsonObject.getString("target_pallet_no");
            String plain_code_content = jsonObject.getString("plain_code_content");//明码
            String graph_code_content = jsonObject.getString("graph_code_content");//图形吗
            String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_no,keyFieldMaps,"");
            keyFieldMaps.put("MODULE", "托盘记录");
            keyFieldMaps.put("PALLET_DETAIL", palletDetailStr);
            keyFieldMaps.put("ACTION_VIEW_PALLET_PART", 1);
            keyFieldMaps.put("PALLET_NO",keyFieldMaps.remove("PALLET_NO"));
            if (matchingPartRealtimes != null){
                pallet_post_stack_part_id = matchingPartRealtimes.getPallet_post_stack_part_id();
                PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(pallet_post_stack_part_id);
                String partPositionNo = "";
                if(palletPostStackPart != null){
                    partPositionNo = palletPostStackPart.getPart_position_no()+"";
                }
                String palletPartStr = palletPositionService.getPalletPart(pallet_position_no,partPositionNo,"",0);
                keyFieldMaps.put("PALLET_PART", palletPartStr);
            }else {
                logger.debug(logService.formatMap("id为:"+id+",配盘合盘实时表中不存在该条数据",logStationNo,null,keyFieldMaps));
                throw new BusinessException("code","配盘合盘实时表中不存在该条数据");
            }
            logger.info(logService.formatMap(mes,logStationNo,null,keyFieldMaps));
            Date date = new Date();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            String time = simpleDateFormat.format(date);
            String fileName = time+"_"+station_no3+"_saveMatchingResult.json";
            keyFieldMaps.put("FILE",mes);

            //a.	组织JSONObject对象。
            JSONObject sendJsonObject = new JSONObject();
            sendJsonObject.put("station_no3",station_no3);
            sendJsonObject.put("detection_time",time);
            sendJsonObject.put("part_model",part_model);
            sendJsonObject.put("sort_number",sort_no);
            if(StringUtils.isNotEmpty(graph_code_content)){
                sendJsonObject.put("code_content",graph_code_content);
            }else {
                sendJsonObject.put("code_content",plain_code_content);
            }

            sendJsonObject.put("pallet_position_no",pallet_position_no);
            sendJsonObject.put("pallet_post_stack_part_id",pallet_post_stack_part_id);
            sendJsonObject.put("pallet_no",pallet_no);
            if (type == 2){
                sendJsonObject.put("sorted_status",4);
            }else {
                sendJsonObject.put("sorted_status",5);
            }

            sendJsonObject.put("is_sorted_finished",0);
            sendJsonObject.put("palcement_direction",0);

            //b.	取得文件名称。文件名称为“{yyyyMMddHHmmssSSS}_{机器人或桁架工位号}_saveMatchingResult.json”。
            // 其中{yyyyMMddHHmmssSSS}为系统当前时间（与上面组织报文中的detection_time值一致）；{机器人或桁架工位号}为当前三级工位编号。
            //c.	根据组织报文和文件名称，调用与视觉系统接口“保存工件配盘/合盘结果”的入口方法saveMatchingResult。
            matchingResultService.saveMatchingResult(sendJsonObject,mes);
        }
    }

    /**
     * 一键呼叫空托盘
     * @param type station:按照1/2/3级工位获取托盘位置，pallet_positions:按照托盘位置编号获取
     * @param data 工位编号 或者 逗号分隔的托盘位置编号
     * @return
     */
    @RequestMapping("/callEmptyPallet/{type}.do")
    @ResponseBody
    public Integer callEmptyPallet(@PathVariable("type")String type,@RequestBody String data) {
        List<String> needChangePostionNoList = changePalletService.isNeedChangePallet(type,data);
        if (needChangePostionNoList != null && needChangePostionNoList.size() > 0) {
            for (String s : needChangePostionNoList) {
                changePalletService.changePalletReport(s,"2");
            }
        }
        return 1;
    }


    /**
     * 强制结束密码验证
     */
    @RequestMapping(value = "/passwordValidation.do")
    @ResponseBody
    public boolean getCodingInformation(@RequestBody String password) {
        String initialize_pallet_password = SysConfig.getString("initialize_pallet_password");
        return initialize_pallet_password.equals(password) ? true : false;
    }


    /**
     * 工位的托盘位置管理 点击【批量禁用】按钮
     *
     * @param pallet_position_ids 托盘位置编号
     */
    @RequestMapping("/batchDisable/{pallet_state}.do")
    @ResponseBody
    public void batchDisable(@RequestBody String pallet_position_ids, @PathVariable("pallet_state") String pallet_state) {
        String noDisablePallets = "";
        String[] pallet_position_idss = pallet_position_ids.split(",");
        for (String pallet_position_id : pallet_position_idss) {
            if (pallet_state.equals("1")) {
                changePalletPositionStatus(pallet_position_id, "1");
            }else {
                changePalletPositionStatus(pallet_position_id, "0");
            }
        }
    }


    /**
     *
     *
     * @param pallet_position_ids 托盘位置编号
     */
    @RequestMapping("/checkingPallet.do")
    @ResponseBody
    public List<Map<String, Object>> checkingPallet(@RequestBody String pallet_position_ids) {
        return stationsService.changePalletPositionStatus(pallet_position_ids);
    }

    /**
     * 获取配盘或合盘的一级工位
     * @return
     */
    @RequestMapping("/queryStationNosList.do")
    @ResponseBody
    public List queryStationNosList(@RequestBody String station_no){
        List<Map<String, Object>> matchingCombiningStationList = new ArrayList<>();
        List<Station> stations = stationsService.cloudStations(1, null,null, 1);
        for (Station station : stations) {
            HashMap<String, Object> map = new HashMap<>();
            String stationNo = station.getStationNo();
            String stationName = station.getStationName();
            boolean isMatchingCombiningType = station.getIsMatchingCombiningType();
            if (!station_no.equals(stationNo)){
                if (isMatchingCombiningType){
                    map.put("stationNo", stationNo);
                    map.put("stationName", stationName+"("+stationNo+")");
                    map.put("stationNoValue", stationNo);
                    matchingCombiningStationList.add(map);
                }
            }
        }
        return matchingCombiningStationList;
    }

    /**
     * 获取当前托盘是否虚拟托盘
     *
     * @param palletPositionId
     * @return
     */
    @RequestMapping("/findIsVirtual.do")
    @ResponseBody
    public Integer findIsVirtual(@RequestBody String palletPositionId) {
        PalletPosition palletPosition = palletPositionService.findByID(palletPositionId);
        String pallet_type_id = palletPosition.getPallet_type_id();
        PalletType palletType = palletTypeService.findByID(pallet_type_id);
        return palletType.getIs_virtual();
    }
    /**
     * 根据托盘位置编号查看数据库是否存在该编号的数据查询
     *
     * @return
     */
    @RequestMapping("/getPermissions.do")
    @ResponseBody
    public String getPermissions() {
        Boolean coding = stationsService.getPermissions().getBoolean("coding");
        return JSONUtil.getJson(coding);
    }

    /**
     * 三级工位发送文件路径测试通讯
     * @param station
     * @return
     */
    @RequestMapping("/testCommunication.do")
    @ResponseBody
    public String testCommunication(@RequestBody Station station) {
        String stationShortName = station.getStationShortName();
        String visionShareFolder = station.getVisionShareFolder();
        String path = "";//访问文件路径
        if(visionShareFolder.indexOf("{")>0){
            path = visionShareFolder.substring(0,visionShareFolder.indexOf("{"))+stationShortName;
        }else{
            path = visionShareFolder;
        }
        String text = "测试写入成功";
        return stationsService.testCommunication(path+"\\",text);
    }

    /**
     * 测试模板通讯
     * @param station
     * @return
     */
    @RequestMapping("/testTempCommunication.do")
    @ResponseBody
    public String testTempCommunication(@RequestBody Station station) {
        Map<String, Object> map = new HashMap<String, Object>();
        String visionTemplatesShareFolders = station.getVisionTemplatesShareFolders();
        if(StringUtils.isNotEmpty(visionTemplatesShareFolders)){
            String text = "测试写入成功";
            String paths[] = visionTemplatesShareFolders.split(",");
            String errPath = "";
            for(int i=0;i<paths.length;i++){
                String str[] = paths[i].split("=");
                if(str.length>1){
                    String path = str[1];//访问文件路径
                    String sendResult = stationsService.testCommunication(path+"\\",text);
                    JSONObject jsonObject = JSONObject.parseObject(sendResult);
                    if(1 == jsonObject.getInteger("code")){
                        errPath+="\n"+jsonObject.getString("errMessage");
                        map.put("code", 1);
                        if(i+1==paths.length){
                            errPath=" 测试通讯失败"+errPath;
                            map.put("message", errPath);
                        }
                    }
                }
            }
        }
        return JSONUtil.getJson(map);
    }



}
