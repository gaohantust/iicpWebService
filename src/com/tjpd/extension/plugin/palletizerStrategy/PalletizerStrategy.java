package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy10;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartModelAndPallets;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartModelFlowSizeTypeQty;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 寻找托盘上对应位置 (码盘策略主类)
 */
@Service
public class PalletizerStrategy {
    private final static Logger log = LoggerFactory.getLogger(PalletizerStrategy.class);

    private LogService logService = new LogService();
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private SortingStrategy10 sortingStrategy10;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletizerStrategy1 palletizerStrategy1;
    @Autowired
    private PalletizerStrategy2 palletizerStrategy2;
    @Autowired
    private PalletizerStrategy3 palletizerStrategy3;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private PalletizerStrategy5 palletizerStrategy5;
    @Autowired
    private PalletizerStrategy6 palletizerStrategy6;
    @Autowired
    private PalletizerStrategy7 palletizerStrategy7;
    @Autowired
    private PalletizerStrategy8 palletizerStrategy8;
    @Autowired
    private PalletizerStrategy9 palletizerStrategy9;
    @Autowired
    private PalletizerStrategy10 palletizerStrategy10;
    @Autowired
    private PalletizerStrategy11 palletizerStrategy11;
    @Autowired
    private PalletizerStrategy12 palletizerStrategy12;
    @Autowired
    private PalletizerStrategy13 palletizerStrategy13;
    @Autowired
    private PalletizerStrategy14 palletizerStrategy14;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    /**
     * @param standardPart                     标准工件实体
     * @param palletBasic                      托盘基础信息
     * @param stationNo3                       三级工位编号（托盘所在工位）
     * @param casingPart                       钢板工件实体
     * @param predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘工件表ID
     * @param isVerifyCanStack                 是否验证可码放
     * @return
     */
    public JSONObject returnPalletPosition(StandardParts standardPart, PalletBasic palletBasic, String stationNo3, CasingPart casingPart, String predistributionOrVirtualBasicsId, boolean isVerifyCanStack) {
        //（1）获取托盘码放策略。
        // 从入参托盘基础信息中获取托盘位置ID，
        // 根据托盘位置ID从“托盘位置配置表”中获取码放策略。根据不同码放策略调用不同子策略中对应方法。
        String pallet_position_id = palletBasic.getPallet_position_id();
        PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
        int palletStrategy = palletPosition.getPallet_strategy();
        //TODO  根据不同码放策略调用不同子策略中对应方法

        return null;
    }

    /**
     * 即时/随动码放到实际托盘执行的码盘策略
     *
     * @param requestId                            请求id
     * @param standardParts                        标准工件实体（从链板线或传送带抓取工件码盘必填）
     * @param partModelBeanList                    停靠位下需分拣工件型号列表
     * @param station3s                            托盘所属三级工位列表
     * @param casingPart                           钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）
     * @param predistributionOrVirtualPalletPartId 预分配工件实时表或虚拟托盘工件表id
     * @param isVerifyCanStack                     是否验证可码放
     * @param stationNoL1
     * @return
     */
    public PalletPostStackPart executeForActualPallet(String requestId,
                                                      StandardParts standardParts,
                                                      List<PartModelFlowSizeTypeQty> partModelBeanList,
                                                      List<Station> station3s,
                                                      CasingPart casingPart,
                                                      String predistributionOrVirtualPalletPartId,
                                                      boolean isVerifyCanStack, String stationNoL1, String request_log_id) throws Exception {
        //（1）定义变量“托盘已码放工件信息表实体”PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        //（2）判断码放普通托盘还是混码托盘
        //①　创建“是否码放普通托盘”变量。
        boolean isCommonPallet = true;
        //②　设置“是否打码失败”变量。
        boolean isCodingFailed = false;
        //根据入参托盘所属三级工位列表中任一个三级工位实体中获取一级工位编号、是否自动分拣工位、是否自动码盘工位、是否虚拟钢板。
        Station station3 = station3s.get(0);
        String stationNo1 = station3.getStationNoL1();//一级工位编号
        boolean isSortingType = station3.getIsSortingType();//是否自动分拣工位
        boolean isStackType = station3.getIsStackType();//是否自动码盘工位
        boolean isVirtualSteel = station3.getIsVirtualSteel();//是否虚拟钢板
        int stationTypeL1 = station3.getStationTypeL1();//一级工位类型

        // 如果是否自动码盘为true且是否虚拟钢板为是，
        // 根据入参虚拟托盘工件ID从“虚拟托盘工件表”中获取打码状态（其中2异常报警、3跳过都算打码失败）。
        if (isStackType && isVirtualSteel) {
            VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findByID(predistributionOrVirtualPalletPartId);
            int codeStatus = virtualPalletParts.getCoding_status();
            if (1 != codeStatus) {
                isCodingFailed = true;
            }
        }
        // 如果是否自动码盘为true且是否虚拟钢板为否（表示机器人码盘工位）暂不实现 或者 如果是否自动分拣工位为true，
        if ((isStackType && !isVirtualSteel) || isSortingType) {
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualPalletPartId);
            String task_no = palletPreAllocatePartRealtimes.getTask_no();
            int sort_number = palletPreAllocatePartRealtimes.getSort_number();

            TaskParts byTaskIdAndSortNum = receiveTaskPartsService.findByTaskIdAndSortNum(task_no, sort_number);
            if (byTaskIdAndSortNum != null) {
                int codeStatus = byTaskIdAndSortNum.getCoding_result();
                if (1 != codeStatus) {
                    isCodingFailed = true;
                } else {
                    isCodingFailed = false;
                }
            }
        }
        //③　获取“打码失败分拣码盘要求”。
        //获取入参标准工件实体中工件尺寸类型编号。
        int partSizeTypeNo = standardParts.getSize_type_no();
        //根据一级工位编号和工件尺寸类型编号从“工件尺寸类型与端拾器关系表”中获取“打码失败分拣码盘要求”。
        PartSizeSucker partSizeSucker = partSizeSuckerService.getBySizeTypeNoAndStationNo(partSizeTypeNo, stationNo1);
        int codingFailedDemand = partSizeSucker.getCoding_failed_demand();
        //如果“是否打码失败”为true，并且“打码失败分拣码盘要求”为“1：分拣不码盘”，
        // 将变量palletPostStackPartBasic 中is_sort赋值为0（跳过），直接返回变量palletPostStackPartBasic
        if (isCodingFailed && 1 == codingFailedDemand) {
            palletPostStackPart = new PalletPostStackPart();
            palletPostStackPart.setIs_sort(0);
            return palletPostStackPart;
        } else if (isCodingFailed && 3 == codingFailedDemand) {
            //如果“是否打码失败”为true，并且“打码失败分拣码盘要求”为“3：分拣码放混码盘”，
            // 设置“是否码放普通托盘”变量false。
            isCommonPallet = false;
        } else {
            //否则（即：“是否打码失败”为true，并且“打码失败分拣码盘要求”为“2：分拣码放正常盘”；或者“是否打码失败”为false），
            // 设置“是否码放普通托盘”变量true。
            isCommonPallet = true;
        }

//（2）取得工件型号未满垛&已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表。

