package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * 按工件流向码盘实现类
 * 按工件流向码盘：一个托盘只能码放一种工件流向的工件，按摞码。
 */
@Service
//@Transactional(propagation = Propagation.REQUIRES_NEW)
public class PalletizerStrategy4 {
    protected final static Logger log = LoggerFactory.getLogger(PalletizerStrategy4.class);

    private LogService logService = new LogService();
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private PalletizerStrategy14 palletizerStrategy14;

    public static void main(String[] args) {
        byte[][] array = {
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 22, 0, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 33, 0, 0},
                {0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0},
                {0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 0, 1, 1, 1, 1, 0, 0},
                {0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 0, 0},
                {0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0},
                {0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0},
                {0, 0, 0, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0},
                {0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0},
                {0, 55, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 44, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},


        };

        byte[][] ints = PalletizerStrategySub.rotateMatrix(array, 270);
        for (int i = 0; i < ints.length; i++) {
            for (int j = 0; j < ints[i].length; j++) {
                System.out.print(ints[i][j] + " ");
            }
            System.out.println(); // 换行
        }

        System.out.println(array.length - 2 - 10 + 2);//转90度 列数的计算 行数等 原来的列数 （原来是指0度的时候第一个网格列号） -2是第一个网格行号 10 是工件跨行数 +2 是因为上下各一行

        System.out.println(array[0].length - 2 - 29 + 2);//转180度列数
        // 行数 与转90度的列数计算方式一样


    }


    /**
     * @param partGridDataByte
     * @param firstGridRow     原始的第一个工件网格行号
     * @param firstGridColumn  原始的第一个工件网格列号
     * @param areaRows         工件垂直方向跨区域数 行数
     * @param areaCols         工件水平方向跨区域数 列数
     * @param placeAngle
     * @return int[firstGridRow, firstGridColumn, areaRows, areaCols] 转换后的第一个网格行号和列号,工件跨区域行数列数
     */
    private int[] transitionArray(byte[][] partGridDataByte, int firstGridRow, int firstGridColumn, int areaRows, int areaCols, Double placeAngle) {
        int[] ints = new int[4];
        switch (placeAngle.intValue()) {
            case 90:
                //转90度 列数的计算
                // 数组的长度（一共是多少行）-2是第一个网格行号- 10 是工件跨行数 +2 是因为上下各一行
                // 行数等 原来的列数 （原来是指0度的时候第一个网格列号）
                ints[0] = firstGridColumn;
                ints[1] = partGridDataByte.length - firstGridRow - areaRows + 2;
                //行数和列数变换
                ints[2] = areaCols;//行数变列数
                //
                ints[3] = areaRows;//列数变行数
                break;
            case 180:
//                行数 与转90度的列数计算方式一样
                ints[0] = partGridDataByte.length - firstGridRow - areaRows + 2;
//                System.out.println(array[0].length - 2 - 29  +2);//转180度列数  数组的列数-0度数工件的第一个网格列数-工件的跨列数+2左右多件的各1列
                ints[1] = partGridDataByte[0].length - firstGridColumn - areaCols + 2;
                //行数和列数不变
                ints[2] = areaRows;  //行数
                //
                ints[3] = areaCols;//列数
                break;
            case 270:
                //转270度的时候 行数 是 180度的列数
                // 列数 是 0度的行数
                ints[0] = partGridDataByte[0].length - firstGridColumn - areaCols + 2;
                ints[1] = partGridDataByte.length - firstGridRow - areaRows + 2;
                //行数和列数变换
                ints[2] = areaCols;//行数变列数
                //
                ints[3] = areaRows;//列数变行数
                break;
            default:
                ints[0] = firstGridRow;
                ints[1] = firstGridColumn;
                //行数和列数不变
                ints[2] = areaRows;  //行数
                //
                ints[3] = areaCols;//列数
                break;
        }
        return ints;
    }


    /**
     * 8.4.1.执行码盘策略
     *
     * @param requestId                            请求id
     * @param standardParts                        标准工件实体（从链板线或传送带抓取工件码盘必填）
     * @param station3s                            托盘所属三级工位列表
     * @param casingPart                           钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）
     * @param predistributionOrVirtualPalletPartId 预分配工件实时表或虚拟托盘工件表id
     * @param isVerifyCanStack                     是否验证可码放
     * @param planCategoryFlag                     码盘规划分类
     *                                             可传入的值包括：
     *                                             1：向同工件型号托盘规划已有位置（同型号、未满垛）
     *                                             2：向同工件型号托盘规划新位置（同型号、已满垛）
     *                                             3：向同工件流向托盘规划新位置（无同型号工件）
     *                                             4：向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）
     *                                             5：向空托盘规划新位置
     * @param palletBasic                          托盘基础信息
     * @return 托盘已码放工件信息表实体
     */
    public PalletPostStackPart execute(String requestId,
                                       StandardParts standardParts,
                                       List<Station> station3s,
                                       CasingPart casingPart,
                                       String predistributionOrVirtualPalletPartId,
                                       boolean isVerifyCanStack,
                                       int planCategoryFlag,
                                       PalletBasic palletBasic, String request_log_id) {
        //（1）定义变量“托盘已码放工件信息表实体”
        // PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();

        //（2）如果入参“码盘规划分类”为“4向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）”，
        // 直接返回变量“托盘已码放工件信息表实体”（null），结束处理。
//        if (planCategoryFlag == 4) {
//            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
//            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.PALLET_WITHOUT_PART_FLOW);
//            palletPostStackPart.setFindResultMap(findResultMap);
//            return palletPostStackPart;
//        }

        boolean canStack = palletizerStrategy14.isCanStack(palletBasic, predistributionOrVirtualPalletPartId,null);
        if (!canStack){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(),
                    palletBasic.getIs_mixed()==1?FindPalletPositionResultEnum.MIX_PALLET_WITHOUT_PART_FLOW
                    :FindPalletPositionResultEnum.PALLET_WITHOUT_PART_FLOW);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }


        //（3）取得“当前托盘所属三级工位实体列表”List<Station>。调用“获取当前托盘所属三级工位实体列表”方法。
        List<Station> station3sList = palletizerStrategy1.getStation3s(station3s, palletBasic);
        //（4）遍历“当前托盘所属三级工位实体列表”List<Station>，对于每一个“三级工位实体”：
        for (int i = 0; i < station3sList.size(); i++) {
            Station station = station3sList.get(i);
            //①　如果入参“码盘规划分类”为“1向同工件型号托盘规划已有位置（同型号、未满垛）”，
            // 调用“返回托盘已有位置”方法（工件位置号传null），并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            if (planCategoryFlag == 1) {
                palletPostStackPart = getExistingPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId, null);
                //①　如果变量“托盘已码放工件信息表实体”为空，
                // 再调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
                if (palletPostStackPart == null || StringUtils.isEmpty(palletPostStackPart.getId())) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】托盘已码放工件信息表实体为空", station.getStationNoL1(), null, null));
                    palletPostStackPart = getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId, request_log_id);
                }

            }
            //②　如果入参“码盘规划分类”为
            // “2向同工件型号托盘规划新位置（同型号、已满垛）”、
            // 或“3向同工件流向托盘规划新位置（无同型号工件）”、
            // 或“5向空托盘规划新位置”，调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            if (planCategoryFlag == 2 || planCategoryFlag == 3 || planCategoryFlag == 5||  planCategoryFlag == 4) {
                palletPostStackPart = getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId, request_log_id);
            }
            //③　如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
//            if (palletPostStackPart != null && !StringUtils.isEmpty(palletPostStackPart.getId())) {
//                return palletPostStackPart;
//            }

            if (palletPostStackPart != null) {
                return palletPostStackPart;
            }
        }
        //返回变量“托盘已码放工件信息表实体”
        return palletPostStackPart;

    }

    /**
     * 按工件流向码盘  返回托盘已有位置
     * 入参： standardPart   标准工件实体、palletBasic 托盘基础信息、stationNo3 三级工位编号（托盘所在工位）、casingPart 钢板工件实体、 predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘基础信息表ID、isVerifyCanStack  是否验证可码放（按需分拣预分配工件时传false，非按需分拣预分配工件传true）、requestId 请求id
     *
     * @param standardPart                     标准工件实体
     * @param palletBasic                      托盘基础信息
     * @param stationNo3                       三级工位实体
     * @param casingPart                       钢板工件实体
     * @param predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘工件表ID
     * @param isVerifyCanStack                 是否验证可码放（按需分拣预分配工件时传false，非按需分拣预分配工件传true）
     * @param requestId                        请求id
     * @param partPositionNo                   工件位置号
     * @return
     */
    public PalletPostStackPart getExistingPositionInPallet(StandardParts standardPart,
                                                           PalletBasic palletBasic,
                                                           Station stationNo3,
                                                           CasingPart casingPart,
                                                           String predistributionOrVirtualBasicsId,
                                                           boolean isVerifyCanStack, String requestId, Integer partPositionNo) {

        String log_station = stationNo3.getStationNoL1();
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘已有位置开始", stationNo3.getStationNoL1(), null, null));

        try {
            //(1)捕获异常。try捕获下列全部逻辑异常，异常块记录日志。
            //(3)调用“判断是否请求同一工件位置”方法，如果返回值不是null，直接返回该值。
            palletPostStackPart = palletizerStrategySub.estimateExistingPosition(requestId, log_station);
            if (palletPostStackPart != null) {
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘已有位置相同请求已返回", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                return palletPostStackPart;
            }
            palletPostStackPart = new PalletPostStackPart();
            //(4)获取托盘最大码放重量。根据入参托盘基础信息实体中托盘类型ID从“托盘类型表”中获取最大码放重量。
            PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
            Double max_weight = palletType.getMax_weight();

            //(5)判断托盘是否超重。获取入参托盘基础信息实体中“预码放重量”，如果预码放重量+入参标准工件实体中工件重量>最大码放重量，直接返回null。
            double part_weight = 0;
            double pre_weight = palletBasic.getPre_weight();
            String pallet_position_id = palletBasic.getPallet_position_id();

            int grabType = 0;
            if (standardPart != null) {
                part_weight = standardPart.getPart_weight();
            } else {
                part_weight = casingPart.getPart_weight();
            }
            if (stationNo3.getIsStackType()) {
                grabType = standardPart.getGrab_type();
            } else {
                grabType = casingPart.getGrab_type();
            }
            if (max_weight>0 && pre_weight + part_weight > max_weight) {
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】托盘预码放重量加上当前工件重量超过了托盘最大码放重量", stationNo3.getStationNoL1(), null, null));
                Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
                findResultMap.put(pallet_position_id, FindPalletPositionResultEnum.OVER_WEIGHT);
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }


            String part_model = standardPart.getPart_model();
            /**
             *  注意以下两行代码不要删除 否则会出现重大bug
             */
            String sql = "SELECT 1";
            palletPostStackPartService.findListBySql(sql, null);
            /**
             * 注意以上两行代码不要删除 否则会出现重大bug
             */
//            palletPostStackPartService.flush();
            //获取数据库中的托盘预码放数据和托盘已码放数据
            List<PalletPostStackPart> palletPostStackPartInfos = palletPostStackPartService.getPalletPostStackPartInfos(palletBasic.getId(), part_model, partPositionNo);
            if (palletPostStackPartInfos.isEmpty()) {
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘已有位置未找到工件已码放信息", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
                findResultMap.put(pallet_position_id, FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }
            PalletPreStackPart palletPreStackPart = null;
            //循环尝试同型号的每一个摞是否可以放置
            for (int i = 0; i < palletPostStackPartInfos.size(); i++) {

                palletPostStackPart = palletPostStackPartInfos.get(i);
                String palletPostStackPartId = palletPostStackPart.getId();
                palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPartId);

                //(6)获取带端拾器工件网格占用情况。调用“调取缓存数据通用方法”中getPartGridData方法获取。
                //安全距离网格数
                Integer safeDistanceGrids = null;
                //如果一级工位类型为1201（桁架分拣到静止链板线）工件安全距离网格等级为2，否则为1。
                if (stationNo3.getStationTypeL1() == Global.stationType_1201) {
                    safeDistanceGrids = 2;
                } else {
                    safeDistanceGrids = 1;
                }
           /* int put_in_air = palletBasic.getPut_part_type();
            double sucker_fixed_height = palletBasic.getSucker_fixed_height();
            double sucker_max_height = palletBasic.getSucker_max_height();
            int put_way = palletBasicService.getStackPartWay(put_in_air, sucker_fixed_height, sucker_max_height);*/
                PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", palletBasic.getPallet_position_id());
                int put_way = palletPosition.getPut_part_type();
                int suckerSafeDistanceGrids = 0;//端拾器安全距离网格数
                // 如果放置工件方式为2，端拾器安全距离网格数0；
                if (put_way == 3) {  // 如果放置工件方式为3，端拾器安全距离网格数与工件安全距离网格等级相同
                    suckerSafeDistanceGrids = safeDistanceGrids;
                }
                //获取使用端拾器的组合主键
                String includeSuckerPK = "";
                if (stationNo3.getIsSortingType()) {
                    int sort_number = casingPart.getSort_number();
                    String casing_id = casingPart.getCasing_id();
                    Casings casings = casingService.findByID(casing_id);
                    String casing_model = casings.getCasing_model();
                    includeSuckerPK = casing_model + "," + sort_number + "," + stationNo3.getStationNoL1();
                } else {
                    includeSuckerPK = stationNo3.getStationNoL1();
                }

                JSONObject partGridData = palletBasicService.getPartGridData(part_model, safeDistanceGrids, includeSuckerPK, suckerSafeDistanceGrids, stationNo3.getStationNoL1());
                if (partGridData == null || partGridData.isEmpty()) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取带端拾器工件网格占用情况失败", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                    palletPostStackPart = new PalletPostStackPart();
                    palletPostStackPart.setPart_position_no(0);
                    return palletPostStackPart;
                }
                if (partGridData.getIntValue("code") != 0) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取带端拾器工件网格占用情况失败", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                    palletPostStackPart = new PalletPostStackPart();
                    palletPostStackPart.setPart_position_no(0);
                    return palletPostStackPart;
                }
//            int[][] partGridDataByte = JSON.parseObject(JSON.toJSONString(partGridData.getJSONArray("gridData")), int[][].class);
                JSONArray placeParamsList = partGridData.getJSONArray("placeParams");//工件放置参数列表
                if (placeParamsList.isEmpty()) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取该工件放置角度的相关参数失败", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                    palletPostStackPart = new PalletPostStackPart();
                    palletPostStackPart.setPart_position_no(0);
                    return palletPostStackPart;
                }
                JSONObject partGridDataJson = null;
                for (int j = 0; j < placeParamsList.size(); j++) {
                    partGridDataJson = placeParamsList.getJSONObject(j);
                    if (partGridDataJson.getBoolean("available")) {
                        break;
                    }
                }
                if (partGridDataJson == null) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取该工件放置角度的相关参数第一条不可用", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                    Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
                    findResultMap.put(pallet_position_id, FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
                    palletPostStackPart.setFindResultMap(findResultMap);
                    return palletPostStackPart;
                }

                String palletNo = palletPreStackPart.getPallet_basic_id();

                //获取数据库中的工件放置角度，放置点坐标和磁吸放置角度
                double partAngle = palletPreStackPart.getPlace_angle();//数据库中工件码放角度
                double putXDB = palletPreStackPart.getPut_x();
                double putYDB = palletPreStackPart.getPut_y();
                double putX2DB = palletPreStackPart.getPut_x2();
                double putY2DB = palletPreStackPart.getPut_y2();
                double placeSuckerAngleDB = palletPreStackPart.getPut_rotation_angle();
                double placeSuckerAngle2DB = palletPreStackPart.getPut_rotation_angle2();

                //查找到和托盘码放工件角度一直的工件数据
                JSONObject usePartGridDataJson = null;
                for (int k = 0; k < placeParamsList.size(); k++) {
                    usePartGridDataJson = placeParamsList.getJSONObject(k);
                    if (usePartGridDataJson.getDouble("placeAngle") == partAngle) {
                        break;
                    }
                }
                //获取当前工件的抓取点和磁吸旋转角度
                double putXByPart = usePartGridDataJson.getDoubleValue("putX");
                double putYByPart = usePartGridDataJson.getDoubleValue("putY");
                double putX2ByPart = 0.0;
                double putY2ByPart = 0.0;
                double placeSuckerAngle = usePartGridDataJson.getDouble("placeSuckerAngle");
                BigDecimal placeSuckerAngleB = new BigDecimal(placeSuckerAngle);
                double placeSuckerAngleSave = placeSuckerAngleB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
                double placeSuckerAngle2 = 0;
                double placeSuckerAngle2Save = 0;

                int firstGridRow = palletPreStackPart.getFirst_grid_row();
                int firstGridColumn = palletPreStackPart.getFirst_grid_column();
                double partLandscape = placeParamsList.getJSONObject(0).getDouble("partLandscape");//工件横向长度
                double partPortrait = placeParamsList.getJSONObject(0).getDouble("partPortrait");//工件纵向长度
                int areaRows = placeParamsList.getJSONObject(0).getInteger("areaRows");
                int areaCols = placeParamsList.getJSONObject(0).getInteger("areaCols");
                int partInterval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));
                double offsetX = areaCols * partInterval - partLandscape;
                double offsetY = areaRows * partInterval - partPortrait;
                double palletLength = palletType.getLength();
                double palletWidth = palletType.getWidth();
                int originPosition = palletPosition.getOrigin_position();
                Integer virtualPalletStopMode = stationNo3.getVirtualPalletStopMode();
                double xOffset = 0;

                double[] distributePalletLocation = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn,
                        putXByPart, putYByPart, offsetX, offsetY, partAngle, palletBasic);
                double[] doubles = returnPartService.coordConvert(distributePalletLocation[2], distributePalletLocation[3],
                        palletLength, palletWidth, originPosition, xOffset, virtualPalletStopMode);
                double putX = doubles[0];
                double putY = doubles[1];

                //如果抓取点和磁吸旋转角度与数据库中的值不同，说明磁吸配置发生变化，需要更新预码放信息
                boolean isChangeSucker = false;
                if (putX != putXDB || putY != putYDB || placeSuckerAngleSave != placeSuckerAngleDB) {
                    isChangeSucker = true;
                }

                if (grabType == 2) {
                    putX2ByPart = usePartGridDataJson.getDoubleValue("putX2");
                    putY2ByPart = usePartGridDataJson.getDoubleValue("putY2");
                    placeSuckerAngle2 = usePartGridDataJson.getDouble("placeSuckerAngle2");
                    BigDecimal placeSuckerAngle2B = new BigDecimal(placeSuckerAngle2);
                    placeSuckerAngle2Save = placeSuckerAngle2B.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();

                    double[] distributePalletLocation2 = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn,
                            putX2ByPart, putY2ByPart, offsetX, offsetY, partAngle, palletBasic);
                    double[] doubles2 = returnPartService.coordConvert(distributePalletLocation2[2], distributePalletLocation2[3],
                            palletLength, palletWidth, originPosition, xOffset, virtualPalletStopMode);

                    double putX2 = doubles2[0];
                    double putY2 = doubles2[1];

                    if (putX2 != putX2DB || putY2 != putY2DB || placeSuckerAngle2Save != placeSuckerAngle2DB) {
                        isChangeSucker = true;
                    }
                }
                double suckerHeight = 0.0;
                PartInPallet partInPallet = new PartInPallet();
                //（3）验证位置是否可用。
                // 调用“验证托盘工件位置是否可码放”（verifyPositionUsable）方法，
                if (isVerifyCanStack) {
                    partInPallet = verifyPositionUsable(standardPart, palletPostStackPart, palletBasic, casingPart, stationNo3);
                    suckerHeight = partInPallet.getSuckerPutHeight();
                    Map<String, FindPalletPositionResultEnum> resultEnumHashMap = new HashMap<>();
                    if (suckerHeight == -1) {
                        palletPostStackPart = new PalletPostStackPart();
                        resultEnumHashMap.put(palletBasic.getPallet_position_id(), partInPallet.getFindResult());
                        palletPostStackPart.setFindResultMap(resultEnumHashMap);
                        continue;
                    } else {
                        resultEnumHashMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION);
                        palletPostStackPart.setFindResultMap(resultEnumHashMap);
                    }
                }


