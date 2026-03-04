package com.tjpd.extension.plugin.sortingStrategy;

import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy4;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartModelAndPallets;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartModelFlowSizeTypeQty;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 按需分拣10（钢板/虚拟钢板就位）实现类
 * 钢板就位时，
 * 根据分拣策略“10按需分拣”和相应码盘工位可用托盘情况规划当前分拣停靠位需分拣工件的托盘位置（
 * 先规划托盘中已码件位置，再规划托盘中新位置。虚拟钢板就位时不需要规划当前分拣停靠位需分拣工件的托盘位置），
 * 然后返回“三级分拣工位需分拣工件列表
 */
@Service
public class SortingStrategy10 extends AbstractSortingStrategy  {
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private CasingService casingService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    private final static Logger log = LoggerFactory.getLogger(PalletizerStrategy.class);

    private LogService logService = new LogService();

    @Override
    public List<PartsOfStation3> execute(String requestId, Station station2, String casingModel, String taskNo,String request_log_id) throws Exception {
        return super.execute(requestId, station2, casingModel, taskNo,request_log_id);
    }

    public void execute(String requestId, String palletNo,String request_log_id) {
    }

    public void execute(String requestId,List<Station> enabledStackStation3,String request_log_id) {
    }

    /**
     * 4.4.1.规划需分拣工件的托盘位置
     * @param requestId 请求id（必填）
     * @param station2 分拣停靠位实体（必填）
     * @param partsOfSortingStation3List 三级分拣工位需分拣工件列表（必填）
     * @param palletBasic 托盘基础信息（托盘就位或回退时不能为空）
     * @param enabledStation3 已托盘所属三级工位列表
     * @return
     */
//    public List<PalletPostStackPart> planPalletPositionOfSortingParts(
//            String requestId,
//            Station station2,
//            List<PartsOfStation3> partsOfSortingStation3List,
//            PalletBasic palletBasic, List<Station>  enabledStation3,String request_log_id){
//        //TODO:待实现
//        //(1)定义变量“托盘已码放工件信息实体列表”List<PalletPostStackPart> PalletPostStackParts。
//        List<PalletPostStackPart> palletPostStackParts = new ArrayList<>();
//        //(2)定义变量“标准工件集合”：HashMap<String partModel, StandardParts  standardPart> standardPartsMap  = new...。
//        HashMap<String , StandardParts > standardPartsMap  = new HashMap<>();
//        //(3)在try代码块中执行以下步骤（除了最后一步）。
//        try {
//            //(4)如果入参“分拣停靠位实体”为空，记录错误日志，返回“规划成功工件总数量”为0，结束规划。
//            if (station2 == null){
//                //TODO 记录日志
//                return palletPostStackParts;
//            }
//            //(5)如果入参“分拣停靠位下三级分拣工位需分拣工件列表”为空，返回“规划成功工件总数量”为0，结束规划。
//            if (partsOfSortingStation3List == null||partsOfSortingStation3List.isEmpty()){
//                //TODO 记录日志
//                return palletPostStackParts;
//            }
//            //(6)取得“分拣停靠位下三级分拣工位列表”List<Station> sortingStation3s。
//            // 根据入参
//            //      “分拣停靠位实体”的“分拣停靠位工位编号”属性和
//            //    入参
//            //    “分拣停靠位下三级分拣工位需分拣工件列表”
//            //    调用“获取分拣停靠位下三级分拣工位列表”方法。
//            List<Station> sortingStation3s = super.getSortingStation3sOfSortingStation2(station2.getStationNo(),partsOfSortingStation3List);
//            //(7)取得分拣停靠位对应“已启用的三级码盘工位列表”List<Station> enabledStackStation3s。
//            // 如果未提供入参“已启用的三级码盘工位列表”，
//            // 根据“分拣停靠位下三级分拣工位列表”调用“获取分拣停靠位对应已启用三级码盘工位列表”方法。
//            if (enabledStation3 == null||enabledStation3.isEmpty()) {
//                enabledStation3 = getEnabledStackStation3OfSortingStation2(sortingStation3s);
//            }
//            //(8)取得“分拣停靠位下需分拣工件型号列表”List<PartModelFlowSizeTypeQty> partModels，
//            // 列表按工件型号的工件数量倒序排序。
//            // 根据“分拣停靠位下三级分拣工位需分拣工件列表”调用“获取分拣停靠位下需分拣工件型号列表”方法。
//            List<PartModelFlowSizeTypeQty> partModels  = getPartModelsOfSortingStation2(partsOfSortingStation3List);
//            //(9)取得工件型号未满垛&已满垛&相同工件流向&空托盘有序列表。
//            //①　定义并实例化变量“工件型号未满垛所在托盘有序列表”：
//            TreeSet<PartModelAndPallets> partModelAndStackedNotfullPallets = new TreeSet<PartModelAndPallets>();
//            //②　定义并实例化变量“工件型号已满垛所在托盘有序列表”：
//            TreeSet<PartModelAndPallets> partModelAndStackedfullPallets = new TreeSet<PartModelAndPallets>();
//            //③　定义并实例化变量“工件型号已码放相同工件流向托盘有序列表”：
//            TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets = new TreeSet<PartModelAndPallets>();
//            //④　定义并实例化变量“工件型号不存在非空托盘有序列表”：
//            TreeSet<PartModelAndPallets> partModelNonexistentStackedPallets = new TreeSet<PartModelAndPallets>();
//            //④　定义并实例化变量“空托盘有序列表”：
//            TreeSet<PartModelAndPallets> emptyPallets = new TreeSet<PartModelAndPallets>();
//            //(10)根据
//            // “分拣停靠位下需分拣工件型号列表”、
//            // “已启用的三级码盘工位列表”、
//            // “托盘基础信息（此处传入null）”、
//            // “工件型号未满垛所在托盘有序列表”（既是入参也是返回值）、
//            // “工件型号已满垛所在托盘有序列表”（既是入参也是返回值）、
//            // “工件型号已码放相同工件流向托盘有序列表”（既是入参也是返回值）、
//            // “工件型号不存在非空托盘有序列表”：
//            // “空托盘有序列表”（既是入参也是返回值）
//            // 调用“获取工件型号未满垛&已满垛&相同工件流向&空托盘有序列表”方法。
//            getPartModelAndOrderedPalletList(
//                    partModels,
//                    enabledStation3,
//                    null,
//                    partModelAndStackedNotfullPallets,
//                    partModelAndStackedfullPallets,
//                    partModelAndSamePartFlowStackedPallets,
//                    partModelNonexistentStackedPallets,
//                    emptyPallets,null);
//            //(11)取得“分拣停靠位下单抓三级分拣工位列表”
//            // List<Station> sortingStation3sOfSingleGrab。
//            // 如果“分拣停靠位实体”的“一级工位类型”属性为“1101机器人分拣到运动传送带 或 1102机器人分拣到托盘”，
//            // 则“分拣停靠位下三级分拣工位列表”即为“分拣停靠位下单抓三级分拣工位列表”。
//            // 否则根据“分拣停靠位下三级分拣工位列表”调用“获取分拣停靠位下单抓三级分拣工位列表”方法。
//            List<Station> sortingStation3sOfSingleGrab = new ArrayList<>();
//            int stationTypeL1 = station2.getStationTypeL1();
//            if (stationTypeL1 == 1101 || stationTypeL1 ==1102){
//                BeanUtils.copyProperties(enabledStation3,sortingStation3sOfSingleGrab);
//            }else {
//                sortingStation3sOfSingleGrab = super.getStation3sOfSingleGrab(sortingStation3s);
//            }
//            //(12)取得“分拣停靠位下双抓三级分拣工位列表”
//            // List<Station> sortingStation3sOfDoubleGrab。
//            // 如果“分拣停靠位实体”的“一级工位类型”属性为“1101机器人分拣到运动传送带 或 1102机器人分拣到托盘”，
//            // 则“分拣停靠位下双抓三级分拣工位列表”为空。
//            // 否则根据“分拣停靠位下三级分拣工位列表”调用“获取分拣停靠位下双抓三级分拣工位列表”方法。
//            List<Station> sortingStation3sOfDoubleGrab = new ArrayList<>();
//            if (stationTypeL1 == 1101 || stationTypeL1 ==1102){
//            }else {
//                sortingStation3sOfDoubleGrab = super.getStation3sOfDoubleGrab(sortingStation3s);
//            }
//            //(13)优先规划双抓三级分拣工位需分拣工件的托盘位置。如果“分拣停靠位下双抓三级分拣工位列表”不为空：
//            if (!sortingStation3sOfDoubleGrab.isEmpty()){
//                while (true){
//                    int i = 0;
//                    //①　规划工件型号未满垛的需分拣工件到相应托盘
//                    //A.根据
//                    // “单抓或双抓标识（此处传入数值2）”、
//                    // “按需分拣规划分类（此处传入数值1）”、
//                    // “分拣停靠位下三级分拣工位需分拣工件列表”、
//                    // “分拣停靠位下双抓三级分拣工位列表”、
//                    // “工件型号未满垛所在托盘有序列表”、
//                    // “工件型号已满垛所在托盘有序列表”、
//                    // “工件型号已码放相同工件流向托盘有序列表”、
//                    // “空托盘有序列表”、
//                    // “标准工件集合”，
//                    // 调用“具体规划需分拣工件的托盘位置”方法。
//                    List<PalletPostStackPart> palletPostStackParts1 = specificPlanPalletPositionOfSortingParts(requestId,2, 1, partsOfSortingStation3List, sortingStation3sOfDoubleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
//
//                    //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
//                    palletPostStackParts.addAll(palletPostStackParts1);
//                    //②　规划工件型号已满垛的需分拣工件到相应托盘。
//                    //A.根据
//                    // “单抓或双抓标识（此处传入数值2）”、
//                    // “按需分拣规划分类（此处传入数值2）”、
//                    // “分拣停靠位下三级分拣工位需分拣工件列表”、
//                    // “分拣停靠位下双抓三级分拣工位列表”、
//                    // “工件型号未满垛所在托盘有序列表”、
//                    // “工件型号已满垛所在托盘有序列表”、
//                    // “工件型号已码放相同工件流向托盘有序列表”、
//                    // “空托盘有序列表”、
//                    // “标准工件集合”，
//                    // 调用“具体规划需分拣工件的托盘位置”方法。
//                    List<PalletPostStackPart> palletPostStackParts2 = specificPlanPalletPositionOfSortingParts(requestId,2, 2, partsOfSortingStation3List, sortingStation3sOfDoubleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
//                    //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
//                    palletPostStackParts.addAll(palletPostStackParts2);
//                    //③　规划工件型号已码放相同工件流向的需分拣工件到相应托盘。
//                    //A.根据
//                    // “单抓或双抓标识（此处传入数值2）”、
//                    // “按需分拣规划分类（此处传入数值3）”、
//                    // “分拣停靠位下三级分拣工位需分拣工件列表”、
//                    // “分拣停靠位下双抓三级分拣工位列表”、
//                    // “工件型号未满垛所在托盘有序列表”、
//                    // “工件型号已满垛所在托盘有序列表”、
//                    // “工件型号已码放相同工件流向托盘有序列表”、
//                    // “空托盘有序列表”、
//                    // “标准工件集合”，
//                    // 调用“具体规划需分拣工件的托盘位置”方法。
//                    List<PalletPostStackPart> palletPostStackParts3 = specificPlanPalletPositionOfSortingParts(requestId,2, 3, partsOfSortingStation3List, sortingStation3sOfDoubleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
//                    //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
//                    palletPostStackParts.addAll(palletPostStackParts3);
//                    //④　规划剩余型号数量多的需分拣工件到空托盘
//                    //A.根据“单抓或双抓标识（此处传入数值2）”、
//                    // “按需分拣规划分类（此处传入数值4）”、
//                    // “分拣停靠位下三级分拣工位需分拣工件列表”、
//                    // “分拣停靠位下双抓三级分拣工位列表”、
//                    // “工件型号未满垛所在托盘有序列表”、
//                    // “标准工件集合”、
//                    // “工件型号已满垛所在托盘有序列表”、
//                    // “工件型号已码放相同工件流向托盘有序列表”、
//                    // “空托盘有序列表”、
//                    // “标准工件集合”，
//                    // 调用“具体规划需分拣工件的托盘位置”方法。
//                    List<PalletPostStackPart> palletPostStackParts4 = specificPlanPalletPositionOfSortingParts(requestId,2, 4, partsOfSortingStation3List, sortingStation3sOfDoubleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
//                    //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
//                    i = palletPostStackParts1.size()+ palletPostStackParts2.size()+palletPostStackParts3.size()+ palletPostStackParts4.size();
//                    if (i == 0){
//                        break;
//                    }
//                    palletPostStackParts.addAll(palletPostStackParts4);
//                }
//            }
//            while (true){
//                int i = 0;
//                //(14)规划单抓三级分拣工位需分拣工件的托盘位置。如果“分拣停靠位下单抓三级分拣工位列表”不为空：
//                //①　规划工件型号未满垛的需分拣工件到相应托盘
//                //A.根据“单抓或双抓标识（此处传入数值1）”、“按需分拣规划分类（此处传入数值1）”、“分拣停靠位下三级分拣工位需分拣工件列表”、“分拣停靠位下单抓三级分拣工位列表”、“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“空托盘有序列表”、“标准工件集合”，调用“具体规划需分拣工件的托盘位置”方法。
//                List<PalletPostStackPart> palletPostStackParts1=specificPlanPalletPositionOfSortingParts(requestId,1, 1, partsOfSortingStation3List, sortingStation3sOfSingleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
//                //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
//                palletPostStackParts.addAll(palletPostStackParts1);
//                //②　规划工件型号已满垛的需分拣工件到相应托盘。
//                //A.根据“单抓或双抓标识（此处传入数值1）”、“按需分拣规划分类（此处传入数值2）”、“分拣停靠位下三级分拣工位需分拣工件列表”、“分拣停靠位下单抓三级分拣工位列表”、“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“空托盘有序列表”、“标准工件集合”，调用“具体规划需分拣工件的托盘位置”方法。
//                List<PalletPostStackPart> palletPostStackParts2=specificPlanPalletPositionOfSortingParts(requestId,1, 2, partsOfSortingStation3List, sortingStation3sOfSingleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
//                //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
//                palletPostStackParts.addAll(palletPostStackParts2);
//                //③　规划工件型号已码放相同工件流向的需分拣工件到相应托盘。
//                //A.根据“单抓或双抓标识（此处传入数值1）”、“按需分拣规划分类（此处传入数值3）”、“分拣停靠位下三级分拣工位需分拣工件列表”、“分拣停靠位下单抓三级分拣工位列表”、“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“空托盘有序列表”、“标准工件集合”，调用“具体规划需分拣工件的托盘位置”方法。
//                List<PalletPostStackPart> palletPostStackParts3=specificPlanPalletPositionOfSortingParts(requestId,1, 3, partsOfSortingStation3List, sortingStation3sOfSingleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
//                //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
//                palletPostStackParts.addAll(palletPostStackParts3);
//                //④　规划剩余型号数量多的需分拣工件到空托盘
//                //A.根据“单抓或双抓标识（此处传入数值1）”、“按需分拣规划分类（此处传入数值4）”、“分拣停靠位下三级分拣工位需分拣工件列表”、“分拣停靠位下单抓三级分拣工位列表”、“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“空托盘有序列表”、“标准工件集合”，调用“具体规划需分拣工件的托盘位置”方法。
//                List<PalletPostStackPart> palletPostStackParts4=specificPlanPalletPositionOfSortingParts(requestId,1, 4, partsOfSortingStation3List, sortingStation3sOfSingleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
//                //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
//                i = palletPostStackParts1.size()+ palletPostStackParts2.size()+palletPostStackParts3.size()+ palletPostStackParts4.size();
//                if (i == 0){
//                    break;
//                }
//                palletPostStackParts.addAll(palletPostStackParts4);
//            }
//            //(16)返回变量“托盘已码放工件信息实体列表”。
//            return palletPostStackParts;
//        }catch (Exception e){
//            e.printStackTrace();
//        }finally {
//            standardPartsMap.clear();
//        }
//        //在finally代码块中将“标准工件集合”清空。
//        return palletPostStackParts;
//    }

