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
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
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
import lombok.val;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 8.6.单型号平铺平衡码盘实现类
 * */
@Service
public class PalletizerStrategy6 {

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
        //（2）如果入参“码盘规划分类”为
        //          “3向同工件流向托盘规划新位置（无同型号工件）”、
        //          “4向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）”、
        //          “6向混码托盘规划新位置”，
        // 直接返回变量“托盘已码放工件信息表实体”（当前为null），结束处理。
        if (planCategoryFlag == 3 || planCategoryFlag == 4 || planCategoryFlag == 6){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(),FindPalletPositionResultEnum.PALLET_WITHOUT_PART_MODEL);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        int minPreStackPartQty = -1;
        int minPreStackPartQtyPositionNo = -1;
        int maxPreStackPartQty = -1;
        //（3）如果入参“码盘规划分类”为“1向同工件型号托盘规划已有位置（同型号、未满垛）”：
        if(planCategoryFlag == 1){
            //①　取得“工件型号”。如果入参“标准工件实体”不为空，为“标准工件实体”的“工件型号”属性值；如果入参“钢板工件实体”不为空，为“钢板工件实体”的“工件型号”属性值。
            String partModel = null;
            if(standardParts != null){
                partModel = standardParts.getPart_model();
            }else if(casingPart != null){
                partModel = casingPart.getPart_model();
            }
            //②　取得该工件型号在该托盘中的“最小预码放工件数量”、“最小预码放工件数量的最小工件位置号”、“最大预码放工件数量”。

            //A.从“托盘已码放工件信息表”查询“预码放工件数量”、“工件位置号”。查询条件：“托盘基础信息表id”为入参“托盘基础信息”的id、“放置工件型号”为上一步取得的“工件型号”、“是否预码满”为否。排序规则：按“预码放工件数量”正序排序、按“工件位置号”正序排序。
            List<Map<String, Object>> preStackPartQtyList = palletPostStackPartService.getPreStackPartQty(palletBasic.getId(),partModel);
            //B.从上一步“查询结果列表”的第一条记录中取得“预码放工件数量”、“工件位置号”属性值赋给变量“最小预码放工件数量”和“最小预码放工件数量的最小工件位置号”。
            //C.从上一步“查询结果列表”的最后一条记录中取得“预码放工件数量”属性值赋给变量“最大预码放工件数量”。
            if(preStackPartQtyList != null && preStackPartQtyList.size() > 0){
                minPreStackPartQty = StringUtils.getIntegerValue(preStackPartQtyList.get(0).get("pre_palletized_qty"));
                minPreStackPartQtyPositionNo = StringUtils.getIntegerValue(preStackPartQtyList.get(0).get("part_position_no"));
                maxPreStackPartQty = StringUtils.getIntegerValue(preStackPartQtyList.get(preStackPartQtyList.size()-1).get("pre_palletized_qty"));
            }
        }
        //（4）取得“当前托盘所属三级工位实体列表”List<Station>。调用“获取当前托盘所属三级工位实体列表”方法。
        List<Station> station3sList = palletizerStrategy1.getStation3s(station3s, palletBasic);