//                Integer firstGridColumn = palletPreStackPart.getFirst_grid_column();//列号
//                Integer firstGridRow = palletPreStackPart.getFirst_grid_row();//行号
                double putHeight = palletPreStackPart.getPut_height();
                int areaRowsForPutAngle = palletPreStackPart.getArea_rows();
                int areaColesForPutAngle = palletPreStackPart.getArea_cols();
                partPositionNo = palletPreStackPart.getPart_position_no();//工件位置号

                //组装更新托盘预码放信息方法参数
                List<Object> dataList = new ArrayList<>();
                dataList.add(firstGridRow);
                dataList.add(firstGridColumn);
                dataList.add(suckerHeight);
                dataList.add(areaRowsForPutAngle);
                dataList.add(areaColesForPutAngle);
                dataList.add(0);
                dataList.add(partAngle);
                dataList.add(placeSuckerAngleSave);
                dataList.add(placeSuckerAngle2Save);




                if (isChangeSucker) {

                    String msg = "";

                    //double[]  (工件左上角X坐标，工件左上角Y坐标，工件放置点X坐标，工件放置点Y坐标)
                    msg = "【返回托盘已有位置】工件在托盘中X补偿值【" + offsetX + "】,Y补偿值【" + offsetY + "】,使用工件网格旋转角度【" + partAngle + "】";
                    log.debug(logService.formatMap(msg, stationNo3.getStationNoL1(), null, null));
                    distributePalletLocation = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn, putXByPart, putYByPart, offsetX, offsetY, partAngle, palletBasic);
                    double[] distributePalletLocation2 = new double[]{0, 0, 0, 0};
                    if (grabType == 2) {
                        distributePalletLocation2 = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn, putX2ByPart, putY2ByPart, offsetX, offsetY, partAngle, palletBasic);
                    }
                    msg = "【返回托盘已有位置】工件在托盘中的左上角X坐标【" + distributePalletLocation[0] + "】,左上角Y坐标【" + distributePalletLocation[1] + "】";
                    log.debug(logService.formatMap(msg, stationNo3.getStationNoL1(), null, null));
                    //组装coordData。
                    Object[] coordData = new Object[12];
                    coordData[0] = distributePalletLocation[0];
                    coordData[1] = distributePalletLocation[1];
                    coordData[2] = distributePalletLocation[2];
                    coordData[3] = distributePalletLocation[3];
                    coordData[4] = partGridDataJson.getDoubleValue("putX");
                    coordData[5] = partGridDataJson.getDoubleValue("putY");
                    coordData[6] = distributePalletLocation[2];
                    coordData[7] = distributePalletLocation[3];
                    coordData[8] = partGridDataJson.getDoubleValue("putX2");
                    coordData[9] = partGridDataJson.getDoubleValue("putY2");
                    coordData[10] = distributePalletLocation2[2];
                    coordData[11] = distributePalletLocation2[3];


                    // 调用“更新预码放信息相关表”方法。
                    palletPostStackPart = palletizerStrategySub.updatePreStackInfo(standardPart, palletBasic,
                            stationNo3.getStationNo(), casingPart, predistributionOrVirtualBasicsId, dataList.toArray(),
                            coordData, partPositionNo, requestId, palletNo);

                } else {//磁吸没有发生变化
                    // 调用“更新预码放信息相关表”方法。
                    palletPostStackPart = palletizerStrategySub.updatePreStackInfo(standardPart, palletBasic,
                            stationNo3.getStationNo(), casingPart, predistributionOrVirtualBasicsId, dataList.toArray(),
                            null, partPositionNo, requestId, palletNo);
                }

                //(6)判断托盘是否已达到最大高度。如果托盘码盘策略为6单型号平铺平衡码盘，执行一下逻辑
                if (6 == palletBasic.getPallet_strategy() || 7 == palletBasic.getPallet_strategy()) {
                    //①　获取托盘已码放列表。根据入参“托盘基础信息实体”中id，从“托盘已码放工件信息表”获取。
                    List<PalletPostStackPart> palletPostStackPartList = palletPostStackPartService.findListByField("pallet_basic_id", palletBasic.getId());
                    //②　获取托盘最大码放高度。根据入参托盘基础信息实体中托盘类型ID从“托盘类型表”中获取最大码放高度。
                    double palletMaxHeight = palletType.getMax_height();
                    Integer palletMaxQty = palletType.getMax_qty();
                    //③　定义变量“托盘是否已达到最大高度”，默认值为true。
                    boolean isFull = true;
                    int fullCount = 0;
                    int fullNum = 0;
                    //④　遍历“托盘已码放列表”，对于每条托盘已码放数据，执行以下逻辑：
                    if (palletPostStackPartList != null && palletPostStackPartList.size() > 0) {
                        for (PalletPostStackPart ppsp : palletPostStackPartList) {
                            //A.定义变量“需增加的托盘预码放高度”，默认值为“工件厚度”。
                            double needAddHeight = standardPart.getPart_thickness();
                            double preHeight = ppsp.getPre_palletized_height();
                            Integer prePalletizedQty = ppsp.getPre_palletized_qty();
                            //B.如果“托盘已码放数据”的“工件位置编号”等于入参“工件位置编号”，“需增加的托盘预码放高度”加上“工件厚度”。
                            if (ppsp.getPart_position_no() == partPositionNo) {
//                                needAddHeight += standardPart.getPart_thickness();
                                //C.如果“托盘已码放数据”的“预码放工件高度”+“需增加的托盘预码放高度” < “托盘最大码放高度”，变量“托盘是否已达到最大高度”赋值为false。
                                if (palletMaxHeight>0&&preHeight + needAddHeight > palletMaxHeight) {
                                    fullCount++;
                                }
                                if (palletMaxQty>0&&prePalletizedQty+1>palletMaxQty){
                                    fullNum++;
                                }
                            } else {
                                if (ppsp.getIs_pre_full() == 1 || (palletMaxHeight>0 && preHeight >= palletMaxHeight)) {
                                    fullCount++;
                                }
                                if (ppsp.getIs_pre_full() == 1 || (palletMaxQty>0 && prePalletizedQty>=palletMaxQty)){
                                    fullNum++;
                                }
                            }
                        }
                        //如果变量“托盘是否已达到最大高度”为true，更新“托盘基础信息表”的“是否已满”字段为1是。
                        if (fullCount == palletPostStackPartList.size()) {
                            String id = palletBasic.getId();
                            String sql1 = "update pallet_basic set is_full = 1 where id = '"+id+"'";
                            palletBasicService.execteSql(sql1,null);
                        }
                        if (fullNum == palletPostStackPartList.size()) {
                            String id = palletBasic.getId();
                            String sql1 = "update pallet_basic set is_full = 1 where id = '"+id+"'";
                            palletBasicService.execteSql(sql1,null);
                        }
                    }
                }

                if (palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())) {
                    break;
                }
            }


            if (palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())) {
                // 将iicpWeb:part:RequestId:+入参请求ID作为key，上一步返回值托盘已码放工件信息实体作为value，缓存时间10存入Redis缓存中。
                // redisService.set(Global.redis_partRequestId + requestId+"$$"+palletBasic.getPallet_position_id(), JSON.toJSON(palletPostStackPart).toString(), 60 * 3);

                palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());
                // if (palletPreStackPart != null) {
                //     redisService.set(Global.redis_partPreStackPart + requestId+"$$"+palletBasic.getPallet_position_id(), JSON.toJSON(palletPreStackPart).toString(), 60 * 3);
                // }


                redisService.addPalletDataToRedis(requestId, palletBasic.getPallet_position_id(), palletPostStackPart, palletPreStackPart);
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】--redis缓存数据--iicpWeb:part:RequestId:" + requestId, stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
            }


        } catch (Exception e) {
            Map<String, Object> map1 = new HashMap<>();
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            String jsonString1 = JSON.toJSONString(map1);
            log.error(logService.formatMap("按工件流向码盘策略处理异常", log_station, jsonString1, map1));
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘已有位置异常", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), map1));

            throw e;
        }
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘已有位置结束", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));

        return palletPostStackPart;
    }

    /**
     * 按工件流向码盘 10.4.3.验证托盘工件位置是否可码放
     * 入参：PalletPostStackPartBasic  托盘已码放工件信息表实体、palletBasic 托盘基础信息、casingPart 钢板工件实体、stationNo3 三级工位编号（托盘所在工位）。
     * 返回值：double 端拾器放置高度
     *
     * @param palletPostStackPart 托盘已码放工件信息表实体
     * @param palletBasic         托盘基础信息
     * @param casingPart          钢板工件实体
     * @param stationNo3          三级工位编号（托盘所在工位）
     * @return
     */
    public PartInPallet verifyPositionUsable(StandardParts standardPart, PalletPostStackPart palletPostStackPart,
                                             PalletBasic palletBasic, CasingPart casingPart, Station stationNo3) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        double sucker_put_height = -1;
        //(1)获取托盘边框高度。
        // 根据托盘已码放工件信息表实体中的托盘基础信息表id，从“托盘基础信息表”、“托盘类型配置表”中获取托盘边框高度。
        String pallet_type_id = palletBasic.getPallet_type_id();
        PalletType palletType = palletTypeService.findByID(pallet_type_id);
        Double palletBorderHeight = palletType.getHeight();//托盘边框高度
        int sortingStrategyOfSortingType = stationNo3.getSortingStrategyOfSortingType();
        //(2)获取放置工件方式。调用托盘基础信息实体中“获取放置工件方式”方法，获取放置工件方式。
        /**
         * 获取方法名称：getStackPartWay(int put_in_air，double sucker_fixed_height，double sucker_max_height)
         * 入参：
         * put_in_air 是否凌空放置、
         * sucker_fixed_height 端拾器固定释放高度、
         * sucker_max_height 端拾器动态最大释放高度
         * 返回值：int
         */
        double sucker_fixed_height = palletBasic.getSucker_fixed_height();
        double sucker_max_height = palletBasic.getSucker_max_height();
        Station stationByNo = palletBasicService.getStationByNo(stationNo3.getStationNo());
        String stationNoL1 = stationByNo.getStationNoL1();
        // if (palletBasic.getPut_part_type() == null) {
        //     String msg = "【调试支持】向视觉子系统发送【工件信息】异常，数据表“托盘基础信息表”中配置的“放置工件方式”不能为空";
        //     log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
        //     return -99;
        // }
        int put_way = palletBasic.getPut_part_type();
        PartInPallet partInPallet = new PartInPallet();
        partInPallet.setSuckerPutHeight(-1);
        //(3)获取端拾器放置高度。
        //①　如果放置工件方式是1（凌空固定高度放置工件），那么端拾器放置高度为入参基础信息表实体中端拾器固定释放高度。
        if (put_way == 1) {
            sucker_put_height = sucker_fixed_height;
            partInPallet.setSuckerPutHeight(sucker_put_height);
        }
        //②　如果放置工件方式是2（凌空计算最小高度放置工件）或3（按工件堆垛高度放置工件），执行以下逻辑。
        double partThickness = 0;
        if (put_way == 2 || put_way == 3) {
            //1)获取托盘网格占用情况。根据托盘编号调用“调取缓存数据通用方法”中getPalletGridData方法获取。
            JSONObject palletGridData = palletBasicService.getPalletGridData(palletBasic.getPallet_no(), stationNo3.getStationNoL1());
            //2)构造includeSuckerPK参数。根据工位编号调用“调取缓存数据通用方法”中getStationByNo方法获取是否码盘工位。
            boolean stackType = stationByNo.getIsStackType();//是否码盘工位
            //如果钢板工件实体是空，那么includeSuckerPK为一级码盘工位编号。
            //如果钢板工件实体不是空，那么includeSuckerPK为套料图型号、工件顺序号、一级分拣工位编号，以逗号拼接出来的字符串。
//            String includeSuckerPK = "";
            String part_model = "";
            if (casingPart == null) {
                part_model = standardPart.getPart_model();
                partThickness = standardPart.getPart_thickness();
            } else {
                part_model = casingPart.getPart_model();
                partThickness = casingPart.getPart_thickness();
            }
            String includeSuckerPK = "";
            if (stationNo3.getIsSortingType()) {
                if(casingPart == null){
                    String msg = "分拣工位未提供钢板工件信息";
                    keyFieldsMap.put("stationNo3",stationNo3.getStationNo());
                    keyFieldsMap.put("part_model",part_model);
                    log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                }
                int sort_number = casingPart.getSort_number();
                String casing_id = casingPart.getCasing_id();
                Casings casings = casingService.findByID(casing_id);
                String casing_model = casings.getCasing_model();
                includeSuckerPK = casing_model + "," + sort_number + "," + stationNo3.getStationNoL1();
            } else {
                includeSuckerPK = stationNo3.getStationNoL1();
            }

            //3)获取带端拾器工件网格占用情况。调用“调取缓存数据通用方法”中getPartGridData方法获取。如果钢板工件实体不为空，
            /**
             * 返回工件占用网格、周围安全距离、端拾器占用网格情况
             *       partModel 工件型号
             *       placeAngle 放置角度 取值为0、90、180、270，默认值为0。对于联抬带角度工件，放置角度只能为0°。
             *       safeDistanceGrids 安全距离网格数 实际托盘为1，虚拟托盘为2
             *      includeSuckerPK 获取使用端拾器的组合主键 如果不需要包含端拾器占用网格情况则无需该字段
             *                                如果使用分拣端拾器，需要提供主键格式为：[套料图型号],[工件顺序号],[一级分拣工位编号]
             *                                如果使用码盘端拾器，需要提供主键格式为：[一级码盘工位编号]
             */
            JSONObject partGridData = palletBasicService.getPartGridData(part_model, 1, includeSuckerPK, null, stationNoL1);
            //4)获取当前托盘上所有工件的已码放高度。
            // 根据入参托盘已码放工件信息表实体的托盘基础信息表id查询“托盘已码放工件信息表”中所有的工件的已码放高度列表。
            // 遍历列表，将工件位置号作为key，已码放高度作为value，存入partMap中。
            Map<Integer, Double> partMap = new LinkedHashMap<>();
            List<PalletPostStackPart> palletPostStackParts = palletPostStackPartService.findListByField("pallet_basic_id", palletBasic.getId());
            palletPostStackParts.forEach(item -> {
                partMap.put(item.getPart_position_no(), item.getPalletized_height());
            });
            //5)获得端拾器放置高度。
            // 调用“获取端拾器与已码放工件重叠网格的最大放置高度”方法，其中工件安全距离网格等级是1。
            Double place_angle = palletPostStackPart.getPlace_angle();
            int availablePlaceAngleQty = availablePlaceAngleQty(partGridData);
            if(availablePlaceAngleQty == 1){
                place_angle = 0d;
            }
            int v = (place_angle.intValue() / 90);

            JSONObject placeParams = partGridData.getJSONArray("placeParams").getJSONObject(v);
            partInPallet.setPartGridDataJson(placeParams);

            boolean isDoubleGrab = partGridData.getBoolean("isDoubleGrab");


//        AlongShapePatternUtil.getOverlapSet()
            //返回上一步端拾器放置高度。如果为-1表示端拾器碰撞，该位置不可用。
            int[][] palletMatrix = JSON.parseObject(JSON.toJSONString(palletGridData.getJSONArray("gridData")), int[][].class);
            int[][] partMatrixOld = JSON.parseObject(JSON.toJSONString(partGridData.getJSONArray("gridData")), int[][].class);
            int[][] partMatrix = palletizerStrategySub.transitionArray(partMatrixOld, place_angle, null);

            int firstGridRowBasedOnPallet = palletPostStackPart.getFirst_grid_row();
            int firstGridColumnBasedOnPallet = palletPostStackPart.getFirst_grid_column();
            int firstGridRow = placeParams.getInteger("firstGridRow");
            int firstGridColumn = placeParams.getInteger("firstGridColumn");
            int areaRows = placeParams.getInteger("areaRows");
            int areaCols = placeParams.getInteger("areaCols");
            int suckerSafeDistanceGrids = put_way == 2 ? 0 : 1;
            Map<Integer, Double> partHightMap = new HashMap<>();
            int placement = put_way;

            //验证是否超过四角网格---------start
            int partInterval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));
            int safeDistanceGrids = palletBasic.getPart_interval() / partInterval;
            //获取“工件及安全距离矩阵”中与托盘网格矩阵的重叠网格LT，
            // 即（工件第一个网格行号 - 工件安全距离网格等级，工件第一个网格列号 - 工件安全距离网格等级）
            // 从行号转成数组下标应该-1（即第1行的数组下标为0，第2行的数组下标为1，第n行的数组下标为n-1）

            double palletWidth = palletType.getWidth();
            double palletLength = palletType.getLength();
            Map<String, Object> rowAncColMap = new HashMap<>();
            rowAncColMap.put("x_left_parent_pallet_col", 1);
            rowAncColMap.put("x_right_parent_pallet_col", (int) Math.ceil(palletLength / partInterval));
            rowAncColMap.put("y_top_parent_pallet_row", 1);
            rowAncColMap.put("y_bottom_parent_pallet_row", (int) Math.ceil(palletWidth / partInterval));


            Map<String, Object> rowAndColMap = palletizerStrategySub.getRangeIntersection(stationNo3.getStationNo(),palletBasic, rowAncColMap, partInterval,
                    placeParams, partMatrix, isDoubleGrab, safeDistanceGrids, suckerSafeDistanceGrids);

            //通过端拾器限制确定后的工件在托盘可以放置范围
            int canUsePalletLeftCol = 1;
            int canUsePalletRightCol = (int) Math.ceil(palletLength / partInterval);
            int canUsePalletTopRow = 1;
            int canUsePalletBottomRow = (int) Math.ceil(palletWidth / partInterval);

            if (rowAndColMap != null && rowAndColMap.size() > 0) {
                canUsePalletLeftCol = StringUtils.getIntegerValue(rowAndColMap.get("x_left_parent_pallet_col"));
                canUsePalletRightCol = StringUtils.getIntegerValue(rowAndColMap.get("x_right_parent_pallet_col"));
                canUsePalletTopRow = StringUtils.getIntegerValue(rowAndColMap.get("y_top_parent_pallet_row"));
                canUsePalletBottomRow = StringUtils.getIntegerValue(rowAndColMap.get("y_bottom_parent_pallet_row"));
            }

            //逐个查找网格区域。从托盘网格矩阵palletMatrixTemp的第（palletTopRow,palletLeftCol）网格开始到 （palletBottomRow ,palletRightCol）
            //获取托盘上对应工件数组（0，0）的对应位置
            //将palletTopRow转成数组下标应该-1，
            //再减去“工件及安全距离矩阵”中与托盘网格矩阵的重叠网格LT（partAndPalletOverlapFristRow之前已经从行号转成数组下标了），

