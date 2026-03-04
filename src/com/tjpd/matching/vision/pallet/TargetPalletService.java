package com.tjpd.matching.vision.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletizerStrategy.FindPalletPositionResultEnum;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy4;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategySub;
import com.tjpd.extension.plugin.palletizerStrategy.PartInPallet;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * @author zhangyong
 * @date 2023/9/26 13:18
 */
@Service
public class TargetPalletService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(TargetPalletService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private ReturnPartService returnPartService;


    /**
     * 4.2.1.提供配盘/合盘目标托盘码放位置处理方法
     *
     * @param data     视觉文件内容
     * @param fileName 文件名称
     */
    public void getMatchingPallet(JSONObject data, String fileName) {
//        String logStationNo = "XTJK";
//        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
//        String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
//        //（1）获取三级工位编号station_no3、工件型号列表parts。通过视觉文件内容获取。
//        String station_no3 = data.getString("station_no3");
//        JSONArray  parts = data.getJSONArray("parts");
//
//        if(StringUtils.isEmpty(station_no3)){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】三级工位编号（station_no3）不能为空", logStationNo, requestData, keyFieldsMap));
//            return;
//        }
//
//        Station station3 = palletBasicService.getStationByNo(station_no3);
//        if(station3 != null){
//            logStationNo = station3.getStationNoL1();
//        }
//
//        if(parts == null || parts.isEmpty()){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】工件型号列表parts不能为空", logStationNo, requestData, keyFieldsMap));
//            return;
//        }
//
//        if(station3 == null){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】三级工位编号（station_no3）不存在", logStationNo, requestData, keyFieldsMap));
//            return;
//        }else{
//            int station3Status = station3.getStatus();
//            if(station3Status != 1){
//                log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】三级工位编号（station_no3）未启用", logStationNo, requestData, keyFieldsMap));
//                return;
//            }
//        }
//        //（5）获取目标托盘基础信息targetPalletBasic。
//        // 通过“生产任务目标托盘表”查询当前使用的目标托盘，查询条件：
//        // 三级工位编号station_no3等于前面步骤获取的三级工位编号；
//        // 执行状态target_pallet_status等于1执行中。
//        List<Map<String, Object>> taskTargetPallets = taskTargetPalletsService.getByStationNo3AndStatus(station_no3,1);
//        if(taskTargetPallets == null || taskTargetPallets.size() == 0){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】目标托盘未就绪", logStationNo, requestData, keyFieldsMap));
//            return;
//        }
//        // 通过“托盘基础信息表”查询“目标托盘基础信息”（targetPalletBasic），查询条件：
//        // 托盘基础信息表ID等于“当前使用的目标托盘”的目标托盘编号。
//        // 如果未获取到“目标托盘基础信息”（targetPalletBasic），打印错误日志，结束处理。
//        String targetPalletNo = StringUtils.getStringValue(taskTargetPallets.get(0).get("target_pallet_no"));
//        PalletBasic targetPalletBasic = palletBasicService.findByID(targetPalletNo);
//        if(targetPalletBasic == null){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】目标托盘未就绪", logStationNo, requestData, keyFieldsMap));
//            return;
//        }
//
//        //（6）获取来料托盘基础信息sourcePalletBasic。
//        // 通过“生产任务来料托盘表”查询当前使用的来料托盘，查询条件：
//        // 三级工位编号station_no3等于前面步骤获取的三级工位编号；
//        // 执行状态source_pallet_status等于1执行中。
//        List<Map<String, Object>> taskSourcePallets = taskSourcePalletsService.getByStationNo3AndStatus(station_no3,1);
//        if(taskSourcePallets == null || taskSourcePallets.size() == 0){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】来料托盘未就绪", logStationNo, requestData, keyFieldsMap));
//            return;
//        }
//        // 通过“托盘基础信息表”查询“来料托盘基础信息”（sourcePalletBasic），查询条件：
//        // 托盘基础信息表ID等于“当前使用的来料托盘”的来料托盘编号。
//        // 如果未获取到“来料托盘基础信息”（sourcePalletBasic），打印错误日志，结束处理。
//        String sourcePalletNo = StringUtils.getStringValue(taskSourcePallets.get(0).get("source_pallet_no"));
//        PalletBasic sourcePalletBasic = palletBasicService.findByID(sourcePalletNo);
//        if(sourcePalletBasic == null){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】来料托盘未就绪", logStationNo, requestData, keyFieldsMap));
//            return;
//        }
//
//        //（7）获取正在执行的生产任务task。
//        // 通过前面步骤获取的“当前使用的目标托盘”的任务编号查询生产任务表TASKS获取实体。
//        String taskNo = StringUtils.getStringValue(taskTargetPallets.get(0).get("task_no"));
//        Tasks tasks = receiveTaskService.findByField("task_no", taskNo);
//        // 判断“强制结束任务状态”（force_finish_status）属性，
//        // 如果“强制结束任务状态”（force_finish_status）属性不等于0默认，打印正常日志“任务已强制结束，不再返回目标托盘位置”，结束处理。
//        int forceFinishStatus = tasks.getForce_finish_status();
//        if(forceFinishStatus != 0){
//            log.info(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】任务已强制结束，不再返回目标托盘位置", logStationNo, requestData, keyFieldsMap));
//            return;
//        }
//        //（8）判断是否存在正在分拣中的工件。通过“配盘合盘工件实时表”查询，查询条件：
//        //①　三级工位编号等于入参“三级工位实体”的工位编号；
//        //②　来料托盘编号等于入参“来料托盘基础信息”的托盘编号；
//        //③　目标托盘编号等于入参“目标托盘基础信息实体”的托盘编号；
//        //④　码盘状态等于0分拣中。
//        //如果存在正在分拣中的工件，打印正常日志“存在分拣中未保存结果的工件，不再返回目标托盘位置”，结束处理。
//        List<MatchingPartRealtimes> matchingPartRealtimesList = matchingPartRealtimesService.getMatchingPartRealtimes(
//                null,null,null,station3.getStationNo(),sourcePalletBasic.getPallet_no(),
//                targetPalletBasic.getPallet_no(),0,true);
//        if(matchingPartRealtimesList != null && matchingPartRealtimesList.size() > 0){
//            log.info(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】存在分拣中未保存结果的工件，不再返回目标托盘位置", logStationNo, requestData, keyFieldsMap));
//            return;
//        }
//
//        //（9）循环遍历前面步骤获取的工件型号列表parts。执行以下步骤
//        int taskType = tasks.getTask_type();
//        int notExistPartModelCount = 1;
//        int noPalletPartModelCount = 1;
//        for(int i=0;i<parts.size();i++){
//            JSONObject  partModelJsonObject = parts.getJSONObject(i);
//            String partModel = partModelJsonObject.getString("part_model");
//            List<MatchingPartRealtimes> partMatchingPartRealtimesList = matchingPartRealtimesService.getMatchingPartRealtimes(
//                    partModel,null,null,station3.getStationNo(),sourcePalletBasic.getPallet_no(),
//                    targetPalletBasic.getPallet_no(),5,false);
//
//            if(partMatchingPartRealtimesList == null || partMatchingPartRealtimesList.size() == 0){
//                notExistPartModelCount++;
//                log.warn(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】工件型号不存在", logStationNo, requestData, keyFieldsMap));
//                continue;
//            }
//
//            StandardParts standardParts = standardPartsService.findByField("part_model", partModel);
//            if(1 == taskType){
//                //③　如果任务类型为1配盘任务，调用“返回配盘目标托盘位置方法”，如果返回值中的code等于1正确返回托盘位置。跳出循环。
//                int code = returnPalletForMatching(standardParts,station3,targetPalletBasic,sourcePalletBasic,fileName);
//                if(1 == code){
//                    break;
//                }else{
//                    noPalletPartModelCount++;
//                    continue;
//                }
//            }else if(2 == taskType){
//                //④　如果任务类型为2合盘任务，调用“返回合盘目标托盘位置方法”，如果返回值中的code等于1正确返回托盘位置。跳出循环。
//            }
//
//        }
//        //返回托盘信息json文件名
//        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
//        String writeFileName = sdfsss.format(new Date()) + "_returnMatchingPallet.json";
//
//        //返回托盘信息json文件内容
//        JSONObject writeJsonObject = new JSONObject();
//
//        JSONObject writeDataJsonObject = new JSONObject();
//        writeDataJsonObject.put("station_no3",station3.getStationNo());
//        writeDataJsonObject.put("station_sort_number",station3.getSortNumber());
//
//        writeJsonObject.put("data",writeDataJsonObject);
//
//        //如果所有工件型号都不存在
//        if(notExistPartModelCount == parts.size()){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】所有工件型号都不在来料托盘中", logStationNo, requestData, keyFieldsMap));
//            writeJsonObject.put("status",3);
//            writeJsonObject.put("message","所有工件型号都不在来料托盘中");
//            //TODO ③　调用“JSON报文写文件公共方法”将JSON报文放置到视觉共享文件夹下的机器人或桁架目录下。结束处理。
//            return;
//        }
//
//        //如果任务类型为1配盘任务，并且所有工件都无法找到托盘位置
//        if(noPalletPartModelCount == parts.size() && 1 == taskType){
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】目标托盘无可用位置", logStationNo, requestData, keyFieldsMap));
//            writeJsonObject.put("status",2);
//            writeJsonObject.put("message","无可用托盘");
//            //TODO ③　调用“JSON报文写文件公共方法”将JSON报文放置到视觉共享文件夹下的机器人或桁架目录下。结束处理。
//            //TODO ④　调用“ATS向LES申请拉走托盘”接口，结束处理。
//            return;
//        }
//
//        log.info(logService.formatMap("向视觉子系统成功发送托盘位置信息", logStationNo, requestData, keyFieldsMap));

    }

    /**
     * 4.2.2.返回配盘目标托盘位置方法
     *
     * @param standardParts     标准工件实体
     * @param station3          三级工位实体
     * @param targetPalletBasic 目标托盘基础信息实体
     * @param sourcePalletBasic 来料托盘基础信息实体
     * @param fileName          文件名称
     * @return int code:1已找到托盘位置；2未查找到托盘位置；3超重；4数据异常
     */
    public Map<String, String> returnPalletForMatching(StandardParts standardParts, Station station3, PalletBasic targetPalletBasic,
                                                       PalletBasic sourcePalletBasic, String fileName) {
        String logStationNo = station3.getStationNoL1();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();

        Map<String, String> resultMap = new HashMap<>();
        resultMap.put("code", "2");
        resultMap.put("palletPostStackPartId", "");
        //判断是否超重
        PalletType palletType = palletTypeService.findByID(targetPalletBasic.getPallet_type_id());
        double maxWeight = palletType.getMax_weight();
        double partWeight = standardParts.getPart_weight();
        double nowWeight = targetPalletBasic.getPalletized_weight();
        if (nowWeight + partWeight > maxWeight) {
            resultMap.put("code", "3");
            resultMap.put("palletPostStackPartId", "");
            return resultMap;
        }
        //（1）获取托盘位置Map<String,String>。
        // 调用“返回托盘已有位置”方法。
        resultMap = returnExistingPalletForMatching(standardParts, station3, targetPalletBasic, sourcePalletBasic);
        // 如果“获取托盘已有位置”返回值中code不等于1已找到托盘位置，
        String resultCode = resultMap.get("code");
        if (!"1".equals(resultCode)) {
            // 调用“返回托盘新位置”方法。如果未查找到托盘位置，
            // 返回Map中的code，结束处理。
            resultMap = returnNewPalletForMatching(standardParts, station3, targetPalletBasic, sourcePalletBasic);
        }

        return resultMap;
//       //①　获取托盘已码放信息和托盘预码放信息。
//        // 通过返回托盘位置Map中的palletPostStackPartId从托盘已码放信息表和托盘预码放信息表中获取
//        String palletPostStackPartId = resultMap.get("palletPostStackPartId");
//        PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPartId);
//        PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(palletPostStackPartId);
//        //②　获取配盘合盘工件实时表数据matchingPartRealTimesList。通过“配盘合盘工件实时表”查询。
//        //查询条件：
//        //来料托盘编号等于入参“来料托盘基础信息”（sourcePalletBasic）的托盘编号
//        //三级工位编号等于入参“三级工位实体”的工位编号；
//        //工件型号等于前面步骤获取“托盘已码放工件信息实体”的工件型号；
//        //目标托盘编号等于入参“目标托盘基础信息实体”的托盘编号；
//        //码盘状态不等于5码盘成功
//        //排序条件：按层号正序；按工件序号正序。
//        List<MatchingPartRealtimes> matchingPartRealtimesList = matchingPartRealtimesService.getMatchingPartRealtimes(
//                standardParts.getPart_model(),null,null,station3.getStationNo(),sourcePalletBasic.getPallet_no(),
//                targetPalletBasic.getPallet_no(),0,true);
//        MatchingPartRealtimes matchingPartRealtimes = null;
//        if(matchingPartRealtimesList != null && matchingPartRealtimesList.size() > 0){
//            matchingPartRealtimes = matchingPartRealtimesList.get(0);
//        }else{
//            log.error(logService.formatMap("从视觉子系统接收【请求工件托盘位置信息】未查找到实时数据", logStationNo, "", keyFieldsMap));
//            return 2;
//        }
//        PalletPosition palletPosition = palletPositionService.findByID(targetPalletBasic.getPallet_position_id());
//        //③　根据接口文档组装JSON报文，报文文件名{yyyyMMddHHmmssSSS}_returnMatchingPallet.json。
//        //返回托盘信息json文件名
//        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
//        String writeFileName = sdfsss.format(new Date()) + "_returnMatchingPallet.json";
//
//        JSONObject writePalletJsonObject = new JSONObject();
//        writePalletJsonObject.put("pallet_no",targetPalletBasic.getPallet_no());
//        writePalletJsonObject.put("is_first_used",targetPalletBasic.getIs_first_use());
//        writePalletJsonObject.put("pallet_position_no",targetPalletBasic.getPallet_position_id());
//        writePalletJsonObject.put("pallet_sort_number",palletPosition.getPallet_short_name());
//        writePalletJsonObject.put("pallet_post_stack_part_id",palletPostStackPartId);
//        writePalletJsonObject.put("put_rotation_angle",palletPreStackPart.getPut_rotation_angle());
//        writePalletJsonObject.put("put_x_mm",palletPreStackPart.getPut_x());
//        writePalletJsonObject.put("put_y_mm",palletPreStackPart.getPut_y());
//        writePalletJsonObject.put("put_height_mm",palletPreStackPart.getPut_height());
//        writePalletJsonObject.put("placement_direction",0);
//
//        JSONObject writeDataJsonObject = new JSONObject();
//        writeDataJsonObject.put("station_no3",station3.getStationNo());
//        writeDataJsonObject.put("station_sort_number",station3.getSortNumber());
//        writeDataJsonObject.put("part_model",matchingPartRealtimes.getPart_model());
//        writeDataJsonObject.put("sort_number",matchingPartRealtimes.getSort_number());
//        writeDataJsonObject.put("sucker_no","");
//        writeDataJsonObject.put("slide_no","");
//        writeDataJsonObject.put("pallet",writePalletJsonObject);
//
//        //返回托盘信息json文件内容
//        JSONObject writeJsonObject = new JSONObject();
//        writeJsonObject.put("status",0);
//        writeJsonObject.put("message","成功");
//        writeJsonObject.put("data",writeDataJsonObject);
//        //TODO ③　调用“JSON报文写文件公共方法”将JSON报文放置到视觉共享文件夹下的机器人或桁架目录下。
//
//        return 1;
    }

    /**
     * 4.2.4.返回配盘目标托盘已有位置方法
     *
     * @param standardParts     标准工件实体
     * @param station3          三级工位实体
     * @param targetPalletBasic 目标托盘基础信息实体
     * @param sourcePalletBasic 来料托盘基础信息实体
     * @return Map<String   ,       String>
     * 返回值Key和value说明：
     * key : value
     * code : 1已找到托盘位置,2未找到托盘位置
     * palletPostStackPartId : 如果未找到托盘位置该值为空字符串
     */

    public Map<String, String> returnExistingPalletForMatching(StandardParts standardParts, Station station3,
                                                               PalletBasic targetPalletBasic, PalletBasic sourcePalletBasic) {
        Map<String, String> resultMap = new HashMap<>();
        resultMap.put("code", "2");
        resultMap.put("palletPostStackPartId", "");
        //（1）判断是否第一次使用，
        // 通过入参目标托盘基础信息实体targetPalletBasic的是否第一次使用（is_first_use）字段判断。
        // 如果是否第一次使用（is_first_use）等于1是，
        // 返回Map，code等于2；palletPostStackPartId等于空字符串，结束处理。
        int isFirstUse = targetPalletBasic.getIs_first_use();
        if (1 == isFirstUse) {
            resultMap.put("code", "2");
            resultMap.put("palletPostStackPartId", "");
            return resultMap;
        }
        //（2）获取托盘已码放工件信息。查询条件：
        // 托盘基础信息表id（pallet_basic_id）等于入参目标托盘基础信息实体targetPalletBasic的ID；
        // 放置工件型号（part_model）等于入参标准工件实体的工件型号。
        List<PalletPostStackPart> palletPostStackPartList = palletPostStackPartService.getPalletPostStackPartInfos(
                targetPalletBasic.getId(), standardParts.getPart_model(), null);

        PalletPostStackPart palletPostStackPart = null;
        if (palletPostStackPartList != null && palletPostStackPartList.size() > 0) {
            palletPostStackPart = palletPostStackPartList.get(0);
        } else {
            // 如果获取的托盘已码放工件信息为空（palletPostStackPart等于null），
            // 返回Map，code等于2；palletPostStackPartId等于空字符串，结束处理。
            resultMap.put("code", "2");
            resultMap.put("palletPostStackPartId", "");
            return resultMap;
        }
        double suckerHeight = 0.0;

        //（3）验证位置是否可用。
        // 调用“验证托盘工件位置是否可码放”（verifyPositionUsable）方法，

        PartInPallet partInPallet = palletizerStrategy4.verifyPositionUsable(standardParts, palletPostStackPart, targetPalletBasic, null, station3);
        suckerHeight = partInPallet.getSuckerPutHeight();
        if (suckerHeight == -1) {
            // 如果返回值等于-1，返回Map，code等于2；palletPostStackPartId等于空字符串，结束处理。
            resultMap.put("code", "2");
            resultMap.put("palletPostStackPartId", "");
            return resultMap;
        }
        //（4）更新托盘预码放等相关信息。调用“更新配盘目标托盘预码放信息”接口。
        PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());
        PalletType palletType = palletTypeService.findByID(targetPalletBasic.getPallet_type_id());
        double part_thickness = standardParts.getPart_thickness();
        double part_weight = standardParts.getPart_weight();
        double max_height = palletType.getMax_height();
        //更新托盘已码放工件表
        palletPostStackPart.setPre_palletized_qty(palletPostStackPart.getPre_palletized_qty() + 1);
        palletPostStackPart.setPre_end_time(new Date());
        palletPostStackPart.setPre_palletized_height(palletPostStackPart.getPre_palletized_height() + part_thickness);
        if ((palletPostStackPart.getPre_palletized_height() + part_thickness) > max_height) {
            palletPostStackPart.setIs_pre_full(1);
        }
        palletPostStackPart.setIs_first_use(0);
        //更新托盘预码放工件表
        palletPreStackPart.setPut_height(suckerHeight);
        //更新目标托盘基础信息表
        targetPalletBasic.setPre_qty(targetPalletBasic.getPre_qty() + 1);
        targetPalletBasic.setPre_weight(targetPalletBasic.getPre_weight() + part_weight);

        updatePreStackInfo(targetPalletBasic, palletPreStackPart, palletPostStackPart);
        //（5）返回Map，code等于1；palletPostStackPartId等于前面步骤获取的托盘已码放工件信息ID。
        resultMap.put("code", "1");
        resultMap.put("palletPostStackPartId", palletPostStackPart.getId());
        return resultMap;
    }

    /**
     * 4.2.5.返回配盘目标托盘新位置方法
     *
     * @param standardParts     标准工件实体
     * @param station3          三级工位实体
     * @param targetPalletBasic 目标托盘基础信息实体
     * @param sourcePalletBasic 来料托盘基础信息实体
     * @return Map<String   ,       String>
     * 返回值Key和value说明：
     * key : value
     * code : 1已找到托盘位置,2未找到托盘位置,4数据错误
     * palletPostStackPartId : 如果未找到托盘位置该值为空字符串
     */

    public Map<String, String> returnNewPalletForMatching(StandardParts standardParts, Station station3,
                                                          PalletBasic targetPalletBasic, PalletBasic sourcePalletBasic) {
        //日志相关内容
        String logStationNo = station3.getStationNoL1();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        String msg = "";

        Map<String, String> resultMap = new HashMap<>();
        resultMap.put("code", "2");
        resultMap.put("palletPostStackPartId", "");
        resultMap.put("msg", msg);

        //（1）获取托盘放置方式put_part_type。从入参“目标托盘基础信息实体”获取。
        int put_part_type = targetPalletBasic.getPut_part_type();
        //（2）获取当前托盘上所有工件的已码放高度partMap。
        // 如果前面步骤获取的“获取托盘放置方式”（put_part_type）等于2凌空计算最小高度放置工件。
        // 根据入参托盘基础信息实体ID从“托盘已码放工件信息表”中所有的工件的已码放高度列表。
        // 遍历列表，将工件位置号作为key，已码放高度作为value，存入“当前托盘上所有工件的已码放高度”（partMap）中。
        Map<Integer, Double> partHightMap = new HashMap<>();
        if (2 == put_part_type) {
            List<PalletPostStackPart> postStackPartList = palletPostStackPartService.findListByField("pallet_basic_id", targetPalletBasic.getId());
            for (PalletPostStackPart palletPostStackPart : postStackPartList) {
                partHightMap.put(palletPostStackPart.getPart_position_no(), palletPostStackPart.getPalletized_height());
            }
        }
        //（3）获取工件安全距离网格等级safeDistanceGrids。
        // 该值等于入参“目标托盘基础信息实体”的“工件间安全距离”属性与“系统参数工件间安全距离”的比值。
        int partInterval = StringUtils.getIntegerValue(palletPostStackPartService.getParam("part_interval"));
        int safeDistanceGrids = targetPalletBasic.getPart_interval() / partInterval;
        //（4）获取工件网格占用情况。调用“调取缓存数据通用方法”中getPartGridData方法获取。
        //参数说明：
        //工件型号（partModel）等于入参标准工件实体的工件型号；
        //安全距离网格数（safeDistanceGrids）等于前面步骤获取的“工件安全距离网格等级”（safeDistanceGrids）；
        //使用端拾器的组合主键（includeSuckerPK）等于为一级工位编号；
        //磁吸安全距离网格数（suckerSafeDistanceGrids）：如果前面步骤获取的“托盘放置方式”等于3按当前垛高度放置工件，“磁吸安全距离网格数”等于“安全距离网格数”；否则，“磁吸安全距离网格数”等于0。
        String stationNoL1 = station3.getStationNoL1();
        String includeSuckerPK = stationNoL1;
        int suckerSafeDistanceGrids = 0;
        if (3 == put_part_type) {
            suckerSafeDistanceGrids = safeDistanceGrids;
        }
        String part_model = standardParts.getPart_model();

        JSONObject partGridData = palletBasicService.getPartGridData(part_model, safeDistanceGrids, includeSuckerPK, suckerSafeDistanceGrids, stationNoL1);
        if (partGridData == null || partGridData.isEmpty()) {
            msg = "【配盘寻找托盘新位置方法】调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口获取数据失败，返回数据为空";
            log.error(logService.formatMap(msg, logStationNo, keyFieldsMap));
            resultMap.put("code", "4");
            resultMap.put("palletPostStackPartId", "");
            resultMap.put("msg", msg);
            return resultMap;
        }
        Integer code = partGridData.getInteger("code");
        if (code != 0) {
            msg = "【配盘寻找托盘新位置方法】调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口获取数据失败," + partGridData.getString("message");
            log.error(logService.formatMap(msg, logStationNo, keyFieldsMap));
            resultMap.put("code", "4");
            resultMap.put("palletPostStackPartId", "");
            resultMap.put("msg", msg);
            return resultMap;
        }

        //（5）获取托盘网格占用情况。
        // 调用“调取缓存数据通用方法”中getPalletGridData方法获取托盘网格占用情况。
        // 参数说明：托盘编号（palletNo）等于入参“目标托盘基础信息实体”的“托盘编号”属性。
        JSONObject palletGridData = palletBasicService.getPalletGridData(targetPalletBasic.getPallet_no(), stationNoL1);
        if (palletGridData == null || palletGridData.size() <= 0) {
            msg = "【配盘寻找托盘新位置方法】调用返回托盘网格占用情况size为0";
            log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
            resultMap.put("code", "4");
            resultMap.put("palletPostStackPartId", "");
            resultMap.put("msg", msg);
            return resultMap;
        }
        //（6）获取托盘四角网格号。
        //①　托盘上方在父托盘网格行号 = 1；
        //②　托盘下方在父托盘网格行号 = 托盘宽度/ 实物托盘工件间安全距离，向下取整；
        //③　托盘左方在父托盘网格列号 = 1；
        //④　托盘右方在父托盘网格列号 =  托盘长度 / 实物托盘工件间安全距离，向下取整。
        PalletType palletType = palletTypeService.findByID(targetPalletBasic.getPallet_type_id());
        Double length = palletType.getLength();//托盘长度
        Double width = palletType.getWidth();//托盘宽度
        Map<String, Object> rowAncColMap = new HashMap<>();
        rowAncColMap.put("x_left_parent_pallet_col", 1);
        rowAncColMap.put("x_right_parent_pallet_col", (int) (length / partInterval));
        rowAncColMap.put("y_top_parent_pallet_row", 1);
        rowAncColMap.put("y_bottom_parent_pallet_row", (int) (width / partInterval));

        int palletTopRow = StringUtils.getIntegerValue(rowAncColMap.get("y_top_parent_pallet_row"));
        int palletBottomRow = StringUtils.getIntegerValue(rowAncColMap.get("y_bottom_parent_pallet_row"));
        int palletLeftCol = StringUtils.getIntegerValue(rowAncColMap.get("x_left_parent_pallet_col"));
        int palletRightCol = StringUtils.getIntegerValue(rowAncColMap.get("x_right_parent_pallet_col"));

        //（7）获取工件0度的x方向和y方向补偿量。
        //①　offsetX = 工件占用网格列数*工件间安全距离-工件横向长度;
        //②　offsetY = 工件占用网格行数*工件间安全距离-工件纵向长度;
        double offsetX;
        double offsetY;
        JSONArray placeParamsList = partGridData.getJSONArray("placeParams");
        if (placeParamsList != null && !placeParamsList.isEmpty()) {
            JSONObject firstPartGridDataJson = placeParamsList.getJSONObject(0);
            double partLandscape = firstPartGridDataJson.getDouble("partLandscape");//工件横向长度
            double partPortrait = firstPartGridDataJson.getDouble("partPortrait");//工件纵向长度
            int areaRows = firstPartGridDataJson.getInteger("areaRows");
            int areaCols = firstPartGridDataJson.getInteger("areaCols");
            offsetX = areaCols * partInterval - partLandscape;
            offsetY = areaRows * partInterval - partPortrait;
        } else {
            msg = "【配盘寻找托盘新位置方法】返回工件占用网格、周围安全距离、端拾器占用网格情况placeParams为空";
            log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
            resultMap.put("code", "4");
            resultMap.put("palletPostStackPartId", "");
            resultMap.put("msg", msg);
            return resultMap;
        }


        //（8）循环获取托盘新位置。遍历工件放置参数列表placeParamsList，执行以下逻辑：
        Double partAngle = 0.0;//查找工件位置使用的旋转角度
        //工件放置角度为0°时的工件网格占用情况的二维字节数组
        int[][] partGridDataByte = JSON.parseObject(JSON.toJSONString(partGridData.getJSONArray("gridData")), int[][].class);
//        Object[] objects = null;
        PartInPallet partInPallet = new PartInPallet();
        int partOutPalletCount = 1;
        JSONObject partGridDataJson = null;
        for (int i = 0; i < placeParamsList.size(); i++) {
            partAngle = (double) (i * 90);
            partGridDataJson = placeParamsList.getJSONObject(i);
            Boolean available = partGridDataJson.getBoolean("available");//该工件放置角度的相关参数是否可用
            if (!available) {
                continue;
            }

            //如果该放置工件角度的相关参数是否可用为true，调用“转换工件二维数组”方法，获取转换后的二维数组，再次调用“根据放置工件方式寻找位置方法”
            log.debug(logService.formatMap("【配盘寻找托盘新位置方法】将工件二维数组旋转【" + partAngle + "】度", logStationNo, keyFieldsMap));
            //工件根据放置角度旋转后工件网格占用情况的二维字节数组
            int[][] partMatrix = palletizerStrategySub.transitionArray(partGridDataByte, partAngle, stationNoL1);
            //托盘网格占用情况的二维字节数组
            int[][] palletMatrix = JSON.parseObject(JSON.toJSONString(palletGridData.getJSONArray("gridData")), int[][].class);
            //工件第一个网格行号 从1开始
            int firstGridRow = StringUtils.getIntegerValue(partGridDataJson.get("firstGridRow"));
            //工件第一个网格列号 从1开始
            int firstGridColumn = StringUtils.getIntegerValue(partGridDataJson.get("firstGridColumn"));
            //工件水平方向跨区域数
            int areaRows = StringUtils.getIntegerValue(partGridDataJson.get("areaRows"));
            //工件垂直方向跨区域数
            int areaCols = StringUtils.getIntegerValue(partGridDataJson.get("areaCols"));

            //查找托盘位置。
            //如果放置工件方式是1，调用“不考虑端拾器及其安全距离放置工件方法”。端拾器放置高度为入参托盘基础信息实体中的端拾器固定释放高度。
            double suckerMaxHeight = targetPalletBasic.getSucker_fixed_height();     //当前托盘端拾器动态最大释放高度
            double partThickness = standardParts.getPart_thickness();
//            objects = new Object[0];

            if (1 == put_part_type) {
                partInPallet = palletizerStrategy4.alongShapePattern1(palletMatrix, partMatrix, firstGridRow, firstGridColumn,
                        areaRows, areaCols, safeDistanceGrids, suckerMaxHeight, palletTopRow, palletBottomRow,
                        palletLeftCol, palletRightCol, null);
            } else if (2 == put_part_type) {
                //如果放置工件方式是2，调用“考虑端拾器及其安全距离与周边工件放置高度放置工件方法”，
                //其中入参“当前托盘端拾器动态最大释放高度”为入参托盘基础信息实体中“当前托盘端拾器动态最大释放高度”，
                // 如果“当前托盘端拾器动态最大释放高度”为0，那么给方法入参“当前托盘端拾器动态最大释放高度”传入9999
                suckerMaxHeight = targetPalletBasic.getSucker_max_height() == 0 ? 9999 : targetPalletBasic.getSucker_max_height();
                partInPallet = palletizerStrategy4.alongShapePattern2(palletMatrix, partMatrix, firstGridRow, firstGridColumn,
                        areaRows, areaCols, safeDistanceGrids, partHightMap, suckerMaxHeight, partThickness,
                        palletType.getHeight(), palletTopRow, palletBottomRow, palletLeftCol, palletRightCol, null);
            } else if (3 == put_part_type) {
                //如果放置工件方式是3，调用“考虑端拾器及其安全距离与其他摞或托盘边缘碰撞放置工件方法”。
                partInPallet = palletizerStrategy4.alongShapePattern3(palletMatrix, partMatrix, firstGridRow, firstGridColumn,
                        areaRows, areaCols, safeDistanceGrids, partThickness, palletType.getHeight(), palletTopRow,
                        palletBottomRow, palletLeftCol, palletRightCol, null);

            }
//            Object object0 = objects[0];
//            Object object2 = objects[2];
//            if (object2.equals(-1)) {
            if (partInPallet.getFindResult() == FindPalletPositionResultEnum.SUCKER_HIT_OTHER_PILES
                    || partInPallet.getFindResult() == FindPalletPositionResultEnum.SUCKER_HIT_BORDER) {
                msg = "【配盘寻找托盘新位置方法】端拾器与工件重合";
                log.debug(logService.formatMap(msg, logStationNo, "", keyFieldsMap));
//            } else if (object2.equals(-2)) {
            } else if (partInPallet.getFindResult() == FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET) {
                msg = "【配盘寻找托盘新位置方法】当前工件角度，工件尺寸大于托盘尺寸";
                log.debug(logService.formatMap(msg, logStationNo, "", keyFieldsMap));
                partOutPalletCount++;
            }
//            if(!object0.equals(0)){
            if (partInPallet.getFindResult() == FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION) {
//                List<Object> list = new ArrayList<Object>(Arrays.asList(objects));
//                list.add(areaRows);
//                list.add(areaCols);
//                objects = list.toArray();
                break;
            }
//            objects = null;
            if (standardParts.getGrab_type() == 2) {
                break;
            }
        }
//        if(objects == null){
        if (partInPallet.getFindResult() != FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION) {
            if (partOutPalletCount == placeParamsList.size()) {
                msg = "【配盘寻找托盘新位置方法】当前工件所有角度，工件尺寸大于托盘尺寸";
                log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
            } else {
                msg = "【配盘寻找托盘新位置方法】无可用托盘";
                log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
            }
            resultMap.put("code", "2");
            resultMap.put("palletPostStackPartId", "");
            resultMap.put("msg", msg);
            return resultMap;
        }

        //（10）准备托盘已码放工件信息表数据和预码放工件信息表数据
        PalletPosition palletPosition = palletPositionService.findByID(targetPalletBasic.getPallet_position_id());
        int grab_type = standardParts.getGrab_type();

        //计算工件在托盘中的位置、放置点在托盘中的位置
        //objectList说明： 0：工件第一个网格行号
        //                1：工件第一个网格列号
        //                2：端拾器放置高度
        //                3：工件跨行数
        //                4：工件跨列数
        //                5：placeAngle
        //                6：placeSuckerAngle
        //                7：placeSuckerAngle2
        Object[] objects = new Object[5];
        objects[0] = partInPallet.getFirstGridRow();
        objects[1] = partInPallet.getFirstGridColumn();
        objects[2] = partInPallet.getSuckerPutHeight();
        objects[3] = partInPallet.getAreaRows();
        objects[4] = partInPallet.getAreaCols();
        List<Object> objectList = new ArrayList<>(Arrays.asList(objects));
        //旋转角度 四舍五入保留两位小数
        double placeSuckerAngle = partGridDataJson.getDouble("placeSuckerAngle");
        BigDecimal placeSuckerAngleB = new BigDecimal(placeSuckerAngle);
        double placeSuckerAngleSave = placeSuckerAngleB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();

        double placeSuckerAngle2 = partGridDataJson.getDouble("placeSuckerAngle2");
        BigDecimal placeSuckerAngle2B = new BigDecimal(placeSuckerAngle2);
        double placeSuckerAngle2Save = placeSuckerAngle2B.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();

        objectList.add(partGridDataJson.getDouble("placeAngle"));
        objectList.add(placeSuckerAngleSave);
        objectList.add(placeSuckerAngle2Save);

        Integer firstGridRow = StringUtils.getIntegerValue(objectList.get(0));
        Integer firstGridColumn = StringUtils.getIntegerValue(objectList.get(1));
        Integer areaRows = StringUtils.getIntegerValue(objectList.get(3));
        Integer areaCols = StringUtils.getIntegerValue(objectList.get(4));
        double putX = partGridDataJson.getDoubleValue("putX");
        double putY = partGridDataJson.getDoubleValue("putY");
        double putX2 = partGridDataJson.getDoubleValue("putX2");
        double putY2 = partGridDataJson.getDoubleValue("putY2");
        msg = "【返回托盘新位置】工件在托盘中的第一个网格行号【" + firstGridRow + "】,第一个网格列号【" + firstGridColumn + "】";
        log.debug(logService.formatMap(msg, stationNoL1, null, null));

        //(12)调用“计算码放坐标”方法。其中入参基于工件左上角的x坐标、 put_y 基于工件左上角的y坐标从以上步骤返回值中获取。
        //入参：
        // firstGridRow 工件第一个网格行号、
        // firstGridColumn 工件第一个网格列号、
        // standardPart   标准工件实体、
        // put_x 基于工件左上角的x坐标、
        // put_y 基于工件左上角的y坐标、
        // palletBasic 托盘基础信息
        msg = "【返回托盘新位置】工件在托盘中X补偿值【" + offsetX + "】,Y补偿值【" + offsetY + "】,使用工件网格旋转角度【" + partAngle + "】";
        log.debug(logService.formatMap(msg, stationNoL1, null, null));
        double[] partInPalletTopLeftCoordArray = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn,
                putX, putY, offsetX, offsetY, partAngle, targetPalletBasic);
        msg = "【返回托盘新位置】工件在托盘中的左上角X坐标【" + partInPalletTopLeftCoordArray[0] + "】,左上角Y坐标【" +
                partInPalletTopLeftCoordArray[1] + "】";
        log.debug(logService.formatMap(msg, stationNoL1, null, null));

        //计算工件左上角基于原点坐标
        double xOffset = 0.0;
        int originPosition = palletPosition.getOrigin_position();
        Integer palletStopMode = station3.getVirtualPalletStopMode();
        msg = "【返回托盘新位置】托盘长【" + length + "】,托盘宽【" + width + "】,托盘原点位置【" + originPosition + "】,托盘停靠方式【" +
                palletStopMode + "】";
        log.debug(logService.formatMap(msg, stationNoL1, null, null));
        double[] partInPalletCoordArray = returnPartService.coordConvert(partInPalletTopLeftCoordArray[0], partInPalletTopLeftCoordArray[1],
                length, width, originPosition, xOffset, palletStopMode);
        msg = "【返回托盘新位置】工件在托盘中基于原点X坐标【" + partInPalletCoordArray[0] + "】,Y坐标【" + partInPalletCoordArray[1] + "】";
        log.debug(logService.formatMap(msg, stationNoL1, null, null));

        //计算放置点坐标基于原点坐标
        double[] partInPalletGrapCoordArray = returnPartService.coordConvert(partInPalletTopLeftCoordArray[2], partInPalletTopLeftCoordArray[3],
                length, width, originPosition, xOffset, palletStopMode);

        //计算双抓工件第二个放置点坐标基于原点坐标
        double[] partInPalletGrapCoord2Array = new double[]{0, 0};
        //如果入参标准工件实体中“抓取工件类型”为2（桁架双抓），使用第 (8) 步返回值中的“端拾器2 基于工件左上角的放置点坐标 X”、“端拾器 2 基于工件左上角的放置点坐标Y”再次调用“计算码放坐标”方法。
        if (grab_type == 2) {
            double[] distributePalletLocation2 = palletizerStrategySub.distributePalletLocation(firstGridRow,
                    firstGridColumn, putX2, putY2, offsetX, offsetY, partAngle, targetPalletBasic);
            //    如果入参标准工件实体中“抓取工件类型”为2（桁架双抓），将上一步获取的第二套数据也要调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”方法转换坐标。
            partInPalletGrapCoord2Array = returnPartService.coordConvert(distributePalletLocation2[2], distributePalletLocation2[3],
                    length, width, originPosition, xOffset, palletStopMode);
        }

        //准备托盘预码放工件表信息
        String palletPostStackPartId = UUIDGenerator.getUUID();
        PalletPreStackPart palletPreStackPart = new PalletPreStackPart();
        //获取当前托盘最大工件位置号。根据托盘编号查询“托盘预码放工件信息表”数据，获取最大工件位置号。
        List<Map<String, Object>> partPositionNoInfo = palletPreStackPartService.findMaxPartPositionNo(targetPalletBasic.getId(), null);
        int max_part_position_no = StringUtils.getIntegerValue(partPositionNoInfo.get(0).get("max_part_position_no"));

        palletPreStackPart.setId(palletPostStackPartId);
        palletPreStackPart.setPart_model(part_model);
        palletPreStackPart.setPallet_basic_id(targetPalletBasic.getId());
        palletPreStackPart.setPart_position_no(max_part_position_no + 1);
        palletPreStackPart.setFirst_grid_row(firstGridRow);
        palletPreStackPart.setFirst_grid_column(firstGridColumn);
        palletPreStackPart.setPallet_length(length);
        palletPreStackPart.setPallet_width(width);
        palletPreStackPart.setArea_rows(areaRows);
        palletPreStackPart.setArea_cols(areaCols);
        palletPreStackPart.setIs_over_row(0);
        palletPreStackPart.setIs_over_col(0);
        Double first_grid_x = (Double.parseDouble(firstGridColumn + "") - 1) * Double.parseDouble(partInterval + "");
        Double first_grid_y = (Double.parseDouble(firstGridRow + "") - 1) * Double.parseDouble(partInterval + "");
        palletPreStackPart.setFirst_grid_x(first_grid_x);
        palletPreStackPart.setFirst_grid_y(first_grid_y);
        palletPreStackPart.setLeft_top_x(partInPalletCoordArray[0]);
        palletPreStackPart.setLeft_top_y(partInPalletCoordArray[1]);
        palletPreStackPart.setPut_x(partInPalletGrapCoordArray[0]);
        palletPreStackPart.setPut_y(partInPalletGrapCoordArray[1]);
        palletPreStackPart.setPut_x2(partInPalletGrapCoord2Array[0]);
        palletPreStackPart.setPut_y2(partInPalletGrapCoord2Array[1]);
        palletPreStackPart.setPut_height(StringUtils.getDoubleValue(objectList.get(2)));
        palletPreStackPart.setPlace_angle(StringUtils.getDoubleValue(objectList.get(5)));
        palletPreStackPart.setPut_rotation_angle(StringUtils.getDoubleValue(objectList.get(6)));
        palletPreStackPart.setPut_rotation_angle2(StringUtils.getDoubleValue(objectList.get(7)));

        //准备已盘预码放工件表信息
        double part_thickness = standardParts.getPart_thickness();
        double part_weight = standardParts.getPart_weight();
