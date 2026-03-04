package com.tjpd.extension.plugin.palletPullingStrategy;

import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletizerStrategy.FindPalletPositionResultEnum;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 按重量、数量和占用区域拉走实物托盘
 * @author zhangyong
 * @date 2023/8/11 10:43
 */
@Service
public class PalletPullAwayStrategy2 {
    private final static Logger log = LoggerFactory.getLogger(PalletPullAwayStrategy2.class);
    private LogService logService = new LogService();
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;//分拣/码盘结果工位记录表
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private PalletPositionService palletPositionService;

    /**
     * 场景：适用于机器人传送带码盘和机器人分拣立即码盘。
     * @param listPart 工件列表
     */
    public boolean getPallets(List<Part> listPart, PalletPostStackPart palletPostStackPart, Map<String, Object> keyFieldsMapNew ){
        //记录日志----start
        String logStationNo =  "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        Part partForLog = listPart.get(0);
        String stackStationNo3ForLog = partForLog.getStackStationNo3();
        if(StringUtils.isNotEmpty(stackStationNo3ForLog)){
            Station stackStation3ForLog = changePalletService.getStationByNo(stackStationNo3ForLog);
            if(stackStation3ForLog != null){
                logStationNo = stackStation3ForLog.getStationNoL1();
            }
        }
        //记录日志----end

        //(1)获取工件型号和工件尺寸类型。获取工件列表中索引为0的工件型号和工件尺寸类型。
        String partModel = listPart.get(0).getPartModel();
        int sizeTypeNo = listPart.get(0).getSizeTypeNo();
        String partFlow = listPart.get(0).getPartFlow();
        String stackStationNo3 = partForLog.getStackStationNo3();
        Station station = stationPalletRelationService.getStationByNo(stackStationNo3);
        String stationNoL1 = station.getStationNoL1();
        boolean isSortingType = station.getIsSortingType();
        boolean isStackType = station.getIsStackType();
        boolean isVirtualSteel = station.getIsVirtualSteel();
        int codingStatus = 1; // 打码状态 0：未打码，1：打码成功，2：打码失败
        if(isSortingType){
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(partForLog.getPalletPreAllocatePartRealtimesId());
            String task_no = palletPreAllocatePartRealtimes.getTask_no();
            int sort_number = palletPreAllocatePartRealtimes.getSort_number();
            TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(task_no, sort_number);
            codingStatus = taskParts.getCoding_result();
        }
        // 如果是否自动码盘为true且是否虚拟钢板为是，
        // 根据入参虚拟托盘工件ID从“虚拟托盘工件表”中获取打码状态（其中2异常报警、3跳过都算打码失败）。
        if(isStackType && isVirtualSteel){
            VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findByID(partForLog.getPalletPreAllocatePartRealtimesId());
            codingStatus = virtualPalletParts.getCoding_status();
        }
        if(station.getStationTypeL1() == Global.stationType_1401){
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(partForLog.getPalletPreAllocatePartRealtimesId());
            String task_no = palletPreAllocatePartRealtimes.getTask_no();
            int sort_number = palletPreAllocatePartRealtimes.getSort_number();
            TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(task_no, sort_number);
            codingStatus = taskParts.getCoding_result();
        }


        //(4)根据工件尺寸类型编号和一级工位编号从“工件尺寸类型与端拾器关系表”中获取“打码失败分拣码盘要求”。
        PartSizeSucker partSizeSucker = partSizeSuckerService.getBySizeTypeNoAndStationNo(sizeTypeNo,stationNoL1);
        Integer coding_failed_demand = partSizeSucker.getCoding_failed_demand();
        //(2)获取去重后的三级工位列表。遍历工件列表，获取工件对应三级工位并去重。
        Set<String> stackStationNo3Set = listPart.stream().map(Part::getStackStationNo3).collect(java.util.stream.Collectors.toSet());
        //(3)获取所有就绪的托盘位置编号列表。
        // 从“工位托盘关系表”和“托盘基础信息表”联表查询，
        // 查询条件：工位托盘关系表”的三级工位id在第②步三级工位列表范围内、
        // “（就绪）状态”为1已就绪、
        // “是否子托盘”为0（否）、
        // “是否备用工位”为0（否）、
        // “放置工件尺寸类型”包含第（1）步获取的工件尺寸类型、
        // “托盘位置状态”为“1（已启用）”，
        // 按已码放重量倒序、已码放数量倒序、未占用网格占比正序排序。
        List<String> stackStationNo3List = new ArrayList<>(stackStationNo3Set);

        List<Map<String, Object>> listMap = stationPalletRelationService.getFormStationPalletRelationAndPalletBasic(
                stackStationNo3List,1+"",0+"",0+"",1+"",sizeTypeNo+"",coding_failed_demand,codingStatus);
        if(listMap != null && listMap.size() > 0){
            //托盘尺寸大于工件尺寸再更换托盘----徐工消防，小托盘和中托盘都可以放置中件，小托盘-工件尺寸大于托盘尺寸时不能更换小托盘，要更换中托盘
            StandardParts standardParts = standardPartsService.findByField("part_model",partModel);
            double partLength = standardParts.getPart_length();
            double partWidth = standardParts.getPart_width();
            //(5)获取的托盘位置编号列表中的第一个托盘数据，
            // 如果预码放数量大于已码放数量则将该托盘的“就绪状态”修改为“5（需更换）”，结束处理。
            // 否则调用“ChangePalletService”的“changePallet”方法。
            for(int i=0;i<listMap.size();i++){
                Map map = listMap.get(i);
                String pallet_no = StringUtils.getStringValue(map.get("pallet_no"));
                //托盘尺寸大于工件尺寸再更换托盘----徐工消防，小托盘和中托盘都可以放置中件，小托盘-工件尺寸大于托盘尺寸时不能更换小托盘，要更换中托盘
                PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
                String pallet_position_id = palletBasic.getPallet_position_id();
                String palletTypeId = palletBasic.getPallet_type_id();
                PalletType palletType = palletTypeService.findByID(palletTypeId);
                double palletLength = palletType.getLength();
                double palletWidth = palletType.getWidth();
                PalletPosition palletPosition = palletPositionService.findByID(palletBasic.getPallet_position_id());
                if(partLength < palletLength && partWidth < palletWidth){
                    int pre_qty = StringUtils.getIntegerValue(map.get("pre_qty"));
                    int palletized_qty = StringUtils.getIntegerValue(map.get("palletized_qty"));
                    double palletized_weight = StringUtils.getDoubleValue(map.get("palletized_weigh t"));
                    String pallet_position_no = StringUtils.getStringValue(map.get("pallet_position_id"));
                    if(pre_qty <= palletized_qty && palletized_qty > 0){
                        //如果位置上配置了工艺路线，当无可用托盘时，只能更换同工艺路线的托盘
                        if (palletPosition != null&&StringUtils.isNotEmpty(palletPosition.getPart_flow())){
                            if(partFlow.equals(palletBasic.getPart_flow())){
                                changePalletService. changePallet(pallet_position_no,3,partModel,keyFieldsMapNew);
                            }else {
                                continue;
                            }
                        }else{
                            changePalletService. changePallet(pallet_position_no,3,partModel,keyFieldsMapNew);
                        }
                        return true;
                    }
                }else {
                    //TODO：当前代码为当前工件与托盘工件流向不同但是工件尺寸大于托盘尺寸，由于已码放实体中返回的原因是工件流向不一致，没法跳过工件，所以这里给改成工件尺寸大于托盘尺寸
                    if (null!= palletPostStackPart) {
                        Map<String, FindPalletPositionResultEnum> findResultMap = palletPostStackPart.getFindResultMap();
                        Iterator<Map.Entry<String, FindPalletPositionResultEnum>> iterator = findResultMap.entrySet().iterator();
                        while (iterator.hasNext()) {
                            Map.Entry<String, FindPalletPositionResultEnum> entry = iterator.next();
                            if (entry.getKey().equals(pallet_position_id)) {
                                findResultMap.put(pallet_position_id, FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET);
                            }
                        }
                    }
                }

            }
            for(int i=0;i<listMap.size();i++){
                Map map = listMap.get(i);
                String pallet_no = StringUtils.getStringValue(map.get("pallet_no"));
                //托盘尺寸大于工件尺寸再更换托盘----徐工消防，小托盘和中托盘都可以放置中件，小托盘-工件尺寸大于托盘尺寸时不能更换小托盘，要更换中托盘
                PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
                String palletTypeId = palletBasic.getPallet_type_id();
                PalletType palletType = palletTypeService.findByID(palletTypeId);
                double palletLength = palletType.getLength();
                double palletWidth = palletType.getWidth();
                if(partLength < palletLength && partWidth < palletWidth){
                    int pre_qty = StringUtils.getIntegerValue(map.get("pre_qty"));
                    int palletized_qty = StringUtils.getIntegerValue(map.get("palletized_qty"));
                    double palletized_weight = StringUtils.getDoubleValue(map.get("palletized_weight"));
                    String pallet_position_no = StringUtils.getStringValue(map.get("pallet_position_id"));
                    if(pre_qty > palletized_qty){
                        //如果预码放数量大于已码放数量则将该托盘的“就绪状态”修改为“5（需更换）”，结束处理。
//                palletBasicService.updateStatusByPalletNo(pallet_no,5);//修改7097bug 就绪状态不变注释掉----zhangyong----2023-10-19
                        if(i<listMap.size()-1 && StringUtils.getDoubleValue(listMap.get(i+1).get("palletized_weight"))==palletized_weight){
                            continue;
                        }else{
                            keyFieldsMap.put("DETAIL","涉及到的托盘："+palletBasic.getPallet_position_id()+"（"+pallet_no+"）");
                            log.info(logService.formatMap("【按重量数量占比拉走实物托盘】机器人工位/桁架工位下正在使用的托盘已码放数量≠预码放数量", logStationNo, keyFieldsMap));
                        }
                    }
                    break;
                }
            }
        }else{
            //(4)如果上一步获取的托盘位置编号列表为空，则记录日志，结束处理。
            String msg = "【按重量数量占比拉走实物托盘】获取的托盘位置编号列表为空";
            log.debug(logService.formatMap(msg, logStationNo, keyFieldsMap));
            // log.info(logService.formatMap("【按重量数量占比拉走实物托盘】机器人工位/桁架工位下正在使用的托盘已码放数量≠预码放数量", logStationNo, keyFieldsMap));
        }
        return false;
    }
}