        //（5）遍历“当前托盘所属三级工位实体列表”List<Station>，对于每一个“三级工位实体”：
        for (Station station : station3sList) {
            //①　如果入参“码盘规划分类”为“2向同工件型号托盘规划新位置（同型号、已满垛）”或“5向非混码空托盘规划新位置”，调用“返回单型号平铺平衡码盘托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            if (planCategoryFlag == 2 ||  planCategoryFlag == 5) {
                palletPostStackPart = getSingleModelNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
            }
            if(palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())){
                return palletPostStackPart;
            }
            //②　如果入参“码盘规划分类”为“1向同工件型号托盘规划已有位置（同型号、未满垛）”：
            if (planCategoryFlag == 1) {
                //A.如果变量“最大预码放工件数量”等于1（只有一层）：先调用“返回单型号平铺平衡码盘托盘新位置”方法，将方法返回值赋给变量“托盘已码放工件信息表实体”；如果变量“托盘已码放工件信息表实体”不为空并且该实体的ID属性也不为空，直接返回该变量并结束处理。
                if(maxPreStackPartQty == 1){
                    palletPostStackPart = getSingleModelNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
                    if(palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())){
                        return palletPostStackPart;
                    }
                }
                //B.调用“返回托盘已有位置”方法【工件位置号传变量“最小预码放工件数量的最小工件位置号”】，将方法返回值赋给变量“托盘已码放工件信息表实体”。
                palletPostStackPart = palletizerStrategy4.getExistingPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId, minPreStackPartQtyPositionNo);
            }
        }
        //（6）返回变量“托盘已码放工件信息表实体”。
        return palletPostStackPart;
    }

    /**
     *当放置方式为“2凌空计算最小高度放置工件”时，不处理“放置高度”大于“端拾器动态最大释放高度”的情况，默认“端拾器动态最大释放高度”满足“放置高度”。
     *
     * */
    public PalletPostStackPart getSingleModelNewPositionInPallet(StandardParts standardPart, PalletBasic palletBasic,
                                                                 Station stationNo3, CasingPart casingPart,
                                                                 String predistributionOrVirtualBasicsId,
                                                                 boolean isVerifyCanStack, String requestId,String request_log_id){

        String stationNoL1 = stationNo3.getStationNoL1();
        String msg = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();

        //（1）定义变量“托盘已码放工件信息实体”，默认值为null
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();

        //（2）获取托盘类型实体。根据入参“托盘基础信息实体”的托盘类型ID从“托盘类型表”查询。
        PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());

        //限制重量
        double palletizedWeigth = palletBasic.getPalletized_weight();
        double maxPalletWeight = palletType.getMax_weight();
        double partWeight = standardPart.getPart_weight();
        if(maxPalletWeight>0 && partWeight + palletizedWeigth > maxPalletWeight){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.OVER_WEIGHT);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        //调用“判断是否请求同一工件位置”方法，如果返回值不是null，直接返回该值。
        palletPostStackPart = palletizerStrategySub.estimateExistingPosition(requestId, stationNo3.getStationNoL1());
        if (palletPostStackPart != null) {
            return palletPostStackPart;
        }else {
            palletPostStackPart = new PalletPostStackPart();
        }

        //（3）获取安全距离。通过入参“托盘基础信息”获取。
        int palletSafeDistanceGrids = palletBasic.getPart_interval();

        //（4）如果“工件长+2*安全距离”大于托盘长或者“工件宽+2*安全距离”大于托盘宽，表示工件尺寸大于托盘尺寸，
        // 实例化变量“托盘已码放工件信息实体”，将“是否分拣”属性赋值为2（工件尺寸超出托盘，无法分拣），
        // 返回变量“托盘已码放工件信息实体”，结束处理。
        double palletBorderHeight = palletType.getHeight();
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

        //（5）计算托盘划分行数。如果“工件宽+2*安全距离”大于托盘宽度的1/2，则托盘划分行数为1，否则为2。
        int palletUseRow = (partWidth + 2 * palletSafeDistanceGrids) > (palletWidth/2) ? 1 : 2;
        //（6）计算托盘划分列数。如果“工件长+2*安全距离”大于托盘长度的1/2，则托盘划分行数为1，否则为2。
        int palletUseCols = (partLength + 2 * palletSafeDistanceGrids) > (palletLength/2) ? 1 : 2;

        //（7）获取托盘预码放最大工件位置号partPositionNo，托盘预码放摞数partPieQty。
        //①　通过“托盘预码放工件信息表”查询“工件位置号”列表，
        // 查询条件：“托盘基础信息表ID”为入参“托盘基础信息实体”的ID，
        // 排序条件：按照“工件位置号”倒序排序。
        // (使用已有方法，排序为“工件位置号”正序排序)
        String partModel = standardPart.getPart_model();
        double partThickness = standardPart.getPart_thickness();
        List<Map<String, Object>> preStackPartQtyList = palletPostStackPartService.getPreStackPartQty(palletBasic.getId(),partModel);

        Map<Integer, Double> partHightMap = new HashMap<>();

        //②　如果查询结果为空，“托盘预码放最大工件位置号”赋值为0，
        // “托盘预码放摞数”赋值为0，
        // 否则赋值为查询结果的第一条数据的“工件位置号”，
        // “托盘预码放摞数”赋值为“工件位置号”列表的数据条数。
        // (使用已有方法，排序为“工件位置号”正序排序，所以获取最后一条)
        int preStackPartPieQty = 0;//托盘预码放摞数
        int maxPreStackPartQtyPositionNo = 0;//托盘预码放最大工件位置号
        if(preStackPartQtyList != null && preStackPartQtyList.size() > 0){
            preStackPartPieQty = preStackPartQtyList.size();
            maxPreStackPartQtyPositionNo = StringUtils.getIntegerValue(preStackPartQtyList.get(preStackPartPieQty-1).get("part_position_no"));
            for(Map<String, Object> map : preStackPartQtyList){
                int partPositionNo =  StringUtils.getIntegerValue(map.get("part_position_no"));
                partHightMap.put(partPositionNo,partThickness);

            }
        }

        //（10）获取放置工件方式put_part_type。从入参“托盘基础信息实体”获取。
        int putWay = palletBasic.getPut_part_type();

        //（11）获取工件安全距离网格数safeDistanceGridNums。该值等于入参“托盘基础信息实体”的“工件间安全距离”属性与“系统参数工件间安全距离”的比值。
        int partInterval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));
        int useSafeDistanceGrids = palletSafeDistanceGrids/partInterval;

        //（12）获取工件安全距离网格等级safeDistanceGrids，如果“工件安全距离网格数”大于等于2，“工件安全距离网格等级”为2，否则为1。
        int safeDistanceGrids = useSafeDistanceGrids>=2 ? 2 : useSafeDistanceGrids;
        //（13）获取工件网格占用情况。调用“调取缓存数据通用方法”中getPartGridData方法获取。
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
        //磁吸安全距离网格等级（suckerSafeDistanceGrids）：如果前面步骤获取的“托盘放置方式”等于3按当前垛高度放置工件，“磁吸安全距离网格等级”等于“安全距离网格等级”；否则，“磁吸安全距离网格等级”等于0。
        int suckerSafeDistanceGrids = 0;
        if(3 == putWay){
            suckerSafeDistanceGrids = safeDistanceGrids;
        }

        JSONObject partGridData = palletBasicService.getPartGridData(partModel, safeDistanceGrids, includeSuckerPK, suckerSafeDistanceGrids, stationNoL1);
        //②　如果获取工件网格占用情况失败。定义变量“托盘已码放工件信息实体”，“工件位置号”属性赋值为0，返回变量“托盘已码放工件信息实体”，结束处理。
        if (partGridData == null || partGridData.isEmpty()) {
            msg = "【单型号平铺平衡码盘】调用【返回工件占用网格情况】数据接口获取数据失败，返回数据为空";
            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(partGridData),keyFieldsMap));
            palletPostStackPart.setPart_position_no(0);
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        Integer code = partGridData.getInteger("code");
        if (code != 0) {
            msg = "【单型号平铺平衡码盘】调用【返回工件占用网格情况】数据接口获取数据失败," + partGridData.getString("message");
            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(partGridData),keyFieldsMap));
            palletPostStackPart.setPart_position_no(0);
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        msg = "【单型号平铺平衡码盘】调用【返回工件网格情况】数据接口获取数据";
        log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(partGridData),keyFieldsMap));

        //（14）获取托盘网格占用情况数组。调用“调取缓存数据通用方法”中getPalletGridData方法获取托盘网格占用情况。参数说明：托盘编号（palletNo）等于入参“托盘基础信息实体”的“托盘编号”属性。
        JSONObject palletGridData = casingService.getPalletGridData(palletBasic.getPallet_no(), stationNo3.getStationNoL1());

        //（15）如果获取托盘网格占用情况失败。定义变量“托盘已码放工件信息实体”，“工件位置号”属性赋值为0，返回变量“托盘已码放工件信息实体”，结束处理。
        if (palletGridData == null || palletGridData.size() <= 0) {
            msg = "调用返回托盘网格占用情况size为0";
            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(palletGridData), keyFieldsMap));
            palletPostStackPart = new PalletPostStackPart();
            palletPostStackPart.setPart_position_no(0);
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        msg = "调用【返回托盘网格情况】数据接口获取数据";
        log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(palletGridData),keyFieldsMap));

        //（17）获取工件0度的x方向和y方向补偿量。
        JSONArray placeParamsList = partGridData.getJSONArray("placeParams");
        JSONObject partGridDataJson = placeParamsList.getJSONObject(0);
        double partLandscape = partGridDataJson.getDouble("partLandscape");//工件横向长度
        double partPortrait = partGridDataJson.getDouble("partPortrait");//工件纵向长度
        //（19）获取“工件纵向跨区域数”areaRows、“工件横向跨区域数”areaCols、“工件第一个网格行号”firstGridRow、“工件第一个网格列号”firstGridColumn。
        int areaRows = partGridDataJson.getInteger("areaRows");
        int areaCols = partGridDataJson.getInteger("areaCols");
        int firstGridRow = partGridDataJson.getInteger("firstGridRow");
        int firstGridColumn = partGridDataJson.getInteger("firstGridColumn");


        //①　offsetX = 工件占用网格列数*工件间安全距离-工件横向长度;
        //②　offsetY = 工件占用网格行数*工件间安全距离-工件纵向长度;
        double offsetX = areaCols * partInterval - partLandscape;
        double offsetY = areaRows * partInterval - partPortrait;
        double sucker_max_height = palletBasic.getSucker_max_height();

        //（18）获取工件放置参数，从工件放置参数列表placeParamsList中获取第一条数据，如果数据“该工件放置角度的相关参数是否可用”为否，返回null。
        Boolean available = partGridDataJson.getBoolean("available");//该工件放置角度的相关参数是否可用
        if(!available){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        int[][] partGridDataByte = JSON.parseObject(JSON.toJSONString(partGridData.getJSONArray("gridData")), int[][].class);
        //（16）获取使用托盘的四角网格号集合List<int[4]>。
        List<int[]> rowAndColList = new ArrayList<>();
        //①　父托盘最小网格行号 = 1；
        //②　父托盘最大网格行号 = 托盘宽度/ 实物托盘工件间安全距离，向下取整；
        //③　父托盘最小网格列号 = 1；
        //④　父托盘最大网格列号 =  托盘长度 / 实物托盘工件间安全距离，向下取整。

        int parentPalletMinRow = 1;
        int palletPalletMaxRow = (int) (palletWidth / partInterval);
        int parentPalletMinCol = 1;
        int palletPalletMaxCol = (int) (palletLength / partInterval);
        int partGridDataRow = partGridDataByte.length;
        int partGridDataCol = partGridDataByte[0].length;

        Map<String, Object> rowAndColMapOld = new HashMap<>();
        rowAndColMapOld.put("x_left_parent_pallet_col",parentPalletMinCol);
        rowAndColMapOld.put("x_right_parent_pallet_col",palletPalletMaxCol);
        rowAndColMapOld.put("y_top_parent_pallet_row",parentPalletMinRow);
        rowAndColMapOld.put("y_bottom_parent_pallet_row",palletPalletMaxRow);

        boolean isDoubleGrab = partGridData.getBoolean("isDoubleGrab");
        Map<String, Object> rowAndColMap = palletizerStrategySub.getRangeIntersection(stationNo3.getStationNo(),palletBasic,rowAndColMapOld,
                partInterval,partGridDataJson,partGridDataByte,isDoubleGrab,safeDistanceGrids,suckerSafeDistanceGrids);
        int canUseParentPalletMinCol = StringUtils.getIntegerValue(rowAndColMap.get("x_left_parent_pallet_col"));
        int canUsePalletPalletMaxCol = StringUtils.getIntegerValue(rowAndColMap.get("x_right_parent_pallet_col"));
        int canUseParentPalletMinRow = StringUtils.getIntegerValue(rowAndColMap.get("y_top_parent_pallet_row"));
        int canUsePalletPalletMaxRow = StringUtils.getIntegerValue(rowAndColMap.get("y_bottom_parent_pallet_row"));

        boolean isBySucker = false;//是否由于端拾器受限所见行数和列数

        while(true){
            boolean isComplete = true;
            try {
                int partInPalletFirstGridRowTemp = 0;
                int partInPalletFirstGridColTemp = 0;
                //⑤　计算托盘列步长网格数，为“父托盘最大网格列号/托盘划分列数”(向下取整)。
                //⑥　计算托盘行步长网格数，为“父托盘最大网格行号/托盘划分行数”(向下取整)。
                int palletRowStep = palletPalletMaxRow / palletUseRow;
                int palletColStep = palletPalletMaxCol / palletUseCols;

                //⑦　根据“托盘划分行数”遍历，遍历索引大于等于0，小于“托盘划分行数”，执行以下逻辑：
                rowLoop:
                for(int i=0;i<palletUseRow;i++){
                    //A.获取“使用托盘的最小网格行号”palletTopRow为“索引*托盘行步长网格数 + 1”。
                    int palletTopRow = i * palletRowStep + 1;
                    //B.获取“使用托盘的最大网格行号”palletBottomRow为“使用托盘的最小网格行号 - 1 + 托盘行步长网格数”。
                    int palletBottomRow = palletTopRow - 1 + palletRowStep;

                    int tempPartInPalletFirstGridRow = (palletBottomRow - palletTopRow + 1 - areaRows) / 2  + palletTopRow;
                    if(tempPartInPalletFirstGridRow < canUseParentPalletMinRow || tempPartInPalletFirstGridRow + areaRows > canUsePalletPalletMaxRow){
                        isBySucker = true;
                        rowAndColList.clear();
                        if(palletUseRow > 1){
                            palletUseRow = palletUseRow - 1;
                            isComplete = false;
                            if(palletUseRow < 1){
                                palletUseRow = 1;
                            }
                        }
                        break;
                    }

                    if(putWay == 3 && palletType.getHeight() > standardPart.getPart_thickness()){
                        //①　工件在托盘上第一个网格的行号 = (palletBottomRow - palletTopRow + 1 - areaRows)/2
                        partInPalletFirstGridRowTemp = (palletBottomRow - palletTopRow + 1 - areaRows) / 2 + 1;
                        if(partInPalletFirstGridRowTemp < firstGridRow || partInPalletFirstGridRowTemp + (partGridDataRow - firstGridRow) - 1 > palletBottomRow){
                            rowAndColList.clear();
                            if(palletUseRow > 1){
                                palletUseRow = palletUseRow - 1;
                                isComplete = false;
                                if(palletUseRow < 1){
                                    palletUseRow = 1;
                                }
                            }
                            break;
                        }
                    }
                    //C.根据“托盘划分列数”遍历，遍历索引大于等于0，小于“托盘划分列数”，执行以下逻辑：
                    for(int j=0;j<palletUseCols;j++){
                        //a.获取“使用托盘的最小网格列号”palletLeftCol为“索引*托盘列步长网格数 + 1”。
                        int palletLeftCol = j * palletColStep + 1;
                        //b.获取“使用托盘的最大网格列号”palletRightCol为“使用托盘的最小网格列号 - 1 + 托盘列步长网格数”。
                        int palletRightCol =palletLeftCol - 1 + palletColStep;

                        int tempPartInPalletFirstGridCol = (palletRightCol - palletLeftCol + 1- areaCols) / 2  + palletLeftCol;
                        if(tempPartInPalletFirstGridCol < canUseParentPalletMinCol || tempPartInPalletFirstGridCol + areaCols > canUsePalletPalletMaxCol){
                            isBySucker = true;
                            rowAndColList.clear();
                            if(palletUseCols > 1){
                                palletUseCols = palletUseCols - 1;
                                isComplete = false;
                                if(palletUseCols < 1){
                                    palletUseCols = 1;
                                }
                            }
                            break rowLoop;
                        }

                        if(putWay == 3 && palletType.getHeight() > standardPart.getPart_thickness()){
                            //②　工件在托盘上第一个网格的列号 = (palletRightCol - palletLeftCol + 1- areaCols)/2
                            partInPalletFirstGridColTemp = (palletRightCol - palletLeftCol + 1- areaCols) / 2  + 1;
                            if(partInPalletFirstGridColTemp < firstGridColumn || partInPalletFirstGridColTemp + (partGridDataCol - firstGridColumn) - 1 > palletRightCol){
                                rowAndColList.clear();
                                if(palletUseCols > 1){
                                    palletUseCols = palletUseCols - 1;
                                    isComplete = false;
                                    if(palletUseCols < 1){
                                        palletUseCols = 1;
                                    }
                                }
                                break rowLoop;
                            }
                        }
                        //c.定义变量“使用托盘的四角网格号”int[] rowAndColArray,赋值为“使用托盘的最小网格行号”、“使用托盘的最大网格行号”、“使用托盘的最小网格列号”、“使用托盘的最大网格列号”。
                        int[] rowAndColArray = new int[4];
                        rowAndColArray[0] = palletTopRow;
                        rowAndColArray[1] = palletBottomRow;
                        rowAndColArray[2] = palletLeftCol;
                        rowAndColArray[3] = palletRightCol;
                        //d.将“使用托盘的四角网格号”添加到“使用托盘的四角网格号集合”中。
                        rowAndColList.add(rowAndColArray);
                    }
                }
                if(isComplete){
                    break;
                }
            }catch (Exception e){
                break;
            }
        }
        if(rowAndColList.size() == 0){
            if(isBySucker){
                msg = "【单型号平铺平衡码盘】由于端拾器可达范围限制，托盘区域无法使用";
                log.error(logService.formatMap(msg, stationNoL1,keyFieldsMap));
                Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
                findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR);
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }else{
                //工件网格+磁吸网格撞框，返回工件尺寸大于托盘尺寸
                palletPostStackPart.setIs_sort(2);
                Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
                findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET);
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }
        }

        //（8）计算托盘可放置工件摞数，托盘可放置工件摞数 = “托盘划分行数”*“托盘划分列数”。
        int palletUsePieQty = palletUseRow * palletUseCols;

        //（9）如果“托盘预码放摞数”大于等于“托盘可放置工件摞数”（每层最多分配4个工件），返回null，无可用托盘。
        if(preStackPartPieQty >= palletUsePieQty){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        if(isBySucker){
            msg = "【单型号平铺平衡码盘】由于端拾器可达范围限制，使用托盘划分为"+palletUsePieQty+"区域";
            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(rowAndColList),keyFieldsMap));
        }else{
            msg = "【单型号平铺平衡码盘】使用托盘划分为"+palletUsePieQty+"区域";
            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(rowAndColList),keyFieldsMap));
        }

        //（20）定义变量“工件在托盘上第一个网格的行号”、“工件在托盘上第一个网格的列号”、“端拾器放置高度”。
        int partInPalletFirstGridRow = 0;
        int partInPalletFirstGridCol = 0;
        double suckerPutHeight = 0;
        int[][] palletMatrix = JSON.parseObject(JSON.toJSONString(palletGridData.getJSONArray("gridData")), int[][].class);

        //（21）循环获取托盘新位置。遍历“使用托盘的四角网格号集合”List<int[4]>，执行以下逻辑：
        rowAndColloop:
        for(int k=0;k<rowAndColList.size();k++){
            int[] a = rowAndColList.get(k);
            int palletTopRow = a[0];
            int palletBottomRow = a[1];
            int palletLeftCol = a[2];
            int palletRightCol = a[3];
            //①　工件在托盘上第一个网格的行号 = (palletBottomRow - palletTopRow + 1 - areaRows)/2
            partInPalletFirstGridRow = (palletBottomRow - palletTopRow + 1 - areaRows) / 2  + palletTopRow;
            //②　工件在托盘上第一个网格的列号 = (palletRightCol - palletLeftCol + 1- areaCols)/2
            partInPalletFirstGridCol = (palletRightCol - palletLeftCol + 1- areaCols) / 2  + palletLeftCol;
            //③　设置变量“是否可以放置工件”，默认值为true
            boolean isCanPutPart = true;
            //④　循环遍历“托盘网格占用情况数组”，
            // 遍历开始行索引为“工件在托盘上第一个网格的行号”，结束行索引为“工件在托盘上第一个网格的行号”+“工件纵向跨区域数”-1，
            // 开始列索引为“工件在托盘上第一个网格的列号”，结束列索引为“工件在托盘上第一个网格的列号”+“工件横向跨区域数”-1，执行以下逻辑：

            int startRow = partInPalletFirstGridRow;
            int endRow = partInPalletFirstGridRow + areaRows - 1;
            int startCol = partInPalletFirstGridCol;
            int endCol = partInPalletFirstGridCol + areaCols - 1;
            //A.如果在遍历的行列索引范围内“托盘网格占用情况数组”的值不为0，说明不可以放置工件。将变量“是否可以放置工件”设置为false,退出“托盘网格占用情况数组”循环。
            palletMatrixLoop:
            for(int i=startRow;i<endRow;i++){
                for(int j=startCol;j<endCol;j++){
                    int palletValue = palletMatrix[i][j];
                    if(palletValue > 0){
                        isCanPutPart = false;
                        break palletMatrixLoop;
                    }
                }
            }

            if(!isCanPutPart){
                //⑥　如果“是否可以放置工件”为false，
                // “工件在托盘上第一个网格的行号”赋值为0。
                // “工件在托盘上第一个网格的列号”赋值为0。
                // 跳过当前“使用托盘的四角网格号”，继续尝试下一个“使用托盘的四角网格号”。
                partInPalletFirstGridRow = 0;
                partInPalletFirstGridCol = 0;
                msg = "【单型号平铺平衡码盘】托盘区域【 "+(k+1)+" 】无法使用,存在工件";
                log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(a),keyFieldsMap));
                continue;
            }else{

                //⑤　如果“是否可以放置工件”为true，
                // 调用“获取端拾器放置高度”方法获取端拾器放置高度
                // ，参数说明：托盘网格占用二维数组为“托盘的网格占用情况”的托盘网格占用二维数组，当前摞高度等于入参“标准工件实体”的工件厚度。跳出“使用托盘的四角网格号集合”循环。
                if(1 == putWay){
                    suckerPutHeight = palletBasic.getSucker_fixed_height();
                }else{
                    PartInPallet partInPallet = palletizerStrategy4.getOverlapSet(palletMatrix, partGridDataByte, partInPalletFirstGridRow,
                            partInPalletFirstGridCol, firstGridRow, firstGridColumn, areaRows, areaCols,
                            partHightMap, putWay, palletBorderHeight, partThickness, null);
                    suckerPutHeight = partInPallet.getSuckerPutHeight();
                }
                if(suckerPutHeight >= 0){
                    if (sucker_max_height != 0) {
                        double suckerDynamicHeight = suckerPutHeight - partThickness;
                        if (sucker_max_height < suckerDynamicHeight) {
                            msg = "【单型号平铺平衡码盘】托盘区域【 "+(k+1)+" 】无法使用，端拾器释放高度为【 "+suckerDynamicHeight+" 】,不满足设置要求";
                            log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(a),keyFieldsMap));
                            partInPalletFirstGridRow = 0;
                            partInPalletFirstGridCol = 0;
                            continue;
                        }
                    }
                    break;
                }else{
                    partInPalletFirstGridRow = 0;
                    partInPalletFirstGridCol = 0;
                    msg = "【单型号平铺平衡码盘】托盘区域【 "+(k+1)+" 】无法使用，端拾器放置高度无法使用";
                    log.debug(logService.formatMap(msg, stationNoL1, JSON.toJSONString(a),keyFieldsMap));
                    continue;
                }
            }
        }

        //（22）如果“工件在托盘上第一个网格的行号”等于0，说明没有找到托盘位置，返回null。
        if(partInPalletFirstGridRow == 0){
            msg = "【单型号平铺平衡码盘】托盘所有区域无法使用";
            log.debug(logService.formatMap(msg, stationNoL1,keyFieldsMap));
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        //（27）如果“托盘可放置工件摞数”-“托盘预码放摞数”=1，执行以下逻辑：
        List<PalletPostStackPart> palletPostStackPartList = palletPostStackPartService.findListByField("pallet_basic_id",palletBasic.getId());
        PalletBasic palletBasicnew = new PalletBasic();
        BeanUtils.copyProperties(palletBasic,palletBasicnew);
        if(palletUsePieQty - palletPostStackPartList.size() == 1){
            //①　获取托盘最大码放高度palletMaxHeight。通过“托盘类型实体”获取。
            double palletMaxHeight = palletType.getMax_height();
            //②　如果“托盘最大码放高度”palletMaxHeight小于2倍的工件厚度，更新“托盘基础信息表”的“是否已满”字段为1是。
            if(palletMaxHeight>0 && palletMaxHeight < 2 * partThickness){
                // palletBasicService.updateIsFull(palletBasic.getPallet_no(),1);
//            palletBasic.setIs_full(1);
                palletBasicnew.setIs_full(1);
            }
        }

        //（23）准备托盘已码放工件信息表数据和预码放工件信息表数据。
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
        msg = "【单型号平铺平衡码盘】开始准备更新预码放信息数据";
        log.debug(logService.formatMap(msg, stationNoL1,JSON.toJSONString(dataList),keyFieldsMap));
        PalletPosition palletPosition = palletPositionService.findByID(palletBasic.getPallet_position_id());
        palletizerStrategy4.prepareParamsForUpdatePreStackInfos(dataList,coordDataList,partGridDataJson,palletBasic,
                stationNo3,palletType,palletPosition,offsetX,offsetY,stationNoL1);
        msg = "【单型号平铺平衡码盘】完成准备更新预码放信息数据";
        log.debug(logService.formatMap(msg, stationNoL1,JSON.toJSONString(dataList)+JSON.toJSONString(coordDataList),keyFieldsMap));



        //（24）调用“更新预码放信息相关表”方法（工件位置号为0），更新托盘已码放工件信息表数据和预码放工件信息表数据，该方法返回值为“托盘已码放工件信息实体”。
        msg = "【单型号平铺平衡码盘】开始更新预码放信息数据";
        log.debug(logService.formatMap(msg, stationNoL1,JSON.toJSONString(dataList)+JSON.toJSONString(coordDataList),keyFieldsMap));
        Object[] data = dataList.toArray();
        Object[] coordData = coordDataList.toArray();
        palletPostStackPart = palletizerStrategySub.updatePreStackInfo(standardPart, palletBasicnew, stationNo3.getStationNo(),
                casingPart, predistributionOrVirtualBasicsId, data, coordData, 0, requestId, "");
        msg = "【单型号平铺平衡码盘】完成更新预码放信息数据";
        log.debug(logService.formatMap(msg, stationNoL1,JSON.toJSONString(palletPostStackPart),keyFieldsMap));
        //（25）如果“托盘已码放工件信息实体”不为空并且“托盘已码放工件信息实体”的“工件位置号”为0，返回“托盘已码放工件信息实体”，结束处理。
        if(palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }

        //（26）将“托盘已码放工件信息实体”存储到redis中，key为Global.redis_partRequestId+requestId，redis缓存过期时间2分钟（每次使用时更新过期时间）。
        //通过“托盘已码放工件信息实体”的ID获取“托盘预码放工件信息实体”，如果“托盘预码放工件信息实体”不为空，将“托盘预码放工件信息实体”存储到redis中，key为Global.redis_partPreStackPart+requestId，Redis过期时间设置为10秒。
        // redisService.set(Global.redis_partRequestId + requestId+"$$"+palletBasic.getPallet_position_id(), JSON.toJSON(palletPostStackPart).toString(), 1000 * 60 * 3);
        PalletPreStackPart palletPreStackPart = null;
        if(palletPostStackPart != null){
            palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());
            // if(palletPreStackPart != null){
            //     redisService.set(Global.redis_partPreStackPart + requestId+"$$"+palletBasic.getPallet_position_id(), JSON.toJSON(palletPreStackPart).toString(), 1000 * 60 * 3);
            // }
        }
        redisService.addPalletDataToRedis(requestId,palletBasic.getPallet_position_id(),palletPostStackPart,palletPreStackPart);
        log.debug(logService.formatMap("【单型号平铺平衡码盘】--redis缓存数据--iicpWeb:part:RequestId:" + requestId, stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));

        //（27）返回托盘已码放工件信息实体。
        Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
        findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
        palletPostStackPart.setFindResultMap(findResultMap);
        return palletPostStackPart;

    }
}
