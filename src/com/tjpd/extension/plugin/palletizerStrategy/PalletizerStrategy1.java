package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.palletReady.service.PalletReadyService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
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
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 8.1.按型号码垛实现类
 * 按型号码垛：一个托盘可码放多种型号工件，每种型号码放一摞，按摞码。
 */
@Service
public class PalletizerStrategy1 {
    private final static Logger log = LoggerFactory.getLogger(PalletizerStrategy.class);

    private LogService logService = new LogService();
    private static SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private GotPositionNotReturnResultService getGotPositionNotReturnResultService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private DetectionResultService detectionResultService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PalletReadyService palletReadyService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private StationService stationService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    /**
     * 8.1.1.执行码盘策略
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
                                       PalletBasic palletBasic,String request_log_id){
        //（1）定义变量“托盘已码放工件信息表实体”
        // PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        //（2）如果入参“码盘规划分类”为“3向同工件流向托盘规划新位置（无同型号工件）”，
        // 返回变量“托盘已码放工件信息表实体”（null），结束处理。
        if (planCategoryFlag==3){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put(palletBasic.getPallet_position_id(),FindPalletPositionResultEnum.TEMP_INNER_NO_AVAILABLE);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        //（3）取得“当前托盘所属三级工位实体列表”List<Station>。
        // 调用“获取当前托盘所属三级工位实体列表”方法。
        List<Station> station3sList = getStation3s(station3s, palletBasic);
        //（4）遍历“当前托盘所属三级工位实体列表”List<Station>，对于每一个“三级工位实体”：
        for (Station station : station3sList) {
            //①　如果入参“码盘规划分类”为“1向同工件型号托盘规划已有位置（同型号、未满垛）”，
            // 调用“返回托盘已有位置”方法（工件位置号传null），并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            if (planCategoryFlag == 1) {
                palletPostStackPart = palletizerStrategy4.getExistingPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId, null);
                //①　如果变量“托盘已码放工件信息表实体”为空，
                // 再调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
                if (palletPostStackPart==null || StringUtils.isEmpty(palletPostStackPart.getId())){
                    palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
                }
            }
            //②　如果入参“码盘规划分类”为“2向同工件型号托盘规划新位置（同型号、已满垛）”、
            // 或“4向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）”、
            // 或“5向空托盘规划新位置”，调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            if (planCategoryFlag == 2 || planCategoryFlag == 4 || planCategoryFlag == 5) {
                palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId,request_log_id);
            }
            //③　如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
//            if (palletPostStackPart != null && !StringUtils.isEmpty(palletPostStackPart.getId())) {
//                return palletPostStackPart;
//            }
            if (palletPostStackPart != null) {
                return palletPostStackPart;
            }
        }
        //返回变量“托盘已码放工件信息表实体”。
        return palletPostStackPart;
    }

    public List<Station> getStation3s(List<Station> station3s,PalletBasic palletBasic ){
        //（1）定义变量“当前托盘所属三级工位实体列表”
        // List<Station> station3s。
         List<Station> return_station3s = new ArrayList<>();
        if (station3s.size()==1){
            //（2）如果入参“托盘所属三级工位列表”中只有一条记录，直接返回入参“托盘所属三级工位列表”。
            return station3s;
        }
        //（3）取得托盘所在“三级工位ID列表”（机器人码盘一托二情况）。
        // 从“工位托盘关系表”中查询“三级工位ID”（即三级工位编号），
        // 查询条件：“托盘位置ID”为“托盘基础信息”的“托盘位置ID”属性值、
        // “托盘位置状态”为“已启用”、“是否子托盘”为“0否”，排序规则：按“顺序号”排序。
        List<StationPalletRelation> palletRelationList = stationPalletRelationService.findByStatusAndIsSubPallet(palletBasic.getPallet_position_id(), 1, 0);
        //（4）遍历托盘所在“三级工位ID列表”，
        // 从入参“托盘所属三级工位列表”中查找与当前“三级工位ID”相同的“三级工位”
        // ，如果找到，将其添加到变量“当前托盘所属三级工位实体列表”中。
        for (int i = 0; i < palletRelationList.size(); i++) {
            StationPalletRelation stationPalletRelation = palletRelationList.get(i);
            String stationId = stationPalletRelation.getStationId();
            for (int k = 0; k < station3s.size(); k++) {
                Station station = station3s.get(k);
                if (station.getStationNo().equals(stationId)) {
                    return_station3s.add(station);
                }
            }
        }
        //（5）返回变量“当前托盘所属三级工位实体列表”。
        return return_station3s;
    }

    /**
     * 单个工件托盘数据回退
     *
     * @param task_no            任务编号
     * @param station_no         停靠位
     * @param part_model         工件型号
     * @param sort_no            工件序号
     * @param sorting_strategy   分拣策略
     * @param station_type       工位类型
     * @param pallet_position_no 托盘位置编号
     * @param pallet_no          托盘编号
     *                           isLayFlatStackingFirstPart  联抓标志位，不为联抓可以传null
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public synchronized Map<String,Object> singlePartPredistributionRollback(String task_no, String station_no, String part_model,
                                                  int sort_no, int sorting_strategy, int station_type,
                                                  String pallet_position_no, String pallet_no, int sort_status,String requestId,String request_log_id
                                                  ,Boolean isLayFlatStackingFirstPart, Boolean isLastOnePart) {
        Map<String,Object> resultData = new HashMap<>();
        String palletDetailStr="",palletPartStr = "";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("REQUEST_ID", request_log_id);
//        if (reentrantLock != null) {
//            reentrantLock.lock();
//        }
        Station stationByNo = standardPartsService.getStationByNo(station_no);
        int sortingStrategyOfSortingType = stationByNo.getSortingStrategyOfSortingType();
        String stationNoL1 = stationByNo.getStationNoL1();

        Station station3 = stationService.findStation3(stationByNo);
        // ReentrantLock reentrantLock = null;
        try {

//            //(三)处理逻辑说明：
//
//            //获取工件位置号和单个工件重量。
//            // 根据入参的“托盘已码放工件记录id”从“托盘已码放工件信息表”获取“工件位置号”属性和单个工件重量。
//            //获取托盘位置“工件流向”属性，根据入参的托盘位置编号从“托盘位置配置表”获取“工件流向”属性。
//            PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(pallet_area_no);
//            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
//
//            //工件位置号
//            int part_position_no = palletPostStackPart.getPart_position_no();
//            //单个工件重量
//            double weight = palletPostStackPart.getWeight();
//            //工件流向
//            String part_flow = palletPosition.getPart_flow();

            //(一)捕获异常。try捕获下列全部逻辑异常，异常块返回2并记录日志。
            //(二)根据位置编号获取托盘位置锁。通过代码“lock.lock();”取得托盘位置锁。
            //①　获取已经预分配的当前工件。根据任务编号、停靠位、工件型号，工件序号，从“托盘预分配工件实时表”中查询。
//            PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByParams(task_no, sort_no + "", part_model);
            PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("request_id",requestId);
            if(preAllocatePartRealtimes==null){
                String msg = "【调试支持】单个工件托盘数据回退，托盘预分配工件实时表不能为空";
                keyFieldsMap.put("REQUEST_ID",requestId);
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }

           /* if (StringUtils.isEmpty(pallet_position_no)) {
                pallet_position_no = preAllocatePartRealtimes.getPallet_position_no();
                reentrantLock = GlobalLock.palletPositionLocks.get(pallet_position_no);
            } else {
                reentrantLock = GlobalLock.palletPositionLocks.get(pallet_position_no);
            }
            if (reentrantLock != null) {
                reentrantLock.lock();
            }*/
            // iicpLock.palletLock(pallet_no);

            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
            if(palletPosition==null){
                String msg = "【调试支持】单个工件托盘数据回退，根据pallet_position_no获取的托盘位置配置不能为空";
                keyFieldsMap.put("pallet_position_no",pallet_position_no);
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPosition.getId());
            if(palletBasic==null){
                String msg = "【调试支持】单个工件托盘数据回退，根据pallet_position_id获取的托盘基础信息不能为空";
                keyFieldsMap.put("pallet_position_id",palletPosition.getId());
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }

