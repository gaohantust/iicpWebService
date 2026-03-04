package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.apache.poi.ss.formula.functions.Fixed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class PalletizerStrategySub {
    protected final static Logger log = LoggerFactory.getLogger(PalletizerStrategySub.class);

    private LogService logService = new LogService();

    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private StationService stationService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private IicpLock iicpLock;

    /*
     * 判断是否请求同一工件位置
     * @param requestId 请求id
     * */
    public PalletPostStackPart estimateExistingPosition(String requestId, String log_station) {
        if (StringUtils.isEmpty(requestId)) {
            return null;
        }
        try {
            PalletPostStackPart palletPostStackPart = redisService.getPalletPostDataFromRedis(requestId);
            // String key = Global.redis_partRequestId + requestId;
            // // Object o = redisService.get(key);
            //
            // Set<String> byPrefix = redisService.getByPrefix(key);
            // if (byPrefix == null || byPrefix.size()<=0) {
            //     return null;
            // }
            // Iterator<String> iterator = byPrefix.iterator();
            // while (iterator.hasNext()) {
            //     String next = iterator.next();
            //     PalletPostStackPart palletPostStackPart = JSON.parseObject(iterator.next(), PalletPostStackPart.class);
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】--读取redis缓存数据", log_station, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
            //     return palletPostStackPart;
            // }
            // if (redisService.hasKey(key)) {
            //     PalletPostStackPart palletPostStackPart = JSON.parseObject(redisService.get(key).toString(), PalletPostStackPart.class);
            //     log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】--读取redis缓存数据", log_station, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
            //     return palletPostStackPart;
            // }
            return palletPostStackPart;
        } catch (Exception e) {
            Map<String, Object> keyMap = new HashMap<>();
            keyMap.put("error", StringUtils.getExceptionInfo(e));
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘已有位置--读取redis缓存数据异常", log_station, null, keyMap));
            return null;
        }
    }

    /*
     * 根据放置工件方式寻找位置方法
     * @param  standardPart   标准工件实体、
     *         palletBasic 托盘基础信息、
     *         stationNo3 三级工位编号（托盘所在工位）、
     *         casingPart 钢板工件实体、
     *         palletOccupy 托盘网格占用情况
     *         partOccupy 工件网格占用情况
     *         palletTopRow 上方在父托盘网格行号、
     *         palletBottomRow 托盘下方在父托盘网格行号、
     *         palletLeftCol 托盘左方在父托盘网格列号 、
     *         palletRightCol托盘右方在父托盘网格列号
     *
     * @return 整形数组。依次存储
     *           工件基于托盘可码放区域第一个网格的行号 firstGridRowBased0nPallet.
     *           列号 firstGridColumnBasedOnPallet,
     *           端拾器放置高度suackedParullight、
     *          工件水平方向跨区域数 area_rows、
     *          工件垂直方向跨区域数 area_cols、
     *          是否分拣 is_sort
     * */
    public PartInPallet returnPalletNewPosition(StandardParts standardPart, PalletBasic palletBasic, String stationNo3,
                                            CasingPart casingPart, JSONObject palletOccupy, JSONObject partOccupy,
                                            int palletTopRow, int palletBottomRow, int palletLeftCol, int palletRightCol,
                                            String predistributionOrVirtualPalletPartId, Map<String, Object> rowAndColMap) {

        Station stationByNo = stationService.getStationByNo(stationNo3);
        String logStationNo = stationByNo.getStationNoL1();
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】根据放置工件方式寻找位置开始", logStationNo, null, null));

        //①　获取放置工件方式。调用托盘基础信息实体中“获取放置工件方式”方法，获取放置工件方式，执行以下逻辑。
        int putWay = palletBasic.getPut_part_type();

        //1)如果放置工件方式为2，获取当前托盘上所有工件的已码放高度。
        // 根据入参托盘基础信息实体ID从“托盘已码放工件信息表”中所有的工件的已码放高度列表。
        // 遍历列表，将工件位置号作为key，已码放高度作为value，存入partMap中。
        Map<Integer, Double> partHightMap = new HashMap<>();
        if (putWay == 2) {
            List<PalletPostStackPart> postStackPartList = palletPostStackPartService.findListByField("pallet_basic_id", palletBasic.getId());
            for (PalletPostStackPart palletPostStackPart : postStackPartList) {
                partHightMap.put(palletPostStackPart.getPart_position_no(), palletPostStackPart.getPalletized_height());
            }
        }

        PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());

        //工件安全距离网格等级
        int partInterval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));
        int useSafeDistanceGrids = palletBasic.getPart_interval() / partInterval;

        double partThickness = standardPart.getPart_thickness();//工件厚度


        //查找托盘位置。
        //如果放置工件方式是1，调用“不考虑端拾器及其安全距离放置工件方法”。端拾器放置高度为入参托盘基础信息实体中的端拾器固定释放高度。
        double suckerFixedHeight = palletBasic.getSucker_fixed_height();     //当前托盘端拾器固定释放高度
        PartInPallet partInPallet = new PartInPallet();
        int[][] palletMatrix = new int[0][];        //托盘网格占用情况的二维字节数组
        int[][] partMatrix = new int[0][];           //工件放置角度为0°时的工件网格占用情况的二维字节数组
        int firstGridRow = 0;           //工件第一个网格行号 从1开始
        int firstGridColumn = 0;       //工件第一个网格行号 从1开始
        int areaRows = 0;                //工件水平方向跨区域数,
        int areaCols = 0;                 //工件垂直方向跨区域数

        //调用返回工件的网格占用情况和返回托盘的网格占用情况
        JSONObject responsePartObject = partOccupy;
        JSONObject responsePalletObject = palletOccupy;

        palletMatrix = JSON.parseObject(JSON.toJSONString(responsePalletObject.getJSONArray("gridData")), int[][].class);
        partMatrix = JSON.parseObject(JSON.toJSONString(responsePartObject.getJSONArray("gridData")), int[][].class);
        JSONObject placeParams = responsePartObject.getJSONObject("placeParams");
        firstGridRow = StringUtils.getIntegerValue(placeParams.get("firstGridRow"));
        firstGridColumn = StringUtils.getIntegerValue(placeParams.get("firstGridColumn"));
        areaRows = StringUtils.getIntegerValue(placeParams.get("areaRows")); //工件纵向跨区域数 不包含安全距离和端拾器网格
        areaCols = StringUtils.getIntegerValue(placeParams.get("areaCols")); //工件横向跨区域数 不包含安全距离和端拾器网格
        PalletPosition palletPosition = palletPositionService.findByID(palletBasic.getPallet_position_id());
        //如果“查找码放位置方式”为“1：按区域居中码放”则调用“按区域居中码放方法”，否则调用“随形码放方法”。
        if(palletPosition.getFind_position_type() == 1){ //按区域居中码放
            //托盘长度
            double palletLength = palletType.getLength();
            //托盘宽度
            double palletWidth = palletType.getWidth();
            //区域列数
            Integer palletAreaColumns = palletPosition.getArea_columns();
            //区域行数
            Integer palletAreaRows = palletPosition.getArea_rows();
            double suckerMaxHeight = 0;
            if (putWay == 2){
                suckerMaxHeight = palletBasic.getSucker_max_height() == 0 ? 9999 : palletBasic.getSucker_max_height();
            }
            double palletBorderHeight = palletType.getHeight();
            partInPallet = palletizerStrategy4.areaPattern(palletMatrix, partMatrix,putWay,
                    firstGridRow, firstGridColumn,areaRows,areaCols,useSafeDistanceGrids,partHightMap,
                    suckerFixedHeight,suckerMaxHeight,palletBorderHeight,standardPart,
                    palletTopRow, palletBottomRow, palletLeftCol, palletRightCol, rowAndColMap,
                    palletLength,palletWidth,palletAreaRows,palletAreaColumns,palletBasic);
        }else{ //随形码放
            if (putWay == 1) {
                partInPallet = palletizerStrategy4.alongShapePattern1(palletMatrix, partMatrix, firstGridRow, firstGridColumn,
                        areaRows, areaCols, useSafeDistanceGrids, suckerFixedHeight, palletTopRow, palletBottomRow, palletLeftCol, palletRightCol, rowAndColMap);
            } else if (putWay == 2) {
                //如果放置工件方式是2，调用“考虑端拾器及其安全距离与周边工件放置高度放置工件方法”，
                //其中入参“当前托盘端拾器动态最大释放高度”为入参托盘基础信息实体中“当前托盘端拾器动态最大释放高度”，
                // 如果“当前托盘端拾器动态最大释放高度”为0，那么给方法入参“当前托盘端拾器动态最大释放高度”传入9999
                double suckerMaxHeight = palletBasic.getSucker_max_height() == 0 ? 9999 : palletBasic.getSucker_max_height();
                partInPallet = palletizerStrategy4.alongShapePattern2(palletMatrix, partMatrix, firstGridRow, firstGridColumn,
                        areaRows, areaCols, useSafeDistanceGrids, partHightMap, suckerMaxHeight, partThickness, palletType.getHeight(), palletTopRow, palletBottomRow, palletLeftCol, palletRightCol, rowAndColMap);

            } else if (putWay == 3) {
                //如果放置工件方式是3，调用“考虑端拾器及其安全距离与其他摞或托盘边缘碰撞放置工件方法”。
                partInPallet = palletizerStrategy4.alongShapePattern3(palletMatrix, partMatrix, firstGridRow, firstGridColumn,
                        areaRows, areaCols, useSafeDistanceGrids, partThickness, palletType.getHeight(), palletTopRow, palletBottomRow, palletLeftCol, palletRightCol, rowAndColMap);
            }
        }
        return partInPallet;
    }

    /*
     * 更新预码放信息相关表
     * @param   standardPart   标准工件实体、
     *          palletBasic 托盘基础信息、
     *          stationNo3 三级工位编号（托盘所在工位）、
     *          casingPart 钢板工件实体、
     *          predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘工件表ID、
     *          data ( 工件第一个网格行号,工件第一个网格列号,端拾器放置高度,工件水平方向跨区域数,工件垂直方向跨区域数）如果不是寻找新位置调用为空、
     *          data (工件第一个网格行号,工件第一个网格列号,端拾器放置高度，工件水平方向跨区域数，工件垂直方向跨区域数，是否分拣，放置工件角度，放置工件端拾器旋转角度，端拾器2放置工件端拾器旋转角度）如果不是寻找新位置调用为空、
     *          coordData （
     *                  0：工件左上角X坐标（基于原点），
     *                  1：工件左上角Y坐标（基于原点），
     *                  2：工件放置点X坐标（基于左上角），
     *                  3：工件放置点Y坐标（基于左上角），
     *                  4：基于工件左上角的x坐标、
     *                  5：基于工件左上角的y坐标，
     *                  6：工件放置点X坐标（基于原点），
     *                  7：工件放置点Y坐标（基于原点），
     *                  8：端拾器2基于工件左上角的放置点坐标X，
     *                  9：端拾器2基于工件左上角的放置点坐标Y，
     *                  10：端拾器2基于工件左上角的x坐标、
     *                  11：端拾器2基于工件左上角的y坐标，
     *                  12：端拾器2工件放置点X坐标（基于原点），
     *                  13：端拾器2工件放置点Y坐标（基于原点））如果不是寻找新位置调用为空如果工件为单抓端拾器2的属性都为空、
     *          part_position_no 工件位置号
     *
     * */

    public PalletPostStackPart updatePreStackInfo(StandardParts standardPart, PalletBasic palletBasicParam, String stationNo3,
                                                  CasingPart casingPart, String predistributionOrVirtualBasicsId, Object[] data,
                                                  Object[] coordData, int part_position_no, String request_id,
                                                  String subPalletPositionNo) {
        return updatePreStackInfo(standardPart, palletBasicParam, stationNo3, casingPart, predistributionOrVirtualBasicsId,
                data, coordData, part_position_no, request_id, subPalletPositionNo, null,null);
    }

    /**
     * 更新预码放信息
     * @param standardPart
     * @param palletBasicParam
     * @param stationNo3
     * @param casingPart
     * @param predistributionOrVirtualBasicsId
     * @param data
     * @param coordData
     * @param part_position_no
     * @param request_id
     * @param subPalletPositionNo
     * @param tierNo
     * @param areaNo 按区域码放，存储“r1,c1-r2,c2”的左上右下网格位置
     * @return
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public PalletPostStackPart updatePreStackInfo(StandardParts standardPart, PalletBasic palletBasicParam, String stationNo3,
                                                  CasingPart casingPart, String predistributionOrVirtualBasicsId, Object[] data,
                                                  Object[] coordData, int part_position_no, String request_id,
                                                  String subPalletPositionNo, String tierNo,String areaNo) {
        String part_interval = palletPreStackPartService.getParam("part_interval");//实物托盘工件间安全距离
        PalletPostStackPart palletPostStackPart = null;

        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("standardPart", standardPart);
        linkedHashMap.put("PalletBasic", palletBasicParam);
        linkedHashMap.put("stationNo3", stationNo3);
        linkedHashMap.put("casingPart", casingPart);
        linkedHashMap.put("predistributionOrVirtualBasicsId", predistributionOrVirtualBasicsId);
        linkedHashMap.put("data", data);
        linkedHashMap.put("coordData", coordData);
        linkedHashMap.put("part_position_no", part_position_no);
        linkedHashMap.put("request_id", request_id);
        String part_model = "";
        double part_thickness = 0.0;
        double part_weight = 0.0;
        String part_flow = "";

        int grabType = 0;
        if (standardPart != null) {
            part_model = standardPart.getPart_model();
            part_thickness = standardPart.getPart_thickness();
            part_weight = standardPart.getPart_weight();
//            part_flow = standardPart.getPart_flow();
            grabType = standardPart.getGrab_type();
        }
        if (casingPart != null) {
            part_model = casingPart.getPart_model();
            part_thickness = casingPart.getPart_thickness();
            part_weight = casingPart.getPart_weight();
            part_flow = casingPart.getPart_flow();
            grabType = casingPart.getGrab_type();
        }


        //获取是否虚拟钢板。根据工位编号调用“调取缓存数据通用方法”中cloudStations方法查询是否虚拟钢板
        Station station = stationService.getStationByNo(stationNo3);
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息开始", station.getStationNoL1(), JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        int sortingStrategy = station.getSortingStrategy();
        try {
            boolean is_virtualSteel = station.getIsVirtualSteel();
            String stationNo1 = station.getStationNoL1();
            Station station1 = stationService.getStationByNo(stationNo1);
            int stationType = station1.getStationType();
            //定义变量混码层号 int layerNo = 1（如果是平铺混码“混码层号”可能大于1；如果是正常码盘（新位置）“混码层号”肯定为1）。
            // 如果入参“按层混码的层号”不为空，将“按层混码的层号”转换成int类型后赋值给变量“混码层号”。
            int layNo = 1;
            if (StringUtils.isNotEmpty(tierNo)) {
                layNo = StringUtils.getIntegerValue(tierNo);
            }

            //获取托盘长宽。根据入参托盘基础信息实体中的托盘类型ID查询“托盘类型配置表”中托盘长度、托盘宽度、最大码放高度、是否虚拟托盘。
            String pallet_type_id = palletBasicParam.getPallet_type_id();
            String pallet_position_id = palletBasicParam.getPallet_position_id();//托盘位置编号
            String pallet_no = palletBasicParam.getPallet_no();//托盘编号
            String ccs_pallet_no = palletBasicParam.getCcs_pallet_no();
            PalletType palletType = palletTypeService.findByID(pallet_type_id);
            Double length = palletType.getLength();
            Double width = palletType.getWidth();
            Double max_height = palletType.getMax_height();
            Integer max_qty = palletType.getMax_qty();
            Integer is_virtual = palletType.getIs_virtual();
            Double empty_grid_rate = palletType.getEmpty_grid_rate();//满盘空网格最大占比
            int putPartType = palletBasicParam.getPut_part_type();
            int palletStrategy = palletBasicParam.getPallet_strategy();
            //获取分拣顺序号。
            int max_sort_number = 0;
            String palletPreAllocatePartRealtimesId = "";
            String virtual_task_no = "";
            List<Map<String, Object>> sortNoInfo;
            List<Map<String, Object>> listBySql = new ArrayList<>();
            String taskNo = "";
            Integer sortNo = null;
            if (StringUtils.isNotEmpty(predistributionOrVirtualBasicsId)) {
                if (is_virtualSteel) {   //如果是否虚拟钢板为是。
                    //获取实际任务编号。根据入参虚拟托盘基础信息表ID从“虚拟托盘基础信息表”中获取任务编号。
                    VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findByID(predistributionOrVirtualBasicsId);
                    VirtualPallets virtualPallets = virtualPalletsService.findByID(virtualPalletParts.getVirtual_pallet_id());
                    String task_no = virtualPallets.getTask_no();
                    int sort_number = virtualPalletParts.getSort_number();//原钢板上工件序号
                    part_flow = virtualPalletParts.getPart_flow();//20240218修改
                    //根据任务编号查询“托盘预分配工件实时表”，获取最大的分拣顺序号和预分配工件实时表ID。
                    // PalletPreAllocatePartRealtimes partRealtimesServiceByParams = palletPreAllocatePartRealtimesService.findByParams(task_no, sort_number + "", null);
                   listBySql = palletPreAllocatePartRealtimesService.findListBySql("select * from pallet_pre_allocate_part_realtimes where task_no = '" + task_no + "' and sort_number =" + sort_number + " ", null);
                    sortNoInfo = palletPreAllocatePartRealtimesService.findMaxSortNo(task_no);
                    if (!sortNoInfo.isEmpty()) {
                        max_sort_number = StringUtils.getIntegerValue(sortNoInfo.get(0).get("max_sort_number"));
                        if (!listBySql.isEmpty()) {
                            palletPreAllocatePartRealtimesId = StringUtils.getStringValue(listBySql.get(0).get("id"));
                            taskNo = StringUtils.getStringValue(listBySql.get(0).get("task_no"));
                            sortNo = StringUtils.getIntegerValue(listBySql.get(0).get("sort_number"));
                        }
                    }

                } else {     //②　如果是否虚拟钢板为否。
                    //根据预分配工件实时表ID查询“托盘预分配工件实时表”，获取最大的分拣顺序号。
                    // PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualBasicsId);
                   listBySql = palletPreAllocatePartRealtimesService.findListBySql("select * from pallet_pre_allocate_part_realtimes where id = '"+predistributionOrVirtualBasicsId+"'", null);
                    if (listBySql.isEmpty()) {
                        linkedHashMap.put("PREDISTRIBUTIONORVIRTUALBASICSID", predistributionOrVirtualBasicsId);
                        log.error(logService.formatMap("向视觉子系统发送【工件信息】更新预码放信息查询托盘预分配实时表数据不存在", station.getStationNoL1(), JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), linkedHashMap));
                        return null;
                    }
                    taskNo = StringUtils.getStringValue(listBySql.get(0).get("task_no"));
                    sortNo = StringUtils.getIntegerValue(listBySql.get(0).get("sort_number"));
                    String partFlow = StringUtils.getStringValue(listBySql.get(0).get("part_flow"));
                    String sort_station = StringUtils.getStringValue(listBySql.get(0).get("sort_station"));
                    sortNoInfo = palletPreAllocatePartRealtimesService.findMaxSortNo(taskNo, sort_station);
                    if (!sortNoInfo.isEmpty()) {
                        max_sort_number = StringUtils.getIntegerValue(sortNoInfo.get(0).get("max_sort_number"));
                    }
                    palletPreAllocatePartRealtimesId = predistributionOrVirtualBasicsId;
                    virtual_task_no = taskNo;
                    part_flow = partFlow;
                }
            }
            double emptyGridRate = 0.0;
            //(4)获取入参托盘基础信息实体中“是否混码”字段。
            int isMixed = palletBasicParam.getIs_mixed();
            //(5)获取当前“父托盘上预码放工件高度和”。
            // 如果入参托盘基础信息实体中是否混码为是，
            // 根据入参托盘基础信息实体ID从“托盘已码放工件信息表”中获取“区域编号”为空的预码放工件高度和。
            double mixed_palletized_height = 0.0;
            int mixed_palletized_qty = 0;
            if (isMixed == 1 && palletStrategy != 13 && palletStrategy != 14) {
                List<PalletPostStackPart> palletPostStackPartList = palletPostStackPartService.findByPalletBasicId(palletBasicParam.getId());
                for (PalletPostStackPart item : palletPostStackPartList) {
                    String area_no = item.getArea_no();
                    if (StringUtils.isEmpty(area_no)) {
                        mixed_palletized_height = item.getPre_palletized_height() + mixed_palletized_height;
                        mixed_palletized_qty = item.getPre_palletized_qty() + mixed_palletized_qty;
                    }
                }
            }
            //(6)获取“子托盘上最大预码放工件高度和”。
            // 如果入参托盘基础信息实体中是否混码为是且入参子托盘编号为空，
            // 表示当前工件放置在父托盘上，
            // 根据入参托盘基础信息实体ID从“托盘已码放工件信息表”中获取“区域编号”不为空的预码放工件高度和，
            // 根据区域编号分组，获取最大的已码放工件高度和。
            double mixed_sub_max_palletized_height = 0.0;
            int mixed_sub_max_palletized_qty = 0;
            if (isMixed == 1 && StringUtils.isEmpty(subPalletPositionNo) && palletStrategy != 13 && palletStrategy != 14) {
                List<PalletPosition> palletPositions = palletPositionService.findListByField("parent_position_id", palletBasicParam.getPallet_position_id());
                // b.如果子托盘编号列表不为空。
                if (palletPositions != null && palletPositions.size() > 0) {
                    // 遍历子托盘列表。通过“托盘已码放工件信息”表查询“预码放工件高度”字段的和，查询条件：
                    // ①　托盘基础信息表id等于入参“托盘编号”（palletNo）。
                    // ②　区域编号等于入参“子托盘编号”（subPalletNo）。
                    // 获取预码放高度字段和的最大值。
                    for (PalletPosition palletPosition : palletPositions) {
                        String subId = palletPosition.getId();
                        double subPalletHeight = palletPostStackPartService.getSumHeightByPalletNoAndSubPalletNo(subPalletPositionNo, subId);
                        if (subPalletHeight > mixed_sub_max_palletized_height) {
                            mixed_sub_max_palletized_height = subPalletHeight;
                        }
                        int subPalletQty = palletPostStackPartService.getPalletPalletizedQty(subPalletPositionNo, subId);
                        mixed_sub_max_palletized_qty+= subPalletQty;
                    }
                }
            }

            //7)//更新预码放信息。如果入参工件位置号为0，需要新增一条预码放工件信息。
            String palletPostStackPartId = "";
            if (part_position_no == 0) {
                PalletPreStackPart palletPreStackPart = new PalletPreStackPart();

                //获取当前托盘最大工件位置号。根据托盘编号查询“托盘预码放工件信息表”数据，获取最大工件位置号。
                List<Map<String, Object>> partPositionNoInfo = palletPreStackPartService.findMaxPartPositionNo(palletBasicParam.getId(), tierNo);
                int max_part_position_no = StringUtils.getIntegerValue(partPositionNoInfo.get(0).get("max_part_position_no"));

                //保存“托盘预码放工件信息表”。其中工件是否横向超出为否，工件是否纵向超出为否，工件位置号为上一步获取的工件位置号加1，工件放置高度为0。
                double putHeight = StringUtils.getDoubleValue(data[2]);
                if (palletStrategy == 13 || palletStrategy == 14) {
                    if (putPartType == 1) {
                        putHeight = palletBasicParam.getSucker_fixed_height();
                    } else if (putPartType == 2) {
                        putHeight = Math.max(StringUtils.getDoubleValue(data[2]), part_thickness * layNo);
                    } else if (putPartType == 3) {
                        putHeight += part_thickness * (layNo - 1);
                    }
                }
                if(sortingStrategy == 12){
                    //多工件多次抓取多次码放设置放置高度为0，后续其他方法设置放置高度
                    putHeight = 0;
                }

                palletPostStackPartId = UUIDGenerator.getUUID();
                palletPreStackPart.setId(palletPostStackPartId);
                palletPreStackPart.setPart_model(part_model);
                palletPreStackPart.setPallet_basic_id(palletBasicParam.getId());
                palletPreStackPart.setPart_position_no(max_part_position_no + 1);
                palletPreStackPart.setFirst_grid_row(StringUtils.getIntegerValue(data[0]));
                palletPreStackPart.setFirst_grid_column(StringUtils.getIntegerValue(data[1]));
                palletPreStackPart.setPallet_length(length);
                palletPreStackPart.setPallet_width(width);
                palletPreStackPart.setArea_rows(StringUtils.getIntegerValue(data[3]));
                palletPreStackPart.setArea_cols(StringUtils.getIntegerValue(data[4]));
                palletPreStackPart.setIs_over_row(0);
                palletPreStackPart.setIs_over_col(0);
                Double first_grid_x = (Double.parseDouble(data[1].toString()) - 1) * Double.parseDouble(part_interval);
                Double first_grid_y = (Double.parseDouble(data[0].toString()) - 1) * Double.parseDouble(part_interval);
                palletPreStackPart.setFirst_grid_x(first_grid_x);
                palletPreStackPart.setFirst_grid_y(first_grid_y);
                palletPreStackPart.setLeft_top_x(StringUtils.getDoubleValue(coordData[0]));
                palletPreStackPart.setLeft_top_y(StringUtils.getDoubleValue(coordData[1]));
                palletPreStackPart.setPut_x(StringUtils.getDoubleValue(coordData[6]));
                palletPreStackPart.setPut_y(StringUtils.getDoubleValue(coordData[7]));
                palletPreStackPart.setPut_x2(StringUtils.getDoubleValue(coordData[10]));
                palletPreStackPart.setPut_y2(StringUtils.getDoubleValue(coordData[11]));
                palletPreStackPart.setPut_height(putHeight);
                palletPreStackPart.setPlace_angle((Double) data[6]);
                palletPreStackPart.setPut_rotation_angle((Double) data[7]);
                palletPreStackPart.setPut_rotation_angle2((Double) data[8]);
                if(StringUtils.isEmpty(areaNo)){
                    if (StringUtils.isNotEmpty(tierNo)) {
                        palletPreStackPart.setArea_no(tierNo);
                    }else{
                        palletPreStackPart.setArea_no(subPalletPositionNo);
                    }
                }else{//只有查找码放位置方式为“按区域居中码放”才不为空
                    palletPreStackPart.setArea_no(areaNo);
                }

                log.debug("【调试支持】向视觉子系统发送【工件信息】更新预码放信息" +
                                " 更新“托盘预码放工件信息表(pallet_pre_stack_part)”数据表数据",
                        station.getStationNoL1(), JSON.toJSONString(palletPreStackPart), linkedHashMap);


                //如果入参工件位置号为0，需要新增一条已码放工件信息。
                //获取当前托盘最大工件位置号。使用预码放工件信息的工件位置号。
                //获取放置角度，使用预码放工件信息的放置角度。
                //保存“托盘已码放工件信息表”。其中已码放工件数量、已码放工件高度为0，预码放工件数量为1，
                // 预码放工件高度为当前工件厚度，是否已码满为否，是否预码满为否，状态为未码放，工件位置号为上一步获取的工件位置号。
                palletPostStackPart = new PalletPostStackPart();
                //获取当前托盘最大工件位置号。使用预码放工件信息的工件位置号。
                palletPostStackPart.setId(palletPreStackPart.getId());
                palletPostStackPart.setPallet_basic_id(palletBasicParam.getId());
                palletPostStackPart.setPart_model(part_model);
                palletPostStackPart.setPart_position_no(max_part_position_no + 1);
                palletPostStackPart.setFirst_grid_row(StringUtils.getIntegerValue(data[0]));
                palletPostStackPart.setFirst_grid_column(StringUtils.getIntegerValue(data[1]));
                palletPostStackPart.setPalletized_qty(0);
                palletPostStackPart.setPalletized_height(part_thickness * (layNo - 1));
                if(sortingStrategy == 12){
                    //多工件多次抓取多次码放设置放置高度为0，后续其他方法设置放置高度
                    palletPostStackPart.setPre_palletized_qty(0);
                }else{
                    palletPostStackPart.setPre_palletized_qty(1);
                }

                palletPostStackPart.setStatus(0);
                if(StringUtils.isEmpty(areaNo)){
                    if (StringUtils.isNotEmpty(tierNo)) {
                        palletPostStackPart.setArea_no(tierNo);
                    }else{
                        palletPostStackPart.setArea_no(subPalletPositionNo);
                    }
                }else {
                    palletPostStackPart.setArea_no(areaNo);
                }
                if (palletStrategy == 13 || palletStrategy == 14) {
                    palletPostStackPart.setIs_pre_full(1);
                } else if (1 == isMixed) {//混码
                    //如果入参托盘基础信息实体中“是否混码”为是，
                    //如果（当前子托盘区域内所有工件的预码放高度和+2*当前工件厚度+“父托盘上预码放工件高度和”）≥最大码放高度。
                    //
                    // 如果入参子托盘编号不是空且“父托盘上预码放工件高度和”为0，
                    //那么需要将“托盘已码放工件信息表”中当前子托盘对应的所有“是否预码满”都设置为是。
                    //否则更新当前托盘对应所有“托盘已码放工件信息表”中“是否预码满”为是。
                    //
                    // 如果没有子托盘，则需要将“托盘已码放工件信息表”中当前托盘对应的所有“是否预码满”都设置为是。
                    //需要将“托盘已码放工件信息表”中当前子托盘对应的所有“是否预码满”都设置为是
                    double currentPalletPrePartHeight = palletPostStackPartService.getSumPreHeightByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo);
                    int currentPalletPrePartQty = palletPostStackPartService.getPalletPalletizedQty(palletBasicParam.getPallet_no(), subPalletPositionNo);
                    if (StringUtils.isEmpty(subPalletPositionNo)) {
                        if (max_height>0 && (mixed_sub_max_palletized_height + currentPalletPrePartHeight + part_thickness * 2) >= max_height) {
                            palletPostStackPartService.updatePreIsFullByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo, 1);
                            palletPostStackPart.setIs_pre_full(1);
                        }
                        if (max_qty>0&&(mixed_sub_max_palletized_qty+currentPalletPrePartQty+2)>max_qty){
                            palletPostStackPartService.updatePreIsFullByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo, 1);
                            palletPostStackPart.setIs_pre_full(1);
                        }
                    } else {
                        if (max_height>0 && (mixed_palletized_height + currentPalletPrePartHeight + part_thickness * 2) >= max_height) {
                            palletPostStackPartService.updatePreIsFullByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo, 1);
                            palletPostStackPart.setIs_pre_full(1);
                        }
                        if (max_qty>0&&(mixed_palletized_qty+currentPalletPrePartQty+2)>max_qty){
                            palletPostStackPartService.updatePreIsFullByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo, 1);
                            palletPostStackPart.setIs_pre_full(1);
                        }
                    }
                } else {
                    if (max_height>0 && (part_thickness * 2) > max_height) {
                        palletPostStackPart.setIs_pre_full(1);
                    } else {
                        palletPostStackPart.setIs_pre_full(0);
                    }
                    if (max_qty>0 && 2 > max_qty){
                        palletPostStackPart.setIs_pre_full(1);
                    }else{
                        palletPostStackPart.setIs_pre_full(0);
                    }
                }
                palletPostStackPart.setIs_full(0);
                Date date = new Date();
                palletPostStackPart.setPre_start_time(date);
                palletPostStackPart.setPre_end_time(date);
                palletPostStackPart.setThickness(part_thickness);
                palletPostStackPart.setWeight(part_weight);
                if(sortingStrategy == 12){
                    //多工件多次抓取多次码放设置放置高度为0，后续其他方法设置放置高度
                    palletPostStackPart.setPre_palletized_height(0d);
                }else{
                    palletPostStackPart.setPre_palletized_height(part_thickness * layNo);
                }
                palletPostStackPart.setIs_first_use(palletBasicParam.getIs_first_use());
                // 调用“在托盘中分配工件占用网格”方法，入参从托盘已码放工件信息实体中获取。
                palletPostStackPart.setPlace_angle(Double.parseDouble(data[6].toString()));
                palletPostStackPart.setSuckerPlacementHeight(Double.valueOf(data[2].toString()));
                JSONObject jsonObject = standardPartsService.assignPartGridDataInPallet(
                        pallet_no, max_part_position_no + 1,
                        palletPostStackPart.getFirst_grid_row(),
                        palletPostStackPart.getFirst_grid_column(),
                        part_model,
                        palletPostStackPart.getPlace_angle(),
                        station.getStationNoL1());
                if (jsonObject.getInteger("code") == 0) {
                    emptyGridRate = jsonObject.getDoubleValue("emptyGridRate");
                } else {
                    palletPreStackPartService.batchUpdate("delete from pallet_pre_stack_part where id = '"+palletPostStackPartId+"'",null);
                    palletPostStackPart = new PalletPostStackPart();
                    palletPostStackPart.setPart_position_no(0);
                    return palletPostStackPart;
                }

                //如果工位类型为1201（桁架分拣到静止链板线），更新是否预码满为1是。
                if (Global.stationType_1201 == stationType) {
                    palletPostStackPart.setIs_pre_full(1);
                }
                palletPreStackPartService.save(palletPreStackPart);
                palletPostStackPartService.save(palletPostStackPart);

                log.debug("【调试支持】向视觉子系统发送【工件信息】更新预码放信息",
                        station.getStationNoL1(), JSON.toJSONString(palletPostStackPart), linkedHashMap);

                if(sortingStrategy == 12){
                    palletBasicParam.setEmpty_grid_rate(emptyGridRate);
                    return palletPostStackPart;
                }
            } else {
                //④　如果入参工件位置号不为0，需要更新已码放工件信息。
                //其中预码放工件数量加1，预码放工件高度加当前工件厚度。
                //如果（已加当前工件厚度的预码放工件高度+当前工件厚度）>最大码放高度，那么更新是否预码满为是。
                palletPostStackPart = palletPostStackPartService.findByPartPositionNo(part_position_no, palletBasicParam.getId());
                palletPostStackPartId = palletPostStackPart.getId();

                if (1 == isMixed) {//非混码
                    //如果入参托盘基础信息实体中“是否混码”为是，如果（当前子托盘区域内所有工件的已码放高度和+2*当前工件厚度+“父托盘上预码放工件高度和”）≥最大码放高度。
                    //A .如果入参子托盘编号不是空，那么需要将“托盘已码放工件信息表”中当前子托盘对应的所有“是否预码满”都设置为是。否则更新当前托盘对应所有“托盘已码放工件信息表”中“是否预码满”为是。
                    //如果没有子托盘，则需要将“托盘已码放工件信息表”中当前托盘对应的所有“是否预码满”都设置为是。
                    double currentPalletPrePartHeight = palletPostStackPartService.getSumPreHeightByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo);
                    Integer currentPalletPalletizedQty = palletPostStackPartService.getPalletPalletizedQty(palletBasicParam.getPallet_no(), subPalletPositionNo);
                    if (StringUtils.isEmpty(subPalletPositionNo)) {
                        if (max_height>0 && (mixed_sub_max_palletized_height + currentPalletPrePartHeight + part_thickness * 2) >= max_height) {
                            palletPostStackPartService.updatePreIsFullByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo, 1);
                            palletPostStackPart.setIs_pre_full(1);
                        }
                        if (max_qty>0 && (mixed_sub_max_palletized_qty+currentPalletPalletizedQty+2)>max_qty){
                            palletPostStackPartService.updatePreIsFullByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo, 1);
                            palletPostStackPart.setIs_pre_full(1);
                        }
                    } else {
                        if (max_height>0 && (mixed_palletized_height + currentPalletPrePartHeight + part_thickness * 2) >= max_height) {
                            palletPostStackPartService.updatePreIsFullByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo, 1);
                            palletPostStackPart.setIs_pre_full(1);
                        }
                        if (max_qty>0 && (mixed_palletized_qty+currentPalletPalletizedQty+2)>max_qty){
                            palletPostStackPartService.updatePreIsFullByPalletNoAndSubPalletNo(palletBasicParam.getPallet_no(), subPalletPositionNo, 1);
                            palletPostStackPart.setIs_pre_full(1);
                        }
                    }
                } else {
                    //需要将“托盘已码放工件信息表”中当前子托盘对应的所有“是否预码满”都设置为是
                    if (max_height>0 && (palletPostStackPart.getPre_palletized_height() + part_thickness * 2) > max_height) {
                        palletPostStackPart.setIs_pre_full(1);
                    }
                    if (max_qty>0 && palletPostStackPart.getPre_palletized_qty()+1>=max_qty){
                        palletPostStackPart.setIs_pre_full(1);
                    }
                }
                if (coordData != null && data != null) {
                    //调整磁吸后需要更新托盘预码放信息
                    PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPartId);
                    palletPreStackPart.setPut_x(StringUtils.getDoubleValue(coordData[6]));
                    palletPreStackPart.setPut_y(StringUtils.getDoubleValue(coordData[7]));
                    palletPreStackPart.setPut_x2(StringUtils.getDoubleValue(coordData[10]));
                    palletPreStackPart.setPut_y2(StringUtils.getDoubleValue(coordData[11]));
                    palletPreStackPart.setPut_height(StringUtils.getDoubleValue(data[2]));
                    palletPreStackPart.setPlace_angle((Double) data[6]);
                    palletPreStackPart.setPut_rotation_angle((Double) data[7]);
                    palletPreStackPart.setPut_rotation_angle2((Double) data[8]);
                    palletPreStackPartService.save(palletPreStackPart);
                }

                palletPostStackPart.setPre_palletized_qty(palletPostStackPart.getPre_palletized_qty() + 1);
                palletPostStackPart.setPre_end_time(new Date());
                palletPostStackPart.setPre_palletized_height(palletPostStackPart.getPre_palletized_height() + part_thickness);
                palletPostStackPart.setIs_first_use(palletBasicParam.getIs_first_use());
                palletPostStackPartService.save(palletPostStackPart);

                log.debug("【调试支持】向视觉子系统发送【工件信息】更新托盘已码放工件信息表",
                        station.getStationNoL1(), JSON.toJSONString(palletPostStackPart), linkedHashMap);

                //更新“托盘预码放工件信息表”中的工件放置高度为当前摞工件放置高度+工件厚度
                PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());
                if (palletPreStackPart != null && data != null) {
                    palletPreStackPart.setPut_height(StringUtils.getDoubleValue(data[2]));
                }
                if (coordData != null && data != null) {
                    palletPreStackPart.setPut_x(StringUtils.getDoubleValue(coordData[6]));
                    palletPreStackPart.setPut_y(StringUtils.getDoubleValue(coordData[7]));
                    palletPreStackPart.setPut_x2(StringUtils.getDoubleValue(coordData[10]));
                    palletPreStackPart.setPut_y2(StringUtils.getDoubleValue(coordData[11]));
                    palletPreStackPart.setPut_height(StringUtils.getDoubleValue(data[2]));
                    palletPreStackPart.setPlace_angle((Double) data[6]);
                    palletPreStackPart.setPut_rotation_angle((Double) data[7]);
                    palletPreStackPart.setPut_rotation_angle2((Double) data[8]);
                }
                palletPreStackPartService.save(palletPreStackPart);
                log.debug("【调试支持】向视觉子系统发送【工件信息】更新预码放信息",
                        station.getStationNoL1(), JSON.toJSONString(palletPreStackPart), linkedHashMap);

            }
            //⑤　更新“托盘预分配工件实时表”。如果是否虚拟托盘为否，根据第（3）步获取的预分配工件实时表ID更新“托盘预分配工件实时表”。
            // 其中预分配时间为当前时间，分配码盘机器人为入参中工位编号，分配托盘位置编号为入参托盘基础信息实体中托盘位置编号，
            // 分配托盘id为入参托盘基础信息实体中托盘位置配置表ID，托盘预码放工件信息表ID为第①步获取的托盘预码放工件信息表ID，
            // 工件抓取类型为入参标准工件实体中工件抓取类型。
            if (StringUtils.isNotEmpty(palletPreAllocatePartRealtimesId)) {
                Integer status = StringUtils.getIntegerValue(listBySql.get(0).get("status"));
                Integer allocated = StringUtils.getIntegerValue(listBySql.get(0).get("allocated"));
                Integer sort_order_num = StringUtils.getIntegerValue(listBySql.get(0).get("sort_order_num"));

                String sql = "update pallet_pre_allocate_part_realtimes set request_id = '" + request_id + "' ";

            /*当入参三级工位实体中“是否（自动）分拣工位”为true，如果分拣策略是按需分拣（>=50）时，获取当前工件的“托盘预分配工件实时表”中分拣状态和分配状态，如果分拣状态为未分拣，
                分配状态为未分配，将分拣状态改为分拣中。如果分拣策略不是按需分拣（<50）时，将分拣状态改为分拣中。*/
                // palletPreAllocatePartRealtimes.setRequest_id(request_id);
                int flag = 0;
                if (station.getIsSortingType()) {//是否（自动）分拣工位
                    if (station.getSortingStrategy() >= 50) {//分拣策略
                        if (status == 0 && allocated == 0) {
                            flag = 1;
                            // palletPreAllocatePartRealtimes.setStatus(2);
                        }
                    } else {
                        flag = 1;
                        // palletPreAllocatePartRealtimes.setStatus(2);
                    }
                }

                if (is_virtual == 0) {
                    sql += ",insert_time = NOW(),stack_station = '" + stationNo3 + "',pallet_position_no = '" + palletBasicParam.getPallet_position_id()
                            + "' ,pallet_no = '" + palletBasicParam.getPallet_no() + "',pallet_pre_stack_part_id = '" + palletPostStackPartId + "',grab_type = " + grabType;
                    // palletPreAllocatePartRealtimes.setInsert_time(new Date());
                    // palletPreAllocatePartRealtimes.setStack_station(stationNo3);
                    // palletPreAllocatePartRealtimes.setPallet_position_no(palletBasicParam.getPallet_position_id());
                    // palletPreAllocatePartRealtimes.setPallet_no(palletBasicParam.getPallet_no());
                    // palletPreAllocatePartRealtimes.setPallet_pre_stack_part_id(palletPostStackPartId);
                    //
                    // palletPreAllocatePartRealtimes.setGrab_type(grabType);

                    //如果是自动分拣工位且分拣策略是按需分拣（分拣策略值>50）或如果是自动码盘工位且“对应分拣工位的分拣策略”是按需分拣（分拣策略值>50）
                    // 且当前工件的“托盘预分配工件实时表”中“分配托盘位置编号”为空，
                    // 更新分拣顺序号为第（3）步获取的分拣顺序号加1。
                    if (((station.getIsSortingType() && station.getSortingStrategy() >= 50)
                            || (station.getIsStackType() && station.getSortingStrategyOfSortingType() >= 50))
                            && sort_order_num == null) {
                        int cou = max_sort_number + 1;
                        sql += " ,sort_order_num = " + cou;
                        // palletPreAllocatePartRealtimes.setSort_order_num(max_sort_number + 1);
                    }

                    // //如果入参data中放置工件高度为-2，更新是否已分配为无法分配，状态改为无法分拣，否则更新是否已分配为已分配。
                    if (data != null && data[2].equals(-2)) {
                        sql += " ,allocated = 2 ";
                        flag = 2;
                        // palletPreAllocatePartRealtimes.setAllocated(2);
                        // palletPreAllocatePartRealtimes.setStatus(3);
                    } else {
                        sql += " ,allocated = 1 ";
                        // palletPreAllocatePartRealtimes.setAllocated(1);
                    }


                    //            if (data[2].equals(-2)) {
                    //                palletPreAllocatePartRealtimes.setAllocated(2);
                    //                palletPreAllocatePartRealtimes.setStatus(3);
                    //            } else {
                    //                palletPreAllocatePartRealtimes.setAllocated(1);
                    //
                    //                palletPreAllocatePartRealtimes.setStatus(2);
                    //            }
                    ////当入参三级工位实体中“是否（自动）分拣工位”为false并且分拣策略不是按需分拣（分拣策略值小于10）时将“状态”设置为分拣中。
                    //            if (!station.getIsSortingType() && station.getSortingStrategy() < 10) {
                    //                palletPreAllocatePartRealtimes.setStatus(2);
                    //            }

                }
                if (flag == 1) {
                    sql += " ,status = 2 ";
                } else if (flag == 2) {
                    sql += " ,status = 3 ";
                }
                sql += " where id = '" + palletPreAllocatePartRealtimesId + "' ";

                palletPreAllocatePartRealtimesService.execteSql(sql, null);
                // palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);

                log.debug("【调试支持】向视觉子系统发送【工件信息】更新预码放工件实时表",
                        station.getStationNoL1(), JSON.toJSONString(listBySql), linkedHashMap);
            }

            //  iicpLock.palletLock(palletBasicParam.getId());
