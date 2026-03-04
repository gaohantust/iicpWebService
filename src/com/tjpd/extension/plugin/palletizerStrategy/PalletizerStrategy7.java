package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 8.11.单型号单摞居中码盘实现类
 * */
@Service
public class PalletizerStrategy7 {

    protected final static Logger log = LoggerFactory.getLogger(PalletizerStrategy6.class);
    private LogService logService = new LogService();

    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private RedisService redisService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletPositionService palletPositionService;
    /**
     * 8.6.1.执行码盘策略
     * @param requestId 请求id：String requestId
     * @param standardParts 标准工件实体（从链板线或传送带抓取工件码盘必填）：StandardPart standardPart
     * @param station3s 托盘所属三级工位列表：List<Station> station3s
     * @param casingPart 钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）：CasingPart casingPart
     * @param predistributionOrVirtualPalletPartId 预分配工件实时表或虚拟托盘工件表id：String predistributionOrVirtualPalletPartId
     * @param isVerifyCanStack 是否验证可码放：boolean isVerifyCanStack
     * @param planCategoryFlag 码盘规划分类：int planCategoryFlag，可传入的值包括：
     *                                      1：向同工件型号托盘规划已有位置（同型号、未满垛）
     *                                      2：向同工件型号托盘规划新位置（同型号、已满垛）
     *                                      3：向同工件流向托盘规划新位置（无同型号工件）
     *                                      4：向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）
     *                                      5：向非混码空托盘规划新位置
     *                                      6：向混码托盘规划新位置
     * @param palletBasic 托盘基础信息：PalletBasic palletBasic
     *
     * @return PalletPostStackPart 托盘已码放工件信息表实体（在实体中新加“是否第一次使用”属性，不映射到数据库）：PalletPostStackPart
     * */
    public PalletPostStackPart execute(String requestId,
                                       StandardParts standardParts,
                                       List<Station> station3s,
                                       CasingPart casingPart,
                                       String predistributionOrVirtualPalletPartId,
                                       boolean isVerifyCanStack ,
                                       int planCategoryFlag,
                                       PalletBasic palletBasic, String request_log_id){
        //（1）定义变量“托盘已码放工件信息表实体”PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart =  new PalletPostStackPart();
        //（2）如果入参“码盘规划分类”
        // 不为“1向同工件型号托盘规划已有位置（同型号、未满垛）”和“5向非混码空托盘规划新位置”，
        // 直接返回变量“托盘已码放工件信息表实体”（当前为null），结束处理。
        if (!(planCategoryFlag == 1 || planCategoryFlag == 5)){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(),FindPalletPositionResultEnum.PALLET_WITHOUT_PART_MODEL);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        //（3）取得“当前托盘所属三级工位实体列表”List<Station>。调用“获取当前托盘所属三级工位实体列表”方法。
        List<Station> station3sList = palletizerStrategy1.getStation3s(station3s, palletBasic);

        //（4）遍历“当前托盘所属三级工位实体列表”List<Station>，对于每一个“三级工位实体”：
        for (Station station : station3sList) {
            //①　如果入参“码盘规划分类”为“1向同工件型号托盘规划已有位置（同型号、未满垛）”，调用“返回托盘已有位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            if (planCategoryFlag == 1) {
                palletPostStackPart = palletizerStrategy4.getExistingPositionInPallet(standardParts, palletBasic,
                        station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId, null);
            }
            //②　如果入参“码盘规划分类”为“5向非混码空托盘规划新位置”，调用“返回单型号单摞居中码盘托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            if (planCategoryFlag == 5) {
                palletPostStackPart = getSinglePieNewPositionInPallet(standardParts, palletBasic, station, casingPart,
                        predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
            }
            //③　如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
            if(palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())){
                return palletPostStackPart;
            }
        }
        //（5）返回为空的变量“托盘已码放工件信息表实体”。
        Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
        findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
        palletPostStackPart.setFindResultMap(findResultMap);
        return palletPostStackPart;
    }

    /**
     * 8.11.2.返回单型号单摞居中码盘托盘新位置
     *
     * */
    public PalletPostStackPart getSinglePieNewPositionInPallet(StandardParts standardPart, PalletBasic palletBasic,
                                                               Station stationNo3, CasingPart casingPart,
                                                               String predistributionOrVirtualBasicsId,
                                                               boolean isVerifyCanStack, String requestId,String request_log_id){

        String stationNoL1 = stationNo3.getStationNoL1();
        String msg = "";
        String msgHeader = "【单型号单摞居中码盘】";
        if(8 == palletBasic.getPallet_strategy()){
            msgHeader = "【单型号单摞左上角码盘】";
        }
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();

        //（1）定义变量“托盘已码放工件信息实体”，默认值为null
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();

        //（2）获取托盘类型实体。根据入参“托盘基础信息实体”的托盘类型ID从“托盘类型表”查询。
        PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());

        //（3）判断托盘是否超重。
        // 通过入参“托盘基础信息实体”获取托盘已码放重量，通过入参“标准工件实体”获取工件重量，通过“托盘类型实体”获取托盘最大码放重量。
        // 如果“工件重量”加上“托盘已码放重量”大于“托盘最大码放重量”，返回null，结束处理。
        double palletizedWeigth = palletBasic.getPalletized_weight();
        double maxPalletWeight = palletType.getMax_weight();
        double partWeight = standardPart.getPart_weight();
        if(maxPalletWeight>0 && partWeight + palletizedWeigth > maxPalletWeight){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.OVER_WEIGHT);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        //（4）调用“判断是否请求同一工件位置”方法，如果返回值不是null，直接返回该值。
        palletPostStackPart = palletizerStrategySub.estimateExistingPosition(requestId, stationNo3.getStationNoL1());
        if (palletPostStackPart != null) {
            return palletPostStackPart;
        }

        palletPostStackPart = new PalletPostStackPart();

        //（5）获取安全距离。通过入参“托盘基础信息”获取。
        int palletSafeDistanceGrids = palletBasic.getPart_interval();

        //（6）如果“工件长+2*安全距离”大于托盘长或者“工件宽+2*安全距离”大于托盘宽，表示工件尺寸大于托盘尺寸，
        // 实例化变量“托盘已码放工件信息实体”，将“是否分拣”属性赋值为2（工件尺寸超出托盘，无法分拣），返回变量“托盘已码放工件信息实体”，结束处理。
        Double palletBorderHeight = palletType.getHeight();
        double palletLength = palletType.getLength();//托盘长度
        double palletWidth = palletType.getWidth();//托盘宽度
        double partLength = standardPart.getPart_length();//工件长
        double partWidth = standardPart.getPart_width();//工件宽

        if((partLength + 2 * palletSafeDistanceGrids) > palletLength || (partWidth + 2 * palletSafeDistanceGrids) > palletWidth){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET);
            palletPostStackPart.setFindResultMap(findResultMap);
            palletPostStackPart.setIs_sort(2);
            return palletPostStackPart;
        }

        //（7）获取放置工件方式put_part_type。从入参“托盘基础信息实体”获取。
        int putWay = palletBasic.getPut_part_type();

        //（8）获取工件安全距离网格数safeDistanceGridNums。该值等于入参“托盘基础信息实体”的“工件间安全距离”属性与“系统参数工件间安全距离”的比值。
        int partInterval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));
        int useSafeDistanceGrids = palletSafeDistanceGrids/partInterval;

        //（9）获取工件安全距离网格等级safeDistanceGrids。如果“工件安全距离网格数”大于等于2，“工件安全距离网格等级”为2，否则“工件安全距离网格等级”为1。
        int safeDistanceGrids = useSafeDistanceGrids>=2 ? 2 : useSafeDistanceGrids;

        //（10）获取工件网格占用情况。调用“调取缓存数据通用方法”中getPartGridData方法获取。
        //①　参数说明：
        //工件型号（partModel）等于入参标准工件实体的工件型号；
        //安全距离网格等级（safeDistanceGrids）；
        //使用端拾器的组合主键（includeSuckerPK）等于一级工位编号；
        String includeSuckerPK="";
        if(stationNo3.getIsSortingType()){
            int sort_number = casingPart.getSort_number();
            String casing_id = casingPart.getCasing_id();
            Casings casings = casingService.findByID(casing_id);
            String casing_model = casings.getCasing_model();
            includeSuckerPK = casing_model + "," + sort_number + "," + stationNo3.getStationNoL1();
        }else{
            includeSuckerPK = stationNo3.getStationNoL1();
        }
        //磁吸安全距离网格等级（suckerSafeDistanceGrids）：如果前面步骤获取的“托盘放置方式”等于3按当前垛高度放置工件，“磁吸安全距离网格等级”等于“安全距离网格等级”；否则，“磁吸安全距离网格等级”等于0。
        int suckerSafeDistanceGrids = 0;
        if(3 == putWay){
            suckerSafeDistanceGrids = safeDistanceGrids;
        }

        String partModel = standardPart.getPart_model();

        JSONObject partGridData = palletBasicService.getPartGridData(partModel, safeDistanceGrids, includeSuckerPK, suckerSafeDistanceGrids, stationNoL1);
        //②　如果获取工件网格占用情况失败。定义变量“托盘已码放工件信息实体”，“工件位置号”属性赋值为0，返回变量“托盘已码放工件信息实体”，结束处理。
        if (partGridData == null || partGridData.isEmpty()) {
            msg = msgHeader + "调用【返回工件占用网格情况】数据接口获取数据失败，返回数据为空";
            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(partGridData),keyFieldsMap));
            palletPostStackPart.setPart_position_no(0);
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        Integer code = partGridData.getInteger("code");
        if (code != 0) {
            msg = msgHeader + "调用【返回工件占用网格情况】数据接口获取数据失败," + partGridData.getString("message");
            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(partGridData),keyFieldsMap));
            palletPostStackPart.setPart_position_no(0);
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        msg = msgHeader + "调用【返回工件网格情况】数据接口获取数据";
        log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(partGridData),keyFieldsMap));

        //（11）获取托盘网格占用情况数组。调用“调取缓存数据通用方法”中getPalletGridData方法获取托盘网格占用情况。参数说明：托盘编号（palletNo）等于入参“托盘基础信息实体”的“托盘编号”属性。
        JSONObject palletGridData = casingService.getPalletGridData(palletBasic.getPallet_no(), stationNo3.getStationNoL1());

        //（12）如果获取托盘网格占用情况失败。定义变量“托盘已码放工件信息实体”，“工件位置号”属性赋值为0，返回变量“托盘已码放工件信息实体”，结束处理。
        if (palletGridData == null || palletGridData.size() <= 0) {
            msg = msgHeader + "调用【返回托盘网格占用情况】数据接口获取size为0";
            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(palletGridData), keyFieldsMap));
            palletPostStackPart = new PalletPostStackPart();
            palletPostStackPart.setPart_position_no(0);
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        msg = msgHeader + "调用【返回托盘网格情况】数据接口获取数据";
        log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(palletGridData),keyFieldsMap));

        //（13）获取工件0度的x方向和y方向补偿量（offsetX = 工件占用网格列数*工件间安全距离-工件横向长度，offsetY = 工件占用网格行数*工件间安全距离-工件纵向长度）。
        JSONArray placeParamsList = partGridData.getJSONArray("placeParams");
        JSONObject partGridDataJson = placeParamsList.getJSONObject(0);
        double partLandscape = partGridDataJson.getDouble("partLandscape");//工件横向长度
        double partPortrait = partGridDataJson.getDouble("partPortrait");//工件纵向长度

        //（14）获取“工件纵向跨区域数”areaRows、“工件横向跨区域数”areaCols、“工件第一个网格行号”firstGridRow、“工件第一个网格列号”firstGridColumn。
        int areaRows = partGridDataJson.getInteger("areaRows");
        int areaCols = partGridDataJson.getInteger("areaCols");
        int firstGridRow = partGridDataJson.getInteger("firstGridRow");
        int firstGridColumn = partGridDataJson.getInteger("firstGridColumn");

        //①　offsetX = 工件占用网格列数*工件间安全距离-工件横向长度;
        //②　offsetY = 工件占用网格行数*工件间安全距离-工件纵向长度;
        double offsetX = areaCols * partInterval - partLandscape;
        double offsetY = areaRows * partInterval - partPortrait;
        double sucker_max_height = palletBasic.getSucker_max_height();

        //（15）获取工件放置参数，从工件放置参数列表placeParamsList中获取第一条数据，如果数据“该工件放置角度的相关参数是否可用”为否，返回null。
        Boolean available = partGridDataJson.getBoolean("available");//该工件放置角度的相关参数是否可用
        if(!available){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        //（16）获取使用托盘的四角网格号。
        //①　托盘最小网格行号（palletTopRow） = 1；
        //②　托盘最大网格行号（palletBottomRow） = 托盘宽度/ 实物托盘工件间安全距离，向下取整；
        //③　托盘最小网格列号（palletLeftCol） = 1；
        //④　托盘最大网格列号（palletRightCol） =  托盘长度 / 实物托盘工件间安全距离，向下取整。
        int palletTopRow = 1;
        int palletBottomRow = (int) (palletWidth / partInterval);
        int palletLeftCol = 1;
        int palletRightCol = (int) (palletLength / partInterval);


        Map<String, Object> rowAndColMapOld = new HashMap<>();
        rowAndColMapOld.put("x_left_parent_pallet_col",palletLeftCol);
        rowAndColMapOld.put("x_right_parent_pallet_col",palletRightCol);
        rowAndColMapOld.put("y_top_parent_pallet_row",palletTopRow);
        rowAndColMapOld.put("y_bottom_parent_pallet_row",palletBottomRow);

        int[][] partGridDataByte = JSON.parseObject(JSON.toJSONString(partGridData.getJSONArray("gridData")), int[][].class);

        boolean isDoubleGrab = partGridData.getBoolean("isDoubleGrab");
        Map<String, Object> rowAndColMap = palletizerStrategySub.getRangeIntersection(stationNo3.getStationNo(),palletBasic,rowAndColMapOld,
                partInterval,partGridDataJson,partGridDataByte,isDoubleGrab,safeDistanceGrids,suckerSafeDistanceGrids);
        int canUsePalletLeftCol = StringUtils.getIntegerValue(rowAndColMap.get("x_left_parent_pallet_col"));
        int canUsePalletRightCol = StringUtils.getIntegerValue(rowAndColMap.get("x_right_parent_pallet_col"));
        int canUsePalletTopRow = StringUtils.getIntegerValue(rowAndColMap.get("y_top_parent_pallet_row"));
        int canUsePalletBottomRow = StringUtils.getIntegerValue(rowAndColMap.get("y_bottom_parent_pallet_row"));

        int[][] palletMatrix = JSON.parseObject(JSON.toJSONString(palletGridData.getJSONArray("gridData")), int[][].class);
        Map<Integer, Double> partHightMap = new HashMap<>();
        double partThickness = standardPart.getPart_thickness();

        //（17）定义变量“工件在托盘上第一个网格的行号”、“工件在托盘上第一个网格的列号”、“端拾器放置高度”，默认值为0。
        int partInPalletFirstGridRow = 0;
        int partInPalletFirstGridCol = 0;
        double suckerPutHeight = 0;

        //（18）计算工件在托盘上第一个网格的行号 = (palletBottomRow - palletTopRow + 1 - areaRows)/2 + palletTopRow。
        partInPalletFirstGridRow = (palletBottomRow - palletTopRow + 1 - areaRows) / 2  + palletTopRow;

        //（19）计算工件在托盘上第一个网格的列号 = (palletRightCol - palletLeftCol + 1- areaCols)/2 + palletLeftCol。
        partInPalletFirstGridCol = (palletRightCol - palletLeftCol + 1- areaCols) / 2  + palletLeftCol;
        if(8 == palletBasic.getPallet_strategy()){
            partInPalletFirstGridRow =  firstGridRow;
            partInPalletFirstGridCol =  firstGridColumn;
        }

        if(partInPalletFirstGridRow < canUsePalletTopRow || partInPalletFirstGridRow + areaRows > canUsePalletBottomRow
                || partInPalletFirstGridCol < canUsePalletLeftCol ||  partInPalletFirstGridCol + areaCols > canUsePalletRightCol){
            msg = msgHeader + "由于端拾器可达范围限制，托盘区域无法使用";
            log.error(logService.formatMap(msg, stationNoL1,keyFieldsMap));
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        //（21）获取“端拾器放置高度”。
        // 如果放置方式为1固定高度放置，“端拾器放置高度”为入参“托盘基础信息”实体的固定放置高度。
        // 否则调用“获取端拾器放置高度”方法获取端拾器放置高度，
        //      参数说明：托盘网格占用二维数组为“托盘的网格占用情况”的托盘网格占用二维数组，当前摞高度等于入参“标准工件实体”的工件厚度。
        PartInPallet partInPallet = null;
        if(1 == putWay){
            suckerPutHeight = palletBasic.getSucker_fixed_height();
        }else{
            partInPallet = palletizerStrategy4.getOverlapSet(palletMatrix, partGridDataByte, partInPalletFirstGridRow,
                    partInPalletFirstGridCol, firstGridRow, firstGridColumn, areaRows, areaCols,
                    partHightMap, putWay, palletBorderHeight, partThickness, null);
            suckerPutHeight = partInPallet.getSuckerPutHeight();
        }

        //（22）如果“端拾器放置高度”小于0，说明端拾器放置高度不可用，返回null。
        if(suckerPutHeight < 0 ){
            msg = msgHeader + "托盘区域无法使用，端拾器放置高度无法使用";
            log.debug(logService.formatMap(msg, stationNoL1,keyFieldsMap));
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), partInPallet.getFindResult());
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        //（23）获取“工件动态最大释放高度”，通过“托盘基础信息实体”获取。
        // 如果“工件动态最大释放高度”不为0并且当前工件释放高度（“端拾器放置高度”-“工件厚度”）大于“工件动态最大释放高度”，说明端拾器放置高度不可用，返回null。
        double suckerDynamicHeight = suckerPutHeight - partThickness;
        if (sucker_max_height != 0 && sucker_max_height < suckerDynamicHeight) {
            msg = msgHeader + "托盘区域无法使用，端拾器放置高度无法使用sucker_max_height < suckerDynamicHeight";
            log.debug(logService.formatMap(msg, stationNoL1,keyFieldsMap));
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), partInPallet.getFindResult());
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        //（24）获取托盘最大码放高度palletMaxHeight。通过“托盘类型实体”获取。
        double palletMaxHeight = palletType.getMax_height();

        //（25）如果“托盘最大码放高度”palletMaxHeight小于2倍的工件厚度，更新“托盘基础信息表”的“是否已满”字段为1是。
        PalletBasic palletBasicnew = new PalletBasic();
        BeanUtils.copyProperties(palletBasic,palletBasicnew);
        if(palletMaxHeight>0 && palletMaxHeight < 2 * partThickness){
            // palletBasicService.updateIsFull(palletBasic.getPallet_no(),1);
//            palletBasic.setIs_full(1);
            palletBasicnew.setIs_full(1);
        }

        //（26）准备托盘已码放工件信息表数据和预码放工件信息表数据。
        //①　定义变量“工件在托盘中的位置”List<Object> data，依次添加“工件在托盘上第一个网格的行号”、“工件在托盘上第一个网格的列号”“端拾器放置高度”、“工件跨行数”、“工件跨列数”、“是否分拣”。
        List<Object> dataList = new ArrayList<>();
        dataList.add(partInPalletFirstGridRow);
        dataList.add(partInPalletFirstGridCol);
        dataList.add(suckerPutHeight);
        dataList.add(areaRows);
        dataList.add(areaCols);
        dataList.add(1);
        //②　定义变量“工件码放坐标”List<Object> coordData 。
        List<Object> coordDataList = new ArrayList<>();
        //③　调用“准备更新预码放信息的输入参数”方法。
        msg = msgHeader + "开始准备更新预码放信息数据";
        log.debug(logService.formatMap(msg, stationNoL1,JSON.toJSONString(dataList),keyFieldsMap));
        PalletPosition palletPosition = palletPositionService.findByID(palletBasic.getPallet_position_id());
        palletizerStrategy4.prepareParamsForUpdatePreStackInfos(dataList,coordDataList,partGridDataJson,palletBasic,
                stationNo3,palletType,palletPosition,offsetX,offsetY,stationNoL1);
        msg = msgHeader + "完成准备更新预码放信息数据";
        log.debug(logService.formatMap(msg, stationNoL1,JSON.toJSONString(dataList)+JSON.toJSONString(coordDataList),keyFieldsMap));

        //（27）调用“更新预码放信息相关表”方法，更新托盘已码放工件信息表数据和预码放工件信息表数据，该方法返回值为“托盘已码放工件信息实体”。
        msg = msgHeader + "开始更新预码放信息数据";
        log.debug(logService.formatMap(msg, stationNoL1,JSON.toJSONString(dataList)+JSON.toJSONString(coordDataList),keyFieldsMap));
        Object[] data = dataList.toArray();
        Object[] coordData = coordDataList.toArray();
        palletPostStackPart = palletizerStrategySub.updatePreStackInfo(standardPart, palletBasicnew, stationNo3.getStationNo(),
                casingPart, predistributionOrVirtualBasicsId, data, coordData, 0, requestId, "");
        msg = msgHeader + "完成更新预码放信息数据";
        log.debug(logService.formatMap(msg, stationNoL1,JSON.toJSONString(palletPostStackPart),keyFieldsMap));

        //（28）如果“托盘已码放工件信息实体”不为空并且“托盘已码放工件信息实体”的“工件位置号”为0，返回“托盘已码放工件信息实体”，结束处理。
        if(palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        //（29）将“托盘已码放工件信息实体”存储到redis中，key为Global.redis_partRequestId+requestId，redis缓存过期时间2分钟（每次使用时更新过期时间）。
        // redisService.set(Global.redis_partRequestId + requestId+"$$"+palletBasic.getPallet_position_id(), JSON.toJSON(palletPostStackPart).toString(), 1000 * 60 * 3);

        //（30）通过“托盘已码放工件信息实体”的ID获取“托盘预码放工件信息实体”，
        // 如果“托盘预码放工件信息实体”不为空，将“托盘预码放工件信息实体”存储到redis中，key为Global.redis_partPreStackPart+requestId，Redis过期时间设置为10秒。
        PalletPreStackPart palletPreStackPart = null;
        if(palletPostStackPart != null){
            palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());
            // if(palletPreStackPart != null){
            //     redisService.set(Global.redis_partPreStackPart + requestId+"$$"+palletBasic.getPallet_position_id(), JSON.toJSON(palletPreStackPart).toString(), 1000 * 60 * 3);
            // }
        }

        redisService.addPalletDataToRedis(requestId,palletBasic.getPallet_position_id(),palletPostStackPart,palletPreStackPart);
        log.debug(logService.formatMap(msgHeader + "--redis缓存数据--iicpWeb:part:RequestId:" + requestId, stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));

        //（31）返回托盘已码放工件信息实体。
        Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
        findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
        palletPostStackPart.setFindResultMap(findResultMap);
        return palletPostStackPart;
    }
}