        //①　定义并实例化变量“工件型号未满垛所在托盘有序列表”：
        // TreeSet<PartModelAndPallets> partModelAndStackedNotfullPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> partModelAndStackedNotfullPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;

        //②　定义并实例化变量“工件型号已满垛所在托盘有序列表”：
        // TreeSet<PartModelAndPallets> partModelAndStackedfullPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> partModelAndStackedfullPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;

        //③　定义并实例化变量“工件型号已码放相同工件流向托盘有序列表”：
        // TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;

        //④　定义并实例化变量“工件型号不存在的非空托盘有序列表”：
        // TreeSet<PartModelAndPallets> partModelNonexistentStackedPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> partModelNonexistentStackedPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;

        //⑤　定义并实例化变量“空托盘有序列表”：
        // TreeSet<PartModelAndPallets> emptyPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> emptyPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;
        //⑥　定义并实例化变量“混码托盘有序列表”：
        // 如果“是否码放普通托盘”为false，定义TreeSet<PartModelAndPallets> mixedPallets = new TreeSet<PartModelAndPallets>();
        // 否则定义TreeSet<PartModelAndPallets> mixedPallets =null。
        // TreeSet<PartModelAndPallets> mixedPallets = isCommonPallet ? null : new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> mixedPallets = new TreeSet<PartModelAndPallets>();

        Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
        //⑥　根据
        // “停靠位下需分拣工件型号列表”、
        // “托盘所属三级工位列表”、
        // “托盘基础信息（此处传入null）”、
        // “工件型号未满垛所在托盘有序列表”（既是入参也是返回值）、
        // “工件型号已满垛所在托盘有序列表”（既是入参也是返回值）、
        // “工件型号已码放相同工件流向托盘有序列表”（既是入参也是返回值）、
        // “工件型号不存在的非空托盘有序列表”（既是入参也是返回值）、
        // “空托盘有序列表”（既是入参也是返回值）
        // 调用“获取工件型号未满垛&工件型号已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表”方法。
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取工件型号未满垛&工件型号已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表开始", stationNoL1, null, null));
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        try {
            // 打码失败且打码失败码放混码盘，只找混码盘
            if (!isCommonPallet) {
                sortingStrategy10.getPartModelAndOrderedPalletList(
                        partModelBeanList, station3s, null,
                        null,
                        null,
                        null,
                        null,
                        null, mixedPallets);
                linkedHashMap.put("工件型号未满垛所在托盘有序列表", null == partModelAndStackedNotfullPallets || partModelAndStackedNotfullPallets.isEmpty() ? "" : partModelAndStackedNotfullPallets.first().getPalletNos());
                linkedHashMap.put("工件型号已满垛所在托盘有序列表", null == partModelAndStackedfullPallets || partModelAndStackedfullPallets.isEmpty() ? "" : partModelAndStackedfullPallets.first().getPalletNos());
                linkedHashMap.put("工件型号已码放相同工件流向托盘有序列表", null == partModelAndSamePartFlowStackedPallets || partModelAndSamePartFlowStackedPallets.isEmpty() ? "" : partModelAndSamePartFlowStackedPallets.first().getPalletNos());
                linkedHashMap.put("工件型号不存在的非空托盘有序列表", null == partModelNonexistentStackedPallets || partModelNonexistentStackedPallets.isEmpty() ? "" : partModelNonexistentStackedPallets.first().getPalletNos());
                linkedHashMap.put("空托盘有序列表", null == emptyPallets || emptyPallets.isEmpty() ? "" : emptyPallets.first().getPalletNos());
                linkedHashMap.put("混码托盘有序列表", null == mixedPallets || mixedPallets.isEmpty() ? "" : mixedPallets.first().getPalletNos());
                if (null == mixedPallets || mixedPallets.isEmpty() ) {
                    findResultMap.put("special_treatment", FindPalletPositionResultEnum.NOT_EXIST_MIX_PALLET);
                    palletPostStackPart.setFindResultMap(findResultMap);
                    return palletPostStackPart;
                }
            } else {
                //如果是打码成功且打码失败码放混码盘，智能找正常盘
                if (3 == codingFailedDemand) {
                    //先找普通盘
                    sortingStrategy10.getPartModelAndOrderedPalletList(
                            partModelBeanList, station3s, null,
                            partModelAndStackedNotfullPallets,
                            partModelAndStackedfullPallets,
                            partModelAndSamePartFlowStackedPallets,
                            partModelNonexistentStackedPallets,
                            emptyPallets, null);
                } else {//如果不是打码失败码放混码盘，才可以找混码盘
                    //先找普通盘
                    sortingStrategy10.getPartModelAndOrderedPalletList(
                            partModelBeanList, station3s, null,
                            partModelAndStackedNotfullPallets,
                            partModelAndStackedfullPallets,
                            partModelAndSamePartFlowStackedPallets,
                            partModelNonexistentStackedPallets,
                            emptyPallets, mixedPallets);
                }
                linkedHashMap.put("工件型号未满垛所在托盘有序列表",  partModelAndStackedNotfullPallets);
                linkedHashMap.put("工件型号已满垛所在托盘有序列表",  partModelAndStackedfullPallets);
                linkedHashMap.put("工件型号已码放相同工件流向托盘有序列表",  partModelAndSamePartFlowStackedPallets);
                linkedHashMap.put("工件型号不存在的非空托盘有序列表", partModelNonexistentStackedPallets);
                linkedHashMap.put("空托盘有序列表", emptyPallets);
                linkedHashMap.put("混码托盘有序列表",  mixedPallets);

            }

        } catch (Exception e) {
            LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
            linkedHashMap.put("error", StringUtils.getExceptionInfo(e));
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取工件型号未满垛&工件型号已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表异常", stationNoL1, JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), logMap));
            throw e;
        }

        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取工件型号未满垛&工件型号已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表结束", stationNoL1, JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        Integer normalStackRobotNums = station3.getNormalStackRobotNums();//常规码盘机器人数量

