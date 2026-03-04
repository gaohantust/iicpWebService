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
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletDelivered.domain.PalletDelivered;
import com.tjpd.sortingMatching.palletDelivered.service.PalletDeliveredService;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletPullBackStrategy4 {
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
    private PalletHalfBasicService palletHalfBasicService;
    @Autowired
    private PalletPullBackStrategySub palletPullBackStrategySub;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;

    /**
     * 拉回柔性半托或空托盘，优先大规格
     *
     * @param palletBasic
     * @param standardParts
     * @return
     */
    public List<Map<String, Object>> getBackPallets(PalletBasic palletBasic, StandardParts standardParts) {
        List<Map<String, Object>> returnList = new ArrayList<>();

        //(8)如果入参标准工件实体为空，表示当前是手动更换托盘或者保存工件结果托盘已满调用，所以直接返回空数组，结束逻辑。
        if (standardParts == null) {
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
        //(7)创建变量“查找托盘位置的顺序”String pallet_order = “”。判断如果为当前拉回策略类，赋值为“ DESC ”，代码如下：
        String pallet_order = "";
        if (this.getClass() == PalletPullBackStrategy4.class) {
            pallet_order = " DESC ";
        }

        //(8)获取“托盘所属三级工位实体”。根据入参托盘基础信息实体中托盘位置id，从“工位托盘关系表”获取三级工位号。
        // 根据三级工位号调用“调取缓存数据通用方法”中getStationByNo方法获取三级工位实体。
        String pallet_position_id = palletBasic.getPallet_position_id();
        String pallet_type_id = palletBasic.getPallet_type_id();
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", pallet_position_id);
        String stationId = stationPalletRelationList.get(0).getStationId();
        Station stationByNo3 = stationService.getStationByNo(stationId);
        String stationNoL1 = stationByNo3.getStationNoL1();//一级工位编号
        boolean isVirtualSteel = stationByNo3.getIsVirtualSteel();//是否使用虚拟托盘
        String parentStation = stationByNo3.getParentId();//二级停靠位
        String partSizeTypeNos = stationByNo3.getPartSizeTypeNos();//可分拣/码盘工件尺寸类型
        String afterPartSizeTypeNos = "";
        String[] split = partSizeTypeNos.split(",");
        for (int i = 0; i < split.length; i++) {
            afterPartSizeTypeNos += "'" + split[i] + "',";
        }
        afterPartSizeTypeNos = afterPartSizeTypeNos.substring(0, afterPartSizeTypeNos.length() - 1);

        String part_model = standardParts.getPart_model();

        //(9)获取“拉走托盘码盘策略”。从入参托盘基础信息实体中获取码盘策略。
        Integer pallet_strategy = palletBasic.getPallet_strategy();//码盘策略
        // (10)创建变量“工件流向”，String part_flow = “”。
        String part_flow = "";

        //(11)获取“工件流向”。如果“拉走托盘码盘策略”为4按工件流向码盘且入参标准工件实体不为空，执行以下逻辑：
        if (standardParts != null && pallet_strategy == 4) {
            //如果入参“三级工位实体”中的“是否使用虚拟钢板”为“true”，
            if (isVirtualSteel) {
                // 根据“三级工位实体”中的“停靠位”和入参“标准工件实体”中的“工件型号”从“虚拟托盘基础信息表”、“虚拟托盘工件表”
                // 获取“状态”为“5（码盘进行中）”的虚拟钢板工件数据。如果数据不为空，将“工件流向”改为获取的工件流向。
                List<Map<String, Object>> virtualPalletParts = virtualPalletsService.findByStationNoAndStatusAndPartModel(parentStation, part_model, 5);
                if (!virtualPalletParts.isEmpty()) {
                    part_flow = StringUtils.getStringValue(virtualPalletParts.get(0).get("part_flow"));
                }
            } else {
                //如果入参“三级工位实体”中的“是否使用虚拟钢板”不为“true”，则根据入参“三级工位实体”中的“停靠位”和入参“标准工件实体”中
                // 的“工件型号”从“生产任务表”、“生产任务子表”中获取任务状态为1（执行中）的任务工件数据。如果数据不为空，将“工件流向”改为获取的工件流向。
                List<Map<String, Object>> taskParts = receiveTaskService.findByStationNoAndStatusAndPartModel(parentStation, part_model, 1);
                if (!taskParts.isEmpty()) {
                    part_flow = StringUtils.getStringValue(taskParts.get(0).get("part_flow"));
                }
            }

            //如果上面没有获取到工件流向。根据入参“标准工件实体”中的“工件型号”从“托盘预分配工件实时表”查询时间最早，“任务状态”为“-1（已下发）”
            // ，工件尺寸类型编号包含三级工位实体中“可分拣/码盘工件尺寸类型”属性值，按工件尺寸类型倒序排序，将“工件流向”改为获取的工件流向。
            if (StringUtils.isEmpty(part_flow)) {
                List<Map<String, Object>> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByPartModelAndStatus(part_model, afterPartSizeTypeNos);
                if (!palletPreAllocatePartRealtimes.isEmpty()) {
                    part_flow = StringUtils.getStringValue(palletPreAllocatePartRealtimes.get(0).get("part_flow"));
                }
            }
        }


        String partSzieType = "";
        //(9)获取“当前工件尺寸类型”。调用“获取需放置工件尺寸列表”获取，入参标准工件实体、三级工位实体为方法入参。
        List<String> partSzieTypes = palletPullBackStrategySub.getPartSzieType(standardParts, stationByNo3);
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

        //(10)获取“托盘柔性点位组的占位情况”。
        //1)获取“柔性点位组”和“柔性点位位置数”。根据入参“拉走托盘基础信息”中拉走托盘位置id，从“托盘位置配置表”中获取柔性托盘位置组信息。
        // 根据“:”拆分，获取“:”之前的柔性点位组和“:”之后的柔性点位占位情况。
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_id);
        String flexible_position_group = palletPosition.getFlexible_position_group();
        String flexiblePositionGroup = flexible_position_group.substring(0, flexible_position_group.indexOf(":"));//柔性点位组
        String flexiblePositionNum = flexible_position_group.substring(flexiblePositionGroup.length() + 1, flexible_position_group.length());//柔性点位位置数

        //2)“柔性点位占用个数”= “:”之后的柔性点位占位情况.length。
        flexibility_pointPosition_occupation_num = flexiblePositionNum.length();

        //3)获取拉走托盘位置柔性组的“托盘位置信息列表”。
        //根据上一步获取的柔性点位组，通过“托盘位置配置表”、“托盘基础信息表”内连接联表查询“托盘位置实体列表”，
        // 查询内容：拉回托盘位置编号、托盘类型id、柔性托盘位置组，
        // 查询条件：同组的托盘位置、“父托盘位置ID”为空、并且托盘位置号不是入参托盘基础信息实体中的托盘位置号。
        List<Map<String, Object>> palletPositionList = palletPositionService.findPalletByPalletGroupAndPalletPositionNo(flexiblePositionGroup, pallet_position_id);

        //从“托盘已呼叫表”中查询“托盘位置实体列表”，查询内容：拉回托盘位置编号、托盘类型id、柔性托盘位置组，查询条件：同组的托盘位置。
        List<Map<String, Object>> palletDeliveredList = palletDeliveredService.findPalletByPositionGroup(flexiblePositionGroup);
        String palletDeliveredPosition = "";
        if (!palletDeliveredList.isEmpty()) {
            for (Map<String, Object> map : palletDeliveredList) {
                String pallet_position_no = StringUtils.getStringValue(map.get("pallet_position_no"));
                palletDeliveredPosition += pallet_position_no + ",";
            }
            palletDeliveredPosition = palletDeliveredPosition.substring(0, palletDeliveredPosition.length() - 1);
        }

        //将以上两个结果集合并，得到最终的“托盘位置信息列表”。
        palletPositionList.addAll(palletDeliveredList);

        //4)声明当前“托盘柔性点位组的占位情况”，int flexible_position_ready = 0。
        int flexible_position_ready = 0;

        //遍历“托盘位置信息列表”，将“柔性托盘位置组”根据“:”拆分，获取“:”之后的柔性点位占位情况，按二进制转换为数字。
        // 将“柔性点位占位情况”和“托盘柔性点位组的占位情况”做“或”运算，将结果赋值给“托盘柔性点位组的占位情况”。
        for (Map<String, Object> map : palletPositionList) {
            String position_group = StringUtils.getStringValue(map.get("flexible_position_group"));
            int positionNum = Integer.parseInt(position_group.substring(position_group.indexOf(":") + 1, position_group.length()), 2);
            flexible_position_ready = flexible_position_ready | positionNum;
        }

        //(11)获取“可拉回的托盘位置列表”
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
            int positionNum = Integer.parseInt(position_group.substring(position_group.indexOf(":") + 1, position_group.length()), 2);
            if ((positionNum & flexible_position_ready) == 0) {
                can_back_pallets.add(map);
            }
        }

        //如果“可拉回的托盘位置列表”为空，记录日志“【拉回托盘策略】未找到可拉回托盘，原因：柔性点位被占用”，直接返回空列表，结束逻辑。
        if (can_back_pallets.isEmpty()) {
            keyFieldsMap.put("PALLET_POSITION_NO", palletDeliveredPosition);
            logMessage = "【拉回托盘策略】未找到可拉回托盘，原因：柔性点位被占用";
            log.info(logService.formatMap(logMessage, stationNoL1, null, keyFieldsMap));
            return returnList;
        }

        //(12)获取“可用的托盘半托信息列表”
        //遍历“可拉回的托盘位置列表”，获取所有“托盘类型ID”，以“，”做拼接。
        String palletTypeIds = "";
        for (Map<String, Object> map : can_back_pallets) {
            palletTypeIds += "'" + StringUtils.getStringValue(map.get("pallet_type_id")) + "',";
        }
        palletTypeIds = palletTypeIds.substring(0, palletTypeIds.length() - 1);

        String palletDelivereds = "";
        // 获取“托盘已呼叫表中的所有中控托盘编号”，查询“托盘已呼叫表”中所有“中控托盘编号”，以“，”做拼接。
        List<PalletDelivered> palletDeliveredsList = palletDeliveredService.findAll();
        if (!palletDeliveredsList.isEmpty()) {
            for (PalletDelivered palletDelivered : palletDeliveredsList) {
                palletDelivereds += "'" + palletDelivered.getCcs_pallet_no() + "',";
            }
            palletDelivereds = palletDelivereds.substring(0, palletDelivereds.length() - 1);
        }

        // 	查询指定托盘类型的托盘半托基础信息表，在“托盘半托基础信息表”查询字段：中控托盘编号、托盘类型ID。
        // 查询条件：托盘类型ID在拼接好的“托盘类型ID”中,如果变量“工件流向”不是空，那么工件流向为变量“工件流向”。
        // 按照托盘类型ID“查找托盘位置的顺序”排序，已码放数量倒序，已码放重量倒序排序。
        List<Map<String, Object>> halfPalletList = palletHalfBasicService.findHalfPalletByPalletType(palletTypeIds, pallet_order, part_flow, palletDelivereds);

        //(13)创建变量“可用托盘位置点位占位情况”。int current_position_ready=0;
        int current_position_ready = 0;
        // (14)创建变量“可用托盘位置索引”。int pallet_index = -1。
        int pallet_index = -1;
        // (15)创建变量“是否存在可用半托”。boolean has_half_pallet = false。
        boolean has_half_pallet = false;

        //(16)选出“最终拉回托盘列表”
        //①　第一层循环，死循环，前处理逻辑如下：
        while (1 == 1) {
            // A.将“可用托盘位置索引”设置为-1。
            pallet_index = -1;
            // B.将“可用托盘位置点位占位情况”设置为0。
            current_position_ready = 0;
            // C.将“是否存在可用半托”设置为false。
            has_half_pallet = false;
            // D.如果“托盘柔性点位组的占位情况”= = 2“柔性点位占用个数”次方-1，结束第一层循环。
            if (flexible_position_ready == Math.pow(2, flexibility_pointPosition_occupation_num) - 1) {
                break;
            }

            //②　    第二层循环，遍历“可拉回的托盘位置列表”，前处理逻辑如下：
            for (int i = 0; i < can_back_pallets.size(); i++) {
                Map<String, Object> can_back_pallet = can_back_pallets.get(i);
                // a.获取托盘位置编号、托盘类型ID、柔性托盘位置组。
                String position_group = StringUtils.getStringValue(can_back_pallet.get("flexible_position_group"));
                String pallet_position_no = StringUtils.getStringValue(can_back_pallet.get("pallet_position_id"));
                String pallet_type_id2 = StringUtils.getStringValue(can_back_pallet.get("pallet_type_id"));
                // b.“可用托盘位置点位占位情况” = 根据“:”拆分“柔性托盘位置组”，获取“:”之后的柔性点位占位情况，按二进制转换为数字。
                current_position_ready = Integer.parseInt(position_group.substring(position_group.indexOf(":") + 1, position_group.length()), 2);
                // c.判断当前位置是否可用。将“可用托盘位置点位占位情况”和“托盘柔性点位组的占位情况”做“与”运算，如果结果不是0，继续遍历下一条数据。
                if ((current_position_ready & flexible_position_ready) != 0) {
                    continue;
                }
                // d.如果“可用托盘位置索引”为-1，则将“可用托盘位置索引”赋值为第二层循环当前索引值。
                if (pallet_index == -1) {
                    pallet_index = i;
                }

                //    ③　        第三层循环，遍历“可用的托盘半托信息列表”。
                for (int j = 0; j < halfPalletList.size(); j++) {
                    Map<String, Object> halfPallet = halfPalletList.get(j);
                    String pallet_type_id3 = StringUtils.getStringValue(halfPallet.get("pallet_type_id"));
                    Integer is_already_use = StringUtils.getIntegerValue(halfPallet.get("is_already_use"));//半托是否已使用 1是，0否
                    //I.如果托盘类型ID与第二层循环的托盘类型ID不相同或者当前可用托盘半托信息实体的“半托是否已使用”为是，继续处理下一条记录。
                    if (!pallet_type_id3.equals(pallet_type_id2) || is_already_use == 1) {
                        continue;
                    }
                    // II.“是否存在可用半托”设置为true。
                    has_half_pallet = true;
                    // III.更新“当前可用托盘半托信息实体”的托盘位置编号为第二层循环的托盘位置编号,
                    // 更新“半托是否已使用”属性为true，将“当前可用托盘半托信息实体”存入“最终拉回托盘列表”。
                    halfPallet.put("pallet_position_id", pallet_position_no);
                    halfPallet.put("is_already_use", 1);
                    final_back_pallets.add(halfPallet);

                    // IV.跳出第三层循环。
                    break;
                }

                //④　    第二层循环后处理逻辑如下：
                //如果“是否存在可用半托”为true，跳出第二层循环。
                if (has_half_pallet) {
                    break;
                }
            }

            //⑤　第一层循环后处理逻辑如下：
            //E.如果“是否存在可用半托”为false，表示没有半托托盘，需要安排空托盘，将“可拉回的托盘位置列表”中“可用托盘位置索引”处的数据存入“最终拉回托盘列表”。
            if (!has_half_pallet) {
                Map<String, Object> map = can_back_pallets.get(pallet_index);
                String flexible_position_group1 = StringUtils.getStringValue(map.get("flexible_position_group"));
                final_back_pallets.add(map);
                //“可用托盘位置点位占位情况” = 根据“:”拆分当前可用空托盘位置的“柔性托盘位置组”，获取“:”之后的柔性点位占位情况，按二进制转换为数字。
                current_position_ready = Integer.parseInt(flexible_position_group1.substring(flexible_position_group1.indexOf(":") + 1, flexible_position_group1.length()), 2);
            }
            //F.更新“托盘柔性点位组的占位情况”。将“托盘柔性点位组的占位情况”和“可用托盘位置点位占位情况”做“或”运算，将结果赋值给“托盘柔性点位组的占位情况”。
            flexible_position_ready = flexible_position_ready | current_position_ready;
        }

        //(17)循环完毕，遍历“最终拉回托盘列表”，组装返回值返回。结束逻辑。
        for (Map<String, Object> final_back_pallet : final_back_pallets) {
            String ccs_pallet_no = StringUtils.getStringValue(final_back_pallet.get("ccs_pallet_no"));
            String pallet_position_id1 = StringUtils.getStringValue(final_back_pallet.get("pallet_position_id"));
            String pallet_type_id1 = StringUtils.getStringValue(final_back_pallet.get("pallet_type_id"));

            Map<String, Object> map = new HashMap<>();
            map.put("back_pallet_position_id", pallet_position_id1);
            map.put("back_ccs_pallet_no", StringUtils.isEmpty(ccs_pallet_no) ? "" : ccs_pallet_no);
            map.put("back_pallet_type_id", pallet_type_id1);
            returnList.add(map);
        }

        return returnList;
    }

    /**
     * 拉回柔性半托或空托盘
     *
     * @param palletBasic
     * @param standardParts
     * @return
     */
    public List<Map<String, Object>> getBackPallets(PalletBasic palletBasic, StandardParts standardParts, List<String> backPallet) {
        List<Map<String, Object>> returnList = new ArrayList<>();
        Map<String, Object> returnMap = new HashMap<>();
        //(8)如果入参标准工件实体为空，表示当前是手动更换托盘或者保存工件结果托盘已满调用，所以直接返回空数组，结束逻辑。
        if (standardParts == null || backPallet == null || backPallet.size() == 0) {
            returnMap.put("back_pallet_position_id", palletBasic.getPallet_position_id());
            returnMap.put("back_ccs_pallet_no", "");
            returnMap.put("back_pallet_type_id", palletBasic.getPallet_type_id());
            returnList.add(returnMap);
            return returnList;
        }

        //(8)获取“托盘所属三级工位实体”。根据入参托盘基础信息实体中托盘位置id，从“工位托盘关系表”获取三级工位号。
        // 根据三级工位号调用“调取缓存数据通用方法”中getStationByNo方法获取三级工位实体。
        String pallet_position_id = palletBasic.getPallet_position_id();
        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", pallet_position_id);
        String stationId = stationPalletRelationList.get(0).getStationId();
        Station stationByNo3 = stationService.getStationByNo(stationId);
        boolean isVirtualSteel = stationByNo3.getIsVirtualSteel();//是否使用虚拟托盘
        String parentStation = stationByNo3.getParentId();//二级停靠位
        String partSizeTypeNos = stationByNo3.getPartSizeTypeNos();//可分拣/码盘工件尺寸类型

        String afterPartSizeTypeNos = "";
        String[] split = partSizeTypeNos.split(",");
        for (int i = 0; i < split.length; i++) {
            afterPartSizeTypeNos += "'" + split[i] + "',";
        }
        afterPartSizeTypeNos = afterPartSizeTypeNos.substring(0, afterPartSizeTypeNos.length() - 1);

        String part_model = standardParts.getPart_model();

        //(9)获取“拉走托盘码盘策略”。从入参托盘基础信息实体中获取码盘策略。
        Integer pallet_strategy = palletBasic.getPallet_strategy();//码盘策略
        // (10)创建变量“工件流向”，String part_flow = “”。
        String part_flow = "";

        //(11)获取“工件流向”。如果“拉走托盘码盘策略”为4按工件流向码盘且入参标准工件实体不为空，执行以下逻辑：
        if (standardParts != null && (pallet_strategy == 4 || pallet_strategy == 14)) {
            //如果入参“三级工位实体”中的“是否使用虚拟钢板”为“true”，
            if (isVirtualSteel) {
                // 根据“三级工位实体”中的“停靠位”和入参“标准工件实体”中的“工件型号”从“虚拟托盘基础信息表”、“虚拟托盘工件表”
                // 获取“状态”为“5（码盘进行中）”的虚拟钢板工件数据。如果数据不为空，将“工件流向”改为获取的工件流向。
                List<Map<String, Object>> virtualPalletParts = virtualPalletsService.findByStationNoAndStatusAndPartModel(parentStation, part_model, 5);
                if (!virtualPalletParts.isEmpty()) {
                    part_flow = StringUtils.getStringValue(virtualPalletParts.get(0).get("part_flow"));
                }
            } else {
                //如果入参“三级工位实体”中的“是否使用虚拟钢板”不为“true”，则根据入参“三级工位实体”中的“停靠位”和入参“标准工件实体”中
                // 的“工件型号”从“生产任务表”、“生产任务子表”中获取任务状态为1（执行中）的任务工件数据。如果数据不为空，将“工件流向”改为获取的工件流向。
                List<Map<String, Object>> taskParts = receiveTaskService.findByStationNoAndStatusAndPartModel(parentStation, part_model, 1);
                if (!taskParts.isEmpty()) {
                    part_flow = StringUtils.getStringValue(taskParts.get(0).get("part_flow"));
                }
            }

            //如果上面没有获取到工件流向。根据入参“标准工件实体”中的“工件型号”从“托盘预分配工件实时表”查询时间最早，“任务状态”为“-1（已下发）”
            // ，工件尺寸类型编号包含三级工位实体中“可分拣/码盘工件尺寸类型”属性值，按工件尺寸类型倒序排序，将“工件流向”改为获取的工件流向。
            if (StringUtils.isEmpty(part_flow)) {
                List<Map<String, Object>> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByPartModelAndStatus(part_model, afterPartSizeTypeNos);
                if (!palletPreAllocatePartRealtimes.isEmpty()) {
                    part_flow = StringUtils.getStringValue(palletPreAllocatePartRealtimes.get(0).get("part_flow"));
                }
            }
        }

        String palletNos = "";
        //从“托盘已呼叫表”中查询“托盘位置实体列表”，查询内容：托盘编号
        List<PalletDelivered> deliveredServiceAll = palletDeliveredService.findAll();
        if (!deliveredServiceAll.isEmpty()){
            for (PalletDelivered palletDelivered : deliveredServiceAll) {
                String pallet_no = palletDelivered.getPallet_no();
                palletNos = "'"+pallet_no+"',";

            }
            if (StringUtils.isNotEmpty(palletNos)){
                palletNos = palletNos.substring(0,palletNos.length()-1);
            }
        }

        //(12)获取“可用的托盘半托信息列表”
        // 查询指定托盘类型的托盘半托基础信息表，在“托盘半托基础信息表”查询字段：中控托盘编号、托盘类型ID。
        // 查询条件：托盘类型ID为“托盘类型”，如果变量“工件流向”不是空，那么工件流向为变量“工件流向”。按照已码放数量倒序，已码放重量倒序排序。
        List<Map<String, Object>> halfPallet = palletHalfBasicService.findByPalletTypeAndPartFlow(null, part_flow,palletNos);

        //如果“可用的托盘半托信息列表”为空，那么组装返回值，拉回托盘位置ID为入参“拉回托盘位置”，拉回中控托盘编号为空，拉回托盘类型ID为“托盘类型ID”，结束逻辑。
        //(22)组装返回值，
        // 遍历“拉回托盘位置列表”，如果当前索引==0，如果“可用的托盘半托信息列表”不为空，遍历“可用的托盘半托信息列表”获取相同托盘类型的数据，组装返回值，跳过当前循环。
        // 根据托盘位置编号从“托盘位置配置表”中查询“托盘位置实体”数据。拉回托盘位置ID为“托盘位置实体”中的托盘位置编号，拉回中控托盘编号为空，拉回托盘类型ID为“托盘位置实体”中的“托盘类型ID”。
        backPalletLoop:
        for(int i=0;i<backPallet.size();i++){
            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", backPallet.get(i));
            String palletTypeId = palletPosition.getPallet_type_id();
            Map<String, Object> resultMap = new HashMap<>();
            if(i==0){
                if(halfPallet != null && halfPallet.size() > 0){
                    halfPalletLoop:
                    for(Map<String, Object> map : halfPallet){
                        String vaulePalletTypeId = StringUtils.getStringValue(map.get("pallet_type_id"));
                        String ccs_pallet_no = StringUtils.getStringValue(map.get("ccs_pallet_no"));
                        if(vaulePalletTypeId.equals(palletTypeId)){

                            resultMap.put("back_pallet_position_id", backPallet.get(i));
                            resultMap.put("back_ccs_pallet_no", ccs_pallet_no);
                            resultMap.put("back_pallet_type_id", palletTypeId);
                            returnList.add(resultMap);
                            continue backPalletLoop;
                        }
                    }
                }
            }
            resultMap.put("back_pallet_position_id", backPallet.get(i));
            resultMap.put("back_ccs_pallet_no", "");
            resultMap.put("back_pallet_type_id", palletTypeId);
            returnList.add(resultMap);
        }

        return returnList;
    }
}
