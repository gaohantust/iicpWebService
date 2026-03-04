package com.tjpd.matching.vision.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.matching.ccs.pallet.RequestTakeAwayPalletService;
import com.tjpd.matching.ccs.schedue.ReceiveNewTaskService;
import com.tjpd.matching.ccs.schedue.SourcePalletSortCompletedService;
import com.tjpd.matching.ccs.schedue.StationCompleteService;
import com.tjpd.matching.ccs.schedue.TargetPalletFulledService;
import com.tjpd.matching.ccs.task.SchedueTaskService;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.structureparts.service.StructurePartsService;
import com.tjpd.matching.tasksourcepallets.domain.TaskSourcePallets;
import com.tjpd.matching.tasksourcepallets.service.TaskSourcePalletsService;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author maohaiyang
 * date 2023/11/27
 * @description 5.3.发送识别托盘工件码放位置信息
 */
@Service
public class IdentifyPalletService {
    private final static Logger log = LoggerFactory.getLogger(IdentifyPalletService.class);
    private LogService logService = new LogService();

    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private TaskSourcePalletsService taskSourcePalletsService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private ReceiveTaskService taskService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private TemplateService templateService;
    @Autowired
    private TargetPalletService targetPalletService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private SourcePalletSortCompletedService sourcePalletSortCompletedService;
    @Autowired
    private TargetPalletFulledService targetPalletFulledService;
    @Autowired
    private SchedueTaskService schedueTaskService;
    @Autowired
    private GrabablePartDetailsService grabablePartDetailsService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private StructurePartsService structurePartsService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;
    @Autowired
    private ReceiveNewTaskService receiveNewTaskService;
    @Autowired
    private StationCompleteService stationCompleteService;