    /**
     * 获取工件型号未满垛&已满垛&相同工件流向&空托盘有序列表
     * @param partModels 分拣停靠位下需分拣工件型号列表
     * @param enabledStackStation3 已启用的三级码盘工位列表
     * @param palletBasic 托盘基础信息
     * @param partModelAndStackedNotfullPallets 工件型号未满垛所在托盘有序列表
     * @param partModelAndStackedfullPallets 工件型号已满垛所在托盘有序列表
     * @param partModelAndSamePartFlowStackedPallets 工件型号已码放相同工件流向托盘有序列表
     * @param partModelNonexistentStackedPallets 工件型号不存在非空托盘有序列表
     * @param emptyPallets 空托盘有序列表
     * @param mixedPallets 混码托盘有序列表
     */
    public void getPartModelAndOrderedPalletList(
            List<PartModelFlowSizeTypeQty> partModels,
            List<Station> enabledStackStation3,
            PalletBasic palletBasic,
            TreeSet<PartModelAndPallets> partModelAndStackedNotfullPallets,
            TreeSet<PartModelAndPallets> partModelAndStackedfullPallets,
            TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets,
            TreeSet<PartModelAndPallets> partModelNonexistentStackedPallets,
            TreeSet<PartModelAndPallets> emptyPallets,
            TreeSet<PartModelAndPallets> mixedPallets) {
        int isMixed = mixedPallets == null ? 0 : 1;
        //(1)定义并实例化变量“空托盘编号列表”
        List<String> emptyPalletNos = new ArrayList<String>();
        //(2)定义并实例化变量“混码托盘编号列表”List<String> mixedPalletNos = new ArrayList<String>();
        List<String> mixedPalletNos = new ArrayList<String>();
        //(2)如果提供了入参
        // “托盘基础信息实体”并且该托盘为空托盘【“托盘基础信息实体”的“（就绪）状态”为1已就绪、“是否已预码放”为0否】：
        //将“托盘基础信息实体”的“托盘编号”属性值添加到变量“空托盘编号列表”emptyPalletNos 中。
        // 将“工件型号”（null）和变量“空托盘编号列表”emptyPalletNos
        // 组装成PartModelAndPallets对象，添加到入参“空托盘有序列表”中。结束处理，返回。
        if (palletBasic!=null){
            int palletBasicStatus = palletBasic.getStatus();
            int is_pre_palletized = palletBasic.getIs_pre_palletized();
            if (palletBasicStatus==1&&is_pre_palletized==0){
                isMixed = palletBasic.getIs_mixed();
                if(0 == isMixed && emptyPallets != null){
                    PartModelAndPallets partModelAndPallets = new PartModelAndPallets();

                    String pallet_no = palletBasic.getPallet_no();
                    ArrayList<String> arrayList = new ArrayList<>();
                    arrayList.add(pallet_no);
                    partModelAndPallets.setPalletNos(arrayList);
                    emptyPallets.add(partModelAndPallets);
                    return;
                }else if(1 == isMixed && mixedPallets != null){
                    //如果“托盘基础信息实体”的“是否混码”为“1是”，
                    // 则将“托盘基础信息实体”的“托盘编号”属性值添加到变量“混码托盘编号列表”mixedPalletNos 中。
                    // 将“工件型号”（null）和变量“混码托盘编号列表”mixedPalletNos 组装成PartModelAndPallets对象，
                    // 添加到入参“混码托盘有序列表”中。结束处理，返回。
                    PartModelAndPallets partModelAndPallets = new PartModelAndPallets();

                    String pallet_no = palletBasic.getPallet_no();
                    ArrayList<String> arrayList = new ArrayList<>();
                    arrayList.add(pallet_no);
                    partModelAndPallets.setPalletNos(arrayList);
                    mixedPallets.add(partModelAndPallets);
                    return;
                }
            }
        }
        //(3)组织查询SQL语句。
        //①　如果提供了入参“托盘基础信息实体”：
        //通过“托盘基础信息表ID”字段，“托盘基础信息表”左外连接“托盘已码放工件信息表”。
        //查询项包括（去重distinct）：
        // “托盘基础信息表”的“托盘编号”、“工件流向”、“可放置工件尺寸类型”、“是否已预码放”和“托盘已码放工件信息表”的“放置工件型号”、“是否预码满”、“预码放工件数量”字段。
        //查询条件为：“托盘基础信息表”的“id”为入参“托盘基础信息实体”的id属性值、“状态”为已就绪、“是否已满”为否，“托盘已码放工件信息表”的“放置工件型号”在入参“停靠位需分拣工件型号列表”范围内。
        //排序规则为：按“托盘已码放工件信息表”的“放置工件型号”正序、“是否预码满”正序、“预码放工件数量”倒序。

        //②　如果未提供入参“托盘基础信息实体”：
        //“工位托盘关系表”内连接“托盘基础信息表”（通过“托盘位置ID”），然后左连接“托盘已码放工件信息表”（通过“托盘基础信息表ID”） 。
        //查询项包括（去重distinct）：“托盘基础信息表”的“托盘编号”、“工件流向”、“可放置工件尺寸类型”、“是否已预码放”和“托盘已码放工件信息表”的“放置工件型号”、“是否预码满”、“预码放工件数量”字段。
        //查询条件为：工位托盘关系表的“三级工位ID”在入参“已启用的三级码盘工位列表”的工位编号范围内、“状态”为已启用，“托盘基础信息表”的“状态”为已就绪、“是否已满”为否，“托盘已码放工件信息表”的“放置工件型号”在入参“停靠位需分拣工件型号列表”范围内。
        //排序规则为：按“托盘已码放工件信息表”的“放置工件型号”正序、“是否预码满”正序、“预码放工件数量”倒序。
        List<Map<String,Object>> data =  palletBasicService.getPartModelAndFourOrderedPalletListInfo(palletBasic,enabledStackStation3,isMixed);
        ArrayList<String> partModelList = new ArrayList<>();
        partModels.forEach(item -> {
            String partModel = item.getPartModel();
            partModelList.add(partModel);
        });
        String part_models = String.join(",", partModelList);

        //(4)执行查询SQL语句，取得查询结果列表。如果查询结果列表不为空，定义如下变量：
        //①　定义变量“上一个未满垛工件型号”
//        String lastNotFullPartModel = "";
        //②　定义变量“当前未满垛所在托盘编号列表”
//        List<String> curNotFullPalletNos = new ArrayList<String> ();
        //③　定义变量“工件型号未满垛托盘集合”：HashSet<String//工件型号+ 托盘编号> partModelNotFullPalletNosSet = null;
        HashSet<String> partModelNotFullPalletNosSet = new HashSet<String>();
        //定义变量“工件型号满垛托盘集合”
        HashSet<String> partModelFullPalletNosSet = new HashSet<String>();
        //④　定义变量“上一个已满垛工件型号”
//        String lastFullPartModel = "";
//        //⑤　定义变量“当前已满垛所在托盘编号列表”
//        List<String> curFullPalletNos = new ArrayList<>();
        //⑥　定义并实例化变量“托盘已码放工件型号列表”
        // Map<String palletNo//托盘编号, PalletBasic palletBasic//托盘基础信息实体>
        // palletStackedPartModels= new HashMap<String, PalletBasic>();
        Map<String,PalletBasic> palletStackedPartModels= new LinkedHashMap<>();
        //【托盘基础信息实体PalletBasic中需增加“工件型号集合”属性HashSet<String> partModels，该属性不映射到数据库】
        //⑦　定义变量“托盘基础信息实体列表”
        List<PalletBasic> palletBasics = null;
        //(5)遍历查询结果列表，对于每一条记录：
        for (Map<String,Object> map:data) {
            //①　向入参“工件型号未满垛所在托盘有序列表”添加数据。
            // 如果当前记录的“是否已预码放”为1是、“放置工件型号”不为空且在停靠位下分拣工件工件列表中、“是否预码满”为0否：
            String is_pre_palletized = StringUtils.getStringValue(map.get("is_pre_palletized"));
            String part_model = StringUtils.getStringValue(map.get("part_model"));
            String is_pre_full = StringUtils.getStringValue(map.get("is_pre_full"));
            String pallet_no = StringUtils.getStringValue(map.get("pallet_no"));
            String partFlow = StringUtils.getStringValue(map.get("part_flow"));
            String part_types = StringUtils.getStringValue(map.get("part_types"));
            Integer is_mixed = StringUtils.getIntegerValue(map.get("is_mixed"));
            String pallet_part_model = part_model + "," + pallet_no;

            //托盘上是否放着跟请求工件型号相同的工件
            boolean is_exist_part_model = false;
            for (String partModel : partModelList) {
                if (partModel.equals(part_model)){
                    is_exist_part_model = true;
                    break;
                }
            }

            if (partModelAndStackedNotfullPallets != null &&  0 == is_mixed && "1".equals(is_pre_palletized) &&
                    StringUtils.isNotEmpty(part_model)&&is_exist_part_model&&"0".equals(is_pre_full)){
                /**
                 * 这里设计感觉不合理
                 */
//                //A.如果当前记录的“放置工件型号”与“上一个未满垛工件型号”不同：
//                if (!pallet_part_model.equals(lastNotFullPartModel)){
//                    //a.实例化“当前未满垛所在托盘编号列表”：curNotFullPalletNos = new ArrayList<String> () ;
//                    //b.实例化“工件型号未满垛托盘集合”：
//                    // partModelNotFullPalletNosSet = new HashSet<String//工件型号+“,”+托盘编号>();
//                    //c.将当前记录的“放置工件型号”属性和“当前未满垛所在托盘编号列表”curNotFullPalletNos
//                    // 组装成Bean对象PartModelAndPallets添加到入参
//                    // “工件型号未满垛所在托盘有序列表”TreeSet<PartModelAndPallets>中。
//                    PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
//                    partModelAndPallets.setPartModel(part_model);
//                    partModelAndPallets.setPalletNos(curNotFullPalletNos);
//                    partModelAndStackedNotfullPallets.add(partModelAndPallets);
//                    //B.如果“当前未满垛所在托盘编号列表”
//                    // List<String> curNotFullPalletNos中不包含当前记录的“托盘编号”，则添加到该列表中。
//                    if (!curNotFullPalletNos.contains(pallet_no)){
//                        curNotFullPalletNos.add(pallet_no);
//                    }
//                    //C.将当前记录的“放置工件型号”+“,”+“托盘编号”拼接后添加到变量“工件型号未满垛托盘集合”HashSet<String>。
////                        String pallet_part_model = part_model + "," + pallet_no;
//                    partModelNotFullPalletNosSet.add(pallet_part_model);
//                    //D.更新“上一个未满垛工件型号”为当前记录的“放置工件型号”。
//                    lastNotFullPartModel = pallet_part_model;
//                }
                /**
                 * 以下是修改过后的逻辑 判断未满垛托盘的有序列表是否为是空的 空的 向未满垛托盘有序列表里添加该型号的未满垛托盘有序列表
                 *
                 * 非空 就遍历 有没有工件相同的数据并且当前托盘编号不在列表里的话 托盘编号添加进去
                 */
                if (partModelAndStackedNotfullPallets.isEmpty()) {
                    PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
                    partModelAndPallets.setPartModel(part_model);
                    ArrayList<String> arrayList = new ArrayList<>();
                    arrayList.add(pallet_no);
                    partModelAndPallets.setPalletNos(arrayList);
                    partModelAndStackedNotfullPallets.add(partModelAndPallets);
                    partModelNotFullPalletNosSet.add(pallet_part_model);
                }else{
                    AtomicBoolean flag = new AtomicBoolean(false);
//                    partModelAndStackedNotfullPallets.forEach(partModelAndPallets -> {
//                        if (partModelAndPallets.getPartModel().equals(part_model)){
//                            if (!partModelAndPallets.getPalletNos().contains(pallet_no)){
//                                partModelAndPallets.getPalletNos().add(pallet_no);
//                                partModelNotFullPalletNosSet.add(pallet_part_model);
//                            }
//                            flag.set(true);
//                        }
//                    });
                    Iterator<PartModelAndPallets> iterator = partModelAndStackedNotfullPallets.iterator();
                    PartModelAndPallets partModelAndPalletsNew = new PartModelAndPallets();
                    while (iterator.hasNext()){
                        PartModelAndPallets next = iterator.next();
                        if (next.getPartModel().equals(part_model)){
                            if (!next.getPalletNos().contains(pallet_no)){
                                next.getPalletNos().add(pallet_no);
                                partModelNotFullPalletNosSet.add(pallet_part_model);
                                flag.set(true);
                                partModelAndPalletsNew = next;
                                iterator.remove();
                                break;
                            }
                        }
                    }
                    if (flag.get()){
                        partModelAndStackedNotfullPallets.add(partModelAndPalletsNew);
                    }
                    if (!flag.get()){
                        PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
                        partModelAndPallets.setPartModel(part_model);
                        ArrayList<String> arrayList = new ArrayList<>();
                        arrayList.add(pallet_no);
                        partModelAndPallets.setPalletNos(arrayList);
                        boolean add = partModelAndStackedNotfullPallets.add(partModelAndPallets);
                        partModelNotFullPalletNosSet.add(pallet_part_model);
                    }
                }
            }
            //②　向入参“工件型号已满垛所在托盘有序列表”中添加数据。
            // 如果当前记录的“是否已预码放”为1是、“放置工件型号”不为空且在停靠位下需分拣工件列表中、
            // “是否预码满”为1是，
            // 并且当前记录的“放置工件型号”+“,”+“托盘编号”拼接后的值在“工件型号未满垛托盘集合”中不存在：
            if (partModelAndStackedfullPallets != null && 0 == is_mixed && "1".equals(is_pre_palletized)&&
                    "1".equals(is_pre_full)&&!partModelNotFullPalletNosSet.contains(pallet_part_model)&&
                    StringUtils.isNotEmpty(part_model)&&part_models.contains(part_model)){
                /**
                 * 以下逻辑不合理
                 */
//                //A.如果当前记录的“放置工件型号”与“上一个已满垛工件型号”不同：
//                if (!pallet_part_model.equals(lastFullPartModel)){
//                    //a.实例化“当前已满垛所在托盘编号列表”：curFullPalletNos = new ArrayList<String> () ;
//                    //b.将当前记录的“放置工件型号”属性和“当前已满垛所在托盘编号列表”curFullPalletNos
//                    // 组装成Bean对象PartModelAndPallets添加到入参“工件型号已满垛所在托盘有序列表”TreeSet<PartModelAndPallets>中。
//                    PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
//                    partModelAndPallets.setPartModel(part_model);
//                    partModelAndPallets.setPalletNos(curFullPalletNos);
//                    partModelAndStackedfullPallets.add(partModelAndPallets);
//                    //B.如果“当前已满垛所在托盘编号列表”List<String> curFullPalletNos中不包含当前记录的“托盘编号”，则添加到该列表中。
//                    if (!curFullPalletNos.contains(pallet_no)){
//                        curFullPalletNos.add(pallet_no);
//                    }
//                    //C.更新“上一个已满垛工件型号”为当前记录的“放置工件型号”。
//                    lastFullPartModel = pallet_part_model;
//                }
                /**
                 * 修改后的逻辑
                 */
                if (partModelAndStackedfullPallets.isEmpty()) {
                    PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
                    partModelAndPallets.setPartModel(part_model);
                    ArrayList<String> arrayList = new ArrayList<>();
                    arrayList.add(pallet_no);
                    partModelAndPallets.setPalletNos(arrayList);
                    partModelAndStackedfullPallets.add(partModelAndPallets);
                    partModelFullPalletNosSet.add(pallet_part_model);
                }else{
                    AtomicBoolean flag = new AtomicBoolean(false);
//                    partModelAndStackedfullPallets.forEach(partModelAndPallets -> {
//                        if (partModelAndPallets.getPartModel().equals(part_model)){
//                            if (!partModelAndPallets.getPalletNos().contains(pallet_no)){
//                                partModelAndPallets.getPalletNos().add(pallet_no);
//                                partModelFullPalletNosSet.add(pallet_part_model);
//                            }
//                            flag.set(true);
//                        }
//                    });
                    Iterator<PartModelAndPallets> iterator = partModelAndStackedfullPallets.iterator();
                    PartModelAndPallets partModelAndPalletsNew = new PartModelAndPallets();
                    while (iterator.hasNext()){
                        PartModelAndPallets next = iterator.next();
                        if (next.getPartModel().equals(part_model)){
                            if (!next.getPalletNos().contains(pallet_no)){
                                next.getPalletNos().add(pallet_no);
                                partModelFullPalletNosSet.add(pallet_part_model);
                                partModelAndPalletsNew = next;
                                iterator.remove();
                                flag.set(true);
                                break;
                            }
                        }
                    }
                    if (flag.get()){
                        partModelAndStackedfullPallets.add(partModelAndPalletsNew);
                    }
                    if (!flag.get()){
                        PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
                        partModelAndPallets.setPartModel(part_model);
                        ArrayList<String> arrayList = new ArrayList<>();
                        arrayList.add(pallet_no);
                        partModelAndPallets.setPalletNos(arrayList);
                        partModelAndStackedfullPallets.add(partModelAndPallets);
                        partModelFullPalletNosSet.add(pallet_part_model);
                    }
                }

            }
            //向变量“混码托盘编号列表”List<String> mixedPalletNos添加数据。
            // 如果“是否预码满”为0否、“是否混码”为“1是”，并且托盘可放置工件尺寸类型包含需分拣工件型号的尺寸类型
            // ，将当前“托盘编号”添加到变量“混码托盘编号列表”mixedPalletNos中。
            // List<PartModelFlowSizeTypeQty> partModels,
            boolean isContainPartSizeType = true;
            List<String> palletPartTypeList = Arrays.asList(part_types.split(","));
            for(PartModelFlowSizeTypeQty pmf : partModels){
                if(!palletPartTypeList.contains(pmf.getSizeTypeNo()+"")){
                    isContainPartSizeType = false;
                    break;
                }
            }

            // if("0".equals(is_pre_full) && 1 == isMixed && isContainPartSizeType){
            if( 1 == is_mixed && isContainPartSizeType){
                if (!mixedPalletNos.contains(pallet_no)){
                    mixedPalletNos.add(pallet_no);
                }
            }

            //③　更新“托盘已码放工件型号列表”数据
            // Map<String palletNo, PalletBasic palletBasic > palletStackedPartModels，
            // 为取得“工件型号已码放相同工件流向托盘有序列表”做准备。
            // 如果当前记录的“是否已预码放”为1是：
            if ("1".equals(is_pre_palletized) && 0 == is_mixed){
                //A.定义变量“临时托盘基础信息”PalletBasic tempPalletBasic = null;
                PalletBasic tempPalletBasic = new PalletBasic();;
                //B.定义变量“临时工件型号集合”HashSet<String> tempPartModels = null;
                HashSet<String> tempPartModels = new HashSet<String>();;
                //C.如果变量“托盘已码放工件型号列表”
                // Map<String palletNo, PalletBasic palletBasic > palletStackedPartModels的
                // key中不包含当前记录的“托盘编号”：
                if (!palletStackedPartModels.containsKey(pallet_no)) {
                    //a.实例化变量“临时托盘基础信息”tempPalletBasic = new PalletBasic()。
                    tempPalletBasic = new PalletBasic();
                    //b.实例化变量“临时工件型号集合”HashSet<String> tempPartModels = new HashSet<String>();
                    tempPartModels = new HashSet<String>();
                    //c.将当前记录的“放置工件型号”值放入变量“临时工件型号集合”tempPartModels中。
                    tempPartModels.add(part_model);
                    //d.将当前记录的
                    // “托盘编号”、“工件流向”、“可放置工件尺寸类型”值，
                    tempPalletBasic.setPallet_no(pallet_no);
                    tempPalletBasic.setPart_flow(partFlow);
                    tempPalletBasic.setPart_types(part_types);
                    // 以及变量“临时工件型号集合”tempPartModels赋值给“临时托盘基础信息”tempPalletBasic 的相应属性。
                    tempPalletBasic.setTempPartModels(tempPartModels);
                    //e.将当前记录的“托盘编号”（key）和变量“临时托盘基础信息”（value）
                    // 放到变量“托盘已码放工件型号列表”palletStackedPartModels中。
                    palletStackedPartModels.put(pallet_no,tempPalletBasic);
                }
                //D.如果变量“托盘已码放工件型号列表”
                // Map<String palletNo, PalletBasic palletBasic > palletStackedPartModels
                // 的key中包含当前记录的“托盘编号”：
                if (palletStackedPartModels.containsKey(pallet_no)) {
                    //a.从变量“托盘已码放工件型号列表”
                    // 中取得该“托盘编号”对应的“托盘基础信息实体”palletBasic
                    // ，赋值给变量“临时托盘基础信息”tempPalletBasic 。
                    PalletBasic basic = palletStackedPartModels.get(pallet_no);
                    BeanUtils.copyProperties(basic,tempPalletBasic);
                    //b.从变量“临时托盘基础信息”tempPalletBasic中取得
                    // “工件型号集合”HashSet<String>赋值给变量“临时工件型号集合”tempPartModels。
                    HashSet<String> tempPartModels1 = tempPalletBasic.getTempPartModels();
                    tempPartModels.addAll(tempPartModels1);
//                    BeanUtils.copyProperties(tempPartModels1,tempPartModels);
                    //c.如果当前记录的“放置工件型号”值在变量“临时工件型号集合”tempPartModels中不存在，
                    if (!tempPartModels.contains(part_model)){
                        // 将该工件型号放入变量“临时工件型号集合”tempPartModels中。
                        tempPartModels.add(part_model);
                    }
                    tempPalletBasic.setTempPartModels(tempPartModels);
                    palletStackedPartModels.put(pallet_no,tempPalletBasic);
                }

            }
            //
//            int sortingStrategy = !enabledStackStation3.isEmpty()?0:enabledStackStation3.get(0).getSortingStrategy();
            int sortingStrategy = 0;
            if (enabledStackStation3!=null&&enabledStackStation3.size()>0){
                sortingStrategy = enabledStackStation3.get(0).getSortingStrategy();
            }
            if ("0".equals(is_pre_palletized)&&!emptyPalletNos.contains(pallet_no) && 0 == is_mixed){
                if(sortingStrategy<50 && !isContainPartSizeType){ //非按需分拣 验证托盘是否可放置当前工件尺寸类型
                    continue;
                }
                //④　如果当前记录的“是否已预码放”为0否（空托盘）
                // 并且“空托盘编号列表”emptyPalletNos中不包含当前记录的“托盘编号”，则将该托盘编号添加到该列表中。
                emptyPalletNos.add(pallet_no);
            }
        }


        //(6)向入参“空托盘有序列表”中添加数据
        //如果“空托盘编号列表”emptyPalletNos不为空，
        // 将“工件型号”（值为null）和“空托盘编号列表”
        // 组装成Bean对象PartModelAndPallets添加到入参“空托盘有序列表”TreeSet<PartModelAndPallets>中。
        if (emptyPallets != null && !emptyPalletNos.isEmpty()) {
            PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
            partModelAndPallets.setPalletNos(emptyPalletNos);
            partModelAndPallets.setPartModel(null);
            emptyPallets.add(partModelAndPallets);
        }

        //(7)向入参“工件型号已码放相同工件流向托盘有序列表”和“工件型号不存在非空托盘有序列表”中添加数据
        //如果变量“托盘已码放工件型号列表”Map<String palletNo, PalletBasic palletBasic>不为空，
        if (partModelAndSamePartFlowStackedPallets != null && !palletStackedPartModels.isEmpty()) {
            // 取得“托盘基础信息实体列表”：palletBasics = palletStackedPartModels.values()。
            palletBasics = new ArrayList<>(palletStackedPartModels.values());
            //遍历入参“停靠位需分拣工件型号列表”List<PartModelFlowSizeTypeQty>，
            List<PalletBasic> finalPalletBasics = palletBasics;

            partModels.forEach(partModelFlowSizeTypeQty -> {
                String partFlow = partModelFlowSizeTypeQty.getPartFlow()==null?"":partModelFlowSizeTypeQty.getPartFlow();
                String partModel = partModelFlowSizeTypeQty.getPartModel();
                int sizeTypeNo = partModelFlowSizeTypeQty.getSizeTypeNo();
                // 对于每一个“需分拣工件型号Bean对象”PartModelFlowSizeTypeQty，
                // 查找工件流向相同但未码放当前需分拣工件型号的托盘：
                //①　定义变量“相同工件流向托盘编号列表”List<String> samePartFlowPalletNos = new ArrayList<String>()。
                //定义变量“工件型号不存在非空托盘编号列表”List<String> partModelNonexistentPalletNos = new ArrayList<String>()。
                List<String> partModelNonexistentPalletNos = new ArrayList<String>();
                List<String> samePartFlowPalletNos = new ArrayList<String>();
                //②　遍历“托盘基础信息实体列表”List<PalletBasic> palletBasics，
                for (int i = 0; i < finalPalletBasics.size(); i++) {
                    PalletBasic item = finalPalletBasics.get(i);
                    // 对于每一个“托盘基础信息实体”palletBasic：
                    HashSet<String> tempPartModels = item.getTempPartModels();
                    //A.判断托盘是否已码放需分拣工件型号。
                    // 如果当前“托盘基础信息实体”palletBasic的“工件型号集合”属性HashSet<String> partModels
                    // 中包含当前“需分拣工件型号Bean对象”PartModelFlowSizeTypeQty的“工件型号”属性值，
                    // 继续处理下一个“托盘基础信息实体”palletBasic。
                    if (tempPartModels.contains(partModel)){
                        continue;
                    }

                    //B.判断托盘可放置工件尺寸类型是否包含需分拣工件型号的尺寸类型。
                    // 如果当前“托盘基础信息实体”palletBasic的“可放置工件尺寸类型”中
                    // 不包含当前“需分拣工件型号Bean对象”PartModelFlowSizeTypeQty
                    // 的“工件尺寸类型编号”属性值，继续处理下一个“托盘基础信息实体”palletBasic。
                    String part_types = ","+item.getPart_types()+",";
                    if (!part_types.contains(","+sizeTypeNo+",")){
                        continue;
                    }

                    //C.将当前“托盘基础信息实体”palletBasic的“托盘编号”属性值添加到变量“工件型号不存在非空托盘编号列表”
                    // partModelNonexistentPalletNos中。
                    partModelNonexistentPalletNos.add(item.getPallet_no());

                    //D.判断工件流向是否相同。
                    // 如果当前“托盘基础信息实体”palletBasic和
                    // “需分拣工件型号Bean对象”PartModelFlowSizeTypeQty的“工件流向”属性值不同，
                    // 继续处理下一个“托盘基础信息实体”palletBasic。
                    String part_flow = item.getPart_flow()==null?"":item.getPart_flow();
                    if (!partFlow.equals(part_flow)){
                        continue;
                    }

                    //D.将当前“托盘基础信息实体”palletBasic的“托盘编号”属性值添加到变量“相同工件流向托盘编号列表”samePartFlowPalletNos。
                    samePartFlowPalletNos.add(item.getPallet_no());
                }

                //③　如果变量“相同工件流向托盘编号列表”samePartFlowPalletNos不为空，
                // 将当前“需分拣工件型号Bean对象”的“工件型号”
                // 属性值和变量“托盘编号列表”palletNos组装成Bean对象PartModelAndPallets，
                // 然后添加到入参“工件型号已码放相同工件流向托盘有序列表”中。
                if (!samePartFlowPalletNos.isEmpty()){
                    PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
                    partModelAndPallets.setPartModel(partModel);
                    partModelAndPallets.setPalletNos(samePartFlowPalletNos);
                    partModelAndSamePartFlowStackedPallets.add(partModelAndPallets);
                }
                //⑤　如果变量“工件型号不存在非空托盘编号列表”
                // partModelNonexistentPalletNos不为空，
                // 将当前“需分拣工件型号Bean对象”的“工件型号”属性值和变量“工件型号不存在非空托盘编号列表”
                // partModelNonexistentPalletNos组装成Bean对象PartModelAndPallets，
                // 然后添加到入参“工件型号不存在非空托盘有序列表”中。
                if (!partModelNonexistentPalletNos.isEmpty()) {
                    PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
                    partModelAndPallets.setPartModel(partModel);
                    partModelAndPallets.setPalletNos(partModelNonexistentPalletNos);
                    partModelNonexistentStackedPallets.add(partModelAndPallets);
                }
            });
        }
        //(9)向入参“混码托盘有序列表”中添加数据
        //如果入参“混码托盘有序列表”不为null、“混码托盘编号列表”mixedPalletNos不为空，
        // 将“工件型号”（值为null）和“混码托盘编号列表”组装成Bean对象PartModelAndPallets添加到入参“混码托盘有序列表”TreeSet<PartModelAndPallets>中。
        if(mixedPallets != null && mixedPalletNos != null && mixedPalletNos.size() > 0){
            PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
            partModelAndPallets.setPalletNos(mixedPalletNos);
            partModelAndPallets.setPartModel(null);
            mixedPallets.add(partModelAndPallets);
        }

    }