//            int startIndexRow = canUsePalletTopRow - 1 - partAndPalletOverlapFristRow;
//            int startIndexCols = canUsePalletLeftCol - 1 - partAndPalletOverlapFristCol;

            int startIndexRow = canUsePalletTopRow ;
            int startIndexCols = canUsePalletLeftCol;
            int endIndexRow = canUsePalletBottomRow +1 - safeDistanceGrids - areaRows;
            int endIndexCols =canUsePalletRightCol +1 - safeDistanceGrids - areaCols;

            if (startIndexRow > endIndexRow || startIndexCols > endIndexCols) {
                partInPallet.setFindResult(FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR);
                return partInPallet;
            }
            if(firstGridRowBasedOnPallet > endIndexRow || firstGridRowBasedOnPallet <= startIndexRow){
                partInPallet.setFindResult(FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR);
                return partInPallet;
            }
            if(firstGridColumnBasedOnPallet > endIndexCols || firstGridColumnBasedOnPallet <= startIndexCols){
                partInPallet.setFindResult(FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR);
                return partInPallet;
            }
            //验证是否超过四角网格---------end


            /**
             * @param palletMatrix 托盘网格占用情况的二维字节数组
             * @param partMatrix 工件网格占用情况的二维字节数组
             * @param firstGridRowBasedOnPallet 工件基于托盘可码放区域第一个网格的行号
             * @param firstGridColumnBasedOnPallet 工件基于托盘可码放区域第一个网格的列号
             * @param firstGridRow 工件第一个网格行号
             * @param firstGridColumn 工件第一个网格列号
             * @param partHightMap 已码放工件及对应高度集合
             * @param placement 放置工件方式
             * @param palletBorderHeight 托盘边框高度
             * @param partThickness 工件厚度
             * @param palletPostStackPart 托盘已码放工件信息表实体
             */
            partInPallet = getOverlapSet(
                    palletMatrix,
                    partMatrix,
                    firstGridRowBasedOnPallet,
                    firstGridColumnBasedOnPallet,
                    firstGridRow,
                    firstGridColumn,
                    areaRows,
                    areaCols,
                    partMap,
                    placement,
                    palletBorderHeight,
                    partThickness, palletPostStackPart, !(sortingStrategyOfSortingType>=50));
            sucker_put_height = partInPallet.getSuckerPutHeight();
            partInPallet.setPartGridDataJson(placeParams);
        }
        //如果入参托盘基础信息实体中当前托盘端拾器动态最大释放高度不为0时，
        // 与第（3）步返回值端拾器放置高度进行比较，
        // 如果当前托盘端拾器动态最大释放高度小于端拾器放置高度，返回-1表示端拾器碰撞，该位置不可用，记录错误日志。
        if (sucker_max_height != 0) {
            double suckerDynamicHeight = sucker_put_height - partThickness - palletPostStackPart.getPalletized_height();
            if (sucker_max_height < suckerDynamicHeight) {
                String msg = "端拾器放置高度大于当前托盘端拾器动态最大释放高度，当前托盘端拾器动态";
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                partInPallet.setSuckerPutHeight(-1);
                return partInPallet;
            }
        }

        return partInPallet;
    }

    /**
     * 按工件流向码盘 返回托盘新位置
     * 入参： standardPart   标准工件实体、palletBasic 托盘基础信息、stationNo3 三级工位编号（托盘所在工位）、casingPart 钢板工件实体、 predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘基础信息表ID、isVerifyCanStack  是否验证可码放、requestId 请求ID
     *
     * @param standardPart                     标准工件实体
     * @param palletBasic                      托盘基础信息
     * @param stationNo3                       三级工位编号（托盘所在工位）
     * @param casingPart                       钢板工件实体
     * @param predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘基础信息表ID
     * @param isVerifyCanStack                 是否验证可码放
     * @param requestId                        请求ID
     * @return
     */
    public PalletPostStackPart getNewPositionInPallet(StandardParts standardPart, PalletBasic palletBasic,
                                                      Station stationNo3, CasingPart casingPart,
                                                      String predistributionOrVirtualBasicsId,
                                                      boolean isVerifyCanStack, String requestId, String request_log_id) {
        return getNewPositionInPallet(standardPart, palletBasic, stationNo3, casingPart, predistributionOrVirtualBasicsId,
                isVerifyCanStack, requestId, request_log_id, null, null);
    }

    public PalletPostStackPart getNewPositionInPallet(StandardParts standardPart, PalletBasic palletBasic,
                                                      Station stationNo3, CasingPart casingPart,
                                                      String predistributionOrVirtualBasicsId,
                                                      boolean isVerifyCanStack, String requestId, String request_log_id,
                                                      PalletPreAllocatePartRealtimes preAllocatePartRealtimes, VirtualPalletParts virtualPalletParts) {
        return getNewPositionInPallet(standardPart, palletBasic, stationNo3, casingPart, predistributionOrVirtualBasicsId,
                isVerifyCanStack, requestId, request_log_id, preAllocatePartRealtimes, virtualPalletParts, null);

    }

    /**
     * 按工件流向码盘 返回托盘新位置（具体实现）
     * 入参： standardPart   标准工件实体、palletBasic 托盘基础信息、stationNo3 三级工位编号（托盘所在工位）、casingPart 钢板工件实体、 predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘基础信息表ID、isVerifyCanStack  是否验证可码放、requestId 请求ID
     *
     * @param standardPart                     标准工件实体
     * @param palletBasic                      托盘基础信息
     * @param stationNo3                       三级工位编号（托盘所在工位）
     * @param casingPart                       钢板工件实体
     * @param predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘基础信息表ID
     * @param isVerifyCanStack                 是否验证可码放
     * @param requestId                        请求ID
     * @return
     */
    public PalletPostStackPart getNewPositionInPallet(StandardParts standardPart, PalletBasic palletBasic,
                                                      Station stationNo3, CasingPart casingPart,
                                                      String predistributionOrVirtualBasicsId,
                                                      boolean isVerifyCanStack, String requestId, String request_log_id,
                                                      PalletPreAllocatePartRealtimes preAllocatePartRealtimes, VirtualPalletParts virtualPalletParts, String tierNo) {
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
        keyFieldsMap.put("REQUEST_ID", request_log_id);
        PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
        Double max_weight = palletType.getMax_weight();
        double part_weight = 0;
        double pre_weight = palletBasic.getPre_weight();
        if (standardPart != null) {
            part_weight = standardPart.getPart_weight();
        } else {
            part_weight = casingPart.getPart_weight();
        }
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();

        //(4)声明变量“查找托盘位置结果集合”Map<String托盘位置编号，FindPalletPositionResultEnum findResult查找托盘位置结果>。将“查找托盘位置结果集合”添加到托盘已码放实体中。
        Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
        palletPostStackPart.setFindResultMap(findResultMap);

        //(4)根据工件尺寸类型编号和一级工位编号从“工件尺寸类型与端拾器关系表”中获取“打码失败分拣码盘要求”。
        PartSizeSucker partSizeSucker = partSizeSuckerService.getBySizeTypeNoAndStationNo(standardPart.getSize_type_no(), stationNo3.getStationNoL1());
        Integer coding_failed_demand = partSizeSucker.getCoding_failed_demand();

        int palletStrategy = palletBasic.getPallet_strategy();
        int is_mixed = palletBasic.getIs_mixed();
        String pallet_no = palletBasic.getPallet_no();
        String pallet_position_id = palletBasic.getPallet_position_id();
        String part_types = palletBasic.getPart_types();//可放置工件尺寸类型

        //如果预码放重量+入参标准工件实体中工件重量>最大码放重量，表示超重，如果入参托盘基础信息实体中“是否混码”为是，获取调用“判断是否需要更换托盘”，直接返回null
        if (max_weight>0 && pre_weight + part_weight > max_weight) {
            // “查找托盘位置结果集合”添加key为当前托盘位置编号和value为“1超重”，返回托盘已码放实体
            findResultMap.put(pallet_position_id, FindPalletPositionResultEnum.OVER_WEIGHT);

            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】托盘预码放重量加上当前工件重量超过了托盘最大码放重量", stationNo3.getStationNoL1(), null, keyFieldsMap));
            if (is_mixed == 1 && palletStrategy != 13 && palletStrategy != 14) {
                String positionId = palletBasic.getPallet_position_id();
                PalletPosition palletPosition = palletPositionService.findByID(positionId);
                String flexiblePositionGroup = palletPosition.getFlexible_position_group();
                if (StringUtils.isEmpty(flexiblePositionGroup)){
                    returnPartService.estimateIsNeedChangePallet(positionId, stationNo3, null,keyFieldsMap);
                    palletPostStackPart.setIs_pulling( true);
                }else {
                    palletPostStackPart.setIs_pulling( false);
                }
//                returnPartService.estimateIsNeedChangePallet(palletBasic.getPallet_position_id(), stationNo3, null,keyFieldsMap);
                if (3 == coding_failed_demand) {
//                    palletPostStackPart.setIs_pulling(true);
                    palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
                    return palletPostStackPart;
                } else {
                    palletPostStackPart.setIs_call_pullaway_pallet_strategy(2);
//                    palletPostStackPart.setIs_pulling(true);
                    return palletPostStackPart;
                }
            }
            return palletPostStackPart;

        }


        //如果是混码托盘，获取当前混码托盘的 父托盘已码放工件信息数据 判断 "area_no"这个字段为null的是否有任意一条预码放满的数据 如果有 直接返回null
        if (is_mixed == 1 && palletStrategy != 13 && palletStrategy != 14) {
            List<PalletPostStackPart> palletPostStackParts = palletPostStackPartService.findByPalletBasicId(palletBasic.getId());
            for (int i = 0; i < palletPostStackParts.size(); i++) {
                PalletPostStackPart palletPostStackPart1 = palletPostStackParts.get(i);
                String area_no = palletPostStackPart1.getArea_no();
                if (StringUtils.isEmpty(area_no)) {
                    int is_pre_full = palletPostStackPart1.getIs_pre_full();
                    if (is_pre_full == 1) {
                        //“查找托盘位置结果集合”添加key为当前托盘位置编号和value为“2混码托盘超高且已预码满”，返回托盘已码放实体
                        findResultMap.put(pallet_position_id, FindPalletPositionResultEnum.MIX_OVER_HEIGHT_PRE_FULL);

                        keyFieldsMap.put("PALLET_POSITION_NO", palletBasic.getPallet_position_id());
                        keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
                        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】混码托盘父托盘已经预码放满无法继续分配新的托盘，更换当前混码托盘",
                                stationNo3.getStationNoL1(), null, keyFieldsMap));
                        //更换混码盘
                        if (is_mixed == 1) {

                            String positionId = palletBasic.getPallet_position_id();
                            PalletPosition palletPosition = palletPositionService.findByID(positionId);
                            String flexiblePositionGroup = palletPosition.getFlexible_position_group();
                            if (StringUtils.isEmpty(flexiblePositionGroup)){
                                returnPartService.estimateIsNeedChangePallet(positionId, stationNo3, null,keyFieldsMap);
                                palletPostStackPart.setIs_pulling( true);
                            }else {
                                palletPostStackPart.setIs_pulling( false);
                            }

                            if (3 == coding_failed_demand) {
//                                palletPostStackPart.setIs_pulling(true);
                                palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
                                return palletPostStackPart;
                            } else {
//                                palletPostStackPart.setIs_pulling(true);
                                palletPostStackPart.setIs_call_pullaway_pallet_strategy(2);
                                return palletPostStackPart;
                            }
                        }
                        return palletPostStackPart;
                    }
                }
            }
        }

        int grab_type = 0;
        //(1)捕获异常。try捕获下列全部逻辑异常，异常块记录日志。
        if (stationNo3.getIsStackType()) {
            grab_type = standardPart.getGrab_type();//抓取工件类型
        } else {
            grab_type = casingPart.getGrab_type();
        }

        int size_type_no = standardPart.getSize_type_no();//工件尺寸类型编号
        String msg = "";


        // ReentrantLock reentrantLock = GlobalLock.palletPositionLocks.get(pallet_position_id);
        Station stationByNo = palletBasicService.getStationByNo(stationNo3.getParentId());

        keyFieldsMap.put("STATION_NO2", stationByNo.getStationNo());
        keyFieldsMap.put("STATION_NO3", stationNo3.getStationNo());
        if (StringUtils.isNotEmpty(predistributionOrVirtualBasicsId) && preAllocatePartRealtimes == null && virtualPalletParts == null) {
            // 是否（自动）分拣工位 机器人运动传送带码盘 桁架运动链板线码盘
            if (stationByNo.getIsSortingType() || Global.stationType_1401 == stationByNo.getStationTypeL1() || Global.stationType_1502 == stationByNo.getStationTypeL1()) {
                preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualBasicsId);

                if (preAllocatePartRealtimes != null) {
                    keyFieldsMap.put("TASK_NO", preAllocatePartRealtimes.getTask_no());
                    keyFieldsMap.put("CASING_MODEL", preAllocatePartRealtimes.getCasing_model());
                    keyFieldsMap.put("SORT_NUMBER", preAllocatePartRealtimes.getSort_number());
                } else {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到实时表数据", stationNo3.getStationNoL1(), null, keyFieldsMap));
                }
            } else {
                virtualPalletParts = virtualPalletPartsService.findByID(predistributionOrVirtualBasicsId);
                keyFieldsMap.put("VIRTUAL_STEEL_NO", virtualPalletParts.getVirtual_pallet_id());
                keyFieldsMap.put("CASING_MODEL", virtualPalletParts.getCasing_model());
                keyFieldsMap.put("SORT_NUMBER", virtualPalletParts.getSort_number());
            }
        }
        if (preAllocatePartRealtimes != null) {
            keyFieldsMap.put("TASK_NO", preAllocatePartRealtimes.getTask_no());
            keyFieldsMap.put("CASING_MODEL", preAllocatePartRealtimes.getCasing_model());
            keyFieldsMap.put("SORT_NUMBER", preAllocatePartRealtimes.getSort_number());
            keyFieldsMap.put("PART_FLOW", preAllocatePartRealtimes.getPart_flow());
        }
        if (virtualPalletParts != null) {
            keyFieldsMap.put("VIRTUAL_STEEL_NO", virtualPalletParts.getVirtual_pallet_id());
            keyFieldsMap.put("CASING_MODEL", virtualPalletParts.getCasing_model());
            keyFieldsMap.put("SORT_NUMBER", virtualPalletParts.getSort_number());
            keyFieldsMap.put("PART_FLOW", virtualPalletParts.getPart_flow());
        }

        keyFieldsMap.put("PART_MODEL", standardPart.getPart_model());
        List<PartSizeType> partSizeTypeList = partSizeTypeService.findListByField("sizeTypeNo", standardPart.getSize_type_no());
        if (partSizeTypeList != null && partSizeTypeList.size() > 0) {
            for (PartSizeType partSizeType : partSizeTypeList) {
                if (1 == partSizeType.getStatus()) {
                    keyFieldsMap.put("SIZE_TYPE_NO", partSizeType.getSizeTypeName());
                    break;
                }
            }
        }
//        keyFieldsMap.put("SIZE_TYPE_NO", standardPart.getSize_type_no());
//        keyFieldsMap.put("PART_FLOW", standardPart.getPart_flow());
        keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_id);
        keyFieldsMap.put("PALLET_NO", pallet_no);


        try {
            /*if (reentrantLock != null) {
                reentrantLock.lock();
            }*/
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘新位置开始", stationNo3.getStationNoL1(), null, keyFieldsMap));
            //(2)捕获异常。try捕获下列全部逻辑异常，异常块记录日志。
            //(3)根据托盘位置编号获取托盘位置锁.从全局“托盘位置锁集合”变量中取得该托盘位置编号对应的锁对象GlobalLock.palletPositionLocks .get(String pallet_no)。通过代码“lock.lock();”取得托盘位置锁。
            //(4)调用“判断是否请求同一工件位置”方法，如果返回值不是null，直接返回该值。
            palletPostStackPart = palletizerStrategySub.estimateExistingPosition(requestId, stationNo3.getStationNoL1());
            if (palletPostStackPart != null) {
                return palletPostStackPart;
            } else {
                palletPostStackPart = new PalletPostStackPart();
                palletPostStackPart.setFindResultMap(findResultMap);
            }
            // log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘新位置①", stationNo3.getStationNoL1(), null, keyFieldsMap));
            //(4)判断托盘是否能放置当前工件尺寸类型的工件。从入参标准工件实体中获取“工件尺寸类型编号”，从入参托盘基础信息实体中获取“可放置工件尺寸类型”。
            // 如果“可放置工件尺寸类型”不包含“工件尺寸类型编号”，直接返回null。
            if (!part_types.contains(size_type_no + "")) {
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘新位置4：托盘可放置工件尺寸类型不包含当前工件尺寸类型", stationNo3.getStationNoL1(), null, keyFieldsMap));
                findResultMap.put(pallet_position_id, FindPalletPositionResultEnum.PALLET_UNABLE_PLACE_SIZE_PART);
                return palletPostStackPart;
            }

            //(5)获取托盘的网格占用情况。
            // 如果入参托盘基础信息实体中父托盘ID有值，
            // 那么根据父托盘ID从“托盘基础信息表”中获取父托盘基础信息实体。
            // 调用“调取缓存数据通用方法”中getPalletGridData方法获取托盘网格占用情况。参数为托盘基础信息实体中托盘编号。
            PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
            Integer findPositionType = palletPosition.getFind_position_type();
            // log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘新位置5", stationNo3.getStationNoL1(), null, keyFieldsMap));
            String stationNoL1 = stationNo3.getStationNoL1();
            //log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘新位置6", stationNo3.getStationNoL1(), null, keyFieldsMap));
            JSONObject palletGridData = casingService.getPalletGridData(pallet_no, tierNo, stationNo3.getStationNoL1());
            if (palletGridData == null || palletGridData.size() <= 0) {
                msg = "调用返回托盘网格占用情况size为0";
                log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                palletPostStackPart.setPart_position_no(0);
                return palletPostStackPart;
            }

            String includeSuckerPK = "";
            if (stationNo3.getIsSortingType()) {
                int sort_number = casingPart.getSort_number();
                String casing_id = casingPart.getCasing_id();
                Casings casings = casingService.findByID(casing_id);
                String casing_model = casings.getCasing_model();
                includeSuckerPK = casing_model + "," + sort_number + "," + stationNo3.getStationNoL1();
            } else {
                includeSuckerPK = stationNo3.getStationNoL1();
            }

            //(14)定义“当前托盘中工件位置对象”（partInPallet）。
            PartInPallet partInPallet = new PartInPallet();


            //(8)获取带端拾器工件网格占用情况
            // 调用“调取缓存数据通用方法”中getPartGridData方法获取。
            // 如果一级工位类型为1201（桁架分拣到静止链板线）工件安全距离网格等级为2，否则为1。
            int safeDistanceGrids = 1;
            if (stationNo3.getStationTypeL1() == 1201) {
                safeDistanceGrids = 2;
            }
            int partInterval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));
            int useSafeDistanceGrids = palletBasic.getPart_interval() / partInterval;
            // 如果放置工件方式为2，端拾器安全距离网格数0；
            // 如果放置工件方式为3，
            // 端拾器安全距离网格数与工件安全距离网格等级相同。

            // 如果返回值code不是0，生成错误日志，直接返回null。否则使用0索引数据。
            //端拾器安全距离网格数
            int suckerSafeDistanceGrids = 0;
            if (palletBasic.getPut_part_type() == null) {
                msg = "调用【返回托盘新位置】数据接口异常，数据表“托盘基础信息表”中配置的“放置工件方式”不能为空";
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                return palletPostStackPart;
            }
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘新位置③", stationNo3.getStationNoL1(), null, keyFieldsMap));
            //放置工件方式 1：凌空固定高度放置工件，2：凌空计算最小高度放置工件，3：按当前垛高度放置工件
            int put_way = palletBasic.getPut_part_type();
            if (put_way == 3) {
                suckerSafeDistanceGrids = safeDistanceGrids;
            }
            String part_model = standardPart.getPart_model();

            JSONObject partGridData = palletBasicService.getPartGridData(part_model, safeDistanceGrids, includeSuckerPK, suckerSafeDistanceGrids, stationNoL1);
            //   log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回工件信息", stationNo3.getStationNoL1(),  JSON.toJSONString(standardPart) + JSON.toJSONString(partGridData) , keyFieldsMap));
            if (partGridData == null || partGridData.isEmpty()) {
                msg = "调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口获取数据失败，返回数据为空";
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                palletPostStackPart.setPart_position_no(0);
                return palletPostStackPart;
            }
            Integer code = partGridData.getInteger("code");
            if (code != 0) {
                msg = "调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口获取数据失败," + partGridData.getString("message");
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                palletPostStackPart.setPart_position_no(0);
                return palletPostStackPart;
            }
            //否则遍历返回值中“工件放置参数列表”，
            //带端拾器工件网格占用情况
            JSONObject partGridDataJson = null;
            JSONArray placeParamsList = partGridData.getJSONArray("placeParams");
            boolean isDoubleGrab = partGridData.getBoolean("isDoubleGrab");
//            byte[][] partGridDataByte = JSONUtil.getJsonArrayByte(partGridData.getJSONArray("gridData"));
            int[][] partGridDataByte = JSON.parseObject(JSON.toJSONString(partGridData.getJSONArray("gridData")), int[][].class);
            int[][] palletMatrix = JSON.parseObject(JSON.toJSONString(palletGridData.getJSONArray("gridData")), int[][].class);
            double part_length = standardPart.getPart_length();
            Object[] returnPalletNewPosition = new Object[6];
            FindPalletPositionResultEnum findResult = null;
            int count = 0;
            int countOverPallet = 0;
            int count1201Null = 0;
            Double placeAngle = 0.0;//工件顺时针放置角度
            double offsetX = 0;
            double offsetY = 0;
            Double partAngle = 0.0;//查找工件位置使用的旋转角度

            //使用0度计算工件长、宽与网格之间的差值
            double partLandscape = placeParamsList.getJSONObject(0).getDouble("partLandscape");//工件横向长度
            double partPortrait = placeParamsList.getJSONObject(0).getDouble("partPortrait");//工件纵向长度
            int areaRows = placeParamsList.getJSONObject(0).getInteger("areaRows");
            int areaCols = placeParamsList.getJSONObject(0).getInteger("areaCols");
            offsetX = areaCols * partInterval - partLandscape;
            offsetY = areaRows * partInterval - partPortrait;

            //(6)获取托盘是否混码isMixed。通过入参“托盘基础信息”（palletBasic）获取。
            int isMixed = is_mixed;//0否，1是
            //获取托盘限制高度palletMaxHeight。通过“托盘类型配置表”查询，查询条件：“托盘类型配置表”ID等于入参“托盘基础信息”（palletBasic）的“托盘类型ID”。
            double palletMaxHeight = palletType.getMax_height();

            //(6)获取托盘四角网格号。
            // ①　获取托盘是否存在子托盘。根据入参三级工位实体中的ID从“托盘位置配置表”、“工位托盘关系表”中获取“父托盘位置ID”为入参托盘基础信息实体中托盘位置ID的数据，如果有数据，表示存在子盘，如果没有数据表示没有子盘。