            GotPositionNotReturnResult getGotPositionNotReturnResultServiceByID = getGotPositionNotReturnResultService.findByID(requestId);
            if(getGotPositionNotReturnResultServiceByID != null){
                int part_position_no = getGotPositionNotReturnResultServiceByID.getPart_position_no();
                palletPartStr = palletPositionService.getPalletPart(pallet_position_no,part_position_no+"",requestId,-1);
            }

            String pallet_type_id = palletBasic.getPallet_type_id();
            PalletType palletType = palletTypeService.findByID(pallet_type_id);
            if(palletBasic==null){
                String msg = "【调试支持】单个工件托盘数据回退，根据id获取的托盘类型配置不能为空";
                keyFieldsMap.put("id",pallet_type_id);
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }
            //②　调用“托盘就位时按需规划分拣”公共方法。
            palletReadyService.onDemandPlaningSorting(palletPosition, palletBasic, palletType);
            //③　回退已经预码放工件信息数据。
            // 根据第①步中获取的工件信息，
            // 根据托盘预码放工件信息表ID，
            // 工件第一个网格行号、工件第一个网格列号、
            // 工件型号关联“
            // 托盘基础信息表”、“托盘预码放工件信息表”、“托盘已码放工件信息表”三表。
            // “托盘预码放工件信息表”、“托盘已码放工件信息表”中对应工件预码放工件数量-1、
            // 预码放工件高度-“托盘已码放工件信息表”中单个工件厚度。
            String pallet_pre_stack_part_id = "";
            int stationTypeL1 = stationByNo.getStationTypeL1();
            if (Global.stationType_1201 == stationTypeL1) {
                VirtualPalletParts virtualPalletParts = virtualPalletPartsService.getByTaskNoAndSortNumber(task_no, sort_no);
                if(virtualPalletParts==null){
                    String msg = "【调试支持】单个工件托盘数据回退，根据task_no, sort_no获取的虚拟托盘工件表不能为空";
                    keyFieldsMap.put("task_no",task_no);
                    keyFieldsMap.put("sort_no",sort_no);
                    log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                    resultData.put("palletDetailStr",palletDetailStr);
                    resultData.put("palletPartStr",palletPartStr);
                    return resultData;
                }
                pallet_pre_stack_part_id = virtualPalletParts.getPallet_pre_stack_part_id();
            } else {
                pallet_pre_stack_part_id = preAllocatePartRealtimes.getPallet_pre_stack_part_id();
            }
            /*20231025 新增回退设计开始*/
            //如果是混码托盘
            int is_mixed = palletBasic.getIs_mixed();
            if (is_mixed==1){
                //并且托盘已码放工件信息表中的 当前“区域编号”为空，更新当前托盘对应”托盘已码放工件信息表“所有”是否预码满“为否
                List<PalletPostStackPart> palletPostStackPartList = palletPostStackPartService.findByPalletBasicId(palletBasic.getId());
                String area_no = "";
                for (PalletPostStackPart palletPostStackPart : palletPostStackPartList) {
                    String id = palletPostStackPart.getId();
                    if (id.equals(pallet_pre_stack_part_id)){
                        area_no = palletPostStackPart.getArea_no();
                    }
                }
                for (PalletPostStackPart palletPostStackPart : palletPostStackPartList) {
                    String areaNo = palletPostStackPart.getArea_no();
                    if (StringUtils.isEmpty(area_no)){
                        palletPostStackPart.setIs_pre_full(0);
                        palletPostStackPartService.save(palletPostStackPart);
                    }else {
                        if (area_no.equals(areaNo)){
                            palletPostStackPart.setIs_pre_full(0);
                            palletPostStackPartService.save(palletPostStackPart);
                        }
                    }
                }
            }
            /*20231025 新增回退设计结束*/

            String palletBasicId = palletBasic.getId();
            palletBasic = palletBasicService.findByID(palletBasicId);
            if(palletBasic==null){
                String msg = "【调试支持】单个工件托盘数据回退，根据id获取的托盘基础信息不能为空";
                keyFieldsMap.put("id",palletBasicId);
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }
            PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(pallet_pre_stack_part_id);
            if(palletPreStackPart==null){
                String msg = "【调试支持】单个工件托盘数据回退，根据id获取的托盘预码放工件信息不能为空";
                keyFieldsMap.put("id",pallet_pre_stack_part_id);
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }
            PalletPostStackPart palletPostStackPartInfo = palletPostStackPartService.findByID(pallet_pre_stack_part_id);
            if(palletPostStackPartInfo==null){
                String msg = "【调试支持】单个工件托盘数据回退，根据id获取的托盘已码放工件信息不能为空";
                keyFieldsMap.put("id",pallet_pre_stack_part_id);
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }


            palletPostStackPartInfo.setPre_palletized_qty(palletPostStackPartInfo.getPre_palletized_qty() - 1);
            if (isLayFlatStackingFirstPart!=null){
                if (isLayFlatStackingFirstPart){
                    palletPostStackPartInfo.setPre_palletized_height(palletPostStackPartInfo.getPre_palletized_height() - palletPostStackPartInfo.getThickness());
                }
            }else{
                palletPostStackPartInfo.setPre_palletized_height(palletPostStackPartInfo.getPre_palletized_height() - palletPostStackPartInfo.getThickness());
            }
            palletPostStackPartInfo.setPre_end_time(new Date());

            //如果预码放 为满 回退的时候回退为不满
            int is_pre_full = palletPostStackPartInfo.getIs_pre_full();
            if (is_pre_full == 1) {
                palletPostStackPartInfo.setIs_pre_full(0);
            }
            if (palletBasic.getPut_part_type() == null) {
                String msg = "【调试支持】单个工件托盘数据回退，数据表“托盘基础信息表”中配置的“放置工件方式”不能为空";
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }
            //如果“托盘基础信息表”中放置工件方式为1（凌空固定高度放置工件）或2（凌空计算最小高度放置工件）工件放置高度不变，
            // 如果为3（按当前垛高度放置工件）时工件放置高度-单个工件厚度。
            int putPartType = palletBasic.getPut_part_type();
            if (3 == putPartType) {
                palletPreStackPart.setPut_height(palletPreStackPart.getPut_height() - palletPostStackPartInfo.getThickness());
            }
            double emptyGridRate = 1;
            //④　回退托盘已码放工件信息数据。
            // 如果“托盘已码放工件信息表”中当前工件预码放工件数量回退到0，
            if (palletPostStackPartInfo.getPre_palletized_qty() == 0) {
                //获取未占用网格占用比。根据托盘编号和工件位置号，调用“http://localhost:9999/iicp/pallet/cancelPartGridDataInPallet”接口，获取“emptyGridRate”属性
                JSONObject palletEmptyGridRateJson = palletPreStackPartService.cancelPartGridDataInPallet(palletBasic.getPallet_no(), palletPreStackPart.getPart_position_no(), stationNoL1);
                if ("0".equals(palletEmptyGridRateJson.getString("code"))) {
                    emptyGridRate = palletEmptyGridRateJson.getDouble("emptyGridRate");
                }else{
                    String msg = "【调试支持】单个工件托盘数据回退，获取未占用网格占用比异常";
                    keyFieldsMap.put("code",palletEmptyGridRateJson.getString("code"));
                    keyFieldsMap.put("ERROR",palletEmptyGridRateJson.getString("message"));
                    log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                }
                palletBasic.setEmpty_grid_rate(emptyGridRate);
                if (sorting_strategy!=8){//&& sorting_strategy!=13
                    String id = palletPostStackPartInfo.getId();
                    if (sorting_strategy==13){//TODO 记得补充设计20251121
                        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findListByField("pallet_pre_stack_part_id", id);
                        //
                        List<PalletPreAllocatePartRealtimes> collect = palletPreAllocatePartRealtimesList.stream()
                                .filter(palletPreAllocatePartRealtimes -> palletPreAllocatePartRealtimes.getAllocated() == 1)
                                .filter(palletPreAllocatePartRealtimes -> palletPreAllocatePartRealtimes.getStatus() == 0)
                                .filter(palletPreAllocatePartRealtimes -> palletPreAllocatePartRealtimes.getStack_status() == 0).collect(Collectors.toList());
                        if (collect.isEmpty()){
                            //回退托盘已码放工件信息数据。如果“托盘已码放工件信息表”中当前工件预码放工件数量回退到0，
                            // 那么将“托盘已码放工件信息表”中当前工件数据删除。
                            palletPostStackPartService.delete(id);
                            //⑤　回退托盘预码放工件信息数据。
                            // 如果“托盘已码放工件信息表”中当前工件预码放工件数量回退到0，删除“托盘预码放工件信息表”中当前预码放工件信息表ID的数据。
                            palletPreStackPartService.delete(pallet_pre_stack_part_id);
                        }

                    }else {
                        //回退托盘已码放工件信息数据。如果“托盘已码放工件信息表”中当前工件预码放工件数量回退到0，
                        // 那么将“托盘已码放工件信息表”中当前工件数据删除。
                        palletPostStackPartService.delete(id);
                        //⑤　回退托盘预码放工件信息数据。
                        // 如果“托盘已码放工件信息表”中当前工件预码放工件数量回退到0，删除“托盘预码放工件信息表”中当前预码放工件信息表ID的数据。
                        palletPreStackPartService.delete(pallet_pre_stack_part_id);
                    }

                }

            } else {
                // palletPostStackPartService.save(palletPostStackPartInfo);
                // palletPreStackPartService.save(palletPreStackPart);
            }

            StandardParts standardParts = standardPartsService.findByField("part_model", part_model);