    /**
     *获取分拣停靠位下需分拣工件型号列表
     * @param partsOfSortingStation3List 分拣停靠位下三级分拣工位需分拣工件列表
     * @return
     */
    public List<PartModelFlowSizeTypeQty> getPartModelsOfSortingStation2(List<PartsOfStation3> partsOfSortingStation3List) {
        //(1)定义变量“停靠位下需分拣工件型号列表”
        List<PartModelFlowSizeTypeQty> partModelFlowSizeTypeQtys = new ArrayList<>();

        //(2)取得“停靠位下需分拣工件型号列表”。
        // 遍历入参“分拣停靠位下三级分拣工位需分拣工件列表”List<PartsOfSortingStation3>：
        partsOfSortingStation3List.forEach(item->{
            //①　取得“当前三级分拣工位需分拣工件列表”PartsOfSortingStation3中“套料图工件列表”List<Part> 。
            List<Part> parts = item.getParts();
            //②　遍历当前“工件列表”List<Part>。
            parts.forEach(part -> {
                String partModel = part.getPartModel();
                // 如果当前工件Part的“工件型号”属性值在变量“停靠位需分拣工件型号列表”中不存在，
                // 将当前工件Part的“工件型号”、“工件流向”、“尺寸类型编号”和“数值1”组装成Bean对象PartModelFlowSizeTypeQty，
                // 并加入到“停靠位需分拣工件型号列表”中；否则将列表中已存在的PartModelFlowSizeTypeQty对象的qty值加1。
                if (partModelFlowSizeTypeQtys.stream().noneMatch(item1 -> item1.getPartModel().equals(partModel))) {
                    PartModelFlowSizeTypeQty partModelFlowSizeTypeQty = new PartModelFlowSizeTypeQty();
                    partModelFlowSizeTypeQty.setPartModel(partModel);
                    partModelFlowSizeTypeQty.setPartFlow(part.getPartFlow());
                    partModelFlowSizeTypeQty.setSizeTypeNo(part.getSizeTypeNo());
                    partModelFlowSizeTypeQty.setQty(1);
                    partModelFlowSizeTypeQtys.add(partModelFlowSizeTypeQty);
                }else{
                    partModelFlowSizeTypeQtys.stream().filter(item1 -> item1.getPartModel().equals(partModel)).forEach(item1 -> {
                        item1.setQty(item1.getQty() + 1);
                    });
                }
            });

        });
        //返回变量“停靠位下需分拣工件型号列表”。
        // 该TreeSet需要重新实现Comparable接口，使bean列表按工件型号的工件数量倒序排序。
        List<PartModelFlowSizeTypeQty> collect = partModelFlowSizeTypeQtys.stream().sorted(Comparator.comparing(PartModelFlowSizeTypeQty::getPartModel).reversed().
                        thenComparing(Comparator.comparing(PartModelFlowSizeTypeQty::getQty).reversed())).
                collect(Collectors.toList());
        return collect;
    }

