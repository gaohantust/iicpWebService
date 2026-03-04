package com.tjpd.sortingMatching.vision.template;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.param.data_interface.service.DataInterfaceParamService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sorting.stationPartTemplateRealtimes.damain.StationPartTemplateRealtimes;
import com.tjpd.sorting.stationPartTemplateRealtimes.service.StationPartTemplateRealtimesService;
import com.tjpd.sortingMatching.casingPartFeatures.domain.CasingPartFeatures;
import com.tjpd.sortingMatching.casingPartFeatures.service.CasingPartFeaturesService;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import com.tjpd.sortingMatching.standardPartFeatures.service.StandardPartFeaturesService;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerService;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerSubService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnTemplateVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
public class TemplateService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(TemplateService.class);
    private final LogService logService = new LogService();
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private StationPartTemplateRealtimesService stationPartTemplateRealtimesService;
    @Autowired
    private StandardPartSuckerService standardPartSuckerService;
    @Autowired
    private StandardPartSuckerSubService standardPartSuckerSubService;
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;
    @Autowired
    private StandardPartFeaturesService standardPartFeaturesService;
    @Autowired
    private StationService stationService;
    @Autowired
    private DataInterfaceParamService dataInterfaceParamService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private CasingPartSuckerService casingPartSuckerService;
    @Autowired
    private CasingPartFeaturesService casingPartFeaturesService;
    @Autowired
    private ReturnPartService returnPartService;

