package com.tjpd.sortingMatching.vision.detectionResult;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy1;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryCacheService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.limitedTravel.service.LimitedTravelService;
import com.tjpd.sortingMatching.ccs.manuallySortedParts.service.ManuallySortedPartsService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.service.NotifySteelArriveCacheStationService;
import com.tjpd.sortingMatching.ccs.palletReady.service.PalletReadyService;
import com.tjpd.sortingMatching.ccs.partDistance.service.PartDistanceService;
import com.tjpd.sortingMatching.ccs.partPalletizingResult.service.PartPalletizingResultService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.singleTaskPalletizingComplete.service.SingleTaskPalletizingCompleteService;
import com.tjpd.sortingMatching.ccs.sortingCompletedPart.SortingCompletedPartService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.ccs.steelRealtimes.service.SteelRealTimesService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.codingContent.CodingContentService;
import com.tjpd.sortingMatching.vision.finishSorting.FinishSortingService;
import com.tjpd.sortingMatching.vision.returnPallet.ReturnPalletService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.BoundListOperations;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

@Service
//@Transactional
public class DetectionResultService {

    protected final static Logger log = LoggerFactory.getLogger(NotifySteelArriveCacheStationService.class);

    private LogService logService = new LogService();
    //创建并实例化全局“托盘位置锁”集合变量
    // public static Map<String palletPosition, ReentrantLock lock>
    // palletPositionLocksSave。palletPosition是托盘位置编号，一个托盘位置编号对应一把锁lock，不论该托盘位置是否启用。

    public static Map<String, ReentrantLock> palletPositionLocksSave;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private LimitedTravelService limitedTravelService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private CodingContentService codingContentService;
    @Autowired
    private StartSortTaskService startSortTaskService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PartPalletizingResultService partPalletizingResultService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SteelRealTimesService steelRealTimesService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletReadyService palletReadyService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private SortingCompletedPartService sortingCompletedPartService;
    @Autowired
    private SingleTaskPalletizingCompleteService singleTaskPalletizingCompleteService;
    @Autowired
    private GotPositionNotReturnResultService getGotPositionNotReturnResultService;
    @Autowired
    private FinishSortingService finishSortingService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private ManuallySortedPartsService manuallySortedPartsService;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private NotSortResultService notSortResultService;
    @Autowired
    private PartDistanceService partDistanceService;
    @Autowired
    private ReturnPalletService returnPalletService;

    /**
     * isAllPlanningPartSortingCompleted(JSONObject jsonObject，String station_type)
     * 入参：JSONObject json对象,station_type 工位类型
     * 返回值：无
     */
    public void isAllPlanningPartSortingCompleted(JSONObject jsonObject, int station_type) {

        if (Global.stationType_1102 == station_type || Global.stationType_1203 == station_type){
            //(1)如果工位类型为“1102 机器人分拣到托盘”或“1203桁架分拣到托盘”或“1201桁架分拣到静止链板线”，则执行以下逻辑：
                //①获取“已分配未分拣的工件列表”。从“托盘预分配工件实时表”查询数据，
                // 查询条件：“任务编号”为入参的“任务编号”，“工件序号”不等于入参“工件序号”，“分配状态”不为“0 已分配”，“分拣状态”为“0 未分拣”。
            //（1）解析JSONObject中的
            // 分拣或码盘时间、机器人或桁架工位号、任务编号、套料图型号、工件序号、工件型号、分拣状态、托盘位置编号、工件绑定矩形左上角占用的网格、托盘编号和需要打码的内容。
            String id = jsonObject.getString("id");//请求id
            String request_log_id = jsonObject.getString("request_log_id");//请求id
            //station	String	是	机器人或桁架工位号，根据机器人或桁架工位号可以查询出相应的停靠位。
            String station = jsonObject.getString("station");
            //steel_station	String	是	钢板工位号，停靠位，忽略该字段。
            String steel_station = jsonObject.getString("steel_station");
            //steel_no	String	否	任务编号（原钢板编号），即task_no。如果是码盘区域的虚拟钢板，则为批次号。如果是传送带码盘区域，则没有钢板编号，该值为null。
            String steel_no = jsonObject.getString("steel_no");
            //model	String	否	套料图型号。如果是码盘区域的虚拟钢板，则为批次号。如果没有钢板编号，则该值为null。
            String model = jsonObject.getString("model");
            //sort_no	Int	是	工件序号。如果没有钢板编号，则该值为null。
            Integer sort_no = jsonObject.getInteger("sort_no");
            //part_model	String	是	工件型号
            String part_model = jsonObject.getString("part_model");
            //sorted_status	Int	是	分拣状态,1无工件、2未识别、3抓取失败、4码盘失败、5分拣（码盘）成功、6行程受限
            Integer sorted_status = jsonObject.getInteger("sorted_status");
            //pallet	String	是	托盘位置编号，即pallet_position_no。分拣系统内部托盘位置唯一标识。如果不需要托盘，则为空或null
            String pallet = jsonObject.getString("pallet");
            //pallet_area_no	String	是	工件绑定矩形左上角占用的网格：【网格行号】+“,”+【网格列号】
            String pallet_area_no = jsonObject.getString("pallet_area_no");
            //pallet_id	String	是	托盘编号，托盘唯一编号，即pallet_no。如果不需要托盘或是虚拟托盘，则该值为空或null。
            String pallet_id = jsonObject.getString("pallet_id");
            //qr_code	String	否	需要打码的内容，如果打码失败和异常该值为空，如果没有随动打码该值为空
            String qr_code = jsonObject.getString("qr_code");
            String sql = "SELECT * FROM pallet_pre_allocate_part_realtimes WHERE pallet_position_no = '" + pallet + "' AND task_no = '" + steel_no + "' AND sort_number != '" + sort_no + "' AND allocated != 0 AND status = 0";
            List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findBeanListBySql(PalletPreAllocatePartRealtimes.class, sql);
            //②如果“已分配未分拣的工件列表”大于0，则调用“插入托盘待更换表的公共方法”公共方法。
            if (palletPreAllocatePartRealtimesList.isEmpty()) {
                Station stationNo = standardPartsService.getStationByNo(station);
                Station station3 = stationService.findStation3(stationNo);
                changePalletService.changePallet(pallet, part_model,stationNo.getStationNoL1(),station3,false);

            }
        }


    }

