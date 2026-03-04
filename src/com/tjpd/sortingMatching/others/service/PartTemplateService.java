package com.tjpd.sortingMatching.others.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.param.data_interface.service.DataInterfaceParamService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.casingPartFeatures.domain.CasingPartFeatures;
import com.tjpd.sortingMatching.casingPartFeatures.service.CasingPartFeaturesService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskZCService;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import com.tjpd.sortingMatching.standardPartFeatures.service.StandardPartFeaturesService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnTemplateVisionSenderService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class PartTemplateService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTaskZCService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private DataInterfaceParamService dataInterfaceParamService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private TemplateService templateService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private StandardPartFeaturesService standardPartFeaturesService;
    @Autowired
    private CasingPartFeaturesService casingPartFeaturesService;


    public IicpResponseBody validate(JSONObject data, Map<String, Object> keyFieldsMap) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = StringUtils.getStringValue(data.get("request_code"));
        responseBody.setRequest_code(request_code);
        String logStationNo = "XTJK";
        //记日志用
        String logMsg = "";
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        String s = JSON.toJSONString(data.get("request_data"));
        JSONObject jsonObject = JSON.parseObject(s);


        String station_no2 = jsonObject.getString("station_no2");//二级工位编号
        if (!(jsonObject.get("generation_type") instanceof Integer)) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】模板生成方式（generation_type）数据类型不正确";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }
        if (!(jsonObject.get("use_part_data") instanceof Integer)) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】使用工件数据（use_part_data）数据类型不正确";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }
        Integer generation_type = jsonObject.getInteger("generation_type");//模板生成方式
        Integer use_part_data = jsonObject.getInteger("use_part_data");//使用工件数据
        String casing_model = jsonObject.getString("casing_model");//套料图型号
        Double part_pipe_height = jsonObject.getDouble("part_pipe_height");//抓取前工件摞高度
        JSONArray parts = jsonObject.getJSONArray("parts");//需要发送模板的工件型号列表

        keyFieldsMap.put("REQUEST_ID", request_code);
        keyFieldsMap.put("MODULE", "发送工件模板信号");
        keyFieldsMap.put("STATION_NO2", station_no2);
        keyFieldsMap.put("CASING_MODEL", casing_model);

        //（1）验证“二级工位编号”是否为空。如果为空，则提示“【接收发送工件模版信号】二级工位编号（station_no2）不能为空”。
        if (StringUtils.isEmpty(station_no2)) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】二级工位编号（station_no2）不能为空";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }

        Station station = stationService.getStationByNo(station_no2);

        //（3）验证“二级工位编号”是否存在。如果“二级工位实体”为空，则提示“【接收发送工件模版信号】二级工位编号（station_no2）不存在”。
        if (null == station) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】二级工位编号（station_no2）不存在";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }

        logStationNo = station.getStationNoL1();

        //（4）验证“模板生成方式”是否为空。如果为空，则提示“【接收发送工件模版信号】模板生成方式（generation_type）不能为空”。
        if (null == generation_type) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】模板生成方式（generation_type）不能为空";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }

        //（5）验证“模板生成方式”是否为1,2,3。如果不是，则提示“【接收发送工件模版信号】模板生成方式（generation_type）
        // 必须为1（先删除目录下所有模板文件，然后重新生成模板文件）、2（先删除同名模板文件，然后重新生成模板文件）或3（同名模板不存在时生成模板文件）”。
        if (generation_type != 1 && generation_type != 2 && generation_type != 3) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】模板生成方式（generation_type）必须为1（先删除目录下所有模板文件，然后重新生成模板文件）、2（先删除同名模板文件，然后重新生成模板文件）或3（同名模板不存在时生成模板文件）";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }

        //（6）验证“使用工件数据”是否为空。如果为空，则提示“【接收发送工件模版信号】使用工件数据（use_part_data）不能为空”。
        if (null == use_part_data) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】使用工件数据（use_part_data）不能为空";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }

        //（7）验证“使用工件数据”是否为1,2。如果不是，则提示“【接收发送工件模版信号】使用工件数据（use_part_data）必须为1（标准工件数据）或2（套料图工件数据）”。
        if (use_part_data != 1 && use_part_data != 2) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】使用工件数据（use_part_data）必须为1（标准工件数据）或2（套料图工件数据）";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }

        if (use_part_data == 2) {
            if (StringUtils.isEmpty(casing_model)) {
                responseBody.setResponse_result(1);
                logMsg = "【接收发送工件模版信号】需要套料图工件模板时，套料图型号（casing_model）不能为空";
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                return responseBody;
            }
        }

        //（8）如果“抓取前工件摞高度”不是空，验证“抓取前工件摞高度”是否为大于等于0的整数。如果不是，
        // 则提示“【接收发送工件模版信号】抓取前工件摞高度（part_pipe_height）必须为大于等于0的整数”。
        if (null != part_pipe_height) {
            if (part_pipe_height < 0) {
                responseBody.setResponse_result(1);
                logMsg = "【接收发送工件模版信号】抓取前工件摞高度（part_pipe_height）必须为大于等于0的整数";
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                return responseBody;
            }
        }

        //（9）验证“需要发送模板的工件型号列表”是否为空。如果为空，则提示“【接收发送工件模版信号】需要发送模板的工件型号列表（parts）不能为空”。
        if (parts.isEmpty()) {
            responseBody.setResponse_result(1);
            logMsg = "【接收发送工件模版信号】需要发送模板的工件型号列表（parts）不能为空";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }

        String casingsId = "";
        if (!StringUtils.isEmpty(casing_model)) {
            Casings casings = casingService.findByField("casing_model", casing_model);
            if (null == casings) {
                responseBody.setResponse_result(1);
                logMsg = "【接收发送工件模版信号】套料图型号（casing_model）不存在";
                responseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                return responseBody;
            }
            casingsId = casings.getId();
        }


        int parse_status = 2;//图纸解析状态  -1待解析（无需解析），0：解析中，1：解析失败，2：解析成功
        int feature_status = 2;//特征点配置状态  -1 无需配置，0：配置中，1：配置失败，2：配置成功
        int sucker_status = 2;//端拾器配置状态  -1 无需配置，0：配置中，1：配置失败，2：配置成功

        //（10）获取“工件数据”。
        //获取图纸解析状态、端拾器配置状态、特征点配置状态。
        //如果“使用工件数据”为1（标准工件表），获取标准工件数据。遍历“需要发送模板的工件型号列表”，根据工件型号从“标准工件表”中获取标准工件数据。
        // 如果数据为空，则提示“【接收发送工件模版信号】工件型号+{工件型号}+数据不存在”，结束处理。从“标准工件数据”中获取图纸解析状态、端拾器配置状态、特征点配置状态。
        if (use_part_data == 1) {
            for (int i = 0; i < parts.size(); i++) {
                JSONObject partsJSONObject = parts.getJSONObject(i);
                String part_model = partsJSONObject.getString("part_model");
                StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
                if (null == standardParts) {
                    responseBody.setResponse_result(1);
                    logMsg = "【接收发送工件模版信号】工件型号" + part_model + "数据不存在";
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                    return responseBody;
                }
                parse_status = standardParts.getParse_status();
                feature_status = standardParts.getFeature_status();
                sucker_status = standardParts.getSucker_status();

                //验证图纸解析状态、端拾器配置状态、特征点配置状态。
                //如果图纸解析状态不是2（解析成功），则提示“【接收发送工件模版信号】工件型号+{工件型号}+图纸解析状态未解析成功”，结束处理。
                if (parse_status != 2) {
                    responseBody.setResponse_result(1);
                    logMsg = "【接收发送工件模版信号】工件型号" + part_model + "图纸解析状态未解析成功";
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                    return responseBody;
                }
                //郑煤机大连杆项目工件尺寸为未配置，所以不在验证磁吸信息和特征点信息
                if (-9 != standardParts.getSize_type_no()) {
                    //如果端拾器配置状态不是2（配置成功），则提示“【接收发送工件模版信号】工件型号+{工件型号}+端拾器配置状态未配置成功”，结束处理。
                    if (sucker_status != 2) {
                        responseBody.setResponse_result(1);
                        logMsg = "【接收发送工件模版信号】工件型号" + part_model + "端拾器配置状态未配置成功";
                        responseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                        return responseBody;
                    }

                    //如果特征点配置状态不是2（配置成功）且不是-1（无需配置），则提示“【接收发送工件模版信号】工件型号+{工件型号}+特征点配置状态未配置成功”，结束处理。
                    if (feature_status != 2 && feature_status != -1) {
                        responseBody.setResponse_result(1);
                        logMsg = "【接收发送工件模版信号】工件型号" + part_model + "特征点配置状态未配置成功";
                        responseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                        return responseBody;
                    }
                }
            }
        } else {
            //如果“使用工件数据”为2（套料图工件表），获取套料图工件数据。遍历“需要发送模板的工件型号列表”，根据套料图型号和工件型号从“套料图表
            // ”和“套料图工件表”中获取第一条套料图工件数据。如果数据为空，则提示“【接收发送工件模版信号】工件型号+{工件型号}+数据不存在”，
            // 结束处理。从“套料图工件数据”中获取图纸解析状态、端拾器配置状态、特征点配置状态。
            for (int i = 0; i < parts.size(); i++) {
                JSONObject partsJSONObject = parts.getJSONObject(i);
                String part_model = partsJSONObject.getString("part_model");
                List<CasingPart> list = casingPartService.findByCasingIdAndPartModel(casingsId, part_model);
                if (list.isEmpty()) {
                    responseBody.setResponse_result(1);
                    logMsg = "【接收发送工件模版信号】工件型号" + part_model + "数据不存在";
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                    return responseBody;
                }
                CasingPart casingPart = list.get(0);
                parse_status = casingPart.getParse_status();
                feature_status = casingPart.getFeature_status();
                sucker_status = casingPart.getSucker_status();

                //验证图纸解析状态、端拾器配置状态、特征点配置状态。
                //如果图纸解析状态不是2（解析成功），则提示“【接收发送工件模版信号】工件型号+{工件型号}+图纸解析状态未解析成功”，结束处理。
                if (parse_status != 2) {
                    responseBody.setResponse_result(1);
                    logMsg = "【接收发送工件模版信号】工件型号" + part_model + "图纸解析状态未解析成功";
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                    return responseBody;
                }

                //如果端拾器配置状态不是2（配置成功），则提示“【接收发送工件模版信号】工件型号+{工件型号}+端拾器配置状态未配置成功”，结束处理。
                if (sucker_status != 2) {
                    responseBody.setResponse_result(1);
                    logMsg = "【接收发送工件模版信号】工件型号" + part_model + "端拾器配置状态未配置成功";
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                    return responseBody;
                }

                //如果特征点配置状态不是2（配置成功）且不是-1（无需配置），则提示“【接收发送工件模版信号】工件型号+{工件型号}+特征点配置状态未配置成功”，结束处理。
                if (feature_status != 2 && feature_status != -1) {
                    responseBody.setResponse_result(1);
                    logMsg = "【接收发送工件模版信号】工件型号" + part_model + "特征点配置状态未配置成功";
                    responseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                    return responseBody;
                }
            }
        }

        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功【接收发送工件模版信号】");
        return responseBody;
    }

    public IicpResponseBody process(JSONObject data, Map<String, Object> keyFieldsMap) {
        String visionInterfaceType = stationService.getParam("vision_interface_type");

        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = StringUtils.getStringValue(data.get("request_code"));
        responseBody.setRequest_code(request_code);
        String logStationNo = "XTJK";

        //记日志用
        String logMsg = "";
        String requestLogString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullListAsEmpty);
        String s = JSON.toJSONString(data.get("request_data"));
        JSONObject jsonObject = JSON.parseObject(s);

        String station_no2 = jsonObject.getString("station_no2");//二级工位编号
        Integer generation_type = jsonObject.getInteger("generation_type");//模板生成方式
        Integer use_part_data = jsonObject.getInteger("use_part_data");//使用工件数据
        String casing_model = jsonObject.getString("casing_model");//套料图型号
        Double part_pipe_height = jsonObject.getDouble("part_pipe_height");//抓取前工件摞高度
        JSONArray parts = jsonObject.getJSONArray("parts");//需要发送模板的工件型号列表
        String firstPartModel = StringUtils.getStringValue(parts.get(0));


        Station station = stationService.getStationByNo(station_no2);
        logStationNo = station.getStationNoL1();
        //2.获取“视觉模板共享文件夹根目录”。根据二级工位编号，调用“BaseService”中的“getStationByNo”方法，获取“二级工位实体”。从实体中获取“视觉模板共享文件夹根目录”。
        String visionTemplatesShareFolders = station.getVisionTemplatesShareFolders();
        int visionOriginPosition = station.getVisionOriginPosition();
        keyFieldsMap.put("REQUEST_ID", request_code);
        keyFieldsMap.put("MODULE", "发送工件模板信号");
        keyFieldsMap.put("STATION_NO2", station_no2);
        keyFieldsMap.put("CASING_MODEL", casing_model);

        //1.获取“图纸根目录”。从缓存中获取参数图纸根目录。
        String drawing_dir = stationService.getParam("drawing_dir");

        List<Station> station3sByParentId = stationService.getStation3sByParentId(station.getId());
        Station stationL3 = station3sByParentId.isEmpty() ? null : station3sByParentId.get(0);
        if (StringUtils.isEmpty(visionTemplatesShareFolders)) {
            visionTemplatesShareFolders = stationL3.getVisionTemplatesShareFolders();
        }
        //3.如果“视觉模板共享文件夹根目录”为空，记录日志“该工位的“视觉模板共享文件夹根目录”参数配置为null，
        // 无需发送模板”，返回响应代码为1，响应信息为“该工位的“视觉模板共享文件夹根目录”参数配置为null，无需发送模板”，结束处理。
        if (StringUtils.isEmpty(visionTemplatesShareFolders)) {
            responseBody.setResponse_result(1);
            logMsg = "视觉模板共享文件夹根目录”参数配置为null，无需发送模板";
            responseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
            return responseBody;
        }

        //4.创建“视觉模版共享文件夹列表” ArrayList<String> targetFolderList = new ArrayList<>();
        List<String> targetFolderList = new ArrayList<>();

        //5.将“视觉模板共享文件夹根目录”以“,”分割，将数据依次添加到“视觉模版共享文件夹列表”中。
        String[] split = visionTemplatesShareFolders.split(",");
        for (String visionTemplate : split) {
            targetFolderList.add(visionTemplate);
        }


        //6.定义“完整工件图纸路径”。 String partImagePath = “”；
        String partImagePath = "";
        //④　声明变量“基于余料左上角的抓取点X坐标”，“基于余料左上角的抓取点Y坐标”。
        Double grabX = 0.0;
        Double grabY = 0.0;
        List<String> rootList = new ArrayList<>();
        //7.根据“模版生成方式”生成模版。遍历“视觉模版共享文件夹列表”，执行以下逻辑：
        for (String targetFolder : targetFolderList) {

            //(1)获取“模板用途类型”和“视觉目标路径”。获取当前视觉模版共享文件夹中“=”前的“模板用途类型”和“=”后的“视觉目标路径”。
            String templatePurpose = targetFolder.split("=")[0];
            String visionTargetUrl = targetFolder.split("=")[1];


            //如果是http形式删除原有工件模板
            if("1".equals(visionInterfaceType)){
                JSONObject deleteTemplateJson = new JSONObject();
                JSONArray deleteParts = new JSONArray();
                for (int i = 0; i < parts.size(); i++) {
                    String part_model = parts.getJSONObject(i).getString("part_model");
                    deleteParts.add(part_model);
                }
                deleteTemplateJson.put("part_models", deleteParts);
                if(!deleteParts.isEmpty() && deleteParts.size() > 0){
                    DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender(stationL3.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                            .sendVisionReportPost("2113",visionTargetUrl,deleteTemplateJson,stationL3,"",keyFieldsMap);
                }
            }

            //如果视觉使用HTTP访问，不做文件处理
            if(!"1".equals(visionInterfaceType)){
                File file = new File(visionTargetUrl);
                if (file == null || !file.exists()) {
                    logMsg = "视觉模板共享文件夹根目录：" + visionTargetUrl + "无法访问";
                    log.error(logService.formatMap(logMsg, logStationNo, requestLogString, keyFieldsMap));
                    continue;
                }

                File[] files = file.listFiles();
                //(2)清理历史模板文件。
                //①　如果“模版生成方式”为1（先删除目录下所有模板文件，然后重新生成模板文件）。则删除当前“视觉模版共享文件夹”路径下的所有文件。
                if (generation_type == 1) {
                    for (File f : files) {
                        f.delete();
                    }
                }

                //②　如果“模版生成方式”为2（先删除同名模板文件，然后重新生成模板文件）。遍历“需要发送模版的工件型号列表”，删除当前“视觉模版共享文件夹”路径下前缀为当前工件型号的文件。
                if (generation_type == 2) {
                    for (File f : files) {
                        String partModelFileName = f.getName();
                        for (int i = 0; i < parts.size(); i++) {
                            String part_model = parts.getString(i);
                            if (partModelFileName.startsWith(part_model)) {
                                f.delete();
                            }
                        }
                    }
                }

                //③　如果“模版生成方式”为3（同名模板不存在时生成模板文件）。遍历“需要发送模版的工件型号列表”
                // ，如果“视觉模版共享文件夹”路径下存在当前工件型号的模版文件，将当前工件型号从“需要发送模版的工件型号列表”中删除。并跳过当前循环。
                if (generation_type == 3) {
                    for (File f : files) {
                        String partModelFileName = f.getName();
                        for (int i = 0; i < parts.size(); i++) {
                            String part_model = parts.getString(i);
                            if (partModelFileName.startsWith(part_model)) {
                                parts.remove(i);
                                i--;
                            }

                        }
                    }
                }
            }
            String web_share_path = dataInterfaceParamService.getParam("local_share_folder");

            //(3)遍历“需要发送模版的工件型号列表”，执行以下逻辑：
            if (!parts.isEmpty()) {
                for (int i = 0; i < parts.size(); i++) {
                    JSONObject Object = parts.getJSONObject(i);
                    String part_model = Object.getString("part_model");

                    JSONObject needJsonObject = new JSONObject(new LinkedHashMap<>());
                    Map<String, Object> jsonWriteDataMap = new HashMap<>();

                    String pictureUrl = "";
                    int size_type_no_temp = 0;
                    //④　获取“图片本地相对路径”。
                    //如果“使用工件数据”为1（标准工件表），根据工件型号从“标准工件表”中获取标准工件实体中的“图片本地相对路径”。
                    if (use_part_data == 1) {
                        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
                        pictureUrl = standardParts.getImage_path();
                        size_type_no_temp = standardParts.getSize_type_no();
                    } else {
                        String sql = "select a.* from casing_parts a left join casings b on a.casing_id = b.id where b.casing_model = " +
                                "'" + casing_model + "' and a.part_model = '" + part_model + "'";
                        List<CasingPart> beanListBySql = casingPartService.findBeanListBySql(CasingPart.class, sql);
                        if (beanListBySql.isEmpty()) {
                            logMsg = "获取套料图工件信息失败";
                            responseBody.setResponse_result(1);
                            responseBody.setResponse_data(logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo, "", keyFieldsMap));
                            return responseBody;
                        }
                        CasingPart casingPart = beanListBySql.get(0);
                        pictureUrl = casingPart.getImage_path();
                        size_type_no_temp = casingPart.getSize_type_no();
                    }

                    //⑤　“完整工件图纸路径” = “图纸根目录”+“图片本地相对路径”。
                    partImagePath = drawing_dir + pictureUrl;

                    Map<String, Object> templatePartInfo = null;
                    List<Map<String, Object>> templateSuckersInfo = null;
                    List<Map<String, Object>> templateFeatureInfo = null;
                    //②当部件类返回错误信息或null时，不向视觉检测系统提供模板文件，只记录错误日志。
                    try {
                        //⑥　获取“工件信息（part_info）”。调用“工件信息part_info属性说明”方法获取。调用子方法入参“套料图型号”为入参报文中“套料图型号”。
                        templatePartInfo = templateService.getTemplatePartInfo(part_model, casing_model, visionOriginPosition, use_part_data);
                        if (!templatePartInfo.isEmpty()) {

                            //⑦　获取“端拾器配置信息（suckers）”。调用“端拾器配置信息suckers属性说明”方法获取。调用子方法入参“套料图型号”为入参报文中“套料图型号”。
                            //设置“基于余料左上角的抓取点X坐标”变量为“基于工件左上角的抓取点位置X坐标毫米值”，“基于余料左上角的抓取点Y坐标”变量为“基于工件左上角的抓取点位置Y坐标毫米值”。
                            templateSuckersInfo = templateService.getTemplateSuckersInfo(part_model, station_no2, casing_model, part_pipe_height, visionOriginPosition, use_part_data);
                            if (templateSuckersInfo.isEmpty()) {
                                logMsg = "获取工件端拾器信息失败";
                                responseBody.setResponse_result(1);
                                responseBody.setResponse_data(logMsg);
                                log.error(logService.formatMap(logMsg, logStationNo, "", keyFieldsMap));
                                return responseBody;
                            }
                            grabX = StringUtils.getDoubleValue(templateSuckersInfo.get(0).get("grabX"));
                            grabY = StringUtils.getDoubleValue(templateSuckersInfo.get(0).get("grabY"));
                            for (Map<String, Object> map : templateSuckersInfo) {
                                map.remove("grabX");
                                map.remove("grabY");
                            }


                            boolean isUseFeature = true;//是否获取特征点数据
                            if (use_part_data == 1) {
                                StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
                                if (null == standardParts) {
                                    isUseFeature = false;
                                }
                                String standardPartsId = standardParts.getId();
                                List<StandardPartFeatures> partFeaturesList = standardPartFeaturesService.getFeatures(standardPartsId);
                                if (partFeaturesList.isEmpty()) {
                                    isUseFeature = false;
                                }
                            } else {
                                Casings casings = casingService.findByField("casing_model", casing_model);
                                String casingsId = casings.getId();
                                String sql = "select * from casing_parts where casing_id = '" + casingsId + "' and part_model = '" + part_model + "'";
                                List<CasingPart> casingParts = casingPartService.findBeanListBySql(CasingPart.class, sql);
                                if (null == casingParts || casingParts.size() == 0) {
                                    isUseFeature = false;
                                }
                                CasingPart casingPart = casingParts.get(0);
                                String casingPartId = casingPart.getId();
                                List<CasingPartFeatures> partFeaturesList = casingPartFeaturesService.getFeatures(casingPartId);
                                if (partFeaturesList.isEmpty()) {
                                    isUseFeature = false;
                                }
                            }
                            //如果工件尺寸类型为未配置，不获取特征点信息
                            if (isUseFeature) {

                                //⑧　获取“局部识别特征点信息（feature_points）”。调用“获取标准工件特征点模板信息”方法获取。调用子方法入参“套料图型号”为入参报文中“套料图型号”。
                                templateFeatureInfo = templateService.getTemplateFeatureInfo(part_model, casing_model, visionOriginPosition, use_part_data);
                                if (templateFeatureInfo.isEmpty()) {
                                    logMsg = "获取工件特征点信息失败";
                                    responseBody.setResponse_result(1);
                                    responseBody.setResponse_data(logMsg);
                                    log.error(logService.formatMap(logMsg, logStationNo, "", keyFieldsMap));
                                    return responseBody;
                                }
                            } else {
                                templateFeatureInfo = new ArrayList<>();
                            }

                        } else {
                            logMsg = "获取工件相关信息失败";
                            responseBody.setResponse_result(1);
                            responseBody.setResponse_data(logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo, "", keyFieldsMap));
                            return responseBody;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        logMsg = "获取工件相关信息失败";
                        responseBody.setResponse_result(1);
                        responseBody.setResponse_data(logMsg);
                        keyFieldsMap.put("ERROE", StringUtils.getExceptionInfo(e));
                        log.error(logService.formatMap(logMsg, logStationNo, "", keyFieldsMap));
                        return responseBody;
                    }

                    //⑩　组装模版报文。调用“发送工件匹配模板发送器实现类”，发送图片和模版文件。
                    jsonWriteDataMap.put("use_type", Integer.parseInt(templatePurpose));
                    jsonWriteDataMap.put("is_sort", 1);
                    jsonWriteDataMap.put("is_immediate_pallet", null == station.getIsImmediatePallet() ? 0 : station.getIsImmediatePallet());
                    jsonWriteDataMap.put("part_info", templatePartInfo);
                    jsonWriteDataMap.put("suckers", templateSuckersInfo);
                    jsonWriteDataMap.put("feature_points", templateFeatureInfo);

                    needJsonObject.put("status", 0);
                    needJsonObject.put("message", "ok");
                    needJsonObject.put("data", jsonWriteDataMap);
                    needJsonObject.put("web_share_path", web_share_path);

                    //如果是共享文件夹形式删除原有图片
                    if("0".equals(visionInterfaceType) || StringUtils.isEmpty(visionInterfaceType)){
                        //获取图片格式 如：.bmp, .png
                        String imagePattern = pictureUrl.substring(pictureUrl.lastIndexOf("."));
                        String pathname = targetFolder + "\\" + part_model + imagePattern;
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
                        if (!StringUtils.isEmpty(stackStationNo)) {
                            Station stackStation = stationService.getStationByNo(stackStationNo);
                            visionSenderName = stackStation.getReturnCodingContentBeanName();
                        }
                    }
                    Station needStation = stationL3;
                    if (needStation == null) {
                        needStation = station;
                    }

                    if (StringUtils.isNotEmpty(visionSenderName)) {
                        DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(needStation.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                                .send(needStation, visionTargetUrl, part_model + ".json", needJsonObject, "", keyFieldsMap);
                        rootList.add(targetFolder);
                        if (isSend.getCode() == 0) {
                            continue;
                        } else {

                            log.debug(logService.formatMap("向视觉子系统发送【发送工件匹配模板】完成处理", logStationNo, null, keyFieldsMap));
                            if (!"1".equals(visionInterfaceType)){
                                for (String filePath : rootList) {
                                    String[] rootSplit = filePath.split("\\\\");
                                    String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                                    DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                                }
                            }

                        }
                    } else {
                        DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender(needStation.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                                .send(needStation, visionTargetUrl, part_model + ".json", needJsonObject, partImagePath, "", keyFieldsMap);
                        rootList.add(targetFolder);
                        if (!(isSendJson.getCode() == 0)) {
                            log.debug(logService.formatMap("向视觉子系统发送【发送工件匹配模板】完成处理", logStationNo, null, keyFieldsMap));
                            if (!"1".equals(visionInterfaceType)){
                                for (String filePath : rootList) {
                                    String[] rootSplit = filePath.split("\\\\");
                                    String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                                    DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                                }
                            }
                        }
                    }


                    log.debug(logService.formatMap("向视觉子系统发送【发送工件匹配模板】完成处理", logStationNo, null, keyFieldsMap));
                    if (!"1".equals(visionInterfaceType)){
                        for (String filePath : rootList) {
                            String[] rootSplit = filePath.split("\\\\");
                            String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                            DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                        }
                    }
                }
            } else {
                List<Map<String, Object>> templateSuckersInfo = templateService.getTemplateSuckersInfo(firstPartModel, station_no2, casing_model, part_pipe_height, visionOriginPosition, use_part_data);
                grabX = StringUtils.getDoubleValue(templateSuckersInfo.get(0).get("grabX"));
                grabY = StringUtils.getDoubleValue(templateSuckersInfo.get(0).get("grabY"));
            }
        }

        //8.返回值中加入“基于余料左上角的抓取点X坐标”和“基于余料左上角的抓取点Y坐标”变量。
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("接收发送工件模版信号");
        responseBody.setOddment_grab_x(grabX);
        responseBody.setOddment_grab_y(grabY);
        return responseBody;
    }
}