    //删除共享文件夹所有文件
    public void deleteAllFiles(String visionShareFolder) {
        File folder = new File(visionShareFolder);
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteAllFiles(file.getAbsolutePath()); // 递归删除子文件夹中的文件
                    } else {
                        file.delete();
                    }
                }
            }
        }
    }

    public boolean copeImageFile(String image_path, String sharePath, String fileName) {
        boolean flag = true;
        try {
            if (org.apache.commons.lang3.StringUtils.isNotEmpty(image_path)) {// 判断图片路径是否为空
                if (!sharePath.endsWith("\\")) {
                    sharePath = sharePath + "\\";
                }
                File fileSouce = new File(image_path);
                if (fileSouce.exists()) {// 判断源文件是否存在
                    File fileAimsPath = new File(sharePath);
                    if (!fileAimsPath.exists()) {// 判断目标文件路径是否存在，如果不存在创建目标文件路径
                        fileAimsPath.mkdirs();
                    }
                    File fileAims = new File(sharePath + fileName);
                    flag = FileUtil.customBufferBufferedStreamCopy(fileSouce, fileAims);// 从源文件拷贝到目标文件
                } else {
                    flag = false;
                }
            } else {
                flag = false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            flag = false;
        }
        return flag;
    }

    /**
     * @param palletNo    托盘编号
     * @param palletUsage 托盘用途
     * @param station3    三级工位实体
     * @description 5.3 发送识别托盘工件码放位置信息
     */
    public void identifyPallet(String palletNo, int palletUsage, Station station3) {
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        String logStationNo = "XTJK";
        if (StringUtils.isNotEmpty(station3.getStationNoL1())) {
            logStationNo = station3.getStationNoL1();
        }
        int visionOriginPosition = station3.getVisionOriginPosition();
        //(1) 获取 托盘中所有工件型号信息List<Map<String,Object>> palletPartList
        List<Map<String, Object>> palletPartList = new ArrayList<>();//托盘中所有工件型号信息

        PalletBasic palletBasic = palletBasicService.findByID(palletNo);
        String pallet_position_id = palletBasic.getPallet_position_id();
        PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);

        keyFieldsMap.put("PALLET_USAGE", palletUsage == 1 ? "来料托盘" : "目标托盘");
        keyFieldsMap.put("STATION_NO3", station3.getStationNo() + "," + station3.getStationShortName());
        keyFieldsMap.put("CCS_PALLET_NO", palletBasic.getCcs_pallet_no());
        keyFieldsMap.put("PALLET_NO", palletNo);


        //keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_id+","+palletBasic.);

        String taskNo = null;
        boolean flag = false;
        if (1 == palletUsage) {
            //来料托盘： 调用“获取来料托盘工件信息”方法
            palletPartList = getSourcePalletParts(palletNo);
            TaskSourcePallets sourcePalletNo = taskSourcePalletsService.findByField("source_pallet_no", palletNo);
            taskNo = sourcePalletNo.getTask_no();
            Integer preplan_status = sourcePalletNo.getPreplan_status();
            if (preplan_status == 0) {
                flag = true;
            }
        }
        if (2 == palletUsage) {
            //目标托盘 ： 调用“获取目标托盘工件信息”方法。
            palletPartList = getTargetPalletParts(palletNo);
            TaskTargetPallets targetPalletNo = taskTargetPalletsService.findByField("target_pallet_no", palletNo);
            taskNo = targetPalletNo.getTask_no();
            Integer isFirstUse = targetPalletNo.getIs_first_use();
            if(0 != isFirstUse){
                flag = true;
            }
        }
        keyFieldsMap.put("TASK_NO", taskNo);
        Tasks tasks = taskService.findByID(taskNo);
        int task_type = tasks.getTask_type();
        keyFieldsMap.put("TASK_TYPE", task_type == 1 ? "配盘" : "合盘");
        //(2)删除三级工位共享文件夹下的所有模板文件。
        //  如果三级工位为双桁架工位，通过“三级工位实体”的“双桁架使用的单桁架工位编号”属性值（多个工位编号时逗号分隔）
        boolean isDoubleTruss = false;
        if (station3.getIsDoubleTruss()) {
            isDoubleTruss = true;
            //  如果三级工位为双桁架工位，通过“三级工位实体”的“双桁架使用的单桁架工位编号”属性值（多个工位编号时逗号分隔）
            //  获取双桁架对应的单桁架工位，将每一个单桁架共享文件夹下的所有模板文件删除。
            String[] doubleTrussStationNos = station3.getSingleTrussStationNos().split(",");
            for (String stationNo : doubleTrussStationNos) {
                Station stationByNo = palletPostStackPartService.getStationByNo(stationNo);
                String visionShareFolder = stationByNo.getVisionShareFolder();
                visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", stationByNo.getStationShortName());
                deleteAllFiles(visionShareFolder);
            }
        } else {
            // 如果三级工位不为双桁架工位，将对应机器人或单桁架共享文件夹下的所有模板文件删除。
            String visionShareFolder = station3.getVisionShareFolder();
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName());
            deleteAllFiles(visionShareFolder);
        }

        /*(3)组织待发送工件型号JSON数组 partJsonArray。遍历前面步骤获取的“ 托盘中所有工件型号信息”（palletPartList）*/
        JSONArray partJsonArray = new JSONArray();
        for (Map<String, Object> map : palletPartList) {
            //①　创建工件信息变量JsonObject partModelJsonObject。
            JSONObject partModelJsonObject = new JSONObject();
            //②　工件信息partModelJsonObject中增加工件型号part_model属性，值为 palletPart的“工件型号”（part_model）属性值。
            String part_model = StringUtils.getStringValue(map.get("part_model"));
            partModelJsonObject.put("part_model", part_model);
            /* ③　工件信息 partModelJsonObject 中增加该型号工件总数量 part_model_total_qty 属性，
                值为palletPart的“该型号工件总数量”（part_model_total_qty）属性值。*/
            partModelJsonObject.put("part_model_total_qty", StringUtils.getIntegerValue(map.get("part_model_total_qty")));
            //④　组装 part_info 属性。根据palletPart获取对应字段值。
            JSONObject part_info = new JSONObject();
            String imgName = part_model + ".png";
            part_info.put("img_path", imgName);

            part_info.put("part_weight", StringUtils.getDoubleValue(map.get("part_weight")));
            part_info.put("part_thickness", StringUtils.getDoubleValue(map.get("part_thickness")));
            part_info.put("part_size_type_no", StringUtils.getIntegerValue(map.get("size_type_no")));

            part_info.put("scaling_factor", 1);

            part_info.put("width_mm", StringUtils.getDoubleValue(map.get("part_length")));
            part_info.put("height_mm", StringUtils.getDoubleValue(map.get("part_width")));
            part_info.put("core_x_mm", StringUtils.getDoubleValue(map.get("core_x_base_part")));
            part_info.put("core_y_mm", StringUtils.getDoubleValue(map.get("core_y_base_part")));

            //⑤　组装coding属性。根据palletPart获取对应字段值。
//            JSONArray codings = new JSONArray();
            JSONArray codings = JSONObject.parseArray(StringUtils.getStringValue(map.get("codings")));
//            codings = (JSONArray) map.get("codings");


        /*⑥　组装 feature_points 属性（该属性为数组）。
        调用“ 组织报文发送模板 ”中的“ 局部识别特征点位置信息 feature_points 属性说明 ”（getTemplateFeatureInfo）方法获取。*/
            JSONArray feature_points = new JSONArray();
            List<Map<String, Object>> featureInfo = templateService.getTemplateFeatureInfo(StringUtils.getStringValue(map.get("part_model")),null,visionOriginPosition,1);
            for (Map<String, Object> stringObjectMap : featureInfo) {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("feature_x_mm", StringUtils.getDoubleValue(stringObjectMap.get("feature_x_mm")));
                jsonObject.put("feature_y_mm", StringUtils.getDoubleValue(stringObjectMap.get("feature_y_mm")));
                feature_points.add(jsonObject);
            }
            partModelJsonObject.put("part_info", part_info);
            partModelJsonObject.put("feature_points", feature_points);
            partModelJsonObject.put("codings", codings);
            partJsonArray.add(partModelJsonObject);

        /*⑦　 将标准工件图片文件放置到      对应机器人或桁架共享文件夹下。（只使用图片，不需要工件对应的json文件）

        *   如果三级工位为双桁架工位，通过“三级工位实体”的“双桁架使用的单桁架工位编号”属性值（多个工位编号时逗号分隔）获取双桁架对应的单桁架工位，
        * 将标准工件图片文件放置到每一个单桁架共享文件夹下。

            如果三级工位不为双桁架工位，将标准工件图片文件放置到对应机器人或单桁架共享文件夹下。
            如果写入失败，重新写入标准工件图片文件。
        * */
            String drawPath = palletBasicService.getParam("drawing_dir") + File.separator;
            String imgPath = drawPath + StringUtils.getStringValue(map.get("image_path"));//标准工件图片文件
            String imageSuffix = imgPath.substring(imgPath.lastIndexOf("."), imgPath.length());
            if (isDoubleTruss) {
                //  如果三级工位为双桁架工位，通过“三级工位实体”的“双桁架使用的单桁架工位编号”属性值（多个工位编号时逗号分隔）
                //  将标准工件图片文件放置到每一个单桁架共享文件夹下。
                String[] doubleTrussStationNos = station3.getSingleTrussStationNos().split(",");
                for (String stationNo : doubleTrussStationNos) {
                    Station stationByNo = palletPostStackPartService.getStationByNo(stationNo);
                    String visionShareFolder = stationByNo.getVisionShareFolder();
                    visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", stationByNo.getStationShortName());
                    copeImageFile(imgPath, visionShareFolder, part_model + imageSuffix);
                }
            } else {
                //  如果三级工位不为双桁架工位，将标准工件图片文件放置到对应机器人或单桁架共享文件夹下
                String visionShareFolder = station3.getVisionShareFolder();
                visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName());
                copeImageFile(imgPath, visionShareFolder, part_model + imageSuffix);
            }
        }
        //(4) 组装“识别托盘工件码放位置信息”JSON报文文件 放置到 视觉共享文件夹下 的机器人或桁架目录下
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("station_no3", station3.getStationNo());
        jsonObject.put("pallet_sort_number", StringUtils.getIntegerValue(palletPosition.getPallet_short_name()));
        jsonObject.put("pallet_no", palletNo);
        jsonObject.put("pallet_size_type_no", palletBasic.getPallet_type_id());
        jsonObject.put("pallet_usage", palletBasic.getPallet_usage());
        if (flag) {
            jsonObject.put("is_first_used", 1);
        } else {
            jsonObject.put("is_first_used", 0);
        }
        jsonObject.put("parts", partJsonArray);
        jsonObject.put("web_share_path", palletPostStackPartService.getParam("local_share_folder"));//获取 ATS系统工控机共享文件夹路径

        String jsonString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        boolean writeFlag = true;
        long now = System.currentTimeMillis();
        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String fileName = sdfsss.format(now) + "_identifyPallet.json";
        if (isDoubleTruss) {
            String[] doubleTrussStationNos = station3.getSingleTrussStationNos().split(",");
            for (String stationNo : doubleTrussStationNos) {
                Station stationByNo = palletPostStackPartService.getStationByNo(stationNo);
                String visionShareFolder = stationByNo.getVisionShareFolder();
                visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", stationByNo.getStationShortName());
                writeFlag = writeJsonFile(jsonString, visionShareFolder, fileName);
                if (!writeFlag) {
                    break;
                }
            }
        } else {
            String visionShareFolder = station3.getVisionShareFolder();
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName());
            writeFlag = writeJsonFile(jsonString, visionShareFolder, fileName);
        }

        /*(5)如果“识别托盘工件码放位置信息”JSON报文文件写入成功，
        记录日志“向视觉子系统【发送识别托盘工件码放位置信息】成功”。
        否则，记录日志“向视觉子系统【发送识别托盘工件码放位置信息】写入文件失败”。*/
        if (writeFlag) {
            keyFieldsMap.put("FILE", fileName);
            log.info(logService.formatMap("向视觉子系统【发送识别托盘工件码放位置信息】成功", logStationNo, jsonString, keyFieldsMap));
            if(2 == palletUsage){
                TaskTargetPallets targetPallet = taskTargetPalletsService.findByField("target_pallet_no", palletNo);
                targetPallet.setIs_first_use(2);
                taskTargetPalletsService.save(targetPallet);
            }
        } else {
            keyFieldsMap.put("FILE", fileName);
            log.info(logService.formatMap("向视觉子系统【发送识别托盘工件码放位置信息】写入文件失败", logStationNo, jsonString, keyFieldsMap));
        }


    }

    //视觉共享文件夹添加json文件
    public boolean writeJsonFile(String jsonString, String visionShareFolder, String fileName) {
        try {
            // 创建目录
            File folder = new File(visionShareFolder);
            if (!folder.exists()) {
                folder.mkdirs();
            }
            // 创建文件
            File outputFile = new File(folder, fileName);
            if (!outputFile.exists()) {
                outputFile.createNewFile();
            }
            // 写入文件
            FileWriter writer = new FileWriter(outputFile);
            writer.write(jsonString);
            writer.close();
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 5.3.1.获取来料托盘工件信息
     *
     * @param palletNo 托盘编号
     * @return 来料托盘工件信息
     */
    public List<Map<String, Object>> getSourcePalletParts(String palletNo) {

        List<Map<String, Object>> result = new ArrayList<>();
        //(1)获取 来料托盘中所有工件型号信息 List<Map<String,Object>> palletPartModelList。
        List<Map<String, Object>> palletPartModelList = sourcePalletPartModelDetailService.getPalletPartModelList(palletNo);
        //(2)获取标准工件打码位置信息列表 List<Map<String,Object>> partModelCodingList。
        List<Map<String, Object>> partModelCodingList = sourcePalletPartModelDetailService.getPartModelCodingList(palletNo);
        //(3)整理标准工件打码位置信息集合  Map<String,JSONArray>> partModelCodingMap
        //key为标准工件型号，value为标准工件打码位置信息JSONArray
        HashMap<String, JSONArray> partModelCodingMap = new HashMap<>();
        //JSONArray codings = new JSONArray();
        //遍历标准工件打码位置信息列表partModelCodingList
        for (Map<String, Object> map : partModelCodingList) {
            //①　创建“打码位置和打码内容信息”codingJsonObject。
            JSONObject codingJsonObject = new JSONObject();
            //为“打码位置和打码内容信息”codingJsonObject创建“工件打码内容数组”code_content属性
            String graph_code_content = StringUtils.getStringValue(map.get("graph_code_content"));
            String plain_code_content = StringUtils.getStringValue(map.get("plain_code_content"));
            String code_content[] = new String[1024];
            if (null != graph_code_content || !graph_code_content.equals("")) {
                code_content = graph_code_content.split(",");
            }
            if (null != plain_code_content || !plain_code_content.equals("")) {
                code_content = plain_code_content.split(",");
            }
            codingJsonObject.put("code_content", code_content);
            //为“打码位置和打码内容信息”codingJsonObject创建“基于标准工件左上角的打码位置中心点X坐标毫米值”code_x_mm属性，
            codingJsonObject.put("code_x_mm", map.get("code_x_part"));
            //为“打码位置和打码内容信息”codingJsonObject创建“基于标准工件左上角的打码位置中心点Y坐标毫米值”code_y_mm属性
            codingJsonObject.put("code_y_mm", map.get("code_y_part"));
          /*  ⑤　如果“标准工件打码位置信息集合”partModelCodingMap 的key包含当前标准工件打码位置信息的“工件型号”，
             将新创建的“打码位置和打码内容信息”codingJsonObject添加到当前key的value中。
            否则，在“标准工件打码位置信息集合”partModelCodingMap中新增一条数据。*/
            String part_model = StringUtils.getStringValue(map.get("part_model"));
            //codings.add(codingJsonObject);
            //  如果“标准工件打码位置信息集合”partModelCodingMap 的key包含当前标准工件打码位置信息的“工件型号”，
            if (partModelCodingMap.containsKey(part_model)) {
                // 将新创建的“打码位置和打码内容信息”codingJsonObject 添加到当前key的todo value中。
                JSONArray array = partModelCodingMap.get(part_model);
                array.add(codingJsonObject);
                partModelCodingMap.put(part_model, array);
            } else {
                // 在“标准工件打码位置信息集合”partModelCodingMap中
                JSONArray array = new JSONArray();
                array.add(codingJsonObject);
                partModelCodingMap.put(part_model, array);
            }
        }
        //（4）获取托盘剩余工件型号和数量集合Map<String,Integer[]> currentPalletPartMap。
        //  调用“获取来料托盘剩余工件数量”方法获取  // 来料托盘编号 sourcePalletNo
        Map<String, Integer[]> currentPalletPartMap = sourcePalletPartModelDetailService.getSourcePalletRemainingPartQty(palletNo);
        for (Map<String, Object> map : palletPartModelList) {
            //获取当前工件型号在托盘中剩余的数量partModelQty
            String part_model = StringUtils.getStringValue(map.get("part_model"));
            int partModelQty = 0; //当前工件型号在托盘中剩余的数量partModelQty
            if (currentPalletPartMap.containsKey(part_model)) {
                //获取当前工件型号在托盘中剩余的数量partModelQty
                Integer[] partModelQtyArr = currentPalletPartMap.get(part_model);
                partModelQty = partModelQtyArr[3];
            }
            if (partModelQty > 0) {
                //③　获取当前工件型号的打码位置信息 codingJsonArray。通过工件型号从“标准工件打码位置信息集合”partModelCodingMap 中获取。
                JSONArray codingJsonArray = partModelCodingMap.get(part_model);
                map.put("part_model_total_qty", partModelQty);
                //④　给当前工件型号记录插入“打码位置和打码内容信息”（codings）属性，并赋值为当前工件型号的打码位置信息codingJsonArray。
                map.put("codings", codingJsonArray);
                result.add(map);
            }

        }
        return result;
    }

    /**
     * @param palletNo 托盘编号
     * @return
     * @desc 5.3.2.获取目标托盘工件信息（待设计）
     */
    public List<Map<String, Object>> getTargetPalletParts(String palletNo) {
        //（1）获取“目标托盘中工件型号信息列表”List<Map<String,Object>> palletPartModelList。
        // 通过“配盘合盘工件实时表”MATCHING_PART_REALTIMES和“标准工件表”STANDARD_PARTS联表查询，
        // 查询字段：“配盘合盘工件实时表”的工件型号、打码内容(用“，”拼接)、工件型号数量（part_model_total_qty），
        // “标准工件表”的工件长度、工件宽度、工件厚度、工件重量、工件尺寸类型编号、基于工件左上角重心X坐标、基于工件左上角重心Y坐标。
        // 查询条件：“配盘合盘工件实时表”的“目标托盘编号”等于入参“托盘编号”（palletNo），“配盘合盘工件实时表”的“码盘状态”为“5分拣（码盘）成功”，
        // “配盘合盘工件实时表”与“标准工件表”使用工件型号关联。分组条件：按照“工件型号”分组。
        List<Map<String,Object>> palletPartModelList = matchingPartRealtimesService.getPartByTargetPalletNo(palletNo);
        if(palletPartModelList == null || palletPartModelList.size() == 0){
            return palletPartModelList;
        }
        //（2）定义变量“托盘中工件型号和打码内容集合”Map<String,String[]> palletPartCodingContentMap。
        Map<String,String[]> palletPartCodingContentMap = new HashMap<>();
        Set<String> partModelSet = new HashSet<>();
        //（3）更新“托盘中工件型号和打码内容集合”。
        // 遍历“目标托盘中工件型号信息列表”，对每一条“目标托盘中工件型号信息”执行以下逻辑：
        for(Map<String,Object> map : palletPartModelList){
            String partModel = StringUtils.getStringValue(map.get("part_model"));
            partModelSet.add(partModel);
            String codeContentStr = StringUtils.getStringValue(map.get("graph_code_content"));
            if(StringUtils.isEmpty(codeContentStr)){
                codeContentStr = StringUtils.getStringValue(map.get("plain_code_content"));
            }
            if(StringUtils.isNotEmpty(codeContentStr)){
                //①　获取“打码内容数组”，通过“，”分割打码内容。
                String[] codeContentArray = codeContentStr.split(",");
                //②　在“托盘中工件型号和打码内容集合”palletPartCodingContentMap新增一条数据，key为当前工件型号，value为“打码内容数组”。
                palletPartCodingContentMap.put(partModel,codeContentArray);
            }
        }

        //（4）获取标准工件打码位置信息列表List<Map<String,Object>> partModelCodingList。
        // 通过“标准工件打码位置表”STANDARD_PART_CODINGS查询，
        // 查询字段：标准工件ID、基于工件的打码位置中心点X坐标、基于工件的打码位置中心点Y坐标。
        // 查询条件：标准工件ID在“目标托盘中工件型号信息列表”的工件型号列表内。
        List<StandardPartCodings> partModelCodingList = new ArrayList<>();
        partModelCodingList =  standardPartCodingsService.getByStandardPartIds(new ArrayList<>(partModelSet));

        //（5）整理“标准工件打码位置信息集合”Map<String,JSONArray>> partModelCodingMap(key为标准工件型号，value为标准工件打码位置信息JSONArray)。
        Map<String,JSONArray> partModelCodingMap = new HashMap<>();
        // 遍历“标准工件打码位置信息列表”partModelCodingList，对每一条标准工件打码位置信息执行以下逻辑：
        for(StandardPartCodings spc : partModelCodingList){
            JSONObject codingJsonObject = new JSONObject();
            String partModel = spc.getStandard_part_id();
            double code_x_mm = spc.getCode_x_part();
            double code_y_mm = spc.getCode_y_part();
            //①　为“打码位置和打码内容信息”codingJsonObject创建“工件打码内容数组”code_content属性，属性值通过“托盘中工件型号和打码内容集合”获取当前标准工件型号的打码内容。
            codingJsonObject.put("code_content",palletPartCodingContentMap.containsKey(partModel)?palletPartCodingContentMap.get(partModel):"");
            //②　为“打码位置和打码内容信息”codingJsonObject创建“基于标准工件左上角的打码位置中心点X坐标毫米值”code_x_mm属性，并赋值为当前标准工件打码位置信息的基于工件的打码位置中心点X坐标。
            codingJsonObject.put("code_x_mm",code_x_mm);
            //③　为“打码位置和打码内容信息”codingJsonObject创建“基于标准工件左上角的打码位置中心点Y坐标毫米值”code_y_mm属性，并赋值为当前标准工件打码位置信息的基于工件的打码位置中心点Y坐标。
            codingJsonObject.put("code_y_mm",code_y_mm);
            //④　如果“标准工件打码位置信息集合”partModelCodingMap的key包含当前标准工件打码位置信息的“工件型号”，将新创建的“打码位置和打码内容信息”codingJsonObject添加到当前key的value中。
            // 否则，在“标准工件打码位置信息集合”partModelCodingMap中新增一条数据。
            JSONArray codingJsonArray = new JSONArray();
            if(partModelCodingMap.containsKey(partModel)){
                codingJsonArray = partModelCodingMap.get(partModel);
            }
            codingJsonArray.add(codingJsonObject);
            partModelCodingMap.put(partModel,codingJsonArray);
        }

        //（6）遍历“目标托盘中工件型号信息列表”，对每一条“目标托盘中工件型号信息”执行以下逻辑：
        for(Map<String,Object> map : palletPartModelList){
            String partModel = StringUtils.getStringValue(map.get("part_model"));
            //①　获取当前工件型号的打码位置信息codingJsonArray。通过工件型号从“标准工件打码位置信息集合”partModelCodingMap中获取。
            JSONArray codingJsonArray = partModelCodingMap.get(partModel);
            //②　给当前工件型号记录插入“打码位置和打码内容信息”（codings）属性，属性值为当前工件型号的打码位置信息codingJsonArray。
            map.put("codings",codingJsonArray);
        }

        //（7）返回获取的“目标托盘中所有工件型号信息”palletPartModelList。
        return palletPartModelList;
    }

    /**
     * @param jsonObject 视觉文件内容
     * @param fileName   文件名称
     * @desc 5.4 接收识别托盘工件码放位置信息
     */
    public void returnIdentifyPallet(JSONObject jsonObject, String fileName) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logStationNo = "XTJK";
        String jsonString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);

        try {
            //（1）通过入参获取“报文状态”status、“三级工位编号”station_no3、“托盘编号”pallet_no、“托盘用途”pallet_usage、“可抓取工件型号摞列表”parts。
            String dataStr = jsonObject.getString("data");
            JSONObject dataObj = JSONObject.parseObject(dataStr);
            String status = jsonObject.getString("status");
            String station_no3 = dataObj.getString("station_no3");
            Station station3ToLog = palletTypeService.getStationByNo(station_no3);
            if (null != station3ToLog) {
                if (StringUtils.isNotEmpty(station3ToLog.getStationNoL1())) {
                    logStationNo = station3ToLog.getStationNoL1();
                    keyFieldsMap.put("STATION_NO3", station_no3 + "," + station3ToLog.getStationShortName());
                }
            }
            String pallet_no = dataObj.getString("pallet_no");
            PalletBasic palletBasicById = null;
            String taskNo = null;
            if(StringUtils.isNotEmpty(pallet_no)){
                palletBasicById = palletBasicService.findByID(pallet_no);
                //直接拿pallet_no去两表里去查，不要先用“用途”进行判断，否则当用途与托盘编号不匹配的时候会报错。
                TaskSourcePallets source_pallet = taskSourcePalletsService.findByField("source_pallet_no", pallet_no);
                TaskTargetPallets target_pallet = taskTargetPalletsService.findByField("target_pallet_no", pallet_no);
                if (source_pallet != null) {
                    taskNo = source_pallet.getTask_no();
                }
                if (target_pallet != null) {
                    taskNo = target_pallet.getTask_no();
                }
            }
            if(palletBasicById != null){
                keyFieldsMap.put("PALLET_POSITION_NO", palletBasicById.getPallet_position_id());
                keyFieldsMap.put("CCS_PALLET_NO", palletBasicById.getCcs_pallet_no());
                keyFieldsMap.put("PALLET_USAGE", palletBasicById.getPallet_usage() == 1 ? "来料托盘" : "目标托盘");
            }
            keyFieldsMap.put("TASK_NO", taskNo);
            keyFieldsMap.put("PALLET_NO", pallet_no);
            keyFieldsMap.put("FILE", fileName);
            log.info(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】开始处理", logStationNo, jsonString, keyFieldsMap));

            if (StringUtils.isEmpty(pallet_no)) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】托盘编号（pallet_no）不能为空 ", logStationNo, jsonString, keyFieldsMap));
                return;
            }

            if (palletBasicById == null) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】托盘编号不存在", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            Integer pallet_usage = dataObj.getInteger("pallet_usage");
            //Integer palletUsage = palletBasicById.getPallet_usage();

            if (StringUtils.isEmpty(StringUtils.getStringValue(pallet_usage))) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】托盘用途（pallet_usage）不能为空", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            JSONArray partsArray = dataObj.getJSONArray("parts");
            for (Object part : partsArray) {
                JSONObject partJson = JSONObject.parseObject(JSON.toJSONString(part));
                Double core_x_mm = partJson.getDouble("core_x_mm");
                Double core_y_mm = partJson.getDouble("core_y_mm");
                Double height_mm = partJson.getDouble("height_mm");
                String part_model = partJson.getString("part_model");
                if (StringUtils.isEmpty(StringUtils.getStringValue(part_model))) {
                    log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】工件型号（part_model）不能为空", logStationNo, jsonString, keyFieldsMap));
                    return;
                }
                if (StringUtils.isEmpty(StringUtils.getStringValue(core_x_mm))) {
                    log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】基于托盘左上角的工件重心X坐标毫米值（core_x_mm）不能为空", logStationNo, jsonString, keyFieldsMap));
                    return;
                }
                if (StringUtils.isEmpty(StringUtils.getStringValue(core_y_mm))) {
                    log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】基于托盘左上角的工件重心Y坐标毫米值（core_y_mm）不能为空", logStationNo, jsonString, keyFieldsMap));
                    return;
                }
                if (StringUtils.isEmpty(StringUtils.getStringValue(height_mm))) {
                    log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】基于托盘底部的该摞工件高度毫米值（height_mm）不能为空", logStationNo, jsonString, keyFieldsMap));
                    return;
                }
                if (height_mm <= 0) {
                    log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】基于托盘底部的该摞工件高度毫米值（height_mm）不能小于等于0", logStationNo, jsonString, keyFieldsMap));
                    return;
                }
            }
            /* keyFieldsMap.put("PALLET_USAGE", pallet_usage);*/
            JSONArray parts = dataObj.getJSONArray("parts");
            if (!"0".equals(status)) {
                // 如果“托盘用途”为1来料托盘，  异步调用“来料托盘分拣完成后处理”接口，
                if (pallet_usage == 1) {
                    // 异步调用“来料托盘分拣完成后处理”接口  入参：已分拣完成的生产任务来料托盘实体（必须）： TaskSourcePallets completedSourcePallet
                    //pallet_no
                    TaskSourcePallets completedSourcePallet = taskSourcePalletsService.findByField("source_pallet_no", pallet_no);
                    final String finalLogStationNo = logStationNo;
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】识别状态异常，继续尝试下一个托盘", finalLogStationNo, jsonString, keyFieldsMap));
                                sourcePalletSortCompletedService.processAfterSourcePalletSortCompleted(completedSourcePallet);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }).start();
                }
                return;
            }
            if (StringUtils.isEmpty(station_no3)) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】三级工位编号（station_no3）不能为空", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            //--------------------------------------------新增start----------------------------------------------------------------------------
            //从视觉子系统【接收识别托盘工件码放位置信息】当前工位无正在进行的任务
            List<Map<String, Object>> taskListMap = taskService.getTaskByStationNo3AndStatus(station_no3, 1);
            if(1 == pallet_usage){
                if (null == taskListMap || 0 == taskListMap.size()) {
                    log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】当前工位无正在进行的任务", logStationNo, jsonString, keyFieldsMap));
                    return;
                }
            }
            //--------------------------------------------新增end----------------------------------------------------------------------------

            //验证三级工位
            Station station3 = palletTypeService.getStationByNo(station_no3);
            if (null == station3) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】三级工位编号（station_no3）不存在", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            //如果不为空，获取工位状态status
            int stationStatus = station3.getStatus();
            if (stationStatus != 1) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】三级工位编号（station_no3）未启用", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            if (StringUtils.isEmpty(pallet_no)) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】托盘编号pallet_no不能为空", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            //(6)验证目标托盘编号pallet_no是否就绪
            PalletBasic palletBasic = palletBasicService.findByField("pallet_no", pallet_no);
            if (null == palletBasic || palletBasic.getStatus() != 1) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】托盘未就绪", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            //验证“托盘用途”pallet_usage。如果为空
            if (StringUtils.isEmpty(StringUtils.getStringValue(pallet_usage))) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】托盘用途pallet_usage不能为空", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            //（7）如果与“托盘基础信息”（palletBasic）的“托盘用途”不同，
            if (pallet_usage != palletBasic.getPallet_usage()) {
                log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】托盘用途（pallet_usage）与托盘基础信息不匹配", logStationNo, jsonString, keyFieldsMap));
                return;
            }
            //（8）如果“托盘用途”pallet_usage为1来料托盘，调用“处理识别来料托盘工件码放位置信息”方法。否则，调用“处理识别目标托盘工件码放位置信息”方法。
            if (1 == pallet_usage) {
                // 调用“处理识别来料托盘工件码放位置信息”方法
                processIdentifySourcePallet(station3, palletBasic, parts, jsonObject, fileName, keyFieldsMap);
            } else {
                // 否则，调用“处理识别目标托盘工件码放位置信息”方法
                processIdentifyTargetPallet(station3, palletBasic, parts, jsonObject, fileName, keyFieldsMap);
            }
        }catch (Exception e){
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】处理异常", logStationNo, jsonString, keyFieldsMap));
        }
        log.info(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】处理完成", logStationNo, jsonString, keyFieldsMap));
    }

    /**
     * @param station3    三级工位实体
     * @param palletBasic 托盘基础信息实体
     * @param parts       可抓取工件型号摞列表
     * @desc 5.4.1.处理识别来料托盘工件码放位置信息
     */
    public void processIdentifySourcePallet(Station station3, PalletBasic palletBasic, JSONArray parts, JSONObject paramJsonObject, String fileName, LinkedHashMap<String, Object> keyFieldsMap) {

        String logStationNo = station3.getStationNoL1();
        String logData= JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue);

        TaskSourcePallets sourcePallet = taskSourcePalletsService.findByField("source_pallet_no", palletBasic.getId());
        String target_pallet_no = sourcePallet.getTarget_pallet_no();
        TaskTargetPallets taskTargetPallet = taskTargetPalletsService.findByField("target_pallet_no", target_pallet_no);
        if (taskTargetPallet == null) {
            log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】生产任务来料托盘未绑定目标托盘", logStationNo, logData, keyFieldsMap));
            return;
        }
        Integer target_pallet_status = taskTargetPallet.getTarget_pallet_status();
        if (target_pallet_status != 1) {
            log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】目标托盘未就绪", logStationNo, logData, keyFieldsMap));
            return;
        }

        //(1)如果入参“可抓取工件型号摞列表” parts 为空
        if (null == parts || parts.size() == 0) {
            log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】可抓取工件型号摞列表parts不能为空", logStationNo, logData, keyFieldsMap));
            return;
        }
        //(2)获取  生产任务来料托盘实体 taskSourcePallet。
        TaskSourcePallets taskSourcePallet = taskSourcePalletsService.findByField("source_pallet_no", palletBasic.getPallet_no());
        //----------------------------------------------------------------------------------------------
        PalletBasic sourcePalletBasic = palletBasicService.findByField("pallet_no", taskSourcePallet.getSource_pallet_no());
        //----------------------------------------------------------------------------------------------
        //(3) 获取   来料托盘的托盘类型实体   sourcePalletType。
        PalletType sourcePalletType = palletTypeService.findByField("size_type_no", palletBasic.getPallet_type_id());
        //(4)获取   目标托盘基础信息实体   targetPalletBasic。
        PalletBasic targetPalletBasic = palletBasicService.findByField("pallet_no", taskSourcePallet.getTarget_pallet_no());
        //（5）获取生产任务实体 task。根据“生产任务来料托盘实体”taskSourcePallet 的生产任务编号从生产任务表获取。
        Tasks task = taskService.findByField("id", taskSourcePallet.getTask_no());
        //(6)获取   当前任务  来料托盘工件列表  matchingPartRealtimeList。  ---配盘合盘工件实时表
        List<Map<String, Object>> matchingPartRealtimeList = matchingPartRealtimesService.getPartsList(palletBasic.getPallet_no(), targetPalletBasic.getPallet_no(), task.getTask_no());
       /* （7）定义   已分拣的来料托盘工件型号数量集合  sortedMatchingPartRealtimeMap  （7）key为“工件型号”，value为“工件型号数量”。
         用于后面整理“可抓取工件型号摞列表”的“已分拣数量”（sortedQty）属性，方便“可抓取工件型号摞列表”的排序。*/
        HashMap<String, Integer> sortedMatchingPartRealtimeMap = new HashMap<>();
        /*（8）定义未分拣的来料托盘工件型号数量集合 sortingMatchingPartRealtimeMap。
        key为“工件型号”，value为“工件型号数量”。用于后面整理“可抓取工件型号摞列表”的“是否需抓取”（needToGrab）属性。*/
        // HashMap<String, Integer> sortingMatchingPartRealtimeMap = new HashMap<>();
        //（9）定义     来料托盘工件型号抓取类型集合
        HashMap<String, Integer> grabTypeMatchingPartRealtimeMap = new HashMap<>();

        //（9）获取目标托盘中双抓工件旋转角度集合Map<String,List<Double>> partModelRotationAngleMap。
        int layers = StringUtils.getIntegerValue(matchingPartRealtimeList.get(0).get("layer_number"));

        //（9）填充已分拣的来料托盘工件型号数量集合  key为“工件型号”，value为“抓取类型”
        for (Map<String, Object> map : matchingPartRealtimeList) {
            //如果码盘状态为5码盘成功
            String part_model = StringUtils.getStringValue(map.get("part_model"));
            if (part_model.contains("$$")) {
                part_model = part_model.split("\\$\\$")[0];
            }
            if (StringUtils.getIntegerValue(map.get("status")) == 5) {
                //①　如果包含，value值加1。如果不包含，添加一条数据，key为当前数据的工件型号，value为1。
                if (sortedMatchingPartRealtimeMap.containsKey(part_model)) {
                    sortedMatchingPartRealtimeMap.put(part_model, sortedMatchingPartRealtimeMap.get(part_model) + 1);
                } else {
                    sortedMatchingPartRealtimeMap.put(part_model, 1);
                }
            } else {
                layers = StringUtils.getIntegerValue(map.get("layer_number"));
                //如果码盘状态不为5码盘成功
                int status = StringUtils.getIntegerValue(map.get("status"));
                //②　如果包含，value值加1。如果不包含，添加一条数据，key为当前数据的工件型号，value为1。
                if (!grabTypeMatchingPartRealtimeMap.containsKey(part_model) && status == -1) {
                    grabTypeMatchingPartRealtimeMap.put(part_model, StringUtils.getIntegerValue(map.get("grab_type")));
                }
            }
        }

        Map<String, List<Double>> partModelRotationAngleMap = getTargetPalletPartModelAngle(targetPalletBasic, task, layers);

        //（11）定义变量“需分拣工件摞数量” partPilesQty ，默认值为0
        int partPilesQty = 0;//用于循环调用“返回配盘合盘来料托盘可抓取的工件位置信息”接口的标识，如果小于等于0，则不再调用该接口）
        //(12) 定义变量“来料托盘工件摞数组”partJsonArray。
        JSONArray partJsonArray = new JSONArray();
        //(13)为变量“来料托盘工件摞数组”partJsonArray赋值
        //遍历入参“可抓取工件型号摞列表
        for (int i = 0; i < parts.size(); i++) {
            JSONObject partObject = parts.getJSONObject(i);
            //①　定义变量“托盘工件型号Json对象”partModelJsonObject。
            JSONObject partModelJsonObject = new JSONObject();
            //②　“托盘工件型号Json对象”partModelJsonObject 中添加属性“外部工件型号”（externalPartModel），赋值为当前工件型号摞的part_model属性。
            String part_model = partObject.getString("part_model");
            StandardParts standardParts = standardPartsService.findByID(part_model);
            if (standardParts != null) {
                int sucker_status = standardParts.getSucker_status();
                if (sucker_status != 2) {
                    log.debug(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】工件型号：" + part_model + " 磁吸没有配置成功", logStationNo, logData, keyFieldsMap));
                }
            }else{
                log.debug(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】未查询到工件型号：" + part_model + " 的信息", logStationNo, logData, keyFieldsMap));
            }
            Double height_mm = partObject.getDoubleValue("height_mm");
            partModelJsonObject.put("externalPartModel", part_model);
            //③　“托盘工件型号Json对象”partModelJsonObject中添加属性“基于托盘左上角的工件重心X坐标”（coreX），赋值为当前工件型号摞的 core_x_mm 属性。
            partModelJsonObject.put("coreX", partObject.getDoubleValue("core_x_mm"));
            //④　“托盘工件型号Json对象”partModelJsonObject中添加属性“基于托盘左上角的工件重心Y坐标”（coreY），赋值为当前工件型号摞的 core_y_mm 属性。
            partModelJsonObject.put("coreY", partObject.getDoubleValue("core_y_mm"));
            //⑤　“托盘工件型号Json对象”partModelJsonObject中添加属性“工件旋转角度”（rotationAngle），通过调用“获取识别工件修正后的旋转角度”方法赋值。
            double rotationAngle = getIdentifyPartModelAngle(partModelRotationAngleMap, part_model, partObject.getDoubleValue("rotation_angle"));
            //⑤　“托盘工件型号Json对象”partModelJsonObject中添加属性“工件旋转角度”（rotationAngle），赋值为当前工件型号摞的 rotation_angle 属性。
            partModelJsonObject.put("rotationAngle", rotationAngle);

            //⑦“托盘工件型号Json对象”partModelJsonObject中添加属性“抓取工件类型”（grabType）
            if (grabTypeMatchingPartRealtimeMap.containsKey(part_model)) {
                partModelJsonObject.put("grabType", StringUtils.getIntegerValue(grabTypeMatchingPartRealtimeMap.get(part_model)));
                partPilesQty += 1;
            } else {
                partModelJsonObject.put("grabType", 0);
            }

            /*⑧　“托盘工件型号Json对象”partModelJsonObject中添加属性“已分拣数量”（sortedQty），
            如果“已分拣的工件型号数量集合”包含当前工件型号，赋值为“已分拣的工件型号数量集合”当前工件型号的“工件型号数量”。否则，赋值为0。*/
            if (sortedMatchingPartRealtimeMap.containsKey(part_model)) {
                //赋值为“已分拣的工件型号数量集合”  当前工件型号的工件型号数量“ ”
                partModelJsonObject.put("sortedQty", sortedMatchingPartRealtimeMap.get(part_model));
            } else {
                //赋值为0
                partModelJsonObject.put("sortedQty", 0);
            }

            //⑨　“托盘工件型号Json对象”partModelJsonObject中添加属性“本摞高度”（height），赋值为当前工件型号摞的height_mm属性。
            partModelJsonObject.put("height", height_mm);
            //⑨　将“托盘工件型号Json对象”partModelJsonObject添加到“来料托盘工件摞数组”partJsonArray中。
            partJsonArray.add(partModelJsonObject);
        }
        /*（13）由于“返回配盘合盘来料托盘可抓取的工件位置信息”接口参数需要对工件摞数组排序，
        所以对变量“来料托盘可抓取的工件摞数组”partJsonArray进行排序。
        配盘任务的排序规则：先按照“已分拣数量”（sortedQty）倒序，
        对于已分拣数量相同工件再按照“本摞高度”（height）倒序、
        “是否需抓取”（needToGrab）为true的在前。*/
        // 将JSONArray转换为普通的Java数组
        partJsonArray.sort(Comparator.comparing(obj -> ((JSONObject) obj).getBigDecimal("sortedQty")).reversed()
                .thenComparing(Comparator.comparing(obj -> ((JSONObject) obj).getBigDecimal("height")).reversed()));

        /*（15）定义变量“可抓取工件摞数量”canSortPartQty，默认为0。
        （用于记录来料托盘是否有可以抓取的工件，如果没有可抓取的工件后续需要更换来料托盘）*/
        int canSortPartQty = 0;
        /*（16）定义变量“工件是否可码放到目标托盘”canPutPart，默认为false。
        （用于记录是否给视觉已发送可抓取工件详细信息，如果没有发送，说明目标托盘没有可用位置）*/
        boolean canPutPart = false;
        //（17）定义变量“已尝试抓取的工件摞在原请求报文中的索引”triedIndex，默认为-1。
        int triedIndex = -1;
      /*（18）定义变量“ 请求最大可抓取的工件摞记录数 ”maxNumsOfTryingToGrab。
       如果“生产任务来料托盘实体”（taskSourcePallet）的“预规划状态”为0未规划，
       “请求最大可抓取的工件摞记录数”为-1尝试所有可抓取的工件记录。
       否则，“请求最大可抓取的工件摞记录数”为0由内部指定。*/
        int maxNumsOfTryingToGrab;
        if (taskSourcePallet.getPreplan_status() == 0) {
            // 预规划状态”为0未规划，请求最大可抓取的工件摞记录数”为-1尝试所有可抓取的工件记录。
            maxNumsOfTryingToGrab = -1;
        } else {
            maxNumsOfTryingToGrab = 0;
        }
        int returnMaxNumsOfTryingToGrab = 0;
        boolean isFindPart = false;//是否找到与来料托盘可以使用的工件，如果双抓角度相同，该值为true，如果单抓，找到工件该值为true

        JSONObject resp = new JSONObject();//iicp返回的可抓取摞信息

        //(19)获取可分拣工件，如果获取到可分拣工件，向视觉发送可抓取工件详细信息。
        while (partPilesQty > 0) {
            //准备请求“返回配盘合盘来料托盘可抓取的工件位置信息”接口参数中的工件摞partPiles数据
            for (int i = 0; i < triedIndex; i++) {
                JSONObject o = (JSONObject) partJsonArray.get(i);
                o.put("grabType", 0);
            }

            //②　组织“返回配盘合盘来料托盘可抓取的工件位置信息”接口需要的参数：
            JSONObject reqObject = new JSONObject();
            double palletLength = sourcePalletType.getLength();
            double palletWidth = sourcePalletType.getWidth();
            Double palletHeight = sourcePalletType.getHeight();
            String stationNo1 = station3.getStationNoL1();
            JSONArray partPiles = partJsonArray;
            reqObject.put("requestId", StringUtils.getStringValue(UUID.randomUUID()));
            reqObject.put("palletNo", palletBasic.getPallet_no());
            reqObject.put("palletLength", palletLength);
            reqObject.put("palletWidth", palletWidth);
            reqObject.put("palletBorderHeight", palletHeight);
            reqObject.put("stationNo1", stationNo1);
            reqObject.put("partPiles", partPiles);
            reqObject.put("maxNumsOfTryingToGrab", maxNumsOfTryingToGrab);
//                reqObject.put("debug",false);
            String jsonString = JSON.toJSONString(reqObject);
            // 请求最大可抓取的工件摞记录数”为变量“请求最大可抓取的工件摞记录数”maxNumsOfTryingToGrab。
            // ③　调用iicpService“返回配盘合盘来料托盘可抓取的工件位置信息”接口。
            // 获取状态码code、尝试返回最大可抓取的工件记录数maxNumsOfTryingToGrab、
            // 可抓取的工件摞partPiles、已尝试抓取的工件摞在原请求报文中的索引triedIndex。
            // 如果“状态码”（code）不为0，打印日志“获取可抓取的工件位置信息失败”，“需分拣工件摞数量”partPilesQty赋值为-1，跳出循环。
            String url = palletBasicService.getParam("monitor_center_url") + "/iicp/pallet/matchingPalletGrabablePartPosition";
            //全部可抓取的工件摞 partPiles ====》返回可专区可抓取的工件摞 partArrayReturn
            JSONArray partArrayReturn = new JSONArray();
            Map<String, Object> respMap = null;
            long startTime = System.currentTimeMillis();
            log.debug(logService.formatMap("获取可抓取的工件位置信息", logStationNo, jsonString, keyFieldsMap));
            try {
                respMap = PostUtil.sendPost("",url, jsonString);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            if ("200".equals(StringUtils.getStringValue(respMap.get("status")))) {
                long endTime = System.currentTimeMillis();
                String responseStr = StringUtils.getStringValue(respMap.get("response"));
                resp = JSONObject.parseObject(responseStr);
                log.debug(logService.formatMap("返回获取可抓取的工件位置信息，耗时【" + (endTime - startTime) + "ms】", logStationNo, jsonString + responseStr, keyFieldsMap));
//                    resp = JSONObject.parseObject(JSON.toJSONString(response));
                if (resp == null || resp.getInteger("code") != 0) {
                    log.error(logService.formatMap("获取可抓取的工件位置信息失败", logStationNo, "", keyFieldsMap));
                    partPilesQty = -1;
                    //调用IICP获取可抓取工件报错直接返回，不做后续处理
                    return;
                } else if (resp.getInteger("code") == 0) {
                    partArrayReturn = resp.getJSONArray("partPiles");//可专区可抓取的工件摞
                    returnMaxNumsOfTryingToGrab = resp.getInteger("maxNumsOfTryingToGrab");
                    if (returnMaxNumsOfTryingToGrab == -1) {
                        returnMaxNumsOfTryingToGrab = partPiles.size();
                    }
                }
            }
            //④　变量“可抓取工件摞数量”canSortPartQty加上“可抓取的工件摞”（partPiles）的数组长度。
            canSortPartQty += partArrayReturn.size();

            //如果存在已发送未返回save的工件，直接返回当前为返回save的工件信息
            for (Map<String, Object> map : matchingPartRealtimeList) {
                String partModel = StringUtils.getStringValue(map.get("part_model"));
                int status = StringUtils.getIntegerValue(map.get("status"));
                if (status == 0) {
                    for (int i = 0; i < partArrayReturn.size(); i++) {
                        JSONObject identifyPartModelJsonObject = partArrayReturn.getJSONObject(i);
                        // 原始工件型号通过前面获取的 partPilesJsonArray（是本次循环请求参数的工件摞数组）获取，索引为返回报文中的“originalIndex”属性。
                        int originalIndex = identifyPartModelJsonObject.getInteger("originalIndex");
                        JSONObject partModelJsonObject = partJsonArray.getJSONObject(originalIndex);
                        String externalPartModel = partModelJsonObject.getString("externalPartModel");//标准工件型号
                        String realPartModel = identifyPartModelJsonObject.getString("partModel");//非标件工件型号
                        if (partModel.equals(externalPartModel)) {
                            StandardParts standardParts = standardPartsService.findByField("part_model", realPartModel);
                            String matchingPartRealTimeId = StringUtils.getStringValue(map.get("id"));
                            MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.findByID(matchingPartRealTimeId);
                            String palletPostStackPartId = matchingPartRealtimes.getPallet_post_stack_part_id();
                            if (task.getTask_type() == 1) {
                                grabablePartDetailsService.grabablePartDetails(standardParts, null, station3, targetPalletBasic,
                                        sourcePalletBasic, palletPostStackPartId,
                                        partModelJsonObject, identifyPartModelJsonObject, null, externalPartModel);
                            } else {
                                StructureParts structurePart = structurePartsService.findByField("structure_model", matchingPartRealtimes.getStructure_model());
                                int casingForm = structurePart.getCasing_form();
                                String casingModel = "";
                                if (casingForm == 1) {
                                    //  如果结构件每层排版图相同，则图纸的套料图型号为“结构件型号”+“$$00”
                                    casingModel = structurePart.getStructure_model() + "$$" + "00";
                                }
                                if (casingForm == 2) {
                                    //   结构件每层一张图纸，图纸的套料图型号为“结构件型号”+“$$”+“层号”,层号为2位数字，不足2位前面补零。
                                    casingModel = structurePart.getStructure_model() + "$$" + String.format("%02d", layers);
                                }
                                CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casingModel, matchingPartRealtimes.getSort_number());
                                grabablePartDetailsService.grabablePartDetails(standardParts, casingPart, station3, targetPalletBasic,
                                        sourcePalletBasic, palletPostStackPartId,
                                        partModelJsonObject, identifyPartModelJsonObject, structurePart, externalPartModel);
                            }

                            if (taskSourcePallet.getPreplan_status() == 0) {
                                // 异步调起“预规划下一个来料托盘”方法
                                String taskSourcePalletNo = taskSourcePallet.getSource_pallet_no();
                                new Thread(new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            log.debug(logService.formatMap("处理识别来料托盘工件码放位置信息方法中调用预规划下一个来料托盘方法", station3.getStationNoL1(), logData, null));
                                            schedueTaskService.planNextSourcePallet(task, station3, taskSourcePalletNo);
                                        } catch (Exception e) {
                                            e.printStackTrace();
                                            log.error(logService.formatMap("预规划下一个来料托盘出现异常", "XTJK", keyFieldsMap));
                                        }
                                    }
                                }).start();
                            }

                            return;
                        }
                    }
                }
            }
            for (int i = 0; i < partArrayReturn.size(); i++) {
                JSONObject identifyPartModelJsonObject = partArrayReturn.getJSONObject(i);
                // 原始工件型号通过前面获取的 partPilesJsonArray（是本次循环请求参数的工件摞数组）获取，索引为返回报文中的“originalIndex”属性。
                int originalIndex = identifyPartModelJsonObject.getInteger("originalIndex");
                JSONObject partModelJsonObject = partJsonArray.getJSONObject(originalIndex);
                String realPartModel = partModelJsonObject.getString("externalPartModel");//标准工件型号
                if (task.getTask_type() == 2) {
                    realPartModel = identifyPartModelJsonObject.getString("partModel");//非标件工件型号
                }
                partModelJsonObject.put("realPartModel", realPartModel);
            }

            //⑥　遍历“可抓取的工件摞”（partPiles）。对于每一摞工件执行以下逻辑：
            for (Object partPile : partArrayReturn) {
                JSONObject identifyPartModelJsonObject = JSON.parseObject(JSON.toJSONString(partPile));
                // 原始工件型号通过前面获取的 partPilesJsonArray（是本次循环请求参数的工件摞数组）获取，索引为返回报文中的“originalIndex”属性。
                int originalIndex = identifyPartModelJsonObject.getInteger("originalIndex");
                JSONObject partModelJsonObject = partJsonArray.getJSONObject(originalIndex);
                String externalPartModel = partModelJsonObject.getString("externalPartModel");//标准工件型号
                String realPartModel = identifyPartModelJsonObject.getString("partModel");//非标件工件型号
                // 转换后的工件型号为返回报文中的“partModel”属性
                // 通过生产任务实体判断任务类型。如果是配盘任务，调用“返回配盘目标托盘位置”方法。否则，调用“返回合盘目标托盘位置”方法。
                StandardParts standardParts = standardPartsService.findByField("part_model", realPartModel);
                if (standardParts == null) {
                    log.debug(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】获取标准工件失败，继续尝试下一工件", logStationNo,
                            JSON.toJSONString(identifyPartModelJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                    continue;
                }
                if (task.getTask_type() == 1) {
                    //如果是双抓工件，利用旋转180度的工件进行查找位置，找到位置后根据托盘旋转角度转换码放坐标
                    StandardParts findPlaceStandardParts = standardParts;
                    if(standardParts.getGrab_type() == 2){
                        Double palletReadyAngle = taskTargetPallet.getPallet_ready_angle();
                        if(palletReadyAngle != null && palletReadyAngle > 0){
                            String oldPartModel = standardParts.getPart_model();
                            if(oldPartModel.contains("$$")){
                                String[] oldPartModelArray = oldPartModel.split("\\$\\$");
                                double oldPartAngle = StringUtils.getDoubleValue(oldPartModelArray[1]);
                                Double newPartAngle = oldPartAngle + palletReadyAngle;
                                if(newPartAngle >= 360){
                                    newPartAngle = newPartAngle - 360;
                                }
                                String newPartModel = oldPartModelArray[0];
                                if(newPartAngle > 0){
                                    newPartModel += "$$" +newPartAngle.intValue();
                                }
                                findPlaceStandardParts = standardPartsService.findByField("part_model", newPartModel);
                            }else{
                                String newPartModel = oldPartModel + "$$" + palletReadyAngle.intValue();
                                findPlaceStandardParts = standardPartsService.findByField("part_model", newPartModel);
                            }
                        }
                    }
                    if (findPlaceStandardParts == null) {
                        log.debug(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】获取查找托盘位置的标准工件失败，继续尝试下一工件", logStationNo,
                                JSON.toJSONString(identifyPartModelJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        continue;
                    }
                    // 调用“返回配盘目标托盘位置”方法
                    Map<String, String> returnPalletResultMap = targetPalletService.returnPalletForMatching(findPlaceStandardParts, station3, targetPalletBasic, sourcePalletBasic, fileName);

                    if (returnPalletResultMap == null) {
                        log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】获取目标托盘码放位置失败", logStationNo,
                                JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        continue;
                    }

                    //int code:1已找到托盘位置；2未查找到托盘位置；3超重
                    String resultCode = returnPalletResultMap.get("code");
                    if ("2".equals(resultCode)) {
                        isFindPart = true;
                        log.warn(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】获取目标托盘码放位置失败，继续尝试下一工件", logStationNo,
                                JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        continue;
                    }
                    if ("3".equals(resultCode)) {
                        isFindPart = true;
                        log.warn(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】获取目标托盘码当前工件超重，继续尝试下一工件", logStationNo,
                                JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        continue;
                    }
                    if ("4".equals(resultCode)) {
                        isFindPart = true;
                        log.warn(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】获取工件和托盘数据异常", logStationNo,
                                JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        return;
                    }
                    //如果“返回配盘/合盘目标托盘位置”方法返回成功：
                    canPutPart = true;

                    //获取需要返回的工件实时表数据，
                    String matchingPartRealTimeId = "";
                    // 根据“原始工件型号”获取当前任务来料托盘工件列表 matchingPartRealtimeList 中第一条码盘状态为-1的数据，将本条数据码盘状态设置为0分拣中，并将本条数据更新到数据库
                    String palletPostStackPartId = StringUtils.getStringValue(returnPalletResultMap.get("palletPostStackPartId"));
                    for (Map<String, Object> map : matchingPartRealtimeList) {
                        String partModel = StringUtils.getStringValue(map.get("part_model"));
                        int status = StringUtils.getIntegerValue(map.get("status"));
                        if (partModel.equals(externalPartModel) && status == -1) {
                            matchingPartRealTimeId = StringUtils.getStringValue(map.get("id"));
                            map.put("palletPostStackPartId", palletPostStackPartId);
                            //更新到数据库
                            matchingPartRealtimesService.updateDataByextErnalPartModel(map);
                            break;
                        }
                    }
                    if (StringUtils.isNotEmpty(matchingPartRealTimeId)) {
                        isFindPart = true;
                    }
                    // 调用与视觉“发送可抓取工件详细信息”接口，跳出所有循环。
                    JSONObject arrayJSONObject = partJsonArray.getJSONObject(identifyPartModelJsonObject.getInteger("originalIndex"));
                    double height_mm = arrayJSONObject.getDouble("height");
                    //⑤　如果变量“请求最大可抓取的工件摞记录数”maxNumsOfTryingToGrab为-1，调用“更新配盘合盘实时表中无法分拣工件的来料托盘信息”方法。
                    if (maxNumsOfTryingToGrab == -1) {
                        // 调用“更新配盘合盘实时表中无法分拣工件的来料托盘信息”方法
                        clearUnsortablePartSourcePalletInfo(matchingPartRealtimeList, partJsonArray, partArrayReturn);
                    }
                    grabablePartDetailsService.grabablePartDetails(standardParts, null, station3, targetPalletBasic,
                            sourcePalletBasic, palletPostStackPartId,
                            partModelJsonObject, identifyPartModelJsonObject, null, externalPartModel);
                    break;
                } else {
                    //获取需要返回的工件实时表数据，
                    String matchingPartRealTimeId = "";

                    for (Map<String, Object> map : matchingPartRealtimeList) {
                        String partModel = StringUtils.getStringValue(map.get("part_model"));
                        int status = StringUtils.getIntegerValue(map.get("status"));
                        //如果是双抓工件，利用旋转180度的工件进行查找，找到后根据托盘旋转角度转换码放坐标
                        String findPlacePartModel = partModel;
                        int grabType = StringUtils.getIntegerValue(map.get("grab_type"));
                        if(grabType == 2){
                            Double palletReadyAngle = taskTargetPallet.getPallet_ready_angle();
                            if(palletReadyAngle != null && palletReadyAngle > 0){
                                Double newPartAngle = palletReadyAngle;
                                if(partModel.contains("$$")){
                                    String[] oldPartModelArray = partModel.split("\\$\\$");
                                    double oldPartAngle = StringUtils.getDoubleValue(oldPartModelArray[1]);
                                     newPartAngle = oldPartAngle + palletReadyAngle;
                                    findPlacePartModel = oldPartModelArray[0];
                                }
                                if(newPartAngle >= 360){
                                    newPartAngle = newPartAngle - 360;
                                }
                                if(newPartAngle > 0){
                                    findPlacePartModel += "$$" +newPartAngle.intValue();
                                }
                            }
                        }

                        if (findPlacePartModel.equals(realPartModel) && status == -1) {
                            //更新到数据库
                            /*补充更新  请求托盘位置时间 与  托盘已码放工件信息表ID*/
                            matchingPartRealTimeId = StringUtils.getStringValue(map.get("id"));
                            MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.findByID(matchingPartRealTimeId);
                            StructureParts structurePart = structurePartsService.findByField("structure_model", matchingPartRealtimes.getStructure_model());
                            int casingForm = structurePart.getCasing_form();
                            String casingModel = "";
                            if (casingForm == 1) {
                                //  如果结构件每层排版图相同，则图纸的套料图型号为“结构件型号”+“$$00”
                                casingModel = structurePart.getStructure_model() + "$$" + "00";
                            }
                            if (casingForm == 2) {
                                //   结构件每层一张图纸，图纸的套料图型号为“结构件型号”+“$$”+“层号”,层号为2位数字，不足2位前面补零。
                                casingModel = structurePart.getStructure_model() + "$$" + String.format("%02d", layers);
                            }
                            map.put("palletPostStackPartId", "combinetask$$" + casingModel + "$$" + matchingPartRealtimes.getSort_number());
                            /*----------------------------------------------------*/
                            matchingPartRealtimesService.updateDataByextErnalPartModel(map);
                            break;
                        }
                    }
                    if (StringUtils.isEmpty(matchingPartRealTimeId)) {
                        continue;
                    } else {
                        isFindPart = true;
                    }
                    MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesService.findByID(matchingPartRealTimeId);
                    //b.“工件是否可码放到目标托盘”canPutPart赋值为true；
                    canPutPart = true;
                    //c.获取结构件信息。根据“需要返回的工件实时表数据”的“结构件型号”从“结构件表”查询。
                    StructureParts structurePart = structurePartsService.findByField("structure_model", matchingPartRealtimes.getStructure_model());
                    //d.拼接套料图型号。如果“结构件信息”的“图纸形式”为1每层排版图相同，套料图型号为“结构件型号”+“$$00”，否则料图型号为“结构件型号”+“$$”+“层号”,层号为2位数字，不足2位前面补零
                    int casingForm = structurePart.getCasing_form();
                    String casingModel = "";
                    if (casingForm == 1) {
                        //  如果结构件每层排版图相同，则图纸的套料图型号为“结构件型号”+“$$00”
                        casingModel = structurePart.getStructure_model() + "$$" + "00";
                    }
                    if (casingForm == 2) {
                        //   结构件每层一张图纸，图纸的套料图型号为“结构件型号”+“$$”+“层号”,层号为2位数字，不足2位前面补零。
                        casingModel = structurePart.getStructure_model() + "$$" + String.format("%02d", layers);
                    }
                    //e.获取钢板工件信息。根据“套料图型号”、“工件型号”和“需要返回的工件实时表数据”的工件序号从“套料图工件表查询”。
                    CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casingModel, matchingPartRealtimes.getSort_number());
                    //⑤　如果变量“请求最大可抓取的工件摞记录数”maxNumsOfTryingToGrab为-1，调用“更新配盘合盘实时表中无法分拣工件的来料托盘信息”方法。
                    if (maxNumsOfTryingToGrab == -1) {
                        // 调用“更新配盘合盘实时表中无法分拣工件的来料托盘信息”方法
                        clearUnsortablePartSourcePalletInfo(matchingPartRealtimeList, partJsonArray, partArrayReturn);
                    }
                    //f.调用与视觉“发送可抓取工件详细信息”接口，跳出所有循环。
                    grabablePartDetailsService.grabablePartDetails(standardParts, casingPart, station3, targetPalletBasic,
                            sourcePalletBasic, "combinetask$$" + casingModel + "$$" + matchingPartRealtimes.getSort_number(),
                            partModelJsonObject, identifyPartModelJsonObject, structurePart, matchingPartRealtimes.getPart_model());
                    break;
                }
            }
            // ⑦　变量“已尝试抓取的工件摞在原请求报文中的索引”triedIndex设置为
            // “返回配盘合盘来料托盘可抓取的工件位置信息”接口返回值中的已尝试抓取的工件摞在原请求报文中的索引triedIndex。
            triedIndex = resp.getInteger("triedIndex");

            // ⑧　如果尝试返回最大可抓取的工件记录数maxNumsOfTryingToGrab大于0，
            // 变量“需分拣工件摞数量”partPilesQty 减去尝试返回最大可抓取的工件记录数maxNumsOfTryingToGrab。否则，跳出循环。
            if (returnMaxNumsOfTryingToGrab > 0) {
                partPilesQty -= returnMaxNumsOfTryingToGrab;
            } else {
                break;
            }
        }
        // （20）如果“可抓取工件数量”canSortPartQty 为0，
        // 记录日志“从视觉子系统【接收识别托盘工件码放位置信息】没有可抓取的工件摞，申请拉走来料托盘”，异步调用“来料托盘分拣完成后处理”。结束处理。
        if (canSortPartQty == 0) {
            log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】没有可抓取的工件摞，使用下一个来料托盘",
                    logStationNo, logData, keyFieldsMap));
            //异步调用“来料托盘分拣完成后处理”。结束处理。 completedSourcePallet 已分拣完成的生产任务来料托盘实体（必须）
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        sourcePalletSortCompletedService.processAfterSourcePalletSortCompleted(sourcePallet);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }).start();
            return;
        }
        if (!isFindPart) {
            log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】需要抓取的工件没有匹配的可抓取的工件摞，使用下一个来料托盘",
                    logStationNo,logData, keyFieldsMap));
            //异步调用“来料托盘分拣完成后处理”。结束处理。 completedSourcePallet 已分拣完成的生产任务来料托盘实体（必须）
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        sourcePalletSortCompletedService.processAfterSourcePalletSortCompleted(sourcePallet);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }).start();
            return;
        }

        // （21）如果“工件是否可码放到目标托盘”canPutPart为false，记录日志“从视觉子系统【接收识别托盘工件码放位置信息】目标托盘无可用位置，申请拉走目标托盘”
        // ，异步调用“配盘任务未完成目标托盘已满后处理”。结束处理。
        if (!canPutPart && isFindPart) {
            log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】目标托盘无可用位置，申请拉走目标托盘", logStationNo, logData, keyFieldsMap));
            //（21）异步调用“配盘任务未完成目标托盘已满后处理”。结束处理。  taskTargetPallets 	生产任务目标托盘实体（必须）
            String pallet_no = targetPalletBasic.getPallet_no();
            TaskTargetPallets taskTargetPallets = taskTargetPalletsService.findByField("target_pallet_no", pallet_no);
            targetPalletFulledService.processAfterTargetPalletFulled(taskTargetPallets);//targetPalletBasic  pallet_no
        }
        // （21）预规划下一个来料托盘。如果生产任务来料托盘实体的预规划状态为0未规划，。
        if (taskSourcePallet.getPreplan_status() == 0) {
            // 异步调起“预规划下一个来料托盘”方法
            String taskSourcePalletNo = taskSourcePallet.getSource_pallet_no();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        log.debug(logService.formatMap("处理识别来料托盘工件码放位置信息方法中调用预规划下一个来料托盘方法", station3.getStationNoL1(), logData, null));
                        schedueTaskService.planNextSourcePallet(task, station3, taskSourcePalletNo);
                    } catch (Exception e) {
                        e.printStackTrace();
                        log.error(logService.formatMap("预规划下一个来料托盘出现异常", "XTJK", keyFieldsMap));
                    }
                }
            }).start();
        }

        // （22）记录日志“从视觉子系统【接收识别托盘工件码放位置信息】接收成功”。
        log.debug(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】接收成功", logStationNo,
                JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));


    }

    /**
     * @param station3    三级工位实体
     * @param palletBasic 托盘基础信息实体
     * @param parts       可抓取工件型号摞列表
     * @desc 5.4.2处理识别目标托盘工件码放位置信息
     */
    public void processIdentifyTargetPallet(Station station3, PalletBasic palletBasic, JSONArray parts, JSONObject paramJsonObject, String fileName, LinkedHashMap<String, Object> keyFieldsMap) {
       String logStationNo = station3.getStationNoL1();

        //（1）获取“生产任务目标托盘实体”（taskTargetPallet）。根据入参“托盘基础信息实体”的“托盘编号”从“生产任务目标托盘表”获取。
        TaskTargetPallets taskTargetPallets = taskTargetPalletsService.findByField("target_pallet_no",palletBasic.getPallet_no());

        //（2）获取“生产任务实体”（task）。根据“生产任务目标托盘实体”（taskTargetPallet）的“任务编号”从“生产任务表”获取。
        Tasks tasks = taskService.findByField("task_no",taskTargetPallets.getTask_no());

        //（3）获取“生产任务类型”（taskType）。根据“生产任务实体”task获取“任务类型”属性。
        int taskType = tasks.getTask_type();

        //（4）定义变量“目标托盘已码放工件列表”List<Map<String,Object>> sortedPartList。
        List<Map<String,Object>> sortedPartList = new ArrayList<>();

        // 如果是合盘任务（生产任务类型为2合盘任务）调用“获取合盘任务目标托盘已码放工件列表”方法。
        // 如果是配盘任务（生产任务类型为1配盘任务），调用“获取配盘任务目标托盘已码放工件列表”方法。
        // 并将方法返回值赋值给变量“目标托盘已码放工件列表”。
        if(2 == taskType){
            sortedPartList = getCombineTargetPalletSortedPartList(palletBasic,tasks);
        }else if(1 == taskType){
            sortedPartList = getMatchTargetPalletSortedPartList(palletBasic);
        }

        //（5）定义并获取变量“目标托盘就绪角度”double palletAngle。
        // 调用“获取目标托盘就绪角度”方法，将方法返回值赋值给变量“目标托盘就绪角度”。
        double palletAngle = getTargetPalletAngle(palletBasic,parts,sortedPartList);

        //（6）如果“目标托盘就绪角度”小于0，打印日志“从视觉子系统【接收识别托盘工件码放位置信息】未能识别目标托盘就绪角度”，结束处理。
        if(palletAngle < 0){
            log.error(logService.formatMap("从视觉子系统【接收识别托盘工件码放位置信息】未能识别目标托盘就绪角度", logStationNo,
                    JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue)+JSON.toJSONString(sortedPartList, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            return;
        }
        keyFieldsMap.put("Angle",palletAngle);
        //（7）更新“生产任务目标托盘表”的“托盘就绪角度”为变量“目标托盘就绪角度”，更新条件：ID为获取的“生产任务目标托盘实体”的ID。
        //（8）通过获取的“生产任务目标托盘实体”的ID更新“生产任务目标托盘实表”的“是否转运后第一次使用”为0否。
        taskTargetPallets.setPallet_ready_angle(palletAngle);
        taskTargetPallets.setIs_first_use(0);
        taskTargetPalletsService.save(taskTargetPallets);

        //（9）通过获取的“生产任务实体”（task）调用“收到新任务后处理”方法。
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(500);
                    TaskTargetPallets needTaskTargetPallets = taskTargetPalletsService.findByID(taskTargetPallets.getId());
                    Tasks task = taskService.findByField("task_no",taskTargetPallets.getTask_no());
                    List<Map<String, Object>> partsSizeListMap = matchingPartRealtimesService.getPartsSizeListMap(taskTargetPallets.getTask_no(), station3.getPartSizeTypeNos(), 5);
                    boolean existSingleGrab = false;
                    boolean existDoubleGrab = false;
                    if (partsSizeListMap!=null&&partsSizeListMap.size()>0){
                        for(Map<String, Object> map : partsSizeListMap){
                            Integer grab_type = StringUtils.getIntegerValue(map.get("grab_type"));
                            if (grab_type==1){
                                existSingleGrab = true;
                            }else if (grab_type==2){
                                existDoubleGrab = true;
                            }
                        }
                    }
                    log.debug(logService.formatMap("【接收识别目标托盘工件码放位置信息】调用【继续任务处理】", logStationNo,
                            JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                    schedueTaskService.processForContinueTask(needTaskTargetPallets, task, station3, existSingleGrab, existDoubleGrab);
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
                    log.debug(logService.formatMap("【接收识别目标托盘工件码放位置信息】调用【继续任务处理】异常", logStationNo,
                            JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                }
            }
        }).start();
        log.debug(logService.formatMap("从视觉子系统【接收识别目标托盘工件码放位置信息】接收成功", logStationNo,
                JSON.toJSONString(paramJsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));

    }

    /**
     * @param palletBasic 托盘基础信息实体
     * @param task        生产任务实体
     * @desc 5.4.2.1.获取合盘任务目标托盘已码放工件列表
     */
    private List<Map<String,Object>> getCombineTargetPalletSortedPartList(PalletBasic palletBasic,Tasks task){
        //（1）获取“结构件型号”structureModel。根据入参“生产任务实体”获取“结构件型号”。
        String structureModel = task.getStructure_model();

        //（2）获取“结构件实体”structurePart。根据“结构件型号”从“结构件表”获取。
        StructureParts structureParts = structurePartsService.findByField("structure_model",structureModel);
        String casingModel = structureModel + "$$00";
        if(structureParts.getCasing_form() == 2){
            casingModel = structureModel + "$$01";
        }

        //（3）获取第一层“已码放工件列表”sortedPartList。
        // 通过“配盘合盘实时表”和“套料图工件表”联表查询
        // “配盘合盘实时表”的“id”（命名为工件位置标识part_position_mark）、“工件型号”和
        // “套料图工件表”的“工件重心x坐标”、“工件重心y坐标”，
        // “配盘合盘实时表”和“套料图工件表”联表条件：“工件型号”、“工件序号”、“套料图型号”在“结构件型号”+“$$00”和“结构件型号”+“$$01”范围内。
        // 查询条件：“配盘合盘实时表”的“目标托盘编号”为入参“托盘基础信息实体”的托盘编号，“配盘合盘实时表”的“码盘状态”为5分拣（码盘）成功，“配盘合盘实时表”的“层号”为1。
        List<Map<String,Object>> sortedPartList = matchingPartRealtimesService.getPartsByPalletNo(palletBasic.getPallet_no(),casingModel);

        //（4）返回“已码放工件列表”sortedPartList。
        return sortedPartList;
    }

    /**
     * @param palletBasic 托盘基础信息实体
     * @desc 5.4.2.2.获取配盘任务目标托盘已码放工件列表
     */
    private List<Map<String,Object>> getMatchTargetPalletSortedPartList(PalletBasic palletBasic){

        //（1）获取“已码放工件列表”sortedPartList。
        // 通过“托盘预码放工件信息表”和“标准工件表”联表查询，
        // 联表条件：“托盘预码放工件信息表”的“工件型号”为“标准工件表”的“工件型号”，
        // 查询“托盘预码放工件信息表”的“id”（命名为工件位置标识part_position_mark）、“工件型号”、“工件左上角X坐标”、“工件左上角Y坐标”、“放置工件角度”，
        // “标准工件表”的“抓取工件类型”、“工件重心x坐标”、“工件重心y坐标”、“工件长度”、“工件宽度”，
        // 查询条件：“托盘预码放工件信息表”的“托盘基础信息表id”为入参“托盘基础信息实体”的id。
        List<Map<String,Object>> sortedPartList = palletPreStackPartService.getPartsByPalletNo(palletBasic.getPallet_no());

        //（2）整理“已码放工件列表”。遍历“已码放工件列表”，对于每条已码放工件记录执行以下逻辑：
        for(Map<String,Object> map : sortedPartList){
            int grabType = StringUtils.getIntegerValue(map.get("grab_type"));//抓取工件类型
            double coreXBasePart = StringUtils.getDoubleValue(map.get("core_x_base_part"));//工件重心x坐标
            double coreYBasePart = StringUtils.getDoubleValue(map.get("core_y_base_part"));//工件重心y坐标
            double partWidth = StringUtils.getDoubleValue(map.get("part_width"));//工件宽度
            double partLength = StringUtils.getDoubleValue(map.get("part_length"));//工件长度
            double leftTopX = StringUtils.getDoubleValue(map.get("left_top_x"));//工件左上角X坐标
            double leftTopY = StringUtils.getDoubleValue(map.get("left_top_y"));//工件左上角Y坐标
            double placeAngle = StringUtils.getDoubleValue(map.get("place_angle"));//放置工件角度
            //①　如果“抓取工件类型”为2双抓，当前记录的“工件重心x坐标”累加“工件左上角X坐标”、“工件重心y坐标”累加“工件左上角Y坐标”。
            double coreXBasePartForSave = -1;
            double coreYBasePartForSave = -1;
            if(2 == grabType){
                coreXBasePartForSave = coreXBasePart + leftTopX;
                coreYBasePartForSave = coreYBasePart + leftTopY;
            }else if(1 == grabType){ //②　如果“抓取工件类型”为1单抓：
                if(0 == placeAngle){
                    //A.“放置工件角度”为0度时，
                    // 当前记录的“工件重心x坐标”累加“工件左上角X坐标”、
                    // “工件重心y坐标”累加“工件左上角Y坐标”。
                    coreXBasePartForSave = coreXBasePart + leftTopX;
                    coreYBasePartForSave = coreYBasePart + leftTopY;
                }else if(90 == placeAngle){
                    //B.“放置工件角度”为90度时，
                    // 当前记录的“工件重心x坐标”=“工件左上角X坐标”+（“工件宽度”-“工件重心y坐标”）；
                    // “工件重心y坐标”=“工件左上角Y坐标”+（“工件长度”-“工件重心x坐标”）。
                    coreXBasePartForSave = leftTopX + (partWidth - coreXBasePart);
                    coreYBasePartForSave = leftTopY + (partLength - coreYBasePart);
                }else if(180 == placeAngle){
                    //C.“放置工件角度”为180度时，
                    // 当前记录的“工件重心x坐标”=“工件左上角X坐标”+（“工件长度”-“工件重心x坐标”）；
                    // “工件重心y坐标”=“工件左上角Y坐标”+（“工件宽度”-“工件重心y坐标”）。
                    coreXBasePartForSave = leftTopX + (partLength - coreXBasePart);
                    coreYBasePartForSave = leftTopY + (partWidth - coreYBasePart);
                }else if(270 == placeAngle){
                    //D.“放置工件角度”为270度时，
                    // 当前记录的“工件重心x坐标”=“工件左上角X坐标”+“工件重心y坐标”；
                    // “工件重心y坐标”=“工件左上角Y坐标”+（“工件长度”-“工件重心x坐标”）。
                    coreXBasePartForSave = leftTopX + coreYBasePart;
                    coreYBasePartForSave = leftTopY +  (partLength - coreXBasePart);
                }
            }
            map.put("core_x",coreXBasePartForSave);
            map.put("core_y",coreYBasePartForSave);
        }

        //（3）返回“已码放工件列表”。
        return sortedPartList;
    }


    /**
     * @param parts              识别出的工件型号摞列表
     * @param sortedPartList     已码放工件列表
     * @desc 5.4.2.3.获取目标托盘就绪角度
     */
    private double getTargetPalletAngle(PalletBasic palletBasic,JSONArray parts,List<Map<String,Object>> sortedPartList){
        //（1）如果“已码放工件列表”为空，返回0，结束处理。
        if(sortedPartList == null || sortedPartList.size() == 0){
            return 0;
        }
        //（2）定义常量数组“托盘可就绪角度集合”final static int[] angleArray = {0,90,180,270}。
        //（3）定义常量“允许的误差范围”final static double allowVisionOffset= 5.0（5毫米）。

        PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
        double palletLength = palletType.getLength();
        double palletWidth = palletType.getWidth();
        //（4）定义变量“托盘旋转角度”double palletAngle，默认值为-1。
        double palletAngle = -1;
        //（5）遍历“托盘可就绪角度集合”，执行以下逻辑：
        for(int i : Global.angleArray){
            //①　定义变量“已比对工件位置标识集合”List<String//工件位置标识part_position_mark> comparePartPositionMarkList。
            List<String> comparePartPositionMarkList = new ArrayList<>();
            //②　遍历“识别出的工件型号摞列表”，执行以下逻辑：
            for(int j=0;j<parts.size();j++){
                JSONObject partJsonObject = parts.getJSONObject(j);
                //A.获取“识别出的工件型号”、“识别出的工件重心x坐标”、“识别出的工件重心y坐标”。
                String partModel = partJsonObject.getString("part_model");
                double coreX = partJsonObject.getDouble("core_x_mm");
                double coreY = partJsonObject.getDouble("core_y_mm");
                //B.遍历“已码放工件列表”，执行以下逻辑：
                for(Map<String,Object> map : sortedPartList){
                    //获取“工件位置标识”、“已码放工件型号”、“已码放工件序号”、“已码放工件层号”、“已码放工件重心x坐标”、“已码放工件重心y坐标”。
                    String sortedPartPositionMark = StringUtils.getStringValue(map.get("part_position_mark"));
                    String sortedPartModel = StringUtils.getStringValue(map.get("part_model"));
                    if (sortedPartModel.contains("$$")) {
                        sortedPartModel = sortedPartModel.split("\\$\\$")[0];
                    }
                    double sortedPartCoreXOld = StringUtils.getDoubleValue(map.get("core_x"));
                    double sortedPartCoreYOld = StringUtils.getDoubleValue(map.get("core_y"));
                    //如果“识别出的工件型号”不等于“已码放工件型号”，跳过当前“已码放工件”。
                    if(!partModel.equals(sortedPartModel)){
                        continue;
                    }
                    //如果“已比对工件位置标识集合”中包括“工件位置标识”，跳过当前“已码放工件”。
                    if(comparePartPositionMarkList.contains(sortedPartPositionMark)){
                        continue;
                    }
                    //根据“托盘可就绪角度”转换“已码放工件重心x坐标”、“已码放工件重心y坐标”。
                    double[] sortedPartCoreArray = conver(sortedPartCoreXOld,sortedPartCoreYOld,palletWidth,palletLength,i);
                    double sortedPartCoreXNew = sortedPartCoreArray[0];
                    double sortedPartCoreYNew = sortedPartCoreArray[1];
                    //如果“识别出的工件重心x坐标”与“已码放工件重心x坐标”差值在“允许的误差范围”内、“
                    // 识别出的工件重心y坐标”与“已码放工件重心y坐标”差值在“允许的误差范围”内，
                    // 则在“已比对工件位置标识集合”中添加“工件位置标识”。
                    if(Math.abs(coreX - sortedPartCoreXNew) <= Global.allowVisionOffset &&
                            Math.abs(coreY - sortedPartCoreYNew) <= Global.allowVisionOffset){
                        comparePartPositionMarkList.add(sortedPartPositionMark);
                    }
                }

            }
            //③　如果“已比对工件位置标识集合”数量与“识别出的工件型号列表”数量相等，将变量“托盘旋转角度”赋值为当前“托盘可就绪角度”，返回“托盘旋转角度”。
            if(comparePartPositionMarkList.size() == parts.size()){
                return i;
            }

        }
        //（6）返回“托盘旋转角度”。
        return palletAngle;
    }

    private double[] conver(double x,double y,double w,double l,int a){
        double[] resultArray = new double[2];
        resultArray[0] = x;
        resultArray[1] = y;
        if(a == 90){
            resultArray[0] = w-y;
            resultArray[1] = x;
        }else if(a == 180){
            resultArray[0] = l-x;
            resultArray[1] = w-y;
        }else if(a == 270){
            resultArray[0] = y;
            resultArray[1] = l-x;
        }
        return resultArray;
    }

    /**
     * @param matchingPartRealtimeList 当前任务来料托盘工件列表
     * @param allParts                 所有工件型号摞列表
     * @param sortableParts            可抓取工件型号摞列表
     * @desc 5.4.3.更新配盘合盘实时表中无法分拣工件的来料托盘信息
     */
    public void clearUnsortablePartSourcePalletInfo(List<Map<String, Object>> matchingPartRealtimeList, JSONArray allParts, JSONArray sortableParts) {
        //来料托盘剩余工件数量集合
        Map<String, Integer[]> sourcePalletPartQty = new HashMap<>();
        //（2）调用“获取来料托盘剩余工件数量”方法获取数据。 来料托盘编号 sourcePalletNo
        String source_pallet_no = StringUtils.getStringValue(matchingPartRealtimeList.get(0).get("source_pallet_no"));
        sourcePalletPartQty = sourcePalletPartModelDetailService.getSourcePalletRemainingPartQty(source_pallet_no);

        //2.计算单个工件厚度。用所有摞的工件高度和除以剩余工件数量。
        //工件型号总高度集合
        Map<String, Double> partModelHeightMap = new HashMap<>();
        for (Object allPart : allParts) {
            JSONObject jsonObject = (JSONObject) allPart;
            String part_model = jsonObject.getString("externalPartModel");
//            String realPartModel = jsonObject.getString("realPartModel");
            if (partModelHeightMap.containsKey(part_model)) {
                //（1）value值加上当前“工件型号摞”的“  本摞高度”（height）。
                // 否则，“工件型号总高度集合”添加一条数据，key为当前“工件型号摞”的工件型号， value为当前“工件型号摞”的“本摞高度”（height）。
                partModelHeightMap.put(part_model, partModelHeightMap.get(part_model) + jsonObject.getDoubleValue("height"));
            } else {
                partModelHeightMap.put(part_model, jsonObject.getDoubleValue("height"));
            }
        }
        //（2）定义变量“单个工件的厚度集合”Map<String，Double> singlePartHeightMap。遍历“工件型号总高度集合”，对每条工件型号总高度数据执行以下逻辑：
        Map<String, Double> singlePartHeightMap = new HashMap<>();
        for (String key : partModelHeightMap.keySet()) {
            //①　根据工件型号从“来料托盘剩余工件数量集合”中获取工件剩余数量（value索引值为3）。
            Integer[] integers = sourcePalletPartQty.get(key);
            //工件剩余数量
            if (integers != null) {
                Integer qty = integers[3];
                //②　获取单个工件的厚度，使用工件型号总高度除以工件剩余数量。
                double thickness = partModelHeightMap.get(key) / qty;
                //③　“单个工件的厚度集合”中添加数据，key为工件型号，value为单个工件的厚度。
                singlePartHeightMap.put(key, thickness);
            }
        }
        //3.计算每种工件型号可分拣的数量。设计思路：
        /*
         * （1） 定义变量“可分拣摞索引列表”sortingPartPilesIndexList。遍历入参“可抓取工件型号摞列表”，
         * 将 “当前工件摞在原请求报文中的索引”  （originalIndex）添加到“可分拣摞索引列表”sortingPartPilesIndexList中。*/
        ArrayList<Integer> sortingPartPilesIndexList = new ArrayList<>();
        for (Object sortablePart : sortableParts) {
            JSONObject partObj = JSON.parseObject(JSONObject.toJSONString(sortablePart));
            sortingPartPilesIndexList.add(partObj.getIntValue("originalIndex"));
        }
        // （2）定义变量“识别后不能分拣的工件型号列表”unSortingPartModelSet。
        ArrayList<String> unSortingPartModelSet = new ArrayList<>();
        //（3）定义变量“可抓取工件型号数量集合”Map<String,Integer> sortingPartModelQtyMap。
        Map<String, Integer> sortingPartModelQtyMap = new HashMap<>();

        //(4)计算每摞可抓取的数量。遍历入参“所有工件型号摞列表”，对于每条工件型号摞数据执行以下逻辑
        for (int i = 0; i < allParts.size(); i++) {
            JSONObject jsonObject = allParts.getJSONObject(i);
            Integer needToGrab = jsonObject.getInteger("grabType");
            //①　如果“抓取工件类型”（grabType）为0无需抓取
            if (needToGrab == 0) {
                continue;
            }
            String part_model = jsonObject.getString("externalPartModel");
            String realPartModel = jsonObject.getString("realPartModel");
            if (StringUtils.isEmpty(realPartModel)) {
                realPartModel = part_model;
            }
            if (!sortingPartPilesIndexList.contains(i)) {
                unSortingPartModelSet.add(realPartModel);
                continue;
            }
//③　获取当前工件型号的单个工件的厚度。根据当前“工件型号摞”的“工件型号”从变量“单个工件的厚度集合”中获取。
//            String part_model = jsonObject.getString("part_model");
            //单个工件的厚度
            Double singleThinckness = singlePartHeightMap.get(part_model);
            //④　计算当前摞可抓取的工件数量。使用当前“工件型号摞”的“本摞高度”（height）除以单个工件的厚度（向下取整）。
            double height = jsonObject.getDoubleValue("height");
            //可抓取的工件数量
            int canCatchPartCount = (int) Math.floor(height / singleThinckness);
//            String externalPartModel = jsonObject.getString("externalPartModel");
            /*⑤　如果变量“可抓取工件型号数量集合”的key包含当前“工件型号摞”的“外部工件型号”externalPartModel，
            value加上当前摞可抓取的工件数量。否则，变量“可抓取工件型号数量集合”添加一条数据，
            key为当前“工件型号摞”的“外部工件型号”externalPartModel，value为当前摞可抓取的工件数量。*/
            if (sortingPartModelQtyMap.containsKey(realPartModel)) {
                sortingPartModelQtyMap.put(realPartModel, sortingPartModelQtyMap.get(realPartModel) + canCatchPartCount);
            } else {
                sortingPartModelQtyMap.put(realPartModel, canCatchPartCount);
            }
        }
        //整理变量“可抓取工件型号数量集合”sortingPartModelQtyMap。
        for (String key : sortingPartModelQtyMap.keySet()) {
            /*如果当前工件型号（key）不在变量“识别后不能分拣的工件型号列表”中，说明当前工件型号所有摞都可以抓取，
            则将“可抓取工件型号数量集合”中当前工件型号的数量（value）设置为变量“来料托盘剩余工件数量集合”中对应工件型号的工件剩余数量（value索引值为3）。*/
            if (!unSortingPartModelSet.contains(key)) {
                String partModel = key;
                if (partModel.contains("$$")) {
                    partModel = partModel.split("\\$\\$")[0];
                }
                Integer[] integers = sourcePalletPartQty.get(partModel);
                int val = integers[3];
                sortingPartModelQtyMap.put(key, val);
            }
        }
        //  4.更新配盘合盘工件实时表。根据工件型号可抓取的数量，将 来料托盘对应工件型号 超过可抓取数量 的记录中来料托盘相关信息更新为空。
        //（1）定义变量“需要更新的配盘合盘工件实时表ID集合”updateMatchingPartRealtimeIDList。循环入参“当前任务来料托盘工件列表”，对于每个工件执行以下逻辑：
        ArrayList<String> updateMatchingPartRealtimeIDList = new ArrayList<>();
        for (Map<String, Object> matchingPartRealtimes : matchingPartRealtimeList) {
            int status = StringUtils.getIntegerValue(matchingPartRealtimes.get("status"));
            if (status == 5) {
                continue;
            }
            String part_model = StringUtils.getStringValue(matchingPartRealtimes.get("part_model"));
            if (sortingPartModelQtyMap.containsKey(part_model) && sortingPartModelQtyMap.get(part_model) > 0) {
                sortingPartModelQtyMap.put(part_model, sortingPartModelQtyMap.get(part_model) - 1);
                continue;
            }
            //③　 将当前实时表工件记录的id添加到变量“需要更新的配盘合盘工件实时表ID集合”中。
            String id = StringUtils.getStringValue(matchingPartRealtimes.get("id"));
            updateMatchingPartRealtimeIDList.add(id);
        }
        // （2）一次性更新配盘合盘工件实时表的“预规划可分拣”为0否，更新条件：id在变量“需要更新的配盘合盘工件实时表ID集合”中。
        matchingPartRealtimesService.updateMatchingPartRealtime(updateMatchingPartRealtimeIDList);

    }

    /**
     * 5.4.4.	获取目标托盘中双抓工件旋转角度集合
     *
     * @param palletBasic 目标托盘基础信息实体
     * @param task        生产任务实体
     * @param layers      当前任务层数
     * @return 目标托盘中双抓工件旋转角度集合Map<String, List < Double>> partModelRotationAngleMap （key为工件型号，value为旋转角度列表）
     */
    public Map<String, List<Double>> getTargetPalletPartModelAngle(PalletBasic palletBasic, Tasks task, int layers) {
        //（1）定义变量“目标托盘中双抓工件旋转角度集合”Map<String,List<Double>> partModelRotationAngleMap。
        Map<String, List<Double>> partModelRotationAngleMap = new LinkedHashMap<>();
        //（2）如果入参“生产任务实体”的“任务类型”为1配盘任务。
        if (task.getTask_type() == 1) {
            //①　获取托盘预码放工件信息列表palletPreStackPartList。
            // 通过“托盘预码放工件信息表”查询，查询条件：“托盘基础信息表ID”为入参“目标托盘基础信息实体”的ID，“放置工件端拾器旋转角度2”不为空。
            List<PalletPreStackPart> palletPreStackPartList = palletPreStackPartService.getPalletPreStackPartList(palletBasic.getId());
            //②　遍历“托盘预码放工件信息列表”，对于每条托盘预码放工件信息执行以下逻辑：
            for (PalletPreStackPart palletPreStackPart : palletPreStackPartList) {
                //A.	获取“工件型号”和“放置工件角度”字段。
                String partModel = palletPreStackPart.getPart_model();
                Double partRotationAngle = palletPreStackPart.getPut_rotation_angle();
                //B.	获取“外部工件型号”，通过“$$”分割“工件型号”获得数组的第一条。
                String[] externalPartModelArray = StringUtils.getStringValue(partModel).split("\\$\\$");
                String externalPartModel = "";
                if (externalPartModelArray.length > 0) {
                    externalPartModel = externalPartModelArray[0];
                } else {
                    externalPartModel = partModel;
                }
                //C.
                // 如果变量“目标托盘中双抓工件旋转角度集合”中包含当前托盘预码放工件信息的“外部工件型号”，
                // 将当前托盘预码放工件信息的“放置工件角度”添加到返回值value的列表中。
                //D.
                // 如果变量“目标托盘中双抓工件旋转角度集合”中不包含当前托盘预码放工件信息的“外部工件型号”，
                // 将当前托盘预码放工件信息的“外部工件型号”和“放置工件角度”添加到返回值中。
                if (partModelRotationAngleMap.containsKey(externalPartModel)) {
                    List<Double> partRotationAngleList = partModelRotationAngleMap.get(externalPartModel);
                    partRotationAngleList.add(partRotationAngle);
                } else {
                    List<Double> partRotationAngleList = new ArrayList<>();
                    partRotationAngleList.add(partRotationAngle);
                    partModelRotationAngleMap.put(externalPartModel, partRotationAngleList);
                }
            }
        }
        //（3）如果入参“生产任务实体”的“任务类型”为2合盘任务。
        if (task.getTask_type() == 2) {
            //①　获取结构件实体structurePart。根据“生产任务实体”的“结构件型号”字段从“结构件表”获取。
            StructureParts structurePart = structurePartsService.findByField("structure_model", task.getStructure_model());
            //②　获取“套料图型号”casingModel。根据“结构件实体”的“图纸形式”拼接“套料图型号”。
            int casingForm = structurePart.getCasing_form();
            String casingModel = "";
            if (casingForm == 1) {
                //  如果结构件每层排版图相同，则图纸的套料图型号为“结构件型号”+“$$00”
                casingModel = structurePart.getStructure_model() + "$$" + "00";
            }
            if (casingForm == 2) {
                //   结构件每层一张图纸，图纸的套料图型号为“结构件型号”+“$$”+“层号”,层号为2位数字，不足2位前面补零。
                casingModel = structurePart.getStructure_model() + "$$" + String.format("%02d", layers);
            }
            //③　获取“套料图工件列表”casingPartList。根据“套料图工件表”查询，查询条件：“套料图ID”为“套料图型号”，“抓取工件类型”为2桁架双抓。
            List<CasingPart> casingPartList = casingPartService.getByCasingIDAndGarbType(casingModel, 2);
            //④　遍历“套料图工件列表”，对于每个套料图工件执行以下逻辑：
            for (CasingPart casingPart : casingPartList) {
                //A.获取“外部工件型号”和“放置工件角度”字段。
                String externalPartModel = casingPart.getExternal_part_model();
                Double partRotationAngle = casingPart.getRotation_angle();
                //B.如果变量“目标托盘中双抓工件旋转角度集合”中包含当前套料图工件的“外部工件型号”，
                // 将当前套料图工件的“放置工件角度”添加到返回值value的列表中。
                //C.如果变量“目标托盘中双抓工件旋转角度集合”不包含当前套料图工件的“外部工件型号”，
                // 将当前套料图工件的“外部工件型号”和“放置工件角度”添加到返回值中。
                if (partModelRotationAngleMap.containsKey(externalPartModel)) {
                    List<Double> partRotationAngleList = partModelRotationAngleMap.get(externalPartModel);
                    partRotationAngleList.add(partRotationAngle);
                } else {
                    List<Double> partRotationAngleList = new ArrayList<>();
                    partRotationAngleList.add(partRotationAngle);
                    partModelRotationAngleMap.put(externalPartModel, partRotationAngleList);
                }
            }
        }
        //（4）返回变量“目标托盘中双抓工件旋转角度集合”。
        return partModelRotationAngleMap;
    }

    /**
     * 5.4.5.	获取识别工件修正后的旋转角度
     *
     * @param partModelRotationAngleMap 目标托盘中双抓工件旋转角度集合
     * @param partModel                 外部工件型号
     * @param identifyAngle             识别的角度
     * @return 修正后的工件旋转角度Double angle
     */
    public Double getIdentifyPartModelAngle(Map<String, List<Double>> partModelRotationAngleMap, String partModel, Double identifyAngle) {

        //（1）如果入参“目标托盘中双抓工件旋转角度集合”中不包含入参“外部工件型号”，返回入参“识别的角度”。否则执行以下逻辑：
        if (!partModelRotationAngleMap.containsKey(partModel)) {
            return identifyAngle;
        }
        //（2）获取允许识别误差角度double errorAngle。（如何取值）
        double errorAngle = SysConfig.getDouble("errorAngle");
        //（3）获取当前工件旋转角度列表partModelRotationAngleList。
        // 从入参“目标托盘中双抓工件旋转角度集合”获取key为入参“外部工件型号”的value值。
        List<Double> partModelRotationAngleList = partModelRotationAngleMap.get(partModel);
        //（4）定义变量“修正后的工件旋转角度”angle，默认值为入参“识别的角度”。
        Double angle = identifyAngle;
        //（5）遍历“当前工件旋转角度列表”，
        for (Double aDouble : partModelRotationAngleList) {
            // 如果入参“识别的角度”与当前角度差值小于允许识别误差角度，变量“修正后的工件旋转角度”赋值为当前角度，跳出循环。
            if (Math.abs(identifyAngle - aDouble) < errorAngle) {
                angle = aDouble;
                break;
            }
        }
        //（6）返回变量“修正后的工件旋转角度”。
        return angle;
    }

}