    /**
     * 单工件分拣或码盘结果处理
     *
     * @param data
     * @param fileName
     */
    public Map<String, Object> saveSinglePart(JSONObject data, String fileName,int place) {
        String visionInterfaceType = stationService.getParam("vision_interface_type");

        Map<String, Object> returnMap = new HashMap<>();

        Date date = new Date();
        AtomicReference<String> atomicReference = new AtomicReference<>();
        atomicReference.set("XTJK");
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //  keyFieldsMap.put("REQUEST_ID", "");
        String request_log_id = data.getString("request_log_id");
        Long request_file_time = data.getLong("request_file_time");
        data.remove("request_log_id");
        data.remove("request_file_time");
        String requestStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        keyFieldsMap.put("REQUEST_ID", request_log_id);
        keyFieldsMap.put("MODULE", "");
        keyFieldsMap.put("STATION_NO2", "");
        keyFieldsMap.put("STATION_NO3", "");
        keyFieldsMap.put("TASK_NO", "");
        keyFieldsMap.put("CASING_MODEL", "");
        keyFieldsMap.put("SORT_NUMBER", "");
        keyFieldsMap.put("PART_MODEL", "");
        keyFieldsMap.put("SIZE_TYPE_NO", "");
        keyFieldsMap.put("SORTED_STATE", "");
        keyFieldsMap.put("PALLET_POSITION_NO", "");
        keyFieldsMap.put("PALLET_NO", "");
        keyFieldsMap.put("FILE", fileName);
        keyFieldsMap.put("GRAPH_CODE_CONTENT", data.getString("graph_code_content"));
        SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        keyFieldsMap.put("RECEIVE_FILE_TIME", request_file_time !=null?sdfTemp.format(request_file_time):"");


        //如果不是HTTP交互
        if(!"1".equals(visionInterfaceType)) {
            keyFieldsMap.put("vision_interface_type","共享文件夹");
        }else {
            keyFieldsMap.put("vision_interface_type","HTTP");
        }

        //监控中心日志----start
        String id = "";
        //detection_time	DateTime	是	分拣或码盘时间
        String detection_time = "";
        //station	String	是	机器人或桁架工位号，根据机器人或桁架工位号可以查询出相应的停靠位。
        String station = "";
        //steel_station	String	是	钢板工位号，停靠位，忽略该字段。
        String steel_station = "";
        //steel_no	String	否	任务编号（原钢板编号），即task_no。如果是码盘区域的虚拟钢板，则为批次号。如果是传送带码盘区域，则没有钢板编号，该值为null。
        String steel_no = "";
        //model	String	否	套料图型号。如果是码盘区域的虚拟钢板，则为批次号。如果没有钢板编号，则该值为null。
        String model = "";
        //part_id	String	是	工件唯一id
        String part_id = "";
        //sort_no	Int	是	工件序号。如果没有钢板编号，则该值为null。
        Integer sort_no = null;
        //part_model	String	是	工件型号
        String part_model = "";
        //sorted_status	Int	是	分拣状态,1无工件、2未识别、3抓取失败、4码盘失败、5分拣（码盘）成功、6行程受限
        String sortedStatusStr = "";
        Integer sorted_status = null;
        //pallet	String	是	托盘位置编号，即pallet_position_no。分拣系统内部托盘位置唯一标识。如果不需要托盘，则为空或null
        String pallet = "";
        //pallet_area_no	String	是	工件绑定矩形左上角占用的网格：【网格行号】+“,”+【网格列号】
        String pallet_area_no = "";
        //pallet_id	String	是	托盘编号，托盘唯一编号，即pallet_no。如果不需要托盘或是虚拟托盘，则该值为空或null。
        String pallet_id = "";
        //qr_code	String	否	需要打码的内容，如果打码失败和异常该值为空，如果没有随动打码该值为空
        String qr_code = "";
        try {
            id = data.getString("id");
            detection_time = data.getString("detection_time");
            station = data.getString("station");
            steel_station = data.getString("steel_station");
            steel_no = data.getString("steel_no");
            model = data.getString("model");
            part_id = data.getString("part_id");
            sort_no = data.getInteger("sort_no");
            part_model = data.getString("part_model");
            sortedStatusStr = data.getString("sorted_status");
            sorted_status = data.getInteger("sorted_status");
            pallet = data.getString("pallet");
            pallet_area_no = data.getString("pallet_area_no");
            pallet_id = data.getString("pallet_id");
            qr_code = data.getString("qr_code");
        } catch (Exception e) {
            Map<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
            keyFieldsMap2.put("ERROR", e.getMessage());
            log.error(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】报文内容错误", "XTJK", null, keyFieldsMap2));
        }

        String logMsg = "";
        keyFieldsMap.put("REQUEST_ID", request_log_id);
        keyFieldsMap.put("MODULE", "");
        keyFieldsMap.put("STATION_NO2", "");
        keyFieldsMap.put("STATION_NO3", "");
        keyFieldsMap.put("GRAPH_CODE_CONTENT", qr_code);
        if (StringUtils.isNotEmpty(steel_no)) {
            keyFieldsMap.put("TASK_NO", steel_no);
        }
        if (StringUtils.isNotEmpty(model)) {
            keyFieldsMap.put("CASING_MODEL", model);
        }
        if (sort_no != null) {
            keyFieldsMap.put("SORT_NUMBER", sort_no);
        }

        keyFieldsMap.put("PART_MODEL", part_model);
        keyFieldsMap.put("SIZE_TYPE_NO", "");
        keyFieldsMap.put("SORTED_STATE", "");
        keyFieldsMap.put("PALLET_POSITION_NO", "");
        keyFieldsMap.put("PALLET_NO", "");
        Station thirdLayerStation = null;
        Station secondLayerStation = null;
        StandardParts standardPart = null;
        if (StringUtils.isNotEmpty(station)) {
            thirdLayerStation = stationService.getStationByNo(station);
            if (thirdLayerStation != null) {
                String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                if (thirdLayerStation.getStationLevel() == 1) {
                    atomicReference.set(thirdLayerStation.getId());
                } else {
                    keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                    atomicReference.set(thirdLayerStation.getStationNoL1());
                }

            } else {
                //如果三级工位为空，调用获取太重带有下划线的工位编号方法
                String tzRobotStationNo = stationService.getTzRobotStationNo(steel_station, station);
                thirdLayerStation = stationService.getStationByNo(tzRobotStationNo);
                if (thirdLayerStation != null) {
                    String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                    if (thirdLayerStation.getStationLevel() == 1) {
                        atomicReference.set(thirdLayerStation.getId());
                    } else {
                        keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                        atomicReference.set(thirdLayerStation.getStationNoL1());
                    }
                    station = tzRobotStationNo;
                    data.put("station", station);
                }
            }
        } else if (StringUtils.isNotEmpty(steel_station)) {
            Station stationByNo = stationService.getStationByNo(steel_station);
            if (stationByNo != null) {
                if (stationByNo.getStationLevel() == 1) {
                    atomicReference.set(stationByNo.getId());
                } else {
                    atomicReference.set(stationByNo.getStationNoL1());
                }
            }
        }


        if (StringUtils.isNotEmpty(pallet)) {
            keyFieldsMap.put("PALLET_POSITION_NO", pallet);
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet);
            if (palletBasic != null) {
                keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
            }
        }


        if (StringUtils.isNotEmpty(steel_station)) {
            secondLayerStation = stationService.getStationByNo(steel_station);
        } else {
            if (thirdLayerStation != null) {
                secondLayerStation = stationService.getStationByNo(thirdLayerStation.getParentId());
            }
        }
        if (secondLayerStation != null) {
            String stationNo2ForKeyMap = secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName();
            keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
            if ("XTJK".equals(atomicReference.get())) {
                if (secondLayerStation.getStationLevel() == 1) {
                    atomicReference.set(secondLayerStation.getId());
                } else {
                    atomicReference.set(secondLayerStation.getStationNoL1());
                }
            }
        }
        if (StringUtils.isNotEmpty(part_model)) {
            standardPart = standardPartsService.findByID(part_model);
            if (standardPart != null) {
                List<PartSizeType> partSizeTypeList = partSizeTypeService.findListByField("sizeTypeNo", standardPart.getSize_type_no());
                if (partSizeTypeList != null && partSizeTypeList.size() > 0) {
                    for (PartSizeType partSizeType : partSizeTypeList) {
                        if (1 == partSizeType.getStatus()) {
                            keyFieldsMap.put("SIZE_TYPE_NO", partSizeType.getSizeTypeName());
                            break;
                        }
                    }
                }
            }
        }

        if(place == 2 && sort_no != null){
//            String requestSortNoRedisKey = "iicpWeb:" + steel_station + ":jointGrab:" + station +":"+steel_no+":requestSortNo:"+sort_no;//key为视觉请求的sort_no，value为分拣系统分配的sort_no
            Station stationByNo = stationService.getStationByNo(steel_station);
            String grabPutTypes = stationByNo.getGrabPutTypes();
            if(grabPutTypes.contains(","))grabPutTypes=grabPutTypes.substring(1,grabPutTypes.length()-1);
            String requestSortNoRedisKey = "iicpWeb:" + steel_station + ":jointGrab:"+grabPutTypes+":" + station +":"+steel_no+":requestSortNo:"+sort_no;//key为视觉请求的sort_no，value为分拣系统分配的sort_no
            String realSortNo = StringUtils.getStringValue(redisService.get(requestSortNoRedisKey));
            if(StringUtils.isNotEmpty(realSortNo)){
                String logMsgForSortNo = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】多次抓取多次码放策略工件序号转换";
                Map<String, Object> keyFieldsMapForSortNo = new LinkedHashMap<String, Object>();
                keyFieldsMapForSortNo.put("DETAIL", "视觉系统申请的工件序号为【 "+sort_no+" 】，转换后的工件序号为【 "+realSortNo+" 】");
                log.info(logService.formatMap(logMsgForSortNo, atomicReference.get(), requestStr, keyFieldsMapForSortNo));
                sort_no = Integer.parseInt(realSortNo);
                keyFieldsMap.put("SORT_NUMBER", sort_no);
                data.put("sort_no",sort_no);
            }
        }

        //（1）需验证“分拣状态”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】分拣状态（sorted_status）不能为空”，结束处理。
        if (StringUtils.isEmpty(sortedStatusStr)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】分拣状态（sorted_status）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, atomicReference.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            returnMap.put("flag",false);
            return returnMap;
        } else {
            if (sorted_status == 4) {
                sorted_status = 12;
            } else if (sorted_status == 6) {
                sorted_status = 7;
            }
            String sortedStatusStr1 = dictionaryService.replace("sorted_state", sorted_status + "");
            if (StringUtils.isNotEmpty(sortedStatusStr1)) {
                keyFieldsMap.put("SORTED_STATE", sortedStatusStr1);
            } else {
                keyFieldsMap.put("SORTED_STATE", sorted_status);
            }
        }
        //（2）验证“机器人或桁架工位号”是否为空。
        // 如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】机器人或桁架工位号（station）不能为空”。注：如果三级工位编号为空，则将日志记录到监控中控“系统监控模块”，结束处理。
        if (StringUtils.isEmpty(station)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】三级工位编号（station）不能为空";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, atomicReference.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        //（3）获取工位信息。根据入参的“机器人或桁架工位号”调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        Station stationByNo = sortingResultsService.getStationByNo(station);
        //（4）如果上面获取的工位信息的“工位级别”为“1”并且“工位类型”大于“1900”并且小于“1999”，
        // 则调用“保存非分拣码盘结果的数据处理”中的“数据验证”方法和“处理”方法。否则当前类的“数据验证”方法和“处理”方法。
        int stationLevel = stationByNo.getStationLevel();
        int stationType = stationByNo.getStationTypeL1();
        if (stationLevel == 1 && ((1900 < stationType) && (stationType < 1999))) {
            //TODO 调用“保存非分拣码盘结果的数据处理”中的“数据验证”方法和“处理”方法。
            Map<String,Object> map = notSortResultService.validate(data, atomicReference, keyFieldsMap);
            boolean dataVerification = StringUtils.getBooleanValue(map.get("flag"));
            if (dataVerification) {
                boolean process = notSortResultService.startingGrinding(data, stationByNo, atomicReference, keyFieldsMap);
                if (sorted_status == 12) {
                    logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】处理失败";
                    log.info(logService.formatMap(logMsg, atomicReference.get(), requestStr, keyFieldsMap));
                }
                if (sorted_status == 5) {
                    logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】处理成功";
                    log.info(logService.formatMap(logMsg, atomicReference.get(), requestStr, keyFieldsMap));
                }
            }
        } else {
            Map<String,Object> map = validate(data, atomicReference, keyFieldsMap, request_log_id);
            boolean dataVerification = StringUtils.getBooleanValue(map.get("flag"));
            returnMap = map;
            if (dataVerification) {
                GotPositionNotReturnResult getGotPositionNotReturnResultServiceByID = getGotPositionNotReturnResultService.findByID(id);

                int part_position_no = getGotPositionNotReturnResultServiceByID.getPart_position_no();
                String palletPartStr = "";
                String palletDetailStr = "";
                Integer sortedStatus = data.getInteger("sorted_status");
                String palletPositionId = data.getString("pallet");
                boolean process = true;
                try {
                    Map processData = process(data, atomicReference, keyFieldsMap, request_log_id,place);
                    returnMap = processData;
                    process = StringUtils.getBooleanValue(processData.get("flag"));
                    palletDetailStr = StringUtils.getStringValue(processData.get("palletDetailStr"));
                    palletPartStr = StringUtils.getStringValue(processData.get("palletPartStr"));
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                    logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】分拣或码盘异常";
                    if (StringUtils.isEmpty(palletDetailStr)) {
                        palletDetailStr = palletPositionService.getPalletDetail2(palletPositionId, keyFieldsMap, "");
                    }
                    keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
                    if (StringUtils.isNotEmpty(palletPositionId)) {
                        keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                    }
                    if (StringUtils.isEmpty(palletPartStr)) {
                        palletPartStr = palletPositionService.getPalletPart(palletPositionId, part_position_no + "", id, 0);
                    }
                    keyFieldsMap.put("PALLET_PART", palletPartStr);
                    keyFieldsMap.put("MODULE", "托盘记录");
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",logMsg);
                    log.error(logService.formatMap(logMsg, atomicReference.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                }
                if (process) {
                    keyFieldsMap.put("SPENT", (new Date().getTime() - (request_file_time == null ? date.getTime() : request_file_time)) + "ms");

                    if (StringUtils.isEmpty(palletDetailStr)) {
                        palletDetailStr = palletPositionService.getPalletDetail2(palletPositionId, keyFieldsMap, "");
                    }
                    keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
                    if (StringUtils.isNotEmpty(palletPositionId)) {
                        keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                    }
                    if (StringUtils.isEmpty(palletPartStr)) {
                        palletPartStr = palletPositionService.getPalletPart(palletPositionId, part_position_no + "", id, 0);

                    }
                    if(stationByNo.getSortingStrategy() == 12){
//                        String key = "iicpWeb:" + stationByNo.getParentId() + ":jointGrab:" + stationByNo.getStationNo()+":"+steel_no+":"+sort_no;
                        String grabPutTypes = stationByNo.getGrabPutTypes();
                        if(grabPutTypes.contains(","))grabPutTypes=grabPutTypes.substring(1,grabPutTypes.length()-1);
                        String key = "iicpWeb:" + stationByNo.getParentId() + ":jointGrab:"+ grabPutTypes+":"+ stationByNo.getStationNo()+":"+steel_no+":"+sort_no;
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
                            log.debug(logService.formatMap("获取联抓工件信息异常", atomicReference.get(), requestStr, keyFieldsMap));
                        }
                        if(multiGrabPart != null){
                            String kvalue = "工件放置点1坐标["+multiGrabPart.getPalletPutX()+","+multiGrabPart.getPalletPutY()+"]";
                            String oldStr = palletPartStr;
                            palletPartStr = StringUtils.replaceBetween(oldStr,oldStr.indexOf("工件放置点1坐标["),oldStr.indexOf(", 工件放置点2坐标["),kvalue);
//                            palletPartStr = palletPositionService.getPalletPartForMultiGrabPart(null, null, multiGrabPart,id, 0);
                        }else{
                            log.debug(logService.formatMap("未获取到联抓工件信息", atomicReference.get(), requestStr, keyFieldsMap));
                        }
                    }

                    keyFieldsMap.put("PALLET_PART", palletPartStr);
                    keyFieldsMap.put("MODULE", "托盘记录");
                    logMsg = (sortedStatus == 5) ? "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】分拣或码盘成功" :
                            (sortedStatus == 1) ? "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】无工件" :
                                    (sortedStatus == 2) ? "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】未识别无法抓取" :
                                            (sortedStatus == 3) ? "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】抓取失败" :
                                                    (sortedStatus == 6) ? "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】行程受限无法抓取" :
                                                            (sortedStatus == 20) ? "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】叠件无法抓取" :
                                                                    "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】码盘失败";
                    returnMap.put("response_result",sortedStatus == 5?"0":"3");
                    returnMap.put("response_data",logMsg);
                    log.info(logService.formatMap(logMsg, atomicReference.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                }
            }else{
                returnMap.put("flag",false);
            }
        }

        return returnMap;
    }

    /**
     * 分拣系统保存工件分拣或码盘结果的数据接口 数据验证
     *
     * @param jsonObject
     * @param logStationNo
     * @return
     */
    public Map<String,Object> validate(JSONObject jsonObject, AtomicReference<String> logStationNo, Map<String, Object> keyFieldsMap, String request_log_id) {
        Map<String,Object> returnMap = new HashMap<>();
        String id = "";
        //detection_time	DateTime	是	分拣或码盘时间
        String detection_time = "";
        //station	String	是	机器人或桁架工位号，根据机器人或桁架工位号可以查询出相应的停靠位。
        String station = "";
        //steel_station	String	是	钢板工位号，停靠位，忽略该字段。
        String steel_station = "";
        //steel_no	String	否	任务编号（原钢板编号），即task_no。如果是码盘区域的虚拟钢板，则为批次号。如果是传送带码盘区域，则没有钢板编号，该值为null。
        String steel_no = "";
        //model	String	否	套料图型号。如果是码盘区域的虚拟钢板，则为批次号。如果没有钢板编号，则该值为null。
        String model = "";
        //part_id	String	是	工件唯一id
        String part_id = "";
        //sort_no	Int	是	工件序号。如果没有钢板编号，则该值为null。
        Integer sort_no = null;
        //part_model	String	是	工件型号
        String part_model = "";
        //sorted_status	Int	是	分拣状态,1无工件、2未识别、3抓取失败、4码盘失败、5分拣（码盘）成功、6行程受限
        String sortedStatusStr = "";
        Integer sorted_status = null;
        //pallet	String	是	托盘位置编号，即pallet_position_no。分拣系统内部托盘位置唯一标识。如果不需要托盘，则为空或null
        String pallet = "";
        //pallet_area_no	String	是	工件绑定矩形左上角占用的网格：【网格行号】+“,”+【网格列号】
        String pallet_area_no = "";
        //pallet_id	String	是	托盘编号，托盘唯一编号，即pallet_no。如果不需要托盘或是虚拟托盘，则该值为空或null。
        String pallet_id = "";
        //qr_code	String	否	需要打码的内容，如果打码失败和异常该值为空，如果没有随动打码该值为空
        String qr_code = "";
        try {
            //id	String	是	returnPart或者returnPallet返回的id
            id = jsonObject.getString("id");
            //detection_time	DateTime	是	分拣或码盘时间
            detection_time = jsonObject.getString("detection_time");
            //station	String	是	机器人或桁架工位号，根据机器人或桁架工位号可以查询出相应的停靠位。
            station = jsonObject.getString("station");
            //steel_station	String	是	钢板工位号，停靠位，忽略该字段。
            steel_station = jsonObject.getString("steel_station");
            //steel_no	String	否	任务编号（原钢板编号），即task_no。如果是码盘区域的虚拟钢板，则为批次号。如果是传送带码盘区域，则没有钢板编号，该值为null。
            steel_no = jsonObject.getString("steel_no");
            //model	String	否	套料图型号。如果是码盘区域的虚拟钢板，则为批次号。如果没有钢板编号，则该值为null。
            model = jsonObject.getString("model");
            //part_id	String	是	工件唯一id
            part_id = jsonObject.getString("part_id");
            //sort_no	Int	是	工件序号。如果没有钢板编号，则该值为null。
            sort_no = jsonObject.getInteger("sort_no");
            //part_model	String	是	工件型号
            part_model = jsonObject.getString("part_model");
            //sorted_status	Int	是	分拣状态,1无工件、2未识别、3抓取失败、4码盘失败、5分拣（码盘）成功、6行程受限
            sortedStatusStr = jsonObject.getString("sorted_status");
            sorted_status = jsonObject.getInteger("sorted_status");
            //pallet	String	是	托盘位置编号，即pallet_position_no。分拣系统内部托盘位置唯一标识。如果不需要托盘，则为空或null
            pallet = jsonObject.getString("pallet");
            //pallet_area_no	String	是	工件绑定矩形左上角占用的网格：【网格行号】+“,”+【网格列号】
            pallet_area_no = jsonObject.getString("pallet_area_no");
            //pallet_id	String	是	托盘编号，托盘唯一编号，即pallet_no。如果不需要托盘或是虚拟托盘，则该值为空或null。
            pallet_id = jsonObject.getString("pallet_id");
            //qr_code	String	否	需要打码的内容，如果打码失败和异常该值为空，如果没有随动打码该值为空
            qr_code = jsonObject.getString("qr_code");
        } catch (Exception e) {
            Map<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
            keyFieldsMap2.put("ERROR", e.getMessage());
            log.error(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】报文内容错误", "XTJK", null, keyFieldsMap2));
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data","从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】报文内容错误");
            return returnMap;
        }


        //监控中心日志----start
        String logMsg = "";
        String requestStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        keyFieldsMap.put("REQUEST_ID", request_log_id);
        keyFieldsMap.put("MODULE", "");
        keyFieldsMap.put("STATION_NO2", "");
        keyFieldsMap.put("STATION_NO3", "");
        keyFieldsMap.put("GRAPH_CODE_CONTENT", qr_code);
        if (StringUtils.isNotEmpty(steel_no)) {
            keyFieldsMap.put("TASK_NO", steel_no);
        }
        if (StringUtils.isNotEmpty(model)) {
            keyFieldsMap.put("CASING_MODEL", model);
        }
        if (sort_no != null) {
            keyFieldsMap.put("SORT_NUMBER", sort_no);
        }

        keyFieldsMap.put("PART_MODEL", part_model);
        keyFieldsMap.put("SIZE_TYPE_NO", "");
        keyFieldsMap.put("SORTED_STATE", "");
        keyFieldsMap.put("PALLET_POSITION_NO", "");
        keyFieldsMap.put("PALLET_NO", "");
        Station thirdLayerStation = null;
        Station secondLayerStation = null;
        StandardParts standardPart = null;
        if (StringUtils.isNotEmpty(station)) {
            thirdLayerStation = stationService.getStationByNo(station);
            if (thirdLayerStation != null) {
                String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                if (thirdLayerStation.getStationLevel() == 1) {
                    logStationNo.set(thirdLayerStation.getId());
                } else {
                    keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                    logStationNo.set(thirdLayerStation.getStationNoL1());
                }

            } else {
                //如果三级工位为空，调用获取太重带有下划线的工位编号方法
                String tzRobotStationNo = stationService.getTzRobotStationNo(steel_station, station);
                thirdLayerStation = stationService.getStationByNo(tzRobotStationNo);
                if (thirdLayerStation != null) {
                    String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                    if (thirdLayerStation.getStationLevel() == 1) {
                        logStationNo.set(thirdLayerStation.getId());
                    } else {
                        keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                        logStationNo.set(thirdLayerStation.getStationNoL1());
                    }
                    station = tzRobotStationNo;
                    jsonObject.put("station", station);
                }
            }
        } else if (StringUtils.isNotEmpty(steel_station)) {
            Station stationByNo = stationService.getStationByNo(steel_station);
            if (stationByNo != null) {
                if (stationByNo.getStationLevel() == 1) {
                    logStationNo.set(stationByNo.getId());
                } else {
                    logStationNo.set(stationByNo.getStationNoL1());
                }
            }
        }


//        logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】接收成功";
//        log.info(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
        if (sorted_status != null) {
            if (sorted_status == 4) {
                sorted_status = 12;
            } else if (sorted_status == 6) {
                sorted_status = 7;
            }
            String sortedStatusStr1 = dictionaryService.replace("sorted_state", sorted_status + "");
            if (StringUtils.isNotEmpty(sortedStatusStr1)) {
                keyFieldsMap.put("SORTED_STATE", sortedStatusStr1);
            } else {
                keyFieldsMap.put("SORTED_STATE", sorted_status);
            }
        }
        if (StringUtils.isNotEmpty(pallet)) {
            keyFieldsMap.put("PALLET_POSITION_NO", pallet);
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet);
            if (palletBasic != null) {
                keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
            }
        }


        if (StringUtils.isNotEmpty(steel_station)) {
            secondLayerStation = stationService.getStationByNo(steel_station);
        } else {
            if (thirdLayerStation != null) {
                secondLayerStation = stationService.getStationByNo(thirdLayerStation.getParentId());
            }
        }
        if (secondLayerStation != null) {
            String stationNo2ForKeyMap = secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName();
            keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
            if ("XTJK".equals(logStationNo.get())) {
                if (secondLayerStation.getStationLevel() == 1) {
                    logStationNo.set(secondLayerStation.getId());
                } else {
                    logStationNo.set(secondLayerStation.getStationNoL1());
                }
            }
        }
        if (StringUtils.isNotEmpty(part_model)) {
            standardPart = standardPartsService.findByID(part_model);
            if (standardPart != null) {
                List<PartSizeType> partSizeTypeList = partSizeTypeService.findListByField("sizeTypeNo", standardPart.getSize_type_no());
                if (partSizeTypeList != null && partSizeTypeList.size() > 0) {
                    for (PartSizeType partSizeType : partSizeTypeList) {
                        if (1 == partSizeType.getStatus()) {
                            keyFieldsMap.put("SIZE_TYPE_NO", partSizeType.getSizeTypeName());
                            break;
                        }
                    }
                }
            }
        }

        //（1）验证“工件型号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】工件型号（part_model）不能为空”。
        if (StringUtils.isEmpty(part_model)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件型号（part_model）不能为空";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        //（2）需验证“分拣状态”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】分拣状态（sorted_status）不能为空”。
        if (sorted_status == null) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】分拣状态（sorted_status）不能为空";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        //（3）验证“机器人或桁架工位号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】机器人或桁架工位号（station）不能为空”。注：如果三级工位编号为空，则将日志记录到监控中控“系统监控模块”。
        if (StringUtils.isEmpty(station)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】三级工位编号（station）不能为空";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        //（4）获取工位信息。根据入参的“机器人或桁架工位号”调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        Station stationByNo = sortingResultsService.getStationByNo(station);

        if (StringUtils.isEmpty(station)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】三级工位编号（station）不能为空";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        if (StringUtils.isEmpty(id)) {
            keyFieldsMap.put("DETAIL","排查步骤：请在当前日志中向上查看该工件请求托盘位置的日志，分拣系统是否由于无可用托盘或已分配给其它机器人或桁架抓取原因而不返回托盘位置。" +
                    "如果是这种情况，则联系机器人或桁架方对于分拣系统未返回托盘位置的工件不要反馈码盘结果。");
//            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】请求ID（id）不能为空";
//            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】请求ID（id）不能为空，将忽略该请求";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.info(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(id);
        if (gotPositionNotReturnResult == null) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】还未请求该工件的抓取和码放信息，不能保存结果";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        if (!gotPositionNotReturnResult.getPart_model().equals(part_model)) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件型号（part_model）在该图纸中不存在";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        keyFieldsMap.put("TASK_NO", gotPositionNotReturnResult.getTask_no());
        keyFieldsMap.put("CASING_MODEL", gotPositionNotReturnResult.getCasing_model());
        keyFieldsMap.put("SORT_NUMBER", gotPositionNotReturnResult.getSort_number());
        Station stationByNo1 = stationService.getStationByNo(logStationNo.get());
        boolean isSortingType1 = stationByNo1.getIsSortingType();//是否（自动）分拣工位
        boolean isStackType1 = stationByNo1.getIsStackType();//是否（自动）码盘工位
        // if(stationByNo1.getStationType() != Global.stationType_1102 && stationByNo1.getStationType() != Global.stationType_1203 && StringUtils.isNotEmpty(gotPositionNotReturnResult.getPallet_pre_stack_part_id())){
        //     PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("pallet_pre_stack_part_id", gotPositionNotReturnResult.getPallet_pre_stack_part_id());
        //     if (preAllocatePartRealtimes != null){
        //         keyFieldsMap.put("TASK_NO",preAllocatePartRealtimes.getTask_no());
        //         keyFieldsMap.put("CASING_MODEL",preAllocatePartRealtimes.getCasing_model());
        //         keyFieldsMap.put("SORT_NUMBER",preAllocatePartRealtimes.getSort_number());
        //         if (stationByNo1.getIsStackType() && !stationByNo1.getIsRobotLineType()) {
        //             keyFieldsMap.put("VIRTUAL_STEEL_NO",gotPositionNotReturnResult.getTask_no());
        //             keyFieldsMap.put("VIRTUAL_STEEL_PALLET_NO",gotPositionNotReturnResult.getSort_number());
        //         }
        //     }
        // }
        if (isSortingType1 || stationByNo1.getStationType() == Global.stationType_1102 || stationByNo1.getStationType() == Global.stationType_1203
                || stationByNo1.getStationType() == Global.stationType_1401 || stationByNo1.getStationType() == Global.stationType_1502) {
            keyFieldsMap.put("TASK_NO", gotPositionNotReturnResult.getTask_no());
            keyFieldsMap.put("CASING_MODEL", gotPositionNotReturnResult.getCasing_model());
            keyFieldsMap.put("SORT_NUMBER", gotPositionNotReturnResult.getSort_number());
        }
        if (isStackType1 && stationByNo1.getStationType() != Global.stationType_1401 && stationByNo1.getStationType() != Global.stationType_1502) {
            VirtualPallets virtualPallets = virtualPalletsService.findByID(gotPositionNotReturnResult.getTask_no());
            VirtualPalletParts virtualPalletParts = virtualPalletPartsService
                    .getByVirtualPalletIdAndNewSortNumber(virtualPallets.getId(),gotPositionNotReturnResult.getSort_number());
            keyFieldsMap.put("TASK_NO", virtualPallets.getTask_no());
            keyFieldsMap.put("CASING_MODEL", virtualPallets.getCasing_model());
            keyFieldsMap.put("SORT_NUMBER", virtualPalletParts.getSort_number());
            keyFieldsMap.put("VIRTUAL_STEEL_NO", gotPositionNotReturnResult.getTask_no());
            keyFieldsMap.put("VIRTUAL_STEEL_PALLET_NO", gotPositionNotReturnResult.getSort_number());
        }
        //监控中心日志----end
        /**
         * 开始验证     一部分放到了上边
         */

        boolean isSortingType = stationByNo.getIsSortingType();

        int stationTypeL1 = stationByNo.getStationTypeL1();
        if (
                stationTypeL1 == Global.stationType_1102 || stationTypeL1 == Global.stationType_1101 ||
                        stationTypeL1 == Global.stationType_1201 || stationTypeL1 == Global.stationType_1202 || stationTypeL1 == Global.stationType_1203 ||
                        stationTypeL1 == Global.stationType_1501
        ) {
            //（3）如果机器人分拣/桁架分拣/虚拟钢板分拣需验证“任务编号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】任务编号（steel_no）不能为空”。
            if (StringUtils.isEmpty(steel_no)) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】任务编号（steel_no）不能为空";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            //（4）如果机器人分拣/桁架分拣/虚拟钢板分拣需验证“套料图型号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】套料图型号（model）不能为空”。
            if (StringUtils.isEmpty(model)) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】套料图型号（model）不能为空";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            //（5）如果机器人分拣/桁架分拣/虚拟钢板分拣需验证“工件序号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】工件序号（sort_no）不能为空”。
            if (sort_no == null) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件序号（sort_no）不能为空";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }

            if (isSortingType) {
                List<PalletPreAllocatePartRealtimes> partList = palletPreAllocatePartRealtimesService.findListByField("task_no", steel_no);
                if (partList.isEmpty()) {
                    logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】任务编号（steel_no）不存在";
                    returnMap.put("flag",false);
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return returnMap;
                }
            }

            if (!id.equals(steel_no + "_" + sort_no)) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】请求ID（id）错误";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
        }


//        List<Casings> casings = casingService.findListByField("model", model);
//        if (casings.isEmpty()){
//            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】套料图型号（model）不存在";
//            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
//            returnMap.put("flag",false);
//            returnMap.put("response_result",3);
//            returnMap.put("response_data",logMsg);
//            return returnMap;
//        }
        //机器人分拣/桁架分拣为“生产任务表”中任务编号。虚拟钢板分拣为“虚拟托盘基础信息表”中的id。


        //（8）需验证“分拣状态”正确性。
        // 如果分拣状态不是1无工件、2未识别、3抓取（码盘）失败、5分拣（码盘）成功、6行程受限，
        // 则提示“从视觉子系统【接收分拣结果或码盘结果】分拣状态（sorted_status）错误”。
        if (!("1".equals(sortedStatusStr) || "2".equals(sortedStatusStr) || "3".equals(sortedStatusStr) || "4".equals(sortedStatusStr) || "5".equals(sortedStatusStr) || "6".equals(sortedStatusStr))) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】分拣状态（sorted_status）错误";
            keyFieldsMap.put("SORTED_STATE", sortedStatusStr);
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

//        if (!(sorted_status == 1 || sorted_status == 2 || sorted_status == 3 || sorted_status == 4 || sorted_status == 5 || sorted_status == 6)) {
//            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】分拣状态（sorted_status）错误";
//            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
//            returnMap.put("flag",false);
//            returnMap.put("response_result",3);
//            returnMap.put("response_data",logMsg);
//            return returnMap;
//        }


        //判断redis中是否已经保存过这个工件，如果保存过就不再保存
        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
        if (standardParts.getGrab_type() == 2) {
            boolean is_exist = redisService.synchronizedSetKey(Global.redis_alreadySavePart + steel_no + sort_no, steel_no + sort_no);
            if (is_exist) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】双抓工件已经执行过保存结果，无需再次执行";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.info(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
        }

        String stationNoL1 = stationByNo.getStationNoL1();
        //（10）判断分拣结果是否保存过。
        // 根据任务号、工件序号，
        // 通过“分拣结果基础表”、“分拣结果工位记录表”“分拣/码盘结果工件记录表”联表查询分拣状态。
        // 结果分拣状态不是“未分拣”，则提示“从视觉子系统【接收分拣结果或码盘结果】已存在保存的数据，不再保存”。
        List<Map<String, Object>> sortResultInfo = sortingResultsService.getSortingResultInfo(steel_no, sort_no, station);
        if (!sortResultInfo.isEmpty()) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】已存在保存的数据，不再保存";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        //（14）判断工件是否请求过。
        //根据入参的id从“已请求托盘位置未返回码盘结果表”查询数据，
        // 如果数据不存在，则提示“从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件未进行分配，不可进行保存操作”。
    /*    GotPositionNotReturnResult getGotPositionNotReturnResultServiceByID = getGotPositionNotReturnResultService.findByID(id);
        if (getGotPositionNotReturnResultServiceByID == null) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件未进行分配，不可进行保存操作";
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
            return false;
        }*/

        //（9）根据第（1）步获取的一级工位类型不是1101（机器人分拣到运动传送）和1202（桁架分拣到运动链板线）时。需要验证下面项：
        if (stationTypeL1 != Global.stationType_1101 && stationTypeL1 != Global.stationType_1202) {
            //①　验证“托盘位置编号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】托盘位置编号（pallet）不能为空”。
            if (StringUtils.isEmpty(pallet)) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】托盘位置编号（pallet）不能为空";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            //②　验证“网格号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】网格号（pallet_area_no）不能为空”。
            if (StringUtils.isEmpty(pallet_area_no)) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】托盘已码放工件记录ID（pallet_area_no）不能为空";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
       /*     GotPositionNotReturnResult getGotPositionNotReturnResultServiceByID = getGotPositionNotReturnResultService.findByID(id);
            if(getGotPositionNotReturnResultServiceByID == null){
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件未进行分配，不可进行码放操作";
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
                return false;
            }*/
            String pallet_pre_stack_part_id = gotPositionNotReturnResult.getPallet_pre_stack_part_id();
            //②　验证“网格号”是否存在
            PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(pallet_area_no);
            if (palletPostStackPart == null || !pallet_area_no.equals(pallet_pre_stack_part_id)) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】托盘已码放工件记录ID（pallet_area_no）错误";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            //③　验证“托盘编号”是否为空。如果为空，则提示“从视觉子系统【接收分拣结果或码盘结果】托盘编号（pallet_id）不能为空”。
            if (StringUtils.isEmpty(pallet_id)) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】托盘编号（pallet_id）不能为空";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            PalletBasic palletBasic = palletBasicService.findByID(pallet_id);
            if (palletBasic == null) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】托盘编号（pallet_id）不存在";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            if (!pallet.equals(palletBasic.getPallet_position_id())) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】托盘编号（pallet_id）与托盘位置编号（pallet）不匹配";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
        }

        if (standardPart == null) {
            logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件型号（part_model）不存在";
            returnMap.put("flag",false);
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        if (isSortingType) {
            List<PalletPreAllocatePartRealtimes> listByField = palletPreAllocatePartRealtimesService.findListByField("casing_model", model);
            if (listByField.isEmpty()) {
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】套料图型号（model）不存在";
                returnMap.put("flag",false);
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }


//            PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByParams(steel_no, String.valueOf(sort_no), part_model, station);
//            if (preAllocatePartRealtimes==null){
//                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件未进行分配，不可进行码放操作";
//                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
//                returnMap.put("flag",false);
//                returnMap.put("response_result",3);
//                returnMap.put("response_data",logMsg);
//                return returnMap;
//            }else {
//                int status = preAllocatePartRealtimes.getStatus();
////                int allocated = preAllocatePartRealtimes.getAllocated();
////                if (allocated!=1){
////                    logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件未进行分配，不可进行码放操作";
////                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
////                    returnMap.put("flag",false);
///                     returnMap.put("response_result",3);
///                     returnMap.put("response_data",logMsg);
///                     return returnMap;
////                }
//                if (status ==1 ||status ==4){
//                    logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件已分拣，不可进行码放操作";
//                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
//                    returnMap.put("flag",false);
//                    returnMap.put("response_result",3);
//                    returnMap.put("response_data",logMsg);
//                    return returnMap;
//                }
//
//                if (status==3){
//                    logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件无法分拣，不可进行码放操作";
//                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
//                    returnMap.put("flag",false);
//                    returnMap.put("response_result",3);
//                    returnMap.put("response_data",logMsg);
//                    return returnMap;
//                }
//
//                if (status != 2){
//                    logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件未进行分配，不可进行码放操作";
//                    log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
//                    returnMap.put("flag",false);
//                    returnMap.put("response_result",3);
//                    returnMap.put("response_data",logMsg);
//                    return returnMap;
//                }
//            }
        }
//        if (StringUtils.isNotEmpty(pallet_area_no)){
//            GotPositionNotReturnResult byPalletPositionIdAndSortNumber = getGotPositionNotReturnResultService.getByPalletPositionIdAndSortNumber(pallet_area_no, sort_no);
//            if (byPalletPositionIdAndSortNumber==null){
//                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】工件未请求，不可进行码放操作";
//                log.error(logService.formatMap(logMsg, logStationNo.get(), requestStr, keyFieldsMap));
//                returnMap.put("flag",false);
//                returnMap.put("response_result",3);
//                returnMap.put("response_data",logMsg);
//                return returnMap;
//            }
//        }


        keyFieldsMap.put("MODULE", "分拣码盘记录");
        if (!StringUtils.isEmpty(pallet_area_no)) {
            String[] strings = new String[2];
            strings[0] = "分拣码盘记录";
            strings[1] = "托盘记录";
            keyFieldsMap.put("MODULE", strings);
        }

        returnMap.put("flag",true);
        returnMap.put("response_result","0");
        returnMap.put("response_data",logMsg);
        return returnMap;
    }

    /**
     * 分拣系统保存工件分拣或码盘结果的数据接口 逻辑处理
     *
     * @param jsonObject
     * @param logStationNo
     * @return
     */
    public Map<String, Object> process(JSONObject jsonObject, AtomicReference<String> logStationNo, LinkedHashMap<String, Object> keyFieldsMap, String request_log_id,int place) {
        Map<String, Object> resultDate = new HashMap<>();
        String palletDetailStr = "", palletPartStr = "";
        resultDate.put("flag", false);
        resultDate.put("palletDetailStr", palletDetailStr);
        resultDate.put("palletPartStr", palletPartStr);
        //（1）解析JSONObject中的
        // 分拣或码盘时间、机器人或桁架工位号、任务编号、套料图型号、工件序号、工件型号、分拣状态、托盘位置编号、工件绑定矩形左上角占用的网格、托盘编号和需要打码的内容。
        //id	String	是	returnPart或者returnPallet返回的id
        //detection_time	DateTime	是	分拣或码盘时间
        String jsonString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        String detection_time = jsonObject.getString("detection_time");
        String requestId = jsonObject.getString("id");
        //station	String	是	机器人或桁架工位号，根据机器人或桁架工位号可以查询出相应的停靠位。
        String station = jsonObject.getString("station");
        //steel_station	String	是	钢板工位号，停靠位，忽略该字段。
        String steel_station = jsonObject.getString("steel_station");
        //steel_no	String	否	任务编号（原钢板编号），即task_no。如果是码盘区域的虚拟钢板，则为批次号。如果是传送带码盘区域，则没有钢板编号，该值为null。
        String steel_no = jsonObject.getString("steel_no");
        //model	String	否	套料图型号。如果是码盘区域的虚拟钢板，则为批次号。如果没有钢板编号，则该值为null。
        String model = jsonObject.getString("model");
        //sort_no	Int	是	工件序号。如果没有钢板编号，则该值为null。
        Integer sort_no = jsonObject.getInteger("sort_no");
        //part_model	String	是	工件型号
        String part_model = jsonObject.getString("part_model");
        //sorted_status	Int	是	分拣状态,1无工件、2未识别、3抓取失败、4码盘失败、5分拣（码盘）成功、6行程受限
        Integer sorted_status = jsonObject.getInteger("sorted_status");
        //pallet	String	是	托盘位置编号，即pallet_position_no。分拣系统内部托盘位置唯一标识。如果不需要托盘，则为空或null
        String pallet = jsonObject.getString("pallet");
        //pallet_area_no	String	是	工件绑定矩形左上角占用的网格：【网格行号】+“,”+【网格列号】
        String pallet_area_no = jsonObject.getString("pallet_area_no");
        //pallet_id	String	是	托盘编号，托盘唯一编号，即pallet_no。如果不需要托盘或是虚拟托盘，则该值为空或null。
        String pallet_id = jsonObject.getString("pallet_id");
        //qr_code	String	否	需要打码的内容，如果打码失败和异常该值为空，如果没有随动打码该值为空
        String qr_code = jsonObject.getString("qr_code");
        keyFieldsMap.put("GRAPH_CODE_CONTENT", qr_code);
        Date end_time = new Date();
        Date startTime = new Date();
        Date sortStartTime = new Date();
        //工件唯一id
        String part_id = jsonObject.getString("part_id");
        Station stationByNoL3 = sortingResultsService.getStationByNo(station);
        int stationType = stationByNoL3.getStationTypeL1();
        if (1900 < stationType && stationType < 1999) {
            noSortingSaveResult(jsonObject);
            resultDate.put("flag", true);
            resultDate.put("palletDetailStr", palletDetailStr);
            resultDate.put("palletPartStr", palletPartStr);
            return resultDate;
        }
        boolean isSortingType1 = stationByNoL3.getIsSortingType();
        if (stationByNoL3.getStationLevel() == 3) { //机器人不传steel_station过来，这里获取一下
            steel_station = stationByNoL3.getParentId();
        }
        //获取停靠位对应的分拣策略和工位类型。调用“调取缓存数据通用方法”中的getStationByNo方法，获取分拣策略、一级工位类型和是否虚拟钢板工位
        Station secondLayerStation = standardPartsService.getStationByNo(steel_station);
        int sorting_strategy = secondLayerStation.getSortingStrategy();//分拣策略
        int sortingStrategyOfSortingType = secondLayerStation.getSortingStrategyOfSortingType();
        int stationTypeL1 = secondLayerStation.getStationTypeL1();//一级工位类型
        boolean isVirtualSteel = secondLayerStation.getIsVirtualSteel();//是否虚拟钢板工位
        //可能是2级工位，也可能是3级工位
        String palletPreStackPartId = "";
        String lockStationNo = station;
        try {
            //iicpLock.stationLock(station);
            if (StringUtils.isNotEmpty(steel_no)) {
                Tasks forLockTask = receiveTaskService.findByID(steel_no);
                if (forLockTask != null) {
                    int forceFinishStatus = forLockTask.getForce_finish_status();
                    if (forceFinishStatus == 1 && StringUtils.isNotEmpty(steel_station)) {
                        lockStationNo = steel_station;
                        iicpLock.stationLock(lockStationNo);
                    }
                }
            }
            String id = jsonObject.getString("id");
            String key = Global.redis_partRequestId + id;
            String key1 = Global.redis_partPreStackPart + id;
            redisService.delPalletPartDataFromRedis(id);

            keyFieldsMap.put("PALLET_NO", pallet_id);
            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--redis清除缓存数据--iicpWeb:part:RequestId:" + key, logStationNo.get(), jsonString, keyFieldsMap));
            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--redis清除缓存数据--iicpWeb:part:PreStackPart:" + key, logStationNo.get(), jsonString, keyFieldsMap));

            //获取当前工件id。如果第（2）步获取的“是否为虚拟钢板”为是，
            // 则根据任务编号和工件序号从“托盘预分配工件实时表”中获取id，否则根据任务编号和工件序号从“虚拟托盘工件表”获取获取工件id
            String currentPartId = null;
            String taskNo = "";
            StringBuilder station3 = new StringBuilder();
            String partNo = "";
            Integer size_type_no = null;
            Integer resultSortNo = null;
            String pvc_box_no = "";//小塑箱编号
            String stationNo3ForSortingResult = stationByNoL3.getStationNo();

            StringBuilder graph_code_content = new StringBuilder();
            StringBuilder plain_code_content = new StringBuilder();

            if (isVirtualSteel) {
                // VirtualPalletParts virtualPalletParts = virtualPalletPartsService.getByidAndSortNumber(steel_no, sort_no);
                VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findTaskNoAndSortNumber(steel_no, sort_no);

                if (virtualPalletParts != null) {
                    resultSortNo = virtualPalletParts.getSort_number();
                    int grabType = virtualPalletParts.getGrab_type();
                    if (2 == grabType) {
                        stationNo3ForSortingResult = virtualPalletParts.getStation_no3();
                    }
                    taskNo = virtualPalletParts.getTask_no();
                    currentPartId = virtualPalletParts.getId();
                    station3.append(virtualPalletParts.getStation_no3());
                    size_type_no = virtualPalletParts.getSize_type_no();
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.
                            findByParams(taskNo, virtualPalletParts.getSort_number() + "", virtualPalletParts.getPart_model(),
                                    virtualPalletParts.getSort_station_no3());
                    if (palletPreAllocatePartRealtimes != null) {
                        partNo = palletPreAllocatePartRealtimes.getPart_no();
                        graph_code_content.append(palletPreAllocatePartRealtimes.getGraph_code_content());
                        plain_code_content.append(palletPreAllocatePartRealtimes.getPlain_code_content());
                        pvc_box_no = palletPreAllocatePartRealtimes.getPvc_box_no();
                    } else {
                        PalletPreAllocatePartHistories palletPreAllocatePartHistories = palletPreAllocatePartHistoriesService.
                                findByTaskNoAndSortNumber(taskNo, virtualPalletParts.getSort_number());
                        if (palletPreAllocatePartHistories != null) {
                            partNo = palletPreAllocatePartHistories.getPart_no();
                            graph_code_content.append(palletPreAllocatePartHistories.getGraph_code_content());
                            plain_code_content.append(palletPreAllocatePartHistories.getPlain_code_content());
                            pvc_box_no = palletPreAllocatePartHistories.getPvc_box_no();
                        }
                    }
                }
                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--获取虚拟钢板工件信息", logStationNo.get(), jsonString + JSON.toJSONString(virtualPalletParts), keyFieldsMap));
            } else {
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("request_id", requestId);
                if (palletPreAllocatePartRealtimes != null) {
                    graph_code_content.append(palletPreAllocatePartRealtimes.getGraph_code_content());
                    plain_code_content.append(palletPreAllocatePartRealtimes.getPlain_code_content());
                    pvc_box_no = palletPreAllocatePartRealtimes.getPvc_box_no();
                    //清除getPallet时存储到数据库的实时表ID
                    redisService.del(Global.redis_locks + "pallet_pre_allocate_part_realtimes:" + palletPreAllocatePartRealtimes.getId());
                    redisService.del(Global.redis_locks + Global.pallet_pre_allocate_part_realtimes_out + palletPreAllocatePartRealtimes.getId());
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--获取工件预分配实时信息", logStationNo.get(), jsonString + JSON.toJSONString(palletPreAllocatePartRealtimes), keyFieldsMap));
                    partNo = palletPreAllocatePartRealtimes.getPart_no();
                    currentPartId = palletPreAllocatePartRealtimes.getId();
                    station3.append(palletPreAllocatePartRealtimes.getSort_station());
                    size_type_no = palletPreAllocatePartRealtimes.getSize_type_no();
                    taskNo = palletPreAllocatePartRealtimes.getTask_no();
                    //TODO:修改bug8635，sgs20240325
                    if (null == sort_no) {
                        sort_no = palletPreAllocatePartRealtimes.getSort_number();
                    }
                    resultSortNo = sort_no;
                    if (sorting_strategy >= 50 || sortingStrategyOfSortingType >= 50) {
                        palletPreStackPartId = palletPreAllocatePartRealtimes.getPallet_pre_stack_part_id();
                    }
                } else {
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--获取工件预分配实时信息失败", logStationNo.get(), jsonString, keyFieldsMap));
                }
            }

            // 2023.8.2新增
//        //①　如果工位类型为“1101”或“1202”或“1102”或“1203”或“1201”则：
//        if (stationTypeL1 == 1101 || stationTypeL1 == 1202 || stationTypeL1 == 1102
//                || stationTypeL1 == 1203 || stationTypeL1 == 1201) {
//
//            //根据任务编号、套料图型号和工件序号从“已请求托盘位置未返回码盘结果表”删除对应数据。
//            gotPositionNotReturnResultService.deleteByTaskNoAndModelAndSortNo(steel_no, model, sort_no);
//        } else if (stationTypeL1 == 1401 || stationTypeL1 == 1502) {
//            //如果入参三级工位为二级工位，则根据工件型号和二级工位编号从“已请求托盘位置未返回码盘结果表”
//            // 删除任务编号为空且时间最早的记录。
//            if (stationByNoL3.getStationLevel() == 2) {
//                gotPositionNotReturnResultService.deleteByPartModelAndStationNo2(part_model, station);
//            } else if (stationByNoL3.getStationLevel() == 3) {
//                //如果入参三级工位为三级工位，则根据工件型号和三级工位编号从“已请求托盘位置未返回码盘结果表”
//                // 删除任务编号为空且时间最早的记录。
//                gotPositionNotReturnResultService.deleteByPartModelAndStationNo3(part_model, station);
//            }
//        } else if (stationTypeL1 == 1501) {
//            //根据分配托盘编号（入参为钢板编号）和工件序号从“已请求托盘位置未返回码盘结果表”删除对应数据。
//            gotPositionNotReturnResultService.deleteByPalletAndSortNo(steel_no, sort_no);
//        }
            //2023.8.2新增 结束


            //（2）创建并实例化全局“托盘位置锁”集合变量
            // public static Map<String palletPosition, ReentrantLock lock>
            // palletPositionLocksSave。palletPosition是托盘位置编号，一个托盘位置编号对应一把锁lock，不论该托盘位置是否启用。
//        ReentrantLock reentrantLock = new ReentrantLock();
//        palletPositionLocksSave.put(pallet, reentrantLock);


            /**
             * 2023-12-16  新增逻辑
             * （6）如果入参二级工位实体中是否虚拟钢板为是或如果入参二级工位实体中“是否（自动）码盘工位”为是和“是否机器人小件输送线工位”为是，
             * 则调用“还原工件数据到托盘预分配工件实时表公共方法”。
             * 如果入参二级工位实体中是否虚拟钢板为是，入参未停靠位实体，任务编号和工件序号。
             * 如果入参二级工位实体中“是否（自动）码盘工位”为是和“是否机器人小件输送线工位”为是,入参为打码内容和工件型号。
             */
            Station stationLevel3 = stationService.getStationByNo(station);


            boolean isRobotLineType = false;
            boolean isStackType = false;
            boolean isVirtual = false;
            boolean isTrussLineType = false;
            if (stationLevel3 != null) {
                isVirtual = stationLevel3.getIsVirtualSteel();
                isStackType = stationLevel3.getIsStackType();
                isRobotLineType = stationLevel3.getIsRobotLineType();
                isTrussLineType = stationLevel3.getIsTrussLineType();
            }
            if (isVirtual || (isStackType && (isRobotLineType|| isTrussLineType))) {
                if (isVirtual) {//如果入参二级工位实体中是否虚拟钢板为是，入参未停靠位实体，任务编号和工件序号。
                    palletPreAllocatePartRealtimesService.restorePartDataToPalletPreAllocate(stationLevel3, steel_no, null, StringUtils.getStringValue(sort_no), null, null, "1");
                } else if (isStackType && (isRobotLineType|| isTrussLineType)) {//如果入参二级工位实体中“是否（自动）码盘工位”为是和“是否机器人小件输送线工位”为是,入参为打码内容和工件型号。
                    palletPreAllocatePartRealtimesService.restorePartDataToPalletPreAllocate(null, null, part_model, null, qr_code, requestId, "1");
                }
            }

            //如果“是否（自动）码盘工位”为是则将工件插入到“分拣/码盘结果工件记录表”，
            // 其中“数据类型（data_type）”为“3（码盘记录）”，
            // “分拣结果工位记录ID”字段为固定值为“STOCK”，

            if (isStackType) {
                //①　获取已请求的工件数据。
                //如果“是否使用虚拟钢板”为“true”时，则根据入参的钢板编号和工件序号从“虚拟托盘工件表”查询获取工件数据，否则根据入参的“id”从“已请求工件信息（托盘位置）未返回码盘结果表”获取工件数据。
                String requestPartTaskNo = "";
                Integer requestPartSortNo = 0;
                Integer requestPartPutSortNo = 0;

                if (isVirtual) {
//                    VirtualPalletParts virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndPartModelAndSortNumber(steel_no,null,sort_no);
                    VirtualPalletParts virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(steel_no, sort_no);
                    if (virtualPalletParts != null) {
                        requestPartTaskNo = virtualPalletParts.getTask_no();
                        requestPartSortNo = virtualPalletParts.getSort_number();
                        requestPartPutSortNo = virtualPalletParts.getNew_sort_number();
                    } else {
                        log.debug(logService.formatMap("【调试支持】【保存分拣码盘结果】未获取到获取虚拟托盘工件数据", logStationNo.get(), jsonString, keyFieldsMap));
                    }
                } else {
                    GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(requestId);
                    if (gotPositionNotReturnResult != null) {
                        requestPartTaskNo = gotPositionNotReturnResult.getTask_no();
                        requestPartSortNo = gotPositionNotReturnResult.getSort_number();
                    } else {
                        log.debug(logService.formatMap("【调试支持】【保存分拣码盘结果】未获取到已请求工件信息（托盘位置）未返回码盘结果表数据", logStationNo.get(), jsonString, keyFieldsMap));
                    }
                }
                //②　根据任务编号和工件序号从“分拣/码盘结果工件记录表”存在记录，则根据任务编号和工件序号从“分拣/码盘结果工件记录表”中删除码盘数据。
                sortingResultPartsService.delByTaskNoAndSortNo(requestPartTaskNo, requestPartSortNo, "STOCK");

                SortingResultParts sortingResultParts = new SortingResultParts();
                sortingResultParts.setData_type(3);
                sortingResultParts.setId(UUIDGenerator.getUUID());
                sortingResultParts.setPart_model(part_model);
                sortingResultParts.setSorting_result_station_id("STOCK");
                sortingResultParts.setStation_no(stationLevel3.getStationNoL1());
                sortingResultParts.setStation_no2(steel_station);
                sortingResultParts.setStation_no3(stationNo3ForSortingResult);

                sortingResultParts.setStart_time(startTime);
                sortingResultParts.setEnd_time(startTime);
                sortingResultParts.setPallet_no(pallet_id);
                sortingResultParts.setPallet_position_no(pallet);
                sortingResultParts.setPart_no(partNo);
//                sort_no = sort_no == null ? 0 : sort_no;
//                sortingResultParts.setSort_number(sort_no);
                sortingResultParts.setSize_type_no(size_type_no == null ? 0 : StringUtils.getIntegerValue(size_type_no));
                int saveSortedStatus = sorted_status;
                if (sorted_status == 4) {
                    saveSortedStatus = 12;
                } else if (sorted_status == 6) {
                    saveSortedStatus = 7;
                }
                sortingResultParts.setSorted_state(saveSortedStatus);
                StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
                if (standardParts != null) {
//                sortingResultParts.setPart_no(standardParts.getPart_model_no());
                    sortingResultParts.setSize_type_id(standardParts.getSize_type_id());
                    standardParts.setSize_type_no(standardParts.getSize_type_no());
                }

                //如果上面的“预分配实时表”中的“小塑箱编号”为“VRE”，则小塑箱编号也设置为“VRE”
                if ("VRE".equals(pvc_box_no)){
                    sortingResultParts.setPvc_box_no("VRE");
                }

                //“任务编号”为“已请求的工件数据”中的“任务编号”，“工件序号”为“已请求的工件数据”中的“工件序号”，“是否使用虚拟钢板”为“true”时“放置工件序号”为“原钢板上工件序号”，否则为“已请求的工件数据”中的“工件序号”。
                sortingResultParts.setTask_no(requestPartTaskNo);
                sortingResultParts.setSort_number(requestPartSortNo);
                sortingResultParts.setNew_sort_number(requestPartPutSortNo);

                sortingResultPartsService.save(sortingResultParts);

            }

            /**
             * 2023 12 25 段传旭 新增 如果是码盘工位的保存，需要保存的结果表
             */
            //  TODO:修改太重bug7970改的这里sgs20240105-1611
//            if (isStackType && !isVirtualSteel){
//                SortingResultParts sortingResultParts = new SortingResultParts();
//                sortingResultParts.setId(UUIDGenerator.getUUID());
//                sortingResultParts.setPart_model(part_model);
//                sortingResultParts.setSorting_result_station_id("STOCK");
//                sortingResultParts.setStation_no(stationLevel3.getStationNoL1());
//                sortingResultParts.setStation_no2(steel_station);
//                sortingResultParts.setStation_no3(stationByNoL3.getStationNo());
//                Date startTime = new Date();
//                sortingResultParts.setStart_time(startTime);
//                sortingResultParts.setEnd_time(startTime);
//                sortingResultParts.setPallet_no(pallet_id);
//                sortingResultParts.setPallet_position_no(pallet);
//                sortingResultParts.setPart_no(partNo);
//                sortingResultParts.setSize_type_no(size_type_no==null?0:StringUtils.getIntegerValue(size_type_no));
//                int saveSortedStatus = sorted_status;
//                if (sorted_status == 4) {
//                    saveSortedStatus = 3;
//                } else if (sorted_status == 6) {
//                    saveSortedStatus = 7;
//                }
//                sortingResultParts.setSorted_state(saveSortedStatus);
//                StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
//                if (standardParts!= null) {
////                sortingResultParts.setPart_no(standardParts.getPart_model_no());
//                    sortingResultParts.setSize_type_id(standardParts.getSize_type_id());
//                    standardParts.setSize_type_no(standardParts.getSize_type_no());
//                }
//                sortingResultPartsService.save(sortingResultParts);
//
//                sortingResultPartsService.debug("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】 保存“分拣/码盘结果工件记录表(sorting_result_parts)”数据表数据",
//                        logStationNo.get(),JSON.toJSONString(sortingResultParts),keyFieldsMap);
//            }
            //修改“分拣/码盘结果工件记录表”。
            // 根据任务号、机器人或桁架工位号、工件型号、工件序号，
            // 联表从【分拣结果基础表】、【分拣结果工位记录表】和【分拣/码盘结果工件记录表】获取工件信息，更新分拣状态、结束时间（当前时间）等字段。
            //如果分拣状态为6（行程受限无法抓取），则存入“分拣/码盘结果工件记录表”中分拣状态为7（行程受限无法抓取）。
            List<Map<String, Object>> sortingResultInfo = sortingResultsService.getSortingResultInfo(steel_no, part_model, station3.toString(), sort_no);
            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--获取分拣结果信息1", logStationNo.get(), jsonString + JSON.toJSONString(sortingResultInfo), keyFieldsMap));
            //单桁架查不到数据，用双桁架再查一下
            String doubleTrussStation = null;
            if (sortingResultInfo == null || sortingResultInfo.isEmpty()) {
                List<Station> stationList = stationService.getStation3sByParentId(steel_station);
                for (Station stationL3 : stationList) {
                    if (stationL3.getIsDoubleTruss()) {
                        doubleTrussStation = stationL3.getStationNo();
                        break;
                    }
                }
            }
            if (StringUtils.isNotEmpty(doubleTrussStation)) {
                sortingResultInfo = sortingResultsService.getSortingResultInfo(steel_no, part_model, doubleTrussStation, sort_no);
            }
            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--获取分拣结果信息2", logStationNo.get(), jsonString + JSON.toJSONString(sortingResultInfo), keyFieldsMap));


            if (!sortingResultInfo.isEmpty()) {

                Station stationLevel3Temp = sortingResultsService.getStationByNo(station3.toString());
                boolean isSortingType = stationLevel3Temp.getIsSortingType();
                boolean hasRealPallets = stationLevel3Temp.getHasRealPallets();

                Map<String, Object> map = sortingResultInfo.get(0);
                String sorting_result_parts_id = StringUtils.getStringValue(map.get("sorting_result_parts_id"));
                SortingResultParts sortingResultParts = sortingResultPartsService.findByID(sorting_result_parts_id);
                sortStartTime = sortingResultParts.getStart_time();
                int saveSortedStatus = sorted_status;
                if (sorted_status == 4) {
                    saveSortedStatus = 12;
                } else if (sorted_status == 6) {
                    saveSortedStatus = 7;
                }
                sortingResultParts.setSorted_state(saveSortedStatus);
                sortingResultParts.setEnd_time(end_time);
                //如果“是否（自动）分拣工位”为是，并且“是否拥有实物托盘”为是，
                // 修改“分拣/码盘结果工件记录表”，其中“数据类型（data_type）”为“2（分拣+码盘记录）”，
                // 否则修改“分拣/码盘结果工件记录表”，
                // 其中“数据类型（data_type）”为“1（分拣记录）”。
                if (isSortingType && hasRealPallets) {
                    sortingResultParts.setData_type(2);
                } else {
                    sortingResultParts.setData_type(1);
                }
                sortingResultPartsService.save(sortingResultParts);
            }

            //TODO 8.4.4.2.行程受限，调用“反馈行程受限异常信号”接口
            if (sorted_status == 6) {

                SortingResultParts sortingResultParts = sortingResultPartsService.findByTaskAndSortNo(taskNo, resultSortNo, stationByNoL3);
                String resultStation = sortingResultParts.getStation_no3();
//                String resultStation = station;

                if (stationTypeL1 == Global.stationType_1101 || stationTypeL1 == Global.stationType_1202
                ) {
                    //task_no:入参任务编号（钢板编号）。
                    //casing_model:入参套料图型号。
                    //station_no:入参机器人/桁架工位编号。
                    //part_model:入参工件型号。
                    //pallet_position_no:空字符串。
                    //message：空字符串。
                    String url = casingService.getInterfaceUrl("1113",logStationNo.get(),true);
                    if (StringUtils.isNotEmpty(url)) {
                        Integer finalSort_no2 = sort_no;
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    Thread.sleep(500);
                                } catch (InterruptedException e) {
                                    throw new RuntimeException(e);
                                }
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--反馈行程受限异常信号开始1", logStationNo.get(), jsonString, keyFieldsMap));
                                limitedTravelService.limitedTravel(steel_no, model, resultStation, part_model, "", "", url, finalSort_no2, steel_no);
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--反馈行程受限异常信号结束1", logStationNo.get(), jsonString, keyFieldsMap));
                            }
                        }).start();
                    }

                }
                if (stationTypeL1 == Global.stationType_1401 || stationTypeL1 == Global.stationType_1502
                        || stationTypeL1 == Global.stationType_1102 || stationTypeL1 == Global.stationType_1203
                ) {
                    //task_no:根据“获取工件相关信息”获取。
                    //casing_model:根据“获取工件相关信息”获取。
                    //station_no:入参机器人/桁架工位编号。
                    //part_model:入参工件型号。
                    //pallet_position_no:入参的托盘位置编号。
                    //message：空字符串。
                    //调用“获取工件相关信息子方法”获取任务编号，工件型号，工件序号，套料图型号，分拣停靠位和分拣策略。
                    String url = casingService.getInterfaceUrl("1113",logStationNo.get(),true);
                    if (StringUtils.isNotEmpty(url)) {
                        JSONObject partInfo = getPartInfo(part_model, requestId);//TODO 待修改完善
                        String task_no = partInfo.getString("task_no");
                        String casing_model = partInfo.getString("casing_model");
                        Integer finalSort_no2 = sort_no;
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    Thread.sleep(500);
                                } catch (InterruptedException e) {
                                    throw new RuntimeException(e);
                                }
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--反馈行程受限异常信号开始2", logStationNo.get(), jsonString, keyFieldsMap));
                                limitedTravelService.limitedTravel(task_no, casing_model, resultStation, part_model, pallet, "", url, finalSort_no2, stationTypeL1 == Global.stationType_1401 ? "" : steel_no);
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--反馈行程受限异常信号结束2", logStationNo.get(), jsonString, keyFieldsMap));
                            }
                        }).start();
                    }

                }
                if (stationTypeL1 == Global.stationType_1501) {
                    //task_no:入参任务编号（批次号）。
                    //casing_model:入参套料图型号。
                    //station_no：机器人/桁架工位。
                    //part_model：入参的工件型号。
                    //pallet_position_no：入参的托盘位置编号。
                    //message：空字符串
                    String url = casingService.getInterfaceUrl("1113",logStationNo.get(),true);
                    JSONObject partInfo = getPartInfo(part_model, requestId);//TODO 待修改完善
                    String task_no = partInfo.getString("task_no");
                    String casing_model = partInfo.getString("casing_model");
                    if (StringUtils.isNotEmpty(url)) {
                        Integer finalSort_no2 = sort_no;
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    Thread.sleep(500);
                                } catch (InterruptedException e) {
                                    throw new RuntimeException(e);
                                }
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--反馈行程受限异常信号开始3", logStationNo.get(), jsonString, keyFieldsMap));
                                limitedTravelService.limitedTravel(task_no, casing_model, resultStation, part_model, pallet, "", url, finalSort_no2, steel_no);
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--反馈行程受限异常信号结束3", logStationNo.get(), jsonString, keyFieldsMap));
                            }
                        }).start();

                    }

                }

            }

            //8.4.4.2.1.1分拣失败或行程受限，调用“单个工件托盘数据回退”公共方法
            //说明：分拣状态为“1（无工件）、2（未识别）、3（分拣失败）”、4（码盘失败）时都为分拣失败。分拣状态为“6（行程受限）”。
            //调用“单个工件托盘数据回退”公共方法。
            if (sorted_status == 6 || sorted_status == 1 || sorted_status == 2 || sorted_status == 3 || sorted_status == 4) {

                if (stationTypeL1 == Global.stationType_1401 || stationTypeL1 == Global.stationType_1502) {
                    //task_no:根据“获取工件相关信息”获取。
                    //station_no：根据“获取工件相关信息”获取。
                    //part_model：入参工件型号。
                    //sort_number：根据“获取工件相关信息”获取。
                    //sorting_strategy：根据上文获取分拣策略。
                    //station_type：根据上文获取工位类型。
                    //pallet_position_no：入参的托盘位置编号。
                    //pallet_no：入参的托盘编号。
                    JSONObject partInfo = getPartInfo(part_model, requestId);//TODO 待修改完善
                    String task_no = partInfo.getString("task_no");
                    String station_no = partInfo.getString("station_no");
                    int sort_number = partInfo.getInteger("sort_number");
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--单个工件托盘数据回退开始1", logStationNo.get(), jsonString, keyFieldsMap));
                    try {
                        iicpLock.palletLock(pallet);
                        Boolean isLayFlatStackingFirstPart = jsonObject.getBoolean("isLayFlatStackingFirstPart");
                        Boolean isLastOnePart = jsonObject.getBoolean("isLastOnePart");
                        Map<String, Object> resultData = palletizerStrategy1.singlePartPredistributionRollback(task_no, steel_station, part_model, sort_number, sorting_strategy, stationTypeL1, pallet, pallet_id, sorted_status, requestId, request_log_id,isLayFlatStackingFirstPart,isLastOnePart);
                        palletDetailStr = StringUtils.getStringValue(resultData.get("palletDetailStr"));
                        palletPartStr = StringUtils.getStringValue(resultData.get("palletPartStr"));
                    } finally {
                        iicpLock.unPalletLock(pallet);
                    }
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--单个工件托盘数据结束1", logStationNo.get(), jsonString, keyFieldsMap));
                }
                if (stationTypeL1 == Global.stationType_1102 || stationTypeL1 == Global.stationType_1203 || stationTypeL1 == Global.stationType_1201) {
                    //task_no:入参任务编号（钢板编号）。
                    //station_no：入参停靠位。
                    //part_model：入参工件型号。
                    //sort_number：入参工件序号。
                    //sorting_strategy：根据上文获取分拣策略。
                    //station_type：根据上文获取工位类型。
                    //pallet_position_no：入参的托盘位置编号。
                    //pallet_no：入参的托盘编号。
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--单个工件托盘数据回退开始2", logStationNo.get(), jsonString, keyFieldsMap));
                    try {
                        iicpLock.palletLock(pallet);
                        Boolean isLayFlatStackingFirstPart =jsonObject.getBoolean("isLayFlatStackingFirstPart");
                        Boolean isLastOnePart = jsonObject.getBoolean("isLastOnePart");
                        Map<String, Object> resultData = palletizerStrategy1.singlePartPredistributionRollback(steel_no, steel_station, part_model, sort_no, sorting_strategy, stationTypeL1, pallet, pallet_id, sorted_status, requestId, request_log_id,isLayFlatStackingFirstPart,isLastOnePart);
                        palletDetailStr = StringUtils.getStringValue(resultData.get("palletDetailStr"));
                        palletPartStr = StringUtils.getStringValue(resultData.get("palletPartStr"));
                    } finally {
                        iicpLock.unPalletLock(pallet);
                    }
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--单个工件托盘数据回退结束2", logStationNo.get(), jsonString, keyFieldsMap));

                }
                int sortingStrategy = stationByNoL3.getSortingStrategy();
                if (stationTypeL1 == Global.stationType_1101 || stationTypeL1 == Global.stationType_1202) {

                    if (sortingStrategy == 50) {
                        String palletPositionNo = "";
                        String palletNo = "";
                        PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("request_id", requestId);
                        if (preAllocatePartRealtimes != null) {
                            palletPositionNo = preAllocatePartRealtimes.getPallet_position_no();
                            palletNo = preAllocatePartRealtimes.getPallet_no();
                        }
                        //task_no:入参任务编号（钢板编号）。
                        //station_no：入参停靠位。
                        //part_model：入参工件型号。
                        //sort_number：入参工件序号。
                        //sorting_strategy：根据上文获取分拣策略。
                        //station_type：根据上文获取工位类型。
                        //pallet_position_no：空字符串。
                        //pallet_no：空字符串。
                        log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--单个工件托盘数据回退开始3", logStationNo.get(), jsonString, keyFieldsMap));
                        try {
                            iicpLock.palletLock(palletPositionNo);
                            Boolean isLayFlatStackingFirstPart = jsonObject.getBoolean("isLayFlatStackingFirstPart");
                            Boolean isLastOnePart = jsonObject.getBoolean("isLastOnePart");
                            Map<String, Object> resultData = palletizerStrategy1.singlePartPredistributionRollback(steel_no, steel_station, part_model, sort_no, sorting_strategy, stationTypeL1, palletPositionNo, palletNo, sorted_status, requestId, request_log_id,isLayFlatStackingFirstPart,isLastOnePart);
                            palletDetailStr = StringUtils.getStringValue(resultData.get("palletDetailStr"));
                            palletPartStr = StringUtils.getStringValue(resultData.get("palletPartStr"));
                        } finally {
                            iicpLock.unPalletLock(palletPositionNo);
                        }
                        log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--单个工件托盘数据回退结束3", logStationNo.get(), jsonString, keyFieldsMap));

                    } else {
                        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.getByTaskNoAndSortNo(steel_no, sort_no);
                        if (palletPreAllocatePartRealtimes == null) {
                            String logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】任务尚未开始,请检查报文中的【steel_no】和【sort_no】";
                            log.debug(logService.formatMap(logMsg, logStationNo.get(), keyFieldsMap));
                            resultDate.put("flag", false);
                            resultDate.put("palletDetailStr", palletDetailStr);
                            resultDate.put("palletPartStr", palletPartStr);
                            return resultDate;
                        }
                        if (sorted_status == 1 || sorted_status == 2 || sorted_status == 3 || sorted_status == 4) {
                            String previousStationNoL2 = secondLayerStation.getPreviousStationNoL2();//前一个二级停靠位
                            String nextStationNoL2 = secondLayerStation.getNextStationNoL2();//后一个二级停靠位
                            //如果工位实体中“后一个二级停靠位”为空时
                            if (StringUtils.isEmpty(nextStationNoL2)) {
                                //如果previousStationNoL2不为空字符串nextStationNoL2为空字符串，则根据获取的id从“托盘预分配工件实时表”删除数据。
                                palletPreAllocatePartRealtimesService.delete(palletPreAllocatePartRealtimes.getId());
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--删除托盘预分配工件实时表1:" + palletPreAllocatePartRealtimes.getId(), logStationNo.get(), jsonString + JSON.toJSONString(palletPreAllocatePartRealtimes), keyFieldsMap));

                            } else {
                                palletPreAllocatePartRealtimes.setStatus(4);
                                palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--更新托盘预分配工件实时表的状态为4", logStationNo.get(), jsonString + JSON.toJSONString(palletPreAllocatePartRealtimes), keyFieldsMap));

                            }

                        } else {
                            String nextStationNoL2 = secondLayerStation.getNextStationNoL2();
                            if (StringUtils.isNotEmpty(nextStationNoL2)) {
                                palletPreAllocatePartRealtimes.setStatus(6);
                                palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--更新托盘预分配工件实时表的状态为6", logStationNo.get(), jsonString + JSON.toJSONString(palletPreAllocatePartRealtimes), keyFieldsMap));

                            } else {
                                palletPreAllocatePartRealtimesService.delete(palletPreAllocatePartRealtimes.getId());
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--删除托盘预分配工件实时表2:" + palletPreAllocatePartRealtimes.getId(), logStationNo.get(), jsonString + JSON.toJSONString(palletPreAllocatePartRealtimes), keyFieldsMap));

                            }
                        }
                    }
                }
                if (stationTypeL1 == Global.stationType_1501) {
                    //ask_no:入参任务编号（批次号）。
                    //station_no：入参停靠位。
                    //part_model：入参工件型号。
                    //sort_number：入参工件序号。
                    //sorting_strategy：根据上文获取分拣策略。
                    //station_type：根据上文获取工位类型。
                    //pallet_position_no：入参的托盘位置编号
                    //pallet_no：入参的托盘编号。
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--单个工件托盘数据回退开始5", logStationNo.get(), jsonString, keyFieldsMap));
                    try {
                        iicpLock.palletLock(pallet);
                        Boolean isLayFlatStackingFirstPart = jsonObject.getBoolean("isLayFlatStackingFirstPart");
                        Boolean isLastOnePart = jsonObject.getBoolean("isLastOnePart");
                        Map<String, Object> resultData = palletizerStrategy1.singlePartPredistributionRollback(steel_no, steel_station, part_model, sort_no, sorting_strategy, stationTypeL1, pallet, pallet_id, sorted_status, requestId, request_log_id,isLayFlatStackingFirstPart,isLastOnePart);
                        palletDetailStr = StringUtils.getStringValue(resultData.get("palletDetailStr"));
                        palletPartStr = StringUtils.getStringValue(resultData.get("palletPartStr"));
                    } finally {
                        iicpLock.unPalletLock(pallet);
                    }
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--单个工件托盘数据回退结束5", logStationNo.get(), jsonString, keyFieldsMap));

                }
                //(2)如果“二级工位实体”的“分拣策略”为“考虑托盘偏载的分拣码盘”，则调用“平衡策略判断是否需要更换托盘”。
//                if (sortingStrategy == 8) {
//                    this.isAllPlanningPartSortingCompleted(jsonObject, stationTypeL1);
//                }
            }


            //8.4.4.3.保存工位类型为“1101”或“1202”逻辑
            if (stationTypeL1 == Global.stationType_1101 || stationTypeL1 == Global.stationType_1202) {
                //是否第一个工件
                boolean is_first_part = true;
                List<PalletPreAllocatePartRealtimes> allocatePartRealtimes = palletPreAllocatePartRealtimesService.findListByField("task_no", steel_no);
                for (PalletPreAllocatePartRealtimes allocatePartRealtime : allocatePartRealtimes) {
                    int status = allocatePartRealtime.getStatus();
                    if (status == 1) {
                        is_first_part = false;
                    }

                }

                //获取该分拣工位对应的锁对象
                String firstLayerStationNo = stationByNoL3.getStationNoL1();
                try {
                    // sortingStrategyLock.lock();
                    iicpLock.stationLock(firstLayerStationNo);
                    //说明：1101（机器人分拣到运动传送带）,1202（桁架分拣到运动链板线）。
                    //8.4.4.3.1更新“托盘预分配工件实时表”数据
                    //分拣状态为分拣成功（5）
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByParams(steel_no, sort_no + "", part_model);

                    if (sorted_status == 5) {
                        //(1)获取编码器值。如果分拣策略是按需分拣并且分拣状态为分拣成功，
                        // 则调用分拣与小中控“接收读取编码器值信息（编码器）”接口，获取工件放置时的编码器值。否则编码器值为0。


                        //2023.7.24  添加


                        //②　获取工件码盘顺序号。
                        //获取最大编码器值。调用stationService.getParam("coder_max_value")。
                        long coderMaxValue = Long.parseLong(stationService.getParam("coder_max_value"));

                        //获取最小编码器值。调用stationService.getParam("coder_min_value")。
                        long coderMinValue = Long.parseLong(stationService.getParam("coder_min_value"));

                        //获取机器人到达分拣出口的距离。根据机器人工位号调用“调取缓存数据通用方法”中的
                        // “getStationByNo”方法获取放置工件点与分拣工位出口距离
//                    Station stationLevel3 = stationService.getStationByNo(station);
                        int putPartDistance = stationLevel3.getPutPartDistance();

                        //获取编码器单位距离。调用stationService.getParam("coder_unit_distance")。
                        long coderUnitDistance = Long.parseLong(stationService.getParam("coder_unit_distance"));

                        //获取第一个分拣成功的放置编码器值。根据任务编号和停靠位从“托盘预分配工件实时表”获取最小工件码盘顺序号。
                        // 注:如果没有默认为0。
                        List<Map<String, Object>> list = palletPreAllocatePartRealtimesService.findByTaskNoAndStationLevel2(steel_no, steel_station);

                        long first_start_position = 0L; //第一个分拣成功的放置编码器值
                        long start_position = 0L; //上一个分拣成功的放置编码器值
                        long stack_order_num = 0L;  //最小工件码盘顺序号
                        int firstPutPartDistance = 0;
                        if (list != null && list.size() > 0) {
                            first_start_position = Long.parseLong(StringUtils.getStringValue(list.get(0).get("start_position")));
                            String sort_station = StringUtils.getStringValue(list.get(0).get("sort_station"));
                            Station sortStation = stationService.getStationByNo(sort_station);
                            firstPutPartDistance = sortStation.getPutPartDistance();
                            stack_order_num = Long.parseLong(StringUtils.getStringValue(list.get(0).get("stack_order_num")));

                            start_position = Long.parseLong(StringUtils.getStringValue(list.get(list.size()-1).get("start_position")));
                        }

                        long encoderValue = 0;
                        if (sorting_strategy >= 50) {
                            //TODO 调用分拣与小中控“接收读取编码器值信息（编码器）”接口，获取工件放置时的编码器值。否则编码器值为
                            encoderValue = partDistanceService.receivePartRealtimePosition(start_position);
                            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--实时编码器值"+encoderValue, logStationNo.get(), "", null));
                        }

                        //计算工件码盘顺序号。
                        //如果 放置编码器值 大于等于 （第一个分拣成功工件的放置编码器值 + 机器人到达分拣出口距离 / 编码器单位距离），
                        // 则计算公式为：当前工件到达分拣出口的距离 处理后值（即码盘顺序号） = （当前工件放置编码器值 - 第一个分拣成功工件的放置编码器值）
                        //  + 机器人到达分拣出口距离 / 编码器单位距离
                        Long stack_order_num_new = 0L;
                        //如果没有找到停靠位下第一个分拣成功工件，则当前工件为第一个分拣工件，计算公式为：当前工件到达分拣出口的距离 处理后值（即码盘顺序号） = 当前工件机器人到达分拣出口距离 / 编码器单位距离。
                        if (is_first_part) {
                            stack_order_num_new = putPartDistance / coderUnitDistance;
                            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--第一个件码放顺序号"+stack_order_num_new+"放置点到出口距离"+putPartDistance, logStationNo.get(), "", null));
                        } else {
                            //计算工件码盘顺序号。
                            //如果 (当前工件放置编码器值 - 停靠位下第一个分拣成功工件机器人放置点到达分拣出口距离 / 编码器单位距离) 大于等于 停靠位下第一个分拣成功工件的放置编码器值，
                            // 则计算公式为：当前工件到达分拣出口的距离 处理后值（即码盘顺序号） = （当前工件放置编码器值 - 第一个分拣成功工件的放置编码器值）
                            //  + 机器人到达分拣出口距离 / 编码器单位距离
                            if ((encoderValue - firstPutPartDistance / coderUnitDistance) >= first_start_position) {
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--计算码盘顺序号情况1:码盘顺序号"+stack_order_num_new+"放置点到出口距离"+putPartDistance+"第一个工件的放置点到出口距离"+firstPutPartDistance
                                        +"第一个工件的放置编码器值"+first_start_position, logStationNo.get(), "", null));
                                //TODO 等待PLC 有编码器值得时候开启
                                stack_order_num_new = (encoderValue - first_start_position)
                                        + putPartDistance / coderUnitDistance;


                            } else {
                                //TODO 等待PLC 有编码器值得时候开启
                                //否则计算公式为：当前工件到达分拣出口的距离 处理后值（即码盘顺序号） = （长整型最大值 - 第一个分拣成功工件的放置编码器值） +
                                // （当前工件放置编码器值 - 长整型最小值） +  机器人到达分拣出口距离 / 编码器单位距离
                                stack_order_num_new = (coderMaxValue - first_start_position) + (encoderValue - coderMinValue)
                                        + putPartDistance / coderUnitDistance;
                                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--计算码盘顺序号情况2:码盘顺序号"+stack_order_num_new+"放置点到出口距离"+putPartDistance+"第一个工件的放置点到出口距离"+firstPutPartDistance
                                        +"第一个工件的放置编码器值"+first_start_position, logStationNo.get(), "", null));
                            }
                        }


                        //(3)将预分配工件信息的工件编码器值,工件码盘顺序号和状态改为1（已分拣）更新到“托盘预分配工件实时表”。
                        palletPreAllocatePartRealtimes.setStack_order_num(stack_order_num_new);

                        //2023.7.24  添加结束
                        palletPreAllocatePartRealtimes.setStatus(1);
                        palletPreAllocatePartRealtimes.setStart_position(encoderValue);
                        palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                        log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--将预分配工件信息的工件编码器值,工件码盘顺序号和状态改为1（已分拣）更新到“托盘预分配工件实时表”", logStationNo.get(), jsonString + JSON.toJSONString(palletPreAllocatePartRealtimes), keyFieldsMap));


                    } else {
//                //分拣状态不为分拣成功
//                //根据当前工件id更新“托盘预分配工件实时表”中“分拣状态”为分拣失败（4）
//                PalletPreAllocatePartRealtimes p = palletPreAllocatePartRealtimesService.findByID(currentPartId);
//                p.setStatus(4);
//                palletPreAllocatePartRealtimesService.save(p);
                    }
                    if (sorted_status == 5) {
                        //8.4.4.3.2分拣成功，调用“发送工件打码内容”接口
                        //(1)调用“发送工件打码内容”接口。
                        // 如果工位的“打码内容共享文件夹根目录”不为空，则调用“发送工件打码内容”接口。
                        //调用入参说明：
                        //station_no：入参停靠位。
                        //task_no：入参任务编号（钢板编号）。
                        //part_model：入参工件型号。
                        //sort_number：入参工件序号。
                        String codeContentShareFolder = stationByNoL3.getCodeContentShareFolder();
                        if (!StringUtils.isEmpty(codeContentShareFolder)) {
                            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--1101、1102发送打码内容开始", logStationNo.get(), jsonString, keyFieldsMap));
                            codingContentService.sendPartCodingContentInfo(steel_station, steel_no, part_model, sort_no + "");
                            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--1101、1102发送打码内容结束", logStationNo.get(), jsonString, keyFieldsMap));

                        }
                    }
                    //8.2.4.7.3.分拣成功，修改“生产任务子表”数据。
                    // 根据工件序号和任务编号，修改“分拣时间”为当前系统时间。
                    if (sorted_status == 5) {
                        TaskParts taskPart = receiveTaskPartsService.findByTaskIdAndSortNum(steel_no, sort_no);
                        taskPart.setSort_time(new Date());
                        receiveTaskPartsService.save(taskPart);
                    }

                    //8.4.4.3.4调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口。
                    //    ReentrantLock sortingStrategyLock = GlobalLock.stationLocksOfSortingStrategy.get(firstLayerStationNo);
                    boolean isSendNextPart = false;


                    //8.4.4.3.3调用“结束分拣处理公共方法”
                    //调用“结束分拣处理公共方法”，并获取返回值。
                    //调用入参说明：
                    //task_no：入参任务编号。
                    //station_no：入参的停靠位编号。
                    //station_type：根据上文获取工位类型。
                    //isAutoEndSorting：1（是自动结束分拣）。TODO  待开发
                    int isAutoEndSorting = 1;
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--1101、1102结束分拣处理公共方法开始", logStationNo.get(), jsonString, keyFieldsMap));
                    if (place==1){
                        //手动确认分拣结果
                        isAutoEndSorting = 4;
                    }
                    boolean mark = startSortTaskService.endSortingDispose(steel_no, steel_station, stationTypeL1, isAutoEndSorting, requestId, null, null);
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--1101、1102结束分拣处理公共方法结束", logStationNo.get(), jsonString, keyFieldsMap));

                    //(2)调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口。
                    // 如果上一步调用“结束分拣处理公共方法”的返回值为false，并且系统参数中的“返回工件方式参数”为2（分拣主动发送工件），
                    int returnPartType = stationByNoL3.getReturnPartInfoType();//1视觉请求工件;2分拣主动发送工件
                    // 则多线程异步调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口。
                    //调用入参说明：
                    //station_no：停靠位。
                    //task_no：任务编号。
                    //casing_model：套料图型号。
                    //partList：上一步获取未分拣的工件列表。
                    //sorting_strategy：根据上文获取分拣策略
                    if (!mark && 2 == returnPartType) {
                        String sortPartId = palletPreAllocatePartRealtimes.getId();
                        returnPartService.invokeReturnPart(secondLayerStation, sortPartId, steel_no, null, model,keyFieldsMap);
                    }
                } catch (Exception e) {
                    //TODO 异常处理
                    e.printStackTrace();
                } finally {
                    // sortingStrategyLock.unlock();
                    iicpLock.unStationLock(firstLayerStationNo);
                }
            }
            //8.4.4.4.保存工位类型为“1102”或“1203”逻辑
            if (stationTypeL1 == Global.stationType_1102 || stationTypeL1 == Global.stationType_1203) {
                //说明：1102（机器人分拣到托盘）,1203（桁架分拣到托盘）。
                //8.4.4.4.1分拣成功，调用“保存托盘数据方法”
                String palletPreId = "";
                if (sorted_status == 5) {
                    //(1)调用“处理托盘数据方法”。
                    //调用入参说明：
                    //JSONObject：入参的对象。
                    //station_type：根据上文获取工位类型。
                    try {
                        iicpLock.palletLock(pallet);
                        // 根据任务编号、停靠位和工件序号，修改“托盘预分配工件实时表”中“码盘工位码盘状态”为1（码盘成功）。
                        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByParams(steel_no, sort_no + "", part_model);
                        palletPreId = palletPreAllocatePartRealtimes.getId();
                        if (palletPreAllocatePartRealtimes != null) {
                            palletPreAllocatePartRealtimes.setStatus(1);
                            palletPreAllocatePartRealtimes.setStack_status(1);
                            palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--根据任务编号、停靠位和工件序号，修改“托盘预分配工件实时表”中“码盘工位码盘状态”为1（码盘成功）", logStationNo.get(), jsonString + JSON.toJSONString(palletPreAllocatePartRealtimes), keyFieldsMap));

                        }
                        Map<String, Object> resultData = palletizerStrategy1.savePalletData(jsonObject, stationTypeL1, keyFieldsMap);
                        palletDetailStr = StringUtils.getStringValue(resultData.get("palletDetailStr"));
                        palletPartStr = StringUtils.getStringValue(resultData.get("palletPartStr"));


                    } catch (Exception e) {
                        keyFieldsMap.put("error", StringUtils.getExceptionInfo(e));
                        log.error(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】异常", logStationNo.get(), jsonString, keyFieldsMap));
                    } finally {
                        iicpLock.unPalletLock(pallet);
                    }


                }

                //8.2.4.8.3.分拣成功，修改“生产任务子表”数据
                //根据工件序号和任务编号，修改“分拣时间”和“码盘时间”为当前系统时间。
                if (sorted_status == 5) {
                    TaskParts taskPart = receiveTaskPartsService.findByTaskIdAndSortNum(steel_no, sort_no);
                    PalletPosition palletPosition = palletPositionService.findByID(pallet);
                    taskPart.setSort_time(new Date());
                    taskPart.setPalletize_time(new Date());
                    taskPart.setPallet_type_no(palletPosition.getPallet_type_id());
                    taskPart.setPallet_position_no(pallet);
                    taskPart.setCcs_pallet_no(pallet_id);
                    receiveTaskPartsService.save(taskPart);
                }

                //8.4.4.4.3调用“结束分拣处理公共方法”
                //调用“结束分拣处理公共方法”。
                //调用入参说明：
                //task_no：入参任务编号。
                //station_no：入参的停靠位编号。
                //station_type：根据上文获取工位类型。
                //isAutoEndSorting：1（是自动结束分拣）。TODO  待开发
                int isAutoEndSorting = 1;
                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--结束分拣处理公共方法开始1", logStationNo.get(), jsonString, keyFieldsMap));
                boolean mark = startSortTaskService.endSortingDispose(steel_no, steel_station, stationTypeL1, isAutoEndSorting, requestId, null, null);
                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--结束分拣处理公共方法结束2", logStationNo.get(), jsonString, keyFieldsMap));

                //8.4.4.4.4调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口
                //(1)获取未分拣的工件列表。根据任务编号、停靠位从“托盘预分配工件实时表”中查询状态为“0（未分拣）”的工件列表
//                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--返回钢板的工件信息（发送下一个可分拣的工件）开始1", logStationNo.get(), jsonString, keyFieldsMap));

//                List<Map<String, Object>> unsortedPartList = palletPreAllocatePartRealtimesService.getUnsortedPartList(steel_no, steel_station);
//                log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--返回钢板的工件信息（发送下一个可分拣的工件）结束2", logStationNo.get(), jsonString, keyFieldsMap));

                //(2)调用“返回钢板的工件信息（发送下一个可分拣的工件”接口。如果上一步调用“结束分拣处理公共方法”的返回值为false，并且系统参数中的“返回工件方式参数”为2（分拣主动发送工件），则多线程异步调用“返回钢板的工件信息（发送下一个可分拣的工件”接口。
                //调用入参说明：
                //station_no：停靠位。
                //task_no：任务编号。
                //casing_model：套料图型号。
                //partList：上一步获取未分拣的工件列表。
                //sorting_strategy：根据上文获取分拣策略。
//                String returnPartType = stationService.getParam("return_part_info_type");//1视觉请求工件;2分拣主动发送工件
                String returnPartType = StringUtils.getStringValue(stationByNoL3.getReturnPartInfoType());//1视觉请求工件;2分拣主动发送工件
                if (!mark && "2".equals(returnPartType)) {
                    //TODO 带确定后修改
                    String sortPartId = palletPreId;
                    returnPartService.invokeReturnPart(secondLayerStation, sortPartId, steel_no, null, model,keyFieldsMap);
                }
            }
            //8.4.4.5.保存工位类型为“1201”逻辑
            if (stationTypeL1 == Global.stationType_1201) {
                //分拣状态为分拣成功（5）
                if (sorted_status == 5) {
                    //根据任务编号，工件型号，工件序号将预分配工件信息的状态改为1(已分拣）更新到“托盘预分配工件实时表”。
                    palletPreAllocatePartRealtimesService.updateStatus(steel_no, part_model, sort_no, 1);
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--根据任务编号，工件型号，工件序号将预分配工件信息的状态改为1(已分拣）更新到“托盘预分配工件实时表”", logStationNo.get(), jsonString, keyFieldsMap));

                    TaskParts taskPart = receiveTaskPartsService.findByTaskIdAndSortNum(steel_no, sort_no);
                    taskPart.setSent_content(1);
                    taskPart.setSort_time(new Date());
                    receiveTaskPartsService.save(taskPart);
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--更新预任务子表1", logStationNo.get(), jsonString + JSON.toJSONString(taskPart), keyFieldsMap));

                } else if (sorted_status == 6) {
                    //分拣状态不为分拣成功
                    //根据当前工件id更新“托盘预分配工件实时表”中“分拣状态”为分拣失败（4）
                    //非6状态的时候单个托盘回退已经吧当前表数据给删除了
                    PalletPreAllocatePartRealtimes p = palletPreAllocatePartRealtimesService.findByID(currentPartId);
                    p.setStatus(sorted_status);
                    palletPreAllocatePartRealtimesService.save(p);
                    log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】--根据当前工件id更新“托盘预分配工件实时表”中“分拣状态”为6", logStationNo.get(), jsonString + JSON.toJSONString(p), keyFieldsMap));

                }

                //说明：1201（桁架分拣到静止链板线）。
                if (sorted_status == 5) {
                    //8.4.4.5.2分拣成功，修改“虚拟托盘工件表”
                    //根据虚拟托盘编号（入参钢板编号），三级码盘工位编号（入参的三级工位），放置工件序号（入参工件序号），
                    // 修改“虚拟托盘工件表”中“分拣工位码盘状态”为“1（已码盘）”，“工件结束时间”为“当前时间”。
                    VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findByParams(steel_no, station, sort_no);
                    virtualPalletParts.setEnd_time(end_time);
                    virtualPalletParts.setSort_status(1);
                    virtualPalletPartsService.save(virtualPalletParts);
                    //8.4.4.5.1分拣成功，调用“保存托盘数据方法”
                    //(1)调用“处理托盘数据方法”。
                    //调用入参说明：
                    //JSONObject：入参的对象。
                    //station_type：根据上文获取工位类型。
                    try {
                        iicpLock.palletLock(pallet);
                        Map<String, Object> resultData = palletizerStrategy1.savePalletData(jsonObject, stationTypeL1, keyFieldsMap);
                        palletDetailStr = StringUtils.getStringValue(resultData.get("palletDetailStr"));
                        palletPartStr = StringUtils.getStringValue(resultData.get("palletPartStr"));
                    } finally {
                        iicpLock.unPalletLock(pallet);
                    }

                }

                //8.2.4.6.4验证是否需要调用“反馈钢板格栅托盘和虚拟托盘同时步进”接口
                //①　获取桁架分拣2工位的停靠位的“工位运行状态”。
                // 如果当前停靠位的“trussSorting2StationNoL2”属性不为空，
                // 则根据“trussSorting2StationNoL2”属性值从“工位运行状态表”获取桁架分拣2工位的“工位运行状态”。
                //②　获取桁架分拣1工位是否有新任务
                // 。如果当前停靠位的“是否桁架分拣1工位”属性为true，
                // 从redis缓存中取出“iicpWeb:trussSortingStation1:hasNewTask”的值，如果值为true，表示桁架分拣1工位有新任务。
                //③　如果第①步为0 空闲、第②步为true（有任务），
                // 则将当前任务对应的“强制结束任务状态”改为“1（需结束）”，
                // “结束任务后处理”属性为2（同时步进）。
                int runStatus = 0;
                String newStationNoL2 = secondLayerStation.getTrussSorting2StationNoL2();
                String trussSorting2StationNoL2 = secondLayerStation.getTrussSorting2StationNoL2();
                if (StringUtils.isNotEmpty(newStationNoL2)) {
                    StationRunStatus stationRunStatus = stationRunStatusService.findByField("station_no", newStationNoL2);
                    if (stationRunStatus != null) {
                        runStatus = stationRunStatus.getRunning_status();
                    }
                }
                String logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】获取桁架分拣2工位的停靠位的工位运行状态：" + runStatus;
                keyFieldsMap.put("trussSorting2StationNoL2", trussSorting2StationNoL2);
                log.debug(logService.formatMap(logMsg, logStationNo.get(), keyFieldsMap));
                keyFieldsMap.remove("trussSorting2StationNoL2");
                boolean hasNewTask = false;
                if (secondLayerStation.getIsTrussSorting1Type()) {
                    if (redisService.hasKey(Global.redis_hasNewTask)) {
                        hasNewTask = (boolean) redisService.get(Global.redis_hasNewTask);
                    }
                }
                logMsg = "从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】获取trussSortingStation1的hasNewTask(从缓存中获取的)";
                keyFieldsMap.put("hasNewTask", hasNewTask);
                log.debug(logService.formatMap(logMsg, logStationNo.get(), keyFieldsMap));
                keyFieldsMap.remove("hasNewTask");
                Tasks tasks = receiveTaskService.findByField("task_no", steel_no);

                //③　获取当前工位当前任务是否还有未分拣的工件。根据二级工位号，任务号从“托盘预分配工件实时表”中获取分拣状态为0（未分拣）的工件。
                List<Map<String, Object>> byTaskNoAndStationNo2 = palletPreAllocatePartRealtimesService.findByTaskNoAndStationNo2(steel_no, steel_station);

                //如果第①步为0 空闲、第①步获取的工位“状态”为“启用”、第②步为true（有任务）、第③步有数据，
                if (0 == runStatus && hasNewTask && byTaskNoAndStationNo2 != null && byTaskNoAndStationNo2.size() > 0) {
                    /**
                     * ，需要继续向中控查询是否允许同时步进：
                     */
                    /**
                     * A.获取桁架分拣二工位是否允许同时步进。
                     * 调用“ManuallySortedPartsService”中“getIsCanTogetherStep”方法
                     * （入参为当前工位实体的“桁架分拣2工位的二级工位编号”属性）。如果返回false，
                     * 记录INFO日志“桁架分拣二工位或后续工位被占用，暂不能同时步进”。
                     * 如果以上三个条件均成立，
                     */
                    boolean isCanTogetherStep = manuallySortedPartsService.getIsCanTogetherStep(steel_station);
                    if (isCanTogetherStep) {
                        log.debug(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】获取trussSortingStation1的hasNewTask(从文件中读取的)", logStationNo.get(), keyFieldsMap));
                        if (tasks != null) {
                            tasks.setForce_finish_status(1);
                            tasks.setAction_after_finished(2);
                        }
                    } else {
                        log.info(logService.formatMap("桁架分拣二工位或后续工位被占用，暂不能同时步进", stationByNoL3.getStationNoL1(), null, null));
                    }

                }
//            else {
//                if (tasks != null) {
//                    tasks.setAction_after_finished(1);
//                }
//            }
                receiveTaskService.save(tasks);
                //8.4.4.5.3调用“结束分拣处理公共方法”
                //调用“结束分拣处理公共方法”。
                //调用入参说明：
                //task_no：入参任务编号。
                //station_no：入参的停靠位编号。
                //station_type：根据上文获取工位类型。
                //isAutoEndSorting：1（是自动结束分拣）。TODO  待开发

                //获取是否有已get没有save的工件，如果没有，调用结束分拣
                boolean isHaveNoReturnPart = false;
                List<GotPositionNotReturnResult> gotPositionNotReturnResultList =
                        getGotPositionNotReturnResultService.findAll("from GotPositionNotReturnResult where pallet_no = '" + pallet_id + "' and id != '" + id + "'", null);
                //getGotPositionNotReturnResultService.findListByField("pallet_no",pallet_id);
                if (gotPositionNotReturnResultList != null && gotPositionNotReturnResultList.size() > 0) {
                    for (GotPositionNotReturnResult gpnrr : gotPositionNotReturnResultList) {
                        String partTaskNo = gpnrr.getTask_no();
                        int partSortNo = gpnrr.getSort_number();
                        if (!partTaskNo.equals(steel_no) || partSortNo != sort_no) {
                            isHaveNoReturnPart = true;
                        }
                    }
                }
                boolean mark = false;
                if (!isHaveNoReturnPart) {
                    int isAutoEndSorting = tasks.getForce_finish_status() == 1 ? 2 : 1;
                    if (tasks.getPause_status() == 1 || tasks.getPause_status() == 2) {
                        isAutoEndSorting = 2;
                    }
                    mark = startSortTaskService.endSortingDispose(steel_no, steel_station, stationTypeL1, isAutoEndSorting, requestId, null, null);
                }
                //8.4.4.5.4调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口
//                String returnPartType = stationService.getParam("return_part_info_type");//1视觉请求工件;2分拣主动发送工件
                String returnPartType = StringUtils.getStringValue(stationLevel3.getReturnPartInfoType());//1视觉请求工件;2分拣主动发送工件
                if (!mark && "2".equals(returnPartType)) {
                    returnPartService.invokeReturnPart(secondLayerStation, currentPartId, steel_no, null, model,keyFieldsMap);
                }

//            //获取该分拣工位对应的锁对象
//            String firstLayerStationNo = stationByNoL3.getStationNoL1();
//            ReentrantLock sortingStrategyLock = GlobalLock.stationLocksOfSortingStrategy.get(firstLayerStationNo);
//            boolean isSendNextPart = false;
//            try {
//                sortingStrategyLock.lock();
//                //(1)获取未分拣的工件列表。
//                // 根据任务编号、停靠位从“托盘预分配工件实时表”中查询状态为“0（未分拣）”的工件列表
//                List<Map<String, Object>> unsortedPartList;
//                if (sorting_strategy == 10) {
//                    unsortedPartList = palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo(steel_no,
//                            steel_station, null, 1, 0);
//                    Set<String> returnPartSet = new HashSet<>();
//                    String returnPartSetKeyStr = steel_no + "," + sort_no;
//
//                    if (GlobalLock.partsOfSentReturnPart.containsKey(steel_station)) {
//                        returnPartSet = GlobalLock.partsOfSentReturnPart.get(steel_station);
//                    }
//                    if (!returnPartSet.contains(returnPartSetKeyStr)) {
//                        returnPartSet.add(returnPartSetKeyStr);
//                        GlobalLock.partsOfSentReturnPart.put(steel_station, returnPartSet);
//                        isSendNextPart = true;
//                    }
//                } else {
//                    unsortedPartList = palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo(steel_no,
//                            steel_station, null, null, 0);
//                    isSendNextPart = true;
//                }
//                //(2)调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口。
//                // 如果上一步调用“结束分拣处理公共方法”的返回值为false，并且系统参数中的“返回工件方式参数”为2（分拣主动发送工件），
//                String returnPartType = stationService.getParam("return_part_info_type");//1视觉请求工件;2分拣主动发送工件
//                // 则多线程异步调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口。
//                //调用入参说明：
//                //station_no：停靠位。
//                //task_no：任务编号。
//                //casing_model：套料图型号。
//                //partList：上一步获取未分拣的工件列表。
//                //sorting_strategy：根据上文获取分拣策略
//                if (!mark && "2".equals(returnPartType) && isSendNextPart) {
//                    ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(10);
//                    newFixedThreadPool.execute(() -> {
//                        //TODO 带确定后修改
//                        returnPartService.invokeReturnPart(secondLayerStation,"",steel_no,null,model);
//                    });
//                }
//            } catch (Exception e) {
//                //TODO 异常处理
//            } finally {
//                sortingStrategyLock.unlock();
//            }
            }
            //8.4.4.6.保存工位类型为“1401”或“为“1502”逻辑
            if (stationTypeL1 == Global.stationType_1401 || stationTypeL1 == Global.stationType_1502) {
                //说明：1401（机器人运动传送带码盘）、1502（桁架运动链板线码盘）。
                //8.4.4.7.1获取工件相关信息
                //调用“获取工件相关信息子方法”获取任务编号，工件型号，工件序号，套料图型号，分拣停靠位。
                JSONObject partInfo = getPartInfo(part_model, requestId);//TODO 待修改完善
                if (sorted_status == 5) {
                    //8.4.4.7.2分拣成功，调用“保存托盘数据方法”
                    //①　调用“保存托盘数据方法”
                    //调用入参说明：
                    //JSONObject：入参的对象。
                    //station_type：根据上文获取工位类型。
                    try {
                        iicpLock.palletLock(pallet);
                        Map<String, Object> resultData = palletizerStrategy1.savePalletData(jsonObject, stationTypeL1, keyFieldsMap);
                        palletDetailStr = StringUtils.getStringValue(resultData.get("palletDetailStr"));
                        palletPartStr = StringUtils.getStringValue(resultData.get("palletPartStr"));
                    } finally {
                        iicpLock.unPalletLock(pallet);
                    }
                }

                //8.2.4.10.3.分拣成功，修改“生产任务子表”数据
                //根据工件序号和任务编号，修改“码盘时间”为当前系统时间。
                if (sorted_status == 5) {
                    String task_no = partInfo.getString("task_no");
                    int sort_number = partInfo.getInteger("sort_number");
                    TaskParts taskPart = receiveTaskPartsService.findByTaskIdAndSortNum(task_no, sort_number);

                    if(taskPart != null){
                        taskPart.setPalletize_time(new Date());
                        receiveTaskPartsService.save(taskPart);
                    }else {
                        LinkedHashMap<String,Object> keyMap = new LinkedHashMap<>();
                        keyMap.put("task_no",task_no);
                        keyMap.put("sort_number",sort_number);
                        keyMap.put("part_model",part_model);
                        keyMap.put("requestId",requestId);
                        log.debug(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】未获取到任务子表数据", stationByNoL3.getStationNoL1(), jsonString, keyMap));
                    }
                }

                //8.4.4.7.5调用“反馈工件码盘结果”接口
                //调用“反馈工件码盘结果”接口。
                //调用入参说明：
                //station_no：入参的机器人工位号。
                //part_model：入参的工件型号。
                //part_no：根据“获取工件相关信息”获取。
                String part_no = partInfo.getString("part_no");
                //pallet_position_no：入参的托盘位置编号。
                //pallet_no：入参的托盘编号。
                Integer finalSort_no = sort_no;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        log.debug(logService.formatMap("1759反馈工件码盘结果", stationByNoL3.getStationNoL1(), null, null));
                        partPalletizingResultService.partPalletizingResult(station, part_model, finalSort_no, part_no, sorted_status, pallet, pallet_id, null,graph_code_content.toString(),plain_code_content.toString());
                    }
                }).start();


            }
            //8.4.4.7.保存工位类型为“1501”逻辑
            if (stationTypeL1 == Global.stationType_1501) {
                //说明：1501（桁架静止链板线码盘）。
                //8.4.4.8.1修改“虚拟托盘工件表”
                //根据任务编号（批次号），停靠工位，虚拟托盘位置编号，工件序号（放置工件序号），
                // 修改“虚拟托盘工件表”中状态为“码盘进行中”的工件码盘状态为
                // 当前传入状态。当前状态为：如果入参分拣状态为5，则为1（码盘成功），否则为2。
                String part_no = "";
                // VirtualPallets virtualPallets = virtualPalletsService.getVirtualPallets(taskNo, station, null, null);
                VirtualPallets virtualPallets = virtualPalletsService.findByID(steel_no);
              /*  if(virtualPallets==null){
                    virtualPallets = virtualPalletsService.findByID(model);
                }*/
                String sortPartId = "";
                if (virtualPallets != null) {
                    VirtualPalletParts virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(virtualPallets.getId(), sort_no);
                    virtualPalletParts.setEnd_time(end_time);
                    virtualPalletParts.setStack_status(sorted_status == 5 ? 1 : 2);
                    virtualPalletPartsService.save(virtualPalletParts);
                    int sort_number = virtualPalletParts.getSort_number();
                    part_no = sort_number + "";
                    if (sorted_status == 5) {
                        TaskParts taskPart = receiveTaskPartsService.findByTaskIdAndSortNum(virtualPallets.getTask_no(), sort_number);
                        taskPart.setPalletize_time(new Date());
                        receiveTaskPartsService.save(taskPart);
                    }
                    sortPartId = virtualPalletParts.getId();
                }
                if (sorted_status == 5) {
                    //8.4.4.8.2分拣成功，调用“保存托盘数据方法”
                    //①　调用“处理托盘数据方法”。
                    //调用入参说明：
                    //JSONObject：入参的对象。
                    //station_type：根据上文获取工位类型。
                    try {
                        iicpLock.palletLock(pallet);
                        Map<String, Object> resultData = palletizerStrategy1.savePalletData(jsonObject, stationTypeL1, keyFieldsMap);
                        palletDetailStr = StringUtils.getStringValue(resultData.get("palletDetailStr"));
                        palletPartStr = StringUtils.getStringValue(resultData.get("palletPartStr"));
                    } finally {
                        iicpLock.unPalletLock(pallet);
                    }

                }

                //8.4.4.8.3调用“反馈工件码盘结果”接口
                //①　获取工件信息。根据任务编号（批次号），工件型号和工件序号从“虚拟托盘基础信息表”和“虚拟托盘工件表”联表查询。
                //②　调用“反馈工件码盘结果”接口。
                //调用“反馈工件码盘结果”接口。
                //调用入参说明：
                //station_no：入参的机器人工位号。
                //part_model：入参的工件型号。
                //part_no：根据“获取工件相关信息”获取。
                //part_sort_result：如果分拣状态为5，则参数1，其他分拣状态传入2。
                //pallet_position_no：入参的托盘位置编号。
                //pallet_no：入参的托盘编号。

                String finalPart_no = part_no;
                Integer finalSort_no1 = sort_no;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        log.debug(logService.formatMap("1827反馈工件码盘结果", stationByNoL3.getStationNoL1(), null, null));
                        partPalletizingResultService.partPalletizingResult(station, part_model, finalSort_no1, finalPart_no, sorted_status, pallet, pallet_id, steel_no,graph_code_content.toString(),plain_code_content.toString());
                    }
                }).start();

                //8.4.4.8.4调用“结束分拣处理公共方法”
                //①　“结束分拣处理公共方法”。
                //调用入参说明：
                //task_no：入参任务编号。
                //station_no：入参的停靠位编号。
                //station_type：根据上文获取工位类型。
                //isAutoEndSorting：1（是自动结束分拣）。
                int isAutoEndSorting = 1;
                if (virtualPallets != null && virtualPallets.getForce_finish_status() == 1) {
                    isAutoEndSorting = 98;
                }
                if (stationByNoL3.getIsStackType()) {
                    taskNo = steel_no;
                }
                boolean mark = startSortTaskService.endSortingDispose(taskNo, steel_station, stationTypeL1, isAutoEndSorting, requestId, null, null);
                //8.4.4.8.5调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口。
                //①　获取未码盘的工件列表。
                // 根据任务编号（批次号）从“虚拟托盘基础信息表”和“虚拟托盘工件表”中联表查询，
                // 获取虚拟钢板未码盘的工件列表。遍历工件列表，调用“获取虚拟钢板工件所属三级工位”方法，获取与三级工位编号相同的返回值工件列表。
                ArrayList<Map<String, Object>> unStackedPartList = new ArrayList<>();
                if (virtualPallets != null) {
                    List<Map<String, Object>> virtualPalletPartList = virtualPalletPartsService.getByVirtualPalletId(virtualPallets.getId());
                    virtualPalletPartList.forEach(map -> {
                        int stack_status = (int) map.get("stack_status");
                        int sort_number = (int) map.get("sort_number");
                        String stationL3 = "";
                        if (stack_status == 0) {
                            //TODO 待完善
                            //获取工件分拣所属三级工位
                            //入参：station_no 工位编号（二级工位）、
                            // task_no 任务编号（同钢板编号）/批次号、model 套料图型号、sort_number 工件序号
//                        stationL3 = returnPartService.receiveVirtualPalletReady(steel_station,steel_no,model,sort_number);
                            if (stationL3.equals(station)) {
                                unStackedPartList.add(map);
                            }
                        }

                    });
                }
                //②　调用“返回钢板的工件信息（发送下一个可分拣的工件”接口。
                // 如果上一步调用“结束分拣处理公共方法”的返回值为false，
                // 并且系统参数中的“返回工件方式参数”为2（分拣主动发送工件），则多线程异步调用“返回钢板的工件信息（发送下一个可分拣的工件）”接口。
                //调用入参说明：
                //station_no：停靠位。
                //task_no：任务编号（批次号）。
                //casing_model：任务编号（批次号）。
                //partList：第一步获取的未码盘的工件列表。
                //sorting_strategy：根据上文获取分拣策略。