//            List<Map<String,Object>> sonPallets = palletPositionService.findSonPalletByParentPalletAndStation(stationNo3.getId(),palletBasic.getPallet_position_id());
            PalletPreAllocatePartRealtimes preAllocatePartRealtimes1 = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualBasicsId);
            String sort_station = "";
            if (preAllocatePartRealtimes1 == null) {
                VirtualPalletParts byID = virtualPalletPartsService.findByID(predistributionOrVirtualBasicsId);
                sort_station = byID.getSort_station_no3();
            } else {
                sort_station = preAllocatePartRealtimes1.getSort_station();
            }
            List<Map<String, Object>> rowAndColMapList = new ArrayList<>();
            String getRangeIntersectionStationNo = stationNo3.getStationNo();
            if (stationNo3.getIsSortingType() && !sort_station.equals(stationNo3.getStationNo())) {
                Station newStationNo3 = stationService.findByID(sort_station);
                getRangeIntersectionStationNo = newStationNo3.getStationNo();
                rowAndColMapList = palletizerStrategySub.getFourAnglesGridding(standardPart, casingPart, palletBasic, newStationNo3, predistributionOrVirtualBasicsId);
            } else {
                rowAndColMapList = palletizerStrategySub.getFourAnglesGridding(standardPart, casingPart, palletBasic, stationNo3, predistributionOrVirtualBasicsId);
            }
            String subPalletPositionNo = "";
            boolean isBySucker = false;//是否由于端拾器受限，只针对混码托盘
            rowAndColloop:
            for (Map<String, Object> map : rowAndColMapList) {
                int y_top_parent_pallet_row = StringUtils.getIntegerValue(map.get("y_top_parent_pallet_row"));
                int y_bottom_parent_pallet_row = StringUtils.getIntegerValue(map.get("y_bottom_parent_pallet_row"));
                int x_left_parent_pallet_col = StringUtils.getIntegerValue(map.get("x_left_parent_pallet_col"));
                int x_right_parent_pallet_col = StringUtils.getIntegerValue(map.get("x_right_parent_pallet_col"));

                msg = "【返回托盘新位置】请求托盘的四角网格号为【" + x_left_parent_pallet_col + "】,【" + x_right_parent_pallet_col + "】," +
                        "【" + y_top_parent_pallet_row + "】,【" + y_bottom_parent_pallet_row + "】";
                log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));

                subPalletPositionNo = map.get("sub_pallet_no") == null ? "" : StringUtils.getStringValue(map.get("sub_pallet_no"));
                for (int i = 0; i < placeParamsList.size(); i++) {
                    count++;
                    partAngle = (double) (i * 90);
                    partGridDataJson = placeParamsList.getJSONObject(i);
                    Boolean available = partGridDataJson.getBoolean("available");//该工件放置角度的相关参数是否可用
                    // 如果第一个索引的数据“该工件放置角度的相关参数是否可用”为否，生成错误日志，直接返回null。
                    if (!available) {
                        if (Double.compare(partAngle, 0) == 0) {
                            msg = "【返回托盘新位置】请求工件网格占用情况第一个角度的工件不可用";
                            log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                            return null;
                        } else {
                            countOverPallet++;
                            continue;
                        }
                    }

                    placeAngle = partGridDataJson.getDouble("placeAngle");
                    partGridData.put("placeParams", partGridDataJson);
                    String toString = JSON.toJSONString(partGridData, SerializerFeature.WriteMapNullValue);

                    //如果该放置工件角度的相关参数是否可用为true，调用“转换工件二维数组”方法，获取转换后的二维数组，再次调用“根据放置工件方式寻找位置方法”
                    //  log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】根据放置工件方式寻找位置开始【" + partAngle + "】度转换二维数组前", stationNo3.getStationNoL1(), toString, keyFieldsMap));
                    int[][] partGridDataByteTemp = palletizerStrategySub.transitionArray(partGridDataByte, partAngle, stationNoL1);
                    //  log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】根据放置工件方式寻找位置开始【" + partAngle + "】度转换二维数组后", stationNo3.getStationNoL1(), toString, keyFieldsMap));


                    Map<String, Object> rowAndColMap = palletizerStrategySub.getRangeIntersection(getRangeIntersectionStationNo,palletBasic, map, partInterval,
                            partGridDataJson, partGridDataByteTemp, isDoubleGrab, safeDistanceGrids, suckerSafeDistanceGrids);

                    if(rowAndColMap != null ){
                        String partGridDataJsonStr = JSONObject.toJSONString(partGridDataJson);
                        msg = "【返回托盘新位置】IICP返回的工件信息报文";
                        log.debug(logService.formatMap(msg, stationNoL1,partGridDataJsonStr, keyFieldsMap));
                        String rowAndColMapJsonStr = JSONObject.toJSONString(rowAndColMap);
                        msg = "【返回托盘新位置】请求托盘可使用的四角网格号为报文内容";
                        log.debug(logService.formatMap(msg, stationNoL1,rowAndColMapJsonStr, keyFieldsMap));
                    }

                    //(13)如果是混码，调用“混码方法”。否则，根据放置工件方式执行对应逻辑。根据以上步骤调用“根据放置工件方式寻找位置方法”。将方法返回值赋值给“当前托盘中工件位置对象”。
                    if (1 == isMixed && palletStrategy != 13 && palletStrategy != 14) {
                        int firstGridRow = StringUtils.getIntegerValue(partGridDataJson.get("firstGridRow"));
                        int firstGridColumn = StringUtils.getIntegerValue(partGridDataJson.get("firstGridColumn"));
                        areaRows = StringUtils.getIntegerValue(partGridDataJson.get("areaRows"));
                        areaCols = StringUtils.getIntegerValue(partGridDataJson.get("areaCols"));
                        partInPallet = mixMatching(palletMatrix, partGridDataByteTemp, firstGridRow, firstGridColumn,
                                areaRows, areaCols, y_top_parent_pallet_row, y_bottom_parent_pallet_row, x_left_parent_pallet_col,
                                x_right_parent_pallet_col, palletType.getHeight(), palletType.getMax_height(),palletType.getMax_qty(),
                                useSafeDistanceGrids, standardPart.getPart_thickness(), palletBasic.getPallet_no(), subPalletPositionNo, rowAndColMap);
                    } else {
                        //(9)根据放置工件方式执行对应逻辑。
                        // 根据以上步骤调用“根据放置工件方式寻找位置方法”。
                        partGridData.put("gridData", partGridDataByteTemp);
                        partInPallet = palletizerStrategySub.returnPalletNewPosition(standardPart, palletBasic,
                                stationNo3.getStationNo(), casingPart, palletGridData, partGridData, y_top_parent_pallet_row,
                                y_bottom_parent_pallet_row, x_left_parent_pallet_col, x_right_parent_pallet_col, predistributionOrVirtualBasicsId, rowAndColMap);

                    }

                    //4.获取上一步返回值中的“查找托盘位置结果”，向“查找托盘位置结果集合”添加key为当前子托盘位置编号和value为“查找托盘位置结果”。
                    findResult = partInPallet.getFindResult();
                    String temporaryPallet = StringUtils.isEmpty(subPalletPositionNo) ? palletBasic.getPallet_position_id() : subPalletPositionNo;
                    //如果当前托盘当前角度没有找到位置，并且当前托盘之前有描述，那么当前不管是什么描述都不覆盖之前的描述，就用0角度的描述
                    if (findResult != FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION){
                        FindPalletPositionResultEnum findPalletPositionResultEnum = findResultMap.get(temporaryPallet);
                        if (null == findPalletPositionResultEnum){
                            findResultMap.put(temporaryPallet, findResult);
                        }
                    }else {
                        //如果当前角度找到可用位置，直接存入当前描述
                        findResultMap.put(temporaryPallet, findResult);
                    }


                    if (1 == isMixed && findResult == FindPalletPositionResultEnum.MIX_REACH_AREA_LIMITED) {
                        isBySucker = true;
                    }

                    if ((stationNo3.getStationTypeL1() == 1201 || 1 == isMixed) && palletStrategy != 13 && palletStrategy != 14) {
                        // if (returnPalletNewPosition[2].equals(-3) && 1 == isMixed) {
                        //     count1201Null++;
                        //     msg = "【混码】【返回托盘新位置】请求工件未获取到已码放工件高度";
                        //     log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                        //     break;
                        // } else
                        // if (returnPalletNewPosition[2].equals(-2)) {
                        if (FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET == findResult || FindPalletPositionResultEnum.PART_SUCKER_SIZE_OVER_PALLET == findResult) {
                            countOverPallet++;
                            msg = "【返回托盘新位置】请求工件网格占用情况第一个角度的工件尺寸大于托盘尺寸并且当前工位类型为桁架分拣到静止链板线，无需继续查找位置";
                            log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                            break;
                        } else {
                            // if (returnPalletNewPosition[0].equals(0)) {
                            if (FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION != findResult) {
                                // 如果一级工位类型为1201（桁架分拣到静止链板线）// 记录没找到的调试日志
                                count1201Null++;
                                msg = "【返回托盘新位置】请求工件网格占用情况第一个角度的工件没有找到位置并且当前工位类型为桁架分拣到静止链板线，无需继续查找位置";
                                if(findPositionType == 1){
                                    keyFieldsMap.put("DETAIL","0度找不到位置，不继续查找下一角度是因为查找码放位置方式为'1按区域居中码放'");
                                }else if(1 == isMixed){
                                    keyFieldsMap.put("DETAIL","0度找不到位置，不继续查找下一角度是因为当前码盘策略未不是13,14的混码策略");
                                }else{
                                    keyFieldsMap.put("DETAIL","0度找不到位置，不继续查找下一角度是因为当前为桁架分拣到静止链板线");
                                }
                                log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                                keyFieldsMap.remove("DETAIL");
                                break;
                            } else {
                                break rowAndColloop;
                            }
                        }

                    } else {
                        //如果第（8）步返回值中端拾器放置高度为-2，表示当前工件尺寸大于托盘尺寸；记录错误日志，结束循环。
                        // if (returnPalletNewPosition[2].equals(-2)) {
                        //“查找托盘位置结果”为“3工件尺寸大于托盘”
                        if (FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET == findResult || FindPalletPositionResultEnum.PART_SUCKER_SIZE_OVER_PALLET == findResult) {
                            msg = "【返回托盘新位置】【" + partAngle + "】度工件尺寸大于托盘尺寸";
                            log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                            countOverPallet++;
                            continue;
                        } else {
                            //如果返回值端拾器放置高度不是-1或-2，
                            // 判断工件基于托盘可码放区域第一个网格的行号，如果是0，表示无可用托盘，
                            // if (returnPalletNewPosition[0].equals(0)) {
                            if (FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION != findResult) {
                                msg = "【返回托盘新位置】请求工件网格占用情况[旋转角度为:"+partAngle+"]的工件没有找到位置";
                                if(findPositionType == 1){
                                    keyFieldsMap.put("DETAIL","0度找不到位置，不继续查找下一角度是因为查找码放位置方式为'1按区域居中码放'");
                                    log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                                    keyFieldsMap.remove("DETAIL");
                                    break;
                                }else{
                                    log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                                    continue;
                                }

                            } else {
                                break rowAndColloop;
                            }
                        }
                        // }

                    }
                }
            }
            //如果是混码，并且存在端拾器受限无法放置工件的情况，不拉走托盘
            if (1 == isMixed && isBySucker) {
                palletPostStackPart.setIs_pulling(false);
                palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
                return palletPostStackPart;
            }
            //如果所有托盘都是工件大于托盘
            if(findPositionType == 1){ //查找码放位置方式为'1按区域居中码放'
                if (countOverPallet > 0 ) {
                    returnPalletNewPosition[5] = 2;
                    msg = "向视觉子系统发送【工件托盘信息】工件、端拾器和安全距离的总尺寸大于当前托盘尺寸，不可放置(查找码放位置方式为'1按区域居中码放')";
                    keyFieldsMap.put("detail", "工件长" + standardPart.getPart_length() + ",托盘长" + palletType.getLength() + ",工件宽" + standardPart.getPart_width()
                            + ",托盘宽" + palletType.getWidth());
                    log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                    return palletPostStackPart;
                }
            }else if (Global.stationType_1201 == stationNo3.getStationTypeL1() || (1 == isMixed && palletStrategy != 13 && palletStrategy != 14)) {
                if (countOverPallet == rowAndColMapList.size()) {
                    returnPalletNewPosition[5] = 2;
                    // palletPostStackPart.setIs_sort(2);
                    msg = "向视觉子系统发送【工件托盘信息】工件、端拾器和安全距离的总尺寸大于当前托盘尺寸，不可放置(当前为桁架分拣到静止链板线或者码放方式为非13,14的混码策略)";
                    keyFieldsMap.put("detail", "工件长" + standardPart.getPart_length() + ",托盘长" + palletType.getLength() + ",工件宽" + standardPart.getPart_width()
                            + ",托盘宽" + palletType.getWidth());
                    log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                    return palletPostStackPart;
                }
            } else {
                if (countOverPallet == placeParamsList.size() * rowAndColMapList.size()) {
                    returnPalletNewPosition[5] = 2;
                    // palletPostStackPart.setIs_sort(2);
                    msg = "向视觉子系统发送【工件托盘信息】工件、端拾器和安全距离的总尺寸大于当前托盘尺寸，不可放置(旋转所用角度工件均不可放下)";
                    keyFieldsMap.put("detail", "工件长" + standardPart.getPart_length() + ",托盘长" + palletType.getLength() + ",工件宽" + standardPart.getPart_width()
                            + ",托盘宽" + palletType.getWidth());
                    log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                    return palletPostStackPart;
                }
            }
            //如果1201类型和混码的所有托盘都是不可用
            if (count1201Null == rowAndColMapList.size()) {
                if (is_mixed == 1 && palletStrategy != 13 && palletStrategy != 14) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】混码托盘所有位置都无法码放工件",
                            stationNo3.getStationNoL1(), null, keyFieldsMap));
                    String positionId = palletBasic.getPallet_position_id();
                    PalletPosition palletPositionT = palletPositionService.findByID(positionId);
                    String flexiblePositionGroup = palletPositionT.getFlexible_position_group();
                    if (StringUtils.isEmpty(flexiblePositionGroup)){
                        returnPartService.estimateIsNeedChangePallet(positionId, stationNo3, null,keyFieldsMap);
                        palletPostStackPart.setIs_pulling( true);
                    }else {
                        palletPostStackPart.setIs_pulling( false);
                    }
//                    returnPartService.estimateIsNeedChangePallet(palletBasic.getPallet_position_id(), stationNo3, null,keyFieldsMap);
                    if (3 == coding_failed_demand) {
//                        palletPostStackPart.setIs_pulling(true);
                        palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
                        return palletPostStackPart;
                    } else {
//                        palletPostStackPart.setIs_pulling(true);
                        palletPostStackPart.setIs_call_pullaway_pallet_strategy(2);
                        return palletPostStackPart;
                    }
                }
                return palletPostStackPart;
            }

            boolean availablePallet = palletizerStrategySub.determineNoAvailablePallet(palletPostStackPart);
            //如果所有角度的工件都没有找到位置，记录日志，返回null,如果是混码盘只找0度的所以只判断有找位置的有几个托盘就行  并且没有找到可用位置
            if ((findPositionType == 1 || (count == placeParamsList.size() * rowAndColMapList.size()) || (is_mixed == 1 && palletStrategy != 13 && palletStrategy != 14 && count == rowAndColMapList.size())) && !availablePallet) {
                if (is_mixed == 1 && palletStrategy != 13 && palletStrategy != 14) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】混码托盘所有位置都无法码放工件",
                            stationNo3.getStationNoL1(), null, keyFieldsMap));
                    String positionId = palletBasic.getPallet_position_id();
                    PalletPosition palletPositionT = palletPositionService.findByID(positionId);
                    String flexiblePositionGroup = palletPositionT.getFlexible_position_group();
                    if (StringUtils.isEmpty(flexiblePositionGroup)){
                        returnPartService.estimateIsNeedChangePallet(positionId, stationNo3, null,keyFieldsMap);
                        palletPostStackPart.setIs_pulling( true);
                    }else {
                        palletPostStackPart.setIs_pulling( false);
                    }
//                    returnPartService.estimateIsNeedChangePallet(palletBasic.getPallet_position_id(), stationNo3, null,keyFieldsMap);
                    if (3 == coding_failed_demand) {
//                        palletPostStackPart.setIs_pulling(true);
                        palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
                        return palletPostStackPart;
                    } else {
//                        palletPostStackPart.setIs_pulling(true);
                        palletPostStackPart.setIs_call_pullaway_pallet_strategy(2);
                        return palletPostStackPart;
                    }
                }
                return palletPostStackPart;

            }
            //(10)(10)如果上一步返回值中是否分拣字段为0（当前托盘无法放置工件，暂不分拣）或2（工件尺寸超出托盘，无法分拣），
            // 将是否分拣存入palletPostStackPartBasic 实体中，将实体返回。
            //(26)如果上面返回值中“查找托盘位置结果”为“99无可用位置”或“3工件尺寸大于托盘”，返回托盘已码放实体。
            if (FindPalletPositionResultEnum.NO_AVAILABLE_POSITION == findResult || FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET == findResult ||
                    FindPalletPositionResultEnum.PART_SUCKER_SIZE_OVER_PALLET == findResult) {
                // palletPostStackPart.setIs_sort((int) returnPalletNewPosition[5]);
                return palletPostStackPart;
            }

            //如果是混码托盘，工件超出托盘数量 + 无可用位置数量等于四角网格集合数量（所有托盘都无法放置工件）返回无可用托盘
            if ((count1201Null + countOverPallet) == rowAndColMapList.size() && 1 == isMixed) {
                if (is_mixed == 1 && palletStrategy != 13 && palletStrategy != 14) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】混码托盘所有位置都无法码放工件",
                            stationNo3.getStationNoL1(), null, keyFieldsMap));