            if (standardParts == null) {
                String msg = "【调试支持】单个工件托盘数据回退，根据工件型号获取的工件对象不能为空";
                keyFieldsMap.put("part_model",part_model);
                log.error(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }

            //⑥　回退“托盘基础信息表”。
            //判断当前托盘是否需要初始化。如果托盘状态为6（需初始化），已码放数量等于预码放数量，则调用“清理托盘数据接口”。
            int palletized_qty = palletPostStackPartInfo.getPalletized_qty();
            int pre_palletized_qty = palletPostStackPartInfo.getPre_palletized_qty();
            List<GotPositionNotReturnResult> palletNo =
                    getGotPositionNotReturnResultService.findAll("from GotPositionNotReturnResult where pallet_no = '"+ palletBasic.getId()+"' and id != '"+requestId+"'",null);
            //gotPositionNotReturnResultService.findListByField("pallet_no", palletBasic.getId());
            if (palletBasic.getStatus() == 6) {
                long currentTime = System.currentTimeMillis();
                //  if (palletized_qty == pre_palletized_qty) {
                double preWeight = palletBasic.getPre_weight();
                double preWeightResult = preWeight - standardParts.getPart_weight();
                BigDecimal preWeightResultB = new BigDecimal(preWeightResult);
                double preWeightResultTemp = preWeightResultB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
                palletBasic.setPre_weight(preWeightResultTemp);
                palletBasic.setPre_qty(palletBasic.getPre_qty() - 1);
                palletBasicService.save(palletBasic);
                if (isLastOnePart!=null){
                    if (isLastOnePart) {
                        if (palletNo.isEmpty() && palletBasic.getPre_qty() == palletBasic.getPalletized_qty()) {
                            palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_no, keyFieldsMap, "");
                            String detail = palletPositionService.getPalletDetailPre(pallet_position_no);
                            changePalletService.clearPallet(pallet_position_no, currentTime, requestId);
                            LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<>();
                            keyFieldsMap2.put("MODULE", "托盘记录");
                            keyFieldsMap2.put("PALLET_POSITION_NO", pallet_position_no);
                            keyFieldsMap2.put("PALLET_DETAIL", palletPositionService.getPalletDetail2(pallet_position_no, keyFieldsMap2, detail));
                            keyFieldsMap2.put("ACTION_VIEW_PALLET_PART", 1);
                            changePalletService.writeLogInfo("人工点击【初始化托盘】按钮，初始化托盘状态为启用、已就绪、未码放", stationNoL1, "", "", keyFieldsMap2, 0, 1000L);
                        }
                    }
                }
            } else if (palletBasic.getStatus() == 5) {
                //判断当前托盘是否需要更换。如果托盘状态为5（需更换），已码放数量等于预码放数量，则调用“插入托盘待更换表的公共方法”。
                //if (palletized_qty == pre_palletized_qty) {
                double preWeight = palletBasic.getPre_weight();
                double preWeightResult = preWeight - standardParts.getPart_weight();
                BigDecimal preWeightResultB = new BigDecimal(preWeightResult);
                double preWeightResultTemp = preWeightResultB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
                palletBasic.setPre_weight(preWeightResultTemp);
                palletBasic.setPre_qty(palletBasic.getPre_qty() - 1);
                palletBasicService.save(palletBasic);
                if (isLastOnePart!=null){
                    if (isLastOnePart){
                        if (palletNo.isEmpty() && palletBasic.getPre_qty() == palletBasic.getPalletized_qty()) {
                            String flag = (String) redisService.get("iicpWeb:"+palletBasic.getPallet_position_id()+":palletChangeOrDrawAway");
                            if("1".equals(flag)){
                                changePalletService.changePallet(palletBasic.getPallet_position_id(), part_model, stationNoL1,station3,true,"1","0","1");
                            }else{
                                changePalletService.changePallet(palletBasic.getPallet_position_id(), part_model, stationNoL1,station3,true);
                            }
                        }
                    }
                }
            } else {
                // 查询“托盘预码放工件信息表”中
                // 没有当前托盘的任意1条预码放数据，
                // 那么更新“托盘基础信息表”中工件流向为空，是否已预码放为否，已码放工件数量为0，状态改成1（已就绪）。
                String sql = "select 1 from pallet_post_stack_part where pre_palletized_qty > 0 and pallet_basic_id = '"+palletBasicId+"'";
                if (palletPostStackPartInfo.getPre_palletized_qty() == 0) {
                    sql += " and id !='"+pallet_pre_stack_part_id+"'";
                }
                List<Map<String, Object>> palletPreStackPartList =  palletPreStackPartService.findListBySql(sql, null);
                if (palletPreStackPartList.isEmpty()) {
                    //a.查询“托盘预码放工件信息表”中没有当前托盘的任意1条预码放数据，
                    // 那么更新“托盘基础信息表”中如果【托盘位置“工件流向”属性】属性为空则工件流向为空，否则不更新工件流向属性，
                    // 是否已预码放为否，已码放工件数量为0，已码放重量为0，预码放重量为0，预码放数量为0，未占用网格占比为1。
                    palletBasic.setPart_flow(palletPosition.getPart_flow());
                    palletBasic.setIs_pre_palletized(0);
                    palletBasic.setPalletized_qty(0);
                    palletBasic.setPalletized_weight(0);
                    palletBasic.setPre_qty(0);
                    palletBasic.setPre_weight(0);
                    palletBasic.setEmpty_grid_rate(1);
                    palletBasic.setIs_full(0);//如果当前托盘的“是否已满”字段为“是”，则修改“托盘基础信息表”中“是否已满”字段为“否”。
                    // palletBasicService.save(palletBasic);
                } else {

                    //b.查询“托盘预码放工件信息表”中有当前托盘的任意1条预码放数据，那么更新“托盘基础信息表”是否已预码放为是（0否，1是），
                    // 预码放重量为当前预码放重量-单个工件重量，
                    // 预码放数量为当前预码放数量-1，未占用网格占比为“获取未占用网格占用比”。

                    double preWeight = palletBasic.getPre_weight();
                    double preWeightResult = preWeight - standardParts.getPart_weight();
                    BigDecimal preWeightResultB = new BigDecimal(preWeightResult);
                    double preWeightResultTemp = preWeightResultB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
                    palletBasic.setIs_pre_palletized(1);
                    palletBasic.setPre_weight(preWeightResultTemp);
                    palletBasic.setPre_qty(palletBasic.getPre_qty() - 1);
                    palletBasic.setIs_full(0);//如果当前托盘的“是否已满”字段为“是”，则修改“托盘基础信息表”中“是否已满”字段为“否”。
                    // palletBasicService.save(palletBasic);
                }

            }
            //⑦　处理“托盘预分配工件实时表”。
            //工位类型为“1101（机器人分拣到运动传送带）”或“1202（桁架分拣到运动链板线）”：
            String preAllocatePartRealtimesId = preAllocatePartRealtimes.getId();
            if (station_type == Global.stationType_1101 || station_type == Global.stationType_1202) {

                //如果“工位实体”中的“对应分拣工位的分拣策略”大于等于50，表示是按需分拣，
                // 则根据入参的任务编号和工件需要修改“托盘预分配工件实时表”中“分拣状态”为“0未分拣”，
                // “分配码盘机器人”为空，“分配托盘位置编号”为空，“分拣托盘id”为空，“托盘预码放工件信息表ID”为空，“分配状态”为“0 未分配”。
                int sortingStrategy = stationByNo.getSortingStrategy();
                if (sortingStrategy>=50){
                    if (sort_status==6){
                        preAllocatePartRealtimes.setStatus(6);
                    }else {
                        preAllocatePartRealtimes.setStatus(4);
                    }
                    preAllocatePartRealtimes.setPallet_no(null);
                    preAllocatePartRealtimes.setPallet_pre_stack_part_id(null);
                    preAllocatePartRealtimes.setStack_station(null);
                    preAllocatePartRealtimes.setAllocated(0);
                    // palletPreAllocatePartRealtimesService.save(preAllocatePartRealtimes);

                }else {
                    //根据“分拣工位号”，调用“调取缓存数据通用方法”接口中的getStationByNo方法，
                    // 从缓存中获取停靠位对应的previousStationNoL2（前一个二级停靠位）和nextStationNoL2（后一个二级停靠位）属性。
                    String previousStationNoL2 = stationByNo.getPreviousStationNoL2();//前一个二级停靠位
                    String nextStationNoL2 = stationByNo.getNextStationNoL2();//后一个二级停靠位

                    //如果previousStationNoL2和nextStationNoL2都为空字符，则根据获取的id从“托盘预分配工件实时表”删除数据。
                    if (StringUtils.isEmpty(previousStationNoL2) && StringUtils.isEmpty(nextStationNoL2)) {
                        palletPreAllocatePartRealtimesService.delete(preAllocatePartRealtimesId);
                    }
                    //如果previousStationNoL2为空字符串nextStationNoL2不为空字符串，并且分拣状态不为6（行程受限无法抓取），则获取的id从“托盘预分配工件实时表”删除数据。
                    // if (StringUtils.isEmpty(previousStationNoL2) && !StringUtils.isEmpty(nextStationNoL2) && preAllocatePartRealtimes.getStatus() != 6) {
                    //     palletPreAllocatePartRealtimesService.delete(preAllocatePartRealtimesId);
                    // }
                    //如果previousStationNoL2不为空字符串nextStationNoL2为空字符串，则根据获取的id从“托盘预分配工件实时表”删除数据。
                    if (!StringUtils.isEmpty(previousStationNoL2) && StringUtils.isEmpty(nextStationNoL2)) {
                        palletPreAllocatePartRealtimesService.delete(preAllocatePartRealtimesId);
                    }
                }

            } else if (station_type == Global.stationType_1201) {
                //工位类型为“1201（桁架分拣到静止板链线）”：
                //分拣状态不为6（行程受限无法抓取），则获取的id从“托盘预分配工件实时表”删除数据。
                //分拣状态不为6（行程受限无法抓取），则获取的id从“托盘预分配工件实时表”删除数据。
                // if (sort_status != 6) {
                //     palletPreAllocatePartRealtimesService.delete(preAllocatePartRealtimesId);
                // }
                palletPreAllocatePartRealtimesService.updateById(preAllocatePartRealtimesId,4);
            }else if (station_type == Global.stationType_1401 || station_type == Global.stationType_1502) {
                //工位类型为1401（机器人运动传送带码盘）或1502（桁架运动链板线码盘）
                // 根据请求报文ID （入参id）修改“托盘预分配工件实时表”的“码盘工位码盘状态”为2（码盘失败）。
                if (!StringUtils.isEmpty(requestId)){
                    preAllocatePartRealtimes.setStack_status(2);
                    //如果分拣策略不是按需分拣<50），将分配状态改为0未分配
                    int sortingStrategy = stationByNo.getSortingStrategyOfSortingType();
                    if (sortingStrategy<50){
                        preAllocatePartRealtimes.setAllocated(0);
                    }
                    //删除对应got表数据
                    getGotPositionNotReturnResultService.execteSql("delete from got_position_not_return_result where id = '"+requestId+"' ",null);

//                    preAllocatePartRealtimes.setStatus(sort_status);
                    palletPreAllocatePartRealtimesService.save(preAllocatePartRealtimes);
                    log.debug(logService.formatMap("【调试支持】单个工件托盘数据回退--修改“托盘预分配工件实时表”的“码盘工位码盘状态”为2（码盘失败）",
                            stationNoL1, JSON.toJSONString(preAllocatePartRealtimes),keyFieldsMap));
//                    palletPreAllocatePartRealtimesService.updateByRequestId(requestId,2);
                }

            }else if (station_type == Global.stationType_1102 || station_type == Global.stationType_1203){
                if (sort_status==6){
                    preAllocatePartRealtimes.setStatus(6);
                }else {
                    preAllocatePartRealtimes.setStatus(4);
                }
                preAllocatePartRealtimes.setStack_status(2);
                // palletPreAllocatePartRealtimesService.save(preAllocatePartRealtimes);
            } else {
                //其他工位类型：
                //根据第①步获取的id，修改“托盘预分配工件实时表”中的码盘工位码盘状态为2（码盘失败）工件信息。
                int status = preAllocatePartRealtimes.getStatus();
                if (status==2){
                    if (sort_status==6){
                        preAllocatePartRealtimes.setStatus(6);
                    }else {
                        preAllocatePartRealtimes.setStatus(4);
                    }
                }
                preAllocatePartRealtimes.setStack_status(2);
                // palletPreAllocatePartRealtimesService.save(preAllocatePartRealtimes);
            }