    /**
     *4.4.1.3.获取分拣停靠位对应已启用三级码盘工位列表
     * @param sortingStation3s 分拣停靠位下三级分拣工位列表
     * @return
     */
    public List<Station> getEnabledStackStation3OfSortingStation2(List<Station> sortingStation3s) {
        //(1)定义变量“分拣停靠位对应已启用三级码盘工位列表”
        List<Station> stackStation3s = new ArrayList<>();
        //(2)取得“一级码盘工位编号列表”
//        TreeSet<String stackStationNo1> stackStationNo1s = new TreeSet<>()
        TreeSet<String > stackStationNo1s = new TreeSet<>();
        // 遍历入参“分拣停靠位下三级分拣工位列表”，
        // 将每个“三级分拣工位”的（一级）“码盘工位编号”属性值加入到“一级码盘工位编号列表”中。
        sortingStation3s.forEach(station->{
            String stackStationNo = station.getStackStationNo();
            stackStationNo1s.add(stackStationNo);
        });
        //(3)如果“一级码盘工位编号列表”为空，返回变量“分拣停靠位对应已启用三级码盘工位列表”（空列表）。
        if (stackStationNo1s.isEmpty()){
            return stackStation3s;
        }
        //(4)取得“分拣停靠位对应已启用三级码盘工位列表”。
        // 遍历“一级码盘工位编号列表”，对于每个“一级码盘工位编号”：
        stackStationNo1s.forEach(stackStation->{
            //①　取得该一级码盘工位下“码盘停靠位列表”。
            // 调用云缓存数据接口“返回所有工位配置参数”获取“上级工位ID”等于“一级码盘工位编号”的“码盘工位停靠位列表”。
            List<Station> stations = cloudStations(null, stackStation,null, 2);
            // 如果“码盘停靠位列表”为空，记录警告日志“码盘停靠位未配置或未启用”，继续处理下一个“一级码盘工位编号”。
            if (stations.isEmpty()){
                //TODO 记录警告日志“码盘停靠位未配置或未启用”，继续处理下一个“一级码盘工位编号”。
                throw new RuntimeException("码盘停靠位未配置或未启用");
            }else {
                //②　遍历该一级码盘工位下“码盘停靠位列表”，
                stations.forEach(station -> {
                    // 对于每一个码盘停靠位，
                    // 调用云缓存数据接口“返回所有工位配置参数”
                    // 获取
                    // “上级工位ID”等于当前“码盘停靠位ID”的“三级码盘工位列表”。
                    List<Station> stationList = cloudStations(null, station.getId(),null, 3);
                    // 如果当前码盘停靠位的“三级码盘工位列表”为空，
                    if (stationList.isEmpty()) {
                        //TODO // 记录警告日志“三级码盘工位未配置或未启用”，
                        throw new RuntimeException("三级码盘工位未配置或未启用");
                    }else {
                        // 否则将当前码盘停靠位的“三级码盘工位列表”加入到“分拣停靠位对应已启用三级码盘工位列表”中。
                        stackStation3s.addAll(stationList);
                    }
                });
            }
        });

        //返回“分拣停靠位对应已启用三级码盘工位列表”
        return stackStation3s;
    }