//                    returnPartService.estimateIsNeedChangePallet(palletBasic.getPallet_position_id(), stationNo3, null,keyFieldsMap);
                    String positionId = palletBasic.getPallet_position_id();
                    PalletPosition palletPositionT = palletPositionService.findByID(positionId);
                    String flexiblePositionGroup = palletPositionT.getFlexible_position_group();
                    if (StringUtils.isEmpty(flexiblePositionGroup)){
                        returnPartService.estimateIsNeedChangePallet(positionId, stationNo3, null,keyFieldsMap);
                        palletPostStackPart.setIs_pulling( true);
                    }else {
                        palletPostStackPart.setIs_pulling( false);
                    }
                    if (3 == coding_failed_demand) {
//                        palletPostStackPart.setIs_pulling(true);
                        palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
                        return palletPostStackPart;
                    } else {
//                        palletPostStackPart.setIs_pulling(true);
                        palletPostStackPart.setIs_call_pullaway_pallet_strategy(2);
                        return palletPostStackPart;
                    }
                }
                return palletPostStackPart;
            }

            //(27)根据上面返回值“托盘中工件位置对象”组装Object[]，其中0索引为“托盘中工件占用网格第一行行号”，
            // 1索引为“托盘中工件占用网格第一列列号”，2索引为“端拾器放置高度”，3索引为“工件跨行数”，4索引为“工件跨列数”，5索引为0（后面没有用到）。
            returnPalletNewPosition[0] = partInPallet.getFirstGridRow();
            returnPalletNewPosition[1] = partInPallet.getFirstGridColumn();
            returnPalletNewPosition[2] = partInPallet.getSuckerPutHeight();
            returnPalletNewPosition[3] = partInPallet.getAreaRows();
            returnPalletNewPosition[4] = partInPallet.getAreaCols();
            returnPalletNewPosition[5] = 0;
            //按区域码放，存储“r1,c1-r2,c2”的左上右下网格位置
            String areaNo = null;
            //查找码放位置方式 0：随形码放，1：按区域居中码放
            if(findPositionType==1){
                areaNo = partInPallet.getAreaNo();
            }

            //(11)将上面获取的“放置工件角度”、第（7）步获取的“端拾器1放置工件端拾器旋转角度”和“端拾器 2 放置工件端拾器旋转角度” 存入第（9）步返回值数组中。
            List<Object> objects = new ArrayList<>(Arrays.asList(returnPalletNewPosition));

            //(20)获取工件位置号。
            // 定义变量工件位置号part_position_no默认为0。
            // 如果入参托盘基础信息实体中“是否混码”为1是，需要更新当前工件在当前子托盘区域中的工件位置号。
            // 根据入参托盘基础信息实体中ID为“托盘基础信息表id”、入参标准工件实体的工件型号为“放置工件型号”，
            // 如果存在子托盘，那么使用上面获取的子托盘位置编号为“区域编号”，从“托盘已码放工件信息表”中获取工件位置号。
            // 如果有数据，赋值给变量工件位置号part_position_no。
            int part_position_no = 0;
            if (1 == isMixed && palletStrategy != 13 && palletStrategy != 14) {
                List<Map<String, Object>> palletPostStackPartList = palletPostStackPartService.getByPalletBasicIdAndPartModelAndSubPalletNo(palletBasic.getId(), part_model, subPalletPositionNo);
                if (palletPostStackPartList != null && palletPostStackPartList.size() > 0) {
                    part_position_no = StringUtils.getIntegerValue(palletPostStackPartList.get(0).get("part_position_no"));
                }
            }

            List<Object> coordDataList = new ArrayList<>();
            prepareParamsForUpdatePreStackInfos(objects, coordDataList, partGridDataJson, palletBasic, stationNo3, palletType,
                    palletPosition, offsetX, offsetY, stationNoL1);
            Object[] data = objects.toArray();
            Object[] coordData = coordDataList.toArray();
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】更新预码放信息前", stationNo3.getStationNoL1(), JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), null));
            palletPostStackPart = palletizerStrategySub.updatePreStackInfo(standardPart, palletBasic, stationNo3.getStationNo(), casingPart, predistributionOrVirtualBasicsId, data, coordData, part_position_no, requestId, subPalletPositionNo, tierNo,areaNo);
            findResultMap.put(palletBasic.getPallet_position_id(), FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION);
            palletPostStackPart.setFindResultMap(findResultMap);
            if (palletPostStackPart != null && palletPostStackPart.getPart_position_no() == 0) {
                if (is_mixed == 1 && 3 != coding_failed_demand) {
                    boolean isMixed1 = true;
                    JSONArray palletPositionNos = stationService.getPalletPositionNos(stationNo3.getStationNo(), 1, 1, null, null, null, null);
                    if (palletPositionNos != null && !palletPositionNos.isEmpty()) {
                        for (int i = 0; i < palletPositionNos.size(); i++) {
                            JSONObject jsonObject = palletPositionNos.getJSONObject(i);
                            isMixed1 = jsonObject.getBoolean("isMixed")&&isMixed1;
                        }
                    }
                    if (!isMixed1){
                        palletPostStackPart.setIs_call_pullaway_pallet_strategy(2);
                    }
                }
                return palletPostStackPart;
            }
            PalletPreStackPart palletPreStackPart = null;
            //iicpWeb:part:RequestId:taskNo_sortNumber
            // redisService.set(Global.redis_partRequestId + requestId+"$$"+palletBasic.getPallet_position_id(), JSON.toJSON(palletPostStackPart).toString(), 1000 * 60 * 3);
            if (palletPostStackPart != null) {
                palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());
                // if (palletPreStackPart != null) {
                //     redisService.set(Global.redis_partPreStackPart + requestId+"$$"+palletBasic.getPallet_position_id(), JSON.toJSON(palletPreStackPart).toString(), 1000 * 60 * 3);
                // }
            }
            redisService.addPalletDataToRedis(requestId, palletBasic.getPallet_position_id(), palletPostStackPart, palletPreStackPart);
            //  log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】--redis缓存数据--iicpWeb:part:RequestId:" + requestId, stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));

            keyFieldsMap.put("PART_POSITION_NO", palletPostStackPart.getPart_position_no());
            String detail = "预码放高度[" + palletPostStackPart.getPre_palletized_height() + "]mm，预码放数量[" + palletPostStackPart.getPre_palletized_qty() +
                    "]个，已码放高度[" + palletPostStackPart.getPalletized_height() + "]mm，已码放数量[" + palletPostStackPart.getPalletized_qty() + "]个";
            keyFieldsMap.put("DETAIL", detail);
            String pallet_detail = "托盘位置编号[" + pallet_position_id + "], 状态[启用], 就绪状态[未就绪], 码放状态[" + palletPostStackPart.getStatus() + "]，托盘剩余空间[" + palletBasic.getEmpty_grid_rate() * 100 + "]%";
            keyFieldsMap.put("PALLET_DETAIL", pallet_detail);
            // msg = "【返回托盘新位置】成功";
            //  log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘新位置结束", stationNo3.getStationNoL1(), null, keyFieldsMap));


            //(16)将第（15）步返回值返回。组装数据返回实体。组装托盘已码放工件信息表实体，直接返回。
            //(17)释放托盘位置锁。在finally代码块中通过代码“lock.unlock();”释放托盘位置锁。
        } catch (Exception e) {

            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】返回托盘新位置异常", stationNo3.getStationNoL1(), null, keyFieldsMap));

        } finally {
           /* if (reentrantLock != null) {
                reentrantLock.unlock();
            }*/
        }

        if (is_mixed == 1 && 3 != coding_failed_demand && palletStrategy != 13 && palletStrategy != 14) {
            //获取当前三级工位下所有托盘并判断是不是都是混码托盘
            boolean isMixed = true;
            JSONArray palletPositionNos = stationService.getPalletPositionNos(stationNo3.getStationNo(), 1, 1, null, null, null, null);
            if (palletPositionNos != null && !palletPositionNos.isEmpty()) {
                for (int i = 0; i < palletPositionNos.size(); i++) {
                    JSONObject jsonObject = palletPositionNos.getJSONObject(i);
                     isMixed = jsonObject.getBoolean("isMixed")&&isMixed;
                }
            }
            if (!isMixed){
                palletPostStackPart.setIs_call_pullaway_pallet_strategy(2);
            }

        }

        return palletPostStackPart;
    }


    /**
     * 不考虑端拾器及其安全距离放置工件方法
     *
     * @param palletMatrix          托盘网格占用情况的二维字节数组
     * @param partMatrix            工件网格占用情况的二维字节数组
     * @param firstGridRow          工件第一个网格行号
     * @param firstGridColumn       工件第一个网格列号
     * @param areaRows              工件水平方向跨区域数
     * @param areaCols              工件垂直方向跨区域数
     * @param safeDistanceGrids     工件安全距离网格等级
     * @param suckerPlacementHeight 端拾器放置高度
     * @param palletTopRow          上方在父托盘网格行号
     * @param palletBottomRow       托盘下方在父托盘网格行号
     * @param palletLeftCol         托盘左方在父托盘网格列号
     * @param palletRightCol        托盘右方在父托盘网格列号
     * @return Object[] 工件基于托盘可码放区域第一个网格的行号firstGridRowBasedOnPallet,
     * 列号firstGridColumnBasedOnPallet，
     * 端拾器放置高度suckerPlacementHeight
     * @author zhangyong
     * @date 2023年06月21日
     */
    public PartInPallet alongShapePattern1(int[][] palletMatrix, int[][] partMatrix, int firstGridRow, int firstGridColumn,
                                           int areaRows, int areaCols, int safeDistanceGrids, double suckerPlacementHeight, int palletTopRow,
                                           int palletBottomRow, int palletLeftCol, int palletRightCol, Map<String, Object> rowAndColMap) {
        return alongShapePattern(palletMatrix, partMatrix, 1, firstGridRow, firstGridColumn, areaRows, areaCols,
                safeDistanceGrids, null, null, suckerPlacementHeight, null,
                null, palletTopRow, palletBottomRow, palletLeftCol, palletRightCol, rowAndColMap);
    }

    /**
     * 考虑端拾器及其安全距离与周边工件放置高度放置工件方法
     *
     * @param palletMatrix       托盘网格占用情况的二维字节数组
     * @param partMatrix         工件网格占用情况的二维字节数组
     * @param firstGridRow       工件第一个网格行号
     * @param firstGridColumn    工件第一个网格列号
     * @param areaRows           工件水平方向跨区域数
     * @param areaCols           工件垂直方向跨区域数
     * @param safeDistanceGrids  工件安全距离网格等级
     * @param partHightMap       已码放工件及对应高度集合
     * @param suckerMaxHeight    当前托盘端拾器动态最大释放高度
     * @param partThickness      工件厚度
     * @param palletBorderHeight 托盘边框高度
     * @param palletTopRow       上方在父托盘网格行号
     * @param palletBottomRow    托盘下方在父托盘网格行号
     * @param palletLeftCol      托盘左方在父托盘网格列号
     * @param palletRightCol     托盘右方在父托盘网格列号
     * @return Object[] 工件基于托盘可码放区域第一个网格的行号firstGridRowBasedOnPallet,
     * 列号firstGridColumnBasedOnPallet，
     * 端拾器放置高度suckerPlacementHeight
     * @author zhangyong
     * @date 2023年06月21日
     */
    public PartInPallet alongShapePattern2(int[][] palletMatrix, int[][] partMatrix, int firstGridRow,
                                           int firstGridColumn, int areaRows, int areaCols, int safeDistanceGrids,
                                           Map<Integer, Double> partHightMap, double suckerMaxHeight, double partThickness,
                                           double palletBorderHeight, int palletTopRow,
                                           int palletBottomRow, int palletLeftCol, int palletRightCol, Map<String, Object> rowAndColMap) {
        return alongShapePattern(palletMatrix, partMatrix, 2, firstGridRow, firstGridColumn, areaRows, areaCols,
                safeDistanceGrids, partHightMap, suckerMaxHeight, null, partThickness,
                palletBorderHeight, palletTopRow, palletBottomRow, palletLeftCol, palletRightCol, rowAndColMap);
    }

    /**
     * 考虑端拾器及其安全距离与其他摞或托盘边缘碰撞放置工件方法
     *
     * @param palletMatrix       托盘网格占用情况的二维字节数组
     * @param partMatrix         工件网格占用情况的二维字节数组
     * @param firstGridRow       工件第一个网格行号
     * @param firstGridColumn    工件第一个网格列号
     * @param areaRows           工件水平方向跨区域数
     * @param areaCols           工件垂直方向跨区域数
     * @param safeDistanceGrids  工件安全距离网格等级
     * @param partThickness      工件厚度
     * @param palletBorderHeight 托盘边框高度
     * @param palletTopRow       上方在父托盘网格行号
     * @param palletBottomRow    托盘下方在父托盘网格行号
     * @param palletLeftCol      托盘左方在父托盘网格列号
     * @param palletRightCol     托盘右方在父托盘网格列号
     * @return Object[] 工件基于托盘可码放区域第一个网格的行号firstGridRowBasedOnPallet,
     * 列号firstGridColumnBasedOnPallet，
     * 端拾器放置高度suckerPlacementHeight
     * @author zhangyong
     * @date 2023年06月21日
     */
    public PartInPallet alongShapePattern3(int[][] palletMatrix, int[][] partMatrix, int firstGridRow,
                                           int firstGridColumn, int areaRows, int areaCols, int safeDistanceGrids,
                                           double partThickness, double palletBorderHeight, int palletTopRow,
                                           int palletBottomRow, int palletLeftCol, int palletRightCol, Map<String, Object> rowAndColMap) {

        return alongShapePattern(palletMatrix, partMatrix, 3, firstGridRow, firstGridColumn, areaRows, areaCols,
                safeDistanceGrids, null, null, null, partThickness,
                palletBorderHeight, palletTopRow, palletBottomRow, palletLeftCol, palletRightCol, rowAndColMap);
    }

    /**
     * 放置工件方法
     *
     * @param palletMatrix          托盘网格占用情况的二维字节数组
     * @param partMatrix            工件网格占用情况的二维字节数组
     * @param placement             放置工件方式,
     * @param firstGridRow          工件第一个网格行号,
     * @param firstGridColumn       工件第一个网格列号,
     * @param areaRows              工件水平方向跨区域数,
     * @param areaCols              工件垂直方向跨区域数,
     * @param safeDistanceGrids     工件安全距离网格等级,
     * @param partHightMap          已码放工件及对应高度集合,
     * @param suckerMaxHeight       当前托盘端拾器动态最大释放高度,
     * @param suckerPlacementHeight 端拾器放置高度,
     * @param partThickness         工件厚度
     * @param palletBorderHeight    托盘边框高度
     * @param palletTopRow          上方在父托盘网格行号
     * @param palletBottomRow       托盘下方在父托盘网格行号
     * @param palletLeftCol         托盘左方在父托盘网格列号
     * @param palletRightCol        托盘右方在父托盘网格列号
     * @return Object[] 工件基于托盘可码放区域第一个网格的行号firstGridRowBasedOnPallet,
     * 列号firstGridColumnBasedOnPallet，
     * 端拾器放置高度suckerPlacementHeight
     * @author zhangyong
     * @date 2023年06月21日
     */
    private PartInPallet alongShapePattern(int[][] palletMatrix, int[][] partMatrix, Integer placement,
                                           Integer firstGridRow, Integer firstGridColumn, Integer areaRows,
                                           Integer areaCols, Integer safeDistanceGrids, Map<Integer, Double> partHightMap,
                                           Double suckerMaxHeight, Double suckerPlacementHeight, Double partThickness,
                                           Double palletBorderHeight, int palletTopRow,
                                           int palletBottomRow, int palletLeftCol, int palletRightCol, Map<String, Object> rowAndColMap) {
        Object[] resultArray = new Object[3];
        //(4)定义返回值“托盘中工件位置对象”（partInPallet）。
        PartInPallet partInPallet = new PartInPallet();
        partInPallet.setAreaRows(areaRows);
        partInPallet.setAreaCols(areaCols);
        //预处理托盘和工件网格数组数据
        int[][] palletMatrixTemp = getPalletMatrixTemp(palletMatrix);
        int[][] partMatrixTemp = getPartMatrixTemp(partMatrix, placement);

        //获取“工件及安全距离矩阵”所占网格的行数partSafeGridRows、列数partSafeGridCols和“工件及安全距离矩阵”占用网格总数totalPartGridNum
        int partSafeGridRows = partMatrix.length;
        int partSafeGridCols = partMatrix[0].length;

        //当placement等于1或2时，需要用不带端拾器的工件矩阵去托盘上找位置，
        //partSafeGridRows为工件纵向跨区域数加上2倍的工件安全距离网格等级，
        //partSafeGridCols为工件横向跨区域数加上2倍的工件安全距离网格等级
        if (1 == placement || 2 == placement) {
            partSafeGridRows = areaRows + 2 * safeDistanceGrids;
            partSafeGridCols = areaCols + 2 * safeDistanceGrids;
//            partSafeGridRows = areaRows;
//            partSafeGridCols = areaCols;
        } else if (3 == placement) {
            if (palletBorderHeight != 0) {
                //当placement等于3时，需要用带端拾器的工件矩阵去托盘上找位置，
                //partSafeGridRows为工件网格矩阵的行数，
                //partSafeGridCols为工件网格矩阵的列数
                partSafeGridRows = partMatrix.length;
                partSafeGridCols = partMatrix[0].length;
            } else {
                partSafeGridRows = areaRows + 2 * safeDistanceGrids;
                partSafeGridCols = areaCols + 2 * safeDistanceGrids;
            }
        }

        int totalPartGridNum = partMatrix.length * partMatrix[0].length;

        //若partSafeGridRows>palletBottomRow -palletTopRow+1或者partSafeGridCols>palletRightCol-palletLeftCol+1,停止查找区域，将0,0,-2三个元素放入object数组并返回。
        if (partSafeGridRows > palletBottomRow - palletTopRow + 1 || partSafeGridCols > palletRightCol - palletLeftCol + 1) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET);
            if (null !=palletBorderHeight && palletBorderHeight != 0 && 3 == placement) {
                partInPallet.setFindResult(FindPalletPositionResultEnum.PART_SUCKER_SIZE_OVER_PALLET);
            }
            return partInPallet;