            //⑦　处理“生产任务子表”。根据入参任务号和工件序号更新“生产任务子表”中托盘位置编号为空，中控托盘编号为空，托盘类型编号为空。
            TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(task_no, sort_no);
            if (null != taskParts) {
                taskParts.setPallet_position_no("");
                taskParts.setCcs_pallet_no("");
                taskParts.setPallet_type_no("");
                receiveTaskPartsService.save(taskParts);
            }


            //⑧　删除“虚拟托盘工件表”。
            if (station_type == Global.stationType_1201) {
                // 如果工位类型1201（桁架分拣到静止链板线），执行以下逻辑：
                //1)获取虚拟托盘工件数。
                // 根据任务编号，停靠位和虚拟托盘位置编号，从“虚拟托盘基础信息表”和“虚拟托盘工件表”获取状态为“分拣中”的工件数。
                List<VirtualPallets> virtualPallets = virtualPalletsService.getVirtualPallets(task_no, station_no, pallet_position_no, 1);
                if (virtualPallets.isEmpty()){
                    log.debug(logService.formatMap("【调试支持】单个工件托盘数据回退'根据任务编号，停靠位和虚拟托盘位置编号，从“虚拟托盘基础信息表”和“虚拟托盘工件表”获取状态为“分拣中”的工件数'异常", stationNoL1, JSON.toJSONString(virtualPallets), keyFieldsMap));
                }else{
                    VirtualPallets virtualPallet = virtualPallets.get(0);
                    String virtualPalletsId = virtualPallet.getId();
                    List<VirtualPalletParts> virtualPalletPartsList = virtualPalletPartsService.findListByField("virtual_pallet_id", virtualPalletsId);
                    //2)从“虚拟托盘工件表”删除对应工件数据。
                    for (int i = 0; i < virtualPalletPartsList.size(); i++) {
                        VirtualPalletParts virtualPalletParts = virtualPalletPartsList.get(i);
                        int sort_number = virtualPalletParts.getSort_number();
                        if (sort_number == sort_no) {
                            virtualPalletPartsService.delete(virtualPalletParts.getId());
                            virtualPalletPartsList.remove(i);
                            break;
                        }
                    }
                    //3)如果1）获取的工件数量等于1（为虚拟托盘中最后一个工件），
                    // 根据任务编号，停靠位，虚拟托盘位置号，从“虚拟托盘基础信息表”中删除分拣中的批次。
                    if (virtualPalletPartsList.size() == 0) {
                        virtualPalletsService.delete(virtualPallet.getId());
                    }
                }

            }