//    /**
//     * 组织报文发送模版
//     *
//     * @param task_no                        任务编号
//     * @param station_no                     工位编号（二级工位）
//     * @param part_model                     工件型号
//     * @param vision_templates_share_folders 视觉模板共享文件夹根目录
//     * @param is_coerce_synchronization      是否手动同步
//     * @return 0：表示无需同步模板   1：同步成功   2：同步失败
//     */
//    public Integer returnPartTemplate(String task_no, String station_no, String part_model, String casing_model,
//                                      String vision_templates_share_folders, boolean is_coerce_synchronization){
//        //调用“组织报文发送模版（带打磨数据）”，其中“工件边缘打磨打磨头轨迹”为null。
//        return returnPartTemplate(task_no, station_no, part_model, casing_model, vision_templates_share_folders, is_coerce_synchronization, null);
//
//    }

    /**
     * 组织报文发送模版（带打磨数据）
     *
     * @param task_no                        任务编号
     * @param station_no                     工位编号（一级工位或二级工位）
     * @param part_model                     工件型号
     * @param vision_templates_share_folders 视觉模板共享文件夹根目录
     * @param is_coerce_synchronization      是否手动同步
     * @return 0：表示无需同步模板   1：同步成功   2：同步失败 3：标准工件不存在
     */
    public Integer returnPartTemplate(String task_no, String station_no, String part_model, String casing_model,
                                      String vision_templates_share_folders, boolean is_coerce_synchronization) {
        String logMsg = "";
        String visionInterfaceType = stationService.getParam("vision_interface_type");

        //获取“工位实体”。根据入参工位编号调用“调取缓存数据通用方法”获取“工位实体”
        Station stationL2 = stationService.getStationByNo(station_no);
        int visionOriginPosition = stationL2.getVisionOriginPosition();

        // 根据二级工位，调用“BaseService”中的“getStation3sByParentId”方法，获取“停靠位下三级工位信息列表”。
        List<Station> station3sByParentId = casingService.getStation3sByParentId(stationL2.getId());
        Station stationL3 = station3sByParentId.isEmpty() ? null : station3sByParentId.get(0);

        //监控中心关键字map
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("TASK_NO", task_no);
        keyFieldsMap.put("CASING_MODEL", casing_model);
        keyFieldsMap.put("part_model", part_model);
        keyFieldsMap.put("STATION_NO2", stationL2.getStationNo() + ", " + stationL2.getStationShortName());
        keyFieldsMap.put("REQUEST_ID", UUIDGenerator.getUUID());
        keyFieldsMap.put("MODULE", "发送工件模板");

        //一级工位编号
        String stationNoL1 = stationL2.getStationNoL1();
        log.debug(logService.formatMap("向视觉子系统发送【发送工件匹配模板】开始处理", stationNoL1, null, keyFieldsMap));
        //获取图纸根目录。从缓存中获取参数图纸根目录
        String drawing_dir = stationService.getParam("drawing_dir");

        // 找到第一个"="的位置
        int firstEqualsIndex = vision_templates_share_folders.indexOf('=');
        // 从第一个"="后面开始找第二个"="
        int secondEqualsIndex = vision_templates_share_folders.indexOf('=', firstEqualsIndex + 1);

        String url = "";
        String stationNo1 = "";
        if (secondEqualsIndex == -1) {
            // 没有第二个"="，返回第一个"="后面的所有内容
            url = vision_templates_share_folders.substring(firstEqualsIndex + 1);
        } else {
            // 有第二个"="，返回两个"="之间的内容
            url = vision_templates_share_folders.substring(firstEqualsIndex + 1, secondEqualsIndex);
            stationNo1 = vision_templates_share_folders.substring(secondEqualsIndex + 1);
        }


        //获取标准工件实体。根据工件型号从“标准工件表”中获取标准工件实体。
        //获取标准工件图片。如果图纸根目录+“/”+标准工件实体的“工件图路径”属性对应的图片文件不存在，生成日志，返回false。
        StandardParts standardParts = standardPartsService.findByID(part_model);
        if (standardParts == null) {
            //如果视觉使用HTTP访问，不做文件处理
            if(!"1".equals(visionInterfaceType)){
                File file = new File(url);
                if (file == null || !file.exists()) {
                    logMsg = "视觉模板共享文件夹根目录：" + url + "无法访问";
                    log.error(logService.formatMap(logMsg, stationNoL1, "", keyFieldsMap));
                    return 2;
                }
                File[] partModelFiles = file.listFiles();
                for (File f : partModelFiles) {
                    String partModelFileName = f.getName();
                    if (partModelFileName.startsWith(part_model)) {
                        f.delete();
                    }
                }
            }
            stationPartTemplateRealtimesService.deleteByStationIdAndPartModel(station_no, part_model);
            logMsg = "工件型号为：" + part_model + "的标准工件在分拣系统不存在";
            log.error(logService.formatMap(logMsg, stationNoL1, "", keyFieldsMap));
            return 3;
        }
        //图片本地相对路径 像视觉系统发送图片时，需要使用“图纸根目录（drawing_dir）”和工件图路径拼合获得完整路径
        String image_path = standardParts.getImage_path();
        //获取图片格式 如：.bmp, .png
        String imagePattern = image_path.substring(image_path.lastIndexOf("."));

        //完整的标准工件路径
        String standardPartImagePath = drawing_dir + image_path;

        //④发送图片。首先验证分拣工控机标准工件图片是否存储，如果不存在提示错误日志，然后返回
        // 否则将标准工件图从图纸根目录+工件图路径拷贝到视觉模版共享文件夹根目录下。
        // 标准工件图名称为{标准工件ID}+工件图路径的扩展名。
        File file = new File(standardPartImagePath);
        if (!file.exists()) {
            logMsg = "工件型号为：" + part_model + ",存储路径为：" + standardPartImagePath + "的工件图在分拣系统不存在";
            log.error(logService.formatMap(logMsg, stationNoL1, "", keyFieldsMap));
            return 2;
        }
        //声明变量“是否需要生成工件边缘打磨数据”。默认值为false。
        //如果标准工件实体的“调用接口图纸来源”属性值和“2：工件边缘打磨”做与运算不为0时，变量“是否需要生成工件边缘打磨数据”为true。
        //以“，”拆分入参“视觉模板共享文件夹目录”。
        boolean isNeedGeneratePolisherData = (standardParts.getSource() & 2) != 0;

        //判断视觉模版共享文件夹根目录下是否已存在当前工件模版文件。
        // 如果变量“是否需要生成工件边缘打磨数据”为false，
        // 根据入参获取的视觉模版共享文件夹根目录和入参工件型号，查询当前文件夹下的工件型号文件是否存在，
        // 如果存在，则获取文件夹下图片大小并且根据工件型号获取标准工件图片文件大小，如果文件夹图片文件大小与标准工件的图片大小一样，返回true。不执行一下逻辑。

        //如果视觉使用HTTP访问，不做文件处理
        if(!"1".equals(visionInterfaceType)){
            String[] folders = url.split(",");

            boolean isReturn = true;   //是否返回   如果有需要同步的模板该值为false，继续执行下面代码
            if (!isNeedGeneratePolisherData) {
                for (String folder : folders) {
                    int index = folder.indexOf("=");
                    String targetFolder = folder.substring(index + 1);//视觉目标路径

                    File bmpFile = new File(targetFolder + "/" + part_model + imagePattern);// 获取标准工件图文件
                    if (bmpFile.exists()) {
                        if (bmpFile.length() != file.length()) {
                            isReturn = false;
                        }
                    } else {
                        isReturn = false;
                    }
                }
                if (isReturn) {
                    return 0;   //表示无需同步模板
                }
            }
        }
        //获取标准工件基本模板信息
        Map<String, Object> templatePartInfo = null;
        List<Map<String, Object>> templateSuckersInfo = null;
        List<Map<String, Object>> templateFeatureInfo = null;
        List<Map<String, Object>> templateCodeInfo = null;
        //②当部件类返回错误信息或null时，不向视觉检测系统提供模板文件，只记录错误日志。
        try {
            //（1）获取标准工件基本信息。调用12.3.4.2标准工件信息part_info属性说明的方法，获取标准工件基本信息。
            templatePartInfo = getTemplatePartInfo(part_model, null, visionOriginPosition, 1);
            if (!templatePartInfo.isEmpty()) {
                if (!isNeedGeneratePolisherData) {
                    //获取标准工件磁吸模板信息
                    templateSuckersInfo = getTemplateSuckersInfo(part_model, StringUtils.isNotEmpty(stationNo1) ? stationNo1 : stationL3.getStackStationNo(), null, null, visionOriginPosition, 1);
                    //获取标准工件打码模板信息
                    templateCodeInfo = getTemplateCodeInfo(part_model);
                }
                //获取标准工件特征点模板信息
                templateFeatureInfo = getTemplateFeatureInfo(part_model, null, visionOriginPosition, 1);
            }

            if (templatePartInfo.isEmpty()) {
                logMsg = "获取标准工件相关信息失败";
                log.error(logService.formatMap(logMsg, stationNoL1, "", keyFieldsMap));
                return 2;
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg = "获取标准工件相关信息失败";
            log.error(logService.formatMap(logMsg, stationNoL1, "", keyFieldsMap));
            return 2;
        }

        JSONObject needJsonObject = new JSONObject(new LinkedHashMap<>());
        LinkedHashMap<String, Object> jsonWriteDataMap = new LinkedHashMap<>();

        jsonWriteDataMap.put("is_sort", 1);

        jsonWriteDataMap.put("part_info", templatePartInfo);
        jsonWriteDataMap.put("suckers", templateSuckersInfo);
        jsonWriteDataMap.put("feature_points", templateFeatureInfo);
        jsonWriteDataMap.put("code_info", templateCodeInfo);

        //（6）添加模板组号。给data添加key为“template_group_no”，值为“标准工件实体”的“模板组号”。
        jsonWriteDataMap.put("template_group_no", standardParts.getTemplate_group_no());

        //（5）获取工件边缘打磨数据。如果变量“是否需要生成工件边缘打磨数据”为true：
        //①　如果part_info部件类返回错误信息或null时，将“工件边缘打磨数据”设置为null；
        //②　否则设置为入参“工件边缘打磨打磨头轨迹”。
        if (isNeedGeneratePolisherData) {
            if (templatePartInfo.isEmpty()) {
                jsonWriteDataMap.put("polish_edge_info", null);
            } else {
                List<Map<String, Object>> polishEdgeInfo = getPolishEdgeInfo(part_model, stationNoL1);
                jsonWriteDataMap.put("polish_edge_info", polishEdgeInfo);
            }
        }

        //（5）生成JSON报文。将PNG图片和JSON报文文件放置视觉码盘工位目录(根据第（一）步遍历后的目录)。
        //①获取发送重试周期和重试次数。传入“2104”，调用“调取缓存数据通用方法”获取重试周期和重试次数。
        DataInterfaceParam dataInterfaceParam = dataInterfaceParamService.findByID("2104");

        String[] foldersArr = vision_templates_share_folders.split(",");
        String newUseType = "2";
        if (stationL2.getStationTypeL1() == Global.stationType_1901) {
            jsonWriteDataMap.put("use_type", 6);//模板用途类型，1打码，2码盘, 3校平机识别厚度，4砂光机识别工件厚度，6工件边缘打磨，10打码+码盘
            newUseType = "6";
        } else {
            // String str = foldersArr[0];
            // String templateUseType = str.substring(0, str.indexOf("="));
            String useType = vision_templates_share_folders.substring(0, firstEqualsIndex);
            Integer integerValue = StringUtils.getIntegerValue(useType);
            jsonWriteDataMap.put("use_type", integerValue);
            newUseType = integerValue + "";
        }
        if (!newUseType.equals("2")) {
            jsonWriteDataMap.put("is_immediate_pallet", 0);
        } else {
            jsonWriteDataMap.put("is_immediate_pallet", null == stationL2.getIsImmediatePallet() ? 0 : stationL2.getIsImmediatePallet());

        }

        String web_share_path = dataInterfaceParamService.getParam("local_share_folder");

        needJsonObject.put("status", 0);
        needJsonObject.put("message", "ok");
        needJsonObject.put("data", jsonWriteDataMap);
        needJsonObject.put("web_share_path", web_share_path);
        /**
         * 新增根目录集合
         */
        ArrayList<String> rootList = new ArrayList<>();
        Integer flag = 1;
        for (String folder : foldersArr) {
            int index = 6;
            String targetFolder = folder + "\\";//目标路径
            if (stationL2.getStationTypeL1() != Global.stationType_1901) {
                index = folder.indexOf("=");

                // 从第一个"="后面开始找第二个"="
                int secondIndex = folder.indexOf('=', index + 1);


                String url1 = "";
                if (secondIndex == -1) {
                    // 没有第二个"="，返回第一个"="后面的所有内容
                    url1 = folder.substring(index + 1);
                } else {
                    // 有第二个"="，返回两个"="之间的内容
                    url1 = folder.substring(index + 1, secondIndex);

                }

                targetFolder = url1 + "\\";//目标路径
            }

            //如果视觉使用HTTP访问，不做文件处理
            if(!"1".equals(visionInterfaceType)){
                String pathname = targetFolder + part_model + imagePattern;
                File bmpFile = new File(pathname);// 获取标准工件图文件
                //下发图片之前把原先的删除
                if (bmpFile.exists()) {
                    bmpFile.delete();
                }
            }

            //向视觉写入标准工件图片
            String visionSenderName = null;
            if (stationL3 != null) {
                String stackStationNo = stationL3.getStackStationNo();
                Station stackStation = stationService.getStationByNo(stackStationNo);
                if (null != stackStation) {
                    visionSenderName = stackStation.getReturnCodingContentBeanName();
                }
            }
            Station needStation = stationL3;
            if (needStation == null) {
                needStation = stationL2;
            }


            //南通项目工作站解析发送模版会将所有工件的模板一条一条都打印出来，这里修改成，记录工发送多少模板成功多少失败多少，并且发送模版方法中如果是这种工作站解析调用的需要将单个工件模板日志改成debug级别
            keyFieldsMap.put("drawingTemplate", 1);

            if (StringUtils.isNotEmpty(visionSenderName)) {
                DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(needStation.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                        .send(needStation, targetFolder, part_model + ".json", needJsonObject, task_no, keyFieldsMap);
                rootList.add(targetFolder);
                if (isSend.getCode() == 0) {
                    continue;
                } else {
                    flag = 2;
                    log.debug(logService.formatMap("向视觉子系统发送【发送工件匹配模板】完成处理", stationNoL1, null, keyFieldsMap));
                    if (!"1".equals(visionInterfaceType)){
                        for (String filePath : rootList) {
                            String[] rootSplit = filePath.split("\\\\");
                            String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                            DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                        }
                    }
                    return flag;
                }
            } else {
                DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender(needStation.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                        .send(needStation, targetFolder, part_model + ".json", needJsonObject, standardPartImagePath, task_no, keyFieldsMap);
                rootList.add(targetFolder);
                if (!(isSendJson.getCode() == 0)) {
                    log.debug(logService.formatMap("向视觉子系统发送【发送工件匹配模板】完成处理", stationNoL1, null, keyFieldsMap));
                    if (!"1".equals(visionInterfaceType)){
                        for (String filePath : rootList) {
                            String[] rootSplit = filePath.split("\\\\");
                            String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                            DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                        }
                    }
                    return 2;
                }
            }

        }
        log.debug(logService.formatMap("向视觉子系统发送【发送工件匹配模板】完成处理", stationNoL1, null, keyFieldsMap));
        if (!"1".equals(visionInterfaceType)){
            for (String filePath : rootList) {
                String[] rootSplit = filePath.split("\\\\");
                String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
            }
        }
        return 1;
    }

    /**
     * 标准工件视觉模板信息part_info
     *
     * @param part_model
     * @param casing_model         套料图型号，只有发送工件模板信号接口传，其他传null
     * @param visionOriginPosition 视觉坐标原点，只有发送工件模板信号接口传，其他传null
     * @param use_part_data        使用工件数据 1：标准工件表，2：套料图工件表（抓取点需要转换为工位坐标点）,只有发送工件模板信号接口传，其他传1(标准工件表)
     * @return
     */
    public Map<String, Object> getTemplatePartInfo(String part_model, String casing_model, Integer visionOriginPosition, int use_part_data) {
        Map<String, Object> part_info = new LinkedHashMap<>();
        int status = 0;
        boolean isNeedGeneratePolisherData = false;

        //1)根据工件型号从“标准工件表”中查询工件的信息。如果数据为空直接返回null。
        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
        if (standardParts == null) {
            return part_info;
        }

        //(2)组织套料图工件模板数据。如果入参“套料图型号”不为空，执行以下逻辑：

        //3)获取“标准工件图缩放系数”。调用“设备面板模块内部开发参考手册”中“返回系统配置参数”方法获取“标准工件图缩放系数”。如果“标准工件图缩放系数”为空，则设置为1。

        String partZoomFactor = standardPartCodingsService.getSystemParams("partZoomFactor");
        if (StringUtils.isEmpty(partZoomFactor)) {
            partZoomFactor = "1";
        }
        Double doubleValue = StringUtils.getDoubleValue(partZoomFactor);
        if (use_part_data == 2) {
            //①　获取套料图工件信息。根据工件型号和套料图型号从“套料图工件表”中获取套料图工件实体列表中的第一条数据。
            Casings casings = casingService.findByField("casing_model", casing_model);
            String casingsId = casings.getId();
            double steel_length = casings.getSteel_length();
            double steel_width = casings.getSteel_width();

            String sql = "select * from casing_parts where casing_id = '" + casingsId + "' and part_model = '" + part_model + "'";
            List<CasingPart> casingParts = casingPartService.findBeanListBySql(CasingPart.class, sql);
            if (null == casingParts || casingParts.size() == 0) return null;
            CasingPart casingPart = casingParts.get(0);
            status = casingPart.getStatus();

            //②　如果工件状态为2（解析配置成功），正常组装报文。如果不是，则返回工件解析不成功的报文对象。
            if (status != 2) {
                return null;
            }

            double core_x_base_part = casingPart.getCore_x();
            double core_y_base_part = casingPart.getCore_y();
            //③　所有套料图坐标都要转换成基于视觉原点坐标。
            double[] leftTopSteel = returnPartService.coordConvert(core_x_base_part, core_y_base_part, steel_length, steel_width,
                    visionOriginPosition, 0, null);
            core_x_base_part = leftTopSteel[0];
            core_y_base_part = leftTopSteel[1];

            if (status == 2 || isNeedGeneratePolisherData) {
                part_info.put("part_model", part_model);
                part_info.put("part_weight", casingPart.getPart_weight());
                part_info.put("part_thickness", casingPart.getPart_thickness());
                part_info.put("last_update_time", casingPart.getEntity_modifydate());
                part_info.put("scaling_factor", doubleValue);
                part_info.put("bmp_path", casingPart.getImage_path());
                part_info.put("width_px", Math.round(standardParts.getPart_length()));
                part_info.put("width_mm", casingPart.getPart_length());
                part_info.put("height_px", Math.round(standardParts.getPart_width()));
                part_info.put("height_mm", casingPart.getPart_width());
                part_info.put("core_x_px", Math.round(standardParts.getCore_x_base_part()) + 10);//像素值需要增加10的边框值
                part_info.put("core_x_mm", core_x_base_part);
                part_info.put("core_y_px", Math.round(standardParts.getCore_y_base_part()) + 10);
                part_info.put("core_y_mm", core_y_base_part);
            }


        } else {


            status = standardParts.getStatus();
            String image_path = standardParts.getImage_path();//标准工件存的工件图路径格式   /parts/GJ1133/GJ1133.png
            if (StringUtils.isNotEmpty(image_path)) {
                image_path = image_path.substring(image_path.lastIndexOf("/") + 1);
            }

            //声明变量“是否需要生成工件边缘打磨数据”。默认值为false。
            //如果标准工件实体的“调用接口图纸来源”属性值和“2：工件边缘打磨”做与运算不为0时，变量“是否需要生成工件边缘打磨数据”为true。
            isNeedGeneratePolisherData = (standardParts.getSource() & 2) != 0;
            if (status == 2 || isNeedGeneratePolisherData) {
                part_info.put("part_model", part_model);
                part_info.put("part_weight", standardParts.getPart_weight());
                part_info.put("part_thickness", standardParts.getPart_thickness());
                part_info.put("last_update_time", standardParts.getEntity_modifydate());
                part_info.put("scaling_factor", doubleValue);
                part_info.put("bmp_path", image_path);
                part_info.put("width_px", Math.round(standardParts.getPart_length()) + 10);
                part_info.put("width_mm", standardParts.getPart_length());
                part_info.put("height_px", Math.round(standardParts.getPart_width()) + 10);
                part_info.put("height_mm", standardParts.getPart_width());
                part_info.put("core_x_px", Math.round(standardParts.getCore_x_base_part()) + 10);//像素值需要增加10的边框值
                part_info.put("core_x_mm", standardParts.getCore_x_base_part());
                part_info.put("core_y_px", Math.round(standardParts.getCore_y_base_part()) + 10);
                part_info.put("core_y_mm", standardParts.getCore_y_base_part());
            }
        }


        //2)如果标准工件状态不为解析成功，则返回工件解析不成功的报文对象。


        //3)根据工件信息报文格式，组织报文并返回报文对象，将标准工件的工件图路径组装到报文。
        //part_model	String	是	标准工件型号
        //part_weight	Int	是	工件重量（单位kg）放大10倍后的整数
        //part_thickness	Double	是	工件厚度，单位毫米
        //last_update_time	DateTime	是	上次数据修改时间
        //scaling_factor	Double	是	工件图的缩放系数，固定为1
        //bmp_path	String	是	标准工件图文件名
        //width_px	Double	是	工件长度像素值
        //width_mm	Double	是	工件长度毫米值
        //height_px	Double	是	工件宽度像素值
        //height_mm	Double	是	工件宽度毫米值
        //core_x_px	Double	是	基于工件左上角的工件重心X坐标像素值
        //core_x_mm	Double	是	基于工件左上角的工件重心X坐标毫米值
        //core_y_px	Double	是	基于工件左上角的工件重心Y坐标像素值
        //core_y_mm	Double	是	基于工件左上角的工件重心Y坐标毫米值


        return part_info;
    }


    /**
     * 标准工件磁吸模板信息
     *
     * @param part_model
     * @param station_no    二级停靠位
     * @param casing_model  套料图型号，只有发送工件模板信号接口传，其他传null
     * @param use_part_data 使用工件数据 1：标准工件表，2：套料图工件表（抓取点需要转换为工位坐标点）,只有发送工件模板信号接口传，其他传1(标准工件表)
     * @return
     */
    public List<Map<String, Object>> getTemplateSuckersInfo(String part_model, String station_no, String casing_model, Double part_pipe_height, int visionOriginPosition, int use_part_data) {
        List<Map<String, Object>> arrayList = new ArrayList<>();


        //(1)声明“抓取工件前端拾器相对于工件底部的高度”变量，初始值为0。如果入参“抓取前工件摞高度”不为空，则“抓取工件前端拾器相对于工件底部的高度”变量为入参“抓取前工件摞高度”。
        Double grabHeight = 0.0;
        if (null != part_pipe_height) {
            grabHeight = part_pipe_height;
        }
        int sucker_status = 0;
        double part_thickness = 0;
        List<Map<String, Object>> suckerList = new ArrayList<>();
        Station station = standardPartsService.getStationByNo(station_no);
        if (null == station) {
            return null;
        }
        String stationNoL1 = station.getStationNoL1();//一级停靠位

        boolean is_casing_part = false;//是否是套料图工件
        int size_type_no_temp = 0;
        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
        if (standardParts == null) {
            return arrayList;
        }
        size_type_no_temp = standardParts.getSize_type_no();
        sucker_status = standardParts.getSucker_status();
        part_thickness = standardParts.getPart_thickness();

        //(2)获取标准工件数据。如果入参“套料图型号”为空，执行以下逻辑：
        //①获取标准工件信息。根据工件型号从“标准工件表”中查询工件的信息。
        //②查询端拾器相关数据。根据工件id（standard_part_id）关联查询“标准工件配置端拾器表”、“标准工件配置端拾器子表”、“端拾器表”以子端拾器序号升序查询。
        suckerList = standardPartSuckerService.getStandardPartSuckerTemplateInfo(standardParts.getId(), stationNoL1);
        if (suckerList.size() == 0) {
            suckerList = standardPartSuckerService.getStandardPartSuckerTemplateInfo(standardParts.getId(), "0");
        }
        if (use_part_data == 2) {

            //②查询端拾器相关数据。根据工件id关联查询“套料图工件配置端拾器表”、“套料图工件配置端拾器子表”、“端拾器表”以子端拾器序号升序查询。
            Casings casings = casingService.findByField("casing_model", casing_model);
            String casingsId = casings.getId();

            String sql = "select * from casing_parts where casing_id = '" + casingsId + "' and part_model = '" + part_model + "'";
            List<CasingPart> casingParts = casingPartService.findBeanListBySql(CasingPart.class, sql);
            if (null == casingParts || casingParts.size() == 0) return arrayList;
            CasingPart casingPart = casingParts.get(0);
            part_thickness = casingPart.getPart_thickness();
            sucker_status = casingPart.getSucker_status();
            size_type_no_temp = casingPart.getSize_type_no();
            List<Map<String, Object>> list = suckerList;

            suckerList = casingPartSuckerService.getCasingPartSuckerTemplateInfo(casingPart.getId(), stationNoL1);

            for (Map<String, Object> map : suckerList) {
                Integer sub_sucker_sort_number = StringUtils.getIntegerValue(map.get("sub_sucker_sort_number"));

                for (Map<String, Object> stringObjectMap : list) {
                    Integer sub_sucker_sort_number1 = StringUtils.getIntegerValue(stringObjectMap.get("sub_sucker_sort_number"));
                    Double grab_x = StringUtils.getDoubleValue(stringObjectMap.get("grab_x"));
                    Double grab_y = StringUtils.getDoubleValue(stringObjectMap.get("grab_y"));
                    if (sub_sucker_sort_number == sub_sucker_sort_number1) {
                        map.put("grab_steel_x_px", grab_x);
                        map.put("grab_steel_y_px", grab_y);
                    }
                }
            }

            is_casing_part = true;

        }

        boolean is_casing_part_result = is_casing_part;

        if (sucker_status == 2) {

           /* String stackStationNo = station.getStackStationNo();
            Station stationByNo = standardPartCodingsService.getStationByNo(stackStationNo);*/

            //③组织报文并返回报文对象。
            //1)如果工件的端拾器配置状态不为配置成功，则返回端拾器配置不成功的错误信息。
            //2)获取报文参数。根据标准工件的端拾器配置信息，组织报文，如果是双桁架联抬工件，那么以数组形式组装数据。
            //sucker_no	String	否	吸盘编号，用于调试 磁吸配置 主表id，子表id
            //slide_no	Int	否	吸盘片编号，用于调试 吸盘片id
            //grab_x_px	Double	是	基于工件左上角的抓取点位置X坐标像素值
            //grab_x_mm	Double	是	基于工件左上角的抓取点位置X坐标毫米值
            //grab_y_px	Double	是	基于工件左上角的抓取点位置Y坐标像素值
            //grab_y_mm	Double	是	基于工件左上角的抓取点位置Y坐标毫米值
            //magnetic_tool_type	Int	否	端拾器类型，用于调试
            //grab_height	Double	是	抓取工件前端拾器相对于工件底部的高度，即工件的厚度mm值
            //grab_rotation_angle	Double	是	抓取工件前端拾器旋转角度。顺时针角度为正数，逆时针角度为负数，与工件平行为0°
            //slice_rotation_angle1	Double	否	抓取工件前吸片1旋转角度
            //slice_rotation_angle2	Double	否	抓取工件前吸片2旋转角度
            //put_rotation_angle	Double	否	放置工件时的旋转角度
            //screw_config	Int	是	丝杠长度情况
            //cylinder_config	Array	是	吸柱通电情况，长度为8的有符号整型数组
            //magnetic_force_grade	Int	否	吸力挡位。共5档1~5，1最小，5最大。
            LinkedHashMap<String, List<Map<String, Object>>> suckerMap = new LinkedHashMap<>();
            suckerList.forEach(map -> {
                String sucker_id = StringUtils.getStringValue(map.get("id"));
                if (suckerMap.containsKey(sucker_id)) {
                    suckerMap.get(sucker_id).add(map);
                } else {
                    List<Map<String, Object>> suckerListTemp = new ArrayList<>();
                    suckerListTemp.add(map);
                    suckerMap.put(sucker_id, suckerListTemp);
                }
            });

            double newGrabHeight = grabHeight == 0 ? part_thickness : grabHeight;

            int finalSize_type_no_temp = size_type_no_temp;
            suckerMap.forEach((sucker_id, suckerListTemp) -> {
                Map<String, Object> sucker_info = new LinkedHashMap<>();
                Map<String, Object> map = suckerListTemp.get(0);
                String sub_sucker_id = StringUtils.getStringValue(map.get("sub_sucker_id"));
                String slice_id = StringUtils.getStringValue(map.get("slice_id"));
                String sucker_no = "";
                if (StringUtils.isEmpty(sub_sucker_id)) {
                    sucker_no = sucker_id;
                } else {
                    sucker_no = sucker_id + "," + sub_sucker_id;
                }

                Double grab_x = StringUtils.getDoubleValue(map.get("grab_x"));
                Double grab_y = StringUtils.getDoubleValue(map.get("grab_y"));
                sucker_info.put("grabX", grab_x);
                sucker_info.put("grabY", grab_y);
                if (is_casing_part_result) {
                    Casings casings = casingService.findByField("casing_model", casing_model);
                    String casingsId = casings.getId();
                    double steel_length = casings.getSteel_length();
                    double steel_width = casings.getSteel_width();

                    double[] leftTopSteel = returnPartService.coordConvert(grab_x, grab_y, steel_length, steel_width,
                            visionOriginPosition, 0, null);
                    grab_x = leftTopSteel[0];
                    grab_y = leftTopSteel[1];
                }


                sucker_info.put("sucker_no", sucker_no);
                sucker_info.put("slide_no", slice_id);

                sucker_info.put("grab_x_px", Math.round(grab_x) + 10);//像素值需要增加10的边框值
                sucker_info.put("grab_y_px", Math.round(grab_y) + 10);
                if (is_casing_part_result) {
                    Double grab_steel_x_px = StringUtils.getDoubleValue(map.get("grab_steel_x_px"));
                    Double grab_steel_y_px = StringUtils.getDoubleValue(map.get("grab_steel_y_px"));

                    sucker_info.put("grab_x_px", Math.round(grab_steel_x_px) + 10);//像素值需要增加10的边框值
                    sucker_info.put("grab_y_px", Math.round(grab_steel_y_px) + 10);
                }

                sucker_info.put("grab_x_mm", grab_x);
                sucker_info.put("grab_y_mm", grab_y);
                sucker_info.put("magnetic_tool_type", map.get("sucker_type"));
                //④如果“抓取工件前端拾器相对于工件底部的高度”变量为0，则将工件厚度赋值给该变量。
                sucker_info.put("grab_height", newGrabHeight);
                sucker_info.put("grab_rotation_angle", map.get("grab_rotation_angle"));
                suckerListTemp.forEach(item -> {
                    String slice_sort_number = StringUtils.getStringValue(item.get("slice_sort_number"));
                    sucker_info.put("slice_rotation_angle" + slice_sort_number, item.get("sub_grab_rotation_angle"));
                });
                sucker_info.put("put_rotation_angle", map.get("grab_rotation_angle"));
                sucker_info.put("screw_config", StringUtils.getDoubleValue(map.get("screw_distance")) * 10);
                //其中吸柱通电数据每条数据使用4个32整数表示最多128个吸柱通电情况，将4个字段拼接
                // ，顺序为每个吸盘需要
                // [吸柱通电数据3,吸柱通电数据2,吸柱通电数据1,吸柱通电数据0，0，0，0，0]四个32位无符号整数。
                // 给视觉发送时需要补位，后四位为0，例如[0,0,0,16513856,0,0,0,0]。
                // if(-9!= finalSize_type_no_temp){
                String el3 = null == map.get("electrified3") ? "0" : StringUtils.getStringValue(map.get("electrified3"));
                String el2 = null == map.get("electrified2") ? "0" : StringUtils.getStringValue(map.get("electrified2"));
                String el1 = null == map.get("electrified1") ? "0" : StringUtils.getStringValue(map.get("electrified1"));
                String el0 = null == map.get("electrified0") ? "0" : StringUtils.getStringValue(map.get("electrified0"));

                long electrified3 = Long.parseLong(el3);
                long electrified2 = Long.parseLong(el2);
                long electrified1 = Long.parseLong(el1);
                long electrified0 = Long.parseLong(el0);
                ArrayList<Long> objects = new ArrayList<>();
                if (suckerListTemp.size() > 1) {
                    Map<String, Object> map1 = suckerListTemp.get(1);

                    String map1El3 = null == map1.get("electrified3") ? "0" : StringUtils.getStringValue(map1.get("electrified3"));
                    String map1El2 = null == map1.get("electrified2") ? "0" : StringUtils.getStringValue(map1.get("electrified2"));
                    String map1El1 = null == map1.get("electrified1") ? "0" : StringUtils.getStringValue(map1.get("electrified1"));
                    String map1El0 = null == map1.get("electrified0") ? "0" : StringUtils.getStringValue(map1.get("electrified0"));

                    long electrified3_1 = Long.parseLong(map1El3);
                    long electrified2_1 = Long.parseLong(map1El2);
                    long electrified1_1 = Long.parseLong(map1El1);
                    long electrified0_1 = Long.parseLong(map1El0);
                    objects.add(electrified3);
                    objects.add(electrified2);
                    objects.add(electrified1);
                    objects.add(electrified0);
                    objects.add(electrified3_1);
                    objects.add(electrified2_1);
                    objects.add(electrified1_1);
                    objects.add(electrified0_1);
                } else {
                    objects.add(electrified3);
                    objects.add(electrified2);
                    objects.add(electrified1);
                    objects.add(electrified0);
                    objects.add(0l);
                    objects.add(0l);
                    objects.add(0l);
                    objects.add(0l);
                }
                //①　如果接口报文“吸柱通电情况”对应的8个整数只要有一个不为0则将“吸柱通电情况”添加到报文中。
                Long[] array = objects.toArray(new Long[0]);
                //判断是否 array 全为0
                boolean isAllZero = Arrays.stream(array).allMatch(x -> x == 0);
                if (!isAllZero) {
                    sucker_info.put("cylinder_config", array);
                }
                // }
                //②　将“吸柱通电情况HEX格式表示值”添加到报文中。
                sucker_info.put("cylinder_hex_values", map.get("cylinder_hex_values"));
                sucker_info.put("magnetic_force_grade", map.get("magnetic_grade"));
                arrayList.add(sucker_info);
            });

        }
        return arrayList;

    }

    /**
     * 标准工件特征点模板信息
     *
     * @param part_model
     * @param casing_model  套料图型号，只有发送工件模板信号接口传，其他传null
     * @param use_part_data 使用工件数据 1：标准工件表，2：套料图工件表（抓取点需要转换为工位坐标点）,只有发送工件模板信号接口传，其他传1(标准工件表)
     * @return
     */
    public List<Map<String, Object>> getTemplateFeatureInfo(String part_model, String casing_model, Integer visionOriginPosition, int use_part_data) {
        List<Map<String, Object>> arrayList = new ArrayList<>();
        int feature_status = 0;

        //(1)获取标准工件信息。如果入参“套料图型号”为空，执行以下逻辑：
        if (use_part_data == 1) {
            StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
            if (standardParts == null) {
                return arrayList;
            }
            feature_status = standardParts.getFeature_status();
            String standardPartsId = standardParts.getId();
            //feature_x_px	Double	是	基于工件外接矩形左上角的局部识别特征点位置X坐标像素值
            //feature_x_mm	Double	是	基于工件外接矩形左上角的局部识别特征点位置X坐标毫米值
            //feature_y_px	Double	是	基于工件外接矩形左上角的局部识别特征点位置Y坐标像素值
            //feature_y_mm	Double	是	基于工件外接矩形左上角的局部识别特征点位置Y坐标毫米值
            List<StandardPartFeatures> partFeaturesList = standardPartFeaturesService.getFeatures(standardPartsId);
            if (2 == feature_status) {
                //①获取工件特征点信息。根据工件型号从“标准工件表”、“标准工件特征点表”双表联查，获取钢板工件的特征点配置信息
                //②如果特征点配置状态为无需配置，返回空数组。
                //③如果特征点配置状态为已配置，则将特征点按照从左到右的顺序排序。
                //实际丝杠拉伸长度=（丝杠拉伸长度+“工位表”中丝杠误差值）*“参数表”中丝杠长度系数

                partFeaturesList.forEach(item -> {
                    Map<String, Object> feature_info = new LinkedHashMap<>();
                    feature_info.put("feature_x_px", Math.round(item.getLeft_top_x_part()) + 10);//+像素值留边宽度
                    feature_info.put("feature_x_mm", item.getLeft_top_x_part());
                    feature_info.put("feature_y_px", Math.round(item.getLeft_top_y_part()) + 10);
                    feature_info.put("feature_y_mm", item.getLeft_top_y_part());
                    arrayList.add(feature_info);
                });
            }
        } else {
            //(2)获取套料图工件信息。如果入参“套料图型号”不为空，执行以下逻辑：
            //获取工件特征点信息。根据工件型号和套料图型号从“套料图工件表”、“套料图工件特征点表”双表联查，获取钢板工件的特征点配置信息。
            // 所有套料图坐标都要转换成基于视觉原点坐标。

            //②查询端拾器相关数据。根据工件id关联查询“套料图工件配置端拾器表”、“套料图工件配置端拾器子表”、“端拾器表”以子端拾器序号升序查询。
            Casings casings = casingService.findByField("casing_model", casing_model);
            String casingsId = casings.getId();
            double steel_length = casings.getSteel_length();
            double steel_width = casings.getSteel_width();

            String sql = "select * from casing_parts where casing_id = '" + casingsId + "' and part_model = '" + part_model + "'";
            List<CasingPart> casingParts = casingPartService.findBeanListBySql(CasingPart.class, sql);
            if (null == casingParts || casingParts.size() == 0) return null;
            CasingPart casingPart = casingParts.get(0);
            String casingPartId = casingPart.getId();
            feature_status = casingPart.getFeature_status();
            List<CasingPartFeatures> partFeaturesList = casingPartFeaturesService.getFeatures(casingPartId);
            if (2 == feature_status) {

                partFeaturesList.forEach(item -> {
                    double left_top_x_steel = item.getLeft_top_x_steel();
                    double left_top_y_steel = item.getLeft_top_y_steel();
                    double[] leftTopSteel = returnPartService.coordConvert(left_top_x_steel, left_top_y_steel, steel_length, steel_width,
                            visionOriginPosition, 0, null);
                    left_top_x_steel = leftTopSteel[0];
                    left_top_y_steel = leftTopSteel[1];

                    Map<String, Object> feature_info = new LinkedHashMap<>();
                    feature_info.put("feature_x_px", Math.round(left_top_x_steel) + 10);//+像素值留边宽度
                    feature_info.put("feature_x_mm", left_top_x_steel);
                    feature_info.put("feature_y_px", Math.round(left_top_y_steel) + 10);
                    feature_info.put("feature_y_mm", left_top_y_steel);
                    arrayList.add(feature_info);
                });
            }
        }


        return arrayList;
    }

    /**
     * 标准工件打码点模板信息
     *
     * @param part_model
     * @return
     */
    public List<Map<String, Object>> getTemplateCodeInfo(String part_model) {
        List<Map<String, Object>> arrayList = new ArrayList<>();

        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
        if (standardParts == null) {
            return arrayList;
        }
        String standardPartsId = standardParts.getId();
        int coding_status = standardParts.getCoding_status();
        if (coding_status == 2) {
            //code_x_px	Double	是	基于工件左上角的打码位置中心点X坐标像素值
            //code_x_mm	Double	是	基于工件左上角的打码位置中心点X坐标毫米值
            //code_y_px	Double	是	基于工件左上角的打码位置中心点Y坐标像素值
            //code_y_mm	Double	是	基于工件左上角的打码位置中心点Y坐标毫米值
            //code_length	Double	否	打码长度，单位mm
            //code_width	Double	否	打码宽度，单位mm
            //code_rotation_angle	Double	否	打码角度，顺时针角度为正数，逆时针角度为负数，与标准工件平行为0°。
            List<StandardPartCodings> standardPartCodingsList = standardPartCodingsService.getStandardPartCodingTemplateInfo(standardPartsId);
            standardPartCodingsList.forEach(item -> {
                Map<String, Object> code_info = new LinkedHashMap<>();
                code_info.put("cycle", SysConfig.getInt("cycle"));//使用打码内容周期（毫秒值）
                code_info.put("code_x_px", Math.round(item.getCode_x_part()) + 10);
                code_info.put("code_x_mm", item.getCode_x_part());
                code_info.put("code_y_px", Math.round(item.getCode_y_part()) + 10);
                code_info.put("code_y_mm", item.getCode_y_part());
                code_info.put("code_length", item.getLength());
                code_info.put("code_width", item.getWidth());
                code_info.put("code_rotation_angle", item.getRotation_angle());
                arrayList.add(code_info);
            });
        }
        return arrayList;
    }

    /**
     * 8.4.5.1.自动发送工件匹配模板的入口
     *
     * @param task_no                        任务编号
     * @param station_no                     工位编号（二级工位）
     * @param casing_model                   工套料图型号
     * @param partList                       工件列表
     * @param vision_templates_share_folders 视觉模板共享文件夹根目录
     * @return
     */
    public boolean autoSendPartTemplate(String task_no, String station_no, String casing_model,
                                        List<Map<String, Object>> partList,
                                        String vision_templates_share_folders) {

        Station secondLayerStation = stationService.getStationByNo(station_no);
        //监控中心关键字map
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("TASK_NO", task_no);
        keyFieldsMap.put("CASING_MODEL", casing_model);

        keyFieldsMap.put("STATION_NO2", station_no);
        if (secondLayerStation != null) {
            keyFieldsMap.put("STATION_NO2", station_no + "," + secondLayerStation.getStationShortNameL2());
        }
        keyFieldsMap.put("REQUEST_ID", UUIDGenerator.getUUID());
        keyFieldsMap.put("MODULE", "发送工件模板");


        //声明变量returnValue表示返回值。returnValue值默认为true。
        //无需发送模版该值为true，需要发送模版但没有全部发送成功该值为false，需要发送模版全部发送成功该值为true。
        AtomicBoolean isSuccess = new AtomicBoolean(true);
        //(三)判断是否需要发送模版。如果入参视觉模板共享文件夹根目录不为空,需要发送模版，执行以下逻辑。
        if (!StringUtils.isEmpty(vision_templates_share_folders)) {
            //(一)获取三级工位信息和是否虚拟钢板。
            // 根据二级工位id，调用“调取缓存数据通用方法”接口中的getIIcpCloudStation方法，从缓存中获取三级工位信息和是否虚拟钢板。
            Station station = standardPartsService.getStationByNo(station_no);
            keyFieldsMap.put("STATION_NO2", station.getStationNo() + ", " + station.getStationShortName());
            ////(四)获取模版用途类型和视觉模版共享文件夹根目录。
            // 根据逗号拆分视觉模板共享文件夹根目录，遍历拆分后的目录。根据等号截取拆分后的目录，等号之前为模版用途类型，等号之后为目录路径。
            //2=\\127.0.0.1\shareFiles\zlzkgqg\vision\A31A01,2=\\127.0.0.1\shareFiles\zlzkgqg\vision\A31A02
            ArrayList<String> targetFolderList = new ArrayList<>();
            String[] foldersArr = vision_templates_share_folders.split(",");
            for (String folder : foldersArr) {
                // 找到第一个"="的位置
                // int firstEqualsIndex = folder.indexOf("=");
                //
                // // 从第一个"="后面开始找第二个"="
                // int secondEqualsIndex = folder.indexOf('=', firstEqualsIndex + 1);
                //
                // String targetFolder = "";
                //
                // if (secondEqualsIndex == -1) {
                //     // 没有第二个"="，返回第一个"="后面的所有内容
                //     targetFolder = folder.substring(firstEqualsIndex + 1);
                // }else {
                //     // 有第二个"="，返回两个"="之间的内容
                //     targetFolder = folder.substring(firstEqualsIndex + 1, secondEqualsIndex);
                //
                // }
//                String templateUseType = folder.substring(0,index);//模板用途

                targetFolderList.add(folder);

            }
            //(五)判断是否删除“工位工件模板实时表”。
            String stationNoL1 = station.getStationNoL1();
            //获取保留几张钢板数据的参数值。从缓存中获取“工件模版缓存数量”参数值。
            int steel_caching_number = StringUtils.getIntegerValue(stationService.getParam("templ_caching_number"));
            clearOverflowTemplateInfo(task_no, stationNoL1, steel_caching_number, targetFolderList,station_no);
            //(六)获取去重后的工件列表。遍历工件列表，根据工件型号去重，得到一个新工件列表。
//            partList = partList.stream().collect(
//                    Collectors.collectingAndThen(
//                            Collectors.toCollection(
//                                    () -> new TreeSet<>(Comparator.comparing(m -> m.get("part_model").toString()))
//                            ), ArrayList::new
//                    )
//            );

            List<Map<String, Object>> sortedPartList = partList.stream()
                    .sorted(Comparator.comparing(m -> {
                        Object partModel = m.get("part_model");
                        if (partModel == null) {
                            System.out.println(1111);
                            return ""; // 或者其他默认值
                        }
                        return partModel.toString();
                    }))
                    .collect(Collectors.toList());

            //(七)遍历第（六）步工件列表，执行以下逻辑：
            //判断视觉模版共享文件夹根目录下是否已存在当前工件模版文件。
            // 根据第（四）步获取的视觉模版共享文件夹根目录和第（六）步的工件型号，查询当前文件夹下的工件型号文件是否存在
            // 。如果存在则无需再次发送，如果不存在。
            //然后执行下列逻辑
            //①调用组织报文发送模版接口。
            //②插入工件模板实时记录。
            // 向“工位工件模板实时表”中插入该工件型号的记录。发送状态为第①步发送结果，成功为1失败为0。
            List<StationPartTemplateRealtimes> stationPartTemplateRealtimesList = stationPartTemplateRealtimesService.findAll();
            int successNum = 0;     //发送成功模板数量
            int failNum = 0;        //发送失败模板数量
            int noNeedNum = 0;      //无需发送模板数量
            int needSendNum = 0;      //需发送模板数量
            StationPartTemplateRealtimes stationPartTemplateRealtimes;

            for (String folder : foldersArr) {
                String visionTargetUrl = folder.split("=")[1];
                //如果是http形式删除原有工件模板
                String visionInterfaceType = stationService.getParam("vision_interface_type");
                if("1".equals(visionInterfaceType)){
                    JSONObject deleteTemplateJson = new JSONObject();
                    JSONArray deleteParts = new JSONArray();
                    for (Map<String, Object> stringObjectMap : sortedPartList) {
                        String part_model = StringUtils.getStringValue(stringObjectMap.get("part_model"));
                        deleteParts.add(part_model);
                    }
                    deleteTemplateJson.put("part_models", deleteParts);
                    if(!deleteParts.isEmpty() && deleteParts.size()>0){
                        DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender(station.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                                .sendVisionReportPost("2113",visionTargetUrl,deleteTemplateJson,station,task_no,keyFieldsMap);
                    }
                }
            }

            for (Map<String, Object> map : sortedPartList) {
                for (String folder : foldersArr) {
                    String part_model = StringUtils.getStringValue(map.get("part_model"));
                    int templateStatus = returnPartTemplate(task_no, station_no, part_model, casing_model, folder, false);
                    if (0 == templateStatus) {
                        noNeedNum++;
                    } else if (1 == templateStatus) {
                        successNum++;
                    } else if (2 == templateStatus) {
                        failNum++;
                    }
                    needSendNum++;
                    isSuccess.set(2 != templateStatus);
                    boolean isNeedInsertTemplateDate = true;
                    for (StationPartTemplateRealtimes templateRealtimes : stationPartTemplateRealtimesList) {
                        String template_task_no = templateRealtimes.getTask_no();
                        String partModel = templateRealtimes.getPart_model();
                        if (part_model.equals(partModel) && task_no.equals(template_task_no)) {
                            isNeedInsertTemplateDate = false;
                            break;
                        }

                    }
                    if (isNeedInsertTemplateDate) {
                        stationPartTemplateRealtimes = new StationPartTemplateRealtimes();
                        stationPartTemplateRealtimes.setId(UUIDGenerator.getUUID());
                        stationPartTemplateRealtimes.setTask_no(task_no);
                        stationPartTemplateRealtimes.setPart_model(part_model);
                        stationPartTemplateRealtimes.setSend_status(isSuccess.get() ? 1 : 0);
                        stationPartTemplateRealtimes.setCasing_model(casing_model);
                        stationPartTemplateRealtimes.setSend_url(folder);
                        stationPartTemplateRealtimes.setStation_id(stationNoL1);
                        stationPartTemplateRealtimes.setStation_no2(station_no);
                        stationPartTemplateRealtimesService.save(stationPartTemplateRealtimes);

                    }


                }

            }
            String detail = "";
            if (failNum > 0) {
                String[] details = new String[2];
                details[0] = "共需发送[" + needSendNum + "]个模板文件，已存在无需发送[" + noNeedNum + "]个，" +
                        "发送成功[" + successNum + "]个，发送失败[" + failNum + "]个";
                details[1] = "排除问题方案：先“暂停任务”排查网络通讯问题，确认通讯成功后再通过“继续任务”重新";
                keyFieldsMap.put("DETAIL", details);
                log.error(logService.formatMap("存在工件模板未发送成功，尝试重发中...", secondLayerStation.getStationNoL1(), "", keyFieldsMap));
                isSuccess.set(false);
            } else {
                detail = "共需发送[" + needSendNum + "]个模板文件，已存在无需发送[" + noNeedNum + "]个，" +
                        "发送成功[" + successNum + "]个";
                keyFieldsMap.put("DETAIL", detail);
                log.info(logService.formatMap("向视觉子系统发送【工件匹配模板】发送成功", secondLayerStation.getStationNoL1(), "", keyFieldsMap));
            }

        } else {
            //否则直接返回returnValue，结束方法。
            keyFieldsMap.put("DETAIL", "该工位的“视觉模板共享文件夹根目录”参数配置为null，无需发送模板");
            log.debug(logService.formatMap("无需发送工件模板", secondLayerStation.getStationNoL1(), "", keyFieldsMap));
            return isSuccess.get();
        }
        return isSuccess.get();
    }

    /**
     * 8.4.5.2.手动发送工件匹配模板的入口
     *
     * @return
     */
    public boolean handSendPartTemplate() {

        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("MODULE", "发送工件模板");

        Date date = new Date();

        AtomicBoolean isSuccess = new AtomicBoolean(true);
        String visionInterfaceType = stationService.getParam("vision_interface_type");

        //(一)获取所有模版数据列表。从“工位工件模板实时表”中获取所有工件模版列表数据。
        //(二)获取模版工位。工件模版列表数据根据工位号去重，获取第（一）步中所有的工位号。遍历工位号，执行以下逻辑：
        //①　获取工位视觉模板共享文件夹根目录。根据工位号，调用“调取缓存数据通用方法”接口中的getIIcpCloudStation方法，从缓存中获取视觉模板共享文件夹根目录。
        List<StationPartTemplateRealtimes> stationPartTemplateAll = stationPartTemplateRealtimesService.findAll();
        if (stationPartTemplateAll == null || stationPartTemplateAll.isEmpty()) {
            throw new BusinessException("msg", "当前没有可同步的模板");
        }

        LinkedHashMap<String, List<StationPartTemplateRealtimes>> stationTemplateMap = new LinkedHashMap<>();
        stationPartTemplateAll.forEach(item -> {
            String station_id = item.getStation_id();//一级分拣工位
            if (stationTemplateMap.containsKey(station_id)) {
                stationTemplateMap.get(station_id).add(item);
            } else {
                List<StationPartTemplateRealtimes> listTemp = new ArrayList<>();
                listTemp.add(item);
                stationTemplateMap.put(station_id, listTemp);
            }
        });



        //②　获取模版用途类型和视觉模版共享文件夹根目录。根据逗号拆分视觉模板共享文件夹根目录，遍历拆分后的目录。
        // 根据等号截取拆分后的目录，等号之前为模版用途类型，等号之后为目录路径。
        //③　删除共享目录的模板文件。遍历第（四）步的视觉模版共享文件夹根目录，删除所有目录下的模版文件。
        //④　发送模版文件。遍历第（四）步的每个视觉模版共享文件夹根目录，
        // 查询“工位工件模板实时表”中当前工位号的工件列表，根据工件型号去重，向每一个视觉模版共享文件夹根目录中发送工件列表中的模版，调用组织报文发送模版接口。
        List<String> listTemp = new ArrayList<>();
        stationTemplateMap.forEach((stationL1, templateList) -> {
            AtomicInteger successNum = new AtomicInteger(0);     //发送成功模板数量
            AtomicInteger failNum = new AtomicInteger(0);        //发送失败模板数量
            AtomicInteger noNeedNum = new AtomicInteger(0);      //无需发送模板数量
            AtomicInteger needSendNum = new AtomicInteger(0);      //需发送模板数量
            String detail = "";
            Station station = standardPartsService.getStationByNo(stationL1);
            String visionTemplatesShareFolders = station.getVisionTemplatesShareFolders();
            String[] foldersArr = visionTemplatesShareFolders.split(",");

            //③　删除共享目录的模板文件。遍历第（四）步的视觉模版共享文件夹根目录，删除所有目录下的模版文件。
            for (String folder : foldersArr) {
                int index = folder.indexOf("=");
//                String templateUseType = folder.substring(0,index);//模板用途
                String targetFolder = folder.substring(index + 1);//目标路径
                int firstEqual = targetFolder.indexOf('=');
//                int secondEqual = targetFolder.indexOf('=', firstEqual + 1);
                if (firstEqual != -1) {
                    targetFolder = targetFolder.substring(0, firstEqual);
                }

                //如果是http形式删除原有工件模板

                if("1".equals(visionInterfaceType)){
                    JSONObject deleteTemplateJson = new JSONObject();
                    Set<String> deleteParts = new HashSet<>();
                    Station stationL2 = null;
                    for (List<StationPartTemplateRealtimes> stationPartTemplateRealtimesList : stationTemplateMap.values()) {
                        for(StationPartTemplateRealtimes sptr:stationPartTemplateRealtimesList){
                            String task_no = sptr.getTask_no();
                            //根据任务号找这条任务的二级工位信息，获取二级工位号
                            Tasks tasks = receiveTaskService.findByField("task_no", task_no);
                            if (tasks != null) {
                                String stationNO2 = sptr.getStation_no2();
                                Station stationL2Temp = standardPartsService.getStationByNo(stationNO2);;
                                if (stationL2Temp != null) {
                                    stationL2 = stationL2Temp;
                                    String part_model = sptr.getPart_model();
                                    deleteParts.add(part_model);
                                }

                            }
                        }
                    }
                    deleteTemplateJson.put("part_models", deleteParts);
                    String visionTargetUrl = folder.split("=")[1];
                    if(!deleteParts.isEmpty() && deleteParts.size()>0){
                        DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender(stationL2.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                                .sendVisionReportPost("2113",visionTargetUrl,deleteTemplateJson,stationL2,"",keyFieldsMap);
                    }
                }

                try {
                    //如果两个一级工位配置的路径一样，如果第一次发送模板后，第二次发送模板会删除第一次的模板，如果第二次发送的路径和第一次发送的路径一样，则不允许删除
                    if (!listTemp.contains(targetFolder)) {
                        //如果视觉使用HTTP访问，不做文件处理
                        if(!"1".equals(visionInterfaceType)){
                            File directory = new File(targetFolder);
                            if (directory.exists()) {
                                JSONObject object= new JSONObject();
                                object.put("targetFolder",targetFolder);
                                log.debug(logService.formatMap("删除模板目录路径===", stationL1, targetFolder.toString(), keyFieldsMap));
                                Path path = Paths.get(targetFolder);
                                deleteFileDir(path);
                            } else {
                                log.debug(logService.formatMap("目标路径不存在", stationL1, null, keyFieldsMap));
                            }
                        }
                        listTemp.add(targetFolder);
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                    isSuccess.set(false);
                }
            }

            templateList.forEach(item -> {
                String task_no = item.getTask_no();
                //根据任务号找这条任务的二级工位信息，获取二级工位号
                Tasks tasks = receiveTaskService.findByField("task_no", task_no);
                if (tasks != null) {
                    Station stationL2 = null;
//                    Station stationL2 = stationService.getStationByNo(tasks.getStation_no());
//                    List<Station> stations = stationService.cloudStations(null, stationL1, null);
//                    if (stations!= null &&!stations.isEmpty()) {
//                         stationL2 = stations.get(0);
//                    };
                    String stationNO2 = item.getStation_no2();
                    stationL2 = standardPartsService.getStationByNo(stationNO2);
                    //通过一级工位找到二级工位
                    if (stationL2 != null) {
                        String part_model = item.getPart_model();
                        String casing_model = item.getCasing_model();
                        keyFieldsMap.put("STATION_NO2", stationL2.getStationNo() + "," + stationL2.getStationShortName());
                        keyFieldsMap.put("TASK_NO", task_no);
                        keyFieldsMap.put("CASING_MODEL", casing_model);
//                        int templateStatus = returnPartTemplate(task_no, stationL2.getStationNo(), part_model, casing_model, visionTemplatesShareFolders, true);
                        int templateStatus = returnPartTemplate(task_no, stationL2.getStationNo(), part_model, casing_model, item.getSend_url(), true);
                        if (0 == templateStatus) {
                            noNeedNum.set(noNeedNum.get() + 1);
                            item.setSend_status(1);
                            stationPartTemplateRealtimesService.save(item);
                        } else if (1 == templateStatus) {
                            successNum.set(successNum.get() + 1);
                            item.setSend_status(1);
                            stationPartTemplateRealtimesService.save(item);
                        } else if (2 == templateStatus) {
                            failNum.set(failNum.get() + 1);
                        }
                        needSendNum.set(needSendNum.get() + 1);
                        isSuccess.set(2 != templateStatus);


                    }
                } else {//如果没有任务，记录错误日志
                    keyFieldsMap.put("TASK_NO", task_no);
                    failNum.set(failNum.get() + 1);
                    log.debug(logService.formatMap("存在工件模板未发送成功，任务不存在", stationL1, "", keyFieldsMap));
                }
            });
            if (failNum.get() > 0) {
                String[] details = new String[2];
                details[0] = "共需发送[" + needSendNum + "]个模板文件，已存在无需发送[" + noNeedNum + "]个，" +
                        "发送成功[" + successNum + "]个，发送失败[" + failNum + "]个";
                details[1] = "排除问题方案：先“暂停任务”排查网络通讯问题，确认通讯成功后再通过“继续任务”重新下发任务";
                keyFieldsMap.put("DETAIL", details);
                log.error(logService.formatMap("存在工件模板未发送成功，尝试重发中...", stationL1, "", keyFieldsMap));
            } else {
                detail = "共需发送[" + needSendNum + "]个模板文件，已存在无需发送[" + noNeedNum + "]个，" +
                        "发送成功[" + successNum + "]个";
                keyFieldsMap.put("DETAIL", detail);
                log.info(logService.formatMap("向视觉子系统发送【工件匹配模板】发送成功", stationL1, "", keyFieldsMap));
            }
            keyFieldsMap.put("SPENT", new Date().getTime() - date.getTime());
            log.info(logService.formatMap("人工点击【一键同步模板】按钮", stationL1, keyFieldsMap));
        });

        return isSuccess.get();
    }


    /**
     * 清除操作时 如果是任务重置进来的 肯之前下过任务模板 这里 排除一下当前匹配模板的任务号
     *
     * @param task_no
     * @param station_no2
     */
    private void clearOverflowTemplateInfo(String task_no, String stationNoL1, int steel_caching_number, ArrayList<String> targetFolderList, String station_no2) {

        Station stationByNo = stationService.getStationByNo(station_no2);
        ArrayList<String> list = new ArrayList<>();

        for (String folder : targetFolderList) {
            // 找到第一个"="的位置
            int firstEqualsIndex = folder.indexOf("=");

            // 从第一个"="后面开始找第二个"="
            int secondEqualsIndex = folder.indexOf('=', firstEqualsIndex + 1);

            String targetFolder = "";

            if (secondEqualsIndex == -1) {
                // 没有第二个"="，返回第一个"="后面的所有内容
                targetFolder = folder.substring(firstEqualsIndex + 1);
            } else {
                // 有第二个"="，返回两个"="之间的内容
                targetFolder = folder.substring(firstEqualsIndex + 1, secondEqualsIndex);

            }


            list.add(targetFolder);
        }


        //判断是否已经存在了 参数表限制的钢板模板数量 如果已经存在的话 删除最早的一批钢板模板的全部信息


        Integer templateInfoQuantity = stationPartTemplateRealtimesService.getTemplateInfoQuantity(task_no, stationNoL1);
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //查询“工位工件模板实时表”，按照一级工位编号取出按照创建时间正序排序,按照任务编号去重，如果数量大于等于“工件模版缓存数量”，
        // 删除掉最早的任务的所有数据。
        if (templateInfoQuantity >= steel_caching_number) {
            int difference = templateInfoQuantity - steel_caching_number + 1;
            //删除最早的一批模板数据
            List<String> oldTaskNos = stationPartTemplateRealtimesService.getOldestTemplateMissionNo(difference, stationNoL1);
            List<StationPartTemplateRealtimes> templateInfoByMissionAll = stationPartTemplateRealtimesService.getTemplateInfoByMission(oldTaskNos, stationNoL1);
            List<Map<String, Object>> otherTemplateInfoByMission = stationPartTemplateRealtimesService.getOtherTemplateInfoByMission(oldTaskNos, stationNoL1);
            //非该任务号的其他相同工件型号的数据移除 因为其他任务号的模板还需要模板信息需要保留
            for (int i = 0; i < templateInfoByMissionAll.size(); i++) {
                StationPartTemplateRealtimes stationPartTemplateRealtimes = templateInfoByMissionAll.get(i);
                String part_model = stationPartTemplateRealtimes.getPart_model();
                boolean mark = false;
                for (Map<String, Object> map : otherTemplateInfoByMission) {
                    String partModel = StringUtils.getStringValue(map.get("part_model"));
                    if (part_model.equals(partModel)) {
                        mark = true;
                        break;
                    }
                }
                if (mark) {
                    templateInfoByMissionAll.remove(i);
                    i--;
                }
            }

            StandardParts standardParts;
            String image_path;
            AtomicReference<String> imagePattern = new AtomicReference<>();

            if("1".equals(visionInterfaceType)){
                List<String> parts = new ArrayList<>();
                for (StationPartTemplateRealtimes stationPartTemplateRealtimes : templateInfoByMissionAll) {
                    String part_model = stationPartTemplateRealtimes.getPart_model();
                    parts.add(part_model);
                }
                JSONObject deleteTemplateJson = new JSONObject();
                deleteTemplateJson.put("part_models", parts);
                if(!parts.isEmpty()){
                    for (String path : list) {
                        DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender(stationByNo.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                                .sendVisionReportPost("2113",path,deleteTemplateJson,stationByNo,task_no,new LinkedHashMap<>());
                    }

                }
            }else {
                for (StationPartTemplateRealtimes stationPartTemplateRealtimes : templateInfoByMissionAll) {
                    String part_model = stationPartTemplateRealtimes.getPart_model();

                    standardParts = standardPartsService.findByID(part_model);
                    if (standardParts == null) {
                        HashMap<String, Object> keyFieldsMap = new HashMap<>();
                        keyFieldsMap.put("part_model", part_model);
                        keyFieldsMap.put("task_no", task_no);
                        log.error(logService.formatMap("清除模版文件标准工件不存在", stationNoL1, keyFieldsMap));
                        continue;
                    }
                    image_path = standardParts.getImage_path();
                    //获取图片格式 如：.bmp, .png
                    imagePattern.set(image_path.substring(image_path.lastIndexOf(".")));

                    list.forEach(targetFolder -> {
                        File bmoFile = new File(targetFolder + "/" + part_model + imagePattern.get());// 获取标准工件图文件
                        File jsonFile = new File(targetFolder + "/" + part_model + ".json");// 获取标准工件图文件
                        if (bmoFile.exists()) {
                            bmoFile.delete();
                        }
                        if (jsonFile.exists()) {
                            jsonFile.delete();
                        }

                    });
                }
            }

            //删除数据库数据
            stationPartTemplateRealtimesService.deleteTemplateInfo(oldTaskNos);
        }
        //将数据库中不存在的模板文件删除----start
        Map<String, String> dbPartModelMap = new HashMap<>();

        String urlString = "";
        for (String url : targetFolderList) {
            urlString += "'" + url + "',";
        }
        if (StringUtils.isNotEmpty(urlString)) {
            urlString = urlString.substring(0, urlString.length() - 1);
            urlString = urlString.replaceAll("\\\\", "\\\\\\\\");
        }

        String sql = "SELECT * FROM station_part_template_realtimes where send_url in (" + urlString + ")";
        List<StationPartTemplateRealtimes> templateInfoAll = stationPartTemplateRealtimesService.findBeanListBySql(StationPartTemplateRealtimes.class, sql);
        // List<StationPartTemplateRealtimes> templateInfoAll = stationPartTemplateRealtimesService.findListByField("station_id",stationNoL1);
        if("1".equals(visionInterfaceType)){
//            List<String> parts = new ArrayList<>();
//            for (StationPartTemplateRealtimes stationPartTemplateRealtimes : templateInfoAll) {
//                String part_model = stationPartTemplateRealtimes.getPart_model();
//                parts.add(part_model);
//            }
//            JSONObject deleteTemplateJson = new JSONObject();
//            deleteTemplateJson.put("part_models", parts);
//            if(!parts.isEmpty()){
//                for (String path : list) {
//                    DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender(stationByNo.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
//                            .sendVisionReportPost("2113",path,deleteTemplateJson,stationByNo,"",new LinkedHashMap<>());
//                }
//            }
        }else {
            if (templateInfoAll != null && !templateInfoAll.isEmpty()) {
                for (StationPartTemplateRealtimes sptr : templateInfoAll) {
                    dbPartModelMap.put(sptr.getPart_model(), sptr.getPart_model());
                }
            }
            list.forEach(targetFolder -> {
                File shareFileDir = new File(targetFolder);//模板共享目录
                if (shareFileDir.exists() && shareFileDir.isDirectory()) {
                    File[] shareFileArray = shareFileDir.listFiles();
                    if (shareFileArray != null && shareFileArray.length > 0) {
                        for (File file : shareFileArray) {
                            if (!file.isDirectory()) {
                                String fileName = file.getName();
                                if (fileName.startsWith("code_")) continue;
                                String filePartModel = fileName.substring(0, fileName.lastIndexOf("."));
                                if (!dbPartModelMap.containsKey(filePartModel)) {
                                    file.delete();
                                }
                            }
                        }
                    }
                }
            });
        }
        //将数据库中不存在的模板文件删除----end

    }


    /**
     * 使用 walkFileTree 方法遍历整个文件目录树，使用 FileVisitor 处理遍历出来的每一项文件或文件夹
     * FileVisitor 的 visitFile 方法用来处理遍历结果中的 “文件”，所以我们可以在这个方法里面删除文件
     * FileVisitor 的 postVisitDirectory 方法，
     * 注意方法中的 “post” 表示 “后去做……” 的意思，
     * 所以用来文件都处理完成之后再去处理文件夹，所以使用这个方法删除文件夹就可以有效避免文件夹内容不为空的异常，因为在去删除文件夹之前，该文件夹里面的文件已经被删除了。
     * 我们既然可以遍历出文件夹或者文件，我们就可以在处理的过程中进行过滤。比如：
     * 按文件名删除文件或文件夹，参数 Path 里面含有文件或文件夹名称
     * 按文件创建时间、修改时间、文件大小等信息去删除文件，参数 BasicFileAttributes 里面包含了这些文件信息。
     *
     * @param path
     * @throws IOException
     */
    public static void deleteFileDir(Path path) throws IOException {

        Files.walkFileTree(path,
                new SimpleFileVisitor<Path>() {
                    // 先去遍历删除文件
                    @Override
                    public FileVisitResult visitFile(Path file,
                                                     BasicFileAttributes attrs) throws IOException {
                        String fileName = file.getFileName().toString();
                        if (!fileName.startsWith("code_")) {
                            Files.delete(file);
                            System.out.printf("文件被删除 : %s%n", file);
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    // 再去遍历删除目录
                    @Override
                    public FileVisitResult postVisitDirectory(Path dir,
                                                              IOException exc) throws IOException {
                        Files.delete(dir);
                        System.out.printf("文件夹被删除: %s%n", dir);
                        return FileVisitResult.CONTINUE;
                    }

                }
        );

    }


    //    public static void main(String[] args) {
//
//        String image_path = "http://192.168.1.190:8080/services//getImg/bbd537b8-c375-4154-80b3-20ec4d26b857/3/jpg.do";
//        String targetFolder = "\\\\192.168.1.190\\test\\";
//        File bmpFile = new File(targetFolder + "123" + ".bmp");// 获取标准工件图文件
//        System.out.println(bmpFile.exists());
//        FileUtil.download(image_path,targetFolder,"123");
//        System.out.println(bmpFile.exists());
//    }
    /*
     *   清理模板公共方法
     * */
    public void cleanTemplateInfo() {
        //查所有十几分钟的三级工位
        List<Station> firstStations = stationService.cloudStations(-3, null, null, 1);
        String visionTemplatesShareFolders;
        Set<String> folderSet = new HashSet<>();

        String[] folders; //视觉模板共享文件夹根目录数组
        String folder;    //单个视觉模板共享文件夹根目录
        for (Station firstStation : firstStations) {
            visionTemplatesShareFolders = firstStation.getVisionTemplatesShareFolders();
            if (visionTemplatesShareFolders != null) {
                folders = visionTemplatesShareFolders.split(",");
                for (String s : folders) {
                    if (s.indexOf("=") > 0) {
                        folder = s.substring(s.indexOf("=") + 1);
                        folderSet.add(folder);
                    }

                }

            }
        }
        //遍历set集合变量中的目录路径，删除该路径下的所有文件。
        try {
            for (String file : folderSet) {
                File directory = new File(file);
                if (!directory.exists()) {
                    directory.mkdirs();
                }
                FileUtils.cleanDirectory(directory);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        //删除工位工件模版实时表中的数据
        stationPartTemplateRealtimesService.deleteRealTimesData();
    }

    /**
     * 获取标准工件工件边缘打磨数据
     * 方法名称及路径：
     * 方法名称：getPolishEdgeInfo(String part_model)
     * 入参：part_model工件型号
     * 返回值：List<Map<String,Object>>
     */
    public List<Map<String, Object>> getPolishEdgeInfo(String part_model, String stationNoL1) {
        List<Map<String, Object>> resultList = new ArrayList<>();
        //获取“工件边缘打磨数据”。根据入参工件信号组装报文，
        //调用“设备面板模块内部开发参考手册”中“返回工件边缘打磨数据”方法获取“工件边缘打磨数据”。
        JSONObject jsonObject = stationService.partEdgePolishData(part_model);
        //如果“工件边缘打磨数据”中code值是0，将“工件边缘打磨数据”中当前工件型号对应数据组装返回值返回。
        //如果“工件边缘打磨数据”中code值不是0，记录错误日志返回null。
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("part_model", part_model);
        try {
            if (jsonObject.getInteger("code") == 0) {
                JSONArray jsonArray = jsonObject.getJSONArray("data");
                if (jsonArray != null && jsonArray.size() > 0) {
                    for (int i = 0; i < jsonArray.size(); i++) {
                        JSONObject jsonElement = jsonArray.getJSONObject(i);
                        Map<String, Object> mapElement = new HashMap<>();
                        // 遍历JSONObject的key-value对，添加到Map中
                        for (String key : jsonElement.keySet()) {
                            Object contours = jsonElement.get("contours");
                            if (contours == null) {
                                continue;
                            }
                            String keyNew = "";
                            if (key.equals("polisherNo")) {
                                keyNew = "polisher_no";
                                mapElement.put(keyNew, jsonElement.get(key));
                            } else {
                                mapElement.put(key, jsonElement.get(key));
                            }

                        }
                        resultList.add(mapElement);
                    }
                    log.debug(logService.formatMap("成功获取工件边缘打磨数据", stationNoL1, JSON.toJSONString(resultList), null));
                } else {

                    keyFieldsMap.put("ERROR", "工件边缘打磨数据接口返回的工件边缘打磨打磨头轨迹为空");
                    log.error(logService.formatMap("获取工件边缘打磨数据异常", stationNoL1, "", keyFieldsMap));
                    return null;
                }
            } else {
//                Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                keyFieldsMap.put("ERROR", jsonObject.getString("message"));
                log.error(logService.formatMap("获取工件边缘打磨数据异常", stationNoL1, "", keyFieldsMap));
                return null;
            }
        } catch (Exception e) {
//            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("获取工件边缘打磨数据异常", stationNoL1, "", keyFieldsMap));
            return null;
        }
        return resultList;
    }

}