        //（4）如果三级工位实体中一级工位类型为“1401（机器人运动传送带码盘）”或“1502（桁架运动链板线码盘）”执行以下逻辑：
        if ((stationTypeL1 == Global.stationType_1401 || stationTypeL1 == Global.stationType_1502) && station3.getFindPalletScope() == 1
                && normalStackRobotNums != null && normalStackRobotNums > 1) {
            String palletNo = "";
            //①　获取托盘位置编号。如果“混码托盘有序列表”不为空，从其中获取第一个Bean对象PartModelAndPallets
            // 【Bean：PartModelAndPallets。包含属性：String partModel //工件型号,  List<String>  palletNos //托盘编号列表】，
            // 获取Bean对象的托盘编号列表中的第一个托盘编号。
            if (mixedPallets != null && mixedPallets.size() > 0) {
                PartModelAndPallets partModelAndPallets = mixedPallets.first();
                palletNo = partModelAndPallets.getPalletNos().get(0);
            } else {
                // 否则如果“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“工件型号不存在的非空托盘有序列表”、“非混码空托盘有序列表”任意一个列表不是空，
                // 从其中获取第一个Bean对象PartModelAndPallets，获取Bean对象的托盘编号列表中的第一个托盘编号。
                PartModelAndPallets partModelAndPallets = partModelAndStackedNotfullPallets != null && partModelAndStackedNotfullPallets.size() > 0 ? partModelAndStackedNotfullPallets.first() :
                        partModelAndStackedfullPallets != null && partModelAndStackedfullPallets.size() > 0 ? partModelAndStackedfullPallets.first() :
                                partModelAndSamePartFlowStackedPallets != null && partModelAndSamePartFlowStackedPallets.size() > 0 ? partModelAndSamePartFlowStackedPallets.first() :
                                        partModelNonexistentStackedPallets != null && partModelNonexistentStackedPallets.size() > 0 ? partModelNonexistentStackedPallets.first() :
                                                emptyPallets != null && emptyPallets.size() > 0 ? emptyPallets.first() : null;
                if (partModelAndPallets != null) {
                    palletNo = partModelAndPallets.getPalletNos().get(0);
                }
            }

            if (StringUtils.isNotEmpty(palletNo)) {
                // ②　获取码盘策略。根据上一步获取的托盘编号从“托盘基础信息表”中获取托盘“码盘策略”。
                PalletBasic palletBasic = palletBasicService.findByField("pallet_no", palletNo);
                Integer pallet_strategy = palletBasic.getPallet_strategy();
                //    ③　获取当前工件的工件流向。根据入参“预分配工件实时表或虚拟托盘工件表id”从“托盘预分配工件实时表”中获取工件流向。
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(predistributionOrVirtualPalletPartId);
                String task_no = palletPreAllocatePartRealtimes.getTask_no();
                String casing_model = palletPreAllocatePartRealtimes.getCasing_model();
                int sort_number = palletPreAllocatePartRealtimes.getSort_number();
                String part_flow = palletPreAllocatePartRealtimes.getPart_flow();
                //    ④　获取当前一级工位下所有“三级工位实体列表”。
                // 根据上面获取的一级工位编号调用“调取缓存数据通用方法”中“cloudStations”方法获取所有三级工位实体数据，其中参数工位状态为1，上级工位ID为空，顶级工位编号为一级工位编号，工位等级为3。
                List<Station> stations = palletBasicService.cloudStations(-3, station3.getParentId(), null, 3);
                //    ⑤　获取当前三级工位的工位编号。从入参“托盘所属三级工位列表”中取一个三级工位实体，获取当前三级工位的工位编号。
                String stationNo3 = station3.getStationNo();
                //    ⑥　获取“可选工位拼接字符串”。遍历“三级工位实体列表”，取出从当前三级工位开始到“常规码盘机器人数量”对应的三级工位号，以逗号拼接成字符串。
                String montageStation = "";
                // 如果当前工位是最后一个工位（即“可选工位拼接字符串”为空），直接执行第（5）步。
                int num = 9999;//当前工位所在索引数

                if (!stations.isEmpty()) {
                    montageStation += "(";
                    for (int i = 0; i < stations.size(); i++) {
                        Station station = stations.get(i);
                        String newStationNo3 = station.getStationNo();
                        int status = station.getStatus();
                        if (status != 1) {
                            continue;
                        }
                        if (i >= normalStackRobotNums) {
                            break;
                        }
                        if (stationNo3.equals(newStationNo3)) {
                            num = i;
                        }
                        if (i >= num) {
                            montageStation += "'" + newStationNo3 + "',";
                        }
                    }
                    if (montageStation.equals("(")) {
                        montageStation += "'')";
                    } else {
                        montageStation = montageStation.substring(0, montageStation.length() - 1);
                        if (StringUtils.isNotEmpty(montageStation)) {
                            montageStation += ")";
                        }
                    }
                }

                if (StringUtils.isNotEmpty(montageStation)) {
                    //    ⑦　根据码盘策略获取所有可用的托盘信息及其三级工位号。从“托盘基础信息表”、“工位托盘关系表”、“托盘已码放工件信息表”中获取数据。
                    // 其中如果码盘策略是1、2、3、6、7，那么“托盘已码放工件信息表”中工件型号为入参标准工件实体中工件型号；
                    // 如果码盘策略是4，那么“托盘基础信息表”中工件流向为上面获取的当前工件流向；
                    // 如果码盘策略是9、10，那么“托盘基础信息表”中“是否混码”为是；
                    // 如果码盘策略是11、12，那么“托盘基础信息表”中“是否混码”为是且“工件流向”为上面获取的当前工件流向。
                    // “工位托盘关系表”中“三级工位ID”在“可选工位拼接字符串”之内且“是否子托盘”为0否。
                    List<Map<String, Object>> availableStations = palletBasicService.findAvailableStation(pallet_strategy, standardParts.getPart_model(), part_flow, montageStation);
                    //⑧　如果上一步获取数据不为空且上一步获取的三级工位号不在入参“托盘所属三级工位列表”中，直接返回null。
                    if (availableStations != null && availableStations.size() > 0) {
                        boolean isHave = false;//入参“托盘所属三级工位列表”中是否拥有上一步获取的三级工位号
                        for (Map<String, Object> availableStation : availableStations) {
                            String station_id = StringUtils.getStringValue(availableStation.get("station_id"));
                            for (Station station : station3s) {
                                String stationNo = station.getStationNo();
                                if (stationNo.equals(station_id)) {
                                    isHave = true;
                                    break;
                                }
                            }
                        }
                        if (!isHave) {
                            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
                            keyFieldsMap.put("REQUEST_ID", request_log_id);
                            keyFieldsMap.put("STATION_NO2", station3.getParentId());
                            keyFieldsMap.put("STATION_NO3", station3.getStationNo());
                            keyFieldsMap.put("TASK_NO", task_no);
                            keyFieldsMap.put("CASING_MODEL", casing_model);
                            keyFieldsMap.put("SORT_NUMBER", sort_number);
                            keyFieldsMap.put("PART_MODEL", standardParts.getPart_model());
                            keyFieldsMap.put("SIZE_TYPE_NO", partSizeTypeNo);
                            keyFieldsMap.put("PART_FLOW", part_flow);
                            keyFieldsMap.put("DETAIL", "因当前工件型号或当前工件流向在其他工位已经码放，所以当前工件应放在其他三级工位下");
                            log.info(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】 查找托盘位置说明", stationNoL1, null, keyFieldsMap));
                            findResultMap = new HashMap<>();
                            findResultMap.put("special_treatment",FindPalletPositionResultEnum.PART_SHOULD_STACK_OTHER_STATION3);
                            palletPostStackPart.setFindResultMap(findResultMap);
                            return palletPostStackPart;
                        }
                    }


                }
            }
        }


//        boolean isExistUsablePallet = false;

        //（3）向同工件型号托盘规划已有位置（同型号、未满垛）。
        //如果“工件型号未满垛所在托盘有序列表”不为空，
        // 根据“请求ID”、“托盘所属三级工位列表”、“钢板工件实体”、
        // “预分配工件实时表或虚拟托盘工件表id”、“是否验证可码放”、
        // “码盘规划分类”（此处传入数值1）、“工件型号未满垛所在托盘有序列表”
        // 调用“码盘策略调用类”的“规划需码盘工件的托盘位置”方法。将方法返回值赋给变量“托盘已码放工件信息表实体”。
        if (partModelAndStackedNotfullPallets != null && partModelAndStackedNotfullPallets.size() > 0) {
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向同工件型号托盘规划已有位置（同型号、未满垛）开始", stationNoL1, null, null));
            palletPostStackPart = planPalletPosition(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, 1, partModelAndStackedNotfullPallets, stationNoL1, request_log_id, isCommonPallet, codingFailedDemand, partModelBeanList);
            // Map<String, FindPalletPositionResultEnum> findResultMap1 = palletPostStackPart.getFindResultMap();
            saveDifferentKey(findResultMap, palletPostStackPart.getFindResultMap());
            // if (null != findResultMap1 && findResultMap1.size() > 0) findResultMap.putAll(findResultMap1);

            //如果变量“托盘已码放工件信息表实体”不为空并且ID属性不为空，返回变量“托盘已码放工件信息表实体”，结束处理。
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向同工件型号托盘规划已有位置（同型号、未满垛）结束", stationNoL1, JSON.toJSONString(palletPostStackPart), null));
//            if (palletPostStackPart != null &&  !palletPostStackPart.getIs_sort_eq(2) && !palletPostStackPart.getIs_sort_eq(3) && !palletPostStackPart.getIs_sort_eq(4)) {
            if (palletizerStrategySub.determineNoAvailablePallet(palletPostStackPart)) {
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }
//            } else if (palletPostStackPart == null) {
//                isExistUsablePallet = true;
//            }
        }
        //（4）向同工件型号托盘规划新位置（同型号、已满垛）
        //如果“工件型号已满垛所在托盘有序列表”不为空，根据“请求ID”、“托盘所属三级工位列表”、“钢板工件实体”、“预分配工件实时表或虚拟托盘工件表id”、“是否验证可码放”、“码盘规划分类”（此处传入数值2）、“工件型号已满垛所在托盘有序列表”调用“码盘策略调用类”的“规划需码盘工件的托盘位置”方法。将方法返回值赋给变量“托盘已码放工件信息表实体”。
        if (partModelAndStackedfullPallets != null && partModelAndStackedfullPallets.size() > 0) {
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】）向同工件型号托盘规划新位置（同型号、已满垛）开始", stationNoL1, null, null));
            palletPostStackPart = planPalletPosition(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, 2, partModelAndStackedfullPallets, stationNoL1, request_log_id, isCommonPallet, codingFailedDemand, partModelBeanList);
            // Map<String, FindPalletPositionResultEnum> findResultMap1 = palletPostStackPart.getFindResultMap();
            // if (null != findResultMap1 && findResultMap1.size() > 0) findResultMap.putAll(findResultMap1);
            saveDifferentKey(findResultMap, palletPostStackPart.getFindResultMap());
            //如果变量“托盘已码放工件信息表实体”不为空并且ID属性不为空，返回变量“托盘已码放工件信息表实体”，结束处理。
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】）向同工件型号托盘规划新位置（同型号、已满垛）结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
//            if (palletPostStackPart != null &&  !palletPostStackPart.getIs_sort_eq(2) && !palletPostStackPart.getIs_sort_eq(3) && !palletPostStackPart.getIs_sort_eq(4)) {
            if (palletizerStrategySub.determineNoAvailablePallet(palletPostStackPart)) {
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }
//            } else if (palletPostStackPart == null) {
//                isExistUsablePallet = true;
//            }
        }
        //（5）向同工件流向托盘规划新位置（无同型号工件）
        //如果“工件型号已码放相同工件流向托盘有序列表”不为空，根据“请求ID”、“托盘所属三级工位列表”、“钢板工件实体”、“预分配工件实时表或虚拟托盘工件表id”、“是否验证可码放”、“码盘规划分类”（此处传入数值3）、“工件型号已码放相同工件流向托盘有序列表”调用“码盘策略调用类”的“规划需码盘工件的托盘位置”方法。将方法返回值赋给变量“托盘已码放工件信息表实体”。
        if (partModelAndSamePartFlowStackedPallets != null && partModelAndSamePartFlowStackedPallets.size() > 0) {
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向同工件流向托盘规划新位置（无同型号工件）开始", stationNoL1, null, null));
            palletPostStackPart = planPalletPosition(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, 3, partModelAndSamePartFlowStackedPallets, stationNoL1, request_log_id, isCommonPallet, codingFailedDemand, partModelBeanList);
            // Map<String, FindPalletPositionResultEnum> findResultMap1 = palletPostStackPart.getFindResultMap();
            // if (null != findResultMap1 && findResultMap1.size() > 0) findResultMap.putAll(findResultMap1);
            saveDifferentKey(findResultMap, palletPostStackPart.getFindResultMap());
            //如果变量“托盘已码放工件信息表实体”不为空并且ID属性不为空，返回变量“托盘已码放工件信息表实体”，结束处理。
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向同工件流向托盘规划新位置（无同型号工件）开始", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
//            if (palletPostStackPart != null && !palletPostStackPart.getIs_sort_eq(2) && !palletPostStackPart.getIs_sort_eq(3) && !palletPostStackPart.getIs_sort_eq(4)) {
            if (palletizerStrategySub.determineNoAvailablePallet(palletPostStackPart)) {
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }
//            } else if (palletPostStackPart == null) {
//                isExistUsablePallet = true;
//            }
        }
        //（6）向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）
        //如果“工件型号不存在的非空托盘有序列表”不为空，根据“请求ID”、“托盘所属三级工位列表”、“钢板工件实体”、“预分配工件实时表或虚拟托盘工件表id”、“是否验证可码放”、“码盘规划分类”（此处传入数值4）、“工件型号不存在的非空托盘有序列表”调用“码盘策略调用类”的“规划需码盘工件的托盘位置”方法。将方法返回值赋给变量“托盘已码放工件信息表实体”。
        if (partModelNonexistentStackedPallets != null && partModelNonexistentStackedPallets.size() > 0) {
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）开始", stationNoL1, null, null));
            palletPostStackPart = planPalletPosition(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, 4, partModelNonexistentStackedPallets, stationNoL1, request_log_id, isCommonPallet, codingFailedDemand, partModelBeanList);
            // Map<String, FindPalletPositionResultEnum> findResultMap1 = palletPostStackPart.getFindResultMap();
            // if (null != findResultMap1 && findResultMap1.size() > 0) findResultMap.putAll(findResultMap1);
            saveDifferentKey(findResultMap, palletPostStackPart.getFindResultMap());
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
            //如果变量“托盘已码放工件信息表实体”不为空并且ID属性不为空，返回变量“托盘已码放工件信息表实体”，结束处理。
//            if (palletPostStackPart != null && !palletPostStackPart.getIs_sort_eq(2) && !palletPostStackPart.getIs_sort_eq(3) && !palletPostStackPart.getIs_sort_eq(4)) {
            if (palletizerStrategySub.determineNoAvailablePallet(palletPostStackPart)) {
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }
//            } else if (palletPostStackPart == null) {
//                isExistUsablePallet = true;
//            }
        }
        //（7）向空托盘规划新位置
        //如果“空托盘有序列表”不为空，根据“请求ID”、“托盘所属三级工位列表”、“钢板工件实体”、“预分配工件实时表或虚拟托盘工件表id”、“是否验证可码放”、“码盘规划分类”（此处传入数值5）、“空托盘有序列表”调用“码盘策略调用类”的“规划需码盘工件的托盘位置”方法。将方法返回值赋给变量“托盘已码放工件信息表实体”。
        if (emptyPallets != null && emptyPallets.size() > 0) {
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向空托盘规划新位置开始", stationNoL1, null, null));
            palletPostStackPart = planPalletPosition(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, 5, emptyPallets, stationNoL1, request_log_id, isCommonPallet, codingFailedDemand, partModelBeanList);
            // Map<String, FindPalletPositionResultEnum> findResultMap1 = palletPostStackPart.getFindResultMap();
            // if (null != findResultMap1 && findResultMap1.size() > 0) findResultMap.putAll(findResultMap1);
            saveDifferentKey(findResultMap, palletPostStackPart.getFindResultMap());
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向空托盘规划新位置结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
            //如果变量“托盘已码放工件信息表实体”不为空并且ID属性不为空，返回变量“托盘已码放工件信息表实体”，结束处理。
//            if (palletPostStackPart != null && !palletPostStackPart.getIs_sort_eq(2) && !palletPostStackPart.getIs_sort_eq(3) && !palletPostStackPart.getIs_sort_eq(4)) {
            if (palletizerStrategySub.determineNoAvailablePallet(palletPostStackPart)) {
                palletPostStackPart.setFindResultMap(findResultMap);
                return palletPostStackPart;
            }
        }

        //（9）向混码托盘规划新位置
        //如果“混码托盘有序列表”不为null并且不为空，根据“请求ID”、“托盘所属三级工位列表”、“钢板工件实体”、“预分配工件实时表或虚拟托盘工件表id”、“是否验证可码放”、“码盘规划分类”（此处传入数值6）、“混码托盘有序列表”调用“码盘策略调用类”的“规划需码盘工件的托盘位置”方法。将方法返回值赋给变量“托盘已码放工件信息表实体”。
        //如果变量“托盘已码放工件信息表实体”不为空并且ID属性不为空，返回变量“托盘已码放工件信息表实体”，结束处理。
        if (mixedPallets != null && mixedPallets.size() > 0) {
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向混码托盘规划新位置开始", stationNoL1, null, null));
            PalletPostStackPart palletPostStackPart2 = planPalletPosition(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, 6, mixedPallets, stationNoL1, request_log_id, isCommonPallet, codingFailedDemand, partModelBeanList);
            // Map<String, FindPalletPositionResultEnum> findResultMap1 = palletPostStackPart.getFindResultMap();
            // if (null != findResultMap1 && findResultMap1.size() > 0) findResultMap.putAll(findResultMap1);
            saveDifferentKey(findResultMap, palletPostStackPart2.getFindResultMap());
            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】向混码托盘规划新位置结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
            if (palletPostStackPart2 != null && palletPostStackPart2.getIs_sort_eq(2)) {
                String msg = "向视觉子系统发送【工件托盘信息】工件、端拾器和安全距离的总尺寸大于当前托盘尺寸，不可放置";
                Map<String, Object> map = new HashMap<String, Object>();
                log.error(logService.formatMap(msg, stationNoL1, map));
                msg += "【mixedPallets】";
                log.debug(logService.formatMap(msg, stationNoL1, linkedHashMap));
            }
            //如果其他5个托盘列表为空，表示当前件必须码放混码盘或者当前机器人下只有混码盘是就绪的，那么直接返回返回值就可以，
            // 否则如果返回值为空并且返回值的is_sort是3，表示当前混码托盘是不同工件流向的，这个情况是有其他的正常托盘只不过是没有找到可用位置，所以这个时候需要更换一个正常的托盘，所以这里要返回null
            //剩下的情况就直接返回返回值就行
            if (null == partModelAndStackedNotfullPallets && null == partModelAndStackedfullPallets && null == partModelAndSamePartFlowStackedPallets
                    && null == partModelNonexistentStackedPallets && null == emptyPallets) {
                palletPostStackPart2.setFindResultMap(findResultMap);
                return palletPostStackPart2;
            } else {
                if (palletPostStackPart2 != null && palletPostStackPart2.getIs_sort_eq(3)) {
                    //如果存在正常托盘，并且混码托盘为工件流向不同，由下面if (isExistUsablePallet)判断是否拉走正常盘
                } else {
                    palletPostStackPart2.setFindResultMap(findResultMap);
                    return palletPostStackPart2;
                }
            }

        }

        //如果打码失败且打码失败码放混码盘，并且没有就绪的混码盘，那么无需调用拉走托盘策略
        if (!isCommonPallet && (mixedPallets == null || mixedPallets.size() == 0)) {
            if (palletPostStackPart == null) {
                palletPostStackPart = new PalletPostStackPart();
                palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
            } else {
                palletPostStackPart.setIs_call_pullaway_pallet_strategy(1);
            }
        }
        palletPostStackPart.setFindResultMap(findResultMap);

        //如果所有托盘列表都没有就绪托盘，
        if ((partModelAndStackedNotfullPallets == null || partModelAndStackedNotfullPallets.size() == 0) &&
                (partModelAndStackedfullPallets == null || partModelAndStackedfullPallets.size() == 0) &&
                (partModelAndSamePartFlowStackedPallets == null || partModelAndSamePartFlowStackedPallets.size() == 0) &&
                (partModelNonexistentStackedPallets == null || partModelNonexistentStackedPallets.size() == 0) &&
                (emptyPallets == null || emptyPallets.size() == 0) &&
                (mixedPallets == null || mixedPallets.size() == 0)) {
            findResultMap.put("special_treatment", FindPalletPositionResultEnum.NOT_EXIST_PALLET);
        }

        return palletPostStackPart;
    }

