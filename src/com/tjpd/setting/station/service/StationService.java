package com.tjpd.setting.station.service;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.param.data_interface.service.DataInterfaceParamService;
import com.tjpd.setting.param.system.service.ParamsService;
import com.tjpd.setting.station.dao.StationDao;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.system.GlobalLock;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class StationService extends BaseService<Station> {
    private final static Logger logger = LoggerFactory.getLogger(StationService.class);
    private LogService logService = new LogService();

    @Autowired
    private StationDao stationsDao;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private SortingStrategy sortingStrategy;
    @Autowired
    private DetectionResultService detectionResultService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private PLCConfigMainService pLCConfigMainService;
    @Autowired
    private ParamsService paramsService;
    @Autowired
    private DataInterfaceParamService dataInterfaceParamService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;


    @Override
    public BaseDao<Station> getDao() {
        return stationsDao;
    }

    public List<Map<String, Object>> findLevelOneStation() {
        List<Map<String, Object>> stationsList = stationsDao.findLevelOneStation();
        StringBuilder station_no;
        for (Map<String, Object> map : stationsList) {
            //去除工位的产线，方便前端使用
            station_no = new StringBuilder(StringUtils.getStringValue(map.get("station_no"))).deleteCharAt(0);
            map.put("station_no", station_no.toString());
        }
        return stationsList;
    }

    public List<Map<String, Object>> findRealStations(String levelOneStation) {
        return stationsDao.findRealStations(levelOneStation);
    }

    public String getEditParams(String stationLevel) {
        JSONObject returnObj = new JSONObject();
        String sql = "select id, station_name from stations ";
        List<Map<String, Object>> parent_staion = findListBySql(sql, null);
        returnObj.put("parent_staion", parent_staion);
        List<Map<String, String>> station_type_temp = dictionaryService.findByParentCode("station_type");
        List<Map<String, String>> station_type = new ArrayList<>();
        for (Map<String, String> map : station_type_temp) {
            if (map.get("code").toString().substring(0, 1).equals(stationLevel)) {
                station_type.add(map);
            }
        }
        returnObj.put("station_type", station_type);
        return JSONUtil.getJson(returnObj);
    }

    public String getDicData() {
        JSONObject returnObj = new JSONObject();
        returnObj.put("station_type", DictionaryCacheService.getMapByGroup("station_type"));
        returnObj.put("status", DictionaryCacheService.getMapByGroup("standard_status"));
        returnObj.put("origin_position", DictionaryCacheService.getMapByGroup("origin_position"));
        returnObj.put("yes_or_no", DictionaryCacheService.getMapByGroup("yes_or_no"));
        returnObj.put("sorting_strategy", DictionaryCacheService.getMapByGroup("sorting_strategy"));
        returnObj.put("virtual_pallet_stop_mode", DictionaryCacheService.getMapByGroup("virtual_pallet_stop_mode"));
        return JSONUtil.getJson(returnObj);
    }

    public String saveStation(Station station, List<Station> stations3Temps, Integer originPositionOld) {
        List<Station> other = null;
        Integer virtualPalletStopMode = station.getVirtualPalletStopMode();
        if (station.isNew()) {
            other = findAll("from Station where stationNo='" + station.getStationNo() + "'");
        } else {
            other = findAll("from Station where id!='" + station.getId() + "' and stationNo='" + station.getStationNo() + "'");
        }
        if (other.size() > 0) {
            throw new BusinessException("code", "工位编号重复,请重新填写。");
        }
        String stackStationNo = station.getStackStationNo();
        if (StringUtils.isNotEmpty(stackStationNo)) {
            other = findAll("from Station where stationNo = '" + stackStationNo + "' and (stationType = 1401 or stationType = 1501 or stationType = 1502)");
            if (other.size() == 0) {
                throw new BusinessException("code", "配置的\"码盘工位编号\"不存在对应的工位。");
            }
        }
        if (station.isNew()) {
            station.setId(station.getStationNo());
            create(station);
        } else {
            update(station);
            String logStation = "XTJK";
            for (Station s3temp : stations3Temps) {
                Station s3 = findByID(s3temp.getId());
                if (s3.getCenterReachLeft() != 0 || s3.getCenterReachRight() != 0 || s3.getCenterReachTop() != 0 || s3.getCenterReachBottom() != 0) {
                    try {
                        double[] doubles0 = returnPartService.coordConvert2(s3.getCenterReachLeft(), s3.getCenterReachTop(), station.getSteelLength(), station.getSteelWidth(), originPositionOld);
                        double[] doubles1 = returnPartService.coordConvert(doubles0[0], doubles0[1], station.getSteelLength(), station.getSteelWidth(), station.getOriginPosition(), 0, virtualPalletStopMode);
                        s3.setCenterReachLeft(doubles1[0]);
                        s3.setCenterReachTop(doubles1[1]);
                        logger.warn(logService.formatDetail("坐标转换", logStation, "工位管理", "【端拾器中心点可达左侧X坐标、端拾器中心点可达上方Y坐标】从" + s3.getCenterReachLeft() + "、" + s3.getCenterReachTop() + "转换为" + doubles1[0] + "、" + doubles1[1]));
                    } catch (Exception e) {
                        logger.error(logService.formatDetail("坐标转换", logStation, "工位管理",
                                "为【端拾器中心点可达左侧X坐标、端拾器中心点可达上方Y坐标】坐标转换时出错"));
                    }
                    try {
                        double[] doubles0 = returnPartService.coordConvert2(s3.getCenterReachRight(), s3.getCenterReachBottom(), station.getSteelLength(), station.getSteelWidth(), originPositionOld);
                        double[] doubles2 = returnPartService.coordConvert(doubles0[0], doubles0[1], station.getSteelLength(), station.getSteelWidth(), station.getOriginPosition(), 0, virtualPalletStopMode);
                        s3.setCenterReachRight(doubles2[0]);
                        s3.setCenterReachBottom(doubles2[1]);
                        logger.warn(logService.formatDetail("坐标转换", logStation, "工位管理", "【端拾器中心点可达右侧X坐标、端拾器中心点可达下方Y坐标】从" + s3.getCenterReachRight() + "、" + s3.getCenterReachBottom() + "转换为" + doubles2[0] + "、" + doubles2[1]));
                    } catch (Exception e) {
                        logger.error(logService.formatDetail("坐标转换", logStation, "工位管理",
                                "为【端拾器中心点可达右侧X坐标、端拾器中心点可达下方Y坐标】坐标转换时出错"));
                    }
                }
                if (s3.getEdgeReachLeft() != 0 || s3.getEdgeReachRight() != 0) {
                    try {
                        double[] doubles0 = returnPartService.coordConvert2(s3.getEdgeReachLeft(), s3.getEdgeReachTop(), station.getSteelLength(), station.getSteelWidth(), originPositionOld);
                        double[] doubles1 = returnPartService.coordConvert(doubles0[0], doubles0[1], station.getSteelLength(), station.getSteelWidth(), station.getOriginPosition(), 0, virtualPalletStopMode);
                        s3.setEdgeReachLeft(doubles1[0]);
                        s3.setEdgeReachTop(doubles1[1]);
                        logger.warn(logService.formatDetail("坐标转换", logStation, "工位管理", "【端拾器边缘可达左侧X坐标、端拾器边缘可达上方Y坐标】从" + s3.getEdgeReachLeft() + "、" + s3.getEdgeReachTop() + "转换为" + doubles1[0] + "、" + doubles1[1]));
                    } catch (Exception e) {
                        logger.error(logService.formatDetail("坐标转换", logStation, "工位管理",
                                "为【端拾器边缘可达左侧X坐标、端拾器边缘可达上方Y坐标】坐标转换时出错"));
                    }
                    try {
                        double[] doubles0 = returnPartService.coordConvert2(s3.getEdgeReachRight(), s3.getEdgeReachBottom(), station.getSteelLength(), station.getSteelWidth(), originPositionOld);
                        double[] doubles2 = returnPartService.coordConvert(doubles0[0], doubles0[1], station.getSteelLength(), station.getSteelWidth(), station.getOriginPosition(), 0, virtualPalletStopMode);
                        s3.setEdgeReachRight(doubles2[0]);
                        s3.setEdgeReachBottom(doubles2[1]);
                        logger.warn(logService.formatDetail("坐标转换", logStation, "工位管理", "【端拾器边缘可达右侧X坐标、端拾器边缘可达下方Y坐标】从" + s3.getEdgeReachRight() + "、" + s3.getEdgeReachBottom() + "转换为" + doubles2[0] + "、" + doubles2[1]));
                    } catch (Exception e) {
                        logger.error(logService.formatDetail("坐标转换", logStation, "工位管理",
                                "为【端拾器边缘可达右侧X坐标、端拾器边缘可达下方Y坐标】坐标转换时出错"));
                    }
                }
                save(s3);
                s3temp.setVersion(s3.getVersion() + 1);
            }
        }
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("code", 0);
        map.put("id", station.getStationNo());
        return JSONUtil.getJson(map);
    }

    /**
     * 查询系统全部停靠位
     */
    public List<Map<String, Object>> findStationType() {
        return stationsDao.findStationType();
    }

    public List<Station> getNeedTemplate() {
        String palletPositionNo = "1";
        String palletNo = "1";
        int type = 1;
        clearPalletGridData(palletNo, "XTJK");
        return stationsDao.getNeedTemplate();
    }

    //获取首页工位类型为停靠位的工位名称 （机器人码盘和异常件工位暂不显示）
    public JSONArray getTabStationData() {


        //获取一级工位集合
        List<Station> firstStations = palletBasicService.cloudStations(1, null,null, 1);
        for (Station station : firstStations) {
            List<Station> stationList = palletBasicService.cloudStations(1, station.getId(), null,2);
            station.setSubStationList(stationList);
        }
        //获取当前正在执行中的任务
        List<Tasks> tasksList = receiveTaskService.findListByField("task_status", 1);
        List<VirtualPallets> virtualPalletsList = virtualPalletsService.findAll(" from VirtualPallets where status in (3,5)  ");
        JSONArray jsonArray = JSON.parseArray(JSON.toJSONString(firstStations));
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject jsonObject = jsonArray.getJSONObject(i);
            JSONArray subStationList = jsonObject.getJSONArray("subStationList");
            for (int k = 0; k < subStationList.size(); k++) {
                JSONObject subStationListJSONObject = subStationList.getJSONObject(k);
                String stationNo = subStationListJSONObject.getString("stationNo");
                //机器人、桁架分拣
                subStationListJSONObject.put("casingModel", "");
                subStationListJSONObject.put("taskStatus", null);
                subStationListJSONObject.put("taskNo", null);
                subStationListJSONObject.put("taskGroupNo", null);
                String manualSortType = subStationListJSONObject.getString("manualSortType");
                String replace = dictionaryService.replace("manual_sort_type", manualSortType);
                subStationListJSONObject.put("manualSortTypeStr", replace);
                //桁架码盘
                subStationListJSONObject.put("current_batch_no", "");
                for (Tasks tasks : tasksList) {
                    String casing_model = tasks.getCasing_model();
                    String station_no = tasks.getStation_no();
                    if (station_no.equals(stationNo)) {
                        subStationListJSONObject.put("casingModel", casing_model);
                        subStationListJSONObject.put("taskStatus", tasks.getTask_status());
                        subStationListJSONObject.put("taskNo", tasks.getTask_no());
                        subStationListJSONObject.put("taskGroupNo", tasks.getTask_group_no());
                        break;
                    }
                }
                for (VirtualPallets virtualPallets : virtualPalletsList) {
                    String current_batch = virtualPallets.getId();
                    String station_no = virtualPallets.getStatus() == 5 ? virtualPallets.getStack_station_no() : virtualPallets.getSort_station_no();
                    if (station_no.equals(stationNo)) {
                        subStationListJSONObject.put("current_batch_no", current_batch);
                        break;
                    }
                }
            }
        }
        return jsonArray;
    }

    public List<Station> findByStationType(Integer station_type) {
        return stationsDao.findByStationType(station_type);
    }

    //根据工位类型集合查询工位信息
    public List<Map<String, Object>> findByStationTypes(List<Integer> stationTypeList) {
        return stationsDao.findByStationTypes(stationTypeList);
    }

    public void updateStatusByStationTypes(List<Integer> stationTypeList, int status) {
        stationsDao.updateStatusByStationTypes(stationTypeList, status);
    }

    //实现“通知图纸解析配置表数据更新”
    public JSONObject notifyConfigTableDataChanged() {
        int code = 0;//接口成功执行标记
        String portUrl = getParam("monitor_center_url") + "/iicp/drawing/legacy/notifyConfigTableDataChanged";
        JSONObject json = new JSONObject();
        JSONObject respnseObject = null;
        try {
            Map<String, Object> returnMap = PostUtil.sendPost("",portUrl, json.toJSONString());
            respnseObject = JSONObject.parseObject(returnMap.get("response").toString());
            code = StringUtils.getIntegerValue(respnseObject.getString("code"));
            if (code == 0) {
                //更新“系统锁”集合 2024/3/18调整工位锁缓存机制，只在tomcat启动时刷新缓存
                //updateStationLocksOfSortingStrategyLocks();

                //执行“2.3.三级码盘工位由禁用变为启用时执行的按需分拣策略”相关逻辑
                JSONArray enabledStation3s = respnseObject.getJSONObject("data").getJSONArray("enabledStation3s");
                if (enabledStation3s.size() > 0) {
                    List<Station> stations = JSON.parseArray(respnseObject.getJSONObject("data").getString("enabledStation3s"), Station.class);
                    List<Station> stations3 = new ArrayList<>();
                    for (Station station : stations) {
                        if (station.getIsStackType() && station.getSortingStrategy() == 3) {
                            stations3.add(station);
                        }
                    }
                    if (!stations3.isEmpty())
                        sortingStrategy.execute("", stations3, "");
                }

                //声明变量“三级码盘工位列表”List<Station>。
                List<Station> stationList = new ArrayList<>();
                Map<String, Station> map = new HashMap<String, Station>();

                //执行三级工位由启用变为禁用时执行按工位回退托盘上的工件
                JSONArray disabledStation3s = respnseObject.getJSONObject("data").getJSONArray("disabledStation3s");
                if (disabledStation3s.size() > 0) {
                    List<Station> stations = JSON.parseArray(respnseObject.getJSONObject("data").getString("disabledStation3s"), Station.class);
                    for (Station station : stations) {
                        detectionResultService.rollbackPalletPartByStation3(station);

                        //如果当前三级工位是否自动分拣工位为true，根据三级工位实体中“码盘工位编号”调用“调取缓存数据通用方法”中
                        // 的cloudStations方法获取一级工位下的所有启用的三级工位列表。将三级工位列表存入“三级码盘工位列表”。
                        String stationNo = station.getStationNo();
                        boolean isSortingType = station.getIsSortingType();
                        String stackStationNo = station.getStackStationNo();
                        int sortingStrategy1 = station.getSortingStrategy();
                        boolean isStackType = station.getIsStackType();
                        if (sortingStrategy1>=50) {
                            if (isSortingType) {
                                List<Station> cloudStations = cloudStations(1, null, stackStationNo, 3);
                                for (Station cloudStation : cloudStations) {
                                    String stationNo3 = cloudStation.getStationNo();
                                    map.put(stationNo3,cloudStation);
                                }
                            }
                            if (isStackType){
                                map.put(stationNo,station);
                            }

                            Set<Map.Entry<String, Station>> entries = map.entrySet();
                            for (Map.Entry<String, Station> entry : entries) {
                                stationList.add(entry.getValue());
                            }
                        }
                    }

                    //调用项目模块设计说明书(分拣策略码盘策略)文档中“三级码盘工位由禁用变为启用时执行的按需分拣策略”方法。
                    // 入参请求ID为空，禁用变启用的三级码盘工位列表为“三级码盘工位列表”。
                    if (!stationList.isEmpty()){
                        sortingStrategy.execute("", stationList, "");
                    }
                }
            } else {
                logger.warn(respnseObject.getString("message"));
            }
        } catch (Exception e) {
            logger.error(e.getMessage());
        }
        return respnseObject;
    }

    public void updateStationLocksOfSortingStrategyLocks() {
        GlobalLock.stationLocksOfSortingStrategy = new ConcurrentHashMap<>();
        //初始化“分拣策略工位锁集合”。一级分拣工位编号，一个分拣工位对应一把锁lock，不论该工位是否启用。
        List<Station> firstStations = getFirstStations();
        for (Station station : firstStations) {
            if (station.getIsSortingOrStackType())
                GlobalLock.stationLocksOfSortingStrategy.put(station.getStationNo(), new ReentrantLock());
        }
    }

    /**
     * 工位的托盘位置管理 点击【初始化托盘】按钮
     *
     * @param pallet_position_id
     * @param currentTime
     */
    public void clearPallet(String pallet_position_id, int flag, long currentTime) {
        //删除redis中当前托盘的缓存数据。调用“根据托盘位置编号删除redis中托盘数据公共方法”方法删除托盘的缓存数据。
        redisService.delPalletDataFromRedis(pallet_position_id);

        String mes = flag == 1 ? "初始化托盘" : "批量初始化托盘";
        //监控中心日志----start
        String logStationNo = "XTJK";
        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
        keyMap.put("MODULE", "托盘记录");
        keyMap.put("PALLET_POSITION_NO", pallet_position_id);
        keyMap.put("PALLET_NO", "");
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_id);
        if (palletPosition != null) {
            String palletPositionNoForKeyMap = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
            keyMap.put("PALLET_POSITION_NO", palletPositionNoForKeyMap);
        }
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
        if (palletBasic != null) {
            keyMap.put("PALLET_NO", palletBasic.getPallet_no());
        }
        //获取该托盘的一级工位号
        StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_id);
        if (stationPalletRelation != null) {
            String thirdLayerStationNo = stationPalletRelation.getStationId();
            if (StringUtils.isNotEmpty(thirdLayerStationNo)) {
                Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                if (thirdLayerStation != null && StringUtils.isNotEmpty(thirdLayerStation.getStationNoL1())) {
                    logStationNo = thirdLayerStation.getStationNoL1();
                }
            }
        }
        //监控中心日志----end
        Map<String, Object> palletInfo = palletBasicService.findByPalletPositionId(pallet_position_id);
        int is_virtual = StringUtils.getIntegerValue(palletInfo.get("is_virtual")); // 0否，1是
        String pallet_basic_id = StringUtils.getStringValue(palletInfo.get("id"));
        //获取托盘已码放数量与预码放数量。
        // “托盘基础信息表”中的“已码放数量”
        int palletized_qty = StringUtils.getIntegerValue(palletInfo.get("palletized_qty"));
        int pre_palletized_qty = 0;
        //根据托盘位置编号从“托盘基础信息表”、“托盘已码放工件信息表”获取所有的预码放数量的和为“预码放数量”
        if(StringUtils.isNotEmpty(pallet_basic_id)) {
            String sql = "select sum(pre_palletized_qty) pre_palletized_qty from pallet_post_stack_part where pallet_basic_id = '" + pallet_basic_id + "'";
            List<Map<String, Object>> mapList = palletBasicService.findListBySql(sql, null);
            if (mapList.size() > 0) {
                pre_palletized_qty = StringUtils.getIntegerValue(mapList.get(0).get("pre_palletized_qty"));
            }
        }
        //①如果当前托盘是实物托盘；
        if (is_virtual == 0) {
            //如果预码放数量等于已码放数量，直接调用公共方法“插入托盘待更换表的公共方法”。
            if (pre_palletized_qty == palletized_qty) {
                String detail = palletPositionService.getPalletDetailPre(pallet_position_id);
                changePalletService.clearPallet(pallet_position_id, currentTime, null);

                keyMap.put("PALLET_DETAIL", palletPositionService.getPalletDetail2(pallet_position_id, keyMap,detail));
                keyMap.put("ACTION_VIEW_PALLET_PART", 1);
                logger.info(logService.formatMap("人工点击【" + mes + "】按钮，初始化托盘状态为启用、已就绪、未码放", logStationNo, "", keyMap));
            } else if (pre_palletized_qty > palletized_qty) {
                keyMap.put("DETAIL", "请耐心等待，工件码放完成后，自动启动初始化托盘。若长时间未初始化托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。");
                logger.info(logService.formatMap("人工点击【" + mes + "】按钮，当前托盘已码放数量≠预码放数量，更新托盘就绪状态为“需初始化”", logStationNo, "", keyMap));
                //如果预码放数量大于已码放数量，将“托盘基础信息表”中“就绪状态”改为 “6（需初始化）”
                palletBasicService.updateStatus(pallet_position_id, 6);
            }
        } else {
            if (pre_palletized_qty == palletized_qty) {
                if (StringUtils.isNotEmpty(pallet_basic_id) && palletized_qty == 0) {
                    logger.info(logService.formatMap("人工点击【" + mes + "】按钮，虚拟托盘未码放工件，不调用“清理托盘数据接口”接口", logStationNo, "", keyMap));
                } else {
                    String detail = palletPositionService.getPalletDetailPre(pallet_position_id);
                    changePalletService.clearPallet(pallet_position_id, currentTime, null);
                    keyMap.put("PALLET_DETAIL", palletPositionService.getPalletDetail2(pallet_position_id, keyMap,detail));
                    keyMap.put("ACTION_VIEW_PALLET_PART", 1);
                    logger.info(logService.formatMap("人工点击【" + mes + "】按钮，初始化托盘状态为启用、已就绪、未码放", logStationNo, "", keyMap));
                }
            } else if (pre_palletized_qty > palletized_qty) {
                keyMap.put("DETAIL", "请耐心等待，工件码放完成后，自动启动初始化托盘。若长时间未初始化托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。");
                //如果预码放数量大于已码放数量，则将“托盘基础信息表”中“就绪状态”改为 “6（需初始化）”。
                logger.info(logService.formatMap("人工点击【" + mes + "】按钮，当前托盘已码放数量≠预码放数量，更新托盘就绪状态为“需初始化”", logStationNo, "", keyMap));
                palletBasicService.updateStatus(pallet_position_id, 6);
            }
        }
        palletPositionService.notifyPalletTableDataChanged();
    }

    /**
     * 刷新缓存
     */
    public void refreshCach() {
        boolean hasNewTask = false;
        boolean existException = false;
        Object existException2 = null;
        if (redisService.hasKey(Global.redis_hasNewTask)) {
            hasNewTask = (boolean) redisService.get(Global.redis_hasNewTask);
        }
        if (redisService.hasKey(Global.redis_existException)) {
            existException = (boolean) redisService.get(Global.redis_existException);
        }
        Object inflectionLogFlagCloudStations = null;
        if (redisService.hasKey(Global.redis_inflectionLogFlag_cloudStations)) {
            inflectionLogFlagCloudStations = redisService.get(Global.redis_inflectionLogFlag_cloudStations);
        }
        boolean hasFlag = false;
        if (redisService.hasKey(Global.redis_existException2)) {
            existException2 =  redisService.get(Global.redis_existException2);
            hasFlag = true;
        }
        redisService.delPrefix("");
        redisService.set(Global.redis_hasNewTask, hasNewTask);
        redisService.set(Global.redis_existException, existException);
        if (hasFlag){
            redisService.set(Global.redis_existException2, existException2);
        }
        if(inflectionLogFlagCloudStations!=null){
            redisService.set(Global.redis_inflectionLogFlag_cloudStations,inflectionLogFlagCloudStations);
        }

        new Thread(new Runnable() {
            @Override
            public void run() {

                paramsService.updateCcsParams(paramsService.getParams("ccs"), false);
                paramsService.updateSystemParams(paramsService.getParams("system"), false);
                paramsService.updateDrawingParams(paramsService.getParams("drawing"), false);
                paramsService.updateSuckerParams(paramsService.getParams("sucker"), false);
                paramsService.updateCodeParams(paramsService.getParams("code"), false);
                paramsService.updateVisionParams(paramsService.getParams("vision"), false);

                //更新“系统锁”集合
                notifyConfigTableDataChanged();
                notifySuckerTableDataChanged();

                //更新“系统锁”集合 2024/3/18调整工位锁缓存机制，只在tomcat启动时刷新缓存
                //  updateStationLocksOfSortingStrategyLocks();
                // palletPositionService.updatePalletPositionLocksLocks();
                pLCConfigMainService.updatePLCConfigInfo();
                dataInterfaceParamService.updateDataInterfaceParams();

                //刷新系统所用的数据字典
                DictionaryCacheService.loadDicMap();
            }
        }).start();


    }

    public Map<String, String> queryStationName(String station_no) {
        List<Station> stations3 = super.cloudStations(1, null, null,3);
        //List<Object> stations = new ArrayList<>();
        Map<String, String> stationMap = new HashMap<>();
        for (Station station : stations3) {
            if (station_no.equals(station.getStationNoL1())) {
                String parentId = station.getParentId();
                String stationName2 = super.getStationByNo(parentId).getStationName();
                String stationName = station.getStationNameL1() + "_" + stationName2 + "_" + station.getStationName();
                String stationNo = station.getStationNo();
                stationMap.put(stationName, stationNo);
                //stations.add(stationMap);//工位：一级工位名称_二级工位名称_三级工位名称
            }
        }
        return stationMap;
    }

    public String getTzRobotStationNo(String stationNo2, String stationNo3) {
        String stationSuffix = "";
        int suffixIndex = stationNo2.indexOf("_");
        if (suffixIndex > 0 && suffixIndex < stationNo2.length() - 1) {
            stationSuffix = stationNo2.substring(suffixIndex);
        }
        String tzRobotStationNo = stationNo3 + stationSuffix;
        return tzRobotStationNo;
    }


    public List<Map<String, Object>> changePalletPositionStatus(String pallet_position_ids) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        String[] pallet_position_idss = pallet_position_ids.split(",");
        for (String pallet_position_id : pallet_position_idss) {
            Map<String, Object> map = new HashMap<>();
            map.put("pallet_position_id", pallet_position_id);
            PalletBasic palletPositionId = palletBasicService.findByField("pallet_position_id", pallet_position_id);
            if (palletPositionId != null) {
                List<Map<String, Object>> mapList1 = palletBasicService.findListBySql("select 1 from  PALLET_PRE_STACK_PART where pallet_basic_id = '" + palletPositionId.getId() + "'", null);
                List<Map<String, Object>> mapList2 = palletBasicService.findListBySql("select 1 from  PALLET_POST_STACK_PART where pallet_basic_id = '" + palletPositionId.getId() + "'", null);
                if (!mapList1.isEmpty() || !mapList2.isEmpty()) {
                    map.put("isDisable", false);
                } else {
                    map.put("isDisable", true);
                }
            }else {
                map.put("isDisable", true);
            }
            list.add(map);
        }
        return list;
    }

    /**
     * 获取三级工位实体
     * @param thirdLayerStation   任意等级工位实体
     * @return
     */
    public Station findStation3(Station thirdLayerStation) {
        int stationLevel = thirdLayerStation.getStationLevel();
        String stationNo = thirdLayerStation.getStationNo();
        if (stationLevel == 3){
            return thirdLayerStation;
        }else if (stationLevel == 2){
            List<Station> stations = cloudStations(-3, stationNo, null, 3);
            if (stations.isEmpty()){
                return null;
            }
            return stations.get(0);
        }else if (stationLevel == 1){
            List<Station> stations = cloudStations(-3, null, stationNo, 3);
            if (stations.isEmpty()){
                return null;
            }
            return stations.get(0);
        }

        return null;
    }

    /**
     * 钢板打码强制报工
     * @param station_id
     * @param flag    1强制报工按钮调用，2强制结束钢板分拣调用，3正常结束
     */
    public void forcedEndOfWorkReportingCode(String station_id,int flag) {
        Station secondLayerStation = stationPalletRelationService.getStationByNo(station_id);
        String logStationNo = secondLayerStation.getStationNoL1();
        String logMsg = "人工点击【强制报工】按钮";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String stationShortName = getStationByNo(station_id).getStationShortName();
        keyFieldsMap.put("STATION_NO2", station_id + ", " + stationShortName);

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
            keyFieldsMap.put("CASING_MODEL", tasksList.get(0).getCasing_model());
            for (Tasks tasks : tasksList) {
                //②　修改当前任务在“打码结果基础表”中数据。根据停靠位和任务编号修改“打码结果工件表”中“结束时间”为当前系统时间。
                if (tasks.getTask_status() == 1) {
                    codingResultsService.updateEndTime(tasks.getTask_no(), station_id);
                    //③　修改当前任务对应“打码结果工件表”中数据。
                    //修改“打码结果工件表”中“打码结果”为“99（手动强制结束）”，
                    // “结束时间”为“当前系统时间”，更新条件“打码结果”为“-1（未打码）”，打码结果基础表ID为子查询（根据任务编号和停靠位从“打码结果基础表”获取id）
                    codingResultPartsService.updateCodingResultParts(tasks.getTask_no(), station_id, 99);
                }
                //TODO
                sortingCompletedStationService.stationCompletionReport(tasks.getTask_group_no(), station_id,tasks.getCasing_model(),flag==3?1:2);
            }
        }
        if (flag == 1) {
            logger.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
        }
    }

    /**
     * 测试通讯
     * @return
     */
    public String testCommunication(String path,String text){
        Map<String, Object> map = new HashMap<String, Object>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String time = dateFormat.format(new Date());
        String fileName =  "test_"+time +".txt";
        File jsonFile = new File(path + fileName);
        try {
            FileUtils.writeStringToFile(jsonFile, text, "UTF-8");
            map.put("code", 0);
            map.put("message", "测试通讯成功");
        } catch (IOException e) {
            map.put("code", 1);
            map.put("message", "测试通讯失败"+e.getMessage());
            map.put("errMessage", e.getMessage());
        }
        return JSONUtil.getJson(map);
    }
}