//        String part_flow = standardParts.getPart_flow();
        String part_flow = null;
        double max_height = palletType.getMax_height();
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        palletPostStackPart.setId(palletPreStackPart.getId());
        palletPostStackPart.setPallet_basic_id(targetPalletBasic.getId());
        palletPostStackPart.setPart_model(part_model);
        palletPostStackPart.setPart_position_no(max_part_position_no + 1);
        palletPostStackPart.setFirst_grid_row(firstGridRow);
        palletPostStackPart.setFirst_grid_column(firstGridColumn);
        palletPostStackPart.setPalletized_qty(0);
        palletPostStackPart.setPalletized_height(0.0);
        palletPostStackPart.setPre_palletized_qty(1);
        palletPostStackPart.setStatus(0);
        if ((part_thickness * 2) > max_height) {
            palletPostStackPart.setIs_pre_full(1);
        } else {
            palletPostStackPart.setIs_pre_full(0);
        }
        palletPostStackPart.setIs_full(0);
        Date date = new Date();
        palletPostStackPart.setPre_start_time(date);
        palletPostStackPart.setPre_end_time(date);
        palletPostStackPart.setThickness(part_thickness);
        palletPostStackPart.setWeight(part_weight);
        palletPostStackPart.setPre_palletized_height(part_thickness);
        if (1 == palletPreStackPart.getPart_position_no()) {
            palletPostStackPart.setIs_first_use(1);
        } else {
            palletPostStackPart.setIs_first_use(0);
        }
        palletPostStackPart.setPlace_angle(StringUtils.getDoubleValue(objectList.get(5)));
        palletPostStackPart.setSuckerPlacementHeight(StringUtils.getDoubleValue(objectList.get(2)));

        //准备目标托盘基础信息数据
        double emptyGridRate = targetPalletBasic.getEmpty_grid_rate();
        JSONObject jsonObject = standardPartsService.assignPartGridDataInPallet(
                targetPalletBasic.getPallet_no(), max_part_position_no + 1,
                palletPostStackPart.getFirst_grid_row(),
                palletPostStackPart.getFirst_grid_column(),
                part_model,
                palletPostStackPart.getPlace_angle(),
                station3.getStationNoL1());
        if (jsonObject != null && !jsonObject.isEmpty() && jsonObject.getInteger("code") == 0) {
            emptyGridRate = jsonObject.getDoubleValue("emptyGridRate");
        } else {
            JSONObject palletGridDataJson = palletBasicService.getPalletGridData(targetPalletBasic.getPallet_no(), station3.getStationNoL1());
            if (palletGridDataJson != null && !palletGridDataJson.isEmpty() && palletGridDataJson.getInteger("code") == 0) {
                emptyGridRate = palletGridData.getDouble("emptyGridRate");
            } else {
                msg = "【配盘寻找托盘新位置方法】调用返回托盘网格占用情况数据异常";
                log.debug(logService.formatMap(msg, stationNoL1, keyFieldsMap));
                resultMap.put("code", "4");
                resultMap.put("palletPostStackPartId", "");
                resultMap.put("msg", msg);
                return resultMap;
            }
        }

        if (1 == palletPreStackPart.getPart_position_no()) {
            targetPalletBasic.setPart_flow(part_flow);
        }
        targetPalletBasic.setEmpty_grid_rate(emptyGridRate);
        targetPalletBasic.setIs_pre_palletized(1);
        targetPalletBasic.setPre_qty(targetPalletBasic.getPre_qty() + 1);
        targetPalletBasic.setPre_weight(targetPalletBasic.getPre_weight() + part_weight);


        //（4）更新托盘预码放等相关信息。调用“更新配盘目标托盘预码放信息”接口。
        updatePreStackInfo(targetPalletBasic, palletPreStackPart, palletPostStackPart);
        //（5）返回Map，code等于1；palletPostStackPartId等于前面步骤获取的托盘已码放工件信息ID。
        resultMap.put("code", "1");
        resultMap.put("palletPostStackPartId", palletPostStackPart.getId());
        return resultMap;

    }

    /**
     * 4.2.6.更新配盘目标托盘预码放信息
     *
     * @param targetPalletBasic   目标托盘基础信息实体
     * @param palletPreStackPart  托盘预码放工件信息实体
     * @param palletPostStackPart 托盘已码放工件信息实体
     * @returnint 1完成更新；2异常更新失败；
     */
    public int updatePreStackInfo(PalletBasic targetPalletBasic, PalletPreStackPart palletPreStackPart,
                                  PalletPostStackPart palletPostStackPart) {

        //（3）更新托盘预码放工件信息。
        palletPreStackPartService.save(palletPreStackPart);
        //（4）更新托盘已码放工件信息。
        palletPostStackPartService.save(palletPostStackPart);
        //（5）更新目标托盘基础信息。
        palletBasicService.save(targetPalletBasic);
        return 1;
    }

}