    /**
     *4.4.1.1.具体规划需分拣工件的托盘位置
     * @param requestId 请求id
     * @param singleOrDoubleGrabFlag 单抓或双抓标识 可传入值包括：1单抓，2 双抓
     * @param planCategoryFlag 按需分拣规划分类
     *                         1：规划工件型号未满垛的需分拣工件到托盘
     *                         2：规划工件型号已满垛的需分拣工件到托盘。
     *                         3：规划工件型号已码放相同工件流向的需分拣工件到托盘。
     *                         4：规划剩余型号数量多的需分拣工件到空托盘。
     * @param partsOfSortingStation3s 分拣停靠位下三级分拣工位需分拣工件列表
     *                          分拣停靠位下三级分拣工位需分拣工件列表
     *                         【Bean：PartsOfSortingStation3，
     *                         包含属性：String stationNo3//三级分拣工位编号，
     *                         List<Part> parts //工件列表】
     * @param sortingStation3s 三级分拣工位列表
     * @param partModelAndNotFullStackedPallets 工件型号未满垛所在托盘有序列表：
     *                                          【Bean：PartModelAndPallets。包含属性：
     *                                          String partModel //工件型号,
     *                                          List<String>  palletNos //托盘编号列表】
     * @param partModelAndFullStackedPallets 工件型号已满垛所在托盘有序列表
     * @param partModelAndSamePartFlowStackedPallets 工件型号已码放相同工件流向托盘有序列表
     * @param emptyPallets 空托盘有序列表
     * @param standardParts 标准工件集合

     * @return
     */
    public List<PalletPostStackPart> specificPlanPalletPositionOfSortingParts(
            String requestId,
            int singleOrDoubleGrabFlag, int planCategoryFlag,
            List<PartsOfStation3> partsOfSortingStation3s,
            List<Station> sortingStation3s,
            TreeSet<PartModelAndPallets> partModelAndNotFullStackedPallets,
            TreeSet<PartModelAndPallets> partModelAndFullStackedPallets,
            TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets,
            TreeSet<PartModelAndPallets> emptyPallets,
            HashMap<String ,StandardParts> standardParts,String request_log_id
    )
    {
        try {
            // (1) 定义变量“托盘已码放工件信息实体列表”
            List<PalletPostStackPart> palletPostStackParts = new ArrayList<>();
            // (2) 定义变量“当次规划成功工件数量”
            AtomicInteger planSuccessNum = new AtomicInteger(-1);
            AtomicInteger planCount = new AtomicInteger(0);
            // (3) 定义变量“当前托盘有序列表”
            TreeSet<PartModelAndPallets> partModelAndPalletsSet = new TreeSet<PartModelAndPallets>();
            // (4) 根据入参“按需分拣规划分类”为变量“当前托盘有序列表”赋值。
            switch (planCategoryFlag) {
                case 1:
                    partModelAndPalletsSet.addAll(partModelAndNotFullStackedPallets);
                    break;
                case 2:
                    partModelAndPalletsSet.addAll(partModelAndFullStackedPallets);
                    break;
                case 3:
                    partModelAndPalletsSet.addAll(partModelAndSamePartFlowStackedPallets);
                    break;
                case 4:
                    partModelAndPalletsSet.addAll(emptyPallets);
                    break;
                default:
                    throw new IllegalArgumentException("Invalid planCategoryFlag: " + planCategoryFlag);
            }

            //(5)规划需分拣工件的托盘位置。无限循环下面子步骤：
            //定义变量“托盘规划失败工件型号”的Map集合
            Map<String, Set<String>> failMap = new ConcurrentHashMap<>();
            //定义变量“空托盘有序列表规划成功的工件流向集合”
            Set<String> emptyPalletSamePartFlow = new HashSet<>();
            //定义变量“规划成功的同工件流向的托盘集合”
            Set<String> samePartFlowPallet = new HashSet<>();
            //同工件流向规划成功的工件
            Set<String> samePartFlow = new HashSet<>();
            //
            AtomicReference<Station> stationTemp = new AtomicReference<>();
            do {
                //下面的遍历会把所有的工件 和托盘都尝试一遍规划 我需要 一个 key是托盘编号，value 是规划失败的 工件型号集合 用来跳过改工件的规划
                //②　将“当次规划成功工件数量”设为0。
                planSuccessNum.set(0);
                //③　如果“当前托盘有序列表”不为空，
                // 遍历“当前托盘有序列表”TreeSet<PartModelAndPallets>，对于每一个Bean对象PartModelAndPallets：
                //声明一个工位临时变量Station 用来记录当前 规划成功的件属于哪个机器人 然后调整三级分拣工位列表的顺
                Iterator<PartModelAndPallets> iterator = partModelAndPalletsSet.iterator();
                while (iterator.hasNext()) {
                    PartModelAndPallets partModelAndPallets = iterator.next();
                    //A.从当前Bean对象PartModelAndPallets中取得“工件型号”和“托盘编号列表”属性值。
                    String partModel = partModelAndPallets.getPartModel();
                    String partFlow  = "";
                    List<String> palletNos = partModelAndPallets.getPalletNos();
                    //B.用索引倒序遍历入参“三级分拣工位列表”，对于每一个“三级分拣工位”：

                    //对于每个托盘bean是否规划成功工件做一个记录列表
                    List<PalletPostStackPart> palletPostStackPartsTemp = new ArrayList<>();
                    //定义变量“托盘规划失败工件型号”的Map集合
                    Map<String, Set<String>> failSetMapForStation3s= new ConcurrentHashMap<>();
                    for (int i = sortingStation3s.size() - 1; i >= 0; i--) {
                        //对于每个机器人的工件规划成功工件数量做记录
                        Station station  = sortingStation3s.get(i);
                        log.debug(logService.formatMap("【预规划工件】循环开始", station.getStationNoL1(), null,null));
                        Set<String> partModelSetFailForStation3s = failSetMapForStation3s.get(station.getStationNo());
                        //a.从入参
                        // “分拣停靠位下三级分拣工位需分拣工件列表”List<PartsOfSortingStation3>中
                        // 找到当前“三级分拣工位”对应的“需分拣工件列表”List<Part>。
                        AtomicReference<List<Part>> partListAtomicReference = new AtomicReference<>();
                        partsOfSortingStation3s.stream()
                                .filter(partsOfSortingStation3 -> partsOfSortingStation3.getSortingStationNo3().equals(station.getStationNo()))
                                .findFirst()
                                .ifPresent(partsOfSortingStation3 -> partListAtomicReference.set(partsOfSortingStation3.getParts()));

                        List<Part> partList = partListAtomicReference.get();
                        //b.用索引正序遍历该“需分拣工件列表”，
                        Part part = null;
                        if (partList!=null&&!partList.isEmpty()){
                            for (Part partTemp : partList) {
                                if(partModelSetFailForStation3s!=null&&!partModelSetFailForStation3s.isEmpty()){
                                    if (partModelSetFailForStation3s.contains(partTemp.getPartModel())) {
                                        continue;
                                    }
                                }
                                if (planCategoryFlag == 4) {
                                    // 如果“按需分拣规划分类”为4，
                                    // 找到第一个需分拣工件Part，
                                    //如果是空托盘规划 有规划成功记录的工件流向的工件不在此次规划内
                                    String partFlowTemp = partTemp.getPartFlow();
                                    if (emptyPalletSamePartFlow.contains(partFlowTemp)){
                                        continue;
                                    }
                                    part = partTemp;
                                    break;
                                }
                                if (planCategoryFlag==3){
                                    if (samePartFlow.contains(partTemp.getPartModel())){
                                        continue;
                                    }
                                }
                                if (partModel.equals(partTemp.getPartModel())) {
                                    // 否则找到第一个与当前“工件型号”相同的“需分拣工件”。
                                    part = partTemp;

                                    break;
                                }
                            }
                        }

                        PalletPostStackPart palletPostStackPart = null;
                        // 如果找到，执行下一步。
                        if (part != null) {
                            log.debug(logService.formatMap("【预规划工件】part不是空", station.getStationNoL1(), null,null));
                            //c.取得该“需分拣工件”Part对应的标准工件实体。
                            // 先从入参“标准工件集合”中获取该需分拣工件型号对应的标准工件实体。
                            String partPartModel = part.getPartModel();
                            partFlow = part.getPartFlow();
                            StandardParts standardPart = standardParts.get(partPartModel);
                            // 如果没取到，从标准工件表根据该需分拣工件型号查询对应的标准工件实体，
                            if (standardPart == null) {
                                standardPart = standardPartsService.findByField("part_model", partPartModel);
                                // 然后将该标准工件实体添加到入参“标准工件集合”中。
                                standardParts.put(standardPart.getPart_model(), standardPart);
                            }

                            String palletPreAllocatePartRealtimesId = part.getPalletPreAllocatePartRealtimesId();
                            PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByID(palletPreAllocatePartRealtimesId);
                            String task_no = preAllocatePartRealtimes.getTask_no();

                            //d.按索引倒序遍历当前“托盘编号列表”，对于每一个“托盘编号”：
                            int size = palletNos.size();
                            log.debug(logService.formatMap("【预规划工件】开始循环托盘编号列表", station.getStationNoL1(), null,null));
                            for (int j = size - 1; j >= 0; j--) {
                                //取得“托盘基础信息”。
                                // 根据该“托盘编号”从“托盘基础信息表”查询“（就绪）状态”为“已就绪”的数据。
                                String pallet_no = palletNos.get(j);
                                if (planCategoryFlag==3 &&samePartFlowPallet.contains(pallet_no)){
                                    continue;
                                }

                                //获取失败规划工件型号的集合 如果包含当前工件 规划下一个工件
                                if (!failMap.isEmpty()){
                                    if (failMap.containsKey(pallet_no)){
                                        if (failMap.get(pallet_no).contains(partPartModel)){
                                            //如果所有盘都不能成功规划当前工件型号的件
                                            continue;
                                        }
                                    }
                                }
                                PalletBasic palletBasic = palletBasicService.findByPalletAndStatus(pallet_no, 1);
                                //判断托盘的“可放置工件尺寸类型”是否涵盖“需分拣工件”的尺寸类型编号。
                                String part_types = palletBasic.getPart_types();
                                int size_type_no = standardPart.getSize_type_no();
                                if (planCategoryFlag == 3 || planCategoryFlag == 4) {
                                    // 如果入参“按需分拣规划分类”的值为3或4，
                                    // 并且“托盘基础信息”的“可放置工件尺寸类型”属性不为空，
                                    // 并且该“需分拣工件”的“尺寸类型编号”不在“可放置工件尺寸类型”范围内，继续处理下一个“托盘编号”。
                                    if (StringUtils.isNotEmpty(part_types) && !part_types.contains(size_type_no + "")) {
                                        continue;
                                    }
                                }
                                //取得“托盘所在三级工位实体”。
                                Station palletStationL3 = null;
                                //取得托盘所在“三级工位ID列表”。
                                // 从“工位托盘关系表”中查询“三级工位ID”（即三级工位编号），
                                // 查询条件：
                                // “托盘位置ID”为“托盘基础信息”的“托盘位置ID”属性值、
                                // “托盘位置状态”为“已启用”，排序规则：按“顺序号”排序。
                                String pallet_position_id = palletBasic.getPallet_position_id();
                                //如果是异常料框则进行下一个托盘的规划
                                PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
                                if (palletPosition.getIs_lost()==1){
                                    continue;
                                }
                                List<StationPalletRelation> palletRelations = stationPalletRelationService.findByStatusAndIsSubPallet(pallet_position_id, 1, 0);
                                //遍历托盘所在“三级工位ID列表”，对每个托盘所在“三级工位ID”：
                                for (StationPalletRelation stationPalletRelation : palletRelations) {
                                    //根据当前托盘所在“三级工位ID”调用云缓存数据接口“返回一个工位配置参数”，取得当前“托盘所在三级工位实体”。
                                    String stationId = stationPalletRelation.getStationId();
                                    Station palletStationL3Temp = getStationByNo(stationId);
                                    //如果入参“单抓或双抓标识”为“1单抓”、
                                    if (singleOrDoubleGrabFlag == 1) {
                                        boolean isDoubleTruss = palletStationL3Temp.getIsDoubleTruss();
                                        //“是否双桁架”为“否”、
                                        // 且当前“托盘所在三级工位实体”的“码盘工位对应的二级分拣工位编号列表”属性值包含
                                        // 当前“三级分拣工位”的“上级工位ID”属性值(即二级分拣工位编号)，
                                        // 则当前“托盘所在三级工位实体”即为要取得的“托盘所在三级工位实体”，结束当前遍历。
                                        String sortingStationNoL2s = palletStationL3Temp.getSortingStationNoL2s();
                                        //上级工位ID
                                        String parentId = station.getParentId();
                                        // 且当前“托盘所在三级工位实体”的“码盘工位对应的二级分拣工位编号列表”属性值
                                        // 包含当前“三级分拣工位”的“上级工位ID”属性值(即二级分拣工位编号)，
                                        // 则当前“托盘所在三级工位实体”即为要取得的“托盘所在三级工位实体”，结束当前遍历。
                                        if (!isDoubleTruss && sortingStationNoL2s.contains(parentId)) {
                                            palletStationL3 = palletStationL3Temp;
                                            break;
                                        }
                                    }
                                    //如果入参“单抓或双抓标识”为“2双抓”
                                    if (singleOrDoubleGrabFlag == 2) {
                                        // 且当前“托盘所在三级工位实体”的“工位类型”为“3202双桁架”、
                                        //工位类型
                                        int stationType = palletStationL3Temp.getStationType();
                                        boolean isDoubleTruss = palletStationL3Temp.getIsDoubleTruss();
                                        //码盘工位对应的二级分拣工位编号列表
                                        String sortingStationNoL2s = palletStationL3Temp.getSortingStationNoL2s();
                                        //上级工位ID
                                        String parentId = palletStationL3Temp.getParentId();
                                        // 且当前“托盘所在三级工位实体”的“码盘工位对应的二级分拣工位编号列表”属性值
                                        // 包含当前“三级分拣工位”的“上级工位ID”属性值(即二级分拣工位编号)，
                                        // 则当前“托盘所在三级工位实体”即为要取得的“托盘所在三级工位实体”，结束当前遍历。
                                        if (isDoubleTruss && sortingStationNoL2s.contains(parentId)) {
                                            palletStationL3 = palletStationL3Temp;
                                            break;
                                        }
                                    }


                                }
                                //如果没取到“托盘所在三级工位实体”，继续处理下一个“托盘编号”。
                                if (palletStationL3 == null) {
                                    continue;
                                }
                                //如果入参“按需分拣规划分类”的值为1，
                                String casingId = part.getCasingId();
                                CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casingId, part.getSortNumber());

                                if (planCategoryFlag == 1) {
                                    // 调用“返回托盘已有位置”方法进行规划，
                                    //这里requestID 入参同托盘预分配实时表id
                                    palletPostStackPart = palletizerStrategy4.getExistingPositionInPallet(standardPart, palletBasic, palletStationL3, casingPart, palletPreAllocatePartRealtimesId, false, task_no+"_"+preAllocatePartRealtimes.getSort_number(), null);

                                } else {
                                    // 否则调用“返回托盘新位置”方法进行规划。
                                    // 方法输入参数值：
                                    // 该“需分拣工件”对应的
                                    // 标准工件和钢板工件实体、
                                    // 托盘基础信息实体、
                                    // 托盘所在三级工位实体、
                                    // 托盘预分配工件实时表ID（需分拣工件中包含该属性）、
                                    // 是否验证可码放（false）。
                                    //这里requestID 入参同托盘预分配实时表id
                                    log.debug(logService.formatMap("【预规划工件】开始调用返回托盘新位置方法进行规划", station.getStationNoL1(), null,null));
                                    palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardPart, palletBasic, palletStationL3, casingPart, palletPreAllocatePartRealtimesId, false, task_no+"_"+preAllocatePartRealtimes.getSort_number(), request_log_id);
                                }
                                Map<String, Object> map = new LinkedHashMap<String, Object>();
                                map.put("MODULE", "托盘记录");//托盘记录（仅“信息”级别显示模块，有托盘信息时才需要记录）
                                map.put("PART_MODEL", partPartModel);
                                map.put("PALLET_NO", pallet_no);
                                map.put("STATION_NO3", station.getStationNo()+","+station.getStationShortName());
                                //如果规划失败（方法返回值为空）：
                                if (palletPostStackPart == null || StringUtils.isEmpty(palletPostStackPart.getId())) {
                                    //如果规划失败 记录一下当前盘不能规划当前工件型号的工件了
                                    if (failMap.containsKey(pallet_no)) {
                                        failMap.get(pallet_no).add(partPartModel);
                                    }else {
                                        HashSet<String> set = new HashSet<String>();
                                        set.add(partPartModel);
                                        failMap.put(pallet_no, set);
                                    }
                                    if (planCategoryFlag == 1){
                                        log.debug(logService.formatMap("【预规划工件】工件型号未满垛所在托盘有序列表规划失败", station.getStationNoL1(), null,map));
                                    }
                                    if (planCategoryFlag == 2){
                                        log.debug(logService.formatMap("【预规划工件】工件型号满垛所在托盘有序列表规划失败", station.getStationNoL1(), null,map));
                                    }
                                    if (planCategoryFlag == 3){
                                        log.debug(logService.formatMap("【预规划工件】工件型号空托盘无序列表规划失败", station.getStationNoL1(), null,map));
                                    }
                                    if (planCategoryFlag == 4){
                                        log.debug(logService.formatMap("【预规划工件】同工件流向托盘无序列表规划失败", station.getStationNoL1(), null,map));
                                    }
                                    continue;
                                }

                                String detail = palletPositionService.getPalletDetailPre(pallet_position_id);
                                String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_id,map,detail);
                                map.put("PALLET_DETAIL", palletDetailStr);
                                String palletPartStr = palletPositionService.getPalletPart(pallet_position_id, palletPostStackPart.getPart_position_no() + "", part.getCasingId() + "_" + part.getSortNumber(), 0);
                                map.put("PALLET_PART", palletPartStr);
                                map.put("ACTION_VIEW_PALLET_PART", 1);

                                log.info(logService.formatMap("预规划工件到托盘中", station.getStationNoL1(), null, map));
                                //如果规划成功（方法返回值不为空）：
                                //如果规划成功 记录 当前规划成功的机器人编号
                                stationTemp.set(station);
                                //将变量“当次规划成功工件数量” + 1。
                                planSuccessNum.getAndIncrement();
                                //将方法返回值添加到“托盘已码放工件信息实体列表”中。
                                palletPostStackParts.add(palletPostStackPart);
                                palletPostStackPartsTemp.add(palletPostStackPart);
                                //如果是空托盘有序列表规划成功
                                if(planCategoryFlag==4){
                                    emptyPalletSamePartFlow.add(part.getPartFlow());
                                }
                                if (planCategoryFlag==3){
                                    samePartFlowPallet.add(pallet_no);
                                    samePartFlow.add(partModel);
                                }

                                //从该“三级分拣工位”对应的“需分拣工件列表”中删除该规划成功工件。
                                partList.remove(part);
                                // 如果删除后该“三级分拣工位”对应的“需分拣工件列表”为空，
                                if (partList.isEmpty()) {
                                    // 从入参“分拣停靠位下三级分拣工位需分拣工件列表
                                    // ”List<PartsOfSortingStation3>中删除当前“三级分拣工位”对应的Bean对象PartsOfSortingStation3。
                                    for (int k = 0; k < partsOfSortingStation3s.size(); k++) {
                                        PartsOfStation3 partsOfSortingStation3 = partsOfSortingStation3s.get(k);
                                        String sortingStationNo3 = partsOfSortingStation3.getSortingStationNo3();
                                        if (sortingStationNo3.equals(station.getStationNo())) {
                                            partsOfSortingStation3s.remove(k);
                                            break;
                                        }
                                    }
                                }
                                //
                                if (planCategoryFlag == 1 && palletPostStackPart.getIs_pre_full() == 1) {
                                    //入参“按需分拣规划分类”的值为1，并且方法返回值中“是否预码满”属性值为“是”。
                                    // 从当前“托盘编号列表”中删除该托盘编号，
                                    palletNos.remove(pallet_no);
                                    //将该“托盘编号”添加到入参“工件型号已满垛所在托盘有序列表”中。
                                    if (partModelAndFullStackedPallets.isEmpty()) {
                                        PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                        partModelAndPalletsTemp.setPartModel(partPartModel);
                                        ArrayList<String> arrayList = new ArrayList<>();
                                        arrayList.add(pallet_no);
                                        partModelAndPalletsTemp.setPalletNos(arrayList);
                                        partModelAndFullStackedPallets.add(partModelAndPalletsTemp);
                                    } else {
                                        // 从入参“工件型号已满垛所在托盘有序列表”中
                                        // 查找
                                        // 与当前“工件型号”相同的Bean对象PartModelAndPallets。
                                        // 如果找到，将该“托盘编号”加入Bean对象的“托盘编号列表”；
                                        // 如果没找到，定义变量“托盘编号列表”List<String>，
                                        // 将该“托盘编号”加入变量“托盘编号列表，
                                        // 然后再将当前“工件型号”与变量“托盘编号列表”组装成Bean对象PartModelAndPallets
                                        // 放入入参“工件型号已满垛所在托盘有序列表”中。
                                        boolean isAdd = false;
                                        //需要调整的 PartModelAndPallets item 项集合
                                        TreeSet<PartModelAndPallets> tempSet = new TreeSet<>();
                                        TreeSet<PartModelAndPallets> removeSet = new TreeSet<>();
                                        for (PartModelAndPallets item : partModelAndFullStackedPallets) {
                                            if (partPartModel.equals(item.getPartModel())) {
                                                List<String> dataPalletNos = item.getPalletNos();
                                                if (dataPalletNos == null) {
                                                    dataPalletNos = new ArrayList<>();
                                                } else {
                                                    if (dataPalletNos.contains(pallet_no)) {
                                                        continue;
                                                    }
                                                }
                                                removeSet.add(item);
                                                ArrayList<String> list = new ArrayList<>(dataPalletNos);
                                                list.add(pallet_no);
                                                updateNewSet(tempSet, item.getPartModel(), list);
                                                isAdd = true;
                                            }
                                        }
                                        if (tempSet.size() > 0) {
                                            sortSet(tempSet, partModelAndFullStackedPallets,removeSet);
                                        }

                                        if (!isAdd) {
                                            PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                            partModelAndPalletsTemp.setPartModel(partPartModel);
                                            ArrayList<String> arrayList = new ArrayList<>();
                                            arrayList.add(pallet_no);
                                            partModelAndPalletsTemp.setPalletNos(arrayList);
                                            partModelAndFullStackedPallets.add(partModelAndPalletsTemp);
                                        }
                                    }


                                }
                                if (planCategoryFlag == 2 && palletPostStackPart.getIs_pre_full() == 0) {
                                    //入参“按需分拣规划分类”的值为2，并且方法返回值中“是否预码满”属性值为“否”。
                                    // 从当前“托盘编号列表”中删除该托盘编号，
                                    palletNos.remove(pallet_no);
                                    //将该“托盘编号”添加到入参“工件型号未满垛所在托盘有序列表”中。
                                    // 从入参“工件型号未满垛所在托盘有序列表”中
                                    // 查找
                                    // 与当前“工件型号”相同的Bean对象PartModelAndPallets。
                                    // 如果找到，将该“托盘编号”加入Bean对象的“托盘编号列表”；
                                    // 如果没找到，
                                    // 定义变量“托盘编号列表”List<String>，
                                    // 将该“托盘编号”加入变量“托盘编号列表，
                                    // 然后再将当前“工件型号”与变量“托盘编号列表”组装成Bean对象PartModelAndPallets放入入参“工件型号未满垛所在托盘有序列表”中。
                                    if (partModelAndNotFullStackedPallets.isEmpty()) {
                                        PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                        partModelAndPalletsTemp.setPartModel(partPartModel);
                                        ArrayList<String> arrayList = new ArrayList<>();
                                        arrayList.add(pallet_no);
                                        partModelAndPalletsTemp.setPalletNos(arrayList);
                                        partModelAndNotFullStackedPallets.add(partModelAndPalletsTemp);
                                    } else {
                                        boolean isAdd = false;
                                        //需要调整的 PartModelAndPallets item 项集合
                                        TreeSet<PartModelAndPallets> tempSet = new TreeSet<>();
                                        TreeSet<PartModelAndPallets> removeSet = new TreeSet<>();
                                        for (PartModelAndPallets item : partModelAndNotFullStackedPallets) {
                                            if (partPartModel.equals(item.getPartModel())) {
                                                List<String> dataPalletNos = item.getPalletNos();
                                                if (dataPalletNos == null) {
                                                    dataPalletNos = new ArrayList<>();
                                                } else {
                                                    if (dataPalletNos.contains(pallet_no)) {
                                                        continue;
                                                    }
                                                }
                                                removeSet.add(item);
                                                ArrayList<String> list = new ArrayList<>(dataPalletNos);
                                                list.add(pallet_no);
                                                updateNewSet(tempSet, item.getPartModel(), list);
                                                isAdd = true;
                                            }
                                        }
                                        if (tempSet.size() > 0) {
                                            sortSet(tempSet, partModelAndNotFullStackedPallets,removeSet);
                                        }
                                        if (!isAdd) {
                                            PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                            partModelAndPalletsTemp.setPartModel(partPartModel);
                                            ArrayList<String> arrayList = new ArrayList<>();
                                            arrayList.add(pallet_no);
                                            partModelAndPalletsTemp.setPalletNos(arrayList);
                                            partModelAndNotFullStackedPallets.add(partModelAndPalletsTemp);
                                        }

                                    }

                                }

                                if (planCategoryFlag == 4  && palletPostStackPart.getIs_pre_full() == 0) {
                                    List<PartModelFlowSizeTypeQty> partModels  = getPartModelsOfSortingStation2(partsOfSortingStation3s);
                                    //按照 PartModelFlowSizeTypeQty 中 qty 属性 有大到小排序
                                    partModels.sort(new Comparator<PartModelFlowSizeTypeQty>() {
                                        public int compare(PartModelFlowSizeTypeQty o1, PartModelFlowSizeTypeQty o2) {
                                            if (o1.getQty() > o2.getQty()) {
                                                return -1;
                                            }else {
                                                return 1;
                                            }
                                        }
                                    });
                                    if (partModelAndSamePartFlowStackedPallets.isEmpty()){

                                        for (PartModelFlowSizeTypeQty partModelFlowSizeTypeQty : partModels) {
                                            String part_model = partModelFlowSizeTypeQty.getPartModel();
                                            String part_flow = partModelFlowSizeTypeQty.getPartFlow();
                                            if (partPartModel.equals(part_model)) {
                                                continue;
                                            }
                                            if (partFlow.equals(part_flow)){
                                                PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                                partModelAndPalletsTemp.setPartModel(part_model);
                                                ArrayList<String> arrayList = new ArrayList<>();
                                                palletNos.forEach(palletNo -> {
                                                    if (palletNo.equals(pallet_no)){
                                                        arrayList.add(palletNo);
                                                    }
                                                });
                                                partModelAndPalletsTemp.setPalletNos(arrayList);
                                                //同工件流向的
                                                partModelAndSamePartFlowStackedPallets.add(partModelAndPalletsTemp);
                                            }
                                        }
                                    }else{
                                        //同工件流向
                                        for (PartModelFlowSizeTypeQty partModelFlowSizeTypeQty : partModels) {
                                            String part_model = partModelFlowSizeTypeQty.getPartModel();
                                            String part_flow = partModelFlowSizeTypeQty.getPartFlow();
                                            if (partPartModel.equals(part_model)) {
                                                continue;
                                            }
                                            boolean isAdd = false;
                                            //需要调整的 PartModelAndPallets item 项集合
                                            TreeSet<PartModelAndPallets> tempSet = new TreeSet<>();
                                            TreeSet<PartModelAndPallets> removeSet = new TreeSet<>();
                                            for (PartModelAndPallets item : partModelAndSamePartFlowStackedPallets) {
                                                String itemPartModel = item.getPartModel();
                                                if (part_model.equals(itemPartModel)/*||partFlow.equals(partFlow1)*/) {
                                                    List<String> itemPalletNos = item.getPalletNos();
                                                    if (itemPalletNos == null || itemPalletNos.isEmpty()) {
                                                        ArrayList<String> arrayList = new ArrayList<>();
                                                        palletNos.forEach(palletNo -> {
                                                            if (palletNo.equals(pallet_no)){
                                                                arrayList.add(palletNo);
                                                            }
                                                        });
//                                                        item.setPalletNos(arrayList);
//                                                            item.setPalletNos(palletNos);
                                                        removeSet.add(item);
                                                        updateNewSet(tempSet,item.getPartModel(),new ArrayList<>(arrayList));

                                                        break;
                                                    }else {
                                                        //将itemPalletNos中不存在palletNos中的元素添加
                                                        ArrayList<String> arrayList = new ArrayList<>(itemPalletNos);
                                                        for (String palletNo : palletNos) {
                                                            if (!arrayList.contains(palletNo)) {
                                                                arrayList.add(palletNo);
                                                            }
                                                        }
                                                        removeSet.add(item);
                                                        updateNewSet(tempSet, item.getPartModel(), arrayList);
                                                    }
                                                    isAdd = true;
                                                    break;
                                                }

                                            }
                                            if (tempSet.size() > 0){
                                                sortSet(tempSet, partModelAndNotFullStackedPallets,removeSet);
                                            }

                                            if (!isAdd){
                                                if (partFlow.equals(part_flow)){
                                                    PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                                    partModelAndPalletsTemp.setPartModel(part_model);
                                                    ArrayList<String> arrayList = new ArrayList<>();
                                                    palletNos.forEach(palletNo -> {
                                                        if (palletNo.equals(pallet_no)){
                                                            arrayList.add(palletNo);
                                                        }
                                                    });
                                                    partModelAndPalletsTemp.setPalletNos(arrayList);
                                                    //同工件流向的
                                                    partModelAndSamePartFlowStackedPallets.add(partModelAndPalletsTemp);
                                                }
                                            }
                                        }
                                    }
                                }

                                if ((planCategoryFlag == 4||planCategoryFlag == 3) && palletPostStackPart.getIs_pre_full() == 0) {
                                    palletNos.remove(pallet_no);
                                    //将该“托盘编号”添加到入参“工件型号未满垛所在托盘有序列表”中。
                                    // 从入参“工件型号未满垛所在托盘有序列表”中
                                    // 查找
                                    // 与当前“工件型号”相同的Bean对象PartModelAndPallets。
                                    // 如果找到，将该“托盘编号”加入Bean对象的“托盘编号列表”；
                                    // 如果没找到，
                                    // 定义变量“托盘编号列表”List<String>，
                                    // 将该“托盘编号”加入变量“托盘编号列表，
                                    // 然后再将当前“工件型号”与变量“托盘编号列表”组装成Bean对象PartModelAndPallets放入入参“工件型号未满垛所在托盘有序列表”中。
                                    if (partModelAndNotFullStackedPallets.isEmpty()) {
                                        PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                        partModelAndPalletsTemp.setPartModel(partPartModel);
                                        ArrayList<String> arrayList = new ArrayList<>();
                                        arrayList.add(pallet_no);
                                        partModelAndPalletsTemp.setPalletNos(arrayList);
                                        partModelAndNotFullStackedPallets.add(partModelAndPalletsTemp);
                                    } else {
                                        boolean isAdd = false;
                                        //需要调整的 PartModelAndPallets item 项集合
                                        TreeSet<PartModelAndPallets> tempSet = new TreeSet<>();
                                        TreeSet<PartModelAndPallets> removeSet = new TreeSet<>();
                                        for (PartModelAndPallets item : partModelAndNotFullStackedPallets) {
                                            if (partPartModel.equals(item.getPartModel())) {
                                                List<String> dataPalletNos = item.getPalletNos();
                                                if (dataPalletNos == null) {
                                                    dataPalletNos = new ArrayList<>();
                                                } else {
                                                    if (dataPalletNos.contains(pallet_no)) {
                                                        continue;
                                                    }
                                                }
                                                removeSet.add(item);
                                                ArrayList<String> list = new ArrayList<>(dataPalletNos);
                                                list.add(pallet_no);
                                                updateNewSet(tempSet, item.getPartModel(), list);
                                                isAdd = true;
                                            }
                                        }
                                        if (tempSet.size() > 0) {
                                            sortSet(tempSet, partModelAndNotFullStackedPallets,removeSet);
                                        }
                                        if (!isAdd) {
                                            PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                            partModelAndPalletsTemp.setPartModel(partPartModel);
                                            ArrayList<String> arrayList = new ArrayList<>();
                                            arrayList.add(pallet_no);
                                            partModelAndPalletsTemp.setPalletNos(arrayList);
                                            partModelAndNotFullStackedPallets.add(partModelAndPalletsTemp);
                                            break;
                                        }

                                    }
                                }
                                if ((planCategoryFlag == 4||planCategoryFlag == 3) && palletPostStackPart.getIs_pre_full() == 1) {
                                    palletNos.remove(pallet_no);
                                    //将该“托盘编号”添加到入参“工件型号已满垛所在托盘有序列表”中。
                                    if (partModelAndFullStackedPallets.isEmpty()) {
                                        PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                        partModelAndPalletsTemp.setPartModel(partPartModel);
                                        ArrayList<String> arrayList = new ArrayList<>();
                                        arrayList.add(pallet_no);
                                        partModelAndPalletsTemp.setPalletNos(arrayList);
                                        partModelAndFullStackedPallets.add(partModelAndPalletsTemp);
                                    } else {
                                        // 从入参“工件型号已满垛所在托盘有序列表”中
                                        // 查找
                                        // 与当前“工件型号”相同的Bean对象PartModelAndPallets。
                                        // 如果找到，将该“托盘编号”加入Bean对象的“托盘编号列表”；
                                        // 如果没找到，定义变量“托盘编号列表”List<String>，
                                        // 将该“托盘编号”加入变量“托盘编号列表，
                                        // 然后再将当前“工件型号”与变量“托盘编号列表”组装成Bean对象PartModelAndPallets
                                        // 放入入参“工件型号已满垛所在托盘有序列表”中。
                                        boolean isAdd = false;
                                        //需要调整的 PartModelAndPallets item 项集合
                                        TreeSet<PartModelAndPallets> tempSet = new TreeSet<>();
                                        TreeSet<PartModelAndPallets> removeSet = new TreeSet<>();
                                        for (PartModelAndPallets item : partModelAndFullStackedPallets) {
                                            if (partPartModel.equals(item.getPartModel())) {
                                                List<String> dataPalletNos = item.getPalletNos();
                                                if (dataPalletNos == null) {
                                                    dataPalletNos = new ArrayList<>();
                                                } else {
                                                    if (dataPalletNos.contains(pallet_no)) {
                                                        continue;
                                                    }
                                                }
                                                removeSet.add(item);
                                                ArrayList<String> list = new ArrayList<>(dataPalletNos);
                                                list.add(pallet_no);
                                                updateNewSet(tempSet, item.getPartModel(), list);
                                                isAdd = true;
                                            }
                                        }
                                        if (tempSet.size() > 0) {
                                            sortSet(tempSet, partModelAndFullStackedPallets,removeSet);
                                        }
                                        if (!isAdd) {
                                            PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
                                            partModelAndPalletsTemp.setPartModel(partPartModel);
                                            ArrayList<String> arrayList = new ArrayList<>();
                                            arrayList.add(pallet_no);
                                            partModelAndPalletsTemp.setPalletNos(arrayList);
                                            partModelAndFullStackedPallets.add(partModelAndPalletsTemp);
                                        }
                                    }
                                }


                                if (palletNos.isEmpty()) {
                                    // 如果删除后“托盘编号列表”为空，
                                    // 则删除当前Bean对象PartModelAndPallets。
//                                    partModelAndPalletsSet.remove(partModelAndPallets);
                                    iterator.remove();
                                    switch (planCategoryFlag) {
                                        case 1:
//                                            synchronized (partModelAndNotFullStackedPallets){
//                                                partModelAndNotFullStackedPallets.removeIf(
//                                                        (partModelAndPallets1) -> {
//                                                            return partModelAndPallets1.getPartModel().equals(partModelAndPallets.getPartModel())&&partModelAndPallets1.getPalletNos().size()==0;
//                                                        }
//                                                );
//                                            }
                                            partModelAndNotFullStackedPallets.remove(partModelAndPallets);
                                            break;
                                        case 2:

//                                            synchronized (partModelAndFullStackedPallets){
//                                                partModelAndFullStackedPallets.removeIf(
//                                                        (partModelAndPallets1) -> {
//                                                            return partModelAndPallets1.getPartModel().equals(partModelAndPallets.getPartModel())&&partModelAndPallets1.getPalletNos().size()==0;
//                                                        }
//                                                );
//                                            }
                                            partModelAndFullStackedPallets.remove(partModelAndPallets);
                                            break;
                                        case 3:
//                                            synchronized (partModelAndSamePartFlowStackedPallets){
//                                                partModelAndSamePartFlowStackedPallets.removeIf(
//                                                        (partModelAndPallets1) -> {
//                                                            return partModelAndPallets1.getPartModel().equals(partModelAndPallets.getPartModel())&&partModelAndPallets1.getPalletNos().size()==0;
//                                                        }
//                                                );
//                                            }
                                            partModelAndSamePartFlowStackedPallets.remove(partModelAndPallets);
                                            break;
                                        case 4:
//                                            synchronized (emptyPallets){
//                                                emptyPallets.removeIf(
//                                                        (partModelAndPallets1) -> {
//                                                            return partModelAndPallets1.getPartModel().equals(partModelAndPallets.getPartModel())&&partModelAndPallets1.getPalletNos().size()==0;
//                                                        }
//                                                );
//                                            }
                                            emptyPallets.remove(partModelAndPallets);
                                            break;
                                        default:
                                            throw new IllegalArgumentException("Invalid planCategoryFlag: " + planCategoryFlag);
                                    }
                                }
                                //继续处理下一个“三级分拣工位”
                                break;
                            }
                            //如果规划失败（方法返回值为空）：
                            if (palletPostStackPart == null || StringUtils.isEmpty(palletPostStackPart.getId())) {
                                //这里代表针对这个件 尝试规划了当前的所有托盘编号无法完成规划，再次寻找这个机器人的下一个工件去规划
                                if(partModelSetFailForStation3s!=null&&!partModelSetFailForStation3s.isEmpty()){
                                    partModelSetFailForStation3s.add(partPartModel);
                                }else {
                                    partModelSetFailForStation3s = new HashSet<>();
                                    partModelSetFailForStation3s.add(partPartModel);
                                    failSetMapForStation3s.put(station.getStationNo(),partModelSetFailForStation3s);
                                }
                                i++;
                            }

                        }else {
                            log.debug(logService.formatMap("【预规划工件】part是空", station.getStationNoL1(), null,null));
                        }

                    }

                    if (palletPostStackPartsTemp.isEmpty()){
                        //针对于托盘bean 遍历后发现没有能够规划成功的工件
                        //如果是满垛规划同工件型号或者未满垛失败则该托盘移动到 同工件流向列表 所有同型号工件都尝试规划都未成功
                        if (planCategoryFlag == 2 || 1 == planCategoryFlag) {
                            if (planCategoryFlag == 2 ){
//                                synchronized (partModelAndFullStackedPallets){
//
//                                }
                                partModelAndFullStackedPallets.remove(partModelAndPallets);
                            }
                            if (planCategoryFlag == 1){
//                                synchronized (partModelAndNotFullStackedPallets){
//                                    partModelAndNotFullStackedPallets.remove(partModelAndPallets);
//                                }
                                partModelAndNotFullStackedPallets.remove(partModelAndPallets);
                            }
                        }
                        if (planCategoryFlag == 3) {
                            partModelAndSamePartFlowStackedPallets.remove(partModelAndPallets);
                            List<String> palletNosTemp = partModelAndPallets.getPalletNos();
                            PartModelAndPallets modelAndPallets = new PartModelAndPallets();
                            modelAndPallets.setPartModel(partModelAndPallets.getPartModel());
                            List<String> arrayList = new ArrayList<>();
                            palletNosTemp.forEach(
                                    (palletNo) -> {
                                        if (samePartFlowPallet.contains(palletNo)) {
                                            arrayList.add(palletNo);
                                        }
                                    }
                            );
                            modelAndPallets.setPalletNos(arrayList);
                            if (arrayList.size()>0){
                                partModelAndSamePartFlowStackedPallets.add(modelAndPallets);
                            }
                        }
                    }

                    if (stationTemp.get() !=null){
                        //根据当前机器人 重新排序 三级分拣工位列表
                        Station stationSort = stationTemp.get();
                        //根据 stationSort 重新排序 sortingStation3s列表，让stationSort 的下一个工位 在列表的最后一位 依次排开
                        ArrayList<Station> sortStationH = new ArrayList<>();//当前元素后
                        ArrayList<Station> sortStationQ= new ArrayList<>();//当前元素前
                        //倒叙for  i遍历
                        //记录角标
                        int index = 0;
                        for (int i = 0; i< sortingStation3s.size(); i++) {
                            if (sortingStation3s.get(i).getId().equals(stationSort.getId())){
                                index = i;
                                break;
                            }
                        }
                        for (int i = 0; i< sortingStation3s.size(); i++) {
                            if (i>=index){
                                sortStationH.add(sortingStation3s.get(i));
                            }else {
                                sortStationQ.add(sortingStation3s.get(i));
                            }
                        }
                        //sortStationQ 这个列表的元素倒叙后，再拼接sortStationH列表的元素，就是排序后的列表
                        sortingStation3s.clear();
                        sortingStation3s.addAll(sortStationH);
                        sortingStation3s.addAll(sortStationQ);

                    }

                }

                planCount.set(planCount.get() + 1);
                //①　如果不是第一次循环并且变量“当次规划成功工件数量”为0，退出无限循环，结束规划，返回“规划成功工件总数量”。（第一次循环时变量“当次规划成功工件数量”为-1）。
            } while (planCount.get() == 0 || planSuccessNum.get() != 0);

            return palletPostStackParts;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }


    public void sortSet(TreeSet<PartModelAndPallets> newSet, TreeSet<PartModelAndPallets> sortSet,TreeSet<PartModelAndPallets> removeSet){
        //sortSet set集合 添加newSet中的内容  移除removeSet
        sortSet.removeAll(removeSet);
        sortSet.addAll(newSet);
    }
    public void updateNewSet(TreeSet<PartModelAndPallets> newSet,String partModel,List<String> palletNos){
        PartModelAndPallets partModelAndPallets = new PartModelAndPallets(partModel,palletNos);
        newSet.add(partModelAndPallets);
    }
}
