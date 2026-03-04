package com.tjpd.matching.ccs.pallet.service;

import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.sourcepalletpartmodeldetail.domain.SourcePalletPartModelDetail;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * @author hanyubao
 */
@Service
public class PalletService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;

    /**
     * 7.2.	获取工位现有可用的目标托盘
     *
     * @param task     	生产任务实体
     * @param station3 	三级工位实体
     * @return 	托盘基础信息实体（未执行中的）
     */
    public PalletBasic findUsableTargetPallet(Tasks task, Station station3) {
        //（1）获取工位现有可用的目标托盘的“托盘基础信息实体”。
        List<TaskTargetPallets> taskTargetPalletsList = taskTargetPalletsService.queryByStation3AndTaskNoAndStatus(task.getTask_no(), station3.getStationNo(), 0);
        if (taskTargetPalletsList.size() == 0) {
            return null;
        }
        String target_pallet_no = taskTargetPalletsList.get(0).getTarget_pallet_no();
        if ("".equals(target_pallet_no) || target_pallet_no == null) {
            return null;
        }
        PalletBasic palletBasic = palletBasicService.findByField("pallet_no", target_pallet_no);
        return palletBasic;
    }

    /**
     * 7.3.	获取工位现有可用的来料托盘
     *
     * @param         生产任务实体
     * @param station3 	三级工位实体
     * @return 	来料托盘编号（未执行中的）
     */
    public String findUsableSourcePallet(Tasks task, Station station3,String completedSourcePalletNo) {
        //（2）获取三级工位下“未执行的来料托盘编号列表”。
        List<String> sourcePalletNoList = stationPalletRelationService.queryList(station3.getId(), 1, 0, 0, null, 0);
        if (sourcePalletNoList.size() == 0) {
            return null;
        }
        //（3）获取当前工位已就绪的“来料托盘工件型号详情表集合”sourcePalletPartModelDetailList。
        ArrayList<SourcePalletPartModelDetail> sourcePalletPartModelDetails = new ArrayList<>();
        List<SourcePalletPartModelDetail> modelDetailAll = sourcePalletPartModelDetailService.findAll();
        if (modelDetailAll.size() > 0) {
            for (SourcePalletPartModelDetail sourcePalletPartModelDetail : modelDetailAll) {
                String palletNo = sourcePalletPartModelDetail.getPallet_no();
                if (sourcePalletNoList.contains(palletNo)) {
                    if(StringUtils.isNotEmpty(completedSourcePalletNo) && palletNo.equals(completedSourcePalletNo)){
                        continue;
                    }
                    sourcePalletPartModelDetails.add(sourcePalletPartModelDetail);
                }
            }
        }
        //（4）获取当前生产任务“需配盘合盘工件集合”partList，配盘任务取当前工位所有未码盘成功的工件，合盘任务取当前工位下一层所有未码盘成功的工件。
        List<Map<String, Object>> partList = matchingPartRealtimesService.queryPartList(task.getTask_no(), station3.getStationNo(), 5);

        //（5）取得一个“可用来料托盘编号”。
        String sourcePalletNo = "";//可用来料托盘编号
        //准备“需配盘合盘工件集合”needPartQtyMap key为partModel  value为工件所需数量
        Map<String,Integer> needPartQtyMap = new HashMap<>();
        for(Map<String, Object> map : partList){
            String partModel = StringUtils.getStringValue(map.get("part_model"));
            int partModelQty = StringUtils.getIntegerValue(map.get("part_model_count"));
            if(partModel.contains("$$")){
                partModel = partModel.split("\\$\\$")[0];
            }
            needPartQtyMap.put(partModel,partModelQty);
        }
        //准备“托盘中可用工件数量集合”needPalletPartMap key为palletNo  value为工件可以使用的数量
        Map<String,Integer> needPalletPartMap = new HashMap<>();
        //遍历当前工位已就绪的“来料托盘工件型号详情表集合”sourcePalletPartModelDetails
        for(SourcePalletPartModelDetail sourcePalletPartModelDetail : sourcePalletPartModelDetails){
            int palletPartQty = sourcePalletPartModelDetail.getLast_palletized_qty();//托盘中的工件数量
            String partModel = sourcePalletPartModelDetail.getPart_model();//托盘中的工件型号
            String palletNo = sourcePalletPartModelDetail.getPallet_no();//托盘编号
            int count = 0;
            //如果托盘中的工件型号在“需配盘合盘工件集合”needPartQtyMap中，表示需要分拣
            if(needPartQtyMap.containsKey(partModel)){
                int needPartQty = needPartQtyMap.get(partModel);
                if(needPartQty < palletPartQty){//如果需要分拣的数量小于托盘中工件的数量，使用需分拣的数量
                    count = needPartQty;
                }else{//如果托盘中工件的数量小于需要分拣的数量，使用托盘中工件的数量
                    count = palletPartQty;
                }
                //“托盘中可用工件数量集合”needPalletPartMap中包含当前托盘，将当前托盘的需要工件数量加上当前型号需要的数量
                if(needPalletPartMap.containsKey(palletNo)){
                    count = count + needPalletPartMap.get(palletNo);
                }
                //将存在需要分拣工件的托盘添加到“托盘中可用工件数量集合”needPalletPartMap中
                needPalletPartMap.put(palletNo,count);
            }
        }

        //将“托盘中可用工件数量集合”needPalletPartMap中数量最多的托盘编号赋值给“可用来料托盘编号”。
        int palletPartCount = 0;
        for(Map.Entry<String,Integer> entry : needPalletPartMap.entrySet()){
            String palletNo = entry.getKey();
            int value = entry.getValue();
            if(value > palletPartCount ){
                palletPartCount = value;
                sourcePalletNo = palletNo;
            }
        }
        //（6）返回“可用来料托盘编号”。
        return sourcePalletNo;
    }

    /**
     * 7.4.	获取工位现有可用的来料托盘位置编号列表
     *
     * @param task         	生产任务实体（必须）
     * @param station3     	三级工位实体（必须）
     * @param palletTypeNo 	托盘类型编号（如果需要查询可用的来料托盘位置时，传null）
     * @param palletUsage 	托盘用途（必须。1来料托盘，2目标托盘） Int palletUsage
     * @return 	托盘位置编号列表： List<String> palletPositionNos
     */
    public List<String> getUsableSourcePalletPositionNos(Tasks task, Station station3, String palletTypeNo,int palletUsage) {
        //1.	查询出空托盘位置 和 非空柔性托盘位置
        //（1）定义变量“托盘位置编号列表” List<String> palletPositionNos = null。
        List<String> palletPositionNos = new ArrayList<>();

        List<Map<String, Object>> emptyPalletList = new ArrayList<>();
        List<Map<String, Object>> emptyFlexiblePalletList = new ArrayList<>();
        List<Map<String, Object>> needTakeAwayPalletList = new ArrayList<>();
        List<Map<String, Object>> needTakeAwayFlexiblePalletList = new ArrayList<>();
        Map<String,List<Map<String, Object>>> needFlexiblePalletMap = new HashMap<>();
        Map<String,List<Map<String,Object>>> fexiblePalletInterferenceMap = new HashMap<>();
        getStation3PalletInfo(station3,palletUsage,emptyPalletList,emptyFlexiblePalletList,needTakeAwayPalletList,
                needTakeAwayFlexiblePalletList,needFlexiblePalletMap,fexiblePalletInterferenceMap);

        for(Map<String, Object> map : emptyPalletList){
            String mapPalletType = StringUtils.getStringValue(map.get("pallet_type_id"));
            String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
            String mapPalletNo =  StringUtils.getStringValue(map.get("pallet_no"));
            if(StringUtils.isNotEmpty(mapPalletNo)){
                continue;
            }
            if(StringUtils.isEmpty(palletTypeNo)){
                palletPositionNos.add(mapPalletPositionNo);
            }
            if(StringUtils.isNotEmpty(palletTypeNo) && mapPalletType.equals(palletTypeNo)){
                palletPositionNos.add(mapPalletPositionNo);
            }
        }
        for(Map<String, Object> map : emptyFlexiblePalletList){
            String mapPalletType = StringUtils.getStringValue(map.get("pallet_type_id"));
            String mapPalletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
            String mapPalletNo =  StringUtils.getStringValue(map.get("pallet_no"));
            if(StringUtils.isNotEmpty(mapPalletNo)){
                continue;
            }
            if(StringUtils.isEmpty(palletTypeNo)){
                palletPositionNos.add(mapPalletPositionNo);
            }
            if(StringUtils.isNotEmpty(palletTypeNo) && mapPalletType.equals(palletTypeNo)){
                palletPositionNos.add(mapPalletPositionNo);
            }
        }

        return palletPositionNos;
    }

    /**
     * 7.5.	获取工位现有可用的目标托盘位置编号列表
     *
     * @param task         	生产任务实体（必须）
     * @param station3     	三级工位实体（必须）
     * @param palletTypeNo 	三级工位实体（必须）
     * @return 	托盘位置编号列表 List<String> palletPositionNos
     */
    public List<String> getUsableTargetPalletPositionNos(Tasks task, Station station3, String palletTypeNo) {
        return getUsableSourcePalletPositionNos(task, station3, palletTypeNo,2);
    }

    /**
     * 获取三级工位现有托盘位置信息
     *
     * @param station3     	                 三级工位实体（必须）
     * @param pallet_usage     	             托盘用途（必须。1来料托盘，2目标托盘）
     * @param emptyPalletList                非柔性空托盘位置列表（调用方法是传空列表，不能是null，方法中会填充）
     * @param emptyFlexiblePalletList        柔性空托盘位置列表（调用方法是传空列表，不能是null，方法中会填充）
     * @param takeAwayPalletList             可以拉走的托盘列表（调用方法是传空列表，不能是null，方法中会填充）
     * @param takeAwayFlexiblePalletList     柔性可以使用的托盘位置列表（调用方法是传空列表，不能是null，方法中会填充）
     * @param needFlexiblePalletMap          柔性可以使用的托盘位置对应干涉托盘位置的托盘信息集合 key为托盘位置编号，value为托盘信息列表（调用方法是传空列表，不能是null，方法中会填充）
     * @param fexiblePalletInterferenceMap   所有柔性托盘位置对应已启用的干涉托盘位置的托盘信息集合 key为托盘位置编号，value为托盘信息列表（调用方法是传空列表，不能是null，方法中会填充）

     */
   public void getStation3PalletInfo(Station station3,int pallet_usage,List<Map<String, Object>> emptyPalletList,
                                     List<Map<String, Object>> emptyFlexiblePalletList,
                                     List<Map<String, Object>> takeAwayPalletList,
                                     List<Map<String, Object>> takeAwayFlexiblePalletList,
                                     Map<String,List<Map<String, Object>>> needFlexiblePalletMap,
                                     Map<String,List<Map<String,Object>>> fexiblePalletInterferenceMap){

       String stationNoL2 = station3.getParentId();
       List<Station> stationList = stationService.cloudStations(1, stationNoL2,null, 3);
       List<String> palletPositionNosList = new ArrayList<>();
       //获取所有托盘列表
       for(Station s : stationList){
           palletPositionNosList.add(s.getStationNo());
       }
       List<Map<String, Object>> palletList = palletBasicService.queryByStationNos(palletPositionNosList,null);

       //需要比对的柔性托盘集合 key为柔性托盘位置组前缀，value为托盘信息
       Map<String,List<Map<String, Object>>> flexiblePalletMap = new HashMap<>();


       //填充需要比对的柔性托盘集合
       for(Map<String, Object> map : palletList){
           String palletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
           String flexiblePositionGroup = StringUtils.getStringValue(map.get("flexible_position_group"));
           if(StringUtils.isEmpty(flexiblePositionGroup)){//如果不是柔性托盘继续遍历下一个托盘位置
               continue;
           }
           String palletNo = StringUtils.getStringValue(map.get("pallet_no"));
           String palletStatus = StringUtils.getStringValue(map.get("pallet_state"));
           //如果不是 启用状态 不做比对处理
           if( !"1".equals(palletStatus) ){
               continue;
           }
           //如果 托盘编号为空，说明托盘位置没有托盘，不需要做验证
           if(StringUtils.isEmpty(palletNo)){
               continue;
           }
           String[] flexiblePositionGroupArray = flexiblePositionGroup.split(":");
           String flexiblePositionGroupPrefix = flexiblePositionGroupArray[0];
           if(flexiblePalletMap.containsKey(flexiblePositionGroupPrefix)){
               List<Map<String, Object>> valueList = flexiblePalletMap.get(flexiblePositionGroupPrefix);
               boolean isHavePalletPositionNo = false;
               for(Map<String, Object> valueMap : valueList){
                   String valuePalletPositionNo = StringUtils.getStringValue(valueMap.get("pallet_position_id"));
                   if(valuePalletPositionNo.equals(palletPositionNo)){
                       isHavePalletPositionNo = true;
                   }
               }
               if(!isHavePalletPositionNo){
                   flexiblePalletMap.get(flexiblePositionGroupPrefix).add(map);
               }
           }else{
               List<Map<String, Object>> valueList = new ArrayList<>();
               valueList.add(map);
               flexiblePalletMap.put(flexiblePositionGroupPrefix,valueList);
           }
       }

       //填充 空托盘列表 、可以拉走的非柔性托盘列表 、可以拉走的柔性托盘列表 、可以使用的托盘列表对应柔性托盘位置的托盘信息集合
       for(Map<String, Object> map : palletList){
           String flexiblePositionGroup = StringUtils.getStringValue(map.get("flexible_position_group"));
           String palletNo = StringUtils.getStringValue(map.get("pallet_no"));
           String palletStatus = StringUtils.getStringValue(map.get("pallet_state")); //是否禁用0已禁用，1已启用
           String status = StringUtils.getStringValue(map.get("status")); //就绪状态 7需拉走 8待拉走
           String taskNo = StringUtils.getStringValue(map.get("task_no"));
           String palletUsage = StringUtils.getStringValue(map.get("pallet_usage")); //动态信息表的托盘用途
           String pp_pallet_usage = StringUtils.getStringValue(map.get("pp_pallet_usage")); //托盘位置配置表的托盘用途
           String palletPositionId = StringUtils.getStringValue(map.get("pallet_position_id"));
           String stationId = StringUtils.getStringValue(map.get("station_id"));

           if(pp_pallet_usage != null && !pp_pallet_usage.equals("-1") && !pp_pallet_usage.equals(pallet_usage+"")){
               continue;
           }
           int statusInt = 999;
           if(StringUtils.isNotEmpty(status)){
               statusInt = Integer.parseInt(status);
           }

           //如果托盘状态不是已启用的，表示托盘位置不能使用，继续遍历下一条数据
           if(!"1".equals(palletStatus)){
               continue;
           }
           //如果任务编号不为空，说明托盘正在使用，不能拉走
           if(StringUtils.isNotEmpty(taskNo)){
               continue;
           }
           //如果托盘不属于当前三级工位，继续遍历下一条数据
           if(!stationId.equals(station3.getStationNo())){
               continue;
           }
           //如果托盘就绪状态小于0，例如 -3可申请，-2申请中，表示该托盘位置正在使用，不能拉走
           if(statusInt < 0){
               continue;
           }

           //如果柔性托盘位置组为空
           if(StringUtils.isEmpty(flexiblePositionGroup)){
               //如果托盘编号为空，或者托盘就行状态为7需拉走或者8带拉走 都是空托盘位置
               if(StringUtils.isEmpty(palletNo) || "7".equals(status) || "8".equals(status)){
                   emptyPalletList.add(map);
               }else{
                   //如果是来料托盘，不是空托盘位置，没有任务，状态为已就绪，表示该托盘可以拉走
                   if("1".equals(palletUsage) && statusInt == 1  && StringUtils.isEmpty(taskNo)){
                       takeAwayPalletList.add(map);
                   }
               }
               continue;
           }
           //如果柔性托盘位置组不为空
           String[] flexiblePositionGroupArray = flexiblePositionGroup.split(":");
           String flexiblePositionGroupPrefix = flexiblePositionGroupArray[0];
           String flexiblePositionGroupSuffix = flexiblePositionGroupArray[1];
           //如果托盘就行状态为7需拉走或者8带拉走 都是空托盘位置
           if("7".equals(status) || "8".equals(status)){
               emptyFlexiblePalletList.add(map);
               continue;
           }
           //如果 需要比对的柔性托盘集合 中没有此托盘的柔性位置前缀，表示托盘不需要比对，并且托盘编号为空，表示该托盘为空托盘
           if(!flexiblePalletMap.containsKey(flexiblePositionGroupPrefix) && StringUtils.isEmpty(palletNo)){
               emptyFlexiblePalletList.add(map);
               continue;
           }

           //如果是来料托盘，不是空托盘位置，没有任务，状态为已就绪，表示该托盘可以拉走
           if("1".equals(palletUsage) && StringUtils.isNotEmpty(palletNo) && statusInt == 1  && StringUtils.isEmpty(taskNo)){
               takeAwayPalletList.add(map);
               continue;
           }

           //如果 需要比对的柔性托盘集合 中有此托盘的柔性位置前缀,则比对后缀是否有冲突
           List<Map<String, Object>> valueList = flexiblePalletMap.get(flexiblePositionGroupPrefix);
           boolean isInterference = false; //是否干涉
           boolean isCanUse = true; //是否可用
           //遍历比对柔性托盘位置是否可以使用
           for(Map<String, Object> valueMap : valueList){
               String valuePalletPositionId = StringUtils.getStringValue(valueMap.get("pallet_position_id"));
               //如果比对的是自己的托盘位置，跳过，继续比对下一个需要比对的位置
               if(valuePalletPositionId.equals(palletPositionId)){
                   continue;
               }
               String valuePalletStatus = StringUtils.getStringValue(valueMap.get("pallet_state")); //是否禁用0已禁用，1已启用
               String valueStatus = StringUtils.getStringValue(valueMap.get("status")); //就绪状态 7需拉走 8待拉走
               int valueStatusInt = 999;
               if(StringUtils.isNotEmpty(valueStatus)){
                   valueStatusInt = Integer.parseInt(valueStatus);
               }
               //如果需要比对的柔性托盘位置为禁用，则继续比对下一条，本条数据不做处理
               if(!"1".equals(valuePalletStatus)){
                   continue;
               }
               String valueTaskNo = StringUtils.getStringValue(valueMap.get("task_no"));
               String valueFlexiblePositionGroup = StringUtils.getStringValue(valueMap.get("flexible_position_group"));
               String[] valueFlexiblePositionGroupArray = valueFlexiblePositionGroup.split(":");
               String valueFlexiblePositionGroupSuffix = valueFlexiblePositionGroupArray[1];
               long valueFlexiblePositionGroupSuffixL = Long.parseLong(valueFlexiblePositionGroupSuffix, 2);
               long flexiblePositionGroupSuffixL = Long.parseLong(flexiblePositionGroupSuffix, 2);
               //如果需要比对的柔性托盘位置与外层托盘位置没有干涉，继续比对下一条
               if ((flexiblePositionGroupSuffixL&valueFlexiblePositionGroupSuffixL) == 0){
                   continue;
               }

               isInterference = true;//如果有干涉的柔性托盘位置

               String valuePalletUsage = StringUtils.getStringValue(valueMap.get("pallet_usage"));

               if(valuePalletUsage != null && valuePalletUsage.equals("2")){
                   isCanUse = false;
                   needFlexiblePalletMap.remove(palletPositionId);
                   break;
               }

               //如果需要比对的柔性托盘位置有任务号，证明托盘正在使用，则外层托盘位置不能使用
               if(StringUtils.isNotEmpty(valueTaskNo)){
                   isCanUse = false;
                   needFlexiblePalletMap.remove(palletPositionId);
                   break;
               }
               //如果需要比对的柔性托盘位置就绪状态小于0（例如：-3可申请，-2申请中） 或者 就绪状态等于7需拉走、8带拉走，证明托盘正在使用或者等待拉走，则外层托盘位置不能使用
               if(valueStatusInt < 0 || 7 == valueStatusInt || 8 == valueStatusInt){
                   isCanUse = false;
                   needFlexiblePalletMap.remove(palletPositionId);
                   break;
               }
               if(needFlexiblePalletMap.containsKey(palletPositionId)){
                   needFlexiblePalletMap.get(palletPositionId).add(valueMap);
               }else{
                   List<Map<String, Object>> needFlexiblePalletValueList = new ArrayList<>();
                   needFlexiblePalletValueList.add(valueMap);
                   needFlexiblePalletMap.put(palletPositionId,needFlexiblePalletValueList);
               }

           }
           //如果托盘位置可以使用，
           //  如果有干涉的柔性托盘，则添加到 可以使用的柔性托盘列表
           //  如果没有干涉的柔性托盘，如果托盘编号为空，或者托盘就行状态为7需拉走或者8带拉走 都是空柔性托盘位置
           if(isCanUse){
               if(isInterference){
                   takeAwayFlexiblePalletList.add(map);
               }else{
                   if(StringUtils.isEmpty(palletNo) || "7".equals(status) || "8".equals(status)){
                       emptyFlexiblePalletList.add(map);
                       continue;
                   }
                   if( "1".equals(palletUsage) && StringUtils.isNotEmpty(palletNo) && statusInt == 1  && StringUtils.isEmpty(taskNo)){
                       takeAwayPalletList.add(map);
                   }
               }
           }
       }
       //填充fexiblePalletInterferenceMap   所有柔性托盘位置对应已启用的干涉托盘位置的托盘信息集合
       for(Map<String, Object> map : palletList){
           String palletPositionNo = StringUtils.getStringValue(map.get("pallet_position_id"));
           String flexiblePositionGroup = StringUtils.getStringValue(map.get("flexible_position_group"));
           if(StringUtils.isEmpty(flexiblePositionGroup)){//如果不是柔性托盘继续遍历下一个托盘位置
               continue;
           }
           String palletStatus = StringUtils.getStringValue(map.get("pallet_state"));
           //如果是 未启用状态 继续遍历下一条数据
           if(!"1".equals(palletStatus)){
               continue;
           }
           String[] flexiblePositionGroupArray = flexiblePositionGroup.split(":");
           String flexiblePositionGroupPrefix = flexiblePositionGroupArray[0];
           String flexiblePositionGroupSuffix = flexiblePositionGroupArray[1];

           for(Map<String, Object> value : palletList){
               String valueFlexiblePositionGroup = StringUtils.getStringValue(value.get("flexible_position_group"));
               if(StringUtils.isEmpty(valueFlexiblePositionGroup)){//如果不是柔性托盘继续遍历下一个托盘位置
                   continue;
               }
               String valuePalletStatus = StringUtils.getStringValue(value.get("pallet_state"));
               //如果是 未启用状态 继续遍历下一条数据
               if(!"1".equals(valuePalletStatus)){
                   continue;
               }
               String[] valueFlexiblePositionGroupArray = valueFlexiblePositionGroup.split(":");
               String valueFlexiblePositionGroupPrefix = valueFlexiblePositionGroupArray[0];
               String valueFlexiblePositionGroupSuffix = valueFlexiblePositionGroupArray[1];
               if(!flexiblePositionGroupPrefix.equals(valueFlexiblePositionGroupPrefix)){
                   continue;
               }
               long valueFlexiblePositionGroupSuffixL = Long.parseLong(valueFlexiblePositionGroupSuffix, 2);
               long flexiblePositionGroupSuffixL = Long.parseLong(flexiblePositionGroupSuffix, 2);
               if ((flexiblePositionGroupSuffixL&valueFlexiblePositionGroupSuffixL) == 0){
                   continue;
               }
               if(fexiblePalletInterferenceMap.containsKey(palletPositionNo)){
                   fexiblePalletInterferenceMap.get(palletPositionNo).add(value);
               }else{
                   List<Map<String,Object>> valueList = new ArrayList<>();
                   valueList.add(value);
                   fexiblePalletInterferenceMap.put(palletPositionNo,valueList);
               }
           }
       }
   }
}