//               String returnPartType = stationService.getParam("return_part_info_type");//1视觉请求工件;2分拣主动发送工件
                String returnPartType = StringUtils.getStringValue(stationByNoL3.getReturnPartInfoType());//1视觉请求工件;2分拣主动发送工件
                if (!mark && "2".equals(returnPartType)) {
                    returnPartService.invokeReturnPart(secondLayerStation, sortPartId, virtualPallets.getTask_no(), virtualPallets.getPallet_position_no(), model,keyFieldsMap);

                }
            }
            // 调用“反馈分拣单工件报工”。 只有从真实钢板抓取工件时需要此项报工
            if (isSortingType1) {
                int sortNumber = sort_no;
                String partSn = partNo;
                Date finalSortStartTime = sortStartTime;
                String sortedStateStr = StringUtils.getStringValue(keyFieldsMap.get("SORTED_STATE"));
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(500);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                        TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(steel_no, sortNumber);
                        if (taskParts != null) {
                            sortingCompletedPartService.sortingCompletedPart(steel_no, model, secondLayerStation.getStationNo(),
                                    station3.toString(), sortNumber, partSn, part_model, String.valueOf(sorted_status),
                                    sdf.format(finalSortStartTime), sdf.format(end_time), taskParts.getPart_weight(),
                                    taskParts.getOthers(), 1, sorted_status, sortedStateStr, pallet_id, taskParts.getProcess_route());
                        } else {
                            log.error(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】 通过任务编号【" + steel_no + "】和工件序号【" + sortNumber + "】获取任务工件失败", logStationNo.get(), jsonString, keyFieldsMap));
                        }
                    }
                }).start();

            }
            //TODO 有问题待修改
            if (StringUtils.isNotEmpty(steel_no)) {
                String sql = "select 1 from PALLET_PRE_ALLOCATE_PART_REALTIMES where task_no = '" + steel_no + "'";
                List<Map<String, Object>> mapList = dictionaryService.findListBySql(sql, null);
                if (mapList.size() == 0)
                    singleTaskPalletizingCompleteService.singleTaskPalletizingComplete(steel_no);
            }

            //（4）删除“已请求托盘位置未返回码盘结果表”。
            //根据入参id从“已请求托盘位置未返回码盘结果表”删除对应数据。
            gotPositionNotReturnResultService.deleteById(id);
            keyFieldsMap.put("REQUEST_ID", request_log_id);
            log.debug(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】 已成功删除“已请求托盘位置未返回码盘结果表”数据", logStationNo.get(), jsonString, keyFieldsMap));
        } catch (Exception e) {
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
            map.put("ERROR", e.getStackTrace());
            log.error(logService.formatMap("【调试支持】从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】 调用保存工件分拣或码盘结果异常", logStationNo.get(), JSON.toJSONString(map), keyFieldsMap));
            resultDate.put("flag", false);
            resultDate.put("palletDetailStr", palletDetailStr);
            resultDate.put("palletPartStr", palletPartStr);
            return resultDate;
        } finally {
            iicpLock.unStationLock(lockStationNo);
        }
        resultDate.put("flag", true);
        resultDate.put("palletDetailStr", palletDetailStr);
        resultDate.put("palletPartStr", palletPartStr);