//            resultArray[0] = 0; //row
//            resultArray[1] = 0; //cols
//            resultArray[2] = -2; //suckerPutHeight
//            return resultArray;
        }

        //获取“工件及安全距离矩阵”可切成片数partGridSplitNums
        int partGridSplitNums = (int) Math.ceil((double) totalPartGridNum / Global.MAX_NUMBER_DIGIT);

        //端拾器放置高度
        Double suckerPutHeight = 0d;

        //查找网格区域

        //获取“工件及安全距离矩阵”中与托盘网格矩阵的重叠网格LT，
        // 即（工件第一个网格行号 - 工件安全距离网格等级，工件第一个网格列号 - 工件安全距离网格等级）
        // 从行号转成数组下标应该-1（即第1行的数组下标为0，第2行的数组下标为1，第n行的数组下标为n-1）
        int partAndPalletOverlapFristRow = firstGridRow - safeDistanceGrids - 1;
        int partAndPalletOverlapFristCol = firstGridColumn - safeDistanceGrids - 1;
        if (3 == placement && palletBorderHeight != null && palletBorderHeight.compareTo(partThickness) >= 0) {
            //0为数组下标
            partAndPalletOverlapFristRow = 0;
            partAndPalletOverlapFristCol = 0;
        }

        //获取“工件及安全距离矩阵”中右侧空余列数spareCols和下侧空余行数spareRows，默认值取0；
        int spareRows = partMatrixTemp.length - firstGridRow + 1 - areaRows;
        int spareCols = partMatrixTemp[0].length - firstGridColumn + 1 - areaCols;

        //若托盘边框高度大于工件厚度且入参placement等于3时，取
        if (palletBorderHeight != null && palletBorderHeight.compareTo(partThickness) >= 0 && 3 == placement) {
            spareRows = safeDistanceGrids;
            spareCols = safeDistanceGrids;
        }

        int partMatrixTempInPalletRow = -999999;
        int partMatrixTempInPalletCols = -999999;

        //通过端拾器限制确定后的工件在托盘可以放置范围
        int canUsePalletLeftCol = palletLeftCol;
        int canUsePalletRightCol = palletRightCol;
        int canUsePalletTopRow = palletTopRow;
        int canUsePalletBottomRow = palletBottomRow;

        if (rowAndColMap != null && rowAndColMap.size() > 0) {
            canUsePalletLeftCol = StringUtils.getIntegerValue(rowAndColMap.get("x_left_parent_pallet_col"));
            canUsePalletRightCol = StringUtils.getIntegerValue(rowAndColMap.get("x_right_parent_pallet_col"));
            canUsePalletTopRow = StringUtils.getIntegerValue(rowAndColMap.get("y_top_parent_pallet_row"));
            canUsePalletBottomRow = StringUtils.getIntegerValue(rowAndColMap.get("y_bottom_parent_pallet_row"));
        }

        //逐个查找网格区域。从托盘网格矩阵palletMatrixTemp的第（palletTopRow,palletLeftCol）网格开始到 （palletBottomRow ,palletRightCol）
        //获取托盘上对应工件数组（0，0）的对应位置
        //将palletTopRow转成数组下标应该-1，
        //再减去“工件及安全距离矩阵”中与托盘网格矩阵的重叠网格LT（partAndPalletOverlapFristRow之前已经从行号转成数组下标了），

        int startIndexRow = canUsePalletTopRow - 1 - partAndPalletOverlapFristRow;
        int startIndexCols = canUsePalletLeftCol - 1 - partAndPalletOverlapFristCol;

        int tempEndRows = palletMatrixTemp.length < canUsePalletBottomRow ? palletMatrixTemp.length : canUsePalletBottomRow;
        int tempEndCols = palletMatrixTemp[0].length < canUsePalletRightCol ? palletMatrixTemp[0].length : canUsePalletRightCol;

        //结束行 = 托盘最大的行+工件矩阵下侧空白的行数-工件矩阵的行数+1
        //结束列 = 托盘最大的列+工件矩阵右侧空白的列数-工件矩阵的列数+1
        int endIndexRow = tempEndRows + spareRows - safeDistanceGrids - partMatrixTemp.length + 1;
        int endIndexCols = tempEndCols + spareCols - safeDistanceGrids - partMatrixTemp[0].length + 1;

        if (startIndexRow >= endIndexRow || startIndexCols >= endIndexCols) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR);
            return partInPallet;
        }

        boolean isPrintLog = false;
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
        areaLoop:
        for (int i = startIndexRow; i < endIndexRow; i++) {
            for (int j = startIndexCols; j < endIndexCols; j++) {
                //对网格上的所有数据进行比对，看是否可以使用（是否为-9，是否大于0，是否等于0都进行比对）
                boolean isCanUse = false;
                for (int n = 1; n <= partGridSplitNums; n++) {
                    //获取“工件及安全距离矩阵”对应的整形数值
                    long partValue = getSplitMatrixValue(partMatrixTemp, 0, 0, partMatrixTemp.length, partMatrixTemp[0].length, n);//getSplitMatrixValue(partMatrixTemp, partAndPalletOverlapFristRow, partAndPalletOverlapFristCol, partSafeGridRows, partSafeGridCols, n);
                    //获取对应托盘网格的整形数值
                    long palletValue = getSplitMatrixValue(palletMatrixTemp, i, j, i + partMatrixTemp.length, j + partMatrixTemp[0].length, n);
                    //进行“与”运算比对
                    long calResult = palletValue & partValue;
                    //有不能放置的网格
                    if (calResult != 0) {
                        break;
                    }
                    if (n == partGridSplitNums) {
                        isCanUse = true;
                        break;
                    }
                }
                if (isCanUse) {
                    if (2 == placement) {
                        //当入参placement等于2时,还需调用“获取端拾器放置高度”方法获取端拾器放置高度
                        PartInPallet getSuckerHeightPartInPallet = getOverlapSet(palletMatrix, partMatrix, i + firstGridRow, j + firstGridColumn, firstGridRow, firstGridColumn, areaRows, areaCols,
                                partHightMap, placement, palletBorderHeight, partThickness, null);
                        suckerPutHeight = getSuckerHeightPartInPallet.getSuckerPutHeight();
                        //如果端拾器放置高度小于等于入参端拾器动态最大释放高度suckerMaxHeight，则当前托盘网格区域可用
                        double suckerDynamicHeight = suckerPutHeight - partThickness;
                        if (Double.compare(suckerDynamicHeight, suckerMaxHeight) <= 0) {
                            partMatrixTempInPalletRow = i;
                            partMatrixTempInPalletCols = j;
                            isPrintLog = false;
                            partInPallet.setFindResult(FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION);
                            break areaLoop;
                        } else {
                            keyFieldsMap.put("suckerPutHeight", suckerPutHeight);
                            keyFieldsMap.put("suckerMaxHeight", suckerMaxHeight);
                            //否则，将返回值“托盘中工件位置对象”的“查找托盘位置结果”属性设置为“获取端拾器放置高度”方法返回值的“查找托盘位置结果”属性。
                            partInPallet.setFindResult(getSuckerHeightPartInPallet.getFindResult());
                            isPrintLog = true;
                        }
                    } else {
                        partMatrixTempInPalletRow = i;
                        partMatrixTempInPalletCols = j;
                        break areaLoop;
                    }
                }
            }
        }
        //组装返回值

        if (isPrintLog) {
            log.error(logService.formatMap("获取的【端拾器放置高度】大于【端拾器动态最大释放高度】", "XTJK", keyFieldsMap));
        }

        int partInPalletRow = 0;
        int partInPalletCols = 0;

        if (partMatrixTempInPalletRow != -999999 && partMatrixTempInPalletCols != -999999) {
            partInPalletRow = partMatrixTempInPalletRow + firstGridRow;
            partInPalletCols = partMatrixTempInPalletCols + firstGridColumn;
        } else {
//            resultArray[0] = 0; //row
//            resultArray[1] = 0; //cols
//            resultArray[2] = 0; //suckerPutHeight
            if (partInPallet.getFindResult() == FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION) {
                partInPallet.setFindResult(FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            }
            return partInPallet;
        }
        double returnSuckerPutHeight = -1;

        if (1 == placement) {
            //当placement等于1时，端拾器放置高度等于入参的suckerPlacementHeight
            returnSuckerPutHeight = suckerPlacementHeight;
        } else if (2 == placement) {
            //当placement等于2时，获取上面获取到的端拾器放置高度
            returnSuckerPutHeight = suckerPutHeight;
        } else if (3 == placement) {
            //当placement等于3时，端拾器放置高度等于工件厚度partThickness（此处只会被查找新区域方法调用）
            returnSuckerPutHeight = partThickness;
        }
//        resultArray[0] = partInPalletRow; //row
//        resultArray[1] = partInPalletCols; //cols
//        resultArray[2] = returnSuckerPutHeight; //suckerPutHeight
        partInPallet.setFirstGridRow(partInPalletRow);
        partInPallet.setFirstGridColumn(partInPalletCols);
        partInPallet.setSuckerPutHeight(returnSuckerPutHeight);
        return partInPallet;
    }

    /**
     * 按区域居中码放方法
     * @param palletMatrix 托盘网格矩阵
     * @param partMatrix 工件网格矩阵
     * @param placement 放置工件方式
     * @param firstGridRow 工件第一个网格行号 从1开始
     * @param firstGridColumn 工件第一个网格行号 从1开始
     * @param matrixAreaRows 工件网格行数
     * @param matrixAreaCols 工件网格列数
     * @param safeDistanceGrids 工件安全距离网格等级
     * @param partHightMap 遍历已码放工件表获取的map：工件位置号作为key，已码放高度作为value
     * @param suckerFixedHeight  端拾器固定释放高度
     * @param suckerMaxHeight  当前托盘端拾器动态最大释放高度
     * @param palletBorderHeight 托盘边框高度
     * @param standardPart 标准工件实体
     * @param  palletTopRow 托盘上方在父托盘网格行号、
     * @param  palletBottomRow 托盘下方在父托盘网格行号、
     * @param  palletLeftCol 托盘左方在父托盘网格列号 、
     * @param  palletRightCol 托盘右方在父托盘网格列号
     * @param rowAndColMap 托盘可码放工件范围交集
     * @param palletLength 托盘长度
     * @param palletWidth 托盘宽度
     * @param palletAreaRows 托盘划分区域行数
     * @param palletAreaColumns 托盘划分区域列数
     * @param pallet 托盘实体
     * @return PartInPallet
     */
    public PartInPallet areaPattern(int[][] palletMatrix, int[][] partMatrix, int placement,
                                   int firstGridRow, int firstGridColumn, int matrixAreaRows,
                                   int matrixAreaCols,int safeDistanceGrids, Map<Integer, Double> partHightMap,
                                    double suckerFixedHeight,double suckerMaxHeight,double palletBorderHeight,StandardParts standardPart,
                                    int palletTopRow,int palletBottomRow,int palletLeftCol,int palletRightCol, Map<String, Object> rowAndColMap,
                                    double palletLength,double palletWidth,int palletAreaRows,int palletAreaColumns,PalletBasic pallet) {
        String palletNo = pallet.getPallet_no();
        //(1)定义返回值“托盘中工件位置对象”（partInPallet）。
        PartInPallet partInPallet = new PartInPallet();
        partInPallet.setAreaRows(matrixAreaRows);
        partInPallet.setAreaCols(matrixAreaCols);
        int partInterval = pallet.getPart_interval();
        //(2)判断工件尺寸是否大于托盘区域尺寸。
        if ((matrixAreaRows + 2 * safeDistanceGrids) > (palletBottomRow - palletTopRow + 1) ||
                (matrixAreaCols + 2 * safeDistanceGrids) > (palletRightCol - palletLeftCol + 1)) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET);
            return partInPallet;
        }
        //(3)获取托盘可放置范围的矩形区域四角上下限值
        int canUsePalletLeftCol = palletLeftCol;
        int canUsePalletRightCol = palletRightCol;
        int canUsePalletTopRow = palletTopRow;
        int canUsePalletBottomRow = palletBottomRow;
        if (rowAndColMap != null && rowAndColMap.size() > 0) {
            canUsePalletLeftCol = StringUtils.getIntegerValue(rowAndColMap.get("x_left_parent_pallet_col"));
            canUsePalletRightCol = StringUtils.getIntegerValue(rowAndColMap.get("x_right_parent_pallet_col"));
            canUsePalletTopRow = StringUtils.getIntegerValue(rowAndColMap.get("y_top_parent_pallet_row"));
            canUsePalletBottomRow = StringUtils.getIntegerValue(rowAndColMap.get("y_bottom_parent_pallet_row"));
        }
        if (canUsePalletLeftCol >= canUsePalletRightCol || canUsePalletTopRow >= canUsePalletBottomRow) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.FOUR_ANGLES_GRIDDING_ERROR);
            return partInPallet;
        }
        //(4)获取“托盘已占用区域集合”
        Set<String> stackedData = palletPostStackPartService.getStackedByPalletId(palletNo);
        //(5)获取托盘被划分成的单个区域的长度（areaLength）和宽度（areaWidth）
//        int areaLength = (int) Math.floor(palletLength / palletAreaColumns);
//        int areaWidth = (int) Math.floor(palletWidth / palletAreaRows);
        double areaLength = palletLength / palletAreaColumns;
        double areaWidth = palletWidth / palletAreaRows;
        //工件长度、宽度、厚度
        double partLength = standardPart.getPart_length();
        double partWidth = standardPart.getPart_width();
        double partThickness = standardPart.getPart_thickness();
        int partMatrixTempInPalletRow = -999999;
        int partMatrixTempInPalletCols = -999999;
        //端拾器放置高度
        double suckerPutHeight = 0d;
        boolean isPrintLog = false;
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
        //(6)获取工件在托盘上跨区域行数和跨区域列数
//        int partsAreaRows = (int) Math.ceil((partWidth + 2 *partInterval)/areaWidth);
//        int partsAreaCols = (int) Math.ceil((partLength + 2 *partInterval)/areaLength);
        int partsAreaRows = 0;
        int partsAreaCols = 0;
        double partAndSafeDistanceWidth = partWidth + 2 *partInterval;
        double partAndSafeDistanceLength = partLength + 2 *partInterval;
        while(true){
            if(partAndSafeDistanceWidth >= areaWidth){
                partAndSafeDistanceWidth = partAndSafeDistanceWidth - areaWidth;
                partsAreaRows = partsAreaRows + 1;
            }else if(partAndSafeDistanceLength >= areaLength){
                partAndSafeDistanceLength = partAndSafeDistanceLength - areaLength;
                partsAreaCols = partsAreaCols + 1;
            }else{
                break;
            }
        }
        if(partAndSafeDistanceWidth > 0){
            partsAreaRows = partsAreaRows + 1;
        }
        if(partAndSafeDistanceLength > 0){
            partsAreaCols = partsAreaCols + 1;
        }
        //如果 跨区域行数 和 跨区域列数 大于 向下取整+0.05 需要向上取整