//            palletBasicService.flush();
            PalletBasic palletBasic = new PalletBasic();
            String id = palletBasicParam.getId();
            String redisLocksPalletGetSingleDataPre = Global.redis_locks_palletGetSingleData_pre+id;
            try {

                iicpLock.palletLock(redisLocksPalletGetSingleDataPre);
                /**
                 * 这里查询到托盘基础信息表实体并拷贝到新的实体对象中放置乐观锁
                 */

                PalletBasic palletBasicFind = palletBasicService.findByID(id);
                BeanUtils.copyProperties(palletBasicFind, palletBasic);

                if (palletBasicFind.getIs_full() != palletBasicParam.getIs_full()){
                    palletBasic.setIs_full(palletBasicParam.getIs_full());
                }

                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“托盘基础信息表(pallet_basic)”数据表数据开始", station.getStationNoL1(), null, linkedHashMap));

                //⑥　更新“托盘基础信息表”。根据入参中托盘基础信息实体ID更新“托盘基础信息表”。是否已预码放为是。
                //如果入参工件位置号为0且（入参托盘基础信息实体中“码盘策略”为4（按工件流向码盘）或11按工件流向混码可超出单区域）或12（按工件流向混码可超出单区域））时“工件流向”改为当前工件流向。
                if (part_position_no == 0 && (palletBasic.getPallet_strategy() == 4
                        || palletBasic.getPallet_strategy() == 11
                        || palletBasic.getPallet_strategy() == 12
//                        2026年1月19日19:00:03    不按工件流向码盘的不设置工件流向
//                        || palletBasic.getPallet_strategy() == 9
//                        || palletBasic.getPallet_strategy() == 10
                        || palletBasic.getPallet_strategy() == 14)) {
                    palletBasic.setPart_flow(part_flow);
                    //                sql += " part_flow = '" + part_flow + "',";
                }
                // 如果入参工件位置号为0，未占用网格占比为入参未占用网格占比
                if (part_position_no == 0) {
                    palletBasic.setEmpty_grid_rate(emptyGridRate);
                    //                sql += " empty_grid_rate = " + emptyGridRate + ",";
                }
                palletBasic.setIs_pre_palletized(1);
                palletBasic.setIs_first_use(0);
                palletBasic.setPre_qty(palletBasic.getPre_qty() + 1);
//                BigDecimal partWeightB = new BigDecimal(part_weight);
//                double partWeightTemp = partWeightB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
                double preWeightTemp = palletBasic.getPre_weight() + part_weight;
                BigDecimal preWeightB = new BigDecimal(preWeightTemp);
                double preWeight = preWeightB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();

                palletBasic.setPre_weight(preWeight);
//            sql += "  is_first_use = 0,is_pre_palletized =1,pre_qty=" + (palletBasic.getPre_qty() + 1) + ",pre_weight=" + (palletBasic.getPre_weight() + part_weight) + "";
//            sql += " where id = '" + palletBasicParam.getId() + "'";
                palletBasicService.saveInConcurrent(palletBasic);
//            palletBasicService.execteSql(sql, null);
                // System.out.println(sql);
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“托盘基础信息表(pallet_basic)”数据表数据" +
                                " 更新预码放数量加上1，预码放重量加上" + part_weight,
                        station.getStationNoL1(), null, linkedHashMap));
            } catch (Exception e) {
                LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                hashMap.put("ERROR",StringUtils.getExceptionInfo(e));
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“托盘基础信息表(pallet_basic)”数据表数据异常" ,
                        station.getStationNoL1(), null, hashMap));

                try {
                    PalletBasic palletBasicFind = palletBasicService.findByID(id);
                    BeanUtils.copyProperties(palletBasicFind, palletBasic);

                    if (palletBasicFind.getIs_full() != palletBasicParam.getIs_full()){
                        palletBasic.setIs_full(palletBasicParam.getIs_full());
                    }

                    String basicString = palletBasic.toString();
                    linkedHashMap.put("basicString",basicString);
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“托盘基础信息表(pallet_basic)”数据表数据开始2", station.getStationNoL1(), null, linkedHashMap));
                    //⑥　更新“托盘基础信息表”。根据入参中托盘基础信息实体ID更新“托盘基础信息表”。是否已预码放为是。
                    //如果入参工件位置号为0且（入参托盘基础信息实体中“码盘策略”为4（按工件流向码盘）或11按工件流向混码可超出单区域）或12（按工件流向混码可超出单区域））时“工件流向”改为当前工件流向。

                    if (part_position_no == 0 && (palletBasic.getPallet_strategy() == 4
                            || palletBasic.getPallet_strategy() == 11
                            || palletBasic.getPallet_strategy() == 12
                            || palletBasic.getPallet_strategy() == 9
                            || palletBasic.getPallet_strategy() == 10
                            || palletBasic.getPallet_strategy() == 14)) {
                        palletBasic.setPart_flow(part_flow);
                    }

                    // 如果入参工件位置号为0，未占用网格占比为入参未占用网格占比
                    if (part_position_no == 0) {
                        palletBasic.setEmpty_grid_rate(emptyGridRate);
                    }

                    palletBasic.setIs_pre_palletized(1);
                    palletBasic.setIs_first_use(0);
                    palletBasic.setPre_qty(palletBasic.getPre_qty() + 1);

                    double preWeightTemp = palletBasic.getPre_weight() + part_weight;
                    BigDecimal preWeightB = new BigDecimal(preWeightTemp);
                    double preWeight = preWeightB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();

                    palletBasic.setPre_weight(preWeight);
                    palletBasicService.saveInConcurrent(palletBasic);
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“托盘基础信息表(pallet_basic)”数据表数据" +
                                    " 更新预码放数量加上1，预码放重量加上" + part_weight,
                            station.getStationNoL1(), null, linkedHashMap));
                }catch (Exception f){
                    hashMap.put("ERROR",StringUtils.getExceptionInfo(f));
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“托盘基础信息表(pallet_basic)”数据表数据异常2" ,
                            station.getStationNoL1(), null, hashMap));
                }
            }finally {
//                iicpLock.unPalletLock(redisLocksPalletGetSingleDataPre);
            }

            //⑦　更新“分拣/码盘结果工件记录表”。如果工位类型不是1501（桁架静止链板线码盘）或1401（机器人运动传送带码盘）或1502（桁架运动传送带码盘），执行以下逻辑：
            if (station.getStationTypeL1() != Global.stationType_1501 && station.getStationTypeL1() != Global.stationType_1401 && station.getStationTypeL1() != Global.stationType_1502) {
                String task_no = "";
                int sort_number = 0;

                // a.如果入参三级工位实体中“是否（自动）分拣工位”为true，那么根据三级工位编号从“生产任务表”中获取状态是执行中的任务编号，
                // 根据任务编号和入参钢板工件实体中的工件序号，更新“分拣/码盘结果工件记录表”中的开始时间为当前时间。
                if (station.getIsSortingType()) {
                    Tasks task = receiveTaskService.findByStationNoAndStatus(station.getParentId(), 1);
                    task_no = task.getTask_no();
                    sort_number = casingPart.getSort_number();
                }

                //b.如果入参三级工位实体中“是否（自动）码盘工位”为true，根据入参虚拟托盘工件表ID获取虚拟托盘编号和工件序号，更新“分拣/码盘结果工件记录表”中的开始时间为当前时间。
                if (station.getIsStackType()) {
                    VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findByID(predistributionOrVirtualBasicsId);
                    task_no = virtualPalletParts.getTask_no();
                    sort_number = virtualPalletParts.getSort_number();
                }

                List<Map<String, Object>> list = sortingResultsService.findIdByTaskAndStation(task_no, station.getParentId());
                if (!list.isEmpty()) {
                    String sorting_result_station_id = StringUtils.getStringValue(list.get(0).get("id"));
                    sortingResultPartsService.updateByResultStationIdAndSortNumber(sorting_result_station_id, sort_number);
                }
            }

            //如果工位类型为1201（桁架分拣到静止链板线）时执行以下逻辑：
            //①　获取“虚拟托盘基础信息表”数据。根据任务编号（批次号）从“虚拟托盘基础信息表”中获取数据，如果没有数据则插入一条数据。
            // 其中状态为1，套料图型号为入参钢板工件实体中套料图型号，开始时间为当前时间，状态为分拣进行中。
            if (stationType == Global.stationType_1201) {

                //一个任务多个批次
//                VirtualPallets virtualPallet = virtualPalletsService.findByID(predistributionOrVirtualBasicsId);
                List<VirtualPallets> virtualPalletList = virtualPalletsService.findListByField("task_no", virtual_task_no);
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息,当前任务【" + virtual_task_no + "】,虚拟托盘数量为【" + virtualPalletList.size() + "】", station.getStationNoL1(), null, null));
                VirtualPallets virtualPallet = null;
                int maxSortNumber = 0;//最大虚拟托盘顺序号
                for (VirtualPallets virtualPallets : virtualPalletList) {
                    int sort_number = virtualPallets.getSort_number();
                    if (sort_number > maxSortNumber) {
                        maxSortNumber = sort_number;
                    }
                    int status = virtualPallets.getStatus();
                    String sort_station_no = virtualPallets.getSort_station_no();
                    if (status == 1 && sort_station_no.equals(station.getParentId())) {
                        //正在分拣中的状态只有1个
                        virtualPallet = virtualPallets;
                    }
                }

                int newSortNum = 1;
                if (virtualPallet == null) {
                    virtualPallet = new VirtualPallets();
                    virtualPallet.setId(palletBasic.getId());
                    virtualPallet.setPallet_position_no(palletBasic.getPallet_position_id());
                    virtualPallet.setSort_station_no(station.getParentId());
                    virtualPallet.setStatus(1);
                    virtualPallet.setCasing_model(casingPart.getCasing_id());
                    virtualPallet.setStart_time(new Date());
                    virtualPallet.setTask_no(virtual_task_no);
                    virtualPallet.setSort_number(maxSortNumber + 1);
                    virtualPalletsService.save(virtualPallet);

                    log.debug("【调试支持】向视觉子系统发送【工件信息】更新“虚拟托盘基础信息表(virtual_pallets)”数据表数据",
                            station.getStationNoL1(), JSON.toJSONString(virtualPallet), linkedHashMap);
                } else {
                    List<Map<String, Object>> virtualPalletPartList = virtualPalletPartsService.getOneByVirtualPalletId(virtualPallet.getId());
                    if (virtualPalletPartList != null && virtualPalletPartList.size() > 0) {
                        newSortNum = StringUtils.getIntegerValue(virtualPalletPartList.get(0).get("new_sort_number")) + 1;
                    }
                }


                //②　存入“虚拟托盘工件表”。向“虚拟托盘工件表”存入一条数据，其中码盘状态为0未码盘，打码状态为空，图形码内容为空，明码内容为空
                //工件尺寸类型编号为入参标准工件实体中尺寸类型编号，工件流向为入参标准工件实体中工件流向，
                // 抓取工件类型为入参标准工件实体中抓取工件类型，套料图型号为钢板工件实体中套料图型号，
                // 虚拟托盘位置编号为入参托盘基础信息实体中托盘位置编号。
                VirtualPalletParts virtualPalletParts = new VirtualPalletParts();
                virtualPalletParts.setId(UUIDGenerator.getUUID());
                virtualPalletParts.setStack_status(0);
                virtualPalletParts.setSize_type_no(standardPart.getSize_type_no());
                virtualPalletParts.setPart_flow(part_flow);
                virtualPalletParts.setGrab_type(grabType);
                virtualPalletParts.setCasing_model(casingPart.getCasing_id());
                virtualPalletParts.setPallet_position_no(palletBasic.getPallet_position_id());
                virtualPalletParts.setSort_status(2);
                virtualPalletParts.setSort_number(casingPart.getSort_number());
                virtualPalletParts.setNew_sort_number(newSortNum);
                virtualPalletParts.setLeft_top_x(StringUtils.getDoubleValue(coordData[0]));
                virtualPalletParts.setLeft_top_y(StringUtils.getDoubleValue(coordData[1]));
                virtualPalletParts.setVirtual_pallet_id(virtualPallet.getId());
                virtualPalletParts.setPallet_pre_stack_part_id(palletPostStackPartId);
                virtualPalletParts.setTask_no(virtual_task_no);
                virtualPalletParts.setSort_station_no3(stationNo3);
                virtualPalletParts.setSub_pallet_no(subPalletPositionNo);
                virtualPalletParts.setPart_model(part_model);
                virtualPalletParts.setStart_time(new Date());
                virtualPalletParts.setCoding_status(-1);
                List<Map<String, Object>> stationPallets = stationPalletRelationService.findSortNum(subPalletPositionNo, stationNo3);
                if (!stationPallets.isEmpty()) {
                    Integer sort_number = StringUtils.getIntegerValue(stationPallets.get(0).get("sort_number"));
                    virtualPalletParts.setSub_pallet_sort_number(sort_number);
                }
                //根据入参标准工件实体ID从“标准工件打码位置表”
                // 中获取“基于工件的打码位置中心点X坐标”，“基于工件的打码位置中心点Y坐标”。
                //“基于虚拟托盘左上角的打码位置X坐标” = “基于工件的打码位置中心点X坐标”+ 入参工件左上角X坐标。
                // 基于虚拟托盘左上角的打码位置Y坐标 = “基于工件的打码位置中心点Y坐标”。
                TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(virtual_task_no, casingPart.getSort_number());
                if (taskParts != null) {
                    virtualPalletParts.setGraph_code_content(taskParts.getGraph_code_content());
                    virtualPalletParts.setPlain_code_content(taskParts.getPlain_code_content());
                }
                StandardPartCodings standardPartCodings = standardPartCodingsService.findByField("standard_part_id", standardPart.getId());
                if (standardPartCodings != null) {
                    double code_x_part = standardPartCodings.getCode_x_part() + StringUtils.getDoubleValue(coordData[0]);
                    double code_y_part = standardPartCodings.getCode_y_part() + StringUtils.getDoubleValue(coordData[1]);
                    virtualPalletParts.setCode_rect_top_left_x_mm(code_x_part);
                    virtualPalletParts.setCode_rect_top_left_y_mm(code_y_part);
                }
                //获取“生产任务子表”数据。
                // 根据“任务编号”和“钢板工件实体中工件序号”从“生产任务子表”中获取“生产任务工件实体”。
                Integer coding_result = taskParts.getCoding_result();
                // 从“生产任务工件实体”中取得“打码结果”存入“虚拟托盘工件表”的“打码状态”。
                // 其中“生产任务工件实体”中打码结果如果是4（无需打码），则“虚拟托盘工件表”中存入打码状态为-1（未打码）；
                if (coding_result != null) {
                    if (4 == coding_result) {
                        virtualPalletParts.setCoding_status(-1);
                    } else if (3 == coding_result || 98 == coding_result || 99 == coding_result) {
                        virtualPalletParts.setCoding_status(0);
                    } else {
                        virtualPalletParts.setCoding_status(coding_result);
                    }
                }
                // 如果“生产任务工件实体”中打码结果是3（配置打码失败）、98（自动强制结束）或99（手动强制结束），则“虚拟托盘工件表”中存入打码状态为0（打码失败）；其他状态按原值保存。

                virtualPalletPartsService.save(virtualPalletParts);
                log.debug("【调试支持】向视觉子系统发送【工件信息】更新“虚拟托盘工件表(virtual_pallet_parts)”数据表数据",
                        station.getStationNoL1(), JSON.toJSONString(virtualPalletParts), linkedHashMap);
            }

            try {
                // (9)更新“生产任务子表”。如果“是否分拣工位”为true且“是否拥有实物托盘”为true，
                // 根据上面获取的任务号和工件序号更新“生产任务子表”中托盘位置编号为入参托盘基础信息实体中的托盘位置ID，
                // 中控托盘编号为入参托盘基础信息实体中的中控托盘编号，托盘类型编号为入参托盘基础信息实体中的托盘类型ID。
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“生产任务子表”数据表数据开始", station.getStationNoL1(), null, linkedHashMap));
                TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(taskNo, sortNo);
                if (null != taskParts) {
                    taskParts.setPallet_position_no(pallet_position_id);
                    taskParts.setCcs_pallet_no(ccs_pallet_no);
                    taskParts.setPallet_type_no(pallet_type_id);
                    receiveTaskPartsService.save(taskParts);
                }

                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“生产任务子表”数据表数据结束", station.getStationNoL1(), null, linkedHashMap));
            }catch (Exception e){
                linkedHashMap.put("ERROR",StringUtils.getExceptionInfo(e));
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息 更新“生产任务子表”异常", station.getStationNoL1(), null, linkedHashMap));
            }

            if (palletPostStackPart != null) {
                PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());

                redisService.addPalletDataToRedis(request_id,palletBasicParam.getPallet_position_id(),palletPostStackPart,palletPreStackPart);
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】--redis缓存数据--iicpWeb:part:RequestId:" + request_id,
                        stationNo1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
            }
        } catch (Exception e) {
            linkedHashMap.put("error", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息异常", station.getStationNoL1(), JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), linkedHashMap));
            throw e;
        } finally {
            // iicpLock.unPalletLock(palletBasicParam.getId());
        }

        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息结束", station.getStationNoL1(), JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));

        return palletPostStackPart;
    }

    /*
     * 计算码放坐标
     * @param   firstGridRow 工件第一个网格行号
     *          firstGridColumn 工件第一个网格列号
     *          standardPart   标准工件实体、
     *          put_x 基于工件左上角的x坐标、
     *          put_y 基于工件左上角的y坐标、
     *          palletBasic 托盘基础信息
     *          offsetX  0度工件的横向补偿量
     *          offsetY  0度工件的纵向补偿量
     *          placeAngle 工件旋转角度
     * */
    public double[] distributePalletLocation(int firstGridRow, int firstGridColumn, double put_x, double put_y,
                                             double offsetX, double offsetY, double placeAngle, PalletBasic palletBasic) {

        //当旋转后工件并不是正好占用整个网格，坐标需要补偿
        double realOffsetX = 0;
        double realOffsetY = 0;
        if (Double.compare(placeAngle, 90) == 0) {
            realOffsetX = offsetY;
            realOffsetY = 0;
        } else if (Double.compare(placeAngle, 180) == 0) {
            realOffsetX = offsetX;
            realOffsetY = offsetY;
        } else if (Double.compare(placeAngle, 270) == 0) {
            realOffsetX = 0;
            realOffsetY = offsetX;
        }
        //获取“实物托盘工件间安全距离”。从入参托盘基础信息实体中获取“工件间安全距离”。
        int part_interval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));

        //工件左上角X坐标=（工件第一个网格列号-1）*实物托盘工件间安全距离
        double part_x = (firstGridColumn - 1) * part_interval + realOffsetX;

        //工件左上角Y坐标=（工件第一个网格行号-1）*实物托盘工件间安全距离
        double part_y = (firstGridRow - 1) * part_interval + realOffsetY;

        //放置点X坐标= 工件左上角X坐标+基于工件左上角的x坐标。
        double put_position_x = part_x + put_x;

        //放置点Y坐标= 工件左上角Y坐标+基于工件左上角的y坐标。
        double put_position_y = part_y + put_y;

        return new double[]{part_x, part_y, put_position_x, put_position_y};
    }

    public byte[][] transitionArray(byte[][] gridData, Double placeAngle, String stationNoL1) {

        byte[][] bytes = rotateMatrix(gridData, placeAngle.intValue());
        return bytes;
    }

    public static byte[][] rotateMatrix(byte[][] matrix, int angle) {
        int rows = matrix.length;
        int cols = matrix[0].length;

        // 根据角度进行不同的操作
        switch (angle % 360) {
            case 90:
                matrix = rotate90(matrix, rows, cols);
                break;
            case 180:
                matrix = rotate180(matrix, rows, cols);
                break;
            case 270:
                matrix = rotate270(matrix, rows, cols);
                break;
            default:
                break;
        }

        return matrix;
    }

    // 顺时针旋转90度
    private static byte[][] rotate90(byte[][] matrix, int rows, int cols) {
        byte[][] rotatedMatrix = new byte[cols][rows];

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                rotatedMatrix[j][rows - 1 - i] = matrix[i][j];
            }
        }

        return rotatedMatrix;
    }

    // 顺时针旋转180度
    private static byte[][] rotate180(byte[][] matrix, int rows, int cols) {
        byte[][] rotatedMatrix = new byte[rows][cols];

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                rotatedMatrix[rows - 1 - i][cols - 1 - j] = matrix[i][j];
            }
        }

        return rotatedMatrix;
    }

    // 顺时针旋转270度
    private static byte[][] rotate270(byte[][] matrix, int rows, int cols) {
        byte[][] rotatedMatrix = new byte[cols][rows];

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                rotatedMatrix[cols - 1 - j][i] = matrix[i][j];
            }
        }

        return rotatedMatrix;
    }

    public int[][] transitionArray(int[][] gridData, Double placeAngle, String stationNoL1) {
        return rotateMatrix(gridData, placeAngle.intValue());
    }

    public static int[][] rotateMatrix(int[][] matrix, int angle) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        // 根据角度进行不同的操作
        switch (angle % 360) {
            case 90:
                matrix = rotate90(matrix, rows, cols);
                break;
            case 180:
                matrix = rotate180(matrix, rows, cols);
                break;
            case 270:
                matrix = rotate270(matrix, rows, cols);
                break;
            default:
                break;
        }
        return matrix;
    }

    // 顺时针旋转90度
    private static int[][] rotate90(int[][] matrix, int rows, int cols) {
        int[][] rotatedMatrix = new int[cols][rows];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                rotatedMatrix[j][rows - 1 - i] = matrix[i][j];
            }
        }
        return rotatedMatrix;
    }

    // 顺时针旋转180度
    private static int[][] rotate180(int[][] matrix, int rows, int cols) {
        int[][] rotatedMatrix = new int[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                rotatedMatrix[rows - 1 - i][cols - 1 - j] = matrix[i][j];
            }
        }
        return rotatedMatrix;
    }

    // 顺时针旋转270度
    private static int[][] rotate270(int[][] matrix, int rows, int cols) {
        int[][] rotatedMatrix = new int[cols][rows];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                rotatedMatrix[cols - 1 - j][i] = matrix[i][j];
            }
        }
        return rotatedMatrix;
    }


    /*
     * 按需码盘
     *
     * @param    requestId 请求id、
     *           stationNo 三级工位实体列表、
     *           partModel 工件型号、
     *           taskNo 虚拟托盘编号、
     *           sortNumber 工件序号
     * */
    public PalletPostStackPart stackByNeeds(String requestId, List<Station> stationNo, String partModel, String task_no, Integer sort_number) {
        return new PalletPostStackPart();
    }

    /*
     * 按需码盘
     *
     * @param       requestId 请求id、
     *              standardPart   标准工件实体、
     *              stationNo 托盘所属工位编号（三级分拣工位、二级码盘工位、三级码盘工位）、
     *              stationType 工位类型、
     *              casingPart 钢板工件实体、
     *              taskNo 任务编号、
     *              virtualPalletNo虚拟托盘编号
     * */
    public PalletPostStackPart estimateExistingPosition(String requestId, StandardParts standardPart, String stationNo,
                                                        int stationType, CasingPart casingPart, String taskNo,
                                                        String virtualPalletNo) {
        if (StringUtils.isEmpty(requestId)) {
            return null;
        }

        return null;//TODO 待开发
    }

    /**
     * 获取子托盘四角网格号
     *
     * @param standardPart                     标准工件实体
     * @param casingPart
     * @param palletBasic                      托盘基础信息
     * @param stationNo3                       三级工位实体
     * @param predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘工件表id
     * @return
     */
    public List<Map<String, Object>> getFourAnglesGridding(StandardParts standardPart, CasingPart casingPart, PalletBasic palletBasic, Station stationNo3, String predistributionOrVirtualBasicsId) {
        //(1)声明变量List<Map<String,Object>> rowAndColMapList。
        List<Map<String, Object>> rowAndColMapList = new ArrayList<>();
        //(2)获取缓存参数“实物托盘工件间安全距离”。
        int part_interval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));//工件间安全距离
        //(3)获取入参托盘（父托盘）长宽。根据入参托盘基础信息从“托盘类型配置表”中获取托盘长宽。
        PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
        double palletWidth = palletType.getWidth();
        double palletLength = palletType.getLength();
        //(4)获取任务编号。如果入参工位实体中是否虚拟钢板为否，根据预分配工件实时表ID查询“托盘预分配工件实时表”，获取任务编号。
        String taskNo = "";
        String virtualPalletId = "";
        boolean isVirtualSteel = stationNo3.getIsVirtualSteel();
        if (!isVirtualSteel && StringUtils.isNotEmpty(predistributionOrVirtualBasicsId)) {
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualBasicsId);
            if (palletPreAllocatePartRealtimes != null) {
                taskNo = palletPreAllocatePartRealtimes.getTask_no();
            }
        } else if (isVirtualSteel && StringUtils.isNotEmpty(predistributionOrVirtualBasicsId)) {
            VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findByID(predistributionOrVirtualBasicsId);
            if (virtualPalletParts != null) {
                virtualPalletId = virtualPalletParts.getVirtual_pallet_id();
            }
        }
        //(5)判断当前工件是否是双抓工件。从入参标准工件实体中获取“抓取工件类型”。
        int grabType = 0;
        //(1)捕获异常。try捕获下列全部逻辑异常，异常块记录日志。
        if (stationNo3.getIsStackType()) {
            grabType = standardPart.getGrab_type();//抓取工件类型
        } else {
            grabType = casingPart.getGrab_type();
        }
        //(6)获取三级工位号。如果上一步获取的“抓取工件类型”为2（桁架双抓），需要获取双桁架工位实体。
        // 根据入参三级工位实体中parentID调用“调取缓存数据通用方法”中的getStation3sByParentId方法所有启用的三级工位数据，
        // 遍历出“是否双桁架”为true的三级工位实体。如果上一步获取的“抓取工件类型”不是2（桁架双抓），直接使用入参的三级工位实体。
        Station useStation3 = stationNo3;
        if (2 == grabType) {
            List<Station> stationList = stationService.getStation3sByParentId(stationNo3.getParentId());
            if (stationList != null && stationList.size() > 0) {
                for (Station s : stationList) {
                    if (s.getIsDoubleTruss()) {
                        useStation3 = s;
                        break;
                    }
                }
            }
        }
        //(7)查询三级工位下是否存在子托盘。
        // 根据上一步获取到的三级工位实体中工位编号从“工位托盘关系表”中获取“是否子托盘”为1（是），按顺序号升序的子托盘列表。
        List<Map<String, Object>> sonPallets = palletPositionService.findSonPalletByStation(stationNo3.getId(), palletBasic.getPallet_position_id());
        if (sonPallets != null && sonPallets.size() > 0) {
            //如果存在子托盘，执行以下逻辑：
            // ①　如果有多个子托盘。如果上面获取的三级工位是否双桁架为true，获取上一个当前工位放置的子托盘位置。
            // 如果入参工位实体中是否虚拟钢板为否，
            //    根据上面获取的任务编号和上面获取的三级工位实体中工位编号从“虚拟托盘工件表”中获取放置工件序号最大的数据的“子托盘编号”。
            //      如果没有数据，直接使用获取到的子托盘列表。
            //      否则将子托盘列表从上一个工件放置的子托盘编号之后的子托盘编号重新排序（例如1、2、3、4如果上一个是2，那么重新排序为3、4、1、2）。
            //如果上面获取的三级工位是否双桁架为否，直接使用获取到的子托盘列表。如果只有一个子托盘，直接使用这个子托盘。

            /**
             * 总结上面一步的内容为 如果三级工位是否双桁架为true，入参工位实体中是否虚拟钢板为否 需要对子托盘列表进行重写排序
             * zhangyong
             */
            //总结内容代码----start
            //定义两个list 一个存放上一个工件放置的子托盘编号之后的子托盘，一个存放上一个工件放置的子托盘编号之前的子托盘
            List<Map<String, Object>> newSonPallets = new ArrayList<>();
            List<Map<String, Object>> oldSonPallets = new ArrayList<>();
            //定义托盘编号为空
            String palletPositionNo = "";
            //如果三级工位是否双桁架为true，入参工位实体中是否虚拟钢板为否 查询上一个工件的托盘编号并给上面的托盘编号赋值
            // if(!isVirtualSteel && useStation3.getIsDoubleTruss()){
            int stationTypeL1 = stationNo3.getStationTypeL1();
            if (stationTypeL1 == Global.stationType_1201) {
                List<Map<String, Object>> virtualPalletParts = virtualPalletPartsService.getByTaskNoAndStation(taskNo, useStation3.getStationNo());
                if (virtualPalletParts != null && virtualPalletParts.size() > 0) {
                    palletPositionNo = StringUtils.getStringValue(virtualPalletParts.get(0).get("sub_pallet_no"));
                }
            } else {
                Object o = redisService.get("iicpWeb:" + stationNo3.getStationNo() + ":SubPalletNo:" + palletPositionNo);
                if (o != null){
                    palletPositionNo = StringUtils.getStringValue(o);
                }else{


//                //如果“抓取工件序号”最大的数据没有子托盘编号，那么获取小一点的抓取工件序号对应的子托盘数据，直到找到“子托盘编号”
//                List<Map<String, Object>> virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndStation(virtualPalletId,useStation3.getStationNo());
//                if(virtualPalletParts != null && virtualPalletParts.size() > 0){
//                    for (int i = 0; i < virtualPalletParts.size(); i++) {
//                        Map<String, Object> map = virtualPalletParts.get(i);
//                        String sub_pallet_no = StringUtils.getStringValue(map.get("sub_pallet_no"));
//                        if (!StringUtils.isEmpty(sub_pallet_no)) {
//                            palletPositionNo =sub_pallet_no;
//                            break;
//                        }
//                    }
//                }

                    String sql = "SELECT " +
                            "  sum( pre_palletized_qty ) AS a, " +
                            "  MAX( pre_end_time ) AS b , " +
                            "  area_no  " +
                            "FROM " +
                            "  pallet_post_stack_part  " +
                            "WHERE " +
                            "  pallet_basic_id = '" + palletBasic.getId() + "'  " +
                            "GROUP BY " +
                            "  area_no  " +
                            "ORDER BY " +
                            "  a DESC, " +
                            "  b DESC";
                    List<Map<String, Object>> listBySql = palletPostStackPartService.findListBySql(sql, null);
                    if (listBySql != null && listBySql.size() > 0) {
                        Object area_no = listBySql.get(0).get("area_no");
                        palletPositionNo = StringUtils.getStringValue(area_no);
                    }
                }

                // if (StringUtils.isNotEmpty(palletPositionNo)) {
                //     //如果已经码放了一层
                //     if (listBySql.size() == sonPallets.size()) {
                //         for (Map<String, Object> sonPallet : sonPallets) {
                //             String mapPalletPositionNo = StringUtils.getStringValue(sonPallet.get("pallet_position_no"));
                //             int sort_number = StringUtils.getIntegerValue(sonPallet.get("sort_number"));
                //             if (palletPositionNo.equals(mapPalletPositionNo)) {
                //                 if (sort_number - 1 == 0) {
                //                     palletPositionNo = StringUtils.getStringValue(sonPallets.get(sonPallets.size() - 1).get("pallet_position_no"));
                //                 } else {
                //                     palletPositionNo = StringUtils.getStringValue(sonPallets.get(sort_number - 2).get("pallet_position_no"));
                //                 }
                //                 break;
                //             }
                //         }
                //     }
                // }


            }


            //定义是否向之后的List中存放子托盘，默认为false
            boolean isAddNew = false;
            for (Map<String, Object> map : sonPallets) {
                if (isAddNew) {
                    newSonPallets.add(map);
                } else {
                    oldSonPallets.add(map);
                }
                //如果当前子托盘编号与定义的托盘编号相同，后面的需要向之后的List中存放子托盘，将是否向之后的List中存放子托盘更改为true
                String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_no"));
                if (palletPositionNo.equals(mapPalletPositionNo)) {
                    isAddNew = true;
                }
            }
            //将之前的子托盘list添加到之后的子托盘list之后
            newSonPallets.addAll(oldSonPallets);
            // 如果入参托盘基础信息实体中是否混码为是，获取入参托盘基础信息实体中的码盘策略，如果码盘策略是9（混码可超出单区域）或者11（按工件流向混码可超出单区域）将父托盘编号添加进子托盘编号列表中
            if (palletBasic.getIs_mixed() == 1 && (palletBasic.getPallet_strategy() == 9 || palletBasic.getPallet_strategy() == 11)) {
                List<Map<String, Object>> parentPallets = palletPositionService.findParentPalletByStation(stationNo3.getId(), palletBasic.getPallet_position_id());
                if (!parentPallets.isEmpty()) {
                    for (Map<String, Object> parentPallet : parentPallets) {
                        newSonPallets.add(parentPallet);
                    }
                }
            }
            //总结内容代码----end

            //根据子托盘编号从“托盘位置配置表”中获取“在父托盘位置X”、“在父托盘位置Y”、托盘类型ID，
            // 根据托盘类型ID从“托盘类型配置表”中获取子托盘的托盘长宽。
            // 托盘上方在父托盘网格行号 = 在父托盘位置Y / 实物托盘工件间安全距离，向下取整+1。
            // 托盘下方在父托盘网格行号 = （父托盘位置Y + 托盘宽度） / 实物托盘工件间安全距离，向下取整。
            // 托盘左方在父托盘网格列号 = 父托盘位置X / 实物托盘工件间安全距离，向下取整+1。
            // 托盘右方在父托盘网格列号 = （父托盘位置X + 托盘长度） / 实物托盘工件间安全距离，向下取整。
            // 将所有子托盘的四角网格数据存入到变量rowAndColMapList中，返回变量。
            for (Map<String, Object> map : newSonPallets) {
                Map<String, Object> rowAncColMap = new HashMap<>();
                double x_on_parent_pallet = StringUtils.getDoubleValue(map.get("x_on_parent_pallet"));//在父托盘位置X
                double y_on_parent_pallet = StringUtils.getDoubleValue(map.get("y_on_parent_pallet"));//在父托盘位置Y
                String sonPalletTypeId = StringUtils.getStringValue(map.get("pallet_type_id"));
                String subPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_no"));
                PalletPosition palletPosition = palletPositionService.findByID(subPalletPositionNo);

                PalletType sonPalletType = palletTypeService.findByID(sonPalletTypeId);
                double sonPalletWidth = sonPalletType.getWidth();
                double sonPalletLength = sonPalletType.getLength();
                int x_left_parent_pallet_col = (int) (x_on_parent_pallet / part_interval) + 1;
                int y_top_parent_pallet_row = (int) (y_on_parent_pallet / part_interval) + 1;
                rowAncColMap.put("x_left_parent_pallet_col", x_left_parent_pallet_col);
                rowAncColMap.put("x_right_parent_pallet_col", (int) Math.ceil((x_on_parent_pallet + sonPalletLength) / part_interval));
                rowAncColMap.put("y_top_parent_pallet_row", y_top_parent_pallet_row);
                rowAncColMap.put("y_bottom_parent_pallet_row", (int) Math.ceil((y_on_parent_pallet + sonPalletWidth) / part_interval));
                if (StringUtils.isNotEmpty(palletPosition.getParent_position_id())) {
                    rowAncColMap.put("sub_pallet_no", subPalletPositionNo);
                }
                rowAndColMapList.add(rowAncColMap);
            }
//            if (newSonPallets.size()>0){
//                redisService.set("iicpWeb:" + stationNo3.getStationNo() + ":SubPalletNo:" + palletPositionNo,newSonPallets.get(0).get("pallet_position_no"));
//            }
        } else {
            // 如果没有数据，表示没有子托盘，直接使用父托盘的四角网格。
            //    托盘上方在父托盘网格行号 = 1，
            //    托盘下方在父托盘网格行号 = 托盘宽度/ 实物托盘工件间安全距离，向下取整。
            //    托盘左方在父托盘网格列号 = 1 ，
            //    托盘右方在父托盘网格列号 =  托盘长度 / 实物托盘工件间安全距离，向下取整。
            //    将数据存入变量rowAndColMapList中返回。
            Map<String, Object> rowAncColMap = new HashMap<>();
            rowAncColMap.put("x_left_parent_pallet_col", 1);
            rowAncColMap.put("x_right_parent_pallet_col", (int) Math.ceil(palletLength / part_interval));
            rowAncColMap.put("y_top_parent_pallet_row", 1);
            rowAncColMap.put("y_bottom_parent_pallet_row", (int) Math.ceil(palletWidth / part_interval));
            rowAndColMapList.add(rowAncColMap);
        }
        return rowAndColMapList;
    }

    /**
     * 9.5.8.筛选托盘可码放工件范围交集
     *
     * @param palletBasic      托盘基础信息
     * @param rowAndColMap     托盘行列网格集合
     * @param part_interval    实物托盘工件间安全距离
     * @param partGridDataJson 某一角度的工件网格占用情况
     * @return rowAncColMap 托盘行列网格集合
     */
    public Map<String, Object> getRangeIntersection(String stationNo,PalletBasic palletBasic, Map<String, Object> rowAndColMap,
                                                    int part_interval, JSONObject partGridDataJson,
                                                    int[][] partGridDataByteTemp, boolean isDoubleGrab, int safeDistanceGrids, int suckerSafeDistanceGrids) {

        int putWay = palletBasic.getPut_part_type();//1凌空,2,3考虑磁吸
        int pallet_strategy = palletBasic.getPallet_strategy();//6一品一拖,7单摞
        int useSafeDistanceGrids = safeDistanceGrids;
        if (pallet_strategy == 6 || safeDistanceGrids == 7) {
            useSafeDistanceGrids = 0;
        } else {
            if (putWay == 3) {
                useSafeDistanceGrids = suckerSafeDistanceGrids;
            }
        }

        Map<String, Object> result = new HashMap<>();
        //(1)获取“托盘位置配置表”中端拾器可达范围坐标配置信息。
        // 根据入参托盘基础信息实体中托盘位置配置ID从“托盘位置配置表”中获取
        // “端拾器边缘可达左侧x坐标”、“端拾器边缘可达右侧x坐标”、
        // “端拾器边缘可达上方y坐标”、“端拾器边缘可达下方y坐标”、
        // “端拾器中心点可达左侧x坐标”、“端拾器中心点可达右侧x坐标”、
        // “端拾器中心点可达上方y坐标”、“端拾器中心点可达下方y坐标”。
        String palletPositionId = palletBasic.getPallet_position_id();
        PalletPosition palletPosition = palletPositionService.findByID(palletPositionId);
        double edgeReachLeft_mm = palletPosition.getEdge_reach_left();
        double edgeReachRight_mm = palletPosition.getEdge_reach_right();
        double edgeReachTop_mm = palletPosition.getEdge_reach_top();
        double edgeReachBottom_mm = palletPosition.getEdge_reach_bottom();

        double centerReachLeft_mm = palletPosition.getCenter_reach_left();
        double centerReachRight_mm = palletPosition.getCenter_reach_right();
        double centerReachTop_mm = palletPosition.getCenter_reach_top();
        double centerReachBottom_mm = palletPosition.getCenter_reach_bottom();
        List<Map<String, Object>> sonPalletList = palletPositionService.findSonPalletByStation(stationNo, palletBasic.getPallet_position_id());
        if (sonPalletList != null && sonPalletList.size() > 0) {
            double sonPalletEdgeReachLeft_mm = -999999;
            double sonPalletEdgeReachRight_mm = 999999;
            double sonPalletEdgeReachTop_mm = -999999;
            double sonPalletEdgeReachBottom_mm = 999999;
            double sonPalletCenterReachLeft_mm = -999999;
            double sonPalletCenterReachRight_mm = 999999;
            double sonPalletCenterReachTop_mm = -999999;
            double sonPalletCenterReachBottom_mm = 999999;
            for (Map<String, Object> sonPallet : sonPalletList) {
                double sonPalletEdgeReachLeft_mmTemp = StringUtils.getDoubleValue(sonPallet.get("edge_reach_left"));
                double sonPalletEdgeReachRight_mmTemp = StringUtils.getDoubleValue(sonPallet.get("edge_reach_right"));
                double sonPalletEdgeReachTop_mmTemp = StringUtils.getDoubleValue(sonPallet.get("edge_reach_top"));
                double sonPalletEdgeReachBottom_mmTemp = StringUtils.getDoubleValue(sonPallet.get("edge_reach_bottom"));
                double sonPalletCenterReachLeft_mmTemp = StringUtils.getDoubleValue(sonPallet.get("center_reach_left"));
                double sonPalletCenterReachRight_mmTemp = StringUtils.getDoubleValue(sonPallet.get("center_reach_right"));
                double sonPalletCenterReachTop_mmTemp = StringUtils.getDoubleValue(sonPallet.get("center_reach_top"));
                double sonPalletCenterReachBottom_mmTemp = StringUtils.getDoubleValue(sonPallet.get("center_reach_bottom"));
                if(sonPalletEdgeReachLeft_mmTemp != 0 || sonPalletEdgeReachRight_mmTemp != 0){
                    sonPalletEdgeReachLeft_mm = Math.max(sonPalletEdgeReachLeft_mm, sonPalletEdgeReachLeft_mmTemp);
                    sonPalletEdgeReachRight_mm = Math.min(sonPalletEdgeReachRight_mm, sonPalletEdgeReachRight_mmTemp);
                }
                if(sonPalletEdgeReachTop_mmTemp != 0 || sonPalletEdgeReachBottom_mmTemp != 0){
                    sonPalletEdgeReachTop_mm = Math.max(sonPalletEdgeReachTop_mm, sonPalletEdgeReachTop_mmTemp);
                    sonPalletEdgeReachBottom_mm = Math.min(sonPalletEdgeReachBottom_mm, sonPalletEdgeReachBottom_mmTemp);
                }
                if(sonPalletCenterReachLeft_mmTemp != 0 || sonPalletCenterReachRight_mmTemp != 0){
                    sonPalletCenterReachLeft_mm = Math.max(sonPalletCenterReachLeft_mm, sonPalletCenterReachLeft_mmTemp);
                    sonPalletCenterReachRight_mm = Math.min(sonPalletCenterReachRight_mm, sonPalletCenterReachRight_mmTemp);
                }
                if(sonPalletCenterReachTop_mmTemp !=0 || sonPalletCenterReachBottom_mmTemp != 0){
                    sonPalletCenterReachTop_mm = Math.max(sonPalletCenterReachTop_mm, sonPalletCenterReachTop_mmTemp);
                    sonPalletCenterReachBottom_mm = Math.min(sonPalletCenterReachBottom_mm, sonPalletCenterReachBottom_mmTemp);
                }
            }
            if(sonPalletEdgeReachLeft_mm != -999999){
                edgeReachLeft_mm = sonPalletEdgeReachLeft_mm;
            }
            if(sonPalletEdgeReachRight_mm != 999999){
                edgeReachRight_mm = sonPalletEdgeReachRight_mm;
            }
            if(sonPalletEdgeReachTop_mm != -999999){
                edgeReachTop_mm = sonPalletEdgeReachTop_mm;
            }
            if(sonPalletEdgeReachBottom_mm != 999999){
                edgeReachBottom_mm = sonPalletEdgeReachBottom_mm;
            }
            if(sonPalletCenterReachLeft_mm != -999999){
                centerReachLeft_mm = sonPalletCenterReachLeft_mm;
            }
            if(sonPalletCenterReachRight_mm != 999999){
                centerReachRight_mm = sonPalletCenterReachRight_mm;
            }
            if(sonPalletCenterReachTop_mm != -999999){
                centerReachTop_mm = sonPalletCenterReachTop_mm;
            }
            if(sonPalletCenterReachBottom_mm != 999999){
                centerReachBottom_mm = sonPalletCenterReachBottom_mm;
            }
        }

        // 如果获取的8个值都为0，直接返回入参中的托盘行列网格集合（rowAndColMap ）。
        if (centerReachLeft_mm == 0 && centerReachRight_mm == 0 && centerReachTop_mm == 0 && centerReachBottom_mm == 0
                && edgeReachLeft_mm == 0 && edgeReachRight_mm == 0 && edgeReachTop_mm == 0 && edgeReachBottom_mm == 0) {
            return rowAndColMap;
        }

        //(2)将“端拾器可达范围坐标配置信息”转换为网格信息（网格号从1开始）。
        //①　端拾器边缘可达托盘左侧网格号edgeReachLeft=端拾器边缘可达左侧x坐标/实物托盘工件间安全距离(向上取整)。
        int edgeReachLeft = (int) Math.ceil(edgeReachLeft_mm / part_interval);
        //②　端拾器边缘可达托盘右侧网格号edgeReachRight=端拾器边缘可达右侧x坐标/实物托盘工件间安全距离(向下取整)。
        int edgeReachRight = (int) Math.floor(edgeReachRight_mm / part_interval);
        //③　端拾器边缘可达托盘上方网格号edgeReachTop=端拾器边缘可达上方y坐标/实物托盘工件间安全距离(向上取整)。
        int edgeReachTop = (int) Math.ceil(edgeReachTop_mm / part_interval);
        //④　端拾器边缘可达托盘下方网格号edgeReachBottom=端拾器边缘可达下方y坐标/实物托盘工件间安全距离(向下取整)。
        int edgeReachBottom = (int) Math.floor(edgeReachBottom_mm / part_interval);
        //⑤　端拾器中心点可达托盘左侧网格号centerReachLeft=端拾器中心点可达左侧x坐标/实物托盘工件间安全距离(向上取整)。
        int centerReachLeft = (int) Math.ceil(centerReachLeft_mm / part_interval);
        //⑥　端拾器中心点可达托盘右侧网格号centerReachRight=端拾器中心点可达右侧x坐标/实物托盘工件间安全距离(向下取整)。
        int centerReachRight = (int) Math.floor(centerReachRight_mm / part_interval);
        //⑦　端拾器中心点可达托盘上方网格号centerReachTop=端拾器中心点可达上方y坐标/实物托盘工件间安全距离(向上取整)。
        int centerReachTop = (int) Math.ceil(centerReachTop_mm / part_interval);
        //⑧　端拾器中心点可达托盘下方网格号centerReachBottom=端拾器中心点可达下方y坐标/实物托盘工件间安全距离(向下取整)。
        int centerReachBottom = (int) Math.floor(centerReachBottom_mm / part_interval);

        //(3)获取端拾器超出工件边缘网格数。
        //①　通过入参“某一角度的工件网格占用情况”获取“工件第一个网格行号”firstGridRow 、“工件第一个网格列号”firstGridCol、“工件跨行数”areaRows、“工件跨列数”areaCols
        int areaRows = partGridDataJson.getIntValue("areaRows");
        int areaCols = partGridDataJson.getIntValue("areaCols");

        //基于工件左上角端拾器左侧x坐标
        double suckerLeft_mm = partGridDataJson.getDoubleValue("suckerPutLeft");
        //基于工件左上角端拾器右侧x坐标
        double suckerRight_mm = partGridDataJson.getDoubleValue("suckerPutRight");
        //基于工件左上角端拾器上侧y坐标
        double suckerTop_mm = partGridDataJson.getDoubleValue("suckerPutTop");
        //基于工件左上角端拾器下侧y坐标
        double suckerBottom_mm = partGridDataJson.getDoubleValue("suckerPutBottom");

        //基于工件左上角端拾器左侧网格列号
        int suckerLeft = (int) Math.floor(suckerLeft_mm / part_interval);
        //基于工件左上角端拾器右侧网格列号
        int suckerRight = (int) Math.ceil(suckerRight_mm / part_interval);
        //基于工件左上角端拾器上侧网格行号
        int suckerTop = (int) Math.floor(suckerTop_mm / part_interval);
        //基于工件左上角端拾器下侧网格行号
        int suckerBottom = (int) Math.ceil(suckerBottom_mm / part_interval);

        //②　端拾器超出工件边缘上方网格数partEdgeReachTop = 基于工件左上角端拾器上侧网格行号 * -1（端拾器超出工件上方为负值）。
        int partEdgeReachTop = suckerTop * -1;
        //③　端拾器超出工件边缘下方网格数partEdgeReachBottom = 基于工件左上角端拾器下侧网格行号 - areaRows。
        int partEdgeReachBottom = suckerBottom - areaRows;
        //④　端拾器超出工件边缘左侧网格数partEdgeReachLeft = 基于工件左上角端拾器左侧网格列号 * -1（端拾器超出工件左侧为负值）。
        int partEdgeReachLeft = suckerLeft * -1;
        //⑤　端拾器超出工件边缘右侧网格数partEdgeReachRight = 基于工件左上角端拾器右侧网格列号 - areaCols。
        int partEdgeReachRight = suckerRight - areaCols;

        //(4)获取端拾器中心点基于工件左上角的网格数。
        //①　通过入参“某一角度的工件网格占用情况”获取
        // “端拾器1基于工件左上角的放置点坐标X”（putX）、“端拾器1基于工件左上角的放置点坐标Y”（putY）、
        // “端拾器2基于工件左上角的放置点坐标X”（putX2）、“端拾器2基于工件左上角的放置点坐标Y”（putY2）属性值。
        double putX = partGridDataJson.getDoubleValue("putX");
        double putY = partGridDataJson.getDoubleValue("putY");
        double putX2 = partGridDataJson.getDoubleValue("putX2");
        double putY2 = partGridDataJson.getDoubleValue("putY2");
        //②　端拾器1基于工件左上角的放置点网格行号putRow1 = “端拾器1基于工件左上角的放置点坐标Y”（putY）/ 实物托盘工件间安全距离(向上取整)。
        int putRow1 = (int) Math.ceil(putY / part_interval);
        //③　端拾器1基于工件左上角的放置点网格列号putCol1 = “端拾器1基于工件左上角的放置点坐标X”（putX）/ 实物托盘工件间安全距离(向上取整)。
        int putCol1 = (int) Math.ceil(putX / part_interval);
        //④　端拾器2基于工件左上角的放置点网格行号putRow2 = “端拾器2基于工件左上角的放置点坐标Y”（putY2）/ 实物托盘工件间安全距离(向上取整)。
        int putRow2 = (int) Math.ceil(putY2 / part_interval);
        //⑤　端拾器2基于工件左上角的放置点网格列号putCol2 = “端拾器2基于工件左上角的放置点坐标X”（putX2）/ 实物托盘工件间安全距离(向上取整)。
        int putCol2 = (int) Math.ceil(putX2 / part_interval);
        //⑥　计算“端拾器中心点基于工件上方网格行号”partCenterReachTop。
        // 如果工件为双抓工件，partCenterReachTop为putRow1和putRow2较小的值，否则，partCenterReachTop为putRow1。
        int partCenterReachTop = putRow1 - 1;
        if (isDoubleGrab) {
            partCenterReachTop = Math.min(putRow1, putRow2) - 1;
        }
        //⑦　计算“端拾器中心点基于工件下方网格行号”partCenterReachBottom。如果工件为双抓工件，partCenterReachBottom=areaRows - max（putRow1，putRow2）+1，否则，partCenterReachBottom=areaRows - putRow1+1。
        int partCenterReachBottom = areaRows - putRow1 + 1;
        if (isDoubleGrab) {
            partCenterReachBottom = areaRows - Math.max(putRow1, putRow2) + 1;
        }
        //⑧　计算“端拾器中心点基于工件左侧网格列号”partCenterReachLeft。如果工件为双抓工件，partCenterReachLeft为putCol1 和putCol2 较小的值，否则，partCenterReachLeft为putCol1。
        int partCenterReachLeft = putCol1 - 1;
        if (isDoubleGrab) {
            partCenterReachLeft = Math.min(putCol1, putCol2) - 1;
        }
        //计算“端拾器中心点基于工件右侧网格列号”partCenterReachRight。如果工件为双抓工件，partCenterReachRight=areaCols - max（putCol1，putCol2）+1，否则，partCenterReachRight=areaRows - putCol1+1。
        int partCenterReachRight = areaCols - putCol1 + 1;
        if (isDoubleGrab) {
            partCenterReachRight = areaCols - Math.max(putCol1, putCol2) + 1;
        }

        //(7)获取托盘的“工件可放置坐标范围”。
        // 从入参“托盘行列网格集合”中获取“托盘上方在父托盘网格行号”、“托盘下方在父托盘网格行号”、“托盘左方在父托盘网格列号”、“托盘右方在父托盘网格列号”。
        int x_left_parent_pallet_col = StringUtils.getIntegerValue(rowAndColMap.get("x_left_parent_pallet_col"));
        int x_right_parent_pallet_col = StringUtils.getIntegerValue(rowAndColMap.get("x_right_parent_pallet_col"));
        int y_top_parent_pallet_row = StringUtils.getIntegerValue(rowAndColMap.get("y_top_parent_pallet_row"));
        int y_bottom_parent_pallet_row = StringUtils.getIntegerValue(rowAndColMap.get("y_bottom_parent_pallet_row"));
        String sub_pallet_no = StringUtils.getStringValue(rowAndColMap.get("sub_pallet_no"));

        //(5)通过端拾器边缘计算工件可使用的网格范围。
        //①　根据端拾器边缘计算的工件可使用左侧网格列号canUsePartEdgeReachLeft 。
        // 如果“端拾器边缘可达左侧x坐标”和“端拾器边缘可达右侧x坐标”都是0，赋值为入参托盘网格的“托盘左方在父托盘网格列号”；
        // 否则为端拾器边缘可达托盘左侧网格号edgeReachLeft + 端拾器超出工件边缘左侧网格数partEdgeReachLeft。
        int canUsePartEdgeReachLeft = edgeReachLeft + partEdgeReachLeft;
        if (edgeReachLeft_mm == 0 && edgeReachRight_mm == 0) {
            canUsePartEdgeReachLeft = x_left_parent_pallet_col;
        }
        //②　根据端拾器边缘计算的工件可使用右侧网格列号canUsePartEdgeReachRight。
        // 如果“端拾器边缘可达左侧x坐标”和“端拾器边缘可达右侧x坐标”都是0，赋值为入参托盘网格的“托盘右方在父托盘网格列号”；
        // 否则为端拾器边缘可达托盘右侧网格号edgeReachRight - 端拾器超出工件边缘右侧网格数partEdgeReachRight。
        int canUsePartEdgeReachRight = edgeReachRight - partEdgeReachRight;
        if (edgeReachLeft_mm == 0 && edgeReachRight_mm == 0) {
            canUsePartEdgeReachRight = x_right_parent_pallet_col;
        }
        //③　根据端拾器边缘计算的工件可使用上方网格行号canUsePartEdgeReachTop 。
        // 如果“端拾器边缘可达上方y坐标”和“端拾器边缘可达下方y坐标”都是0，赋值为入参托盘网格的“托盘上方在父托盘网格列号”；
        // 否则为端拾器边缘可达托盘上方网格号edgeReachTop + 端拾器超出工件边缘上方网格数partEdgeReachTop。
        int canUsePartEdgeReachTop = edgeReachTop + partEdgeReachTop;
        if (edgeReachTop_mm == 0 && edgeReachBottom_mm == 0) {
            canUsePartEdgeReachTop = y_top_parent_pallet_row;
        }
        //④　根据端拾器边缘计算的工件可使用下方网格号canUsePartEdgeReachBottom。
        // 如果“端拾器边缘可达上方y坐标”和“端拾器边缘可达下方y坐标”都是0，赋值为入参托盘网格的“托盘下方在父托盘网格列号”；
        // 否则为端拾器边缘可达托盘下方网格号edgeReachBottom - 端拾器超出工件边缘下方网格数partEdgeReachBottom。
        int canUsePartEdgeReachBottom = edgeReachBottom - partEdgeReachBottom;
        if (edgeReachTop_mm == 0 && edgeReachBottom_mm == 0) {
            canUsePartEdgeReachBottom = y_bottom_parent_pallet_row;
        }

        //(6)通过端拾器中心计算工件可使用的网格范围。
        //①　根据端拾器中心计算的工件可使用左侧网格号canUsePartCenterReachLeft。
        // 如果“端拾器中心点可达左侧x坐标”和“端拾器中心点可达右侧x坐标”都是0，赋值为入参托盘网格的“托盘左方在父托盘网格列号”；
        // 否则为端拾器中心可达托盘左侧网格号centerReachLeft - 端拾器中心点基于工件左侧网格数partCenterReachLeft。
        int canUsePartCenterReachLeft = centerReachLeft - partCenterReachLeft + 1 - useSafeDistanceGrids;
        if (centerReachLeft_mm == 0 && centerReachRight_mm == 0) {
            canUsePartCenterReachLeft = x_left_parent_pallet_col;
        }
        //②　根据端拾器中心计算的工件可使用右侧网格号canUsePartCenterReachRigh。
        // 如果“端拾器中心点可达左侧x坐标”和“端拾器中心点可达右侧x坐标”都是0，赋值为入参托盘网格的“托盘右方在父托盘网格列号”；
        // 否则为端拾器中心可达托盘右侧网格号centerReachRight + 端拾器超出工件边缘右侧网格数partCenterReachRight。
        int canUsePartCenterReachRight = centerReachRight + partCenterReachRight - 1 + useSafeDistanceGrids;
        if (centerReachLeft_mm == 0 && centerReachRight_mm == 0) {
            canUsePartCenterReachRight = x_right_parent_pallet_col;
        }
        //③　根据端拾器中心计算的工件可使用上方网格号canUsePartCenterReachTop。
        // 如果“端拾器中心点可达上方y坐标”和“端拾器中心点可达下方y坐标”都是0，赋值为入参托盘网格的“托盘上方在父托盘网格列号”；
        // 否则为端拾器中心可达托盘上方网格号centerReachTop - 端拾器超出工件边缘上方网格数partCenterReachTop。
        int canUsePartCenterReachTop = centerReachTop - partCenterReachTop + 1 - useSafeDistanceGrids;
        if (centerReachTop_mm == 0 && centerReachBottom_mm == 0) {
            canUsePartCenterReachTop = y_top_parent_pallet_row;
        }
        //④　根据端拾器中心计算的工件可使用下方网格号canUsePartCenterReachBottom。
        // 如果“端拾器中心点可达上方y坐标”和“端拾器中心点可达下方y坐标”都是0，赋值为入参托盘网格的“托盘下方在父托盘网格列号”；
        // 否则为端拾器中心可达托盘下方网格号centerReachBottom + 端拾器超出工件边缘下方网格数partCenterReachBottom。
        int canUsePartCenterReachBottom = centerReachBottom + partCenterReachBottom - 1 + useSafeDistanceGrids;
        if (centerReachTop_mm == 0 && centerReachBottom_mm == 0) {
            canUsePartCenterReachBottom = y_bottom_parent_pallet_row;
        }

        //(8)获取工件真实可使用的网格范围。
        //①　工件可使用左侧网格号canUsePartLeft = “根据端拾器边缘计算的工件可使用左侧网格号”canUsePartEdgeReachLeft、
        // “根据端拾器中心计算的工件可使用左侧网格号”canUsePartCenterReachLeft和“托盘左方在父托盘网格列号”三个值中的最大值。
        int canUsePartLeft = Math.max(canUsePartEdgeReachLeft, Math.max(canUsePartCenterReachLeft, x_left_parent_pallet_col));
        //②　工件可使用右侧网格号canUsePartRight = “根据端拾器边缘计算的工件可使用右侧网格号”canUsePartEdgeReachRight、
        // “根据端拾器中心计算的工件可使用右侧网格号”canUsePartCenterReachRight和“托盘右方在父托盘网格列号”三个值中的最小值。
        int canUsePartRight = Math.min(canUsePartEdgeReachRight, Math.min(canUsePartCenterReachRight, x_right_parent_pallet_col));
        //③　工件可使用上方网格号canUsePartTop = “根据端拾器边缘计算的工件可使用上方网格号”canUsePartEdgeReachTop、
        // “根据端拾器中心计算的工件可使用上方网格号”canUsePartCenterReachTop和“托盘上方在父托盘网格行号”三个值中的最大值。
        int canUsePartTop = Math.max(canUsePartEdgeReachTop, Math.max(canUsePartCenterReachTop, y_top_parent_pallet_row));
        //④　工件可使用下方网格号canUsePartBottom = “根据端拾器边缘计算的工件可使用下方网格号”canUsePartEdgeReachBottom、
        // “根据端拾器中心计算的工件可使用下方网格号”canUsePartCenterReachBottom和“托盘下方在父托盘网格列号”三个值中的最小值。
        int canUsePartBottom = Math.min(canUsePartEdgeReachBottom, Math.min(canUsePartCenterReachBottom, y_bottom_parent_pallet_row));

        //(9)将“工件可使用左侧网格号”canUsePartLeft、
        // “工件可使用右侧网格号”canUsePartRight、
        // “工件可使用上方网格号”canUsePartTop和
        // “工件可使用下方网格号”canUsePartBottom四个值添加到map中（key为变量名称，value为对应变量值），返回map。
        result.put("x_left_parent_pallet_col", canUsePartLeft);
        result.put("x_right_parent_pallet_col", canUsePartRight);
        result.put("y_top_parent_pallet_row", canUsePartTop);
        result.put("y_bottom_parent_pallet_row", canUsePartBottom);
        if (StringUtils.isNotEmpty(sub_pallet_no)) {
            result.put("sub_pallet_no", sub_pallet_no);
        }

        return result;
    }

    /**
     *判断是否找到可用位置
     * @param palletPostStackPart
     * @return  true表示已找到，false表示未找到
     */
    public boolean determineNoAvailablePallet(PalletPostStackPart palletPostStackPart){
    //    如果入参“托盘已码放工件信息实体”不是空，执行以下逻辑：
        if (palletPostStackPart !=null){
        //    获取“查找托盘位置结果集合”。从入参“托盘已码放工件信息实体”中获取“查找托盘位置结果集合”。
            Map<String, FindPalletPositionResultEnum> findResultMap = palletPostStackPart.getFindResultMap();
            if (findResultMap == null || findResultMap.size()==0){
                return true;
            }
        //    如果“查找托盘位置结果集合”为空或者集合中存在值为0的数据，返回true。
            Iterator<Map.Entry<String, FindPalletPositionResultEnum>> iterator = findResultMap.entrySet().iterator();
            while (iterator.hasNext()){
                Map.Entry<String, FindPalletPositionResultEnum> entry = iterator.next();
                if (entry.getValue() == FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION){
                    return true;
                }
            }

        }
        return false;
    }
    /**
     * 判断是否需要更换托盘
     * @param palletPostStackPart
     * @return  true表示需要更换托盘，false表示不需要更换托盘
     */
    public boolean isNeedChangePallet(PalletPostStackPart palletPostStackPart,Station stationByNo){

        if (palletPostStackPart ==null){
            return true;
        }
        int carryAwayStrategy = stationByNo.getCarryAwayStrategy();//拉走托盘策略
        //定义变量是否需要更换托盘
        boolean isNeedChangePallet = false;
        if (palletPostStackPart !=null){
            Map<String, FindPalletPositionResultEnum> findResultMap = palletPostStackPart.getFindResultMap();
            if(findResultMap != null && findResultMap.size() > 0){
                //遍历“查找托盘位置结果集合”
                Iterator<Map.Entry<String, FindPalletPositionResultEnum>> iterator = findResultMap.entrySet().iterator();
                while (iterator.hasNext()){
                    Map.Entry<String, FindPalletPositionResultEnum> entry = iterator.next();
                    if (entry.getValue() == FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION){
                        //如果在托盘中找到工件位置，设置变量是否需要更换托盘为false，结束循环
                        isNeedChangePallet = false;
                        break;
                    }else if (entry.getValue() != FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET
                            && entry.getValue() != FindPalletPositionResultEnum.PART_SUCKER_SIZE_OVER_PALLET
                            && entry.getValue() != FindPalletPositionResultEnum.NOT_EXIST_PALLET
                            && entry.getValue() != FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR){
                        //如果“查找托盘位置结果”不为"工件尺寸大于托盘"和"工件与端拾器尺寸大于托盘"，设置变量是否需要更换托盘为true
                        isNeedChangePallet = true;
                    }
                    if (entry.getValue() == FindPalletPositionResultEnum.NOT_EXIST_PALLET && (carryAwayStrategy ==4 || carryAwayStrategy==5) ){
                        isNeedChangePallet = true;
                    }
                }
            }
        }
        return isNeedChangePallet;
    }


    /**
     * 获得“分拣系统返回钢板的工件信息的数据接口”中“是否分拣”属性
     * @param findResultMap
     * @param stationNo3
     * @param is_pulling    是否找到更换的托盘 true 找到更换托盘/false 未找到更换托盘(也可以表示为无可用托盘不拉走托盘)
     * @return
     */
    public int getIsSort( Map<String, FindPalletPositionResultEnum> findResultMap,Station stationNo3){
//    public int getIsSort( Map<String, FindPalletPositionResultEnum> findResultMap,Station stationNo3,boolean is_pulling){

    //    一、声明变量“是否分拣”int is_sort，默认为1。
        int is_sort = 1;
    //    二、获取系统参数“无可用托盘是否跳过工件”。
    //     String notPalletIsSort = stationService.getParam("not_pallet_is_sort");
        //获取无可用托盘位置是否跳过工件
        int skipPartWhenNoPallet = stationNo3.getSkipPartWhenNoPallet();
        //    三、如果“查找托盘位置结果集合”为空，直接返回变量“是否分拣”。
        if (null == findResultMap || findResultMap.size() == 0){
            return is_sort;
        }

//
//        boolean is_exist_not_pallet = false;//是否存在“没有就绪的可用托盘“
//        // int equal3Num = 0;
//
//    //    三、如果“查找托盘位置结果集合”中包含0（找到可用位置），“是否分拣”设置为1并返回。
//        Iterator<Map.Entry<String, FindPalletPositionResultEnum>> iterator = findResultMap.entrySet().iterator();
//        while (iterator.hasNext()){
//            Map.Entry<String, FindPalletPositionResultEnum> entry = iterator.next();
//            if (entry.getValue() == FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION){
//                return is_sort;
//            }
//            // if (entry.getValue() == FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET){
//            //     equal3Num++;
//            // }
//            if (entry.getValue() == FindPalletPositionResultEnum.NOT_EXIST_PALLET){
//                is_exist_not_pallet = true;
//            }
//        }

        //（一）如果“查找托盘位置结果集合”中全是3（工件尺寸大于托盘），“是否分拣”设置为2并返回。

        if (stationNo3.getStationTypeL1() == Global.stationType_1201 && skipPartWhenNoPallet==1){
            is_sort = 0;
            return is_sort;
        }


        //获取三级工位下的所有启用的托盘位置
        List<PalletPosition> palletPositionList = palletPositionService.getPalletPositionListByStationNo(stationNo3.getStationNo());
        int failedQty = 0;
        for(Map.Entry<String, FindPalletPositionResultEnum> entry : findResultMap.entrySet()){
            if (entry.getValue() == FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET){
                failedQty++;
                continue;
            }
            if (entry.getValue() == FindPalletPositionResultEnum.PART_SUCKER_SIZE_OVER_PALLET){
                failedQty++;
                continue;
            }
            if (entry.getValue() == FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR){
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id",entry.getKey());
                if(palletBasic == null){
                    continue;
                }
                if (palletBasic.getPre_qty() > 0) {
                    continue;
                }
                failedQty++;
            }
        }

        if(skipPartWhenNoPallet==1 && failedQty == palletPositionList.size()){
            is_sort = 0;
            return is_sort;
        }
//
//        //如果无可用托盘不拉走托盘并且无可用托盘是否跳过工件为1（是） 并且是否存在“没有就绪的可用托盘“为false
//        if (!is_pulling && skipPartWhenNoPallet==1 && !is_exist_not_pallet){
//            is_sort = 0;
//            return is_sort;
//        }

        return is_sort;
    }


}

