package com.tjpd.extension.plugin.palletPullBackStrategy;

import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletDelivered.service.PalletDeliveredService;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletPullBackStrategy3 {
    protected final static Logger log = LoggerFactory.getLogger(PalletPreAllocatePartRealtimesService.class);
    private LogService logService = new LogService();

    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletDeliveredService palletDeliveredService;
    @Autowired
    private PalletPullBackStrategySub palletPullBackStrategySub;

    /**
     * 拉回柔性空托盘，优先大规格
     *
     * @param palletBasic
     * @param standardParts
     * @return
     */
    public List<Map<String, Object>> getBackPallets(PalletBasic palletBasic, StandardParts standardParts) {
        List<Map<String, Object>> returnList = new ArrayList<>();

        //(8)如果入参标准工件实体为空，表示当前是手动更换托盘或者保存工件结果托盘已满调用，所以直接返回空数组，结束逻辑。
        if (standardParts == null){
            return returnList;
        }

        String logMessage = "";
        Map<String, Object> keyFieldsMap = new HashMap<>();

        //(1)创建变量拉回托盘位置ID，默认为空字符串。
        String back_pallet_position_id = "";
        // (2)创建变量拉回中控托盘编号，默认为空字符串。
        String back_ccs_pallet_no;
        // (3)创建变量拉回托盘类型ID，默认为空字符串。
        String back_pallet_type_id;
        // (4)创建变量“可拉回的托盘位置列表”，List<Map<String,Object>>。
        List<Map<String, Object>> can_back_pallets = new ArrayList<>();
        // (5)创建变量“最终拉回托盘列表”，List<Map<String,Object>>。
        List<Map<String, Object>> final_back_pallets = new ArrayList<>();
        // (6)创建变量“柔性点位占用个数”，int。
        int flexibility_pointPosition_occupation_num = 0;

        //(6)创建变量“查找托盘位置的顺序”String pallet_order = “”。判断如果为当前拉回策略类，赋值为“ DESC ”，代码如下：
        String pallet_order = "";
        if (this.getClass() == PalletPullBackStrategy3.class) {
            pallet_order = " DESC ";
        }

        //(7)获取“托盘所属三级工位实体”。根据入参托盘基础信息实体中托盘位置id，从“工位托盘关系表”获取三级工位号。
        // 根据三级工位号调用“调取缓存数据通用方法”中getStationByNo方法获取三级工位实体。
        String pallet_position_id = palletBasic.getPallet_position_id();
        String pallet_type_id = palletBasic.getPallet_type_id();
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", pallet_position_id);
        String stationId = stationPalletRelationList.get(0).getStationId();
        Station stationByNo3 = stationService.getStationByNo(stationId);
        String stationNoL1 = stationByNo3.getStationNoL1();//一级工位编号

        String partSzieType = "";
        //(8)获取“当前工件尺寸类型”。调用“获取需放置工件尺寸列表”获取，入参标准工件实体、三级工位实体为方法入参。
        List<String> partSzieTypes = palletPullBackStrategySub.getPartSzieType(standardParts,stationByNo3);
        // 如果返回值为空，组装返回值，拉回托盘为入参托盘基础信息实体对应的托盘位置ID，中控托盘编号为空，托盘类型id为入参托盘基础信息实体中的托盘类型id，结束逻辑。
        if (partSzieTypes.isEmpty()) {
            Map<String, Object> map = new HashMap<>();
            map.put("back_pallet_position_id", pallet_position_id);
            map.put("back_ccs_pallet_no", "");
            map.put("back_pallet_type_id", pallet_type_id);
            returnList.add(map);
            return returnList;
        } else {
            // 如果返回值不为空，获取第一条数据中的工件尺寸类型。
            partSzieType = partSzieTypes.get(0);
        }

        //(9)获取“托盘柔性点位组的占位情况”。
        //1)获取“柔性点位组”和“柔性点位位置数”。根据入参“拉走托盘基础信息”中拉走托盘位置id，从“托盘位置配置表”中获取柔性托盘位置组信息。
        // 根据“:”拆分，获取“:”之前的柔性点位组和“:”之后的柔性点位占位情况。
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_id);
        String flexible_position_group = palletPosition.getFlexible_position_group();
        String flexiblePositionGroup = flexible_position_group.substring(0, flexible_position_group.indexOf(":"));//柔性点位组
        String flexiblePositionNum = flexible_position_group.substring(flexiblePositionGroup.length() + 1, flexible_position_group.length());//柔性点位位置数
        //2)“柔性点位占用个数”= “:”之后的柔性点位占位情况.length。
        flexibility_pointPosition_occupation_num = flexiblePositionNum.length();

        //2)获取拉走托盘位置柔性组的“托盘位置信息列表”。
        //根据上一步获取的柔性点位组，通过“托盘位置配置表”、“托盘基础信息表”内连接联表查询“托盘位置实体列表”，
        // 查询内容：拉回托盘位置编号、托盘类型id、柔性托盘位置组，
        // 查询条件：同组的托盘位置、“父托盘位置ID”为空、并且托盘位置号不是入参托盘基础信息实体中的托盘位置号。
        List<Map<String, Object>> palletPositionList = palletPositionService.findPalletByPalletGroupAndPalletPositionNo(flexiblePositionGroup, pallet_position_id);

        //从“托盘已呼叫表”中查询“托盘位置实体列表”，查询内容：拉回托盘位置编号、托盘类型id、柔性托盘位置组，查询条件：同组的托盘位置。
        List<Map<String, Object>> palletDeliveredList = palletDeliveredService.findPalletByPositionGroup(flexiblePositionGroup);
        String palletDeliveredPosition = "";
        if (!palletDeliveredList.isEmpty()){
            for (Map<String, Object> map : palletDeliveredList) {
                String pallet_position_no = StringUtils.getStringValue(map.get("pallet_position_no"));
                palletDeliveredPosition += pallet_position_no+",";
            }
            palletDeliveredPosition = palletDeliveredPosition.substring(0,palletDeliveredPosition.length()-1);
        }

        //将以上两个结果集合并，得到最终的“托盘位置信息列表”。
        palletPositionList.addAll(palletDeliveredList);

        //3)声明当前“托盘柔性点位组的占位情况”，int flexible_position_ready = 0。
        int flexible_position_ready = 0;

        //遍历“托盘位置信息列表”，将“柔性托盘位置组”根据“:”拆分，获取“:”之后的柔性点位占位情况，按二进制转换为数字。
        // 将“柔性点位占位情况”和“托盘柔性点位组的占位情况”做“或”运算，将结果赋值给“托盘柔性点位组的占位情况”。
        for (Map<String, Object> map : palletPositionList) {
            String position_group = StringUtils.getStringValue(map.get("flexible_position_group"));
            int positionNum = Integer.parseInt(position_group.substring(position_group.indexOf(":")+1, position_group.length()), 2);
            flexible_position_ready = flexible_position_ready | positionNum;
        }

        //(10)获取“可拉回的托盘位置列表”
        //获取“可拉回的托盘位置列表”。“托盘位置配置表”、“托盘类型配置表”联表查询字段：托盘位置编号，托盘类型ID，柔性托盘位置组。
        // 查询条件：托盘状态为启用，同柔性托盘组，可放置工件尺寸类型包含当前工件尺寸类型。按照“托盘类型ID” + “查找托盘位置的顺序”拼接排序，托盘位置编号正序排序。
        List<Map<String, Object>> canBackPalletList = palletPositionService.findPalletPositionByPalletGroup(flexiblePositionGroup, partSzieType, pallet_order);

        //如果“可拉回的托盘位置列表”为空，组装返回值，拉回托盘为入参托盘基础信息实体对应的托盘位置ID，中控托盘编号为空，托盘类型id为入参托盘基础信息实体中的托盘类型id，结束逻辑。
        if (canBackPalletList.isEmpty()) {
            Map<String, Object> map = new HashMap<>();
            map.put("back_pallet_position_id", pallet_position_id);
            map.put("back_ccs_pallet_no", "");
            map.put("back_pallet_type_id", pallet_type_id);
            returnList.add(map);
            return returnList;
        }

        //筛选出未占用的“可拉回的托盘位置列表”。遍历“可拉回的托盘位置列表”，根据“:”拆分“柔性托盘位置组”，获取“:”之后的柔性点位占位情况，按二进制转换为数字。
        // 将“柔性点位占位情况”和“托盘柔性点位组的占位情况”做“与”运算，如果结果为0，将该条数据存入“可拉回的托盘位置列表”。
        for (Map<String, Object> map : canBackPalletList) {
            String position_group = StringUtils.getStringValue(map.get("flexible_position_group"));
            String substring = position_group.substring(position_group.indexOf(":")+1, position_group.length());
            int positionNum = Integer.parseInt(substring, 2);
            if ((positionNum & flexible_position_ready) == 0) {
                can_back_pallets.add(map);
            }
        }

        //如果“可拉回的托盘位置列表”为空，组装返回值，拉回托盘为入参托盘基础信息实体对应的托盘位置ID，中控托盘编号为空，托盘类型id为入参托盘基础信息实体中的托盘类型id，结束逻辑。
        if (can_back_pallets.isEmpty()) {
            keyFieldsMap.put("PALLET_POSITION_NO",palletDeliveredPosition);
            logMessage = "【拉回托盘策略】未找到可拉回托盘，原因：柔性点位被占用";
            log.info(logService.formatMap(logMessage,stationNoL1, null,keyFieldsMap));
            return returnList;
        }

        //(11)创建变量“可用托盘位置点位占位情况”。int current_position_ready=0;13)创建变量“可用托盘位置点位占位情况”。int current_position_ready=0;
        int current_position_ready = 0;

        //(12)选出“最终拉回托盘列表”。遍历“可拉回的托盘位置列表”，处理逻辑如下：
        for (int i = 0; i < can_back_pallets.size(); i++) {
            Map<String, Object> can_back_pallet = can_back_pallets.get(i);
            // a.如果“托盘柔性点位组的占位情况”= = 2“柔性点位占用个数”-1，退出循环。
            if (flexible_position_ready == Math.pow(2,flexibility_pointPosition_occupation_num)-1){
                break;
            }
            // a.获取托盘位置编号、托盘类型ID、柔性托盘位置组。
            String position_group = StringUtils.getStringValue(can_back_pallet.get("flexible_position_group"));
            // b.“可用托盘位置点位占位情况” = 根据“:”拆分“柔性托盘位置组”，获取“:”之后的柔性点位占位情况，按二进制转换为数字。
            current_position_ready = Integer.parseInt(position_group.substring(position_group.indexOf(":")+1, position_group.length()), 2);
            // c.判断当前位置是否可用。将“可用托盘位置点位占位情况”和“托盘柔性点位组的占位情况”做“与”运算，如果结果不是0，继续遍历下一条数据。
            if ((current_position_ready & flexible_position_ready) != 0) {
                continue;
            }
            //d.将当前托盘位置数据存入“最终拉回托盘列表”。
            final_back_pallets.add(can_back_pallet);

            //e.更新“托盘柔性点位组的占位情况”。将“托盘柔性点位组的占位情况”和“可用托盘位置点位占位情况”做“或”运算，将结果赋值给“托盘柔性点位组的占位情况”。
            flexible_position_ready = flexible_position_ready | current_position_ready;
        }

        //(13)循环完毕，遍历“最终拉回托盘列表”，组装返回值返回。结束逻辑。
        for (Map<String, Object> final_back_pallet : final_back_pallets) {
            String ccs_pallet_no = StringUtils.getStringValue(final_back_pallet.get("ccs_pallet_no"));
            String pallet_position_id1 = StringUtils.getStringValue(final_back_pallet.get("pallet_position_id"));
            String pallet_type_id1 = StringUtils.getStringValue(final_back_pallet.get("pallet_type_id"));

            Map<String, Object> map = new HashMap<>();
            map.put("back_pallet_position_id", pallet_position_id1);
            map.put("back_ccs_pallet_no", StringUtils.isEmpty(ccs_pallet_no)?"":ccs_pallet_no);
            map.put("back_pallet_type_id", pallet_type_id1);
            returnList.add(map);
        }

        return returnList;
    }

    /**
     * 拉回柔性空托盘，优先大规格
     *
     * @param palletBasic
     * @param standardParts
     * @return
     */
    public List<Map<String, Object>> getBackPallets(PalletBasic palletBasic, StandardParts standardParts,List<String> backPallet) {
        List<Map<String, Object>> returnList = new ArrayList<>();
        Map<String, Object> returnMap = new HashMap<>();
        //(8)如果入参标准工件实体为空，表示当前是手动更换托盘或者保存工件结果托盘已满调用，所以直接返回空数组，结束逻辑。
        if (standardParts == null || backPallet == null || backPallet.size() == 0){
            returnMap.put("back_pallet_position_id", palletBasic.getPallet_position_id());
            returnMap.put("back_ccs_pallet_no", "");
            returnMap.put("back_pallet_type_id", palletBasic.getPallet_type_id());
            returnList.add(returnMap);
            return returnList;
        }

        //(10)获取“托盘类型”。根据入参“拉回托盘位置”从“托盘位置配置表”中获取“托盘类型ID”。
//        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", backPallet);
//        String pallet_type_id = palletPosition.getPallet_type_id();

        //(11)组装返回值返回，
        // 遍历“拉回托盘位置列表”，
        // 根据托盘位置编号从“托盘位置配置表”中查询“托盘位置实体”数据。
        // 拉回托盘位置ID为入参“拉回托盘位置列表”中托盘位置编号，
        // 拉回中控托盘编号为空，
        // 拉回托盘类型ID为“托盘位置实体”中托盘类型表ID。
        // 结束逻辑。

        for(String s : backPallet){
            Map<String, Object> returnPalletMap = new HashMap<>();
            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", s);
            String pallet_type_id = palletPosition.getPallet_type_id();
            returnPalletMap.put("back_pallet_position_id", s);
            returnPalletMap.put("back_ccs_pallet_no", "");
            returnPalletMap.put("back_pallet_type_id", pallet_type_id);
            returnList.add(returnPalletMap);
        }
        return returnList;
    }
}