//        double partsAreaRowsD = (partWidth + 2 *partInterval)/areaWidth;
//        double partsAreaColsD = (partLength + 2 *partInterval)/areaLength;
//        int partsAreaRowsL = (int)Math.floor(partsAreaRowsD);
//        int partsAreaColsL = (int)Math.floor(partsAreaColsD);
//        if(partsAreaRowsL + 0.05 > partsAreaRowsD){
//            partsAreaRows = partsAreaRowsL;
//        }else{
//            partsAreaRows = partsAreaRowsL + 1;
//        }
//        if(partsAreaColsL + 0.05 > partsAreaColsD){
//            partsAreaCols = partsAreaColsL;
//        }else{
//            partsAreaCols = partsAreaColsL + 1;
//        }
        if(partsAreaRows == 0){
            partsAreaRows = 1;
        }
        if(partsAreaCols == 0){
            partsAreaCols = 1;
        }

        //(7)获取每个区域内网格的行数和区域网格列数
        double areaGridRows = (double) palletMatrix.length / palletAreaRows;
        double areaGridCols = (double) palletMatrix[0].length / palletAreaColumns;
        //获取“工件及安全距离矩阵”所占网格的行数partSafeGridRows、列数partSafeGridCols
        int partSafeGridRows = partMatrix.length;
        int partSafeGridCols = partMatrix[0].length;
        //(9)遍历托盘上区域查找位置
        int minAreaRow = -1;
        int minAreaCol = -1;
        areaLoop1:
        for (int areaRow = 1; areaRow <= palletAreaRows; areaRow++) {
            for (int areaCol = 1; areaCol <= palletAreaColumns; areaCol++) {
                if(stackedData.contains(areaRow+","+areaCol)){
                    continue;
                }
                //判断其他区域是否被占用
                boolean isCanUse = false;
                areaLoop2:
                for (int r = 1; r <= partsAreaRows; r++) {
                    for (int c = 1; c <= partsAreaCols; c++) {
                        if(stackedData.contains((areaRow+r-1)+","+(areaCol+c-1))){
                            break areaLoop2;
                        }
                        if(r == partsAreaRows && c == partsAreaCols){
                            isCanUse = true;
                        }
                    }
                }
                if(isCanUse){
                    minAreaRow = areaRow;
                    minAreaCol = areaCol;
                    //计算出获取工件放置托盘某个区域的中间位置时工件矩阵左上角基于托盘矩阵网格的坐标
                    int [] convertPalletCoordinates = convertPalletCoordinates(areaGridRows,areaGridCols,areaRow, areaCol,
                            partsAreaRows,partsAreaCols,matrixAreaRows,matrixAreaCols);
                    int convertPalletMatrixRow = convertPalletCoordinates[0];
                    int convertPalletMatrixCol = convertPalletCoordinates[1];
                    //判断工件矩形区域是否超出了四角网格范围。
                    if(convertPalletMatrixRow<canUsePalletTopRow || convertPalletMatrixRow>canUsePalletBottomRow-matrixAreaRows || convertPalletMatrixCol<canUsePalletLeftCol || convertPalletMatrixCol>canUsePalletRightCol-matrixAreaCols){
                        continue;
                    }
                    convertPalletMatrixRow = convertPalletCoordinates[0];
                    convertPalletMatrixCol = convertPalletCoordinates[1];
                    if (1 == placement){
                        partMatrixTempInPalletRow = convertPalletMatrixRow;
                        partMatrixTempInPalletCols = convertPalletMatrixCol;
                        //找到可用区域的条件。
                        break areaLoop1;
                    }else if(2 == placement){
                        //调用“获取端拾器放置高度”方法获取端拾器放置高度
                        PartInPallet getSuckerHeightPartInPallet = getOverlapSet(palletMatrix, partMatrix,
                                convertPalletMatrixRow , convertPalletMatrixCol , firstGridRow, firstGridColumn, matrixAreaRows, matrixAreaCols,
                                partHightMap, placement, palletBorderHeight, partThickness, null);
                        suckerPutHeight = getSuckerHeightPartInPallet.getSuckerPutHeight();
                        double suckerDynamicHeight = suckerPutHeight - partThickness;
                        //  当端拾器放置高度小于等于入参端拾器动态最大释放高度suckerMaxHeight，则当前托盘网格区域可用
                        if (Double.compare(suckerDynamicHeight, suckerMaxHeight) <= 0) {
                            partMatrixTempInPalletRow = convertPalletMatrixRow;
                            partMatrixTempInPalletCols = convertPalletMatrixCol;
                            isPrintLog = false;
                            partInPallet.setFindResult(FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION);
                            //找到可用区域。
                            break areaLoop1;
                        } else {
                            keyFieldsMap.put("suckerPutHeight", suckerPutHeight);
                            keyFieldsMap.put("suckerMaxHeight", suckerMaxHeight);
                            //否则，将返回值“托盘中工件位置对象”的“查找托盘位置结果”属性设置为“获取端拾器放置高度”方法返回值的“查找托盘位置结果”属性。
                            partInPallet.setFindResult(getSuckerHeightPartInPallet.getFindResult());
                            isPrintLog = true;
                        }
                    } else {
                        PartInPallet getSuckerHeightPartInPallet = getOverlapSet(palletMatrix, partMatrix,
                                convertPalletMatrixRow , convertPalletMatrixCol , firstGridRow, firstGridColumn, matrixAreaRows, matrixAreaCols,
                                partHightMap, placement, palletBorderHeight, partThickness, null);
                        if(getSuckerHeightPartInPallet.getSuckerPutHeight()>0){
                            partMatrixTempInPalletRow = convertPalletMatrixRow;
                            partMatrixTempInPalletCols = convertPalletMatrixCol;
                            //找到可用区域
                            break areaLoop1;
                        }
                    }
                }
            }
        }
        //组装返回值
        if (isPrintLog) {
            log.error(logService.formatMap("获取的【端拾器放置高度】大于【端拾器动态最大释放高度】", "XTJK", keyFieldsMap));
        }
        if (partMatrixTempInPalletRow != -999999 && partMatrixTempInPalletCols != -999999) {
        } else {
            if (partInPallet.getFindResult() == FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION) {
                partInPallet.setFindResult(FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            }
            return partInPallet;
        }
        //获取端拾器放置高度(returnSuckerPutHeight)。
        double returnSuckerPutHeight = -1;
        if (1 == placement) {
            //当placement等于1时，端拾器放置高度等于入参的suckerFixedHeight
            returnSuckerPutHeight = suckerFixedHeight;
        } else if (2 == placement) {
            //当placement等于2时，获取上面获取到的端拾器放置高度
            returnSuckerPutHeight = suckerPutHeight;
        } else if (3 == placement) {
            //当placement等于3时，端拾器放置高度等于工件厚度partThickness
            returnSuckerPutHeight = partThickness;
        }
        //返回变量“托盘中工件位置对象”（partInPallet）
        partInPallet.setAreaNo(minAreaRow+","+minAreaCol+"-"
                +(minAreaRow+partsAreaRows-1)+","+(minAreaCol+partsAreaCols-1));
        partInPallet.setFirstGridRow(partMatrixTempInPalletRow);
        partInPallet.setFirstGridColumn(partMatrixTempInPalletCols);
        partInPallet.setSuckerPutHeight(returnSuckerPutHeight);
        return partInPallet;
    }

    /**
     * 工件在区域上的左上角坐标转换成托盘矩阵上的网格方法。
     * @param areaGridRows  每个区域内网格的行数
     * @param areaGridCols  每个区域内网格的列数
     * @param areaRow 工件所在托盘区域的左上角行号
     * @param areaCol 工件所在托盘区域的左上角列号
     * @param partsAreaRows 工件在当前托盘上的最小跨行数
     * @param partsAreaCols 工件在当前托盘上的最小跨行数
     * @param partSafeGridRows 工件网格行数
     * @param partSafeGridCols 工件网格列数
     * @return
     */
    private static int[] convertPalletCoordinates( double areaGridRows,double areaGridCols,int areaRow,
                                                   int areaCol,int partsAreaRows,int partsAreaCols,
                                                   int partSafeGridRows,int partSafeGridCols) {
        int[] returnArray= new int[2];
        returnArray[0] = (int) Math.ceil((areaRow-1)*areaGridRows + (double)(partsAreaRows*areaGridRows-partSafeGridRows)/2) + 1;
        returnArray[1] = (int) Math.ceil((areaCol-1)*areaGridCols + (double)(partsAreaCols*areaGridCols-partSafeGridCols)/2) + 1;
        return returnArray;
    }
    /**
          * 按区域居中码放
          *
          */


    /**
     * 不考虑端拾器及其安全距离放置工件方法
     *
     * @param palletMatrix       托盘网格占用情况的二维字节数组
     * @param partMatrix         工件网格占用情况的二维字节数组
     * @param firstGridRow       工件第一个网格行号
     * @param firstGridColumn    工件第一个网格列号
     * @param areaRows           工件水平方向跨区域数
     * @param areaCols           工件垂直方向跨区域数
     * @param palletTopRow       上方在父托盘网格行号
     * @param palletBottomRow    托盘下方在父托盘网格行号
     * @param palletLeftCol      托盘左方在父托盘网格列号
     * @param palletRightCol     托盘右方在父托盘网格列号
     * @param palletBorderHeight 托盘边框高度
     * @param palletMaxHeight    托盘限制高度
     * @param partThickness      工件厚度
     * @param palletNo           托盘编号
     * @param subPalletNo        子托盘编号
     * @return Object[] 工件基于托盘可码放区域第一个网格的行号firstGridRowBasedOnPallet,
     * 列号firstGridColumnBasedOnPallet，
     * 端拾器放置高度suckerPlacementHeight
     * @author zhangyong
     * @date 2023年10月10日
     */
    public PartInPallet mixMatching(int[][] palletMatrix, int[][] partMatrix, int firstGridRow, int firstGridColumn,
                                    int areaRows, int areaCols, int palletTopRow, int palletBottomRow, int palletLeftCol,
                                    int palletRightCol, double palletBorderHeight, double palletMaxHeight,int palletMaxQty, int safeDistanceGrids,
                                    double partThickness, String palletNo, String subPalletNo, Map<String, Object> rowAndColMap) {
        Object[] resultArray = new Object[6];

        //(1)预处理托盘网格数组数据。组建与palletMatrix相同长度的新数组palletMatrixTemp。新数组所有值均为0。
        int[][] palletMatrixTemp = new int[palletMatrix.length][palletMatrix[0].length];
        for (int i = 0; i < palletMatrix.length; i++) {
            for (int j = 0; j < palletMatrix[i].length; j++) {
                palletMatrixTemp[i][j] = 0;
            }
        }
        //(2)定义返回值“托盘中工件位置对象”（partInPallet）。
        PartInPallet partInPallet = new PartInPallet();
        partInPallet.setAreaCols(areaCols);
        partInPallet.setAreaRows(areaRows);

        PalletBasic palletBasic = palletBasicService.findByID(palletNo);

        String station3 = stationPalletRelationService.getStation3sByPositionNo(palletBasic.getPallet_position_id());
        Station station = stationService.getStationByNo(station3);

        //(2)判断工件尺寸是否大于托盘区域尺寸。
        // 若areaRows>palletBottomRow -palletTopRow+1或者areaCols>palletRightCol-palletLeftCol+1，
        // 将“托盘中工件位置对象”的“查找托盘位置结果”属性值设置为“3工件尺寸大于托盘”，
        // “工件跨行数”属性值设置为入参“工件跨行数”，
        // “工件跨列数”属性值设置为入参“工件跨列数”。返回变量“托盘中工件位置对象”（partInPallet），结束处理。
        if ((areaRows + 2 * safeDistanceGrids) > (palletBottomRow - palletTopRow + 1) ||
                (areaCols + 2 * safeDistanceGrids) > (palletRightCol - palletLeftCol + 1)) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET);
            return partInPallet;
        }
        //(3)判断托盘是否预码满。
        // 通过“托盘已码放工件信息”表查询，查询条件：
        // 托盘基础信息表id等于入参“托盘编号”（palletNo）；是否预码满（is_pre_full）等于1是；
        // 如果入参“子托盘编号”（subPalletNo）不为空
        // ，查询条件增加区域编号等于入参“子托盘编号”（subPalletNo）。
        // 如果查询结果不为空，
        // 将“托盘中工件位置对象”的“查找托盘位置结果”属性值设置为“2混码托盘超高且已预码满”，
        // “工件跨行数”属性值设置为入参“工件跨行数”，
        // “工件跨列数”属性值设置为入参“工件跨列数”。
        // 返回变量“托盘中工件位置对象”（partInPallet），结束处理。
        String sql = "select id from pallet_post_stack_part where pallet_basic_id = '" + palletNo + "' and is_pre_full = 1";
        if (!StringUtils.isEmpty(subPalletNo)) {
            sql = sql + " and area_no = '" + subPalletNo + "'";
        }
        List<Map<String, Object>> mapList = palletPostStackPartService.findListBySql(sql, null);
        if (mapList != null && !mapList.isEmpty()) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.MIX_OVER_HEIGHT_PRE_FULL);
            String msg = "【混码】【返回托盘新位置】托盘" + palletBasic.getPallet_position_id() + "是否预码满为是";
            log.debug(logService.formatMap(msg, station.getStationNoL1(), null, null));
            return partInPallet;
        }


        //(3)获取托盘上非子托盘位置的已码放工件已码放高度和（简称父托盘工件高度和）parentPalletHeightSum。
        // 根据托盘编号从“托盘基础信息表”、“托盘已码放工件信息表”中获取区域编号为空的预码放工件高度和。
        double parentPalletHeightSum = palletPostStackPartService.getSumHeightByPalletNo(palletNo, null);
        int parentPalletizedQtySum = palletPostStackPartService.getPalletPalletizedQty(palletNo, null);

        //(3)获取当前摞高度currentPileHeight。通过“托盘已码放工件信息”表查询“已码放工件高度”字段的和，查询条件：
        double currentPileHeight = 0.0;
        int currentPileQty = 0;
        if (!StringUtils.isEmpty(subPalletNo)) {
            //①　如果入参“子托盘编号”（subPalletNo）有值。
            // 通过“托盘已码放工件信息”表查询“预码放工件高度”字段的和，
            // 查询条件：托盘基础信息表id等于入参“托盘编号”（palletNo）；区域编号等于入参“子托盘编号”（subPalletNo）。
            currentPileHeight = palletPostStackPartService.getSumHeightByPalletNoAndSubPalletNo(palletNo, subPalletNo);
            if (Double.compare(currentPileHeight, 0.0) < 0) {
                String msg = "【混码】【返回托盘新位置】当前摞高度小于0";
                log.debug(logService.formatMap(msg, station.getStationNoL1(), null, null));
//                //获取托盘已码放高度失败
//                resultArray[0] = 0; //row
//                resultArray[1] = 0; //cols
//                resultArray[2] = -3; //suckerPutHeight
//                resultArray[3] = areaRows; //areaRows
//                resultArray[4] = areaCols; //areaCols
//                resultArray[5] = 1; //issort
//                return resultArray;
            }
        } else {
            // ②　否则，通过“托盘已码放工件信息”表查询“预码放工件高度”字段的和，
            // 查询条件：托盘基础信息表id等于入参“托盘编号”（palletNo）；区域编号不等于空。
            // 分组条件：按照区域编号分组。排序条件：根据“预码放工件高度字段的和”倒序排序。如果查询结果不为空，
            // currentPileHeight值为第一条数据的“预码放高度字段的和”，否则currentPileHeight值为0。
            //B.如果入参“子托盘编号”（subPalletNo）没有值。
            //判断托盘编号下是否有子托盘。根据入参托盘编号为“父托盘位置ID”从“托盘位置配置表”中获取子托盘编号列表。
            List<PalletPosition> palletPositions = palletPositionService.findListByField("parent_position_id", palletBasic.getPallet_position_id());
            // b.如果子托盘编号列表不为空。
            if (palletPositions != null && palletPositions.size() > 0) {
                // 遍历子托盘列表。通过“托盘已码放工件信息”表查询“预码放工件高度”字段的和，查询条件：
                // ①　托盘基础信息表id等于入参“托盘编号”（palletNo）。
                // ②　区域编号等于入参“子托盘编号”（subPalletNo）。
                // 获取预码放高度字段和的最大值。
                for (PalletPosition palletPosition : palletPositions) {
                    String subId = palletPosition.getId();
                    double subPalletHeight = palletPostStackPartService.getSumHeightByPalletNoAndSubPalletNo(palletNo, subId);
                    if (subPalletHeight > currentPileHeight) {
                        currentPileHeight = subPalletHeight;
                    }
                    int subPalletizedQty = palletPostStackPartService.getPalletPalletizedQty(palletNo, subId);
                    currentPileQty += subPalletizedQty;
                }
            }
        }
        //(4)计算端拾器放置高度suckerPutHeight。
        // 端拾器放置高度等于前面步骤获取的“当前摞高度”（currentPileHeight）+入参“工件厚度”（partThickness）+“父托盘工件高度和”(parentPalletHeightSum)。
        double suckerPutHeight = currentPileHeight + partThickness + parentPalletHeightSum;
        //(5)如果前面步骤获取的“端拾器放置高度”（suckerPutHeight）大于入参“托盘限制高度”（palletMaxHeight），
        // 表示区域工件已码满，将“托盘中工件位置对象”的“查找托盘位置结果”属性值设置为“99无可用位置”，
        // “工件跨行数”属性值设置为入参“工件跨行数”，
        // “工件跨列数”属性值设置为入参“工件跨列数”。
        // 返回变量“托盘中工件位置对象”（partInPallet），结束处理。
        if (palletMaxHeight > 0 && Double.compare(suckerPutHeight, palletMaxHeight) > 0) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            return partInPallet;
        }
        if (palletMaxQty>0&&currentPileQty+parentPalletizedQtySum+1 > palletMaxQty){
            partInPallet.setFindResult(FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
            return partInPallet;
        }


        //(6)工件在托盘上第一个网格的行号 = (palletBottomRow - palletTopRow + 1 - partMatrixTemp.size())/2 + firstGridRow
        //(7)工件在托盘上第一个网格的列号 = (palletRightCol - palletLeftCol + 1- partMatrixTemp[0].size())/2 + firstGridColumn
        // int partInPalletRow = (palletBottomRow - palletTopRow + 1 - partMatrix.length)/2 + firstGridRow + palletTopRow - 1;
        int partInPalletRow = (palletBottomRow - palletTopRow + 1 - areaRows) / 2 + palletTopRow;
        // int partInPalletCols =(palletRightCol - palletLeftCol + 1- partMatrix[0].length)/2 + firstGridColumn+palletLeftCol-1;
        int partInPalletCols = (palletRightCol - palletLeftCol + 1 - areaCols) / 2 + palletLeftCol;

        //判断是否符合端拾器首先范围----start
        if (rowAndColMap != null && rowAndColMap.size() > 0) {
            int canUsePalletLeftCol = StringUtils.getIntegerValue(rowAndColMap.get("x_left_parent_pallet_col"));
            int canUsePalletRightCol = StringUtils.getIntegerValue(rowAndColMap.get("x_right_parent_pallet_col"));
            int canUsePalletTopRow = StringUtils.getIntegerValue(rowAndColMap.get("y_top_parent_pallet_row"));
            int canUsePalletBottomRow = StringUtils.getIntegerValue(rowAndColMap.get("y_bottom_parent_pallet_row"));

            if (partInPalletRow < canUsePalletTopRow || partInPalletRow + areaRows > canUsePalletBottomRow
                    || partInPalletCols < canUsePalletLeftCol || partInPalletCols + areaCols > canUsePalletRightCol) {
                String msg = "【混码】【返回托盘新位置】由于端拾器可达范围限制，托盘区域无法使用";
                log.debug(logService.formatMap(msg, station.getStationNoL1(), null, null));
                partInPallet.setFindResult(FindPalletPositionResultEnum.MIX_REACH_AREA_LIMITED);
//                resultArray[0] = 0; //row
//                resultArray[1] = 0; //cols
//                resultArray[2] = -4; //因端拾器可达范围限制，托盘区域无法使用
//                resultArray[3] = areaRows; //areaRows
//                resultArray[4] = areaCols; //areaCols
//                resultArray[5] = 1; //issort
                return partInPallet;
            }
        }
        //判断是否符合端拾器首先范围----end

        //(8)调用“获取端拾器放置高度”方法获取端拾器放置高度，
        // 参数说明：
        // 托盘网格占用二维数组为前面步骤转换后的托盘网格占用二维数组（palletMatrixTemp），
        // 当前摞高度等于前面获取的“当前摞高度”（currentPileHeight），
        // 放置工件方式为2。
        Map<Integer, Double> partHightMap = new HashMap<>();
        PartInPallet getSuckerHeightPartInPallet = getOverlapSet(palletMatrixTemp, partMatrix, partInPalletRow, partInPalletCols, firstGridRow, firstGridColumn, areaRows, areaCols,
                partHightMap, 2, palletBorderHeight, suckerPutHeight, null);
        suckerPutHeight = getSuckerHeightPartInPallet.getSuckerPutHeight();
        //(9)将工件在托盘上第一个网格的行号,工件在托盘上第一个网格的列号,端拾器放置高度三个元素放入object数组并返回。
        partInPallet.setFindResult(FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION);
        partInPallet.setFirstGridRow(partInPalletRow);
        partInPallet.setFirstGridColumn(partInPalletCols);
        partInPallet.setSuckerPutHeight(suckerPutHeight);
//        resultArray[0] = partInPalletRow; //row
//        resultArray[1] = partInPalletCols; //cols
//        resultArray[2] = suckerPutHeight; //suckerPutHeight
//        resultArray[3] = areaRows; //areaRows
//        resultArray[4] = areaCols; //areaCols
//        resultArray[5] = 1; //issort
        return partInPallet;
    }

    /**
     * 预处理托盘二维数组数据
     * 元素的值为-9（不连续的未占用网格，即为无法放置工件的网格）、大于0（工件位置已占用网格）时置为1
     * 否则取值0
     *
     * @param palletMatrix 托盘网格占用情况的二维字节数组
     */
    private int[][] getPalletMatrixTemp(int[][] palletMatrix) {
        int[][] targetArray = new int[palletMatrix.length][palletMatrix[0].length];
        // 循环遍历源数组，并将每个元素复制到目标数组
        for (int i = 0; i < palletMatrix.length; i++) {
            for (int j = 0; j < palletMatrix[i].length; j++) {
                int value = palletMatrix[i][j];
                if (value > 0 || value == -9) {
                    targetArray[i][j] = 1;
                } else {
                    targetArray[i][j] = 0;
                }
            }
        }
        return targetArray;
    }

    /**
     * 预处理工件网格二维数组数据
     * 当placement等于1或者2时  元素的值为-2（工件间安全距离网格）、大于0（工件位置已占用网格）置为1
     * 当placement等于3时 元素的值为-2（工件间安全距离网格）、-3（端拾器占用网格）、-4 、大于0（工件位置已占用网格）置为1
     * 其他值重置为0
     *
     * @param partMatrix 工件网格占用情况的二维字节数组
     * @param placement  放置工件方式
     */
    private int[][] getPartMatrixTemp(int[][] partMatrix, Integer placement) {
        int[][] targetArray = new int[partMatrix.length][partMatrix[0].length];
        // 循环遍历源数组，并将每个元素复制到目标数组
        for (int i = 0; i < partMatrix.length; i++) {
            for (int j = 0; j < partMatrix[i].length; j++) {
                int value = partMatrix[i][j];
                if (1 == placement || 2 == placement) {
                    //当placement等于1或者2时，需要用不带端拾器的工件矩阵去托盘上找位置，
                    //即将其值&2 != 0（工件间安全距离网格）、大于0（工件位置已占用网格）重置为1，
                    //其他值重置为0
                    if (value > 0) {
                        targetArray[i][j] = 1;
                    } else {
                        //取绝对值 &3 之后再 &2
                        int absValue = Math.abs(value);
                        int newValue = absValue & 3;
                        int condition = newValue & 2;
                        if (condition != 0) {
                            targetArray[i][j] = 1;
                        } else {
                            targetArray[i][j] = 0;
                        }
                    }
                } else if (3 == placement) {
                    //当placement等于3时，需要用带端拾器的工件矩阵去托盘上找位置，
                    //即将其值&6 != 0（工件间安全距离网格或端拾器占用网格）、大于0（工件位置已占用网格）重置为1，
                    //其他值重置为0。
                    if (value > 0) {
                        targetArray[i][j] = 1;
                    } else {
                        int absValue = Math.abs(value);
                        int condition = absValue & 6;
                        if (condition != 0) {
                            targetArray[i][j] = 1;
                        } else {
                            targetArray[i][j] = 0;
                        }
                    }
                }
            }
        }
        return targetArray;
    }

    /**
     * 将二维数组固定位置的值转换成long型的二进制数
     *
     * @param matrix           工件或者工件占用的托盘矩阵
     * @param offsetRow        工件或者工件占用的托盘矩阵左上角网格行号
     * @param offsetCols       工件或者工件占用的托盘矩阵左上角网格列号
     * @param partSafeGridRows 工件网格行数
     * @param partSafeGridCols 工件网格列数
     * @param splitNum         表示当前为被切分的第几片（从1开始）
     */
    private long getSplitMatrixValue(int[][] matrix, int offsetRow, int offsetCols, int partSafeGridRows,
                                     int partSafeGridCols, int splitNum) {
        //定义返回的区域数字
        long result = 0;
        //获取数组遍历的开始下标和结束下标

        int startNum = (splitNum - 1) * Global.MAX_NUMBER_DIGIT;//当前片从第几个开始
        int[] startColsAndRowArray = getColsAndRow(startNum, partSafeGridCols - offsetCols);//计算当前片开始的行号和列号
        int startIndexR = startColsAndRowArray[0];//开始行号
        int startIndexC = startColsAndRowArray[1];//开始列号

        int startIndexRow = startIndexR + offsetRow;//开始行号需要加上偏移量（从托盘的那行开始，工件的二维数组偏移量为0）
        int startIndexCols = startIndexC + offsetCols;//开始列号需要加上偏移量（从托盘的那列开始，工件的二维数组偏移量为0）
        int endIndexRow = partSafeGridRows;//如果是托盘二维数组，工件网格行数已经加上了偏移量
        int endIndexCols = partSafeGridCols;//如果是托盘二维数组，工件网格列数已经加上了偏移量

        //遍历游标
        int n = 1;
        //或操作的参数值
        long pattern = 1;
        for (int i = startIndexRow; i < endIndexRow; i++) {
            for (int j = startIndexCols; j < endIndexCols; j++) {
                if (i >= 0 && i < matrix.length && j >= 0 && j < matrix[i].length) {
                    if (matrix[i][j] > 0) {
                        result |= pattern; // 采用取或的方式设置该位
                    }
                }
                n++;
                pattern = pattern << 1;
                if (n > Global.MAX_NUMBER_DIGIT) {
                    return result;
                }
            }
            startIndexCols = offsetCols;//第一次从计算好的列开始，下一行从偏移量开始循环列数
        }
        return result;
    }

    private long getSplitMatrixValue2(int[][] matrix, int x, int y, int OffsetX, int OffsetY, int splitNum) {
        long returnValue = 0;
        //当前块第一个网格基于工件网格矩阵的网格顺序号
        int curFirstCursor = Global.MAX_NUMBER_DIGIT * (splitNum - 1);
        int min_row = x + curFirstCursor / OffsetY;
        int min_col = y + curFirstCursor % OffsetY;
        long pattern = 1;
        //遍历游标
        int cursor = 0;
        for (int x_ = min_row; x_ < x + OffsetX; x_++) {
            for (int y_ = min_col; y_ < y + OffsetY; y_++) {
                if (matrix[x_][y_] == 1) {
                    returnValue |= pattern; // 采用取或的方式设置该位
                }
                if (cursor == Global.MAX_NUMBER_DIGIT) {
                    return returnValue;
                }
                pattern = pattern << 1;
                cursor++;
            }
            min_col = y;
        }
        return returnValue;
    }

    private int[] getColsAndRow(int parmaNum, int paramCols) {
        int[] result = new int[2];
        result[0] = 0;
        result[1] = 0;
        if (parmaNum > 0) {
            int cols = parmaNum % paramCols;
//            if(cols == 0) cols = paramCols;
            int row = parmaNum / paramCols;
//            if(paramCols * row < parmaNum) row = row+1;
            result[0] = row;
            result[1] = cols;
        }
        return result;
    }

    /**
     * 获取端拾器放置高度
     *
     * @param palletMatrix                 托盘网格占用情况的二维字节数组
     * @param partMatrix                   工件网格占用情况的二维字节数组
     * @param firstGridRowBasedOnPallet    工件基于托盘可码放区域第一个网格的行号
     * @param firstGridColumnBasedOnPallet 工件基于托盘可码放区域第一个网格的列号
     * @param firstGridRow                 工件第一个网格行号
     * @param firstGridColumn              工件第一个网格列号
     * @param areaRows                     工件水平方向跨区域数
     * @param areaCols                     工件垂直方向跨区域数
     * @param partHightMap                 已码放工件及对应高度集合
     * @param placement                    放置工件方式
     * @param palletBorderHeight           托盘边框高度
     * @param partThickness                工件厚度
     * @param palletPostStackPart          托盘已码放工件信息表实体
     */
    public PartInPallet getOverlapSet(int[][] palletMatrix, int[][] partMatrix, int firstGridRowBasedOnPallet,
                                      int firstGridColumnBasedOnPallet, int firstGridRow, int firstGridColumn, Integer areaRows,
                                      Integer areaCols, Map<Integer, Double> partHightMap, int placement, Double palletBorderHeight,
                                      double partThickness, PalletPostStackPart palletPostStackPart, boolean isUsePreHeight) {

        int offsetRow = firstGridRowBasedOnPallet - firstGridRow;
        int offsetCol = firstGridColumnBasedOnPallet - firstGridColumn;

        //获取工件端拾器与已码放工件托盘重叠区域
        Set<Integer> overlapSet = new HashSet<>();
        //是否超出托盘边框
        boolean isOutPallet = false;

        for (int i = 0; i < partMatrix.length; i++) {
            for (int j = 0; j < partMatrix[0].length; j++) {
                int partValue = partMatrix[i][j];
                int absPartValue = Math.abs(partValue);
                if (partValue < 0 && (absPartValue & 4) != 0) {
                    int palletRow = i + offsetRow;
                    int palletCols = j + offsetCol;
                    //如果r+offsetRow-2<0、c+offsetCol-2<0、
                    //r+offsetRow-2>=palletMatrix行数
                    //c+offsetCol-2>=palletMatrix列数，说明端拾器超出了托盘边缘
                    if (palletRow < 0 || palletRow >= palletMatrix.length || palletCols < 0 || palletCols >= palletMatrix[0].length) {
                        isOutPallet = true;
                    } else {
                        int palletValue = palletMatrix[palletRow][palletCols];
                        if (palletValue > 0 && partHightMap.containsKey(palletValue) && partHightMap.get(palletValue) > 0) {
                            overlapSet.add(palletValue);
                        }
                    }
                }

            }
        }

        Double returnCurrentPileHeight = partThickness;//本摞高度
        Double returnPalletBorderHeight = 0d;//边框高度
        Double returnOtherPileHeight = 0d;//端拾器与周边工件相交网格已码放高度的最大值

        //当托盘已码放工件信息表实体palletPostStackPart不为空时,本摞高度为本摞已码放高度加上单个工件厚度partThickness
        if (palletPostStackPart != null) {
            if (isUsePreHeight) {
                returnCurrentPileHeight += palletPostStackPart.getPre_palletized_height();
            } else {
                returnCurrentPileHeight += palletPostStackPart.getPalletized_height();
            }
        }
        //如果端拾器超出了托盘边缘时，边框高度值为palletBorderHeight
        if (isOutPallet) {
            returnPalletBorderHeight = palletBorderHeight;
        }
        //只有当放置工件方式placement等于2时考虑该项。当overlapSet不为空时，遍历overlapSet获取partHightMap中对应工件的已码放高度最大值
        if (2 == placement && overlapSet.size() > 0) {
            for (int i : overlapSet) {
                if (partHightMap.containsKey(i)) {
                    Double palletizedHeight = partHightMap.get(i);
                    if (palletizedHeight.compareTo(returnOtherPileHeight) > 0) {
                        returnOtherPileHeight = palletizedHeight;
                    }
                }
            }
        }

        //(4)创建返回值“托盘中工件位置对象”并赋值。
        PartInPallet partInPallet = new PartInPallet();

        if (1 == placement) { //①　当放置工件方式placement等于1时，执行以下逻辑：
            partInPallet.setSuckerPutHeight(-1);
        } else if (2 == placement) { //②　当放置工件方式placement等于2时，执行以下逻辑：
            //A.“托盘中工件位置对象”的“端拾器放置高度”属性赋值为本摞高度、边框高度和端拾器与周边工件相交网格已码放高度的最大值三个值中的最大值。
            Double suckerPutHeight = Math.max(returnCurrentPileHeight, Math.max(returnPalletBorderHeight, returnOtherPileHeight));
            partInPallet.setSuckerPutHeight(suckerPutHeight);
            //B.如果“端拾器放置高度”等于“端拾器与周边工件相交网格已码放高度”，
            // “托盘中工件位置对象”的“干涉工件码放最高工件摞高度”属性赋值为“端拾器与周边工件相交网格已码放高度”，
            // “托盘中工件位置对象”的“查找托盘位置结果”属性赋值为“7端拾器碰其他摞工件”。
            if (suckerPutHeight.compareTo(returnOtherPileHeight) == 0) {
                partInPallet.setOtherPileHeight(returnOtherPileHeight);
                partInPallet.setFindResult(FindPalletPositionResultEnum.SUCKER_HIT_OTHER_PILES);
            }
            //C.如果“端拾器放置高度”等于“边框高度”，“托盘中工件位置对象”的“托盘边框高度”属性赋值为“边框高度”，
            // “托盘中工件位置对象”的“查找托盘位置结果”属性赋值为“6端拾器碰边框”。
            if (suckerPutHeight.compareTo(returnPalletBorderHeight) == 0) {
                partInPallet.setPalletBorderHeight(returnPalletBorderHeight);
                partInPallet.setFindResult(FindPalletPositionResultEnum.SUCKER_HIT_BORDER);
            }
        } else if (3 == placement) {//③　当放置工件方式placement等于3时，执行以下逻辑：
            //A.端拾器放置高度为“本摞高度”。
            partInPallet.setSuckerPutHeight(returnCurrentPileHeight);
            //B.如果“重叠网格集合”（overlapSet）不为空，说明端拾器与其他已放置工件重叠，
            // 将“托盘中工件位置对象”的“端拾器放置高度”属性赋值为-1，
            // “托盘中工件位置对象”的“干涉工件码放最高工件摞高度”属性赋值为“端拾器与周边工件相交网格已码放高度”，
            // “托盘中工件位置对象”的“查找托盘位置结果”属性赋值为“7端拾器碰其他摞工件”；
            if (overlapSet.size() > 0) {
                partInPallet.setSuckerPutHeight(-1);
                partInPallet.setFindResult(FindPalletPositionResultEnum.SUCKER_HIT_OTHER_PILES);
            } else {
                //C.如果端拾器放置高度小于边框高度，将“托盘中工件位置对象”的“端拾器放置高度”属性赋值为-1，
                // “托盘中工件位置对象”的“托盘边框高度”属性赋值为“边框高度”，
                // “托盘中工件位置对象”的“查找托盘位置结果”属性赋值为“6端拾器碰边框”。
                if (returnCurrentPileHeight < returnPalletBorderHeight) {
                    partInPallet.setSuckerPutHeight(-1);
                    partInPallet.setPalletBorderHeight(returnPalletBorderHeight);
                    partInPallet.setFindResult(FindPalletPositionResultEnum.SUCKER_HIT_BORDER);
                }
            }
        }
        //(5)返回变量“托盘中工件位置对象”。
        return partInPallet;
    }

    public PartInPallet getOverlapSet(int[][] palletMatrix, int[][] partMatrix, int firstGridRowBasedOnPallet,
                                      int firstGridColumnBasedOnPallet, int firstGridRow, int firstGridColumn, Integer areaRows,
                                      Integer areaCols, Map<Integer, Double> partHightMap, int placement, Double palletBorderHeight,
                                      double partThickness, PalletPostStackPart palletPostStackPart) {
        return getOverlapSet(palletMatrix, partMatrix, firstGridRowBasedOnPallet, firstGridColumnBasedOnPallet, firstGridRow, firstGridColumn, areaRows, areaCols, partHightMap, placement, palletBorderHeight, partThickness, palletPostStackPart, true);
    }

    /**
     * 9.2.1.准备更新预码放信息的输入参数
     *
     * @param data             List<Object> 工件在托盘中的位置
     * @param coordData        List<Object> 工件码放坐标
     * @param partGridDataJson JSONObject 带端拾器工件网格占用情况
     * @param palletBasic      PalletBasic 托盘基础信息
     * @param stationNo3       Station 三级工位实体
     * @param palletType       PalletType 托盘类型实体
     * @param palletPosition   PalletPosition 托盘位置实体
     * @param offsetX          Double 工件0度时横向补偿值
     * @param offsetY          Double 工件0度时纵向补偿值
     */
    public void prepareParamsForUpdatePreStackInfos(List<Object> data, List<Object> coordData, JSONObject partGridDataJson,
                                                    PalletBasic palletBasic, Station stationNo3, PalletType palletType,
                                                    PalletPosition palletPosition, Double offsetX, Double offsetY,
                                                    String logStationNo) {
        String msg = "";
        //（1）获取以下变量：
        //“工件第一个网格行号”（firstGridRow）为入参“工件在托盘中的位置”索引0的数据。
        //“工件第一个网格列号”（firstGridColumn）为入参“工件在托盘中的位置”索引1的数据。
        //“端拾器放置高度”（suckerPutHeight）为入参“工件在托盘中的位置”索引2的数据。
        //“工件跨行数”（areaRows）为入参“工件在托盘中的位置”索引3的数据。
        //“工件跨列数”（areaCols）为入参“工件在托盘中的位置”索引4的数据。
        //“是否分拣”(isSort)为入参“工件在托盘中的位置”索引5的数据。
        //“端拾器1基于工件左上角的放置点坐标X”（putX）为入参“带端拾器工件网格占用情况”key值为putX的数据。
        //“端拾器1基于工件左上角的放置点坐标Y”（putY）为入参“带端拾器工件网格占用情况”key值为putY的数据。
        //“端拾器2基于工件左上角的放置点坐标X”（putX2）为入参“带端拾器工件网格占用情况”key值为putX2的数据。
        //“端拾器2基于工件左上角的放置点坐标Y”（putY2）为入参“带端拾器工件网格占用情况”key值为putY2的数据。
        //“工件放置工件角度”（placeAngle）为入参“带端拾器工件网格占用情况”key值为placeAngle的数据。
        //“端拾器1放置工件端拾器旋转角度”（placeSuckerAngle）为入参“带端拾器工件网格占用情况”key值为placeSuckerAngle的数据。
        //“端拾器2放置工件端拾器旋转角度”（placeSuckerAngle2）为入参“带端拾器工件网格占用情况”key值为placeSuckerAngle2的数据。
        int firstGridRow = StringUtils.getIntegerValue(data.get(0));
        int firstGridColumn = StringUtils.getIntegerValue(data.get(1));
        double suckerPutHeight = StringUtils.getDoubleValue(data.get(2));
        int areaRows = StringUtils.getIntegerValue(data.get(3));
        int areaCols = StringUtils.getIntegerValue(data.get(4));
        int isSort = StringUtils.getIntegerValue(data.get(5));
        Double putX = partGridDataJson.getDoubleValue("putX");
        Double putY = partGridDataJson.getDoubleValue("putY");
        Double putX2 = partGridDataJson.getDoubleValue("putX2");
        Double putY2 = partGridDataJson.getDoubleValue("putY2");
        Double placeAngle = partGridDataJson.getDouble("placeAngle");
        Double placeSuckerAngle = partGridDataJson.getDouble("placeSuckerAngle");
        Double placeSuckerAngle2 = partGridDataJson.getDouble("placeSuckerAngle2");

        //（2）填充“工件在托盘中的位置”。
        // 在入参“工件在托盘中的位置”中依次添加“工件放置工件角度”（placeAngle），
        // “端拾器1放置工件端拾器旋转角度”（placeSuckerAngle），
        // “端拾器2放置工件端拾器旋转角度”（placeSuckerAngle2）。
        data.add(placeAngle);
        data.add(placeSuckerAngle);
        data.add(placeSuckerAngle2);

        //（3）计算“端拾器1码放坐标”
        // double[4] distributePalletLocation
        // (0:工件左上角相对于托盘左上角X坐标，1:工件左上角相对于托盘左上角Y坐标，2:工件放置点相对于托盘左上角X坐标，3:工件放置点相对于托盘左上角Y坐标)。
        // 调用“计算码放坐标”方法。
        // 参数说明：“工件第一个网格行号”、“工件第一个网格列号”、
        // “端拾器1基于工件左上角的放置点坐标X”、“端拾器1基于工件左上角的放置点坐标Y”、
        // “工件0度时横向补偿值”、“工件0度时纵向向补偿值”、
        // “工件放置工件角度”、“托盘基础信息实体”。
        msg = "【返回托盘新位置】工件在托盘中X补偿值【" + offsetX + "】,Y补偿值【" + offsetY + "】,使用工件网格旋转角度【" + placeAngle + "】";
        log.debug(logService.formatMap(msg, logStationNo, null, null));
        double[] distributePalletLocation = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn,
                putX, putY, offsetX, offsetY, placeAngle, palletBasic);
        msg = "【返回托盘新位置】工件在托盘中的左上角X坐标【" + distributePalletLocation[0] + "】,左上角Y坐标【" + distributePalletLocation[1] + "】";
        log.debug(logService.formatMap(msg, logStationNo, null, null));

        //（4）计算“端拾器2码放坐标”
        // double[4] distributePalletLocation2
        // (0:工件左上角相对于托盘左上角X坐标，1:工件左上角相对于托盘左上角Y坐标，2:工件放置点相对于托盘左上角X坐标，3:工件放置点相对于托盘左上角Y坐标)。
        // 调用“计算码放坐标”方法。参数说明：“工件第一个网格行号”、“工件第一个网格列号”、
        // “端拾器2基于工件左上角的放置点坐标X”、“端拾器2基于工件左上角的放置点坐标Y”、
        // “工件0度时横向补偿值”、“工件0度时纵向向补偿值”、
        // “工件放置工件角度”、“托盘基础信息实体”。
        double[] distributePalletLocation2 = new double[]{0, 0, 0, 0};
        if (putX2 > 0 || putY2 > 0) {
            msg = "【返回托盘新位置】工件在托盘中X补偿值【" + offsetX + "】,Y补偿值【" + offsetY + "】,使用工件网格旋转角度【" + placeAngle + "】";
            log.debug(logService.formatMap(msg, logStationNo, null, null));
            distributePalletLocation2 = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn,
                    putX2, putY2, offsetX, offsetY, placeAngle, palletBasic);
            msg = "【返回托盘新位置】工件在托盘中的左上角X坐标【" + distributePalletLocation[0] + "】,左上角Y坐标【" + distributePalletLocation[1] + "】";
            log.debug(logService.formatMap(msg, logStationNo, null, null));
        }

        //（5）获取以下变量：
        //“托盘长”（palletLength）为入参“托盘类型实体”中的托盘长。
        //“托盘宽”（palletWidth）为入参“托盘类型实体”中的托盘宽。
        //“托盘原点”（originPosition）为入参“托盘位置实体”中的托盘原点。
        //“托盘停靠方式”（virtualPalletStopMode）为入参“三级工位实体”中的钢板停靠方式。
        //“托盘偏移量”（xOffSet）默认值为0。
        double palletLength = palletType.getLength();
        double palletWidth = palletType.getWidth();
        int originPosition = palletPosition.getOrigin_position();
        Integer virtualPalletStopMode = stationNo3.getVirtualPalletStopMode();
        double xOffset = 0;

        //（6）根据托盘原点和停靠方式，转换坐标。
        //①　计算“工件左上角X,Y转换后的坐标”double[] partLefts。调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”方法获取，
        // 参数说明：“工件左上角相对于托盘左上角X坐标”为“端拾器1码放坐标”索引0的数据，“工件左上角相对于托盘左上角Y坐标”为“端拾器1码放坐标”索引1的数据，
        // “托盘长”，“托盘宽”，“托盘原点”，“托盘偏移量”，“托盘停靠方式”。
        msg = "【返回托盘新位置】托盘长【" + palletLength + "】,托盘宽【" + palletWidth + "】,托盘原点位置【" + originPosition + "】,托盘停靠方式【" + virtualPalletStopMode + "】";
        log.debug(logService.formatMap(msg, logStationNo, null, null));
        double[] partLefts = returnPartService.coordConvert(distributePalletLocation[0], distributePalletLocation[1],
                palletLength, palletWidth, originPosition, xOffset, virtualPalletStopMode);
        msg = "【返回托盘新位置】工件在托盘中基于原点X坐标【" + partLefts[0] + "】,Y坐标【" + partLefts[1] + "】";
        log.debug(logService.formatMap(msg, logStationNo, null, null));

        //②　计算“端拾器1转换后的码放坐标”double[] doubles。调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”方法获取，参数说明：“工件放置点相对于托盘左上角X坐标”为“端拾器1码放坐标”索引2的数据，“工件放置点相对于托盘左上角Y坐标”为“端拾器1码放坐标”索引3的数据，“托盘长”，“托盘宽”，“托盘原点”，“托盘偏移量”，“托盘停靠方式”。
        double[] doubles = returnPartService.coordConvert(distributePalletLocation[2], distributePalletLocation[3],
                palletLength, palletWidth, originPosition, xOffset, virtualPalletStopMode);
        msg = "【返回托盘新位置】端拾器1抓取点基于原点X坐标【" + partLefts[0] + "】,Y坐标【" + partLefts[1] + "】";
        log.debug(logService.formatMap(msg, logStationNo, null, null));
        //③　计算“端拾器2转换后的码放坐标”double[] doubles2。调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”方法获取，参数说明：“工件放置点相对于托盘左上角X坐标”为“端拾器2码放坐标”索引2的数据，“工件放置点相对于托盘左上角Y坐标”为“端拾器2码放坐标”索引3的数据，“托盘长”，“托盘宽”，“托盘原点”，“托盘偏移量”，“托盘停靠方式”。
        //②　计算“端拾器1转换后的码放坐标”double[] doubles。调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”方法获取，参数说明：“工件放置点相对于托盘左上角X坐标”为“端拾器1码放坐标”索引2的数据，“工件放置点相对于托盘左上角Y坐标”为“端拾器1码放坐标”索引3的数据，“托盘长”，“托盘宽”，“托盘原点”，“托盘偏移量”，“托盘停靠方式”。
        double[] doubles2 = new double[]{0, 0};
        if (putX2 > 0 || putY2 > 0) {
            doubles2 = returnPartService.coordConvert(distributePalletLocation2[2], distributePalletLocation2[3],
                    palletLength, palletWidth, originPosition, xOffset, virtualPalletStopMode);
            msg = "【返回托盘新位置】端拾器2抓取点基于原点X坐标【" + partLefts[0] + "】,Y坐标【" + partLefts[1] + "】";
            log.debug(logService.formatMap(msg, logStationNo, null, null));
        }

        //（7）填充“工件码放坐标”。在入参“工件码放坐标”中依次添加
        //①　“工件左上角X转换后的坐标”为“工件左上角X,Y转换后的坐标”索引0数据。
        //②　“工件左上角Y转换后的坐标”为“工件左上角X,Y转换后的坐标”索引1数据。
        //③　“基于托盘左上角端拾器1码放X坐标”为“端拾器1码放坐标”索引2数据。
        //④　“基于托盘左上角端拾器1码放Y坐标”为“端拾器1码放坐标”索引3数据。
        //⑤　“基于工件左上角端拾器1码放X坐标”为“端拾器1基于工件左上角的放置点坐标X”（putX）。
        //⑥　“基于工件左上角端拾器1码放Y坐标”为“端拾器1基于工件左上角的放置点坐标Y”（putY）。
        //⑦　“基于托盘原点端拾器1码放X坐标”为“端拾器1转换后的码放坐标”索引0数据。
        //⑧　“基于托盘原点端拾器1码放Y坐标”为“端拾器1转换后的码放坐标”索引1数据。
        //⑨　“基于工件左上角端拾器2码放X坐标”为“端拾器2基于工件左上角的放置点坐标X”（putX2）。
        //⑩　“基于工件左上角端拾器2码放Y坐标”为“端拾器2基于工件左上角的放置点坐标Y”（putY2）。
        //⑪　“基于托盘原点端拾器2码放X坐标”为“端拾器2转换后的码放坐标”索引0数据。
        //⑫　“基于托盘原点端拾器2码放Y坐标”为“端拾器2转换后的码放坐标”索引1数据。
        coordData.add(partLefts[0]);//“工件左上角相对于托盘原点X坐标”
        coordData.add(partLefts[1]);//“工件左上角相对于托盘原点Y坐标”
        coordData.add(distributePalletLocation[2]);//“基于托盘左上角端拾器1码放X坐标”
        coordData.add(distributePalletLocation[3]);//“基于托盘左上角端拾器1码放Y坐标”
        coordData.add(putX);//“基于工件左上角端拾器1码放X坐标”
        coordData.add(putY);//“基于工件左上角端拾器1码放Y坐标”
        coordData.add(doubles[0]);//“基于托盘原点端拾器1码放X坐标”
        coordData.add(doubles[1]);//“基于托盘原点端拾器1码放Y坐标”
        coordData.add(putX2);//“基于工件左上角端拾器2码放X坐标”
        coordData.add(putY2);//“基于工件左上角端拾器2码放X坐标”
        coordData.add(doubles2[0]);//“基于托盘原点端拾器2码放X坐标”
        coordData.add(doubles2[1]);//“基于托盘原点端拾器2码放Y坐标”
    }

    public int availablePlaceAngleQty(JSONObject partGridData) {
        int canUsePlaceAngleCount = 0;
        if(partGridData == null || partGridData.isEmpty()) {
            return canUsePlaceAngleCount;
        }
        JSONArray placeParamsArray = partGridData.getJSONArray("placeParams");
        if(placeParamsArray == null || placeParamsArray.isEmpty() || placeParamsArray.size() == 0) {
            return canUsePlaceAngleCount;
        }
        for(int i=0; i<placeParamsArray.size(); i++) {
            JSONObject placeParams = placeParamsArray.getJSONObject(i);
            boolean available = placeParams.getBoolean("available");
            if (available) {
                canUsePlaceAngleCount++;
            }
        }
        return canUsePlaceAngleCount;
    }


}
