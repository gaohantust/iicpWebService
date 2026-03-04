package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletPullingStrategy.PalletPullAwayStrategy;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartModelFlowSizeTypeQty;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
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
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.util.*;

/**
 * 规划工件托盘位置调用类
 */
@Service
@Transactional
public class PalletizerPlan extends CommonMethod {
    private final static Logger log = LoggerFactory.getLogger(PalletizerPlan.class);

    private LogService logService = new LogService();
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PalletizerStrategy palletizerStrategy;
    @Autowired
    private PalletizerStrategy5 palletizerStrategy5;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPullAwayStrategy palletPullAwayStrategy;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;

    /**
     * 6.1.即时/随动码盘
     *
     * @param requestId       请求id
     * @param standardPart    标准工件实体（从链板线或传送带抓取工件码盘必填）
     * @param stationNo       托盘所属工位编号（可能为三级分拣工位、二级码盘工位 或 三级码盘工位）
     * @param casingPart      钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）
     * @param taskNo          托盘所属工位编号（可能为三级分拣工位、二级码盘工位 或 三级码盘工位）
     * @param virtualPalletNo 虚拟托盘工件实体（从实际钢板或虚拟钢板抓取工件时必填）：
     * @param part_order      工件顺序，如果不是联抓工件默认值0，如果是联抓工件第一个是1第二个是2：
     * @return 托盘已码放工件信息表实体
     */
    public PalletPostStackPart stackAtOnce(String sort_no,String requestId,
                                           StandardParts standardPart,
                                           String stationNo,
                                           CasingPart casingPart,
                                           String taskNo, VirtualPalletParts virtualPalletNo, String graphCodeContent, String plainCodeContent, String request_log_id, Map<String, Object> mapAtomicReference,int part_order,Map<String, Object> keyFieldsMap) throws Exception {
        //（1）定义变量“托盘已码放工件信息表实体”PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart = null;
        //（2）取得“托盘所属工位实体”。
        // 根据入参“托盘所属工位编号”调用云缓存数据接口“返回一个工位配置参数”方法获取“托盘所属工位实体”。
        Station stationByNo = getStationByNo(stationNo);

        //（3）判断是否需要托盘信息。
        // 如果“托盘所属工位实体”的“是否拥有实物托盘或虚拟托盘”属性值为否
        // 则无需提供托盘信息，直接返回变量“托盘已码放工件信息表实体”（当前为null），结束处理。
        int stationTypeL1 = stationByNo.getStationTypeL1();
        boolean hasPallets = stationByNo.getHasPallets();//是否拥有实物托盘或虚拟托盘
        if (!hasPallets) {
            return palletPostStackPart;
        }
        //（4）取得工件的“工件型号、工件尺寸类型编号、抓取工件类型、工件序号”属性值
        // 。如果入参“标准工件实体”不为空，
        String id = "";
        String part_model = "";
        String part_flow = "";
        String casingId = "";
        String part_no = "";
        Integer size_type_no = null;
        Integer grab_type = null;//抓取工件类型1：单抓，2：桁架双抓
        Integer sort_number = null;
        String plain_code_content = "";
        String graphCodeContent1 = "";
        // 从该实体中取得“工件型号、工件尺寸类型编号、抓取工件类型”属性值，
        // 否则从“钢板工件实体”中取得“工件型号、工件尺寸类型编号、抓取工件类型、工件序号”属性值。
        if (standardPart != null) {
            id = standardPart.getId();
            part_model = standardPart.getPart_model();
            size_type_no = standardPart.getSize_type_no();
            grab_type = standardPart.getGrab_type();
//            part_flow = standardPart.getPart_flow();
        }
        if (casingPart != null) {
            part_model = casingPart.getPart_model();
            size_type_no = casingPart.getSize_type_no();
            grab_type = casingPart.getGrab_type();
            sort_number = casingPart.getSort_number();
//            part_flow = casingPart.getPart_flow();
            casingId = casingPart.getCasing_id();
            part_no = casingPart.getPart_no();
            plain_code_content = casingPart.getPlain_code_content();
            graphCodeContent1 = casingPart.getGraph_code_content();
        }
        //20240218 工件流向取值修改
        //工件流向获取值：
        // 如果入参“任务编号”不为空，则通过任务编号和工件型号从“生产任务工件表”获取工件流向。
        // 如果入参“虚拟托盘工件表实体”不为空，则从“虚拟托盘工件表实体”获取。
        if (StringUtils.isNotEmpty(taskNo)) {
            TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndPartModel(taskNo, part_model);
            if (taskParts != null) {
                part_flow = taskParts.getPart_flow();
            }
        } else if (virtualPalletNo != null) {
            part_flow = virtualPalletNo.getPart_flow();
        }
        if (standardPart == null && casingPart == null) {
            //TODO 记录日志
            return null;
        }
        //（5）取得“停靠位下需分拣工件型号列表”
        // List<PartModelFlowSizeTypeQty>。
        // 将上一步取得的“工件型号、工件流向、工件尺寸类型编号”属性值封装到Bean对象PartModelFlowSizeTypeQty中，
        // 然后将Bean对象PartModelFlowSizeTypeQty放到“停靠位下需分拣工件型号列表”
        // List<PartModelFlowSizeTypeQty>中。
        List<PartModelFlowSizeTypeQty> partModelFlowSizeTypeQtyList = new ArrayList<>();
        PartModelFlowSizeTypeQty partModelFlowSizeTypeQty = new PartModelFlowSizeTypeQty();
        partModelFlowSizeTypeQty.setPartModel(part_model);
        partModelFlowSizeTypeQty.setPartFlow(part_flow);
        partModelFlowSizeTypeQty.setSizeTypeNo(size_type_no);
        //（6）取得“托盘所属三级工位列表”List<Station> station3s。
        partModelFlowSizeTypeQtyList.add(partModelFlowSizeTypeQty);
        //①　如果“托盘所属工位实体”的“工位级别”属性为2，
        List<Station> station3s = new ArrayList<>();
        int stationLevel = stationByNo.getStationLevel();
        if (stationLevel == 2) {
            // 根据“托盘所属工位实体”的工位编号属性值调用云缓存数据接口中“返回所有工位配置参数”方法获取“托盘所属三级工位列表”。
            station3s = cloudStations(null, stationNo, null, null);
        }
        if (stationLevel == 3) {//如果“托盘所属工位实体”的“工位级别”属性为3
            //如果工件的“抓取工件类型”为“2桁架双抓”，根据parentId调用“调取缓存数据通用方法”中getStation3sByParentId方法获取“托盘所属三级工位列表”
            if (grab_type == 2) {
                String parentId = stationByNo.getParentId();
                List<Station> stations = stationService.getStation3sByParentId(parentId);
                station3s.addAll(stations);
            } else {
                //①　如果工件的“抓取工件类型”为“1单抓”，将该“托盘所属工位实体”放到“托盘所属三级工位列表”中。
                station3s.add(stationByNo);
            }
        }
        if (grab_type == 1) {
            //②　如果工件的“抓取工件类型”为“1单抓”，
            // 从“托盘所属三级工位列表”中删除“是否双桁架”为“是”的记录；

            for (int i = 0; i < station3s.size(); i++) {
                Station station = station3s.get(i);
                boolean isDoubleTruss = station.getIsDoubleTruss();
                if (isDoubleTruss) {
                    station3s.remove(i);
                    i--;
                }
            }
        }
        if (grab_type == 2) {
            // 如果工件的“抓取工件类型”为“2桁架双抓”，从“托盘所属三级工位列表”中删除“是否双桁架”为“否”的记录。
            for (int i = 0; i < station3s.size(); i++) {
                Station station = station3s.get(i);
                boolean isDoubleTruss = station.getIsDoubleTruss();
                if (!isDoubleTruss) {
                    station3s.remove(i);
                    i--;
                }
            }
        }
        //（7）判断是否按需码盘（分拣后立即码盘的实际钢板工位不允许配置“按需分拣”相关分拣策略）。
        // 如果“托盘所属工位实体”的“一级工位类型”属性为“1401：机器人运动传送带码盘、1501：桁架静止链板线码盘 或 1502：桁架运动链板线码盘”，
        // 且“分拣策略”≥10（按需分拣相关分拣策略），
        // 且“是否支持按需分拣”为是，则为按需码盘，
        // 根据“请求id、托盘所属三级工位列表、工件型号、虚拟托盘编号（可能为空）、工件序号（可能为空）
        // ”调用“按需码盘”方法，将“按需码盘”方法返回值赋给变量“托盘已码放工件信息表实体”并返回，结束处理。
        int sortingStrategy = stationByNo.getSortingStrategy();
        boolean supportOnDemand = stationByNo.getSupportOnDemand();
        if ((stationTypeL1 == 1401 || stationTypeL1 == 1501 || stationTypeL1 == 1502) && sortingStrategy >= 50 && supportOnDemand) {
            palletPostStackPart = stackAsRequired(requestId, station3s, part_model, virtualPalletNo, sort_number, graphCodeContent, plainCodeContent, taskNo);
            return palletPostStackPart;
        }

        //（8）取得“预分配工件实时表或虚拟托盘工件表id”。
        //①　定义变量“预分配工件实时表或虚拟托盘工件表id”：String predistributionOrVirtualPalletPartId = null。
        String predistributionOrVirtualPalletPartId = null;
        //②　如果为实际钢板分拣
        // 【“托盘所属工位实体”的“是否（自动）分拣工位”属性为是】，
        boolean isSortingType = stationByNo.getIsSortingType();
        if (isSortingType) {
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘-实际钢板获取托盘预分配实时数据信息开始", stationByNo.getStationNoL1(), null, null));

            // 根据入参“任务编号”和“钢板工件实体”中工件序号从“托盘预分配工件实时表”中获取ID,赋值给变量“预分配工件实时表或虚拟托盘工件表id”。
            PalletPreAllocatePartRealtimes byParams = palletPreAllocatePartRealtimesService.findByParams(taskNo, String.valueOf(sort_number), part_model);
            if (byParams == null) {
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘-实际钢板获取托盘预分配实时数据信息异常", stationByNo.getStationNoL1(), JSON.toJSONString(byParams, SerializerFeature.WriteMapNullValue), null));
                return null;
            } else {
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘-实际钢板获取托盘预分配实时数据信息结束", stationByNo.getStationNoL1(), JSON.toJSONString(byParams, SerializerFeature.WriteMapNullValue), null));
                predistributionOrVirtualPalletPartId = byParams.getId();
            }

        }
        boolean isVirtualSteel = stationByNo.getIsVirtualSteel();
        //③　如果为虚拟钢板分拣【“托盘所属工位实体”的“是否虚拟钢板”属性为是】，
        if (isVirtualSteel) {
            // 根据入参“虚拟托盘编号”（对应虚拟托盘基础信息表ID）
            // 和“钢板工件实体”的“工件序号”属性（对应“原钢板上工件序号”）
            // 从“虚拟托盘工件表”中获取ID,赋值给变量“预分配工件实时表或虚拟托盘工件表id”。
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘-虚拟钢板获取虚拟托盘工件数据信息开始", stationByNo.getStationNoL1(), null, null));
//            VirtualPallets virtualPallets = virtualPalletsService.findByID(virtualPalletNo);
            VirtualPalletParts byVirtualPalletIdAndNewSortNumber = virtualPalletNo;
//            VirtualPalletParts byVirtualPalletIdAndNewSortNumber = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(virtualPallets.getId(), sort_number);
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘-虚拟钢板获取虚拟托盘工件数据信息结束", stationByNo.getStationNoL1(), JSON.toJSONString(byVirtualPalletIdAndNewSortNumber, SerializerFeature.WriteMapNullValue)));
            if (byVirtualPalletIdAndNewSortNumber == null) {
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘-虚拟钢板获取虚拟托盘工件数据信息异常", stationByNo.getStationNoL1(), null, null));
                return null;
            } else {
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘-虚拟钢板获取虚拟托盘工件数据信息结束", stationByNo.getStationNoL1(), JSON.toJSONString(byVirtualPalletIdAndNewSortNumber, SerializerFeature.WriteMapNullValue)));
                predistributionOrVirtualPalletPartId = byVirtualPalletIdAndNewSortNumber.getId();
            }


        }
        int status = 0;//分拣状态0：未分拣，1：已分拣（分拣成功），2：分拣中，3：无法分拣（超出托盘、三级工位禁用等原因），4：分拣失败，5：托盘无法放置该工件 ，6：行程受限无法抓取（机器人二次停靠时可以尝试再次抓取）、10配置端拾器失败、11无需分拣
        int allocated = 0;//分配状态0：未分配，1：已分配，2：无法分配
        int stack_status = 0;//码盘工位码盘状态0：未码盘，1：码盘成功，2：码盘失败，3：无法码盘（超出托盘等原因）
        //④　如果一级工位类型为1401（机器人运动传送带码盘）或1502（桁架运动链板线码盘）时，
        // 根据工件型号从“托盘预分配工件实时表”中获取分拣状态是1（已分拣），码盘工位码盘状态为0（未码盘），
        // 如果入参图形码内容不为空，根据图形码内容查询，如果入参明码内容不为空，根据明码内容查询，码盘顺序号升序，分拣顺序号升序，获取一条数据中的托盘预分配工件实时表ID。
        if (Global.stationType_1401 == stationByNo.getStationTypeL1() || Global.stationType_1502 == stationByNo.getStationTypeL1()) { // 1401 1502   stack_status=0 status=1 part_model
            String sql = "select * from PALLET_PRE_ALLOCATE_PART_REALTIMES where part_model = '" + part_model + "' and (stack_status = 0 or stack_status = 2) and status = 1 and allocated = 0 ";
            if (!StringUtils.isEmpty(graphCodeContent)) {
                sql += " and graph_code_content = '" + graphCodeContent + "' ";
            }
            if (!StringUtils.isEmpty(plainCodeContent)) {
                sql += " and plain_code_content = '" + plainCodeContent + "'  \n";
            }
            if (!StringUtils.isEmpty(sort_no) || !"null".equals(sort_no)) {
                sql += " and sort_number = " + sort_no + " ";
            }
            sql += " order by entity_createdate desc,stack_status desc, stack_order_num,sort_order_num";
            List<Map<String, Object>> mapList = virtualPalletPartsService.findListBySql(sql, null);
            for (Map<String, Object> map : mapList) {
                predistributionOrVirtualPalletPartId = map.get("id").toString();
                status = StringUtils.getIntegerValue(map.get("status"));
                allocated = StringUtils.getIntegerValue(map.get("allocated"));
                stack_status = StringUtils.getIntegerValue(map.get("stack_status"));
                //并发场景去重
                if (iicpLock.tryLock("pallet_pre_allocate_part_realtimes:" + predistributionOrVirtualPalletPartId)) { //之前没有使用过
                    break;
                }
            }
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("sql", sql);

            PalletPreAllocatePartRealtimes palletPreAllocatePartR = null;
            PalletPreAllocatePartHistories palletPreAllocatePartH = null;
            if (StringUtils.isNotEmpty(graphCodeContent)) {
                palletPreAllocatePartR = palletPreAllocatePartRealtimesService.findByField("graph_code_content", graphCodeContent);
                if (palletPreAllocatePartR == null) {
                    palletPreAllocatePartH = palletPreAllocatePartHistoriesService.findByField("graph_code_content", graphCodeContent);
                }
            } else {
                if (StringUtils.isNotEmpty(plainCodeContent)) {
                    palletPreAllocatePartR = palletPreAllocatePartRealtimesService.findByField("plain_code_content", plainCodeContent);
                    if (palletPreAllocatePartR == null) {
                        palletPreAllocatePartH = palletPreAllocatePartHistoriesService.findByField("plain_code_content", plainCodeContent);
                    }
                }
            }

            if (palletPreAllocatePartR != null) {
                status = palletPreAllocatePartR.getStatus();
                allocated = palletPreAllocatePartR.getAllocated();
                stack_status = palletPreAllocatePartR.getStack_status();
            } else {
                if (palletPreAllocatePartH != null) {
                    status = palletPreAllocatePartH.getStatus();
                    allocated = palletPreAllocatePartH.getAllocated();
                    stack_status = palletPreAllocatePartH.getStack_status();
                }
            }
            String s = status == 1 ? "分拣成功" : "分拣失败或未分拣";
            String s1 = allocated == 1 ? "已分配" : "未分配或无法分配";
            String s2 = stack_status == 0 ? "未码盘" : "码盘成功、码盘失败或无法码盘（超出托盘等原因）";
            log.debug(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】-随动码盘-获取托盘预分配实时数据信息-当前工件分拣状态为" + s +
                            ",分配状态为" + s1 + ",码盘工位码盘状态为" + s2
                    , stationByNo.getStationNoL1(), JSON.toJSONString(linkedHashMap), null));

            if (mapList.isEmpty()) {
//                Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
                keyFieldsMap.put("part_model", part_model);
                // keyFieldsMap.put("DETAIL", "排查问题原因: 1、分拣成功的工件中不存在请求的工件型号 2、分拣成功与请求工件工件型号相同的工件已全部码盘完成");
                //造成非分拣工件原因有以下原因：1.分拣工位机器人分拣没给保存结果导致。2.机器人码盘工位机器人没成功抓取给分拣返回保存成功导致。3.视觉识别相似工件识别错误导致。4.机器人分拣工位，抓a件连带b件放置传送带上导致。
                keyFieldsMap.put("DETAIL", "排查问题原因:1.分拣工位当前工件已实际分拣但未返回保存结果。2.分拣工位抓取工件时连带将其他工件抓取到传送带上。3.码盘工位抓取失败但向分拣系统返回保存成功。4.视觉对相似工件识别错误。");
                log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】请求工件非分拣工位已分拣的工件", stationByNo.getStationNoL1(), JSON.toJSONString(linkedHashMap), keyFieldsMap));
                palletPostStackPart = new PalletPostStackPart();
                Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
                findResultMap.put("special_treatment", FindPalletPositionResultEnum.NOT_SORTED_PART);
                palletPostStackPart.setFindResultMap(findResultMap);

                return palletPostStackPart;
//                // 如果没有数据，则通过工件型号从“托盘预分配工件历史表”查询数据，
//                List<PalletPreAllocatePartHistories> partHistorieslist = palletPreAllocatePartHistoriesService.findListByPartModel(part_model);
//                // 如果不存在数据，则结束处理，
//                if (partHistorieslist == null || partHistorieslist.size() <= 0) {
//                    palletPostStackPart = palletizerStrategySub.estimateExistingPosition(requestId, stationByNo.getStationNoL1());
//                    if (palletPostStackPart != null) {
//                        log.debug(logService.formatMap("【调试支持】从视觉子系统接收【请求工件托盘位置信息】-随动码盘-返回托盘已有位置相同请求已返回", stationByNo.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
//                        return palletPostStackPart;
//                    }
//
////                log.debug(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息-随动码盘-获取托盘预分配实时数据信息-未获取到当前工件信息", stationByNo.getStationNoL1(), null,null));
//                    Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
//                    keyFieldsMap.put("DETAIL", "排查问题原因: 1、可能由于重置任务或重置状态造成实时数据丢失，不能进行码放 2、可能该打码内容对应的工件已码放到托盘");
//                    log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】-随动码盘-获取托盘预分配实时数据信息-未获取到当前工件信息", stationByNo.getStationNoL1(), JSON.toJSONString(linkedHashMap), keyFieldsMap));
//                    return null;
//                } else {
//                    int count = 0;
//                    // 如果存在，将工件型号对应最新一条数据从“托盘预分配工件历史表”迁移到“托盘预分配工件实时表”中。
//                    for (PalletPreAllocatePartHistories palletPreAllocatePartHistories : partHistorieslist) {
//                        if (StringUtils.isEmpty(graphCodeContent) || (StringUtils.isNotEmpty(graphCodeContent) && palletPreAllocatePartHistories.getGraph_code_content().equals(graphCodeContent))) {
//                            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
//                            BeanUtils.copyProperties(palletPreAllocatePartHistories, palletPreAllocatePartRealtimes);
//                            palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
//                            palletPreAllocatePartHistoriesService.delete(palletPreAllocatePartHistories.getId());
//                            mapList = virtualPalletPartsService.findListBySql(sql, null);
//                            predistributionOrVirtualPalletPartId = palletPreAllocatePartRealtimes.getId();
//                            break;
//                        }
//                        count++;
//                    }
//                    if (count == partHistorieslist.size()){//表示托盘预分配实时历史表里也没有这个打码内容的数据
//                        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
//                        keyFieldsMap.put("DETAIL", "排查问题原因: 1、可能由于重置任务或重置状态造成实时数据丢失，不能进行码放 2、可能该打码内容对应的工件已码放到托盘");
//                        log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】-随动码盘-获取托盘预分配实时数据信息-未获取到当前工件信息", stationByNo.getStationNoL1(), JSON.toJSONString(linkedHashMap), keyFieldsMap));
//                        return null;
//                    }
//                }
            }
            if (mapAtomicReference.isEmpty()) {
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualPalletPartId);
                String task_no = palletPreAllocatePartRealtimes.getTask_no();
                String casing_model = palletPreAllocatePartRealtimes.getCasing_model();
                int sortNumber = palletPreAllocatePartRealtimes.getSort_number();
                mapAtomicReference.put("task_no", task_no);
                mapAtomicReference.put("casing_model", casing_model);
                mapAtomicReference.put("sort_number", sortNumber);

            }
        }

        boolean is_pulling = true;

        //（10）如果为实际钢板分拣及码放到虚拟托盘【“托盘所属工位实体”的“工位类型”属性位“1201：桁架分拣到静止链板线”】，
        if (stationTypeL1 == 1201) {
            // 调用“虚拟托盘码盘实现类”的“执行码盘策略”方法execute，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            //TODO 最后一个字段目前不知道 传 true or false
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到虚拟托盘执行的码盘策略开始", stationByNo.getStationNoL1(), null, null));
            palletPostStackPart = palletizerStrategy5.execute(requestId, standardPart, station3s, casingPart, predistributionOrVirtualPalletPartId, true, request_log_id);
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到虚拟托盘执行的码盘策略结束", stationByNo.getStationNoL1(), JSON.toJSONString(palletPostStackPart), null));

        }
        //（9）如果为实际钢板或虚拟钢板分拣及码放到实际托盘
        // 【“托盘所属工位实体”的“是否拥有实物托盘的属性为“是”】
        boolean hasRealPallets = stationByNo.getHasRealPallets();
        if (hasRealPallets) {
            //①　调用“码盘策略调用类”的
            // 即时/随动码放到实际托盘执行的码盘策略”方法executeForActualPallet，
            // 并将方法返回值赋给变量“托盘已码放工件信息表实体”。
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到实际托盘执行的码盘策略开始", stationByNo.getStationNoL1(), null, null));
            palletPostStackPart = palletizerStrategy.executeForActualPallet(requestId, standardPart, partModelFlowSizeTypeQtyList, station3s, casingPart, predistributionOrVirtualPalletPartId, true, stationByNo.getStationNoL1(), request_log_id);
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到实际托盘执行的码盘策略结束", stationByNo.getStationNoL1(), JSON.toJSONString(palletPostStackPart), null));
        }
        //②　如果变量“托盘已码放工件信息表实体”为null或该实体的ID属性为null，
        // 表示无可用托盘，声明变量List<Part> partList,
        // 遍历上面获取的“托盘所属三级工位列表”，组装Part实体存入partList中
        // ，其中“发送工件信息状态”字段为失败,开启新线程，调用“拉走托盘策略”方法。
        if (palletPostStackPart == null || (palletPostStackPart!= null  &&  palletPostStackPart.getIs_call_pullaway_pallet_strategy() != 1 )) {

            //（11）获取“是否使用”属性。获取上面返回值“托盘已码放工件信息表实体”中的“查询托盘位置结果集合”，
            // 调用“获得“分拣系统返回钢板的工件信息的数据接口”中“是否分拣”属性”方法。将“是否使用”赋值给“托盘已码放工件信息表实体”。
            int is_sort = 1;
            if (palletPostStackPart != null) {
                Map<String, FindPalletPositionResultEnum> findResultMap = palletPostStackPart.getFindResultMap();
                is_sort = palletizerStrategySub.getIsSort(findResultMap, station3s.get(0));
            }
            palletPostStackPart.setIs_sort(is_sort);

            if (is_sort == 1 && (palletizerStrategySub.isNeedChangePallet(palletPostStackPart, stationByNo) ||
                    (palletPostStackPart != null && palletPostStackPart.getIs_call_pullaway_pallet_strategy() == 2))) {
                List<Part> partList = new ArrayList<>();
                for (int i = 0; i < station3s.size(); i++) {
                    Part part = new Part();
                    part.setId(id);
                    part.setPalletPreAllocatePartRealtimesId(predistributionOrVirtualPalletPartId);
                    part.setPartModel(part_model);
                    part.setPartFlow(part_flow);
                    part.setSizeTypeNo(size_type_no);
                    part.setSortNumber(sort_number);
                    part.setGrabType(grab_type);
                    part.setReturnPartStatus(2);
                    part.setGraphCodeContent(graphCodeContent1);
                    part.setPartNo(part_no);
                    part.setSortStationNo3(station3s.get(i).getStationNo());
                    part.setStackStationNo3(station3s.get(i).getStationNo());
                    part.setCasingId(casingId);
                    partList.add(part);
                }

                boolean isCalledPalllet = false;//是否因为此工件无可用托盘请求过拉走托盘

                if (grab_type == 2) {//如果是双抓工件，判断是否因为此工件请求过拉走托盘
                    isCalledPalllet = redisService.synchronizedSetKey(Global.redis_changePalletByPart + requestId, is_pulling);
                }
                if (!isCalledPalllet) {
                    //如果不是联抓工件或是第二个联抓工件才走拉走托盘策略
                    if (part_order == 0|| part_order == 2) {
                        //如果没有请求过拉走托盘，调用“拉走托盘策略”方法
                        is_pulling = palletPullAwayStrategy.getPallets(partList,palletPostStackPart,keyFieldsMap);
                        //TODO:修改这里是因为混码盘拉走但是正常盘没拉走但因为有拉走的托盘所以还是要报拉走托盘了，所以只要返回值已码放工件实体中的是否拉走托盘为true那就是true
                        is_pulling = palletPostStackPart.getIs_pulling() || is_pulling;
                        //将拉走托盘策略返回值存储到redis中
                        redisService.set(Global.redis_changePalletByPart + requestId, is_pulling,60);
                    }else {
                        //这里代码是因为第一个联抓工件即时无可用也不能更换托盘改成false是为了日志描述
                        is_pulling = false;
                    }
                } else {
                    //如果已经请求过拉走托盘策略，从redis中将请求过拉走托盘策略的返回值取出来
                    is_pulling = (boolean) redisService.get(Global.redis_changePalletByPart + requestId);
                    redisService.del(Global.redis_changePalletByPart + requestId);
                }
                //调用“拉走托盘策略”方法
//                boolean is_pulling = palletPullAwayStrategy.getPallets(partList);
                if (palletPostStackPart != null) {
                    palletPostStackPart.setIs_pulling(is_pulling);
                } else {
                    palletPostStackPart = new PalletPostStackPart();
                    palletPostStackPart.setIs_pulling(is_pulling);
                }
            }
        }

        //返回变量“托盘已码放工件信息表实体”
        return palletPostStackPart;
    }

    /**
     * 按需码盘 被“即时/随动码盘”的“按需码盘”获取托盘位置时调用。按需码盘是取得事先规划好的实际托盘位置。
     *
     * @param requestId       requestId 请求id
     * @param station3s       station3s 托盘所属三级工位实体列表
     * @param partModel       partModel 工件型号
     * @param virtualPalletNo virtualPalletNo虚拟托盘编号
     * @param sort_number     工件序号
     * @param task_no         任务编号
     * @return 托盘已码放工件信息表实体
     */
    public PalletPostStackPart stackAsRequired(String requestId,
                                               List<Station> station3s,
                                               String partModel,
                                               VirtualPalletParts virtualPalletNo,
                                               Integer sort_number, String graph_code_content, String plain_code_content, String task_no) {
        //(1)获取“托盘预分配工件实时表记录”。
        String stationL1 = "XTJK";
        if (station3s.size() > 0) {
            stationL1 = station3s.get(0).getStationNoL1();
        }
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = new PalletPreAllocatePartRealtimes();
        //①　如果入参虚拟托盘编号为空，20240218 修改前
        // 如果入参任务编号不为空20240218修改后
        // 表示运动传送带码盘，则执行以下逻辑：
        //如果入参的图形码内容不为空，
        // 则通过任务编号、图形码内容和工件型号从“托盘预分配工件实时表”获取数据。
        // 数据数据为空则判断入参的明码内容是否为空。
        // 如果入参的明码内容不为空，则通过任务编号、明码内容和工件型号从“托盘预分配工件实时表”获取数据。
        // 如果数据为空，则从“托盘预分配工件实时表”中获取“工件型号”为入参工件型号、“分配码盘机器人”在入参“托盘所属三级工位实体列表”范围内、分配状态为已分配，分拣状态为已分拣，码盘顺序号最小的一条记录。
        // 如果数据为空，记录错误日志，直接返回null。
        if (StringUtils.isNotEmpty(task_no)) {
            if (StringUtils.isNotEmpty(graph_code_content)) {
//                palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("graph_code_content", graph_code_content);
                palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByQRCode(task_no, partModel, graph_code_content);
            }
            if (palletPreAllocatePartRealtimes == null || StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
                if (StringUtils.isNotEmpty(plain_code_content)) {
//                    palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("plain_code_content", plain_code_content);
                    palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByQRCode(task_no, partModel, plain_code_content);

                }
            }
            if (palletPreAllocatePartRealtimes == null || StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
                palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByTaskNoAndSortNumber(task_no,sort_number);
            }


//            if (palletPreAllocatePartRealtimes == null || StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
//                Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
//                keyFieldsMap.put("part_model",partModel);
//                keyFieldsMap.put("DETAIL", "排查问题原因: 1、分拣成功的工件中不存在请求的工件型号 2、分拣成功与请求工件工件型号相同的工件已全部码盘完成");
//                log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】请求工件非已分拣工件", stationL1, null, keyFieldsMap));
//                return null;
//            }
        }
        if (palletPreAllocatePartRealtimes != null && StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
            String jpql = "from PalletPreAllocatePartRealtimes where part_model=:part_model and status = 1 and allocated = 1 and stack_status =0  order by stack_status desc,stack_order_num asc";
            Map<String, Object> param = new HashMap<String, Object>();
            param.put("part_model", partModel);
            List<PalletPreAllocatePartRealtimes> allocatePartRealtimesServiceAll = palletPreAllocatePartRealtimesService.findAll(jpql, param);
            if (allocatePartRealtimesServiceAll.size() > 0) {
                for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimesTemp : allocatePartRealtimesServiceAll) {
                    if (palletPreAllocatePartRealtimes.getId() == null) {
                        String stack_station = palletPreAllocatePartRealtimesTemp.getStack_station();
                        for (Station station : station3s) {
                            stationL1 = station.getStationNoL1();
                            if (station.getStationNo().equals(stack_station)) {
                                BeanUtils.copyProperties(palletPreAllocatePartRealtimesTemp, palletPreAllocatePartRealtimes);
                                break;
                            }
                        }
                    }
                }
            } else {
                String jpql1 = "from PalletPreAllocatePartHistories where part_model=:part_model and status = 1 and allocated = 1 and stack_status =0  order by stack_status desc,stack_order_num asc";
                List<PalletPreAllocatePartHistories> histories = palletPreAllocatePartHistoriesService.findAll(jpql1, param);
                for (PalletPreAllocatePartHistories palletPreAllocatePartRealtimesTemp : histories) {
                    if (palletPreAllocatePartRealtimes.getId() == null) {
                        String stack_station = palletPreAllocatePartRealtimesTemp.getStack_station();
                        for (Station station : station3s) {
                            stationL1 = station.getStationNoL1();
                            if (station.getStationNo().equals(stack_station)) {
                                BeanUtils.copyProperties(palletPreAllocatePartRealtimesTemp, palletPreAllocatePartRealtimes);
                                break;
                            }
                        }
                    }
                }
            }

        }

        // 如果数据为空，记录错误日志，直接返回null。
        if (palletPreAllocatePartRealtimes == null || StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
            Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("part_model", partModel);
            keyFieldsMap.put("DETAIL", "排查问题原因: 1、分拣成功的工件中不存在请求的工件型号 2、分拣成功与请求工件工件型号相同的工件已全部码盘完成");
            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】请求工件非已分拣工件", stationL1, null, keyFieldsMap));
            return null;
        }
        //②　如果入参“虚拟托盘编号”不为空，表示桁架码盘按需分拣策略时调用，
        // 根据入参“虚拟托盘编号”和“工件序号”从“虚拟托盘基础信息表”、“虚拟托盘工件表”、“托盘预分配工件实时表”中获取当前工件当前任务对应的“托盘预分配工件实时表记录”。如果数据为空，记录错误日志，直接返回null。