            if (sorting_strategy>=50||sortingStrategyOfSortingType>=50){
                redisService.delPalletPartDataFromRedis(requestId);

                if (sort_status!=5){
                    try {
                        keyFieldsMap.put("MODULE","托盘记录");
                        Integer partPositionNo = palletPreStackPart.getPart_position_no();
                        String palletPositionId = palletBasic.getPallet_position_id();
                        palletDetailStr = palletPositionService.getPalletDetail2(palletPositionId, keyFieldsMap, "");
                        palletPartStr = palletPositionService.getPalletPart(palletPositionId,  partPositionNo+ "", requestId, 0);
                        if (StringUtils.isEmpty(palletPartStr)){
                            palletPartStr = palletPositionService.getPalletPart(palletPositionId,  partPositionNo+ "", requestId, -1);
                        }
                        keyFieldsMap.put("part_model",part_model);
                        keyFieldsMap.put("pallet_detail",palletDetailStr);
                        keyFieldsMap.put("pallet_part",palletPartStr);
                        keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                        log.info(logService.formatMap("预规划工件分拣失败，回退预码放", stationNoL1, null, keyFieldsMap));
                    } catch (Exception e) {
                        keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                        log.error(logService.formatMap("预规划工件分拣失败记录异常", stationNoL1, null, keyFieldsMap));
                    }
                }
            }

        } catch (Exception e) {
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("【调试支持】单个工件托盘数据回退异常", stationNoL1, JSON.toJSONString(keyFieldsMap), keyFieldsMap));
            resultData.put("palletDetailStr",palletDetailStr);
            resultData.put("palletPartStr",palletPartStr);
            return resultData;
        } finally {
            //(四)释放托盘位置锁。在finally代码块中通过代码“lock.unlock();”释放托盘位置锁。
           /* if (reentrantLock != null) {
                reentrantLock.unlock();
            }*/
            //   iicpLock.unPalletLock(pallet_no);

        }
        resultData.put("palletDetailStr",palletDetailStr);
        resultData.put("palletPartStr",palletPartStr);
        return resultData;

    }

    /**
     * 保存托盘数据方法
     *
     * @param jsonObject
     * @param station_type 工位类型
     */
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public Map savePalletData(JSONObject jsonObject, int station_type,LinkedHashMap<String, Object> keyFieldsMap) {
        Map<String,Object> resultData = new HashMap<>();
        String palletDetailStr = "";
        String palletPartStr = "";
        resultData.put("palletDetailStr",palletDetailStr);
        resultData.put("palletPartStr",palletPartStr);
        //(一)处理逻辑说明：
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
        //(2)根据位置编号获取托盘位置锁.通过代码“lock.lock();”取得托盘位置锁。
        keyFieldsMap.put("REQUEST_ID",request_log_id);

        Station stationNo = standardPartsService.getStationByNo(station);
        Station station3 = stationService.findStation3(stationNo);
        String parentId = stationNo.getParentId();
        if (StringUtils.isEmpty(steel_station)) {
            steel_station = parentId;
        }

        try {
            //(3)保存托盘相关信息。
            //①　获取托盘信息。
            // 通过传入参数“托盘编号（pallet_id）”从“托盘基础信息表”和“托盘类型配置表”中获取托盘相关信息。
            StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
            double max_height = 0;
            int max_qty = 0;
            Date time = new Date();
            String pallet_no = "";
            PalletBasic palletBasic = palletBasicService.findByID(pallet_id);
            if (palletBasic == null) {
                String msg = "【调试支持】保存托盘数据方法异常，根据id获取的托盘基础信息不能为空";
                keyFieldsMap.put("id", pallet_id);
                log.error(logService.formatMap(msg, stationNo.getStationNoL1(), keyFieldsMap));
                resultData.put("palletDetailStr",palletDetailStr);
                resultData.put("palletPartStr",palletPartStr);
                return resultData;
            }
            pallet_no = palletBasic.getPallet_no();
            String pallet_type_id = palletBasic.getPallet_type_id();
            PalletType palletType = palletTypeService.findByID(pallet_type_id);
            max_height = palletType.getMax_height();
            max_qty = palletType.getMax_qty();
            Integer is_virtual = palletType.getIs_virtual();
            boolean isBackPallet = true;//是否拉回托盘
            if (is_virtual == 1){
                isBackPallet = false;
            }
            //②　更新“托盘基础信息表”。
            // 通过第步获取的id，
            // 更新已码放重量、已码放数量、是否已预码放、
            //已码放重量
            BigDecimal partWeightB = new BigDecimal(standardParts.getPart_weight());
            double partWeightTemp = partWeightB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
            double resultWeight = palletBasic.getPalletized_weight() + partWeightTemp;
            BigDecimal oldResultWeight = new BigDecimal(resultWeight);
            double newResultWeight = oldResultWeight.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
            palletBasic.setPalletized_weight(newResultWeight);
            //已码放数量
            palletBasic.setPalletized_qty(StringUtils.getIntegerValue(palletBasic.getPalletized_qty() + 1));
            // 如果第一次码放还需要更新码垛开始时间、工件流向。
            Date start_time = palletBasic.getStart_time();
            if (start_time == null) {
                palletBasic.setStart_time(time);

            }
            String part_flow = palletBasic.getPart_flow();
            // if (StringUtils.isEmpty(part_flow)) {
            //     palletBasic.setPart_flow(standardParts.getPart_flow());
            // }
            palletBasic.setEnd_time(time);
            palletBasic.setIs_first_use(0);
            palletBasicService.save(palletBasic);
            //③　更新“托盘已码放工件信息表”。
            // 通过第步获取的id，
            // 更新“托盘已码放工件信息表”
            // 中工件第一个网格行号、
            // 工件第一个网格列号、
            // 放置工件型号、放置角度、已码放工件数量+1、已码放工件高度+单个工件厚度、单个工件厚度、单个工件重量、码放状态、是否已码满。
            //是否已码满字段说明：
            //当前已码放工件高度=码放前高度+单个工件厚度。
            //（当前已码放工件高度+单个工件厚度）大于最大码放高度（从第步获取），则表示该网格区域是否已码满为1是，否则为0。
//            boolean palletIsFull = false;
            int palletStrategy = palletBasic.getPallet_strategy();
            PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(pallet_area_no);
            if (palletPostStackPart != null) {
                double palletized_height = palletPostStackPart.getPalletized_height();
                double part_thickness = standardParts.getPart_thickness();
                if (palletBasic.getIs_mixed() == 0) {
                    if (max_height>0 && palletized_height + (part_thickness * 2) > max_height) {
                        palletPostStackPart.setIs_full(1);
                        Map<String, Object> map = new HashMap<>();
                        map.put("palletized_height", palletized_height);
                        map.put("part_thickness", part_thickness);
                        map.put("max_height", max_height);
                        log.debug(logService.format("更新托盘是否已码满为是", stationNo.getStationNoL1(), null, map));
//                    palletIsFull = true;
                    }
                    if (max_qty > 0&& palletPostStackPart.getPalletized_qty()+2 > max_qty){
                        palletPostStackPart.setIs_full(1);
                        Map<String, Object> map = new HashMap<>();
                        map.put("palletized_height", palletized_height);
                        map.put("part_thickness", part_thickness);
                        map.put("max_height", max_height);
                        log.debug(logService.format("更新托盘是否已码满为是", stationNo.getStationNoL1(), null, map));
                    }
                }
                palletPostStackPart.setPalletized_qty(palletPostStackPart.getPalletized_qty() + 1);
                if (jsonObject.getBoolean("isLayFlatStackingFirstPart")!=null){
                    if (jsonObject.getBoolean("isLayFlatStackingFirstPart")){
                        palletPostStackPart.setPalletized_height(palletized_height + part_thickness);
                        palletPostStackPart.setWeight(standardParts.getPart_weight());
                    }else{
                        palletPostStackPart.setPalletized_height(palletized_height);
                        BigDecimal partWeightC = new BigDecimal(palletPostStackPart.getWeight()+ standardParts.getPart_weight());
                        palletPostStackPart.setWeight(partWeightC.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue());
                    }
                }else{
                    palletPostStackPart.setPalletized_height(palletized_height+part_thickness);
                    palletPostStackPart.setWeight(standardParts.getPart_weight());
                }
                palletPostStackPart.setThickness(part_thickness);
                if (palletPostStackPart.getPalletized_qty() == 1) {//如果已码放工件数量为1 表示第一次码放工件，保存已码放开始时间
                    palletPostStackPart.setPalletized_start_time(time);
                }
                palletPostStackPart.setPalletized_end_time(time);
                palletPostStackPart.setStatus(1);
                //如果工位类型为1201（桁架分拣到静止链板线），则该网格区域“是否已码满”为“1（是）”。
                if (Global.stationType_1201 == station_type || palletStrategy == 13 || palletStrategy ==14) {
                    palletPostStackPart.setIs_full(1);
                    log.debug(logService.format("桁架分拣到静止链板线更新托盘是否已码满为是",stationNo.getStationNoL1(),null));
                }
                palletPostStackPartService.save(palletPostStackPart);
            }
            int palletBasicStatus = palletBasic.getStatus();
            // ④　判断当前托盘是否需要初始化。如果托盘状态为6（需初始化），则调用“清理托盘数据接口”。
            List<GotPositionNotReturnResult> gotPositionNotReturnResultList =
                    getGotPositionNotReturnResultService.findAll("from GotPositionNotReturnResult where pallet_no = '"+ palletBasic.getId()+"' and id != '"+id+"'",null);
            //    getGotPositionNotReturnResultService.findListByField("pallet_no", palletBasic.getId());
            //4)修改“托盘预分配工件实时表”。
            //A.如果工位类型为1401（机器人运动传送带码盘）、1501（桁架静止链板线码盘）、1502（桁架运动链板线码盘），执行以下逻辑。
            if (station_type == Global.stationType_1401 || station_type == Global.stationType_1501 || station_type == Global.stationType_1502) {
                //根据请求报文ID（入参id） 修改“托盘预分配工件实时表”中的“码盘工位码盘状态”为1（码盘成功
                palletPreAllocatePartRealtimesService.updateByRequestId(id,1);
            }
            boolean palletIsFull = false;
            // 如果有数据或者状态不为5执行第⑤步。 如果单个区域满再去判断托盘数否已满
            if (jsonObject.getBoolean("isLastOnePart")!=null){
                if (jsonObject.getBoolean("isLastOnePart")){
                    //安德里茨  码盘工位计数时，只有最后一个工件才调用更换逻辑    只有isLastOnePart不等于null，并且是true是调用  false不调用，
                    palletIsFull = detectionResultService.palletIsFull(pallet_id, steel_station);
                }
            }else{
                //为空调用⬇️
                palletIsFull = detectionResultService.palletIsFull(pallet_id, steel_station);
            }
            Map<String, Object> map = new HashMap<>();
            map.put("palletIsFull",palletIsFull);
            log.debug(logService.format("判断托盘是否已满",stationNo.getStationNoL1(),null,map));
            if (palletIsFull && palletBasicStatus != 5) {
                //⑤　获取托盘是否已满，如果已满则调用更换托盘逻辑。
                // 调用“托盘是否已满”公共方法判断托盘已满，如果返回值为true(托盘已满),调用“插入托盘待更换表的公共方法”公共方法。
                //TODO 插入托盘待更换表的公共方法
                //入参：take_away_pallet_position_id 拉走托盘位置ID,
                // part_model 需拉回托盘的工件型号（页面按钮调用时此参数为空）,
                // take_away_pallet_destination 拉走托盘目的地。
                //分拣策略
                int sorting_strategy = station3.getSortingStrategy();
                if (station3.getIsStackType()) {
                    sorting_strategy = station3.getSortingStrategyOfSortingType();
                }
                if (sorting_strategy>=50){
                    //TODO:保存工件触发更换托盘时工件型号传空，这样拉回里面会直接拉回一个相同规格空托盘
                    changePalletService.changePallet(pallet, part_model,stationNo.getStationNoL1(),station3,isBackPallet);
                }else {
                    changePalletService.changePallet(pallet, null,stationNo.getStationNoL1(),station3,isBackPallet);
                    //⑥　如果“托盘更换方式”为“人工更换托盘方式”，则记录info为“托盘已满，请尽快拉走实物托盘。
                    // 待拉回空托盘后，在界面中点击更换托盘按钮，人工完成更换托盘。”（详情关键字段设置为就绪状态设置为需更换）。
                    if("1".equals(changePalletService.getParam("change_pallet_type"))){
                        LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<String, Object>();
                        keyFieldsMap2.put("MODULE", "托盘记录");
                        PalletPosition palletPosition = palletPositionService.findByID(pallet);
                        keyFieldsMap2.put("PALLET_POSITION_NO", pallet + (palletPosition == null ? "" : (", " + palletPosition.getPallet_short_name())));
                        keyFieldsMap2.put("PALLET_NO", pallet_no);
                        keyFieldsMap2.put("DETAIL","就绪状态设置为需更换");
                        changePalletService.writeLogInfo("托盘已满，请尽快拉走实物托盘。待拉回空托盘后，在界面中点击更换托盘按钮，人工完成更换托盘。",stationNo.getStationNoL1(), "", new IicpResponseBody(),keyFieldsMap2,0,100L,null);
                    }
                }

            }

            if (palletBasicStatus == 6) {
                if (jsonObject.getBoolean("isLastOnePart")!=null){
                    if (jsonObject.getBoolean("isLastOnePart")){
                        if (gotPositionNotReturnResultList == null || gotPositionNotReturnResultList.size() == 0) {
                            long currentTime = System.currentTimeMillis();
                            //在托盘清空前拿到托盘相关信息
                            palletDetailStr = palletPositionService.getPalletDetail2(pallet, keyFieldsMap,"");
                            GotPositionNotReturnResult getGotPositionNotReturnResultServiceByID = getGotPositionNotReturnResultService.findByID(id);
                            int part_position_no = getGotPositionNotReturnResultServiceByID.getPart_position_no();
                            palletPartStr = palletPositionService.getPalletPart(pallet,part_position_no+"",id,0);
                            String detail = palletPositionService.getPalletDetailPre(pallet);
                            changePalletService.clearPallet(pallet, currentTime,id);//这里删除的托盘预码放实时表
                            LinkedHashMap<String, Object> keyFieldsMap2 = new LinkedHashMap<>();
                            keyFieldsMap2.put("MODULE", "托盘记录");
                            keyFieldsMap2.put("PALLET_POSITION_NO", pallet);
                            keyFieldsMap2.put("PALLET_DETAIL", palletPositionService.getPalletDetail2(pallet, keyFieldsMap2,detail));
                            keyFieldsMap2.put("ACTION_VIEW_PALLET_PART", 1);
                            changePalletService.writeLogInfo("人工点击【初始化托盘】按钮，初始化托盘状态为启用、已就绪、未码放",stationNo.getStationNoL1(),"", "",keyFieldsMap2,0,1000L);
                        }
                    }
                }
            }
            //④　判断当前托盘是否需要更换。
            List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.getpalletPreAllocatePartInfo(pallet, pallet_id, 0);
            if (palletBasicStatus == 5) {
                if (jsonObject.getBoolean("isLastOnePart")!=null){
                    if (jsonObject.getBoolean("isLastOnePart")){
                        if (gotPositionNotReturnResultList == null || gotPositionNotReturnResultList.size() == 0) {
                            PalletPostStackPart palletPostStackPart2 = palletPostStackPartService.findByID(pallet_area_no);
                            PalletBasic palletBasic2 = palletBasicService.findByID(pallet_id);
                            if(palletPostStackPart2.getIs_pre_full()==1){
                                palletPostStackPart2.setIs_full(1);
                                palletBasic2.setIs_full(1);
                                palletPostStackPartService.save(palletPostStackPart2);
                                palletBasicService.save(palletBasic2);
                            }
                            changePalletService.changePallet(pallet, part_model,stationNo.getStationNoL1(),station3,isBackPallet);
                        }
                    }
                }
//                int palletized_qty = palletPostStackPart.getPalletized_qty();
//                int pre_palletized_qty = palletPostStackPart.getPre_palletized_qty();
//                if (palletized_qty == pre_palletized_qty && palletized_qty != 0) {
//                    // 如果托盘状态为5（需更换），
//                    // 则根据托盘位置编号和托盘编号从”托盘预分配工件实时表“查询数据。
//                    // 如果只有一条该托盘的数据
//                    // ，并且“托盘已码放工件信息表”已码放数量等于预码放数量，则调用“插入托盘待更换表的公共方法”。
//                    //TODO 插入托盘待更换表的公共方法
//                    //入参：take_away_pallet_position_id 拉走托盘位置ID,
//                    // part_model 需拉回托盘的工件型号（页面按钮调用时此参数为空）,
//                    // take_away_pallet_destination 拉走托盘目的地。
//                    changePalletService.changePallet(pallet_position_id, part_model);
//
//                }
            }
            //⑦　如果“二级工位实体”的“分拣策略”为“考虑托盘偏载的分拣码盘”，则调用“平衡策略判断是否需要更换托盘”。
//            if (station3.getSortingStrategy() == 8) {
//                detectionResultService.isAllPlanningPartSortingCompleted(jsonObject, station_type);
//            }
            if (station_type == Global.stationType_1201) {
                //根据托盘编号从“托盘基础信息表”查询获取已码放数量。如果已码放数量大于0则表示放置了工件，否则表示未实际放置工件。
//                PalletBasic palletBasic02 = palletBasicService.findByField("pallet_no", pallet_id);
                boolean is_put_part = false;
                if (palletBasic.getPalletized_qty() > 0) {
                    is_put_part = true;
                }
                //获取虚拟托盘数据。如果上一步实际未放置工件，
                // 通过分拣工位编号(二级停靠位)、虚拟托盘位置编号、任务编号从“虚拟托盘基础信息表”
                // 查询“状态”为“1（分拣进行中）”的数据。
                if (!is_put_part) {
                    List<VirtualPallets> virtualPallets = virtualPalletsService.findByTaskNoAndStationNo("", steel_station, "", pallet, 1);
                    for (VirtualPallets virtualPallet : virtualPallets) {
                        //根据上一步获取的虚拟托盘id，删除“虚拟托盘工件表”。
                        virtualPalletPartsService.deleteVirtualPalletId(virtualPallet.getId());
                        //根据获取的虚拟托盘id，删除“虚拟托盘基础信息表”。
                        virtualPalletsService.delete(virtualPallet.getId());
                    }
                }
            }
            //(5)释放托盘位置锁。在finally代码块中通过代码“lock.unlock();”释放托盘位置锁。
            //(6)根据第（2）中的判断返回值。
        } catch (Exception e) {
            //(1)捕获异常。try捕获下列全部逻辑异常，异常块返回2并记录日志。
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            keyFieldsMap.put("request_id", request_log_id);
            log.error(logService.formatMap("调用保存托盘数据方法异常", stationNo.getStationNoL1(), "", keyFieldsMap));
            resultData.put("palletDetailStr",palletDetailStr);
            resultData.put("palletPartStr",palletPartStr);
            return resultData;
        } finally {
            // iicpLock.unPalletLock( pallet_id);
        }
        resultData.put("palletDetailStr",palletDetailStr);
        resultData.put("palletPartStr",palletPartStr);
        return resultData;
    }
}