//        Station stationByNo = palletPositionService.getStationByNo(s);
        return resultDate;
    }


    public void noSortingSaveResult(JSONObject jsonObject) {
        String stationId = jsonObject.getString("station");
        Station station = sortingResultsService.getStationByNo(stationId);
        SortingResultParts sortingResultParts = new SortingResultParts();
        /**
         * 将工件插入到“分拣/码盘结果工件记录表”，字段描述如下：
         * “id”：入参id。
         */
        String id = jsonObject.getString("id");
        sortingResultParts.setId(id);
        /**
         * “分拣结果工位记录ID”：固定值为“OTHER”
         */
        sortingResultParts.setSorting_result_station_id("OTHER");
        /**
         * “数据类型（data_type）”：“4（其它记录）”。
         */
        sortingResultParts.setData_type(4);
        /**
         * “分拣工位”：如果入参“钢板工位”的“工位级别”为“1”，则“分拣工位”为入参的“钢板工位”。
         */
        int stationType = station.getStationLevel();
        if (stationType == 1) {
            sortingResultParts.setStation_no(station.getId());
        } else if (stationType == 2) {
            /**
             * “停靠位”：如果入参“钢板工位”的“工位级别”为“2”，则“分拣工位”为当前工位的上级工位编号，“停靠位”为入参的“钢板工位”。
             */
            sortingResultParts.setStation_no(station.getParentId());
            sortingResultParts.setStation_no2(station.getId());
        }
        /**
         * “工序名称”：根据当前工位的工位类型，调用“DictionaryCacheService”的“getDicName”方法，获取工序名称。例： DictionaryCacheService.getDicName("station_type","1901")。
         */
        String process_name = DictionaryCacheService.getDicName("station_type", StringUtils.getStringValue(station.getStationType()));
        sortingResultParts.setProcess_name(process_name);
        /**
         * “开始时间”：当前系统时间。
         * “结束时间”：当前系统时间。
         * “工件型号”：入参工件型号。
         */
        sortingResultParts.setStart_time(new Date());
        sortingResultParts.setEnd_time(new Date());
        sortingResultParts.setPart_model(jsonObject.getString("part_model"));
        /**
         * “分拣状态”：如果入参的“分拣状态”为“4”，则值为“82”，如果入参的“分拣状态”为“5”，则值为“81”。
         * “工件尺寸类型编号”：当前工件型号对应的工件尺寸类型编号。
         * “工件尺寸类型id”：当前工件型号对应的工件尺寸类型id。
         */
        Integer sorted_status = jsonObject.getInteger("sorted_status");
        if (sorted_status == 4) {
            sortingResultParts.setSorted_state(82);
        } else if (sorted_status == 5) {
            sortingResultParts.setSorted_state(81);
        } else {
            return;
        }
        StandardParts standardParts = standardPartsService.findByID(jsonObject.getString("part_model"));
        if (standardParts != null) {
            sortingResultParts.setSize_type_no(standardParts.getSize_type_no());
            sortingResultParts.setSize_type_id(standardParts.getSize_type_id());
        }
        sortingResultPartsService.create(sortingResultParts);
    }

    /**
     * 获取工件相关信息子方法
     *
     * @param part_model
     * @param request_id 请求id
     * @return
     */
    public JSONObject getPartInfo(String part_model, String request_id) {
        //从“钢板信息实时表”查询状态为已分拣，按码放时间正序排序，获取第一条数据的任务编号。
        String task_no = "";

//        List<Map<String, Object>> steelRealTime = steelRealTimesService.findByStatus(1);
//
//        if (!steelRealTime.isEmpty()) {
//            task_no = StringUtils.getStringValue(steelRealTime.get(0).get("task_no"));
//        }
//        //根据任务编号和工件型号，从“托盘预分配工件实时表”获取状态为已分拣，按预分配时间正序排序，获取第一条数据
//        List<Map<String, Object>> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByTaskNoAndPartModel(part_model, task_no, 1);
        PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("request_id", request_id);
        Integer sort_number = preAllocatePartRealtimes.getSort_number();
        String casing_model = preAllocatePartRealtimes.getCasing_model();
        String station_no = preAllocatePartRealtimes.getStation_no();
        String part_no = preAllocatePartRealtimes.getPart_no();
        task_no = preAllocatePartRealtimes.getTask_no();


        JSONObject jsonObject = new JSONObject();
        jsonObject.put("task_no", task_no);
        jsonObject.put("part_no", part_no);
        jsonObject.put("sort_number", sort_number);
        jsonObject.put("casing_model", casing_model);
        jsonObject.put("station_no", station_no);
        return jsonObject;

    }

    /*
     *  托盘是否已满
     *  @param：pallet_no 托盘编号、
     *         station_no 停靠位
     *
     *  */
    public boolean palletIsFull(String pallet_no, String station_no) {

        //①　判断是否超高。
        //判断托盘是否混码托盘。根据入参托盘编号从“托盘基础信息表”中获取“托盘数据”。如果“托盘数据”中是否混码为是，执行以下逻辑：
        PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
        //获取托盘最大码放高度。根据“托盘数据”中托盘类型表ID从“托盘类型表”中获取最大码放高度。
        String pallet_type_id = palletBasic.getPallet_type_id();
        PalletType palletType = palletTypeService.findByID(pallet_type_id);
        double palletMaxWeight = palletType.getMax_weight();
        double max_height = palletType.getMax_height();
        int maxQty = palletType.getMax_qty();

        //(1)判断是否超重
        //根据入参中托盘编号从“托盘基础信息表”、“托盘类型配置表”中获取最大码放重量。如果已码放重量大于等于最大码放重量，返回true。
        if (palletMaxWeight>0 && palletBasic.getPalletized_weight() >= palletMaxWeight) {
            //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
            palletBasic.setIs_full(1);
            palletBasicService.updateIsFull(pallet_no, 1);
            return true;
        }

        // (3)判断托盘是否需要考虑占比。根据上面获取的“托盘信息”中的码盘策略调用“根据码盘策略判断托盘是否需要考虑占比”。
        boolean isConsiderPalletProportion = palletProportion(palletBasic.getPallet_strategy());


        //(2)获取“托盘信息”。根据托盘编号，通过“托盘基础信息表”和“托盘位置配置表”联表查询，获取“托盘信息”。
        //(3)判断“单型号平铺平衡码盘”策略的托盘是否已满。如果“托盘信息”中的“码盘策略”属性为“单型号平铺平衡码盘”时，执行一下逻辑：
        // if (6 == palletBasic.getPallet_strategy() || 7 == palletBasic.getPallet_strategy()) {
        if (!isConsiderPalletProportion) {
            //如果“托盘信息”的“是否已满”字段为“否”，返回false，结束处理。
            if (0 == palletBasic.getIs_full()) {
                return false;
            }
            //获取“预码放工件不等于已码放的工件记录”。根据托盘编号从“托盘已码放工件信息表”查询“已码放工件数量”不等于“预码放工件数量”的数据行数。如果“预码放工件不等于已码放的工件记录”为空，则返回true，否则返回false。
            List<Map<String, Object>> partList = palletPostStackPartService.getByPalletBasicId(palletBasic.getId());
            if (partList != null && partList.size() > 0) {
                return false;
            } else {
                //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
                palletBasic.setIs_full(1);
                palletBasicService.updateIsFull(pallet_no, 1);
                return true;
            }
        }


        if (palletBasic.getIs_mixed() == 1) {
            //判断是否存在子托盘。根据“托盘基础信息表”中托盘位置配置表ID从“托盘位置配置表”中获取父托盘位置ID为托盘基础信息表中托盘位置配置ID的子托盘数据列表。
            String pallet_position_id = palletBasic.getPallet_position_id();
            List<PalletPosition> subPalletPositions = palletPositionService.findListByField("parent_position_id", pallet_position_id);

            //根据“托盘数据”中ID为托盘基础信息表id,区域编号为空从“托盘已码放工件信息表”中获取“父托盘已码放工件高度和”。如果已码放工件高度和≥最大码放高度，返回true。
            double palletPostStackSumHeight = palletPostStackPartService.getSumHeightByPalletNoAndAreaNo(pallet_no, null);
            if (max_height>0&&palletPostStackSumHeight >= max_height) {
                //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
                palletBasic.setIs_full(1);
                palletBasicService.updateIsFull(pallet_no, 1);
                return true;
            }
            double palletPalletizedQt = palletPostStackPartService.getPalletPalletizedQty(pallet_no, null);
            if (maxQty>0&&palletPalletizedQt >= maxQty){
                //需要验证每一摞是否超过数量限制，分混码，混码全部  有子托盘+上子托盘的，  非混码，看每摞，全部摞满在返回true
                palletBasic.setIs_full(1);
                palletBasicService.updateIsFull(pallet_no, 1);
                return true;
            }
            //遍历子托盘数据列表，根据入参托盘编号为托盘基础信息表ID，
            // 子托盘位置配置ID为区域编号从“托盘已码放工件信息表”中获取所有已码放工件高度和。
            // 如果已码放工件高度和+“父托盘已码放工件高度和”≥最大码放高度，执行以下逻辑：
            int count = 0;
            int num = 0;
            for (PalletPosition subPalletPosition : subPalletPositions) {
                String subPalletPositionId = subPalletPosition.getId();
                double subPalletPostStackSumHeight = palletPostStackPartService.getSumHeightByPalletNoAndAreaNo(pallet_no, subPalletPositionId);
                if (max_height>0 && subPalletPostStackSumHeight + palletPostStackSumHeight >= max_height) {
                    //a.如果“父托盘已码放工件高度和”等于0，
                    // 根据入参托盘编号和子托盘编号更新“托盘已码放工件信息表”中是否已码满为是，记录数量，
                    // 如果数量等于子托盘数据列表长度，表示所有子托盘中已码放工件高度全部到达最大码放高度。
                    if (palletPostStackSumHeight == 0) {
                        palletPostStackPartService.updateIsFullByPalletNoAndSubPalletNo(pallet_no, subPalletPositionId);
                        count++;
                    } else {//b.如果“父托盘已码放工件高度和”不等于0，返回true。
                        //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
                        palletBasicService.updateIsFull(pallet_no, 1);
                        palletBasic.setIs_full(1);
                        return true;
                    }

                }
                if (count == subPalletPositions.size()) {
                    //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
                    palletBasic.setIs_full(1);
                    palletBasicService.updateIsFull(pallet_no, 1);
                    return true;
                }
                double subPalletPalletizedQty = palletPostStackPartService.getPalletPalletizedQty(pallet_no, subPalletPositionId);
                if (maxQty>0&&subPalletPalletizedQty+palletPalletizedQt >= maxQty){
                    if (palletPalletizedQt == 0) {
                        palletPostStackPartService.updateIsFullByPalletNoAndSubPalletNo(pallet_no, subPalletPositionId);
                        num++;
                    } else {
                        palletBasicService.updateIsFull(pallet_no, 1);
                        palletBasic.setIs_full(1);
                        return true;
                    }
                }
                if (num == subPalletPositions.size()) {
                    //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
                    palletBasic.setIs_full(1);
                    palletBasicService.updateIsFull(pallet_no, 1);
                    return true;
                }
            }
            // String sql = "select palletized_height from (  " +
            //                 " SELECT   SUM( palletized_height ) AS palletized_height   " +
            //                 " FROM    pallet_post_stack_part   " +
            //                 " WHERE    pallet_basic_id = '"+palletBasic.getId()+"'   " +
            //                 " GROUP BY  area_no  " +
            //             ") aa  ORDER BY   aa.palletized_height DESC limit 1  ";
            // List<Map<String, Object>> mapList =  palletBasicService.findListBySql(sql, null);
            // if(!mapList.isEmpty()){
            //     double palletPostStackSumHeight = StringUtils.getDoubleValue(mapList.get(0).get("palletized_height"));
            //     if (palletPostStackSumHeight>=max_height){
            //         //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
            //         palletBasicService.updateIsFull(pallet_no, 1);
            //         return true;
            //     }
            // }

        }

        // ①　判断是否超重    根据入参中托盘编号从“托盘基础信息表”、“托盘类型配置表”中获取最大码放重量、
        // 满盘空网格最大占比。如果已码放重量大于等于最大码放重量，返回true。

        List<Map<String, Object>> palletBasicInfo = palletBasicService.findByPalletNo(pallet_no);
        double empty_grid_rate = 0;
        if (!palletBasicInfo.isEmpty()) {
            empty_grid_rate = StringUtils.getDoubleValue(palletBasicInfo.get(0).get("empty_grid_rate"));
        }
//由bug8940发现问题，根据设计调整，上面已经判断是否超重，这里不需要再判断了，托盘占比也不在这里判断
//        double new_empty_grid_rate = 0;
//        if (!palletBasicInfo.isEmpty()) {
//            //已码放重量
//            double palletized_weight = StringUtils.getDoubleValue(palletBasicInfo.get(0).get("palletized_weight"));
//            //最大码放重量
//            double max_weight = StringUtils.getDoubleValue(palletBasicInfo.get(0).get("max_weight"));
//
//            //满盘空网格最大占比
//            empty_grid_rate = StringUtils.getDoubleValue(palletBasicInfo.get(0).get("empty_grid_rate"));
//            new_empty_grid_rate = StringUtils.getDoubleValue(palletBasicInfo.get(0).get("new_empty_grid_rate"));
//
//            if (palletized_weight >= max_weight) {
//                //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
//                palletBasic.setIs_full(1);
//                palletBasicService.updateIsFull(pallet_no, 1);
//                return true;
//            }
//
//            //TODO:修改bug7960，新增这里代码sgs20240105-1522
//            if (new_empty_grid_rate <= empty_grid_rate) {
//                palletBasic.setIs_full(1);
//                palletBasicService.updateIsFull(pallet_no, 1);
//                return true;
//            }
//        }
        //②　判断剩余网格无法码放新工件
        //获取所有已码放工件是否已码满。根据托盘编号从“托盘已码放工件信息表”中获取数据，遍历数据，如果有一摞“是否已码满”为否则返回false。
        //调用“调取缓存数据通用方法”中getPalletGridData方法获取未占用网格占比，
        // 若未占用网格占比小于第①步获取的满盘空网格最大占比，那么返回true，否则返回false。

        List<Map<String, Object>> palletPostStackInfo = palletPostStackPartService.findByPalletNo(pallet_no);
        int is_full;
        for (Map<String, Object> map : palletPostStackInfo) {
            is_full = StringUtils.getIntegerValue(map.get("is_full"));
            if (is_full == 0) {
                return false;
            }
        }
        String stationNoL1 = casingService.getStationByNo(station_no).getStationNoL1();
        JSONObject palletGridData = palletBasicService.getPalletGridData(pallet_no, stationNoL1);
        if (palletGridData == null || !"0".equals(palletGridData.getString("code"))) {
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("ERROR", palletGridData != null ? palletGridData.getString("message") : "调用【返回托盘的网格占用情况】数据接口返回空");
            log.error(logService.formatMap("调用【返回托盘的网格占用情况】数据接口异常", stationNoL1, "", keyFieldsMap));
            return false;
        } else {
            //未占用网格占比
            double emptyGridRate = palletGridData.getDouble("emptyGridRate");
            if (emptyGridRate <= empty_grid_rate) {
                //根据托盘编号更新“托盘基础信息表”中是否已满为1是。
                palletBasic.setIs_full(1);
                palletBasicService.updateIsFull(pallet_no, 1);
                return true;
            }
        }

        return false;
    }

    /**
     * 按工位回退托盘上的工件
     *
     * @param stationNo3
     */
    public void rollbackPalletPartByStation3(Station stationNo3) {
    /*   如果入参三级工位实体中分拣策略为按需分拣（分拣策略值大于等于10）且“是否（自动）分拣工位/码盘工位”
        为是且工位类型不为1102（机器人分拣到托盘）和1203（桁架分拣到托盘）时执行以下逻辑：*/
        int sortingStrategy = 0;
        if (stationNo3.getIsSortingType()) {
            sortingStrategy = stationNo3.getSortingStrategy();//分拣策略
        }
        if (stationNo3.getIsStackType()) {
            sortingStrategy = stationNo3.getSortingStrategyOfSortingType();//分拣策略
        }

        int stationType = stationNo3.getStationType();//工位类型
        boolean sortingOrStackType = stationNo3.getIsSortingOrStackType();//是否（自动）分拣工位/码盘工位
        boolean sortingType = stationNo3.getIsSortingType();//是否（自动）分拣工位
        boolean stackType = stationNo3.getIsStackType();//是否（自动）码盘工位
        String stationNo = stationNo3.getStationNo();//工位编号
        boolean isVirtualSteel = stationNo3.getIsVirtualSteel();//是否虚拟钢板
        String parentId = stationNo3.getParentId();
        String stationNoL1 = stationNo3.getStationNoL1();
        //（1）如果入参三级工位实体中是否（自动）分拣工位为true或是否虚拟钢板为true执行以下逻辑：
        if (sortingType || isVirtualSteel) {
            Tasks runingTasks = null;
            VirtualPallets virtualPallets = null;
            String taskNoOrVirtualPalletId = "";
            String task_no = "";
            //    a.如果是否（自动）分拣工位为true，根据入参三级工位实体中parentID获取“生产任务表”中任务状态为1（执行中）的任务。
            if (sortingType) {
                runingTasks = receiveTaskService.findByStationNoAndStatus(parentId, 1);
                if (runingTasks != null) {
                    taskNoOrVirtualPalletId = runingTasks.getTask_no();
                    task_no = runingTasks.getTask_no();
                }
            }
            //b.如果是否虚拟钢板为true。根据入参三级工位实体中parentID获取“虚拟托盘基础信息表”中状态为5（码盘进行中）的任务。
            if (isVirtualSteel) {
                virtualPallets = virtualPalletsService.findByStationNoAndStatus(parentId, 5);
                if (virtualPallets != null) {
                    taskNoOrVirtualPalletId = virtualPallets.getId();
                    task_no = virtualPallets.getTask_no();
                }
            }
            // c.如果上面获取的任务不为空，执行以下逻辑:
            if (!StringUtils.isEmpty(taskNoOrVirtualPalletId)) {
                //    ①　获取入参三级工位对应二级工位下所有三级工位信息。根据入参三级工位实体中parentID调用“调取缓存数据通用方法”中getStation3sByParentId方法，获取二级工位下所有三级工位信息列表。
                List<Station> station3List = virtualPalletsService.cloudStations(-3, parentId, null, null);
                //    ②　遍历三级工位列表，如果所有工位都是禁用状态，调用“发送结束分拣钢板信号”接口。结束方式传98（自动强制结束）。否则执行以下逻辑：
                int forbidNumber = 0; //禁用工位数量
                boolean is_exist_task = false;//是否有任务
                if (station3List != null && station3List.size() > 0) {
                    for (Station station : station3List) {
                        if (station.getStatus() == 0) {
                            forbidNumber++;
                        } else {
                            //    判断当前工位是否有分拣任务，根据工位编号从“工位运行状态表”中获取安全标志状态是3（有分拣任务）的数据
                            StationRunStatus stationRunStatus = stationRunStatusService.findByField("station_no", station.getStationNo());
                            if (stationRunStatus != null && stationRunStatus.getSafety_mark_status() == 3) {
                                is_exist_task = true;
                                break;
                            }
                        }
                    }
                    List<GotPositionNotReturnResult> list = getGotPositionNotReturnResultService.findByTaskNumberAndStation2(taskNoOrVirtualPalletId, stationNo3.getParentId());
                    String sql = "";
                    if (!list.isEmpty()) {
                        sql = "(";
                        for (GotPositionNotReturnResult gotPositionNotReturnResult : list) {
                            int sort_number = gotPositionNotReturnResult.getSort_number();
                            sql += "'" + sort_number + "',";
                        }
                        if (sql.equals("(")) {
                            sql = "";
                        } else {
                            sql = sql.substring(0, sql.length() - 1) + ")";
                        }
                    }

                    if (stationNo3.getStatus() == 0) {
                        //TODO 更新“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”
                        //②　“分拣结果基础表”、“分拣结果工位记录表”和“分拣/码盘结果工件记录表”联表查询，
                        // 根据任务编号和停靠位查询分拣状态为-1（未分拣）的修改为99（强制结束）。
                        List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.findDataByTaskAndStation2(task_no, stationNo3.getParentId(), -1);
                        //查询当前任务已请求未返回的结果信息
                        Tasks byID = receiveTaskService.findByID(task_no);
                        if (byID != null) {
                            List<GotPositionNotReturnResult> gotPositionNotReturnResultList = getGotPositionNotReturnResultService.findByTaskNumberAndStation2(task_no, byID.getStation_no());
                            sortingResultPartsList.forEach(sortingResultPart -> {
                                int sort_number_result = sortingResultPart.getSort_number();
                                AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                                gotPositionNotReturnResultList.forEach(item -> {
                                    int sort_number = item.getSort_number();
                                    if (sort_number_result == sort_number) {
                                        atomicBoolean.set(true);
                                    }
                                });
                                if (!atomicBoolean.get()) {
                                    if (sortingResultPart.getStation_no3().equals(stationNo3.getStationNo())) {
                                        // 根据第（1）步获取的任务编号/虚拟托盘编号和入参三级工位实体中工位号更新“分拣/码盘结果工件记录表”中分拣状态是-1（未分拣）改为4（无法分拣）。
                                        sortingResultPart.setSorted_state(4);
                                        sortingResultPartsService.save(sortingResultPart);
                                    }
                                }
                            });
                        }
                        //TODO 更新“托盘预分配工件实时表”
                        if (sortingStrategy < 50) {
                            //    1)如果入参三级工位中是否（自动）分拣工位为true，根据第（1）步获取的任务编号和入参三级工位实体中工位号更新“托盘预分配工件实时表”中分拣状态是0（未分拣）的改为3（无法分拣）。
                            if (sortingType) {
                                palletPreAllocatePartRealtimesService.updateStatusByTaskNoAndStationNo(taskNoOrVirtualPalletId, stationNo3.getStationNo(), 3);
                            }

                            //2)如果入参三级工位中是否（自动）码盘工位为true，根据第（1）步获取的虚拟托盘编号和入参三级工位实体中工位号更新“虚拟托盘工件表”中码盘工位码盘状态是0（未码盘）的改为3（无法码盘）。
                            if (stackType) {
                                virtualPalletPartsService.updateStackStatusByVirtualPalletIdAndStationNo(taskNoOrVirtualPalletId, stationNo3.getStationNo(), 3, sql);
                            }
                        }
                    }


                    if (forbidNumber == station3List.size() || !is_exist_task) {
                        //如果入参三级工位中是否（自动）分拣工位为true，根据第（1）步获取的任务编号为任务编号和当前三级工位实体中parentID为工位编号删除“托盘预分配工件实时表”中分拣状态是3（无法分拣）的数据
                        if (sortingType) {
                            palletPreAllocatePartRealtimesService.deleteByTaskNoAndStationNo2(taskNoOrVirtualPalletId, parentId);
                        }

                        //如果入参三级工位中是否（自动）码盘工位为true，根据第（1）步获取的虚拟托盘编号为虚拟托盘基础信息表ID和当前三级工位实体中parentID为二级码盘工位编号删除“虚拟托盘工件表”中分拣状态是3（无法码盘）的数据
                        if (isVirtualSteel) {
                            virtualPalletPartsService.deleteByVirtualPalletIdAndStationNo2(taskNoOrVirtualPalletId, parentId, sql);
                        }
                        //判断托盘预码放数据是否与托盘已码放数据相同
                        List<GotPositionNotReturnResult> gotPositionNotReturnResultList1 = gotPositionNotReturnResultService.findListByField("station_no2", parentId);
                        if (gotPositionNotReturnResultList1 != null && gotPositionNotReturnResultList1.size() > 0) {
                            //如果生产任务不为空，修改生产任务强制结束状态为1需结束
                            if (runingTasks != null) {
                                runingTasks.setForce_finish_status(1);
                                receiveTaskService.save(runingTasks);
                            }
                            //如果虚拟托盘不为空，修改生产任务强制结束状态为1需结束
                            if (virtualPallets != null) {
                                virtualPallets.setForce_finish_status(1);
                                virtualPalletsService.save(virtualPallets);
                            }
                            String logMsg = "工位已全部禁用，托盘已码放数量≠预码放数量，无法强制结束钢板分拣，等待接收保存后调起结束";
                            log.info(logService.formatMap(logMsg, stationNo3.getStationNoL1(), null, null));
                        } else {
                            //如果生产任务不为空，修改生产任务强制结束状态为2已结束
                            if (runingTasks != null) {
                                runingTasks.setForce_finish_status(2);
                                receiveTaskService.save(runingTasks);
                            }
                            finishSortingService.sendFinishSorting(parentId, 98, taskNoOrVirtualPalletId, null, null, 98);
                        }
                    } else {
//                        for (Station station : station3List) {
//                            if (station.getStatus() == 0) {
//                                //否则执行以下逻辑：
//
////                                //2)如果入参三级工位中是否（自动）码盘工位为true，根据第（1）步获取的虚拟托盘编号和入参三级工位实体中工位号更新“虚拟托盘工件表”中码盘工位码盘状态是0（未码盘）的改为3（无法码盘）。
////                                if (stackType) {
////                                    virtualPalletPartsService.updateStackStatusByVirtualPalletIdAndStationNo(taskNoOrVirtualPalletId, station.getStationNo(), 3);
////                                }
//
//                                // 根据第（1）步获取的任务编号/虚拟托盘编号和入参三级工位实体中工位号更新“分拣/码盘结果工件记录表”中分拣状态是-1（未分拣）改为4（无法分拣）。
////                                List<Map<String, Object>> sortingResults = sortingResultsService.findIdByTaskAndStation(taskNoOrVirtualPalletId, parentId);
////                                if (sortingResults != null && sortingResults.size() > 0) {
////                                    String sortingResultStationsId = StringUtils.getStringValue(sortingResults.get(0).get("id"));
////                                    sortingResultPartsService.updateByResultStationIdAndSortedState(sortingResultStationsId, station.getStationNo(), -1, 4);
////                                }
//
//                            }
//                        }
//                        //否则执行以下逻辑：
//                        //    1)如果入参三级工位中是否（自动）分拣工位为true，根据第（1）步获取的任务编号和入参三级工位实体中工位号更新“托盘预分配工件实时表”中分拣状态是0（未分拣）的改为3（无法分拣）。
//                        if (sortingType){
//                            palletPreAllocatePartRealtimesService.updateStatusByTaskNoAndStationNo(taskNoOrVirtualPalletId,stationNo,3);
//                        }
//                        //2)如果入参三级工位中是否（自动）码盘工位为true，根据第（1）步获取的虚拟托盘编号和入参三级工位实体中工位号更新“虚拟托盘工件表”中码盘工位码盘状态是0（未码盘）的改为3（无法码盘）。
//                        if (stackType){
//                            virtualPalletPartsService.updateStackStatusByVirtualPalletIdAndStationNo(taskNoOrVirtualPalletId,stationNo,3);
//                        }
//                        // 根据第（1）步获取的任务编号/虚拟托盘编号和入参三级工位实体中工位号更新“分拣/码盘结果工件记录表”中分拣状态是-1（未分拣）改为4（无法分拣）。
//                        List<Map<String, Object>> sortingResults= sortingResultsService.findIdByTaskAndStation(taskNoOrVirtualPalletId, parentId);
//                        if (sortingResults != null && sortingResults.size()>0){
//                            String sortingResultStationsId = StringUtils.getStringValue(sortingResults.get(0).get("id"));
//                            sortingResultPartsService.updateByResultStationIdAndSortedState(sortingResultStationsId,stationNo,-1,4);
//                        }
                    }

                }

            }
        }


        if (sortingStrategy >= 50 && sortingOrStackType && stationType != 1102 && stationType != 1203) {


            //    ①　获取已分配未分拣工件列表。
            //    如果入参三级工位实体中“是否（自动）分拣工位”为是，根据入参三级工位实体的工位编号搜索“托盘预分配工件实时表”中“机器人/桁架分拣工位号”；
            List<Map<String, Object>> partList = palletPreAllocatePartRealtimesService.selectPreAllocatePart(sortingType, stackType, stationNo);

            if (partList.isEmpty()) {
                //TODO : 记录日志已分配未分拣工件列表为空
                return;
            }

            //获取钢板厚度
            String casing_model = StringUtils.getStringValue(partList.get(0).get("casing_model"));
            String task_no = StringUtils.getStringValue(partList.get(0).get("task_no"));
            Casings casings = casingService.findByField("casing_model", casing_model);


            //----记录日志开始
            String palletDetailStr = "", palletPartStr = "";
            List<Map<String, Object>> parts = palletPreAllocatePartRealtimesService.getPart(sortingType, stackType, stationNo);
            for (Map<String, Object> part : parts) {
                LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
                String pallet_position_no = StringUtils.getStringValue(part.get("pallet_position_no"));
                String request_id = StringUtils.getStringValue(part.get("request_id"));
                String part_model = StringUtils.getStringValue(part.get("part_model"));
                String pallet_pre_stack_part_id = StringUtils.getStringValue(part.get("pallet_pre_stack_part_id"));

                PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(pallet_pre_stack_part_id);
                Integer part_position_no = palletPostStackPart.getPart_position_no();
                keyFieldsMap.put("MODULE", "托盘记录");

                palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_no, keyFieldsMap, "");
                palletPartStr = palletPositionService.getPalletPart(pallet_position_no, part_position_no + "", request_id, 0);
                if (StringUtils.isEmpty(palletPartStr)) {
                    palletPartStr = palletPositionService.getPalletPart(pallet_position_no, part_position_no + "", request_id, -1);
                }
                keyFieldsMap.put("part_model", part_model);
                keyFieldsMap.put("pallet_detail", palletDetailStr);
                keyFieldsMap.put("pallet_part", palletPartStr);
                keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                log.info(logService.formatMap("由于工位禁用，预规划工件不再分拣，回退预码放", stationNoL1, null, keyFieldsMap));
            }


            //----记录日志结束


            // ②　遍历第①步，按工件位置回退。根据第一步获取的托盘预码放工件信息表ID从“托盘已码放工件信息表”中获取托盘已码放工件信息实体。
            for (Map<String, Object> map : partList) {
                String pallet_pre_stack_part_id = StringUtils.getStringValue(map.get("pallet_pre_stack_part_id"));//托盘预码放工件信息表ID
                Integer count = StringUtils.getIntegerValue(map.get("cou"));//需回退工件数量
                PalletPostStackPart postStackPart = palletPostStackPartService.findByID(pallet_pre_stack_part_id);
                String pallet_basic_id = postStackPart.getPallet_basic_id();
                PalletBasic palletBasic = palletBasicService.findByID(pallet_basic_id);
                String pallet_position_id = palletBasic.getPallet_position_id();

                redisService.delPalletDataFromRedis(pallet_position_id);

                int pre_palletized_qty = postStackPart.getPre_palletized_qty();//预码放工件数量
                double pre_palletized_height = postStackPart.getPre_palletized_height();//预码放工件高度
                Integer palletized_qty = postStackPart.getPalletized_qty();//已码放工件数量
                //    计算当前工件位置的“预码放工件数量”=“托盘已码放工件信息实体”的“预码放工件数量”-第① 步中的“需回退工件数量”。
                int preQTY = pre_palletized_qty - count;//计算的“预码放工件数量”

                //    计算当前工件位置的“预码放工件高度”=“托盘已码放工件信息实体”的“预码放工件高度”-计算的“预码放工件数量”*“托盘已码放工件信息表”中单个工件厚度。
                double preHeight = pre_palletized_height - preQTY * casings.getSteel_thickness();//计算的“预码放工件高度”

                StandardParts standardParts = standardPartsService.findByField("part_model", postStackPart.getPart_model());

                palletBasic.setPre_qty(palletBasic.getPre_qty() - count);
                palletBasic.setPre_weight(palletBasic.getPre_weight() - standardParts.getPart_weight() * count);
                // 如果计算出的“预码放工件数量”等于0并且“托盘已码放工件信息实体”中“已码放工件数量”等于0
                if (preQTY == 0 && palletized_qty == 0) {
                    //    根据托盘预码放工件信息表ID删除“托盘已码放工件信息表”、“托盘预码放工件信息表”
                    palletPostStackPartService.delete(pallet_pre_stack_part_id);
                    palletPreStackPartService.delete(pallet_pre_stack_part_id);

                    //    ，调用“在托盘中取消工件占用网格”方法
                    double emptyGridRate = 0.0;
                    JSONObject jsonObject = virtualPalletsService.cancelPartGridDataInPallet(pallet_basic_id, postStackPart.getPart_position_no(), stationNo3.getStationNoL1());
                    if (jsonObject != null) {
                        emptyGridRate = jsonObject.getDouble("emptyGridRate");
                    }
                    //    根据托盘基础信息表ID更新“托盘基础信息表”中未占用网格占比为调用“在托盘中取消工件占用网格”方法的返回值未占用网格占比

                    // palletBasicService.updateEmptyGridRate(pallet_basic_id, emptyGridRate);
                    palletBasic.setEmpty_grid_rate(emptyGridRate);
                } else {
                    //   否则，根据托盘预码放工件信息表ID更新“托盘已码放工件信息表”中预码放工件数量=计算出的“预码放工件数量”、预码放工件高度=计算的“预码放工件高度”。
                    postStackPart.setPre_palletized_qty(preQTY);
                    postStackPart.setPre_palletized_height(preHeight);
                    postStackPart.setIs_full(0);
                    palletPostStackPartService.save(postStackPart);

                    //如果“托盘基础信息表”中放置工件方式为1（凌空固定高度放置工件）工件放置高度不变，
                    // 如果为2（凌空计算最小高度放置工件）或3（按当前垛高度放置工件）时工件放置高度-单个工件厚度。
                    if (palletBasic.getPut_part_type() == 2 || palletBasic.getPut_part_type() == 3) {
                        PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(pallet_pre_stack_part_id);
                        Double put_height = palletPreStackPart.getPut_height();//工件放置高度
                        palletPreStackPart.setPut_height(preQTY * casings.getSteel_thickness());
                        palletPreStackPartService.save(palletPreStackPart);
                    }
                }
                palletBasicService.save(palletBasic);

            }


            // ③　更新“托盘预分配工件实时表”。
            /*如果入参三级工位实体中“是否（自动）分拣工位”为是，任务编号为第①步获取的任务编号，“机器人/桁架分拣工位号”为入参三级工位实体的工位编号；
            状态为未分拣。更新字段：分拣状态为3（无法分拣），清空分配码盘机器人、分配托盘位置编号、分配托盘id、托盘预码放工件信息表ID。*/
            /*如果入参三级工位实体中“是否（自动）码盘工位”为是，任务编号为第①步获取的任务编号，“分配码盘机器人”为入参三级工位实体的工位编号；状态为未分拣。
            更新字段：分配状态为0（未分配），清空分配码盘机器人、分配托盘位置编号、分配托盘id、托盘预码放工件信息表ID。*/
            palletPreAllocatePartRealtimesService.updatePreAllocate(task_no, sortingType, stackType, stationNo);
        }
    }

    /**
     * 按托盘回退托盘上的工件
     *
     * @param pallet_position_no
     */
    public void rollbackPalletPartByPallet(String pallet_position_no) {

        boolean is_sorting_strategy = false;//是否按需分拣
        String logStationNo = "";
        /*(1)获取分拣策略。根据入参托盘位置编号从“工位托盘关系表”中获取“是否子托盘”为0否，
        “是否备用工位”为0否的三级工位ID，根据三级工位ID调用“调取缓存数据通用方法”中cloudStations方法，获取三级工位实体信息列表。
        如果三级工位实体信息列表中只要有一个工位的分拣策略为“按需分拣”，执行以下逻辑：*/
        List<Map<String, Object>> stationList = stationPalletRelationService.findStationByPallePositionId(pallet_position_no);
        for (int j = 0; j < stationList.size(); j++) {
            Map<String, Object> map = stationList.get(j);
            String station_id = StringUtils.getStringValue(map.get("station_id"));
            Station stationByNo = stationService.getStationByNo(station_id);
            logStationNo = stationByNo.getStationNoL1();
            if (stationByNo.getSortingStrategyOfSortingType() >= 50) {//按需分拣
                is_sorting_strategy = true;
                break;
            }
        }

        String logMsg = "";
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();

        if (is_sorting_strategy) {
            // ①　获取已分配未分拣工'件列表。
        /*根据入参托盘位置编号搜索“托盘预分配工件实时表”中“分配托盘位置编号”，状态为未分拣，是否已分配为1已分配，
        根据托盘预码放工件信息表ID分组，汇总出托盘编号、工件位置号、“需回退工件数量”等信息。*/
            List<Map<String, Object>> partList = palletPreAllocatePartRealtimesService.findByPallet(pallet_position_no);
            if (partList != null && partList.size() > 0) {

                // ②　遍历第①步，按工件位置回退。
                for (int i = 0; i < partList.size(); i++) {
                    LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                    Map<String, Object> map = partList.get(i);
                    String pallet_pre_stack_part_id = StringUtils.getStringValue(map.get("pallet_pre_stack_part_id"));
                    String task_no = StringUtils.getStringValue(map.get("task_no"));
                    String casing_model = StringUtils.getStringValue(map.get("casing_model"));
                    Casings casings = casingService.findByField("casing_model", casing_model);
                    Integer count = StringUtils.getIntegerValue(map.get("cou"));//需回退工件数量

                    List<PalletPostStackPart> palletPostStackParts = palletPostStackPartService.findListByField("id", pallet_pre_stack_part_id);
                    Integer part_position_no = palletPostStackParts.get(0).getPart_position_no();
                    // Integer part_position_no = StringUtils.getIntegerValue(map.get("part_position_no"));//工件位置号
                    String request_id = StringUtils.getStringValue(map.get("request_id"));//请求报文ID
                    //    根据第一步获取的托盘预码放工件信息表ID从“托盘已码放工件信息表”中获取托盘已码放工件信息实体。
                    PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(pallet_pre_stack_part_id);
                    String part_model = palletPostStackPart.getPart_model();
                    int pre_palletized_qty = palletPostStackPart.getPre_palletized_qty();//预码放工件数量
                    double pre_palletized_height = palletPostStackPart.getPre_palletized_height();//预码放工件高度
                    String pallet_basic_id = palletPostStackPart.getPallet_basic_id();
                    //    计算当前工件位置的“预码放工件数量”=“托盘已码放工件信息实体”的“预码放工件数量”-第① 步中的“需回退工件数量”。
                    int preQTY = pre_palletized_qty - count;//计算的“预码放工件数量”
                    PalletBasic palletBasic = palletBasicService.findByID(pallet_basic_id);
                    //    计算当前工件位置的“预码放工件高度”=“托盘已码放工件信息实体”的“预码放工件高度”-计算的“预码放工件数量”*“托盘已码放工件信息表”中单个工件厚度。
                    double preHeight = pre_palletized_height - preQTY * casings.getSteel_thickness();//计算的“预码放工件高度”
                    Integer palletized_qty = palletPostStackPart.getPalletized_qty();

                    String palletDetailStr = "", palletPartStr = "";
                    keyFieldsMap.put("MODULE", "托盘记录");
                    keyFieldsMap.put("part_model", part_model);
                    keyFieldsMap.put("PALLET_NO", palletBasic.getId());

                    palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_no, keyFieldsMap, "");
                    palletPartStr = palletPositionService.getPalletPart(pallet_position_no, part_position_no + "", request_id, 0);
                    if (StringUtils.isEmpty(palletPartStr)) {
                        palletPartStr = palletPositionService.getPalletPart(pallet_position_no, part_position_no + "", request_id, -1);
                    }
                    keyFieldsMap.put("pallet_detail", palletDetailStr);
                    keyFieldsMap.put("pallet_part", palletPartStr);
                    keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                    log.info(logService.formatMap("托盘更换，预规划工件还未码放，回退预码放", logStationNo, null, keyFieldsMap));


                    // 如果计算出的“预码放工件数量”等于0并且“托盘已码放工件信息实体”中“已码放工件数量”等于0
                    if (preQTY == 0 && palletized_qty == 0) {
                        //    根据托盘预码放工件信息表ID删除“托盘已码放工件信息表”、“托盘预码放工件信息表”
                        palletPostStackPartService.delete(pallet_pre_stack_part_id);
                        palletPreStackPartService.delete(pallet_pre_stack_part_id);
                        //    ，调用“在托盘中取消工件占用网格”方法
                        double emptyGridRate = 0.0;
                        JSONObject jsonObject = stationService.cancelPartGridDataInPallet(pallet_basic_id, part_position_no, logStationNo);
                        if (jsonObject != null) {
                            emptyGridRate = jsonObject.getDouble("emptyGridRate");
                        }
                        //    根据托盘基础信息表ID更新“托盘基础信息表”中未占用网格占比为调用“在托盘中取消工件占用网格”方法的返回值未占用网格占比

                        palletBasicService.updateEmptyGridRate(pallet_basic_id, emptyGridRate);


                    } else {
                        //   否则，根据托盘预码放工件信息表ID更新“托盘已码放工件信息表”中预码放工件数量=计算出的“预码放工件数量”、预码放工件高度=计算的“预码放工件高度”。
                        palletPostStackPart.setPre_palletized_qty(preQTY);
                        palletPostStackPart.setPre_palletized_height(preHeight);
                        palletPostStackPart.setIs_full(0);
                        palletPostStackPartService.save(palletPostStackPart);

                        //如果“托盘基础信息表”中放置工件方式为1（凌空固定高度放置工件）工件放置高度不变，
                        // 如果为2（凌空计算最小高度放置工件）或3（按当前垛高度放置工件）时工件放置高度-单个工件厚度。
                        if (palletBasic.getPut_part_type() == 2 || palletBasic.getPut_part_type() == 3) {
                            PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(pallet_pre_stack_part_id);
                            Double put_height = palletPreStackPart.getPut_height();//工件放置高度
                            palletPreStackPart.setPut_height(preQTY * casings.getSteel_thickness());
                            palletPreStackPartService.save(palletPreStackPart);
                        }
                    }
                    // ③　更新“托盘预分配工件实时表”。
            /*任务编号为第①步获取的任务编号，“分配托盘位置编号”为入参托盘位置编号；状态为未分拣。更新字段：分配状态为0（未分配），
            清空分配码盘机器人、分配托盘位置编号、分配托盘id、托盘预码放工件信息表ID。*/
                    palletPreAllocatePartRealtimesService.updatePreAllocate(task_no, pallet_position_no);

                }

            } else {
                logMsg = "按托盘回退托盘上的工件方法\"托盘预分配工件实时表\"中已分配未分拣的工件列表为空";
                log.warn(logService.formatMap(logMsg, logStationNo, linkedHashMap));
                return;
            }
        }
    }

    /**
     * 8.2.15.接收钢板巡边结果的数据接口
     *
     * @param jsonObject
     */
    public void saveCornerResult(JSONObject jsonObject) {
        //（1）解析jsonObject获取停靠位(station)、任务编号（steel_no）和
        // 巡边结果内容（corner_x、corner_y、corner_a、corner_b、corner_c、corner_d）。
        //（2）验证工位号是否为空。如果工位号为空，则提示“从视觉子系统【接收巡边结果】停靠位（station）不能为空”。
        //（3）验证任务编号是否为空。如果任务编号为空，则提示“从视觉子系统【接收巡边结果】任务编号（steel_no）不能为空”。
        //（4）组织巡边结果对象。
        String jsonString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        JSONObject data = jsonObject.getJSONObject("data");
        String station = data.getString("station");
        String steel_no = data.getString("steel_no");
        String logMsg = "";
        String logStationNo = "XTJK";
        Map<String, Object> linkedHashMap = new LinkedHashMap<>();
        if (StringUtils.isEmpty(station)) {
            logMsg = "从视觉子系统【接收巡边结果】停靠位（station）不能为空";
            log.error(logService.formatMap(logMsg, logStationNo, jsonString, linkedHashMap));
        }
        Station stationByNo = stationService.getStationByNo(station);
        linkedHashMap.put("STATION_NO2", station + "," + stationByNo.getStationShortName());
        linkedHashMap.put("TASK_NO", steel_no);

        logStationNo = stationByNo.getStationNoL1();
        if (StringUtils.isEmpty(steel_no)) {
            logMsg = "从视觉子系统【接收巡边结果】任务编号（steel_no）不能为空";
            log.error(logService.formatMap(logMsg, logStationNo, jsonString, linkedHashMap));
        }

        //{
        //"status": 0,
        //"message": "OK",
        //"data":
        //  {
        //      "corner_x":225.458,
        //      "corner_y":756.21,
        //      "corner_a":0.0001,
        //      "corner_b":0.0001,
        //      "corner_c":0.0001,
        //      "corner_d":0.0001,
        //      "station": "STZ2104_01",
        //      "steel_no": "d2022217161940702"
        //  }
        //}
        //①　声明巡边结果对象。JSONObject obj =  new JSONObject()。
        //②　给obj添加key为“corner_x”，值为第（1）步获取的“corner_x”值。
        //③　给obj添加key为“corner_y”，值为第（1）步获取的“corner_y”值。
        //④　给obj添加key为“corner_a”，值为第（1）步获取的“corner_a”值。
        //⑤　给obj添加key为“corner_b”，值为第（1）步获取的“corner_b”值。
        //⑥　给obj添加key为“corner_c”，值为第（1）步获取的“corner_c”值。
        //⑦　给obj添加key为“corner_d”，值为第（1）步获取的“corner_d”值。
        data.remove("station");
        data.remove("steel_no");
        String key = "iicpWeb:synxfj:steelPlateCornerResult" + station + "-" + steel_no;
        //（5）如果工位号和任务编号不为空，
        // 则存入到key“iicpWeb:synxfj:steelPlateCornerResult”的redis中。
        // 存储的key为任务编号+“-”+停靠位，值为巡边结果内容对象(obj)。
        redisService.set(key, data);
        logMsg = "从视觉子系统接收【钢板巡边信号】接收成功";

        new Thread(new Runnable() {
            @Override
            public void run() {
                String systemCode = receiveTaskService.getParam("sys_code");
                if ("synx_fj".equals(systemCode)) {
                    String isReissueReturnPart = SysConfig.getString("isReissueReturnPart");
                    if ("1".equals(isReissueReturnPart)) {
                        String key2 = "iicpWeb:synxfj:waitReturnPart" + steel_no;
                        BoundListOperations boundListOperations = redisService.getBoundListOperationsByKey(key2);
                        try {
                            List range = boundListOperations.range(0, -1);
                            if (range.size() > 0) {
                                for (Object o : range) {
                                    Map object = (Map) o;
                                    JSONObject jsonObject = JSONObject.parseObject(JSON.toJSONString(object));
                                    returnPartService.steelWorkpieceDataInterface(jsonObject, new Date(), jsonObject.getString("fileName"));
                                    String logMsg = "从视觉子系统接收【钢板巡边信号】接收成功--补发工件请求";
                                    log.debug(logService.formatMap(logMsg, "XTJK", JSON.toJSONString(object), null));
                                }
                            }
                        } catch (Exception e) {
                            String logMsg = "从视觉子系统接收【钢板巡边信号】接收成功--补发工件请求";
                            LinkedHashMap<String, Object> errMap = new LinkedHashMap<>();
                            errMap.put("ERROR", e.getStackTrace());
                            log.debug(logService.formatMap(logMsg, "XTJK", JSON.toJSONString(errMap), null));
                        }
                    }
                }
            }
        }).start();

        log.info(logService.formatMap(logMsg, logStationNo, jsonString, linkedHashMap));
    }

    /**
     * 根据码盘策略判断托盘是否需要考虑占比
     *
     * @param pallet_strategy 码盘策略
     * @return
     */
    public boolean palletProportion(int pallet_strategy) {
        //如果入参“码盘策略”是1（按型号码垛）、3（单型号堆垛码盘）、4（按工件流向码盘），考虑占比，返回true。其他返回false。
        if (pallet_strategy == 1 || pallet_strategy == 3 || pallet_strategy == 4) {
            return true;
        }
        return false;

    }

    public void sortingResultProcess(JSONObject data){
        /**
         * 1)获取“任务编号”和“工件序号”。从入参“视觉文件内容”中获取。
         */
        String steel_no = data.getString("steel_no");
        Integer sort_no = data.getInteger("sort_no");
        /**
         * 2)获取“联抓编号”变量。通过“任务编号”和“工件序号”从“托盘预分配工件实时表”获取“联抓编号”。
         */
        Map<String, Object> idAndJointGrabNo = palletPreAllocatePartRealtimesService.findIdAndJointGrabNo(steel_no, sort_no);
        if (idAndJointGrabNo == null){
//                    log.error(logService.formatMap("从视觉子系统【接收分拣结果或码盘结果】联抓编号为空", stationByNo.getStationNoL1(), null, keyFieldsMap));
            return;
        }
        /**
         * 3)如果“联抓编号”为空，结束方法处理。
         */
        String joint_grab_no = StringUtils.getStringValue(idAndJointGrabNo.get("joint_grab_no"));
        if (StringUtils.isEmpty(joint_grab_no)){
            return;
        }
        /**
         * 4)更新“分拣/码盘结果工件记录表”。通过“分拣/码盘结果工件记录表”和“托盘预分配工件实时表”，
         * 关联条件：“分拣/码盘结果工件记录表”的“生产任务编号”等于“托盘预分配工件实时表”的“生产任务编号”，
         * “分拣/码盘结果工件记录表”的“工件序号”等于“托盘预分配工件实时表”的“工件序号”，更新条件：“托盘预分配工件实时表”的“联抓编号”为“联抓编号”变量。
         */
        sortingResultsService.updateSortedState(joint_grab_no);
    }

    /**
     *分拣系统保存工件分拣或码盘结果的数据接口
     * @param data
     * @param fileName
     * @param place 位置1表示手动点击页面确认按钮调用，2表示接受save文件调用
     */
    public Map<String, Object> save(JSONObject data, String fileName,int place,AtomicReference<String> atomicReference,LinkedHashMap<String, Object> keyFieldsMap){
        Map<String, Object> returnMap = new HashMap<>();
        Date date = new Date();
        atomicReference.set("XTJK");

        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //如果不是HTTP交互
        if(!"1".equals(visionInterfaceType)) {
            keyFieldsMap.put("vision_interface_type","共享文件夹");
        }else {
            keyFieldsMap.put("vision_interface_type","HTTP");
        }

        //  keyFieldsMap.put("REQUEST_ID", "");
        String request_log_id = data.getString("request_log_id");
        Long request_file_time = data.getLong("request_file_time");
        String requestStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        keyFieldsMap.put("REQUEST_ID", request_log_id);
        keyFieldsMap.put("MODULE", "");
        keyFieldsMap.put("STATION_NO2", "");
        keyFieldsMap.put("STATION_NO3", "");
        keyFieldsMap.put("TASK_NO", "");
        keyFieldsMap.put("CASING_MODEL", "");
        keyFieldsMap.put("SORT_NUMBER", "");
        keyFieldsMap.put("PART_MODEL", "");
        keyFieldsMap.put("SIZE_TYPE_NO", "");
        keyFieldsMap.put("SORTED_STATE", "");
        keyFieldsMap.put("PALLET_POSITION_NO", "");
        keyFieldsMap.put("PALLET_NO", "");
        keyFieldsMap.put("FILE", fileName);
        keyFieldsMap.put("GRAPH_CODE_CONTENT", data.getString("graph_code_content"));
        SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        keyFieldsMap.put("RECEIVE_FILE_TIME", request_file_time!=null?sdfTemp.format(request_file_time):"");


        //监控中心日志----start
        String id = "";
        //detection_time	DateTime	是	分拣或码盘时间
        String detection_time = "";
        //station	String	是	机器人或桁架工位号，根据机器人或桁架工位号可以查询出相应的停靠位。
        String station = "";
        //steel_station	String	是	钢板工位号，停靠位，忽略该字段。
        String steel_station = "";
        //steel_no	String	否	任务编号（原钢板编号），即task_no。如果是码盘区域的虚拟钢板，则为批次号。如果是传送带码盘区域，则没有钢板编号，该值为null。
        String steel_no = "";
        //model	String	否	套料图型号。如果是码盘区域的虚拟钢板，则为批次号。如果没有钢板编号，则该值为null。
        String model = "";
        //part_id	String	是	工件唯一id
        String part_id = "";
        //sort_no	Int	是	工件序号。如果没有钢板编号，则该值为null。
        Integer sort_no = null;
        //part_model	String	是	工件型号
        String part_model = "";
        //sorted_status	Int	是	分拣状态,1无工件、2未识别、3抓取失败、4码盘失败、5分拣（码盘）成功、6行程受限
        String sortedStatusStr = "";
        Integer sorted_status = null;
        //pallet	String	是	托盘位置编号，即pallet_position_no。分拣系统内部托盘位置唯一标识。如果不需要托盘，则为空或null
        String pallet = "";
        //pallet_area_no	String	是	工件绑定矩形左上角占用的网格：【网格行号】+“,”+【网格列号】
        String pallet_area_no = "";
        //pallet_id	String	是	托盘编号，托盘唯一编号，即pallet_no。如果不需要托盘或是虚拟托盘，则该值为空或null。
        String pallet_id = "";
        //qr_code	String	否	需要打码的内容，如果打码失败和异常该值为空，如果没有随动打码该值为空
        String qr_code = "";
        try {
            id = data.getString("id");
            detection_time = data.getString("detection_time");
            station = data.getString("station");
            steel_station = data.getString("steel_station");
            steel_no = data.getString("steel_no");
            model = data.getString("model");
            part_id = data.getString("part_id");
            sort_no = data.getInteger("sort_no");
            part_model = data.getString("part_model");
            sortedStatusStr = data.getString("sorted_status");
            sorted_status = data.getInteger("sorted_status");
            pallet = data.getString("pallet");
            pallet_area_no = data.getString("pallet_area_no");
            pallet_id = data.getString("pallet_id");
            qr_code = data.getString("qr_code");
        } catch (Exception e) {
//            Map<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
            keyFieldsMap.put("ERROR", e.getMessage());
            returnMap.put("response_result","3");
            returnMap.put("response_data","从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】报文内容错误");
            log.error(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】报文内容错误", "XTJK", JSON.toJSONString(data, SerializerFeature.WriteMapNullValue)+JSON.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        /**
         * (2)获取“二级工位实体”。
         * ①　获取“二级工位编号”。先从入参的“视觉文件内容”中获取“steel_station”属性值（停靠位编号）。
         * 如果“停靠位编号”为空，再从入参的“视觉文件内容”中获取“station”（机器人或桁架工位号）。
         * 如果“二级工位编号”为空，则提示“从视觉子系统【接收分拣结果或码盘结果】停靠位编号（steel_station）不能为空”，结束处理。
         */
        String stationNoTwo = "";
        if (StringUtils.isEmpty(steel_station)){
            if (StringUtils.isEmpty(station)){
                returnMap.put("response_result","3");
                returnMap.put("response_data","从视觉子系统【接收分拣结果或码盘结果】停靠位编号（steel_station）不能为空");
                log.error(logService.formatMap("从视觉子系统【接收分拣结果或码盘结果】停靠位编号（steel_station）不能为空", "XTJK",  JSON.toJSONString(data, SerializerFeature.WriteMapNullValue)+JSON.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }else{
                stationNoTwo = station;
            }
        }else{
            stationNoTwo = steel_station;
        }
        /**
         * ②　根据“二级工位编号”调用“BaseService”类的“getStationByNo”方法，获取二级工位实体。
         * 如果“二级工位实体”为空，则提示“从视觉子系统【接收分拣结果或码盘结果】停靠位编号（steel_station）不存在”，结束处理。
         */
        Station stationByNo = stationService.getStationByNo(stationNoTwo);
        if (stationByNo == null){
            returnMap.put("response_result","3");
            returnMap.put("response_data","从视觉子系统【接收分拣结果或码盘结果】停靠位编号（steel_station）不存在");
            log.error(logService.formatMap("从视觉子系统【接收分拣结果或码盘结果】停靠位编号（steel_station）不存在", "XTJK", JSON.toJSONString(data, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        atomicReference.set(stationByNo.getStationNoL1());

        if (stationByNo.getIsSortingType()){
            if (StringUtils.isEmpty(steel_station)){
                returnMap.put("response_result","3");
                returnMap.put("response_data","从视觉子系统【接收分拣结果或码盘结果】停靠位编号（steel_station）不能为空");
                log.error(logService.formatMap("从视觉子系统【接收分拣结果或码盘结果】停靠位编号（steel_station）不能为空", "XTJK",  JSON.toJSONString(data, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
        }
        /**
         * (3)如果入参“二级工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，执行以下逻辑：
         */
        if (stationByNo.getSortingStrategy() == 13) {
            /**
             * ①　从redis获取“内部任务编号和内部工件序号”变量。key为“iicpWeb:{入参中“二级工位编号”}:jointGrab:{入参中“三级工位编号”}:{入参“任务编号”}:{入参“工件序号”}”。
             */
            String key = "iicpWeb:" + stationNoTwo + ":jointGrab:" + station + ":" + steel_no + ":" + sort_no;
            String taskNoAndSortNo = StringUtils.getStringValue( redisService.get(key));
            /**
             * ②　获取“内部任务编号”和“内部工件序号”变量。如果“内部任务编号和内部工件序号”变量不为空，执行以下逻辑：
             */
            if (StringUtils.isNotEmpty(taskNoAndSortNo)){
                /**
                 * A.从“内部任务编号和内部工件序号”变量中用“,”拆分出“内部任务编号”和“内部工件序号”变量。
                 */
                String[] taskNoAndSortNoArray = taskNoAndSortNo.split(",");
                String taskNo = taskNoAndSortNoArray[0];
                String sortNo = taskNoAndSortNoArray[1];
                /**
                 * B.用“内部任务编号”替换入参的“任务编号”
                 */
                steel_no = taskNo;
                data.put("steel_no", taskNo);
                /**
                 * C.用“内部工件序号”替换入参的“工件序号”。
                 */
                sort_no = Integer.parseInt(sortNo);
                data.put("sort_no", sort_no);
                /**
                 * D.从redis中删除key“iicpWeb:jointGrab:{入参中“二级工位编号”}:{入参中“三级工位编号”}:{入参“任务编号”}:{入参“工件序号”}”。
                 */
                redisService.del(key);
                /**
                 * ③　给入参data属性中添加key为“isLayFlatStackingFirstPart 是否一个联抓编号平铺混码第一个工件”，值为“true”。
                 */
            }
            data.put("isLayFlatStackingFirstPart",true);
            //④　调用“分拣结果预处理”。入参：data
            sortingResultProcess(data);
        }
        String jointGrabNo = "";
        String jointGrabId = "";
        String grabPutType = stationByNo.getGrabPutTypes();//抓取放置方式
        if ((grabPutType.contains(",1,"))){
            Map<String, Object> idAndJointGrabNo = palletPreAllocatePartRealtimesService.findIdAndJointGrabNo(steel_no, sort_no);
            if (idAndJointGrabNo != null){
                jointGrabNo  = StringUtils.getStringValue(idAndJointGrabNo.get("joint_grab_no"));
                jointGrabId = StringUtils.getStringValue(idAndJointGrabNo.get("id"));
            }
        }

        //1)保存入参中当前工件序号的分拣或码盘结果。调用“单工件分拣或码盘结果处理”方法.
        if(1401==stationByNo.getStationTypeL1() || 1502==stationByNo.getStationTypeL1()){
            //获取“同批所有工件型号”。从redis中获取key为“iicpWeb:{二级码盘工位编号}:jointGrab:1:{入参工位编号}”的数据。如果不存在，则结束处理
            String redisKey = "iicpWeb:" + stationByNo.getParentId() + ":jointGrab:1:" + stationByNo.getStationNo();
            ObjectMapper mapper = new ObjectMapper();
            Object redisObject = redisService.get(redisKey);
            if (redisObject == null){
                data.put("isLastOnePart",true);
            }else{
                String redisPartModel =(String) redisObject;
                String[] redisPartModelList = redisPartModel.split(",");
//                for(int i=0;i<redisPartModelList.length;i++){
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            extracted(redisPartModelList, stationByNo);
                        }
                    }).start();
//                }
                data.put("isLastOnePart",false);
            }
            returnMap = saveSinglePart(data, fileName,place);
        }else {
            returnMap = saveSinglePart(data, fileName,place);
        }
        //如果第一个报文校验没有通过，结束处理。
        if (returnMap.get("flag")!=null&&returnMap.get("flag").equals(false)){
            return returnMap;
        }
        //如果是save文件进来的才处理联抓的
        if (place == 2|| (place == 2&&grabPutType.contains(",1,")) ||grabPutType.contains(",2,")) {

            //2)保存其他联抓工件的分拣或码盘结果：
            //①　获取“二级工位实体”。从入参的“视觉文件内容”中获取“steel_station”属性值，调用“BaseService”类的“getStationByNo”方法，获取二级工位实体。
            // String stationNo = ;
//            Station stationByNo = stationService.getStationByNo(station);
//            boolean needJointGrabPart = stationByNo.getNeedJointGrabPart();//是否需要联抓工件 专用于分拣工位
//            //②　如果“二级工位实体”中的“是否需要联抓工件”为false时，结束处理。
//            if (!needJointGrabPart) {
//                log.debug(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】是否需要联抓工件为false", stationByNo.getStationNoL1(), null, null));
//                return returnMap;
//            }

//            if(!grabPutType.contains(",1,")){
//                return returnMap;
//            }
            //分拣工位对于多工件同时抓取同时码放的情况，增加其它同联抓编号的工件的保存结果功能
            //如果“二级工位实体”中的“是否（自动）分拣工位”为“true”并且“抓取码放类型”包含“,1,”，则执行以下逻辑：
//            if(grabPutType.contains(",1,") && stationByNo.getIsSortingType()){
            /**
             * 如果“二级工位实体”中的“是否（自动）分拣工位”为“true”并且（“抓取码放类型”包含“,1,” 或者 “抓取码放类型”包含“,2,” ），则执行以下逻辑：
             */
            if((grabPutType.contains(",1,")||grabPutType.contains(",2,")) && stationByNo.getIsSortingType()){
                //③　获取联抓编号。从“生产任务子表”获取“联抓编号”。查询条件：“任务编号”为入参“视觉文件内容”中“steel_no”属性值，“工件序号”为入参“视觉文件内容”中“sort_no”属性值。如果“联抓编号”为空，结束处理。
//                TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(steel_no, sort_no);
//                String joint_grab_no = taskParts.getJoint_grab_no();
//                if (StringUtils.isEmpty(joint_grab_no)) {
//                    log.debug(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】联抓编号为空", stationByNo.getStationNoL1(), null, null));
//                    return returnMap;
//                }
                /**
                 * ①获取联抓编号和记录ID。
                 * 从“托盘预分配工件实时表”获取“联抓编号”和记录ID。
                 * 查询条件：“任务编号”为入参“视觉文件内容”中“steel_no”属性值，“工件序号”为入参“视觉文件内容”中“sort_no”属性值。如果“联抓编号”为空，结束处理。
                 */
                String joint_grab_no = "";
                String joint_grab_id = "";
                Map<String, Object> idAndJointGrabNo = palletPreAllocatePartRealtimesService.findIdAndJointGrabNo(steel_no, sort_no);
                if (idAndJointGrabNo == null){
//                    log.error(logService.formatMap("从视觉子系统【接收分拣结果或码盘结果】联抓编号为空", stationByNo.getStationNoL1(), null, keyFieldsMap));
//                    return returnMap;
                }else{
                    joint_grab_no = StringUtils.getStringValue(idAndJointGrabNo.get("joint_grab_no"));
                    joint_grab_id = StringUtils.getStringValue(idAndJointGrabNo.get("id"));
                }
                if (StringUtils.isEmpty(joint_grab_no)){
                    if (StringUtils.isEmpty(jointGrabNo)){
                        return returnMap;
                    }else{
                        joint_grab_no = jointGrabNo;
                    }
                }
                if (StringUtils.isEmpty(joint_grab_id)){
                    if (StringUtils.isEmpty(jointGrabId)){
                        return returnMap;
                    }else{
                        joint_grab_id = jointGrabId;
                    }
                }
                String  palletPreAllocatePartRealtimeId = StringUtils.getStringValue(joint_grab_id);
                //④　获取“联抓工件列表”。从“生产任务子表”和“托盘预分配工件实时表”内连接查询工件序号，两表关联条件为任务编号和工件序号。
                // 查询条件：任务编号为上面获取的“任务编号”，工位编号为“二级工位实体”的工位编号，联抓编号从上面获取“联抓编号”，工件序号不等于入参的工件序号，分拣状态为“2已分拣”。按照工序序号字段正序排序。
                /**
                 *②获取“联抓工件列表”。
                 * 从“托盘预分配工件实时表”查询工件序号列表。
                 * 查询条件：任务编号为上面获取的“任务编号”，工位编号为“二级工位实体”的工位编号，联抓编号从上面获取“联抓编号”，记录ID不等于获取的记录ID，
                 * 分拣状态为“0 未分拣”或“4 分拣失败”。按照工件序号字段正序排序。
                 */
                List<Map<String, Object>> sortNoList = receiveTaskPartsService.findSortNumberAndPartModel(steel_no, stationByNo.getStationNo(), joint_grab_no,palletPreAllocatePartRealtimeId, sort_no);
                //会出现缺少保存工件数量的问题，打个日志看一下
                log.debug(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】联抓工件的数量"+sortNoList.size()+"_"+joint_grab_no, stationByNo.getStationNoL1(), JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), null));
                //⑤　遍历“联抓工件列表”，对于每一个联抓工件设置入参变量中的“工件序号”属性值为“当前工件序号”，调用“单工件分拣或码盘结果处理”方法。
                data.put("isLayFlatStackingFirstPart",false);
                for (Map<String, Object> map : sortNoList) {
                    Integer sort_number = StringUtils.getIntegerValue(map.get("sort_number"));
                    part_model = StringUtils.getStringValue(map.get("part_model"));
                    data.put("sort_no", sort_number);
                    data.put("id", steel_no + "_" + sort_number);
                    data.put("part_model", part_model);
                    saveSinglePart(data, fileName,place);
                    //会出现缺少保存工件数量的问题，打个日志看一下
                    log.debug(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】联抓工件的型号"+part_model, stationByNo.getStationNoL1(), JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), null));
                }
                data.remove("isLayFlatStackingFirstPart");
            }
            //机器人运动传送带码盘工位（1401）或桁架运动链板线码盘工位（1502），对于采用多工件同时抓取同时码放但只提供一个工件码盘结果的情况，增加其它工件的保存结果功能
            //如果“二级工位实体”的工位类型为“1401”或“1502”，则执行以下逻辑
            //TODO 安德里茨桁架运动传送带码盘
            if(1401==stationByNo.getStationTypeL1() || 1502==stationByNo.getStationTypeL1()){
                //获取“同批所有工件型号”。从redis中获取key为“iicpWeb:{二级码盘工位编号}:jointGrab:1:{入参工位编号}”的数据。如果不存在，则结束处理
                String redisKey = "iicpWeb:" + stationByNo.getParentId() + ":jointGrab:1:" + stationByNo.getStationNo();
                ObjectMapper mapper = new ObjectMapper();
                Object redisObject = redisService.get(redisKey);
                if (redisObject == null){
                    returnMap.put("response_result","0");
                    returnMap.put("response_data","从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】接收成功");
                    log.debug(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】从redis中未获取到请求时存储的工件型号 ", stationByNo.getStationNoL1(), JSON.toJSONString(data, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), null));
                    return returnMap;
                }
                String redisPartModel =(String) redisObject;
                //删除redis中key为“iicpWeb:{二级码盘工位编号}:jointGrab:1:{入参工位编号}”的记录
                redisService.del(redisKey);
                if(StringUtils.isNotEmpty(redisPartModel)){
                    //获取“同批工件型号列表”。将“同批所有工件型号”按照“,”拆分
                    String[] redisPartModelList = redisPartModel.split(",");
                    //声明“是否曾经跳过同工件型号”。默认false
                    boolean isOnceSkip = false;
                    int count = 0;
                    for(int i=0;i<redisPartModelList.length;i++){
                        String nowPartModel = redisPartModelList[i];
                        //如果当前工件型号与“入参工件型号”相同，并且“是否曾经跳过同工件型号”为“false”，则设置“是否曾经跳过同工件型号”为“true”，并跳过当前循环
                        if(nowPartModel.equals(part_model) && !isOnceSkip){
                            isOnceSkip = true;
                            continue;
                        }
                        //生成id。规则为：上面获取的redis的key+“_”+当前索引
//                        String newId = redisKey+"_"+DateUtils.getCurrentHHMMSSSSS();
                        String newId = DateUtils.getCurrentHHMMSSSSS();
                        //预码放id。规则为UUID
                        String pallet_pre_stack_part_id = UUIDGenerator.getUUID();
                        //处理托盘预分配数据
                        //获取“工件信息”。从“托盘预分配实时表”获取工件信息。查询条件：“工件型号”为当前工件型号，“分拣状态”为“1 已分拣”，“分配状态”为“0 未分配”。按照创建时间正序排序。如果查询结果为空，跳过当前工件型号处理
                        List<Map<String, Object>> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.getPalletPreAllocatePartRealtimes(nowPartModel,1,0);
                        if(palletPreAllocatePartRealtimesList.size()==0){
                            log.debug(logService.formatMap("从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】从redis中未获取到请求时存储的工件型号,该工件型号在预分配实时表不存在，不在保存"+nowPartModel+"的结果 ", stationByNo.getStationNoL1(), JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), null));
                            continue;
                        }
                        String palletPreAllocatePartRealtimesId = StringUtils.getStringValue(palletPreAllocatePartRealtimesList.get(0).get("id"));
                        String task_no = StringUtils.getStringValue(palletPreAllocatePartRealtimesList.get(0).get("task_no"));
                        String casing_model = StringUtils.getStringValue(palletPreAllocatePartRealtimesList.get(0).get("casing_model"));
                        Integer sort_number = StringUtils.getIntegerValue(palletPreAllocatePartRealtimesList.get(0).get("sort_number"));
                        TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(task_no,sort_number);
                        //采用sql方式更新“托盘基础信息表”。根据入参的“托盘编号”从“托盘基础信息表”获取数据
                        PalletBasic palletBasic = palletBasicService.findByID(pallet_id);
                        double pre_weight = palletBasic.getPre_weight();
                        pre_weight = pre_weight+taskParts.getPart_weight();
                        int pre_qty = palletBasic.getPre_qty();
                        pre_qty = pre_qty+1;
                        palletBasicService.execteSql("update PALLET_BASIC set pre_weight="+pre_weight+",pre_qty="+pre_qty+" where id='"+pallet_id+"'",null);
                        //d.新增“托盘预码放工件信息表”
                        String sql = "insert into PALLET_PRE_STACK_PART(id,pallet_basic_id,part_position_no,first_grid_row,first_grid_column,part_model,place_angle,version)VALUES('"+pallet_pre_stack_part_id+"','"+pallet_id+"',99,2,2,'"+nowPartModel+"',0,1)";
                        palletPreStackPartService.execteSql(sql,null);
                        //新增“托盘已码放工件信息表”
                        sql="insert INTO PALLET_POST_STACK_PART(id,pallet_basic_id,part_position_no,first_grid_row,first_grid_column,part_model,place_angle,palletized_qty," +
                                "palletized_height,pre_palletized_qty,pre_palletized_height,pre_start_time,pre_end_time,thickness,weight,is_pre_full,is_full,version)VALUES(";
                        sql+="'"+pallet_pre_stack_part_id+"','"+pallet_id+"',"+"99,2,2,'"+nowPartModel+"',0,0,0"+
                                ",1,"+taskParts.getPart_thickness()+",'"+DateUtils.getCurrentYYYYMMDDHHMMSS(date)+"',";
                        sql+="'"+DateUtils.getCurrentYYYYMMDDHHMMSS(date)+"',"+taskParts.getPart_thickness()+","+taskParts.getPart_weight();
                        sql+=",0,0,1)";
                        palletPostStackPartService.execteSql(sql,null);
                        //向“已请求工件信息（托盘位置）未返回码盘结果表”插入数据
                        sql = "insert into GOT_POSITION_NOT_RETURN_RESULT(id,task_no,casing_model,sort_number,part_model,station_no1,station_no2,station_no3,pallet_position_no,pallet_no,part_position_no,request_time,pallet_pre_stack_part_id,version)VALUES(";
                        sql += "'"+newId+"','"+task_no+"','"+casing_model+"',"+sort_number+",'"+nowPartModel+"','"+stationByNo.getStationNoL1()+"','"+stationByNo.getParentId()+"','"+stationByNo.getStationNo()+"','"+pallet+"','"+pallet_id+"','99','"+DateUtils.getCurrentYYYYMMDDHHMMSS(date)+"','"+pallet_pre_stack_part_id+"'";
                        sql+=",1)";
                        gotPositionNotReturnResultService.execteSql(sql,null);
                        //更新“托盘预分配实时表”中数据
                        sql = "update PALLET_PRE_ALLOCATE_PART_REALTIMES set stack_station='"+stationByNo.getStationNo()+"',pallet_position_no='"+pallet+"',insert_time='"+DateUtils.getCurrentYYYYMMDDHHMMSS(date)+"',allocated=1,pallet_no='"+pallet_id+"',pallet_pre_stack_part_id='"+pallet_pre_stack_part_id+"',request_id='"+newId+"' where id ='"+palletPreAllocatePartRealtimesId+"'";
                        palletPreAllocatePartRealtimesService.execteSql(sql,null);

                        data.put("id", newId);
                        data.put("part_model", nowPartModel);
                        data.put("pallet_area_no",pallet_pre_stack_part_id);
                        data.put("isNotPreStackingHeight",true);
                        if (count==redisPartModelList.length-2){
                            data.put("isLastOnePart",true);
                        }
                        count++;
                        saveSinglePart(data, fileName,place);
                    }
                }
            }


        }
        returnMap.put("response_result","0");
        returnMap.put("response_data","从视觉子系统接收【分拣系统保存工件分拣或码盘结果的数据接口】接收成功");
        return returnMap;
    }

    private void extracted(String[] redisPartModelList,Station stationByNo) {
        String partModels = "";
//        boolean flag = false;
        Map<String, Integer> map = new HashMap<>();
        //托盘预分配实时表没有数据，新增模拟数据2026年1月20日14:06:34  安德里茨计数使用
        for(int i = 0; i< redisPartModelList.length; i++){
            String nowPartModel = redisPartModelList[i];
//            if(nowPartModel.equals(part_model) && !flag){
//                flag = true;
//                continue;
//            }
            List<Map<String, Object>> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.getPalletPreAllocatePartRealtimes(nowPartModel,1,0);
            if (palletPreAllocatePartRealtimesList.size()==0||(map.containsKey(nowPartModel)&&map.get(nowPartModel)==0)){
                returnPalletService.processSimulationTaskPartInfo(stationByNo.getId(), nowPartModel);
                map.put(nowPartModel,0);
            }
            if (palletPreAllocatePartRealtimesList.size()>0&&!map.containsKey(nowPartModel)){
                map.put(nowPartModel,1);
            }else{
                if (palletPreAllocatePartRealtimesList.size()<=map.get(nowPartModel)&&map.get(nowPartModel)>0){
                    returnPalletService.processSimulationTaskPartInfo(stationByNo.getId(), nowPartModel);
                    map.put(nowPartModel,map.get(nowPartModel)+1);
                }
            }
        }
    }


}