    public int getPlanCategoryFlagAndPalletSet(Boolean isCommonPallet, Integer codingFailedDemand, String
            stationNoL1,
                                               List<PartModelFlowSizeTypeQty> partModelBeanList,
                                               List<Station> station3s, int planCategoryFlag, PalletBasic palletBasic) {

        PalletPostStackPart palletPostStackPart = null;
        //（2）取得工件型号未满垛&已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表。
        //①　定义并实例化变量“工件型号未满垛所在托盘有序列表”：
        // TreeSet<PartModelAndPallets> partModelAndStackedNotfullPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> partModelAndStackedNotfullPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;

        //②　定义并实例化变量“工件型号已满垛所在托盘有序列表”：
        // TreeSet<PartModelAndPallets> partModelAndStackedfullPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> partModelAndStackedfullPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;

        //③　定义并实例化变量“工件型号已码放相同工件流向托盘有序列表”：
        // TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;

        //④　定义并实例化变量“工件型号不存在的非空托盘有序列表”：
        // TreeSet<PartModelAndPallets> partModelNonexistentStackedPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> partModelNonexistentStackedPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;

        //⑤　定义并实例化变量“空托盘有序列表”：
        // TreeSet<PartModelAndPallets> emptyPallets = new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> emptyPallets = isCommonPallet ? new TreeSet<PartModelAndPallets>() : null;
        //⑥　定义并实例化变量“混码托盘有序列表”：
        // 如果“是否码放普通托盘”为false，定义TreeSet<PartModelAndPallets> mixedPallets = new TreeSet<PartModelAndPallets>();
        // 否则定义TreeSet<PartModelAndPallets> mixedPallets =null。
        // TreeSet<PartModelAndPallets> mixedPallets = isCommonPallet ? null : new TreeSet<PartModelAndPallets>();
        TreeSet<PartModelAndPallets> mixedPallets = new TreeSet<PartModelAndPallets>();

        //⑥　根据
        // “停靠位下需分拣工件型号列表”、
        // “托盘所属三级工位列表”、
        // “托盘基础信息（此处传入null）”、
        // “工件型号未满垛所在托盘有序列表”（既是入参也是返回值）、
        // “工件型号已满垛所在托盘有序列表”（既是入参也是返回值）、
        // “工件型号已码放相同工件流向托盘有序列表”（既是入参也是返回值）、
        // “工件型号不存在的非空托盘有序列表”（既是入参也是返回值）、
        // “空托盘有序列表”（既是入参也是返回值）
        // 调用“获取工件型号未满垛&工件型号已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表”方法。
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取工件型号未满垛&工件型号已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表开始", stationNoL1, null, null));
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        try {
            if (!isCommonPallet) {
                sortingStrategy10.getPartModelAndOrderedPalletList(
                        partModelBeanList, station3s, null,
                        null,
                        null,
                        null,
                        null,
                        null, mixedPallets);
            } else {
                if (3 == codingFailedDemand) {
                    sortingStrategy10.getPartModelAndOrderedPalletList(
                            partModelBeanList, station3s, null,
                            partModelAndStackedNotfullPallets,
                            partModelAndStackedfullPallets,
                            partModelAndSamePartFlowStackedPallets,
                            partModelNonexistentStackedPallets,
                            emptyPallets, null);
                } else {
                    //先找普通盘
                    sortingStrategy10.getPartModelAndOrderedPalletList(
                            partModelBeanList, station3s, null,
                            partModelAndStackedNotfullPallets,
                            partModelAndStackedfullPallets,
                            partModelAndSamePartFlowStackedPallets,
                            partModelNonexistentStackedPallets,
                            emptyPallets, mixedPallets);
                }

                linkedHashMap.put("工件型号未满垛所在托盘有序列表", null == partModelAndStackedNotfullPallets || partModelAndStackedNotfullPallets.isEmpty() ? "" : partModelAndStackedNotfullPallets.first().getPalletNos());
                linkedHashMap.put("工件型号已满垛所在托盘有序列表", null == partModelAndStackedfullPallets || partModelAndStackedfullPallets.isEmpty() ? "" : partModelAndStackedfullPallets.first().getPalletNos());
                linkedHashMap.put("工件型号已码放相同工件流向托盘有序列表", null == partModelAndSamePartFlowStackedPallets || partModelAndSamePartFlowStackedPallets.isEmpty() ? "" : partModelAndSamePartFlowStackedPallets.first().getPalletNos());
                linkedHashMap.put("工件型号不存在的非空托盘有序列表", null == partModelNonexistentStackedPallets || partModelNonexistentStackedPallets.isEmpty() ? "" : partModelNonexistentStackedPallets.first().getPalletNos());
                linkedHashMap.put("空托盘有序列表", null == emptyPallets || emptyPallets.isEmpty() ? "" : emptyPallets.first().getPalletNos());
                linkedHashMap.put("混码托盘有序列表", null == mixedPallets || mixedPallets.isEmpty() ? "" : mixedPallets.first().getPalletNos());
                // //先找普通盘
                // sortingStrategy10.getPartModelAndOrderedPalletList(
                //         partModelBeanList, station3s, null,
                //         partModelAndStackedNotfullPallets,
                //         partModelAndStackedfullPallets,
                //         partModelAndSamePartFlowStackedPallets,
                //         partModelNonexistentStackedPallets,
                //         emptyPallets, null);

                //如果所有非混码盘都为空并且当前打码失败码放正常盘的时候才寻找混码盘
                // if (partModelAndStackedNotfullPallets.isEmpty() &&
                //         partModelAndStackedfullPallets.isEmpty() &&
                //         partModelAndSamePartFlowStackedPallets.isEmpty() &&
                //         partModelNonexistentStackedPallets.isEmpty() &&
                //         emptyPallets.isEmpty() && codingFailedDemand == 2) {
                //     //如果一个托盘列表都没找到，就寻找混码盘
                //     mixedPallets = new TreeSet<PartModelAndPallets>();
                //     sortingStrategy10.getPartModelAndOrderedPalletList(
                //             partModelBeanList, station3s, null,
                //             partModelAndStackedNotfullPallets,
                //             partModelAndStackedfullPallets,
                //             partModelAndSamePartFlowStackedPallets,
                //             partModelNonexistentStackedPallets,
                //             null, mixedPallets);
                //     linkedHashMap.put("混码托盘有序列表", mixedPallets);
                // }

            }

            //优先查找传入的'码盘规划分类'的列表中是否包含此托盘
            if(1 == planCategoryFlag && palletNoIsExsit(partModelAndStackedNotfullPallets,palletBasic)){
                return 1;
            }else if(2 == planCategoryFlag && palletNoIsExsit(partModelAndStackedfullPallets,palletBasic)){
                return 2;
            }else if(3 == planCategoryFlag  && palletNoIsExsit(partModelAndSamePartFlowStackedPallets,palletBasic)){
                return 3;
            }else if(4 == planCategoryFlag && palletNoIsExsit(partModelNonexistentStackedPallets,palletBasic)){
                return 4;
            }else if(5 == planCategoryFlag && palletNoIsExsit(emptyPallets,palletBasic)){
                return 5;
            }else if(6 == planCategoryFlag && palletNoIsExsit(mixedPallets,palletBasic)){
                return 6;
            }

            if (partModelAndStackedNotfullPallets != null && partModelAndStackedNotfullPallets.size() > 0 &&palletNoIsExsit(partModelAndStackedNotfullPallets,palletBasic)) {
                return 1;
            } else if (partModelAndStackedfullPallets != null && partModelAndStackedfullPallets.size() > 0 &&palletNoIsExsit(partModelAndStackedfullPallets,palletBasic)) {
                return 2;
            } else if (partModelAndSamePartFlowStackedPallets != null && partModelAndSamePartFlowStackedPallets.size() > 0 && palletNoIsExsit(partModelAndSamePartFlowStackedPallets,palletBasic)) {
                return 3;
            } else if (partModelNonexistentStackedPallets != null && partModelNonexistentStackedPallets.size() > 0 &&palletNoIsExsit(partModelNonexistentStackedPallets,palletBasic)) {
                return 4;
            } else if (emptyPallets != null && emptyPallets.size() > 0 &&palletNoIsExsit(emptyPallets,palletBasic)) {
                return 5;
            } else if (mixedPallets != null && mixedPallets.size() > 0 && palletNoIsExsit(mixedPallets,palletBasic)) {
                return 6;
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
            linkedHashMap.put("error", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取工件型号未满垛&工件型号已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表异常", stationNoL1, JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), logMap));
        }
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取工件型号未满垛&工件型号已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表结束", stationNoL1, JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        return -1;
    }

    /**
     * 判断托盘列表里是否存在入参托盘
     * @param list
     * @param palletBasic
     * @return
     */
    private boolean palletNoIsExsit(TreeSet<PartModelAndPallets> list, PalletBasic palletBasic) {
        if(list != null && list.size() > 0){
            Iterator<PartModelAndPallets> iterator = list.iterator();
            while (iterator.hasNext()){
                PartModelAndPallets partModelAndPallets = iterator.next();
                List<String> palletNos = partModelAndPallets.getPalletNos();
                for (String palletNo : palletNos) {
                    if (palletBasic.getId().equals(palletNo)){
                        return true;
                    }
                }

            }
        }
        return false;
    }

    /**
     * 规划需码盘工件的托盘位置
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
     *                                             6：向混码托盘规划新位置
     * @param partModelAndPalletsSet               当前托盘有序列表
     * @return 托盘已码放工件信息表实体
     */
    public PalletPostStackPart planPalletPosition(String requestId,
                                                  StandardParts standardParts,
                                                  List<Station> station3s,
                                                  CasingPart casingPart,
                                                  String predistributionOrVirtualPalletPartId,
                                                  boolean isVerifyCanStack,
                                                  int planCategoryFlag,
                                                  TreeSet<PartModelAndPallets> partModelAndPalletsSet,
                                                  String stationNoL1, String request_log_id, Boolean isCommonPallet,
                                                  Integer codingFailedDemand, List<PartModelFlowSizeTypeQty> partModelBeanList) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();

        //（1）定义变量“托盘已码放工件信息表实体
        // ”PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
        //（2）如果入参“当前托盘有序列表”TreeSet<PartModelAndPallets>不为null且size大于0
        // （只有一个Bean对象），从列表中取得Bean对象PartModelAndPallets。
        if (partModelAndPalletsSet != null && !partModelAndPalletsSet.isEmpty()) {
            //（3）遍历Bean对象PartModelAndPallets的托盘编号列表List<String> palletNos，对于每一个托盘编号：
            List<String> palletNos =new ArrayList<>();
            for (PartModelAndPallets partModelAndPallets : partModelAndPalletsSet) {
                palletNos.addAll(partModelAndPallets.getPalletNos());
            }
//            boolean isExistUsablePallet = false;
            boolean isReplacedMixPallet = false;//是否更换过混码托盘

            for (String pallet_no : palletNos) {
                int pallet_strategy = 0;
                //①　根据当前托盘编号取得相应的“托盘基础信息”。
                PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
                //②　从“托盘基础信息”中取得该托盘的“码盘策略”。
                if (palletBasic.getPallet_strategy() == null) { // 为空时一般认为是子托盘 可关联父托盘获取
                    String sql = "SELECT " +
                            " b.pallet_strategy " +
                            " FROM " +
                            " station_pallet_relations a " +
                            " LEFT JOIN pallet_basic b ON a.parent_pallet_position_id = b.pallet_position_id  " +
                            " WHERE " +
                            " a.pallet_position_id = '" + palletBasic.getPallet_position_id() + "'  " +
                            " AND a.is_sub_pallet = 1  " +
                            " LIMIT 1 ";
                    List<Map<String, Object>> mapList = palletBasicService.findListBySql(sql, null);
                    if (!mapList.isEmpty()) {
                        pallet_strategy = StringUtils.getIntegerValue(mapList.get(0).get("pallet_strategy"));
                    }
                } else {
                    pallet_strategy = palletBasic.getPallet_strategy();
                }

                String pallet_type_id = palletBasic.getPallet_type_id();
                Map<String, Object> map = new HashMap<>();
                map.put("pallet", palletBasic.getPallet_position_id());
                map.put("pallet_type_id", pallet_type_id);
                try {
                    iicpLock.palletLock(palletBasic.getPallet_position_id());

                    //判断是否请求同一工件位置
                    palletPostStackPart = palletizerStrategySub.estimateExistingPosition(requestId, stationNoL1);
                    if (palletPostStackPart != null) {
                        return palletPostStackPart;
                    }

                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取'码盘规划分类'之前的值为:" + planCategoryFlag, stationNoL1, null, null));
                    planCategoryFlag = getPlanCategoryFlagAndPalletSet(isCommonPallet, codingFailedDemand, stationNoL1, partModelBeanList, station3s, planCategoryFlag,palletBasic);
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取'码盘规划分类'之后的值为:" + planCategoryFlag, stationNoL1, null, null));
                    if (planCategoryFlag == -1) {
                        log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取'码盘规划分类'失败", stationNoL1, null, null));
                        findResultMap.put("special_treatment", FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
                        palletPostStackPart = new PalletPostStackPart();
                        palletPostStackPart.setFindResultMap(findResultMap);
                        return palletPostStackPart;
                    }


                    switch (pallet_strategy) {
                        case 1:
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按型号码垛策略开始", stationNoL1, null, null));

                            //③　如果该托盘的“码盘策略”为“1按型号码垛”，
                            // 则调用“按型号码垛实现类”的“执行码盘策略”方法execute（方法入参“是否验证可码放”传true），
                            // 将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            palletPostStackPart = palletizerStrategy1.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按型号码垛策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 2:
                            //④　如果该托盘的“码盘策略”为“2单型号平铺码盘”，
                            // 调用“单型号平铺码盘实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），
                            // 将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号平铺码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy2.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号平铺码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 3:
                            //⑤　如果该托盘的“码盘策略”为“3单型号堆垛码盘”，调用“单型号堆垛码盘实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号堆垛码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy3.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号堆垛码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 4:
                            //⑥　如果该托盘的“码盘策略”为“4按工件流向码盘”，调用“按工件流向码盘实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按工件流向码盘策略开始", stationNoL1, null, null));

                            palletPostStackPart = palletizerStrategy4.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按工件流向码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 5:
                            //⑦　如果该托盘的“码盘策略”为“5虚拟托盘码盘”，调用“虚拟托盘码盘实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】虚拟托盘码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy5.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】虚拟托盘码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 6:
                            //如果该托盘的“码盘策略”为“6单型号平铺平衡码盘”，调用“单型号平铺平衡码盘实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号平铺平衡码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy6.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号平铺平衡码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 7:
                            //如果该托盘的“码盘策略”为“7单型号单摞居中码盘”，调用“单型号单摞居中码盘实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号单摞居中码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy7.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号单摞居中码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 8:
                            //如果该托盘的“码盘策略”为“8单型号单摞左上角码盘”，调用“单型号单摞左上角码盘实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号单摞左上角码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy8.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】单型号单摞左上角码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 9:
                            //⑧　如果该托盘的“码盘策略”为“9混码可超出单区域”，调用“混码实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】混码可超出单区域码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy9.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】混码可超出单区域码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 10:
                            //⑧　如果该托盘的“码盘策略”为“10混码不可超出单区域”，调用“混码实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】混码不可超出单区域码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy10.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】混码不可超出单区域码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            break;
                        case 11:
                            //⑧　如果该托盘的“码盘策略”为“11按工件流向混码可超出单区域实现类”，调用“混码实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按工件流向混码可超出单区域码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy11.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按工件流向混码可超出单区域码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            if (null != palletPostStackPart && palletPostStackPart.getIs_pulling()) {
                                isReplacedMixPallet = true;
                            }
                            break;
                        case 12:
                            //⑧　如果该托盘的“码盘策略”为“12按工件流向混码不可超出单区域”，调用“混码实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按工件流向混码不可超出单区域码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy12.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按工件流向混码不可超出单区域码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            if (null != palletPostStackPart && palletPostStackPart.getIs_pulling()) {
                                isReplacedMixPallet = true;
                            }
                            break;
                        case 13:
                            //⑧　如果该托盘的“码盘策略”为“13平铺混码”，调用“混码实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】平铺混码码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy13.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】平铺混码码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            if (null != palletPostStackPart && palletPostStackPart.getIs_pulling()) {
                                isReplacedMixPallet = true;
                            }
                            break;
                        case 14:
                            //⑧　如果该托盘的“码盘策略”为“14按工件流向平铺混码”，调用“混码实现类”的“执行码盘策略”方法execute（“是否验证可码放”传true），将方法返回值赋给变量“托盘已码放工件信息表实体”。
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按工件流向平铺混码码盘策略开始", stationNoL1, null, null));
                            palletPostStackPart = palletizerStrategy14.execute(requestId, standardParts, station3s, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, planCategoryFlag, palletBasic, request_log_id);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】按工件流向平铺混码码盘策略结束", stationNoL1, JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), null));
                            if (null != palletPostStackPart && palletPostStackPart.getIs_pulling()) {
                                isReplacedMixPallet = true;
                            }
                            break;
                        default:
                            //⑨　如果该托盘的“码盘策略”为其他（不在上述码盘策略范围内），
                            // 记录警告日志“该托盘的码盘策略无效”，继续处理下一个托盘编号。
                            //TODO 记录警告日志
                            linkedHashMap.put("策略", pallet_strategy);
                            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】该托盘的码盘策略无效", stationNoL1, JSON.toJSONString(linkedHashMap), null));
                            break;
                    }

                } finally {
                    iicpLock.unPalletLock(palletBasic.getPallet_position_id());
                }
                if (null != palletPostStackPart && null != palletPostStackPart.getFindResultMap()) {
                    saveDifferentKey(findResultMap, palletPostStackPart.getFindResultMap());
                    // findResultMap.putAll(palletPostStackPart.getFindResultMap());
                }
                if (palletPostStackPart != null && StringUtils.isNotEmpty(palletPostStackPart.getId())) {
                    //返回变量“托盘已码放工件信息表实体”。
                    palletPostStackPart.setFindResultMap(findResultMap);
                    return palletPostStackPart;
                }
//                }else if(palletPostStackPart == null){
//                    isExistUsablePallet = true;
//                }
            }
//            if(isExistUsablePallet){
//                return null;
//            }
//            //返回变量“托盘已码放工件信息表实体”。
//            if (palletPostStackPart != null && palletPostStackPart.getIs_sort_eq(2)) {
//                String msg = "向视觉子系统发送【工件托盘信息】工件、端拾器和安全距离的总尺寸大于当前托盘尺寸，不可放置";
//                log.error(logService.formatMap(msg, stationNoL1, linkedHashMap));
//            }
//           如果更换过混码托盘，将是否更换过混码托盘更新为true
            if (isReplacedMixPallet) {
                palletPostStackPart.setIsReplacedMixPallet(true);
                palletPostStackPart.setIs_pulling(true);
            }
            if (null != findResultMap && findResultMap.size() > 0) {
                palletPostStackPart.setFindResultMap(findResultMap);
            }
            return palletPostStackPart;
        }
        palletPostStackPart.setFindResultMap(findResultMap);
        return palletPostStackPart;
//        return null;
    }


    /**
     * 如果key不相同存入
     *
     * @param findResultMap
     * @param map
     */
    public void saveDifferentKey(Map<String, FindPalletPositionResultEnum> findResultMap, Map<String, FindPalletPositionResultEnum> map) {
        if (map != null && map.size() > 0) {
            Iterator<Map.Entry<String, FindPalletPositionResultEnum>> iterator = map.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, FindPalletPositionResultEnum> entry = iterator.next();
                if (!findResultMap.containsKey(entry.getKey())) {
                    findResultMap.put(entry.getKey(), entry.getValue());
                }else{
                    int oldWeight = findResultMap.get(entry.getKey()).getWeight();
                    int newWeight = entry.getValue().getWeight();
                    if(newWeight > oldWeight){
                        findResultMap.put(entry.getKey(), entry.getValue());
                    }
                }
            }
        }

    }

}
