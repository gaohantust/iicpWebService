package com.tjpd.matching.vision.sourcepallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepalletpartmodeldetail.domain.SourcePalletPartModelDetail;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.taskLayers.domain.TaskLayers;
import com.tjpd.matching.taskLayers.service.TaskLayersService;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class SendSourcePalletPartsService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(SendSourcePalletPartsService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private TaskLayersService taskLayersService;//生产任务层数表
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;//配盘合盘工件实时表
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;//来料托盘工件型号详情表
    @Autowired
    private StandardPartsService standardPartsService;//标准工件表
    @Autowired
    private TemplateService templateService;
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;//标准工件打码位置表
    @Autowired
    private ReceiveTaskService receiveTaskService;//生产任务表
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;//生产任务目标托盘表


    /**
     * 方法   ：发送来料托盘工件清单
     *
     *
     * 方法参数
     * 生产任务实体 Task task
     * 来料托盘基础信息 PalletBasic sourecePalletBasic
     * 目标托盘基础信息PalletBasic targetPalletBasic
     * 三级工位实体Station station3
     *
     * 返回值：true/false
     *
     * 逻辑：
     *
     */
    public void process(Tasks tasks, PalletBasic sourcePallet, PalletBasic targetPallet, Station station3){
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        int visionOriginPosition = station3.getVisionOriginPosition();
        /**
         * (1)获取任务层数集合List<task_layer> taskLayerList。如果是合盘任务，通过“生产任务层数表”（TASK_LAYERS）获取，
         * 查询条件：任务编号task_no等于入参“生产任务实体”的任务编号；当前层任务状态current_layer_status等于-1已下发（未开始）
         * 或者1执行中；按照层号layer_number正序排序。
         */
        //获取任务层数集合
        List<TaskLayers> taskLayerList = new ArrayList<>();
        //当前任务层，取的任务层数集合中 第一条数据
        TaskLayers currentTaskLayer = null;
        //当前层号
        int currentTaskLayerNo = 0;
        //获取任务类型
        int task_type = tasks.getTask_type();
        if (task_type==0){
            //分拣任务记录错误
            String requestData = JSON.toJSONString(tasks, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap("向视觉子系统发送【来料托盘工件清单】分拣任务类型错误", logStationNo, requestData, keyFieldsMap));
            return;
        }else if (task_type==1){
            //配盘任务
        }else if(task_type==2){
            //合盘任务--获取任务层数集合
            taskLayerList = taskLayersService.findTaskLayers(tasks.getTask_no());
            if (taskLayerList!=null&&taskLayerList.size()>0){
                /**
                 * (2)获取当前执行中的“任务层数实体”（currentTaskLayer）和“任务层号”currentTaskLayerNo。
                 * 根据入参“生产任务实体”判断“任务类型”（task_type）是1配盘任务还是2合盘任务。如果是1配盘任务，
                 * “任务层数实体”为null，“任务层号”currentTaskLayerNo为0。如果是2合盘任务，
                 * 从前面步骤获取的任务层数集合taskLayerList中的第一条数据为“任务层数实体”，“任务层号”为第一条数据的层号。
                 */
                currentTaskLayer =  taskLayerList.get(0);
                currentTaskLayerNo = taskLayerList.get(0).getLayer_number();
            }else{
                //没查到层数需要记录日志报错
                String requestData = JSON.toJSONString(tasks, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap("向视觉子系统发送【来料托盘工件清单】未查询到任务层数信息", logStationNo, requestData, keyFieldsMap));
                return;
            }
        }else{
            //任务类型错误
            String requestData = JSON.toJSONString(tasks, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap("向视觉子系统发送【来料托盘工件清单】分拣任务类型错误", logStationNo, requestData, keyFieldsMap));
            return;
        }
        /**
         * (3)获取需配盘/合盘工件型号集合HashMap<Stri 把ng part_model工件型号,Integer qty该工件型号数量> waitingMatchingModelParts。
         * 根据前面步骤获取的“当前执行中的任务层数”（taskLayer），通过“配盘合盘工件实时表”（MATCHING_PART_REALTIMES）查询，查询条件：
         * “生产任务编号”（task_no）等于入参“生产任务实体”的任务编号，“层号”（layer_number）等于前面步骤获取的“当前执行中的任务层号”
         * （currentTaskLayerNo）；“码盘状态”（status）等于-1未分拣；使用工件型号（part_model）属性分组，计算每种工件型号（part_model）的数量。
         */
        Map<String, Integer> waitingMatchingModelParts = matchingPartRealtimesService.findUpFollowPartModel(currentTaskLayerNo, tasks.getTask_no());
        if (waitingMatchingModelParts==null||waitingMatchingModelParts.size()<=0){
            //打印日志
            String requestData = JSON.toJSONString(tasks, SerializerFeature.WriteMapNullValue);
            log.error(logService.formatMap("向视觉子系统发送【来料托盘工件清单】查询剩余工件数量错误，未查询到信息。", logStationNo, requestData, keyFieldsMap));
            return;
        }
        /**
         * (5)获取来料托盘中所有工件型号信息List<source_pallet_part_model_detail> sourcePalletPartModelList。
         * 根据入参“来料托盘位置编号”（source_pallet_position_no），通过“来料托盘工件型号详情表”SOURCE_PALLET_PART_MODEL_DETAIL查询。
         */
        List<SourcePalletPartModelDetail> sourcePalletPartModelList = sourcePalletPartModelDetailService.findSourcePalletAccordingToPalletNo(sourcePallet.getPallet_no());
        /**
         * (6)组织待发送工件型号JSON数组 partJsonArray。
         * 遍历前面步骤获取的“来料托盘中所有工件型号信息”（sourcePalletPartModelList），
         * 对于集合中的每个sourcePalletPartModel执行以下逻辑：
         */

        //调用来料托盘剩余工件数量方法,获取剩余工件数量赋值给map（公共方法暂时没有，后续补充时记得修改集合名称）集合
        Map<String, Integer> map = new HashMap<>();
        JSONArray partJsonArray = new JSONArray();
        for (SourcePalletPartModelDetail sourcePalletPartModelDetail : sourcePalletPartModelList) {
            //①　创建工件信息变量JsonObject partModelJsonObject。
            JSONObject partModelJsonObject = new JSONObject();
            //②　工件信息partModelJsonObject中增加工件型号part_model属性，值为sourcePalletPartModel的part_model。
            partModelJsonObject.put("part_model",sourcePalletPartModelDetail.getPart_model());
            //③变为⑪
            //④ 工件信息partModelJsonObject中增加该型号工件总数量part_model_total_qty属性，值为sourcePalletPartModel的工件总数量（palletized_qty） - 分拣成功数量（sorted_qty） - 分拣异常数量（abnormal_qty）。
            Integer part_model_total_qty = map.get(sourcePalletPartModelDetail.getPart_model());
            if (part_model_total_qty!=null&&part_model_total_qty.intValue()>0){
                partModelJsonObject.put("part_model_total_qty",part_model_total_qty);
            }
            //⑤　工件信息partModelJsonObject中增加“是否属于配盘/合盘任务”is_in_task属性，如果“需配盘/合盘工件型号集合”waitingMatchingModelParts的key包含sourcePalletPartModel的part_model，“是否属于配盘/合盘任务”is_in_task属性赋值为1（属于配盘/合盘任务），如果不包含，赋值为0（不属于配盘/合盘任务）。
            /**
             * ⑥　工件信息partModelJsonObject中增加“工件需配盘/合盘数量”part_model_need_qty属性，
             * 如果“是否属于配盘/合盘任务”is_in_task为0（不属于配盘/合盘任务），“工件需配盘/合盘数量”part_model_need_qty属性赋值为0；
             * 否则，赋值为“该型号工件总数量”（palletized_qty）和“需配盘/合盘工件型号集合”waitingMatchingModelParts中“该工件型号数量”两个值中较小的值。
             */
            Integer number = waitingMatchingModelParts.get(sourcePalletPartModelDetail.getPart_model());
            if (number != null && number.intValue() > 0) {
                partModelJsonObject.put("is_in_task", 1);
                if (part_model_total_qty.intValue()>number.intValue()){
                    partModelJsonObject.put("part_model_need_qty", part_model_total_qty.intValue());
                }else{
                    partModelJsonObject.put("part_model_need_qty", number.intValue());
                }
            } else {
                partModelJsonObject.put("is_in_task", 0);
                partModelJsonObject.put("part_model_need_qty", 0);
            }
            //⑦　组装part_info属性。根据工件型号，从标准工件表查询标准工件实体，如果标准工件实体为空，记录错误日志，结束处理。
            StandardParts standardPart = standardPartsService.findByID(sourcePalletPartModelDetail.getPart_model());
            if (standardPart==null){
                //记录错误日志
                String requestData = JSON.toJSONString(tasks, SerializerFeature.WriteMapNullValue);
                log.error(logService.formatMap("向视觉子系统发送【来料托盘工件清单】未查询到标准工件信息", logStationNo, requestData, keyFieldsMap));
                return;
            }
            Map<String, Object> part_info = new HashMap<>();
            //标准工件的png图文件名
            part_info.put("img_path",null);
            //工件重量，单位kg，可以不用
            part_info.put("part_weight",standardPart.getPart_weight());
            //工件厚度，单位毫米
            part_info.put("part_thickness",standardPart.getPart_thickness());
            //工件尺寸类型编号
            part_info.put("part_size_type_no",standardPart.getSize_type_no());
            //工件图的缩放系数，固定为1
            part_info.put("scaling_factor",1);
            //工件宽度毫米值
            part_info.put("width_mm",standardPart.getPart_width());
            //工件高度毫米值
            part_info.put("height_mm",standardPart.getPart_length());
            //基于标准工件左上角的工件重心X坐标毫米值
            part_info.put("core_x_mm ",standardPart.getCore_x_base_part());
            //基于标准工件左上角的工件重心Y坐标毫米值
            part_info.put("core_y_mm",standardPart.getCore_y_base_part());
            partModelJsonObject.put("part_info",part_info);
            /**
             * ⑧　工件信息partModelJsonObject中增加“是否双桁架联抬工件”girder_sync_flag属性，
             * 如果标准工件实体中“抓取工件类型”为2（双抓），“是否双桁架联抬工件”girder_sync_flag属性赋值为1（是），否则赋值为0（否）。
             */
            int grab_type = standardPart.getGrab_type();
            if (grab_type==2){
                partModelJsonObject.put("girder_sync_flag",1);
            }else{
                partModelJsonObject.put("girder_sync_flag",0);
            }
            List<Map<String, Object>> templateSuckersInfo = null;
            List<Map<String, Object>> templateFeatureInfo = null;
            List<Map<String, Object>> templateCodeInfo = null;
            //⑨　组装suckers属性（该属性为数组）。调用“组织报文发送模板”中的“端拾器配置信息suckers属性说明”（getTemplateSuckersInfo）方法获取。
            //获取标准工件磁吸模板信息
            templateSuckersInfo = templateService.getTemplateSuckersInfo(sourcePalletPartModelDetail.getPart_model(), station3.getParentId(),null,null,visionOriginPosition,1);
            partModelJsonObject.put("suckers",templateSuckersInfo);
            //⑩　组装feature_points属性（该属性为数组）。调用“组织报文发送模板”中的“局部识别特征点位置信息feature_points属性说明”（getTemplateFeatureInfo）方法获取。
            //获取标准工件特征点模板信息
            templateFeatureInfo = templateService.getTemplateFeatureInfo(sourcePalletPartModelDetail.getPart_model(),null,visionOriginPosition,1);
            partModelJsonObject.put("feature_points",templateFeatureInfo);
            //③-⑪　工件信息partModelJsonObject中增加工件打码内容code_content属性，值为sourcePalletPartModel的code_content字段转换后的数组（code_content为“,”分隔的字符串）。
            // TODO 实体有改动，这段代码会报错，用到此方法时若有错误再沟通 String[] split = sourcePalletPartModelDetail.getCode_content().split(",");
            //打码位置和打码内容信息
            List<Map<String, Object>> codingsList = new ArrayList<>();
            Map<String, Object> codings = new HashMap<>();
            //工件打码内容数组
            List<StandardPartCodings> standardPartCodingTemplateInfo = standardPartCodingsService.getStandardPartCodingTemplateInfo(sourcePalletPartModelDetail.getPart_model());
            standardPartCodingTemplateInfo.forEach(item -> {
                // TODO 实体有改动，这段代码会报错，用到此方法时若有错误再沟通   codings.put("code_content", split);
                codings.put("code_x_mm", item.getCode_x_part());
                codings.put("code_y_mm", item.getCode_y_part());
                codingsList.add(codings);
            });
            partModelJsonObject.put("codings",codingsList);

            //废弃//⑪　更新来料托盘工件型号详情表SOURCE_PALLET_PART_MODEL_DETAIL中的工件总数量、需分拣数量、待分拣数量、分拣成功数量和分拣异常数量。
            partJsonArray.add(partModelJsonObject);
        }
        /**
         * (7)另起线程将相关的所有标准工件图片文件放置到对应机器人或桁架共享文件夹下。调用“发送工件匹配模板”下的“组织报文发送模板”接口。
         */
        /**
         * (8)组装来料托盘工件清单JSON报文文件放置到视觉共享文件夹下的机器人或桁架目录下。来料托盘工件清单JSON报文文件名为{yyyyMMddHHmmssSSS}_sourcePalletParts.json
         */
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("task_no",tasks.getTask_no());
        jsonObject.put("station_no3",station3.getId());
        jsonObject.put("station_no2",station3.getParentId());
        jsonObject.put("source_pallet_position_no",sourcePallet.getId());
        jsonObject.put("source_pallet_no",sourcePallet.getPallet_no());
        jsonObject.put("source_pallet_size_type_no",sourcePallet.getPallet_type_id());
        jsonObject.put("source_pallet_sort_number",station3.getSortNumber());
        jsonObject.put("is_first_used",1);
        jsonObject.put("target_pallet_position_no",targetPallet.getPallet_position_id());
        jsonObject.put("target_pallet_size_type_no",targetPallet.getPallet_type_id());

        jsonObject.put("parts",partJsonArray);
        String logMsg = "";
        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String writeFileName = sdfsss.format(new Date()) + "_sourcePalletParts.json";
        String visionShareFolder = station3.getVisionShareFolder();
        File jsonFile = new File(visionShareFolder + writeFileName);
        try {
            FileUtils.writeStringToFile(jsonFile, JSONUtil.getJson(jsonObject));
        } catch (IOException e) {
            e.printStackTrace();
            logMsg = "向视觉子系统发送【来料托盘工件清单】写入文件失败";
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            return;
        }
        /**
         * (9)如果来料托盘工件清单的JSON报文文件写入成功，更新数据：
         */
        //①　更新生产任务表TASKS中的钢板就位报文文件名（start_soring_filename）字段为发送的Json文件名和任务状态（task_status）字段为1执行中。
        tasks.setStart_soring_filename(writeFileName);
        tasks.setTask_status(1);
        receiveTaskService.update(tasks);
        //②　更新生产任务层数表TASK_LAYERS中的当前层任务状态（current_layer_status）字段为1执行中。生产任务层数为前面步骤获取的当前执行中的“任务层数实体”。
        if(task_type==2){
            currentTaskLayer.setCurrent_layer_status(1);
            taskLayersService.update(currentTaskLayer);
        }
        //③　更新生产任务目标托盘表TASK_TARGET_PALLETS中的执行状态（target_pallet_status）字段为1执行中。
        taskTargetPalletsService.updatePalletStatus(targetPallet.getPallet_no(),1);

        logMsg = "向视觉子系统发送【来料托盘工件清单】发送成功";
        log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
    }
}
