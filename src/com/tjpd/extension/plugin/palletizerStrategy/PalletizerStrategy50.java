package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSON;
import com.google.common.base.Predicate;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy10;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartModelAndPallets;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartModelFlowSizeTypeQty;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;


/**
 * 按需分拣50的码盘策略调用类
 * 按工件流向码盘：一个托盘只能码放一种工件流向的工件，按摞码。
 */
@Service
public class PalletizerStrategy50{
    private final static Logger log = LoggerFactory.getLogger(PalletizerStrategy.class);

    private LogService logService = new LogService();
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
    private SortingStrategy10 sortingStrategy10;


    /**
     * 6.2.1.规划需分拣工件的托盘位置
     * @param requestId 请求id（必填）
     * @param station2 分拣停靠位实体（必填）
     * @param partsOfSortingStation3List 三级分拣工位需分拣工件列表（必填）
     * @param palletBasic 托盘基础信息（托盘就位或回退时不能为空）
     * @param enabledStation3 已托盘所属三级工位列表
     * @return
     */
    public List<PalletPostStackPart> planPalletPositionOfSortingParts(
            String requestId,
            Station station2,
            List<PartsOfStation3> partsOfSortingStation3List,
            PalletBasic palletBasic, List<Station>  enabledStation3,String request_log_id){
        //TODO:待实现
        //(1)定义变量“托盘已码放工件信息实体列表”List<PalletPostStackPart> PalletPostStackParts。
        List<PalletPostStackPart> palletPostStackParts = new ArrayList<>();
        //(2)定义变量“标准工件集合”：HashMap<String partModel, StandardParts  standardPart> standardPartsMap  = new...。
        HashMap<String , StandardParts > standardPartsMap  = new HashMap<>();
        //(3)在try代码块中执行以下步骤（除了最后一步）。
        try {
            //(4)如果入参“分拣停靠位实体”为空，记录错误日志，返回“规划成功工件总数量”为0，结束规划。
            if (station2 == null){
                //TODO 记录日志
                return palletPostStackParts;
            }
            //(5)如果入参“分拣停靠位下三级分拣工位需分拣工件列表”为空，返回“规划成功工件总数量”为0，结束规划。
            if (partsOfSortingStation3List == null||partsOfSortingStation3List.isEmpty()){
                //TODO 记录日志
                return palletPostStackParts;
            }
            //(6)取得“停靠位下三级工位列表”List<Station> station3s。
            // 根据入参
            //      “分拣停靠位实体”的“分拣停靠位工位编号”属性和
            //    入参
            //    “分拣停靠位下三级分拣工位需分拣工件列表”
            //    调用“获取停靠位下三级工位列表”方法。
            List<Station> station3s = sortingStrategy10.getSortingStation3sOfSortingStation2(station2.getStationNo(),partsOfSortingStation3List);
            //(7)取得分拣停靠位对应“已启用的三级码盘工位列表”List<Station> enabledStackStation3s。
            // 如果未提供入参“已启用的三级码盘工位列表”，
            // 根据“停靠位下三级工位列表”调用“获取分拣停靠位对应已启用三级码盘工位列表”方法。
            if (enabledStation3 == null||enabledStation3.isEmpty()) {
                enabledStation3 = sortingStrategy10.getEnabledStackStation3OfSortingStation2(station3s);
            }
            //(8)取得“分拣停靠位下需分拣工件型号列表”List<PartModelFlowSizeTypeQty> partModels，
            // 列表按工件型号的工件数量倒序排序。
            // 根据“分拣停靠位下三级分拣工位需分拣工件列表”调用“获取分拣停靠位下需分拣工件型号列表”方法。
            List<PartModelFlowSizeTypeQty> partModels  = sortingStrategy10.getPartModelsOfSortingStation2(partsOfSortingStation3List);
            //(9)取得工件型号未满垛&已满垛&相同工件流向&工件型号不存在非空托盘&空托盘有序列表。
            //①　定义并实例化变量“工件型号未满垛所在托盘有序列表”：
            TreeSet<PartModelAndPallets> partModelAndStackedNotfullPallets = new TreeSet<PartModelAndPallets>();
            //②　定义并实例化变量“工件型号已满垛所在托盘有序列表”：
            TreeSet<PartModelAndPallets> partModelAndStackedfullPallets = new TreeSet<PartModelAndPallets>();
            //③　定义并实例化变量“工件型号已码放相同工件流向托盘有序列表”：
            TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets = new TreeSet<PartModelAndPallets>();
            //④　定义并实例化变量“空托盘有序列表”：
            TreeSet<PartModelAndPallets> emptyPallets = new TreeSet<PartModelAndPallets>();
            //④　定义并实例化变量“工件型号不存在非空托盘有序列表”：
             TreeSet<PartModelAndPallets> partModelNonexistentStackedPallets = new TreeSet<PartModelAndPallets>();

            //(10)根据
            // “分拣停靠位下需分拣工件型号列表”、
            // “已启用的三级码盘工位列表”、
            // “托盘基础信息（此处传入null）”、
            // “工件型号未满垛所在托盘有序列表”（既是入参也是返回值）、
            // “工件型号已满垛所在托盘有序列表”（既是入参也是返回值）、
            // “工件型号已码放相同工件流向托盘有序列表”（既是入参也是返回值）、
            //“工件型号不存在非空托盘有序列表”（既是入参也是返回值）
            // “空托盘有序列表”（既是入参也是返回值）
            // 调用“获取工件型号未满垛&已满垛&相同工件流向&空托盘有序列表”方法。
            sortingStrategy10.getPartModelAndOrderedPalletList(
                    partModels,
                    enabledStation3,
                    null,
                    partModelAndStackedNotfullPallets,
                    partModelAndStackedfullPallets,
                    partModelAndSamePartFlowStackedPallets,
                    partModelNonexistentStackedPallets,
                    emptyPallets,null);
            //对于 partModelAndStackedfullPallets和partModelAndSamePartFlowStackedPallets的列表 针对 对象中相同的palletNo去重
//            partModelAndSamePartFlowStackedPallets = changePallets(partModelAndSamePartFlowStackedPallets);
//            partModelAndStackedfullPallets = changePallets(partModelAndStackedfullPallets);
            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
            map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
            map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
            map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
            map.put("emptyPallets",emptyPallets);
            log.debug(logService.formatMap("【预规划工件】获取初始工件托盘列表", station2.getStationNoL1(), JSON.toJSONString(map),null));

            //按需分拣时同工件流向的列表 根据规划是生成 不在使用该方法返回的列表（因为含义不一致）
            //(11)取得“分拣停靠位下单抓三级分拣工位列表”
            // List<Station> sortingStation3sOfSingleGrab。
            // 如果“分拣停靠位实体”的“一级工位类型”属性为“1101机器人分拣到运动传送带 或 1102机器人分拣到托盘”，
            // 则“停靠位下三级工位列表”即为“分拣停靠位下单抓三级分拣工位列表”。
            // 否则根据“停靠位下三级工位列表”调用“获取分拣停靠位下单抓三级分拣工位列表”方法。
            List<Station> sortingStation3sOfSingleGrab;
            int stationType = station2.getStationTypeL1();
            if (stationType == 1101 || stationType ==1102){
                sortingStation3sOfSingleGrab = new ArrayList<>(station3s);
            }else {
                sortingStation3sOfSingleGrab = sortingStrategy10.getStation3sOfSingleGrab(station3s);
            }
            //(12)取得“分拣停靠位下双抓三级分拣工位列表”
            // List<Station> sortingStation3sOfDoubleGrab。
            // 如果“分拣停靠位实体”的“一级工位类型”属性为“1101机器人分拣到运动传送带 或 1102机器人分拣到托盘”，
            // 则“分拣停靠位下双抓三级分拣工位列表”为空。
            // 否则根据“停靠位下三级工位列表”调用“获取分拣停靠位下双抓三级分拣工位列表”方法。
            List<Station> sortingStation3sOfDoubleGrab = new ArrayList<>();
            if (stationType == 1101 || stationType ==1102){
            }else {
                sortingStation3sOfDoubleGrab = sortingStrategy10.getStation3sOfDoubleGrab(station3s);
            }
            //(13)优先规划双抓三级分拣工位需分拣工件的托盘位置。如果“分拣停靠位下双抓三级分拣工位列表”不为空：
            if (!sortingStation3sOfDoubleGrab.isEmpty()){
               while (true){
                   int i = 0;
                   //①　规划工件型号未满垛的需分拣工件到相应托盘
                   //A.根据
                   // “请求Id”
                   // “单抓或双抓标识（此处传入数值2）”、
                   // “按需分拣规划分类（此处传入数值1）”、
                   // “分拣停靠位下三级分拣工位需分拣工件列表”、
                   // “分拣停靠位下双抓三级分拣工位列表”、
                   // “工件型号未满垛所在托盘有序列表”、
                   // “工件型号已满垛所在托盘有序列表”、
                   // “工件型号已码放相同工件流向托盘有序列表”、
                   // “空托盘有序列表”、
                   // “标准工件集合”，
                   // 调用“具体规划需分拣工件的托盘位置”方法。
                   List<PalletPostStackPart> palletPostStackParts1 = sortingStrategy10.specificPlanPalletPositionOfSortingParts(requestId,2, 1, partsOfSortingStation3List, sortingStation3sOfDoubleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
                   //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
                   palletPostStackParts.addAll(palletPostStackParts1);
                   i = i+palletPostStackParts1.size();

                   map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
                   map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
                   map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
                   map.put("emptyPallets",emptyPallets);
                   log.debug(logService.formatMap("【预规划工件】工件型号未满垛所在托盘有序列表规划工件后列表变化", station2.getStationNoL1(), JSON.toJSONString(map),null));

                   if (i!=0 &&!partModelAndStackedNotfullPallets.isEmpty()){
                       continue;
                   }
                   //②　规划工件型号已满垛的需分拣工件到相应托盘。
                   //A.根据
                   // “请求Id”
                   // “单抓或双抓标识（此处传入数值2）”、
                   // “按需分拣规划分类（此处传入数值2）”、
                   // “分拣停靠位下三级分拣工位需分拣工件列表”、
                   // “分拣停靠位下双抓三级分拣工位列表”、
                   // “工件型号未满垛所在托盘有序列表”、
                   // “工件型号已满垛所在托盘有序列表”、
                   // “工件型号已码放相同工件流向托盘有序列表”、
                   // “空托盘有序列表”、
                   // “标准工件集合”，
                   // 调用“具体规划需分拣工件的托盘位置”方法。
//                   partModelAndStackedfullPallets = changePallets(partModelAndStackedfullPallets);
                   List<PalletPostStackPart> palletPostStackParts2 = sortingStrategy10.specificPlanPalletPositionOfSortingParts(requestId,2, 2, partsOfSortingStation3List, sortingStation3sOfDoubleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
                   //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
                   palletPostStackParts.addAll(palletPostStackParts2);
                   map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
                   map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
                   map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
                   map.put("emptyPallets",emptyPallets);
                   log.debug(logService.formatMap("【预规划工件】规划工件型号已满垛的需分拣工件到相应托盘后列表变化", station2.getStationNoL1(), JSON.toJSONString(map),null));

                   i = i+palletPostStackParts2.size();
                   if (i!=0 &&!partModelAndStackedNotfullPallets.isEmpty()){
                       continue;
                   }
                   //③　规划工件型号已码放相同工件流向的需分拣工件到相应托盘。
                   //A.根据
                   // “请求Id”
                   // “单抓或双抓标识（此处传入数值2）”、
                   // “按需分拣规划分类（此处传入数值3）”、
                   // “分拣停靠位下三级分拣工位需分拣工件列表”、
                   // “分拣停靠位下双抓三级分拣工位列表”、
                   // “工件型号未满垛所在托盘有序列表”、
                   // “工件型号已满垛所在托盘有序列表”、
                   // “工件型号已码放相同工件流向托盘有序列表”、
                   // “空托盘有序列表”、
                   // “标准工件集合”，
                   // 调用“具体规划需分拣工件的托盘位置”方法。
//                   partModelAndSamePartFlowStackedPallets = changePallets(partModelAndSamePartFlowStackedPallets);
                   List<PalletPostStackPart> palletPostStackParts3 = sortingStrategy10.specificPlanPalletPositionOfSortingParts(requestId,2, 3, partsOfSortingStation3List, sortingStation3sOfDoubleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
                   //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
                   palletPostStackParts.addAll(palletPostStackParts3);
                   map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
                   map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
                   map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
                   map.put("emptyPallets",emptyPallets);
                   log.debug(logService.formatMap("【预规划工件】规划工件型号已码放相同工件流向的需分拣工件到相应托盘后列表变化", station2.getStationNoL1(), JSON.toJSONString(map),null));

                   i = i+palletPostStackParts3.size();
                   if (i!=0 &&(!partModelAndStackedNotfullPallets.isEmpty()||!partModelAndStackedfullPallets.isEmpty())){
                       continue;
                   }
                   //④　规划剩余型号数量多的需分拣工件到空托盘
                   //A.根据
                   // “请求Id”
                   // “单抓或双抓标识（此处传入数值2）”、
                   // “按需分拣规划分类（此处传入数值4）”、
                   // “分拣停靠位下三级分拣工位需分拣工件列表”、
                   // “分拣停靠位下双抓三级分拣工位列表”、
                   // “工件型号未满垛所在托盘有序列表”、
                   // “标准工件集合”、
                   // “工件型号已满垛所在托盘有序列表”、
                   // “工件型号已码放相同工件流向托盘有序列表”、
                   // “空托盘有序列表”、
                   // “标准工件集合”，
                   // 调用“具体规划需分拣工件的托盘位置”方法。
                   List<PalletPostStackPart> palletPostStackParts4 = sortingStrategy10.specificPlanPalletPositionOfSortingParts(requestId,2, 4, partsOfSortingStation3List, sortingStation3sOfDoubleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
                   //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
                   map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
                   map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
                   map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
                   map.put("emptyPallets",emptyPallets);
                   log.debug(logService.formatMap("【预规划工件】规划剩余型号数量多的需分拣工件到空托盘后列表变化", station2.getStationNoL1(), JSON.toJSONString(map),null));

                   i = i+ palletPostStackParts4.size();
                   palletPostStackParts.addAll(palletPostStackParts4);
                   if (i!=0 &&(!partModelAndStackedNotfullPallets.isEmpty()||!partModelAndStackedfullPallets.isEmpty()||!partModelAndSamePartFlowStackedPallets.isEmpty()||!emptyPallets.isEmpty())){
                       continue;
                   }
                   if (i==0){
                       break;
                   }

               }
            }
            while (true){
                int i = 0;
                //(14)规划单抓三级分拣工位需分拣工件的托盘位置。如果“分拣停靠位下单抓三级分拣工位列表”不为空：
                //①　规划工件型号未满垛的需分拣工件到相应托盘
                //A.根据“请求Id”、“单抓或双抓标识（此处传入数值1）”、“按需分拣规划分类（此处传入数值1）”、“分拣停靠位下三级分拣工位需分拣工件列表”、“分拣停靠位下单抓三级分拣工位列表”、“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“空托盘有序列表”、“标准工件集合”，调用“具体规划需分拣工件的托盘位置”方法。
                List<PalletPostStackPart> palletPostStackParts1=sortingStrategy10.specificPlanPalletPositionOfSortingParts(requestId,1, 1, partsOfSortingStation3List, sortingStation3sOfSingleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
                //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
                palletPostStackParts.addAll(palletPostStackParts1);
                i = i+palletPostStackParts1.size();
                map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
                map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
                map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
                map.put("emptyPallets",emptyPallets);
                log.debug(logService.formatMap("【预规划工件】工件型号未满垛所在托盘有序列表规划工件后列表变化",station2.getStationNoL1(), JSON.toJSONString(map),null));

                if (palletPostStackParts1.size()!=0 &&!partModelAndStackedNotfullPallets.isEmpty()){
                    continue;
                }

//                partModelAndStackedfullPallets = changePallets(partModelAndStackedfullPallets);
                //②　规划工件型号已满垛的需分拣工件到相应托盘。
                //A.根据“请求Id”、“单抓或双抓标识（此处传入数值1）”、“按需分拣规划分类（此处传入数值2）”、“分拣停靠位下三级分拣工位需分拣工件列表”、“分拣停靠位下单抓三级分拣工位列表”、“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“空托盘有序列表”、“标准工件集合”，调用“具体规划需分拣工件的托盘位置”方法。
                List<PalletPostStackPart> palletPostStackParts2=sortingStrategy10.specificPlanPalletPositionOfSortingParts(requestId,1, 2, partsOfSortingStation3List, sortingStation3sOfSingleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
                //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
                palletPostStackParts.addAll(palletPostStackParts2);
                map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
                map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
                map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
                map.put("emptyPallets",emptyPallets);
                log.debug(logService.formatMap("【预规划工件】规划工件型号已满垛的需分拣工件到相应托盘后列表变化", station2.getStationNoL1(), JSON.toJSONString(map),null));

                i = i+palletPostStackParts2.size();
                if (palletPostStackParts2.size()!=0 &&!partModelAndStackedNotfullPallets.isEmpty()){
                    continue;
                }


//                partModelAndSamePartFlowStackedPallets = changePallets(partModelAndSamePartFlowStackedPallets);
                //③　规划工件型号已码放相同工件流向的需分拣工件到相应托盘。
                //A.根据“请求Id”、“单抓或双抓标识（此处传入数值1）”、“按需分拣规划分类（此处传入数值3）”、“分拣停靠位下三级分拣工位需分拣工件列表”、“分拣停靠位下单抓三级分拣工位列表”、“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“空托盘有序列表”、“标准工件集合”，调用“具体规划需分拣工件的托盘位置”方法。
                List<PalletPostStackPart> palletPostStackParts3=sortingStrategy10.specificPlanPalletPositionOfSortingParts(requestId,1, 3, partsOfSortingStation3List, sortingStation3sOfSingleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
                //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。

                palletPostStackParts.addAll(palletPostStackParts3);
                i = i+palletPostStackParts3.size();
                map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
                map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
                map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
                map.put("emptyPallets",emptyPallets);
                log.debug(logService.formatMap("【预规划工件】规划工件型号已码放相同工件流向的需分拣工件到相应托盘后列表变化", station2.getStationNoL1(), JSON.toJSONString(map),null));

                if (palletPostStackParts3.size()!=0 &&(!partModelAndStackedNotfullPallets.isEmpty()||!partModelAndStackedfullPallets.isEmpty())){
                    continue;
                }

                //④　规划剩余型号数量多的需分拣工件到空托盘
                //A.根据“请求Id”、“单抓或双抓标识（此处传入数值1）”、“按需分拣规划分类（此处传入数值4）”、“分拣停靠位下三级分拣工位需分拣工件列表”、“分拣停靠位下单抓三级分拣工位列表”、“工件型号未满垛所在托盘有序列表”、“工件型号已满垛所在托盘有序列表”、“工件型号已码放相同工件流向托盘有序列表”、“空托盘有序列表”、“标准工件集合”，调用“具体规划需分拣工件的托盘位置”方法。
                List<PalletPostStackPart> palletPostStackParts4=sortingStrategy10.specificPlanPalletPositionOfSortingParts(requestId,1, 4, partsOfSortingStation3List, sortingStation3sOfSingleGrab, partModelAndStackedNotfullPallets, partModelAndStackedfullPallets, partModelAndSamePartFlowStackedPallets, emptyPallets, standardPartsMap,request_log_id);
                //C.如果上一步调用方法的返回列表不为空，则添加到变量“托盘已码放工件信息实体列表”中。
                i = i+ palletPostStackParts4.size();
                palletPostStackParts.addAll(palletPostStackParts4);
                map.put("partModelAndStackedNotfullPallets",partModelAndStackedNotfullPallets);
                map.put("partModelAndStackedfullPallets",partModelAndStackedfullPallets);
                map.put("partModelAndSamePartFlowStackedPallets",partModelAndSamePartFlowStackedPallets);
                map.put("emptyPallets",emptyPallets);
                log.debug(logService.formatMap("【预规划工件】规划剩余型号数量多的需分拣工件到空托盘后列表变化", station2.getStationNoL1(), JSON.toJSONString(map),null));
                if (palletPostStackParts4.size()!=0 &&(!partModelAndStackedNotfullPallets.isEmpty()||!partModelAndStackedfullPallets.isEmpty()||!partModelAndSamePartFlowStackedPallets.isEmpty()||!emptyPallets.isEmpty())){
                    continue;
                }
                if (i==0){
                    break;
                }

            }
            //(16)返回变量“托盘已码放工件信息实体列表”。
            return palletPostStackParts;
        }catch (Exception e){
            e.printStackTrace();
        }finally {
            standardPartsMap.clear();
        }
        //在finally代码块中将“标准工件集合”清空。
        return palletPostStackParts;
    }

    /**
     * 6.2.1.4.获取工件型号未满垛&已满垛&相同工件流向&空托盘有序列表
     * @param partModels 分拣停靠位下需分拣工件型号列表
     * @param enabledStackStation3 已启用的三级码盘工位列表
     * @param palletBasic 托盘基础信息
     * @param partModelAndStackedNotfullPallets 工件型号未满垛所在托盘有序列表
     * @param partModelAndStackedfullPallets 工件型号已满垛所在托盘有序列表
     * @param partModelAndSamePartFlowStackedPallets 工件型号已码放相同工件流向托盘有序列表
     * @param partModelNonexistentStackedPallets 空托盘有序列表
     * @param emptyPallets 空托盘有序列表
     */
//    public void getPartModelAndOrderedPalletList(
//            List<PartModelFlowSizeTypeQty> partModels,
//            List<Station> enabledStackStation3,
//            PalletBasic palletBasic,
//            TreeSet<PartModelAndPallets> partModelAndStackedNotfullPallets,
//            TreeSet<PartModelAndPallets> partModelAndStackedfullPallets,
//            TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets,
//            TreeSet<PartModelAndPallets> partModelNonexistentStackedPallets,
//            TreeSet<PartModelAndPallets> emptyPallets) {
//        //(1)定义并实例化变量“空托盘编号列表”
//        List<String> emptyPalletNos = new ArrayList<String>();
//        //(2)如果提供了入参
//        // “托盘基础信息实体”并且该托盘为空托盘【“托盘基础信息实体”的“（就绪）状态”为1已就绪、“是否已预码放”为0否】：
//        //将“托盘基础信息实体”的“托盘编号”属性值添加到变量“空托盘编号列表”emptyPalletNos 中。
//        // 将“工件型号”（null）和变量“空托盘编号列表”emptyPalletNos
//        // 组装成PartModelAndPallets对象，添加到入参“空托盘有序列表”中。结束处理，返回。
//        if (palletBasic!=null){
//            int palletBasicStatus = palletBasic.getStatus();
//            int is_pre_palletized = palletBasic.getIs_pre_palletized();
//            if (palletBasicStatus==1&&is_pre_palletized==0){
//                PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
//
//                String pallet_no = palletBasic.getPallet_no();
//                ArrayList<String> arrayList = new ArrayList<>();
//                arrayList.add(pallet_no);
//                partModelAndPallets.setPalletNos(arrayList);
//                emptyPallets.add(partModelAndPallets);
//            }
//        }
//        //(3)组织查询SQL语句。
//        //①　如果提供了入参“托盘基础信息实体”：
//        //通过“托盘基础信息表ID”字段，“托盘基础信息表”左外连接“托盘已码放工件信息表”。
//        //查询项包括（去重distinct）：
//        // “托盘基础信息表”的“托盘编号”、“工件流向”、“可放置工件尺寸类型”、“是否已预码放”和“托盘已码放工件信息表”的“放置工件型号”、“是否预码满”、“预码放工件数量”字段。
//        //查询条件为：“托盘基础信息表”的“id”为入参“托盘基础信息实体”的id属性值、“状态”为已就绪、“是否已满”为否，“托盘已码放工件信息表”的“放置工件型号”在入参“停靠位需分拣工件型号列表”范围内。
//        //排序规则为：按“托盘已码放工件信息表”的“放置工件型号”正序、“是否预码满”正序、“预码放工件数量”倒序。
//
//        //②　如果未提供入参“托盘基础信息实体”：
//        //“工位托盘关系表”内连接“托盘基础信息表”（通过“托盘位置ID”），然后左连接“托盘已码放工件信息表”（通过“托盘基础信息表ID”） 。
//        //查询项包括（去重distinct）：“托盘基础信息表”的“托盘编号”、“工件流向”、“可放置工件尺寸类型”、“是否已预码放”和“托盘已码放工件信息表”的“放置工件型号”、“是否预码满”、“预码放工件数量”字段。
//        //查询条件为：工位托盘关系表的“三级工位ID”在入参“已启用的三级码盘工位列表”的工位编号范围内、“状态”为已启用，“托盘基础信息表”的“状态”为已就绪、“是否已满”为否，“托盘已码放工件信息表”的“放置工件型号”在入参“停靠位需分拣工件型号列表”范围内。
//        //排序规则为：按“托盘已码放工件信息表”的“放置工件型号”正序、“是否预码满”正序、“预码放工件数量”倒序。
//        List<Map<String,Object>> data =  palletBasicService.getPartModelAndFourOrderedPalletListInfo(palletBasic,partModels,enabledStackStation3);
//
//        if (!data.isEmpty()){
//            //(4)执行查询SQL语句，取得查询结果列表。如果查询结果列表不为空，定义如下变量：
//            //①　定义变量“上一个未满垛工件型号”
//            String lastNotFullPartModel = "";
//            //②　定义变量“当前未满垛所在托盘编号列表”
//            List<String> curNotFullPalletNos = new ArrayList<String> ();
//            //③　定义变量“工件型号未满垛托盘集合”：HashSet<String//工件型号+ 托盘编号> partModelNotFullPalletNosSet = null;
//            HashSet<String> partModelNotFullPalletNosSet = new HashSet<String>();
//            //④　定义变量“上一个已满垛工件型号”
//            String lastFullPartModel = "";
//            //⑤　定义变量“当前已满垛所在托盘编号列表”
//            List<String> curFullPalletNos = new ArrayList<>();
//            //⑥　定义并实例化变量“托盘已码放工件型号列表”
//            // Map<String palletNo//托盘编号, PalletBasic palletBasic//托盘基础信息实体>
//            // palletStackedPartModels= new HashMap<String, PalletBasic>();
//            Map<String,PalletBasic> palletStackedPartModels= new HashMap<String, PalletBasic>();
//            //【托盘基础信息实体PalletBasic中需增加“工件型号集合”属性HashSet<String> partModels，该属性不映射到数据库】
//            //⑦　定义变量“托盘基础信息实体列表”
//            List<PalletBasic> palletBasics = null;
//            //(5)遍历查询结果列表，对于每一条记录：
//            for (Map<String,Object> map:data) {
//                //①　向入参“工件型号未满垛所在托盘有序列表”添加数据。
//                // 如果当前记录的“是否已预码放”为1是、“放置工件型号”不为空、“是否预码满”为0否：
//                String is_pre_palletized = StringUtils.getStringValue(map.get("is_pre_palletized"));
//                String part_model = StringUtils.getStringValue(map.get("part_model"));
//                String is_pre_full = StringUtils.getStringValue(map.get("is_pre_full"));
//                String pallet_no = StringUtils.getStringValue(map.get("pallet_no"));
//                String partFlow = StringUtils.getStringValue(map.get("part_flow"));
//                String part_types = StringUtils.getStringValue(map.get("part_types"));
//                String pallet_part_model = part_model + "," + pallet_no;
//                if ("1".equals(is_pre_palletized)&&StringUtils.isNotEmpty(part_model)&&"0".equals(is_pre_full)){
//                    //A.如果当前记录的“放置工件型号”与“上一个未满垛工件型号”不同：
//                    if (!part_model.equals(lastNotFullPartModel)){
//                        //a.实例化“当前未满垛所在托盘编号列表”：curNotFullPalletNos = new ArrayList<String> () ;
//                        //b.实例化“工件型号未满垛托盘集合”：
//                        // partModelNotFullPalletNosSet = new HashSet<String//工件型号+“,”+托盘编号>();
//                        //c.将当前记录的“放置工件型号”属性和“当前未满垛所在托盘编号列表”curNotFullPalletNos
//                        // 组装成Bean对象PartModelAndPallets添加到入参
//                        // “工件型号未满垛所在托盘有序列表”TreeSet<PartModelAndPallets>中。
//                        PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
//                        partModelAndPallets.setPartModel(part_model);
//                        partModelAndPallets.setPalletNos(curNotFullPalletNos);
//                        partModelAndStackedNotfullPallets.add(partModelAndPallets);
//                        //B.如果“当前未满垛所在托盘编号列表”
//                        // List<String> curNotFullPalletNos中不包含当前记录的“托盘编号”，则添加到该列表中。
//                        if (!curNotFullPalletNos.contains(pallet_no)){
//                            curNotFullPalletNos.add(pallet_no);
//                        }
//                        //C.将当前记录的“放置工件型号”+“,”+“托盘编号”拼接后添加到变量“工件型号未满垛托盘集合”HashSet<String>。
////                        String pallet_part_model = part_model + "," + pallet_no;
//                        partModelNotFullPalletNosSet.add(pallet_part_model);
//                        //D.更新“上一个未满垛工件型号”为当前记录的“放置工件型号”。
//                        lastNotFullPartModel = part_model;
//                    }
//                }
//                //②　向入参“工件型号已满垛所在托盘有序列表”中添加数据。
//                // 如果当前记录的“是否已预码放”为1是、“放置工件型号”不为空、
//                // “是否预码满”为1是，
//                // 并且当前记录的“放置工件型号”+“,”+“托盘编号”拼接后的值在“工件型号未满垛托盘集合”中不存在：
//                if ("1".equals(is_pre_palletized)&&"1".equals(is_pre_full)&&!partModelNotFullPalletNosSet.contains(pallet_part_model)){
//                    //A.如果当前记录的“放置工件型号”与“上一个已满垛工件型号”不同：
//                    if (!part_model.equals(lastFullPartModel)){
//                        //a.实例化“当前已满垛所在托盘编号列表”：curFullPalletNos = new ArrayList<String> () ;
//                        //b.将当前记录的“放置工件型号”属性和“当前已满垛所在托盘编号列表”curFullPalletNos
//                        // 组装成Bean对象PartModelAndPallets添加到入参“工件型号已满垛所在托盘有序列表”TreeSet<PartModelAndPallets>中。
//                        PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
//                        partModelAndPallets.setPartModel(part_model);
//                        partModelAndPallets.setPalletNos(curFullPalletNos);
//                        partModelAndStackedNotfullPallets.add(partModelAndPallets);
//                        //B.如果“当前已满垛所在托盘编号列表”List<String> curFullPalletNos中不包含当前记录的“托盘编号”，则添加到该列表中。
//                        if (!curFullPalletNos.contains(pallet_no)){
//                            curFullPalletNos.add(pallet_no);
//                        }
//                        //C.更新“上一个已满垛工件型号”为当前记录的“放置工件型号”。
//                        lastFullPartModel = part_model;
//                    }
//                }
//
//                //③　更新“托盘已码放工件型号列表”数据
//                // Map<String palletNo, PalletBasic palletBasic > palletStackedPartModels，
//                // 为取得“工件型号已码放相同工件流向托盘有序列表”做准备。
//                // 如果当前记录的“是否已预码放”为1是：
//                if ("1".equals(is_pre_palletized)){
//                    //A.定义变量“临时托盘基础信息”PalletBasic tempPalletBasic = null;
//                    PalletBasic tempPalletBasic = new PalletBasic();
//                    //B.定义变量“临时工件型号集合”HashSet<String> tempPartModels = null;
//                    HashSet<String> tempPartModels = new HashSet<>();
//                    //C.如果变量“托盘已码放工件型号列表”
//                    // Map<String palletNo, PalletBasic palletBasic > palletStackedPartModels的
//                    // key中不包含当前记录的“托盘编号”：
//                    if (!palletStackedPartModels.containsKey(pallet_no)) {
//                        //a.实例化变量“临时托盘基础信息”tempPalletBasic = new PalletBasic()。
//                        //b.实例化变量“临时工件型号集合”HashSet<String> tempPartModels = new HashSet<String>();
//                        //c.将当前记录的“放置工件型号”值放入变量“临时工件型号集合”tempPartModels中。
//                        tempPartModels.add(part_model);
//                        //d.将当前记录的
//                        // “托盘编号”、“工件流向”、“可放置工件尺寸类型”值，
//                        tempPalletBasic.setPallet_no(pallet_no);
//                        tempPalletBasic.setPart_flow(partFlow);
//                        tempPalletBasic.setPart_types(part_types);
//                        // 以及变量“临时工件型号集合”tempPartModels赋值给“临时托盘基础信息”tempPalletBasic 的相应属性。
//                        tempPalletBasic.setTempPartModels(tempPartModels);
//                        //e.将当前记录的“托盘编号”（key）和变量“临时托盘基础信息”（value）
//                        // 放到变量“托盘已码放工件型号列表”palletStackedPartModels中。
//                        palletStackedPartModels.put(pallet_no,tempPalletBasic);
//                    }
//                    //D.如果变量“托盘已码放工件型号列表”
//                    // Map<String palletNo, PalletBasic palletBasic > palletStackedPartModels
//                    // 的key中包含当前记录的“托盘编号”：
//                    if (palletStackedPartModels.containsKey(pallet_no)) {
//                        //a.从变量“托盘已码放工件型号列表”
//                        // 中取得该“托盘编号”对应的“托盘基础信息实体”palletBasic
//                        // ，赋值给变量“临时托盘基础信息”tempPalletBasic 。
//                        PalletBasic basic = palletStackedPartModels.get(pallet_no);
//                        BeanUtils.copyProperties(basic,tempPalletBasic);
//                        //b.从变量“临时托盘基础信息”tempPalletBasic中取得
//                        // “工件型号集合”HashSet<String>赋值给变量“临时工件型号集合”tempPartModels。
//                        HashSet<String> tempPartModels1 = tempPalletBasic.getTempPartModels();
//                        BeanUtils.copyProperties(tempPartModels1,tempPartModels);
//                        //c.如果当前记录的“放置工件型号”值在变量“临时工件型号集合”tempPartModels中不存在，
//                        if (!tempPartModels.contains(part_model)){
//                            // 将该工件型号放入变量“临时工件型号集合”tempPartModels中。
//                            tempPartModels.add(part_model);
//                        }
//                    }
//
//                }
//                if ("0".equals(is_pre_palletized)&&!emptyPalletNos.contains(pallet_no)){
//                    //④　如果当前记录的“是否已预码放”为0否（空托盘）
//                    // 并且“空托盘编号列表”emptyPalletNos中不包含当前记录的“托盘编号”，则将该托盘编号添加到该列表中。
//                    emptyPalletNos.add(pallet_no);
//                }
//            }
//            //(6)向入参“空托盘有序列表”中添加数据
//            //如果“空托盘编号列表”emptyPalletNos不为空，
//            // 将“工件型号”（值为null）和“空托盘编号列表”
//            // 组装成Bean对象PartModelAndPallets添加到入参“空托盘有序列表”TreeSet<PartModelAndPallets>中。
//            if (!emptyPalletNos.isEmpty()) {
//                PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
//                partModelAndPallets.setPalletNos(emptyPalletNos);
//                partModelAndPallets.setPartModel(null);
//                emptyPallets.add(partModelAndPallets);
//            }
//
//            //(7)向入参“工件型号已码放相同工件流向托盘有序列表”中添加数据
//            //如果变量“托盘已码放工件型号列表”Map<String palletNo, PalletBasic palletBasic>不为空，
//            if (!palletStackedPartModels.isEmpty()) {
//                // 取得“托盘基础信息实体列表”：palletBasics = palletStackedPartModels.values()。
//                palletBasics = palletStackedPartModels.values().stream().collect(Collectors.toList());
//                //遍历入参“停靠位需分拣工件型号列表”List<PartModelFlowSizeTypeQty>，
//                List<PalletBasic> finalPalletBasics = palletBasics;
//
//                partModels.forEach(partModelFlowSizeTypeQty -> {
//                    String partFlow = partModelFlowSizeTypeQty.getPartFlow();
//                    String partModel = partModelFlowSizeTypeQty.getPartModel();
//                    int sizeTypeNo = partModelFlowSizeTypeQty.getSizeTypeNo();
//                    // 对于每一个“需分拣工件型号Bean对象”PartModelFlowSizeTypeQty，
//                    // 查找工件流向相同但未码放当前需分拣工件型号的托盘：
//                    //①　定义变量“托盘编号列表”List<String> palletNos = new ArryList<String>()。
//                    //定义变量“工件型号不存在非空托盘编号列表”List<String> partModelNonexistentPalletNos = new ArrayList<String>()。
//                    List<String> partModelNonexistentPalletNos = new ArrayList<String>();
//                    List<String> palletNos = new ArrayList<String>();
//                    //②　遍历“托盘基础信息实体列表”List<PalletBasic> palletBasics，
//                    for (int i = 0; i < finalPalletBasics.size(); i++) {
//                        PalletBasic item = finalPalletBasics.get(i);
//                        // 对于每一个“托盘基础信息实体”palletBasic：
//                        //A.判断工件流向是否相同。
//                        // 如果当前“托盘基础信息实体”palletBasic和
//                        // “需分拣工件型号Bean对象”PartModelFlowSizeTypeQty的“工件流向”属性值不同，
//                        // 继续处理下一个“托盘基础信息实体”palletBasic。
//                        if (partFlow.equals(item.getPart_flow())){
//                            continue;
//                        }
//                        HashSet<String> tempPartModels = palletBasic.getTempPartModels();
//                        //B.判断托盘是否已码放需分拣工件型号。
//                        // 如果当前“托盘基础信息实体”palletBasic的“工件型号集合”属性HashSet<String> partModels
//                        // 中包含当前“需分拣工件型号Bean对象”PartModelFlowSizeTypeQty的“工件型号”属性值，
//                        // 继续处理下一个“托盘基础信息实体”palletBasic。
//                        if (tempPartModels.contains(partModel)){
//                            continue;
//                        }
//                        //C.将当前“托盘基础信息实体”palletBasic的“托盘编号”属性值添加到变量“工件型号不存在非空托盘编号列表”
//                        // partModelNonexistentPalletNos中。
//                        partModelNonexistentPalletNos.add(item.getPallet_no());
//                        //C.判断托盘可放置工件尺寸类型是否包含需分拣工件型号的尺寸类型。
//                        // 如果当前“托盘基础信息实体”palletBasic的“可放置工件尺寸类型”中
//                        // 不包含当前“需分拣工件型号Bean对象”PartModelFlowSizeTypeQty
//                        // 的“工件尺寸类型编号”属性值，继续处理下一个“托盘基础信息实体”palletBasic。
//                        String part_types = item.getPart_types();
//                        if (!part_types.contains(String.valueOf(sizeTypeNo))){
//                            continue;
//                        }
//                        //D.将当前“托盘基础信息实体”palletBasic的“托盘编号”属性值添加到变量“托盘编号列表”palletNos中。
//                        palletNos.add(item.getPallet_no());
//                    }
//
//                    //③　如果变量“托盘编号列表”palletNos不为空，
//                    // 将当前“需分拣工件型号Bean对象”的“工件型号”
//                    // 属性值和变量“托盘编号列表”palletNos组装成Bean对象PartModelAndPallets，
//                    // 然后添加到入参“工件型号已码放相同工件流向托盘有序列表”中。
//                    if (!palletNos.isEmpty()){
//                        PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
//                        partModelAndPallets.setPartModel(partModel);
//                        partModelAndPallets.setPalletNos(palletNos);
//                        partModelAndSamePartFlowStackedPallets.add(partModelAndPallets);
//                    }
//                    //⑤　如果变量“工件型号不存在非空托盘编号列表”
//                    // partModelNonexistentPalletNos不为空，
//                    // 将当前“需分拣工件型号Bean对象”的“工件型号”属性值和变量“工件型号不存在非空托盘编号列表”
//                    // partModelNonexistentPalletNos组装成Bean对象PartModelAndPallets，
//                    // 然后添加到入参“工件型号不存在非空托盘有序列表”中。
//                    if (!partModelNonexistentPalletNos.isEmpty()) {
//                        PartModelAndPallets partModelAndPallets = new PartModelAndPallets();
//                        partModelAndPallets.setPartModel(partModel);
//                        partModelAndPallets.setPalletNos(partModelNonexistentPalletNos);
//                        partModelNonexistentStackedPallets.add(partModelAndPallets);
//                    }
//                });
//            }
//        }
//    }

    /**
//     *6.2.1.2.获取分拣停靠位下需分拣工件型号列表
//     * @param partsOfSortingStation3List 分拣停靠位下三级分拣工位需分拣工件列表
//     * @return
//     */
//    public List<PartModelFlowSizeTypeQty> getPartModelsOfSortingStation2(List<PartsOfStation3> partsOfSortingStation3List) {
//        //(1)定义变量“停靠位下需分拣工件型号列表”
//        List<PartModelFlowSizeTypeQty> partModelFlowSizeTypeQtys = new ArrayList<>();
//
//        //(2)取得“停靠位下需分拣工件型号列表”。
//        // 遍历入参“分拣停靠位下三级分拣工位需分拣工件列表”List<PartsOfSortingStation3>：
//        partsOfSortingStation3List.forEach(item->{
//            //①　取得“当前三级分拣工位需分拣工件列表”PartsOfSortingStation3中“套料图工件列表”List<Part> 。
//            List<Part> parts = item.getParts();
//            //②　遍历当前“工件列表”List<Part>。
//            parts.forEach(part -> {
//                String partModel = part.getPartModel();
//                // 如果当前工件Part的“工件型号”属性值在变量“停靠位需分拣工件型号列表”中不存在，
//                // 将当前工件Part的“工件型号”、“工件流向”、“尺寸类型编号”和“数值1”组装成Bean对象PartModelFlowSizeTypeQty，
//                // 并加入到“停靠位需分拣工件型号列表”中；否则将列表中已存在的PartModelFlowSizeTypeQty对象的qty值加1。
//                for (int i = 0; i < partModelFlowSizeTypeQtys.size(); i++) {
//                    if (partModelFlowSizeTypeQtys.get(i).getPartModel().equals(partModel)) {
//                        PartModelFlowSizeTypeQty remove = partModelFlowSizeTypeQtys.remove(i);
//                        remove.setQty(remove.getQty()+1);
//                        partModelFlowSizeTypeQtys.add(i,remove);
//                    }else {
//                        PartModelFlowSizeTypeQty partModelFlowSizeTypeQty = new PartModelFlowSizeTypeQty();
//                        partModelFlowSizeTypeQty.setPartModel(partModel);
//                        partModelFlowSizeTypeQty.setPartFlow(part.getPartFlow());
//                        partModelFlowSizeTypeQty.setSizeTypeNo(part.getSizeTypeNo());
//                        partModelFlowSizeTypeQty.setQty(1);
//                        partModelFlowSizeTypeQtys.add(partModelFlowSizeTypeQty);
//                        break;
//                    }
//                }
//
//            });
//
//        });
//        //返回变量“停靠位下需分拣工件型号列表”。
//        // 该TreeSet需要重新实现Comparable接口，使bean列表按工件型号的工件数量倒序排序。
//        return partModelFlowSizeTypeQtys.stream().sorted(Comparator.comparing(PartModelFlowSizeTypeQty::getPartModel).reversed().
//                thenComparing(Comparator.comparing(PartModelFlowSizeTypeQty::getQty).reversed())).
//                collect(Collectors.toList());
//    }

//    /**
//     *6.2.1.3.获取分拣停靠位对应已启用三级码盘工位列表
//     * @param station3s 停靠位下三级工位列表
//     * @return
//     */
//    public List<Station> getEnabledStackStation3OfSortingStation2(List<Station> station3s) {
//        //(1)定义变量“分拣停靠位对应已启用三级码盘工位列表”
//        List<Station> stackStation3s = new ArrayList<>();
//        //(2)取得“一级码盘工位编号列表”
////        TreeSet<String stackStationNo1> stackStationNo1s = new TreeSet<>()
//        TreeSet<String > stackStationNo1s = new TreeSet<>();
//        // 遍历入参“停靠位下三级工位列表”，
//        // 将每个“三级分拣工位”的（一级）“码盘工位编号”属性值加入到“一级码盘工位编号列表”中。
//        stackStation3s.forEach(station->{
//            String stackStationNo = station.getStackStationNo();
//            stackStationNo1s.add(stackStationNo);
//        });
//        //(3)如果“一级码盘工位编号列表”为空，返回变量“分拣停靠位对应已启用三级码盘工位列表”（空列表）。
//        if (stackStationNo1s.isEmpty()){
//            return stackStation3s;
//        }
//        //(4)取得“分拣停靠位对应已启用三级码盘工位列表”。
//        // 遍历“一级码盘工位编号列表”，对于每个“一级码盘工位编号”：
//        stackStationNo1s.forEach(stackStation->{
//            //①　取得该一级码盘工位下“码盘停靠位列表”。
//            // 调用云缓存数据接口“返回所有工位配置参数”获取“上级工位ID”等于“一级码盘工位编号”的“码盘工位停靠位列表”。
//            List<Station> stations = casingPartService.cloudStations(null, stackStation, 1);
//            // 如果“码盘停靠位列表”为空，记录警告日志“码盘停靠位未配置或未启用”，继续处理下一个“一级码盘工位编号”。
//            if (stations.isEmpty()){
//                //TODO 记录警告日志“码盘停靠位未配置或未启用”，继续处理下一个“一级码盘工位编号”。
//            }else {
//                //②　遍历该一级码盘工位下“码盘停靠位列表”，
//                stations.forEach(station -> {
//                    // 对于每一个码盘停靠位，
//                    // 调用云缓存数据接口“返回所有工位配置参数”
//                    // 获取
//                    // “上级工位ID”等于当前“码盘停靠位ID”的“三级码盘工位列表”。
//                    List<Station> stationList = casingPartService.cloudStations(null, station.getId(), 3);
//                    // 如果当前码盘停靠位的“三级码盘工位列表”为空，
//                    if (stationList.isEmpty()) {
//                        //TODO // 记录警告日志“三级码盘工位未配置或未启用”，
//                    }else {
//                        // 否则将当前码盘停靠位的“三级码盘工位列表”加入到“分拣停靠位对应已启用三级码盘工位列表”中。
//                        stackStation3s.addAll(stationList);
//                    }
//                });
//            }
//        });
//
//        //返回“分拣停靠位对应已启用三级码盘工位列表”
//        return stackStation3s;
//    }


//    /**
//     *6.2.1.1.具体规划需分拣工件的托盘位置
//     * @param requestId 请求id
//     * @param singleOrDoubleGrabFlag 单抓或双抓标识 可传入值包括：1单抓，2 双抓
//     * @param planCategoryFlag 按需分拣规划分类
//     *                         1：规划工件型号未满垛的需分拣工件到托盘
//     *                         2：规划工件型号已满垛的需分拣工件到托盘。
//     *                         3：规划工件型号已码放相同工件流向的需分拣工件到托盘。
//     *                         4：规划剩余型号数量多的需分拣工件到空托盘。
//     * @param partsOfSortingStation3s 分拣停靠位下三级分拣工位需分拣工件列表
//     *                          分拣停靠位下三级分拣工位需分拣工件列表
//     *                         【Bean：PartsOfSortingStation3，
//     *                         包含属性：String stationNo3//三级分拣工位编号，
//     *                         List<Part> parts //工件列表】
//     * @param station3s 三级分拣工位列表
//     * @param partModelAndNotFullStackedPallets 工件型号未满垛所在托盘有序列表：
//     *                                          【Bean：PartModelAndPallets。包含属性：
//     *                                          String partModel //工件型号,
//     *                                          List<String>  palletNos //托盘编号列表】
//     * @param partModelAndFullStackedPallets 工件型号已满垛所在托盘有序列表
//     * @param partModelAndSamePartFlowStackedPallets 工件型号已码放相同工件流向托盘有序列表
//     * @param emptyPallets 空托盘有序列表
//     * @param standardParts 标准工件集合

//     * @return
//     */
//    public List<PalletPostStackPart> specificPlanPalletPositionOfSortingParts(
//            String requestId,
//            int singleOrDoubleGrabFlag, int planCategoryFlag,
//            List<PartsOfStation3> partsOfSortingStation3s,
//            List<Station> station3s,
//            TreeSet<PartModelAndPallets> partModelAndNotFullStackedPallets,
//            TreeSet<PartModelAndPallets> partModelAndFullStackedPallets,
//            TreeSet<PartModelAndPallets> partModelAndSamePartFlowStackedPallets,
//            TreeSet<PartModelAndPallets> emptyPallets,
//            HashMap<String ,StandardParts> standardParts
//    ){
//        //(1)定义变量“托盘已码放工件信息实体列表”
//        List<PalletPostStackPart> palletPostStackParts = new ArrayList<>();
//        //(2)定义变量“当次规划成功工件数量”
//        AtomicInteger planSuccessNum = new  AtomicInteger();
//        //(3)定义变量“当前托盘有序列表”
//        TreeSet<PartModelAndPallets> partModelAndPalletsSet = new TreeSet<>();
//        //(4)根据入参“按需分拣规划分类”为变量“当前托盘有序列表”赋值。
//        if (1==planCategoryFlag){
//            //如果“按需分拣规划分类”为1，将入参“工件型号未满垛所在托盘有序列表”赋值给变量“当前托盘有序列表”。
//            BeanUtils.copyProperties(partModelAndNotFullStackedPallets,partModelAndPalletsSet);
//        }
//        //如果“按需分拣规划分类”为2，将入参“工件型号已满垛所在托盘有序列表”赋值给变量“当前托盘有序列表”。
//        if (2==planCategoryFlag){
//            BeanUtils.copyProperties(partModelAndFullStackedPallets,partModelAndPalletsSet);
//        }
//        //如果“按需分拣规划分类”为3，将入参“工件型号已码放相同工件流向托盘有序列表”赋值给变量“当前托盘有序列表”。
//        if (3==planCategoryFlag){
//            BeanUtils.copyProperties(partModelAndSamePartFlowStackedPallets,partModelAndPalletsSet);
//        }
//        //如果“按需分拣规划分类”为4，将入参“空托盘有序列表”赋值给变量“当前托盘有序列表”。
//        if (4==planCategoryFlag){
//            BeanUtils.copyProperties(emptyPallets,partModelAndPalletsSet);
//        }
//        //(5)规划需分拣工件的托盘位置。无限循环下面子步骤：
//
//        //①　如果不是第一次循环并且变量“当次规划成功工件数量”为0，
//        // 退出无限循环，结束规划，返回“规划成功工件总数量”。（第一次循环时变量“当次规划成功工件数量”为-1）。
//        do {
//            //②　将“当次规划成功工件数量”设为0。
//            planSuccessNum.set(0);
//            //③　如果“当前托盘有序列表”不为空，
//            // 遍历“当前托盘有序列表”TreeSet<PartModelAndPallets>，对于每一个Bean对象PartModelAndPallets：
//            partModelAndPalletsSet.forEach(partModelAndPallets->{
//                //A.从当前Bean对象PartModelAndPallets中取得“工件型号”和“托盘编号列表”属性值。
//                String partModel = partModelAndPallets.getPartModel();
//                List<String> palletNos = partModelAndPallets.getPalletNos();
//                //B.用索引倒序遍历入参“三级分拣工位列表”，对于每一个“三级分拣工位”：
//                for (int i = station3s.size()-1; i >=0; i--) {
//                    Station station = station3s.get(i);
//                    //a.从入参
//                    // “分拣停靠位下三级分拣工位需分拣工件列表”List<PartsOfSortingStation3>中
//                    // 找到当前“三级分拣工位”对应的“需分拣工件列表”List<Part>。
//                    AtomicReference<List<Part>> partListAtomicReference = new AtomicReference<List<Part>> ();
//                    partsOfSortingStation3s.forEach(partsOfSortingStation3 -> {
//                        String sortingStationNo3 = partsOfSortingStation3.getSortingStationNo3();
//                        if (sortingStationNo3.equals(station.getStationNo())){
//                            partListAtomicReference.set(partsOfSortingStation3.getParts());
//                        }
//                    });
//                    List<Part> partList = partListAtomicReference.get();
//                    //b.用索引正序遍历该“需分拣工件列表”，
//                    Part part  = null;
//                    for (Part partTemp:partList) {
//                        if (planCategoryFlag==4){
//                            // 如果“按需分拣规划分类”为4，
//                            // 找到第一个需分拣工件Part，
//                            part = partTemp;
//                        }else {
//                            if (partModel.equals(partTemp.getPartModel())) {
//                                // 否则找到第一个与当前“工件型号”相同的“需分拣工件”。
//                                part = partTemp;
//                            }
//                        }
//                    }
//                    // 如果找到，执行下一步。
//                    if (part!=null){
//                        //c.取得该“需分拣工件”Part对应的标准工件实体。
//                        // 先从入参“标准工件集合”中获取该需分拣工件型号对应的标准工件实体。
//                        StandardParts standardPart = standardParts.get(partModel);
//                        // 如果没取到，从标准工件表根据该需分拣工件型号查询对应的标准工件实体，
//                        if (standardPart == null){
//                            standardPart = standardPartsService.findByField("part_model",partModel);
//                            // 然后将该标准工件实体添加到入参“标准工件集合”中。
//                            standardParts.put(partModel,standardPart);
//                        }
//                        //d.按索引倒序遍历当前“托盘编号列表”，对于每一个“托盘编号”：
//                        for (int j = palletNos.size()-1; j <= 0; j++) {
//                            //取得“托盘基础信息”。
//                            // 根据该“托盘编号”从“托盘基础信息表”查询“（就绪）状态”为“已就绪”的数据。
//                            String pallet_no = palletNos.get(j);
//                            PalletBasic palletBasic = palletBasicService.findByPalletAndStatus(pallet_no, 1);
//                            //判断托盘的“可放置工件尺寸类型”是否涵盖“需分拣工件”的尺寸类型编号。
//                            String part_types = palletBasic.getPart_types();
//                            int size_type_no = standardPart.getSize_type_no();
//                            if (planCategoryFlag==3||planCategoryFlag==4){
//                                // 如果入参“按需分拣规划分类”的值为3或4，
//                                // 并且“托盘基础信息”的“可放置工件尺寸类型”属性不为空，
//                                // 并且该“需分拣工件”的“尺寸类型编号”不在“可放置工件尺寸类型”范围内，继续处理下一个“托盘编号”。
//                                if (StringUtils.isNotEmpty(part_types) && !part_types.contains(size_type_no+"")) {
//                                    continue;
//                                }
//                            }
//                            //取得“托盘所在三级工位实体”。
//                            Station palletStationL3 = null;
//                            //取得托盘所在“三级工位ID列表”。
//                            // 从“工位托盘关系表”中查询“三级工位ID”（即三级工位编号），
//                            // 查询条件：
//                            // “托盘位置ID”为“托盘基础信息”的“托盘位置ID”属性值、
//                            // “托盘位置状态”为“已启用”，排序规则：按“顺序号”排序。
//                            String pallet_position_id = palletBasic.getPallet_position_id();
//                            List<StationPalletRelation> palletRelations = stationPalletRelationService.findByPallePositionId(pallet_position_id, 1);
//                            //遍历托盘所在“三级工位ID列表”，对每个托盘所在“三级工位ID”：
//                            for (StationPalletRelation stationPalletRelation:palletRelations) {
//                                //根据当前托盘所在“三级工位ID”调用云缓存数据接口“返回一个工位配置参数”，取得当前“托盘所在三级工位实体”。
//                                String stationId = stationPalletRelation.getStationId();
//                                Station palletStationL3Temp = casingPartService.getStationByNo(stationId);
//                                //如果入参“单抓或双抓标识”为“1单抓”、
//                                if (singleOrDoubleGrabFlag == 1){
//                                    // 且当前“托盘所在三级工位实体”的“工位类型”为“3101机器人 或 3201单桁架”、
//                                    //工位类型
//                                    int stationType = palletStationL3Temp.getStationType();
//                                    //码盘工位对应的二级分拣工位编号列表
//                                    String sortingStationNoL2s = palletStationL3Temp.getSortingStationNoL2s();
//                                    //上级工位ID
//                                    String parentId = palletStationL3Temp.getParentId();
//                                    // 且当前“托盘所在三级工位实体”的“码盘工位对应的二级分拣工位编号列表”属性值
//                                    // 包含当前“三级分拣工位”的“上级工位ID”属性值(即二级分拣工位编号)，
//                                    // 则当前“托盘所在三级工位实体”即为要取得的“托盘所在三级工位实体”，结束当前遍历。
//                                    if ((stationType ==3101||stationType==3501||stationType==3502||stationType==3503) && sortingStationNoL2s.contains(parentId)){
//                                        palletStationL3 = palletStationL3Temp;
//                                        break;
//                                    }
//                                }
//                                //如果入参“单抓或双抓标识”为“2双抓”
//                                if (singleOrDoubleGrabFlag == 2){
//                                    // 且当前“托盘所在三级工位实体”的“工位类型”为“3202双桁架”、
//                                    //工位类型
//                                    int stationType = palletStationL3Temp.getStationType();
//                                    //码盘工位对应的二级分拣工位编号列表
//                                    String sortingStationNoL2s = palletStationL3Temp.getSortingStationNoL2s();
//                                    //上级工位ID
//                                    String parentId = palletStationL3Temp.getParentId();
//                                    // 且当前“托盘所在三级工位实体”的“码盘工位对应的二级分拣工位编号列表”属性值
//                                    // 包含当前“三级分拣工位”的“上级工位ID”属性值(即二级分拣工位编号)，
//                                    // 则当前“托盘所在三级工位实体”即为要取得的“托盘所在三级工位实体”，结束当前遍历。
//                                    if ((stationType ==3504 || stationType ==3505 || stationType ==3506) && sortingStationNoL2s.contains(parentId)){
//                                        palletStationL3 = palletStationL3Temp;
//                                        break;
//                                    }
//                                }
//
//
//                            }
//                            //如果没取到“托盘所在三级工位实体”，继续处理下一个“托盘编号”。
//                            if (palletStationL3==null){
//                                continue;
//                            }
//                            //如果入参“按需分拣规划分类”的值为1，
//                            String casingId = part.getCasingId();
//                            CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casingId, part.getSortNumber());
//                            PalletPostStackPart palletPostStackPart= null;
//                            if (planCategoryFlag == 1){
//                                // 调用“返回托盘已有位置”方法进行规划，
////                                Integer partPositionNo = 0;
//                                palletPostStackPart = palletizerStrategy4.getExistingPositionInPallet(standardPart, palletBasic, palletStationL3, casingPart, part.getPalletPreAllocatePartRealtimesId(), false, requestId,null);
//                            }else {
//                                // 否则调用“返回托盘新位置”方法进行规划。
//                                // 方法输入参数值：
//                                // 该“需分拣工件”对应的
//                                // 标准工件和钢板工件实体、
//                                // 托盘基础信息实体、
//                                // 托盘所在三级工位实体、
//                                // 托盘预分配工件实时表ID（需分拣工件中包含该属性）、
//                                // 是否验证可码放（false）。
//                                palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardPart, palletBasic, palletStationL3, casingPart, part.getPalletPreAllocatePartRealtimesId(), false, requestId);
//                            }
//                            //如果规划失败（方法返回值为空或者方法返回值中ID为空）：
//                            if (palletPostStackPart == null || palletPostStackPart.getId() == null) {
//                                //如果入参“按需分拣规划分类”的值为1（规划到未满垛托盘），
//                                // 记录错误日志：“规划需分拣工件到未满垛托盘已有位置失败”。
//                                //TODO
//                                //如果入参“按需分拣规划分类”的值为4（规划到空托盘），
//                                // 记录错误日志：“规划需分拣工件到空托盘失败”。
//                                //TODO
//                                //如果入参“按需分拣规划分类”的值为1（规划到未满垛托盘）或4（规划到空托盘），
//                                if (planCategoryFlag == 1) {
//                                    // 从当前“托盘编号列表”中删除该托盘编号，
//                                    palletNos.remove(j);
//                                    j++;
//                                    if (palletNos.isEmpty()) {
//                                        // 如果删除后“托盘编号列表”为空，
//                                        // 则删除当前Bean对象PartModelAndPallets。
//                                        partModelAndPalletsSet.remove(partModelAndPallets);
//                                        //继续处理下一个“托盘编号”。
//                                    }
//                                }
//                                continue;
//                            }
//                            //如果规划成功（方法返回值不为空并且方法返回值中ID不为空）：
//                            //将变量“当次规划成功工件数量” + 1。
//                            planSuccessNum.getAndIncrement();
//                            //将方法返回值添加到“托盘已码放工件信息实体列表”中。
//                            palletPostStackParts.add(palletPostStackPart);
//                            //从该“三级分拣工位”对应的“需分拣工件列表”中删除该规划成功工件。
//                            partList.remove(part);
//                            // 如果删除后该“三级分拣工位”对应的“需分拣工件列表”为空，
//                            if (partList.isEmpty()){
//                                // 从入参“分拣停靠位下三级分拣工位需分拣工件列表
//                                // ”List<PartsOfSortingStation3>中删除当前“三级分拣工位”对应的Bean对象PartsOfSortingStation3。
//                                for (int k = 0; k < partsOfSortingStation3s.size(); k++) {
//                                    PartsOfStation3 partsOfSortingStation3 = partsOfSortingStation3s.get(k);
//                                    String sortingStationNo3 = partsOfSortingStation3.getSortingStationNo3();
//                                    if (sortingStationNo3.equals(station.getStationNo())){
//                                        partsOfSortingStation3s.remove(k);
//                                        break;
//                                    }
//                                }
//                            }
//                            //满足以下任一条件，
//                            // 从当前“托盘编号列表”中删除该托盘编号，
//                            if (planCategoryFlag == 1 && palletPostStackPart.getIs_pre_full()==1){
//                                //入参“按需分拣规划分类”的值为1，并且方法返回值中“是否预码满”属性值为“是”。
//                                // 从当前“托盘编号列表”中删除该托盘编号，
//                                palletNos.remove(j);
//                            } else if (planCategoryFlag == 2 && palletPostStackPart.getIs_full()==0){
//                                //入参“按需分拣规划分类”的值为2，并且方法返回值中“是否预码满”属性值为“否”。
//                                // 从当前“托盘编号列表”中删除该托盘编号，
//                                palletNos.remove(j);
//                            }else if ((planCategoryFlag == 3 ||planCategoryFlag == 4)){
//                                //入参“按需分拣规划分类”的值为3或4。
//                                palletNos.remove(j);
//                            }
//                            if (palletNos.isEmpty()){
//                                // 如果删除后“托盘编号列表”为空，
//                                // 则删除当前Bean对象PartModelAndPallets。
//                                partModelAndPalletsSet.remove(partModelAndPallets);
//                            }
//                            //如果入参“按需分拣规划分类”的值不为1，并且方法返回值中“是否预码满”属性值为“否”，
//                            if (planCategoryFlag!=1 && palletPostStackPart.getIs_pre_full()==0){
//                                //将该“托盘编号”添加到入参“工件型号未满垛所在托盘有序列表”中。
//                                // 从入参“工件型号未满垛所在托盘有序列表”中
//                                // 查找
//                                // 与当前“工件型号”相同的Bean对象PartModelAndPallets。
//                                // 如果找到，将该“托盘编号”加入Bean对象的“托盘编号列表”；
//                                // 如果没找到，
//                                // 定义变量“托盘编号列表”List<String>，
//                                // 将该“托盘编号”加入变量“托盘编号列表，
//                                // 然后再将当前“工件型号”与变量“托盘编号列表”组装成Bean对象PartModelAndPallets放入入参“工件型号未满垛所在托盘有序列表”中。
//                                for (PartModelAndPallets item:partModelAndNotFullStackedPallets) {
//                                    if (part.getPartModel().equals(item.getPartModel())) {
//                                        item.getPalletNos().add(pallet_no);
//                                    }else {
//                                        PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
//                                        partModelAndPalletsTemp.setPartModel(part.getPartModel());
//                                        ArrayList<String> arrayList = new ArrayList<>();
//                                        arrayList.add(pallet_no);
//                                        partModelAndPalletsTemp.setPalletNos(arrayList);
//                                        partModelAndNotFullStackedPallets.add(partModelAndPallets);
//                                        break;
//                                    }
//                                }
//
//                            }
//                            //如果入参“按需分拣规划分类”的值不为2，并且方法返回值中“是否预码满”属性值为“是”
//                            if (planCategoryFlag!=2&& palletPostStackPart.getIs_full()==0){
//                                //将该“托盘编号”添加到入参“工件型号已满垛所在托盘有序列表”中。
//                                // 从入参“工件型号已满垛所在托盘有序列表”中
//                                // 查找
//                                // 与当前“工件型号”相同的Bean对象PartModelAndPallets。
//                                // 如果找到，将该“托盘编号”加入Bean对象的“托盘编号列表”；
//                                // 如果没找到，定义变量“托盘编号列表”List<String>，
//                                // 将该“托盘编号”加入变量“托盘编号列表，
//                                // 然后再将当前“工件型号”与变量“托盘编号列表”组装成Bean对象PartModelAndPallets
//                                // 放入入参“工件型号已满垛所在托盘有序列表”中。
//                                for (PartModelAndPallets item:partModelAndFullStackedPallets) {
//                                    if (part.getPartModel().equals(item.getPartModel())) {
//                                        item.getPalletNos().add(pallet_no);
//                                    }else {
//                                        PartModelAndPallets partModelAndPalletsTemp = new PartModelAndPallets();
//                                        partModelAndPalletsTemp.setPartModel(part.getPartModel());
//                                        ArrayList<String> arrayList = new ArrayList<>();
//                                        arrayList.add(pallet_no);
//                                        partModelAndPalletsTemp.setPalletNos(arrayList);
//                                        partModelAndFullStackedPallets.add(partModelAndPallets);
//                                        break;
//                                    }
//                                }
//                            }
//                            //继续处理下一个“三级分拣工位”
//                            break;
//                        }
//
//                    }else {
//                        // 如果没找到并且当前三级分拣工位不是最后一个工位，
//                        if (i!=0){
//                            // 继续处理下一个“三级分拣工位”；如果没找到并且当前三级分拣工位是最后一个工位，
//                        }else {
//                            break;
//                            // 继续处理“当前托盘有序列表”的下一个Bean对象PartModelAndPallets。
//                        }
//                    }
//                }
//            });
//        }while (planSuccessNum.get() ==0);
//
//        return palletPostStackParts;
//    }


//    public TreeSet<PartModelAndPallets> changePallets(TreeSet<PartModelAndPallets> dataSet){
//        TreeSet<PartModelAndPallets> dataNew = new TreeSet<PartModelAndPallets>();
//        dataSet.forEach(partModelAndPallets -> {
//            List<String> palletNos = partModelAndPallets.getPalletNos();
//            if (dataNew.isEmpty()) {
//                PartModelAndPallets data = new PartModelAndPallets();
//                data.setPartModel(partModelAndPallets.getPartModel());
//                ArrayList<String> list = new ArrayList<>();
//
//                palletNos.forEach(palletNo -> {
//                    if (!list.contains(palletNo)) {
//                        list.add(palletNo);
//                    }
//                });
//                if (!list.isEmpty()){
//                    data.setPalletNos(list);
//                    dataNew.add(data);
//                }
//            }else {
//                ArrayList<String> dataList = new ArrayList<>();
//                dataNew.forEach(partModelAndPalletsNew -> {
//                    List<String> palletNosNew = partModelAndPalletsNew.getPalletNos();
//                    //将palletNos不存在palletNosNew中的元素 放进 data 中
//                    palletNos.forEach(palletNo -> {
//                        if (!palletNosNew.contains(palletNo)) {
//                            if (!dataList.contains(palletNo)) {
//                                dataList.add(palletNo);
//                            }
//                        }
//                    });
//
//                });
//                if (!dataList.isEmpty()) {
//                    PartModelAndPallets data = new PartModelAndPallets();
//                    data.setPartModel(partModelAndPallets.getPartModel());
//                    ArrayList<String> list = new ArrayList<>();
//
//                    palletNos.forEach(palletNo -> {
//                        if (!list.contains(palletNo)) {
//                            list.add(palletNo);
//                        }
//                    });
//                    if (!list.isEmpty()){
//                        data.setPalletNos(list);
//                        dataNew.add(data);
//                    }
//
//                }
//            }
//        });
//        return  dataNew;
//    }

}