//        if (virtualPalletNo == null) {
//
//            if (StringUtils.isNotEmpty(graph_code_content)) {
//                palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("graph_code_content", graph_code_content);
//
//            }
//            if (StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
//                if (StringUtils.isNotEmpty(plain_code_content)) {
//                    palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByField("plain_code_content", plain_code_content);
//
//                }
//            }
//            if (StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
//                String jpql = "from PalletPreAllocatePartRealtimes where part_model=:part_model and status = 1 and allocated = 1 order by stack_order_num asc";
//                Map<String, Object> param = new HashMap<String, Object>();
//                param.put("part_model", partModel);
//                List<PalletPreAllocatePartRealtimes> allocatePartRealtimesServiceAll = palletPreAllocatePartRealtimesService.findAll(jpql, param);
//                for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimesTemp : allocatePartRealtimesServiceAll) {
//                    String stack_station = palletPreAllocatePartRealtimesTemp.getStack_station();
//                    for (Station station : station3s) {
//                        if (station.getStationNo().equals(stack_station)) {
//                            BeanUtils.copyProperties(palletPreAllocatePartRealtimesTemp, palletPreAllocatePartRealtimes);
//                        }
//                    }
//                }
//                // 如果数据为空，记录错误日志，直接返回null。
//                if (StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
//                    //TODO 记录日志
//                    return null;
//                }
//            }
//
//
//        }

        //②　如果入参“虚拟托盘编号”不为空，表示桁架码盘按需分拣策略时调用，
        // 根据入参“虚拟托盘编号”和“工件序号”
        // 从“虚拟托盘基础信息表”、“虚拟托盘工件表”、“托盘预分配工件实时表”
        // 中获取当前工件当前任务对应的“托盘预分配工件实时表记录”。
        // 如果数据为空，记录错误日志，直接返回null。
        if (virtualPalletNo != null) {
            VirtualPalletParts virtualPalletParts = virtualPalletNo;
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimesTemp = palletPreAllocatePartRealtimesService.findByID(virtualPalletParts.getId());
            BeanUtils.copyProperties(palletPreAllocatePartRealtimesTemp, palletPreAllocatePartRealtimes);
            // 如果数据为空，记录错误日志，直接返回null。
            if (StringUtils.isEmpty(palletPreAllocatePartRealtimes.getId())) {
                //TODO 记录日志
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按需码盘是取得事先规划好的实际托盘位置--未获取到预分配信息", stationL1, null, null));
                return null;
            }
        }
        //(2)获取托盘基础信息实体。
        // 根据第（1）步获取的“托盘预分配工件实时表记录”的“托盘ID”（同托盘编号）属性获取托盘基础信息表实体。
        // 如果数据为空，记录错误日志，直接返回null。如果数据不为空，就绪状态不是“1已就绪”，记录错误日志，直接返回null。
        // 如果已码放数量为0，“托盘是否第一次使用”为1，否则，“托盘是否第一次使用”为0。

        String pallet_no = palletPreAllocatePartRealtimes.getPallet_no();
        PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
        if (palletBasic == null || StringUtils.isEmpty(palletBasic.getId())) {
            //TODO 记录日志
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按需码盘是取得事先规划好的实际托盘位置--未获取到就绪托盘信息", stationL1, null, null));
            return null;
        } else {
            int palletBasicStatus = palletBasic.getStatus();
            if (palletBasicStatus != 1) {
                //TODO 记录日志
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按需码盘是取得事先规划好的实际托盘位置--托盘未就绪,其状态为：" + palletBasicStatus, stationL1, null, null));
                return null;
            }

        }

        String pallet_position_id = palletBasic.getPallet_position_id();
        PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
        if (palletPosition.getPallet_state() == 0) {
            //TODO 记录日志
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按需码盘是取得事先规划好的实际托盘位置--托盘已禁用，不能返回托盘", stationL1, null, null));
            PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
            palletPostStackPart.setIs_disabled_pallet(true);
            return palletPostStackPart;
        }


        //(3)获取“托盘已码放工件信息实体”。
        // 根据第（1）步获取的“托盘预分配工件实时表记录”的“ID”属性获取“托盘已码放工件信息实体”。
        PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(palletPreAllocatePartRealtimes.getPallet_pre_stack_part_id());
        //(4)调用“验证托盘工件位置是否可码放”方法，
        //
        // 入参钢板工件实体为空，三级工位编号为第（1）步获取的“托盘预分配工件实时表记录”的“分配码盘机器人”属性。如果方法返回 -1，
        // 表示不可码放，返回null，结束处理。
        String stack_station = palletPreAllocatePartRealtimes.getStack_station();
        Station stationByNo = getStationByNo(stack_station);
        StandardParts standardParts = standardPartsService.findByField("part_model", partModel);
        double positionUsable = 0;
        PartInPallet partInPallet = palletizerStrategy4.verifyPositionUsable(standardParts, palletPostStackPart, palletBasic, null, stationByNo);
        positionUsable = partInPallet.getSuckerPutHeight();
        if (positionUsable == -1) {
            log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】验证托盘工件位置是否可码放为-1不可码放，不能返回托盘", stationL1, null, null));

            return null;
        }
        //(5)将第（4）步返回值和“托盘是否第一次使用”字段存入第（3）步托盘已码放工件信息实体中，将实体返回。
        int isFirstUse = palletBasic.getPalletized_qty() > 0 ? 0 : 1;
        palletPostStackPart.setIs_first_use(isFirstUse);
        palletPreAllocatePartRealtimes.setRequest_id(requestId);

        PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());

        palletPreStackPart.setPut_height(positionUsable);
        palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
        return palletPostStackPart;
    }
}
