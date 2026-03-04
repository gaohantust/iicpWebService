package com.tjpd.extension.plugin.palletizerStrategy;

import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.vision.returnPallet.ReturnPalletService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 按工件流向混码可超出单区域实现类。
 */
@Service
public class PalletizerStrategy11 {
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private PalletizerStrategy14 palletizerStrategy14;
    @Autowired
    private PalletPositionService palletPositionService;

    private final static Logger log = LoggerFactory.getLogger(ReturnPalletService.class);

    private LogService logService = new LogService();

    /**
     * 8.6.1.执行码盘策略
     * @param requestId 请求id
     * @param standardParts 标准工件实体（从链板线或传送带抓取工件码盘必填）
     * @param station3s 托盘所属三级工位列表
     * @param casingPart 钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）
     * @param predistributionOrVirtualPalletPartId 预分配工件实时表或虚拟托盘工件表id
     * @param isVerifyCanStack 是否验证可码放
     * @param planCategoryFlag 码盘规划分类
     *                          可传入的值包括：
     *                              1：向同工件型号托盘规划已有位置（同型号、未满垛）
     *                              2：向同工件型号托盘规划新位置（同型号、已满垛）
     *                              3：向同工件流向托盘规划新位置（无同型号工件）
     *                              4：向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）
     *                              5：向空托盘规划新位置
     * @param palletBasic 托盘基础信息
     * @return 托盘已码放工件信息表实体
     */
    public PalletPostStackPart execute(String requestId,
                                       StandardParts standardParts,
                                       List<Station> station3s,
                                       CasingPart casingPart,
                                       String predistributionOrVirtualPalletPartId,
                                       boolean isVerifyCanStack ,
                                       int planCategoryFlag,
                                       PalletBasic palletBasic, String request_log_id){
        //（1）定义变量“托盘已码放工件信息表实体”PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        //（2）取得“当前托盘所属三级工位实体列表”List<Station>。调用“获取当前托盘所属三级工位实体列表”方法。
        List<Station> station3sList = palletizerStrategy1.getStation3s(station3s, palletBasic);
        PalletPreAllocatePartRealtimes preAllocatePartRealtimes = null;
        VirtualPalletParts virtualPalletParts = null;
        String part_flow = "";
        String stationNoL1 = "XTJK";
        String task_no = "";
        String model = "";
        Integer sort_no = null;
        int stationType = 0;
        //（4）获取工件流向。如果入参“预分配工件实时表或虚拟托盘工件表id”不为空，执行以下逻辑：
        if (StringUtils.isNotEmpty(predistributionOrVirtualPalletPartId)){
            //（3）获取工位实体，从上一步中获取任意工位实体。
            Station station1 = station3sList.get(0);
            stationType = station1.getStationTypeL1();
            stationNoL1 = station1.getStationNoL1();
            //    如果工位“是否自动分拣工位”属性为true或者工位类型为1401（机器人运动传送带码盘）或1502（桁架运动链板线码盘），
            if (station1.getIsSortingType() || (stationType == Global.stationType_1401 || stationType == Global.stationType_1502)){
                // 根据入参“预分配工件实时表或虚拟托盘工件表id”从“托盘预分配工件实时表”中获取工件实体中的工件流向。
                preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualPalletPartId);
                part_flow = preAllocatePartRealtimes.getPart_flow();
                task_no = preAllocatePartRealtimes.getTask_no();
                model = preAllocatePartRealtimes.getCasing_model();
                sort_no = preAllocatePartRealtimes.getSort_number();
            }else {
                // 否则根据入参“预分配工件实时表或虚拟托盘工件表id”从“虚拟托盘工件表”中获取工件实体中的工件流向。
                virtualPalletParts = virtualPalletPartsService.findByID(predistributionOrVirtualPalletPartId);
                part_flow = virtualPalletParts.getPart_flow();
            }
        }
        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
        keyFieldsMap.put("REQUEST_ID", request_log_id);
        keyFieldsMap.put("STATION_NO2",station3sList.get(0).getParentId());
        keyFieldsMap.put("STATION_NO3", station3sList.get(0).getStationNo());
        keyFieldsMap.put("TASK_NO", task_no);
        keyFieldsMap.put("CASING_MODEL", model);
        keyFieldsMap.put("SORT_NUMBER", sort_no);
        keyFieldsMap.put("PART_MODEL", standardParts.getPart_model());
        keyFieldsMap.put("SIZE_TYPE_NO", standardParts.getSize_type_no());
        keyFieldsMap.put("PART_FLOW", part_flow);
        keyFieldsMap.put("PALLET_POSITION_NO", palletBasic.getPallet_position_id());
        keyFieldsMap.put("PALLET_NO", palletBasic.getId());
        //（5）如果入参托盘基础信息实体中工件流向不为空并且与上面获取的工件的工件流向不同，返回空实体palletPostStackPartBasic 。
        boolean canStack = palletizerStrategy14.isCanStack(palletBasic,null,part_flow);
        if (!canStack){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(), palletBasic.getIs_mixed()==1?FindPalletPositionResultEnum.MIX_PALLET_WITHOUT_PART_FLOW
                    :FindPalletPositionResultEnum.PALLET_WITHOUT_PART_FLOW);
            PalletPosition palletPosition = palletPositionService.findByID(palletBasic.getPallet_position_id());
            if (palletPosition != null&&StringUtils.isNotEmpty(palletPosition.getPart_flow())){
                /**
                 * 牛仔裤出现第一个工件码放完成后，请求第二个工件时，会初始化第一个托盘。进行修改2026年1月4日16:49:23
                 */
                PalletPostStackPart palletPostStackPart1 = new PalletPostStackPart();
                palletPostStackPart1.setIs_sort(3);
                palletPostStackPart1.setIs_call_pullaway_pallet_strategy(1);
                palletPostStackPart1.setFindResultMap(findResultMap);
                return palletPostStackPart1;
            }else if (stationType == Global.stationType_1401 || stationType == Global.stationType_1502){
                PalletPostStackPart palletPostStackPart1 = new PalletPostStackPart();
                palletPostStackPart1.setIs_sort(3);
                palletPostStackPart1.setIs_call_pullaway_pallet_strategy(1);
                String msg = "向视觉子系统发送【工件托盘信息】码盘策略“按工件流向混码可超出单区域、按工件流向混码不可超出单区域”，工件流向不同，不可放置，不会更换托盘";
                log.info(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                palletPostStackPart1.setFindResultMap(findResultMap);
                return palletPostStackPart1;
            }else {
                String msg = "【调试支持】向视觉子系统发送【工件托盘信息】码盘策略“按工件流向混码可超出单区域、按工件流向混码不可超出单区域”，工件流向不同，调用判断托盘是否需要更换方法";
                log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                returnPartService.estimateIsNeedChangePallet(palletBasic.getPallet_position_id(),  station3sList.get(0), null,keyFieldsMap);
                //(4)根据工件尺寸类型编号和一级工位编号从“工件尺寸类型与端拾器关系表”中获取“打码失败分拣码盘要求”。
                PartSizeSucker partSizeSucker = partSizeSuckerService.getBySizeTypeNoAndStationNo(standardParts.getSize_type_no(), stationNoL1);
                Integer coding_failed_demand = partSizeSucker.getCoding_failed_demand();
                msg = "向视觉子系统发送【工件托盘信息】码盘策略“按工件流向混码可超出单区域、按工件流向混码不可超出单区域”，工件流向不同，不可放置，需要更换托盘";
                log.info(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                if (3 == coding_failed_demand) {
                    palletPostStackPart = new PalletPostStackPart();
                    palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
                    palletPostStackPart.setIs_pulling(true);

                    palletPostStackPart.setFindResultMap(findResultMap);
                    return palletPostStackPart;
                } else {
                    palletPostStackPart = new PalletPostStackPart();
                    palletPostStackPart.setIs_call_pullaway_pallet_strategy(2);
                    palletPostStackPart.setIs_pulling(true);

                    palletPostStackPart.setFindResultMap(findResultMap);
                    return palletPostStackPart;
                }
            }
        }

        //（3）遍历“当前托盘所属三级工位实体列表”List<Station>，对于每一个“三级工位实体”：
        for (int i = 0; i < station3sList.size(); i++) {
            Station station = station3sList.get(i);
            //①　调用“返回托盘新位置”方法（工件位置号传null），并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station, casingPart,
                    predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id,preAllocatePartRealtimes,virtualPalletParts);
            //②　如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
            if (palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())) {
                return palletPostStackPart;
            }
        }
        return palletPostStackPart;
    }
}
