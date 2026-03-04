package com.tjpd.extension.tzfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.common.equipmentInfo.service.EquipmentInfoService;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.platform.core.*;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.param.system.service.ParamsService;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.notifySteelArriveCacheStation.controller.NotifySteelArriveCacheStationController;
import com.tjpd.sortingMatching.ccs.palletReady.controller.PalletReadyController;
import com.tjpd.sortingMatching.ccs.receiveTask.controller.ReceiveTaskController;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.ccs.startSortTask.controller.StartSortTaskController;
import com.tjpd.sortingMatching.ccs.virtualSteelPlateStartPallet.controller.VirtualSteelPlateStartPalletController;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.support.util.DowloadFileUtil;
import com.tjpd.support.util.INIFileReader;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author zhangyong
 * @date 2023/9/15 15:30
 */
@Controller
@RequestMapping("/services/messer/v1")
public class SortingSystemDataInterfaceTransitionController extends BaseController<BusinessEntity> {

    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SortingSystemDataInterfaceTransitionController.class);//新增
    private final LogService logService = new LogService();

    @Override
    public BaseService<BusinessEntity> getService() {
        return null;
    }

    public static Integer EquipmentInfoStatusForTz = 0;//设备状态
    public static Boolean isPrintLog = false;
    public static Integer isSendSuccess = 1;//0发送成功；1发送失败

    @Autowired
    private ReceiveTaskController receiveTaskController;
    @Autowired
    private NotifySteelArriveCacheStationController notifySteelArriveCacheStationController;
    @Autowired
    private StartSortTaskController startSortTaskController;
    @Autowired
    private CasingService casingService;
    @Autowired
    private PalletReadyController palletReadyController;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private VirtualSteelPlateStartPalletController virtualSteelPlateStartPalletController;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private ParamsService paramsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private EquipmentInfoService equipmentInfoService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;


    /**
     * TZ 1.1.1.分拣系统接收钢板排版图
     *
     * @param data
     * @return
     */
    @RequestMapping("/autoAnalyzeDxfSteelPlatePart.do")
    @ResponseBody
    public IicpResponseBody autoReceiveTask(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/autoAnalyzeDxfSteelPlatePart.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        String logStationNo = "TZJX";
        String logMsg = "【转换】";
        //新组织的报文数据
        try {
            //太重原始报文数据
            String dataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            String requestDataStr = JSON.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            JSONObject request_data = JSON.parseObject(requestDataStr);
            //数据验证----start
            String production_line = request_data.getString("production_line");
            JSONArray mission_list = request_data.getJSONArray("mission_list");
            keyFieldsMap = LogUtil.getDrawingAnalysisKeyFieldsMap(production_line, mission_list);
            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
            if (StringUtils.isEmpty(production_line)) {
                logMsg += "从中控子系统接收【套料图信息】产线（production_line）不能为空";
                iicpResponseBody.setResponse_result(1);

                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                return iicpResponseBody;
            }

            if (mission_list == null || mission_list.size() == 0) {
                logMsg += "从中控子系统接收【套料图信息】任务列表（mission_list）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                return iicpResponseBody;
            }
            for (int i = 0; i < mission_list.size(); i++) {
                JSONObject obj = mission_list.getJSONObject(i);
                JSONArray part_list = obj.getJSONArray("part_list");

                for (int j = 0; j < part_list.size(); j++) {
                    JSONObject partObj = part_list.getJSONObject(j);
                    String part_code = partObj.getString("part_code");
                    double part_weight = partObj.getDouble("part_weight");
                    int size_type = partObj.getInteger("size_type");
                    String is_pk = partObj.getString("is_pk");
                    String part_path = partObj.getString("part_path");
                    String craft_rounting = partObj.getString("craft_rounting");
                    String pk_type = partObj.getString("pk_type");

                    for (int k = j + 1; k < part_list.size(); k++) {
                        JSONObject newPartObj = part_list.getJSONObject(k);
                        String partCode = newPartObj.getString("part_code");
                        double partWeight = newPartObj.getDouble("part_weight");
                        int sizeType = newPartObj.getInteger("size_type");
                        String isPk = newPartObj.getString("is_pk");
                        String partPath = newPartObj.getString("part_path");
                        String craftRounting = newPartObj.getString("craft_rounting");
                        String pkType = newPartObj.getString("pk_type");

                        //如果存在相同数据执行以下逻辑：
                        // A.给partMap赋值key为part_num，值为当前工件part_num值+新part_num值。
                        // B.给partMap赋值key为graph_code_content，值为当前工件qr_code值+新qr_code值。
                        if (part_code.equals(partCode)) {
                            if (part_weight != partWeight) {
                                logMsg += "从中控子系统接收【套料图信息】同型号工件重量（part_weight）不一致";
                                iicpResponseBody.setResponse_result(86);
                                iicpResponseBody.setResponse_data(logMsg);
                                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                                return iicpResponseBody;
                            }
                            if (sizeType != size_type) {
                                logMsg += "从中控子系统接收【套料图信息】同型号工件尺寸类型（size_type）不一致";
                                iicpResponseBody.setResponse_result(87);
                                iicpResponseBody.setResponse_data(logMsg);
                                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                                return iicpResponseBody;
                            }
                            if (!is_pk.equals(isPk)) {
                                logMsg += "从中控子系统接收【套料图信息】同型号坡口切（is_pk）不一致";
                                iicpResponseBody.setResponse_result(88);
                                iicpResponseBody.setResponse_data(logMsg);
                                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                                return iicpResponseBody;
                            }
                            if (!part_path.equals(partPath)) {
                                logMsg += "从中控子系统接收【套料图信息】同型号零件图路径（part_path）不一致";
                                iicpResponseBody.setResponse_result(89);
                                iicpResponseBody.setResponse_data(logMsg);
                                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                                return iicpResponseBody;
                            }
                            if (!craft_rounting.equals(craftRounting)) {
                                logMsg += "从中控子系统接收【套料图信息】同型号工艺路线编码（craft_rounting）不一致";
                                iicpResponseBody.setResponse_result(90);
                                iicpResponseBody.setResponse_data(logMsg);
                                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                                return iicpResponseBody;
                            }
                            if (!pk_type.equals(pkType)) {
                                logMsg += "从中控子系统接收【套料图信息】同型号坡口类型（pk_type）不一致";
                                iicpResponseBody.setResponse_result(91);
                                iicpResponseBody.setResponse_data(logMsg);
                                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                                return iicpResponseBody;
                            }
                            break;
                        }
                    }
                }
            }

            for (int j = 0; j < mission_list.size(); j++) {
                JSONObject obj = JSON.parseObject(mission_list.get(j).toString());
                String mission_no = obj.getString("mission_no");//任务号
                if (StringUtils.isEmpty(mission_no)) {
                    logMsg += "从中控子系统接收【套料图信息】任务编号（mission_no）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                } else {
                    Tasks sanyMission = receiveTaskService.findByField("task_no", mission_no);
                    if (sanyMission != null) {
                        logMsg += "从中控子系统接收【套料图信息】任务编号（mission_no）系统已存在";
                        iicpResponseBody.setResponse_result(2);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                }
                String casing_model = obj.getString("casing_model");//图纸型号
                if (StringUtils.isEmpty(casing_model)) {
                    logMsg += "从中控子系统接收【套料图信息】套料图型号（casing_model）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                String steel_height1 = obj.getString("steel_height");
                if (StringUtils.isEmpty(steel_height1)) {
                    logMsg += "从中控子系统接收【套料图信息】钢板长度（steel_height）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                String steel_width1 = obj.getString("steel_width");
                if (StringUtils.isEmpty(steel_width1)) {
                    logMsg += "从中控子系统接收【套料图信息】钢板宽度（steel_width）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                double steel_height = obj.getDouble("steel_height");//钢板宽
                if (steel_height <= 0) {
                    logMsg += "从中控子系统接收【套料图信息】钢板宽（steel_height）不能小于0";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }

                double steel_width = obj.getDouble("steel_width");//钢板长
                if (steel_width <= 0) {
                    logMsg += "从中控子系统接收【套料图信息】钢板长（steel_width）不能小于0";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }

                String steel_thickness = obj.getString("steel_thickness");//钢板厚
                if (StringUtils.isEmpty(steel_thickness)) {
                    logMsg += "从中控子系统接收【套料图信息】钢板厚度（steel_thickness）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                String casing_local_url = obj.getString("casing_local_url");//图纸路径
                if (StringUtils.isEmpty(casing_local_url)) {
                    logMsg += "从中控子系统接收【套料图信息】套料图文件下载路径（casing_local_url）不能为空";
                    iicpResponseBody.setResponse_result(3);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));

                    return iicpResponseBody;
                }
                JSONArray part_list = obj.getJSONArray("part_list");//工件列表
                if (part_list == null || part_list.size() == 0) {
                    logMsg += "从中控子系统接收【套料图信息】工件列表（part_list）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                List<String> str = new ArrayList<String>();
                for (int i = 0; i < part_list.size(); i++) {
                    JSONObject partObj = JSON.parseObject(part_list.get(i).toString());
                    String part_no = partObj.getString("part_no");//工件编号（图纸上对应数字标号）
                    if (StringUtils.isEmpty(part_no)) {
                        logMsg += "从中控子系统接收【套料图信息】工件编号（part_no）不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    String part_code = partObj.getString("part_code");//物料编码（用于确认同一种型号）
                    if (StringUtils.isEmpty(part_code)) {
                        logMsg += "从中控子系统接收【套料图信息】物料编码（part_code）不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }

//                    if (str.contains(part_code)) {
//                        logMsg += "从中控子系统接收【套料图信息】工件列表（part_list）中物料编码（part_code）重复";
//                        iicpResponseBody.setResponse_result(4);
//                        iicpResponseBody.setResponse_data(logMsg);
//                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
//                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
//                        return iicpResponseBody;
//                    } else {
//                        str.add(part_code);
//                    }
                    String size_type1 = partObj.getString("size_type");
                    if (StringUtils.isEmpty(size_type1)) {
                        logMsg += "从中控子系统接收【套料图信息】工件尺寸（size_type）不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }

                    int size_type = StringUtils.getIntegerValue(partObj.getInteger("size_type"));//工件尺寸
                    int sizeTypeCount = partSizeTypeService.findByPartSizeTypeNo(size_type);
                    if (sizeTypeCount < 1) {
                        logMsg += "从中控子系统【接收套料图信息】工件尺寸（size_type）在系统中不存在";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }

                    String part_lenth1 = partObj.getString("part_lenth");
                    if (StringUtils.isEmpty(part_lenth1)) {
                        logMsg += "从中控子系统接收【套料图信息】工件长度（part_lenth）不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }

                    double part_lenth = partObj.getDouble("part_lenth");//工件长度（mm）
                    if (part_lenth <= 0) {
                        logMsg += "从中控子系统接收【套料图信息】工件长度（part_lenth）只能是正数";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }

                    String part_width1 = partObj.getString("part_width");
                    if (StringUtils.isEmpty(part_width1)) {
                        logMsg += "从中控子系统接收【套料图信息】工件宽度（part_width）不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    double part_width = partObj.getDouble("part_width");//工件宽度(mm)
                    if (part_width <= 0) {
                        logMsg += "从中控子系统接收【套料图信息】工件宽度（part_width）只能是正数";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    if (StringUtils.isEmpty(partObj.getString("part_weight"))) {
                        logMsg += "从中控子系统接收【套料图信息】工件重量（part_weight）不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    } else {
                        double part_weight = partObj.getDouble("part_weight");//工件重量（单位kg）
                        if (part_weight <= 0) {
                            logMsg += "从中控子系统接收【套料图信息】工件重量（part_weight）只能是正数";
                            iicpResponseBody.setResponse_result(1);
                            iicpResponseBody.setResponse_data(logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                            return iicpResponseBody;
                        }
                    }
                    String craft_rounting = partObj.getString("craft_rounting");//工艺路线编码
                    if (StringUtils.isEmpty(craft_rounting)) {
                        logMsg += "从中控子系统接收【套料图信息】工艺路线编码(craft_rounting)不能为空";
                        iicpResponseBody.setResponse_result(5);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    String qr_code = partObj.getString("qr_code");//喷码内容(一种打码型号对应的打码内容逗号拼接)
                    if (StringUtils.isEmpty(qr_code)) {
                        logMsg += "从中控子系统接收【套料图信息】喷码内容(qr_code)不能为空";
                        iicpResponseBody.setResponse_result(6);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    String part_path = partObj.getString("part_path");//零件图路径（用于解析打码位置）
                    if (StringUtils.isEmpty(part_path)) {
                        logMsg += "从中控子系统接收【套料图信息】零件图路径(part_path)不能为空";
                        iicpResponseBody.setResponse_result(7);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    String is_pk = partObj.getString("is_pk");//坡口切 （0：是  1：否 ）
                    if (StringUtils.isEmpty(is_pk)) {
                        logMsg += "从中控子系统接收【套料图信息】是否坡口切(is_pk)不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    String pk_type = partObj.getString("pk_type");//坡口类型0:正向，1：反向
                    if (StringUtils.isEmpty(pk_type)) {
                        logMsg += "从中控子系统接收【套料图信息】坡口类型(pk_type)不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    String m_type = partObj.getString("m_type");//机型
                    if (StringUtils.isEmpty(m_type)) {
                        logMsg += "从中控子系统接收【套料图信息】机型(m_type)不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }

                    String part_num = partObj.getString("part_num");//工件数量
                    if (StringUtils.isEmpty(part_num)) {
                        logMsg += "从中控子系统接收【套料图信息】工件数量(part_num)不能为空";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    } else {
                        String m = "[0-9]*";
                        if (!part_num.matches(m)) {
                            logMsg += "从中控子系统接收【套料图信息】工件数量（part_num）只能是正整数";
                            iicpResponseBody.setResponse_result(1);
                            iicpResponseBody.setResponse_data(logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                            return iicpResponseBody;
                        }
                        if (qr_code.split(",").length != StringUtils.getIntegerValue(part_num)) {
                            logMsg += "从中控子系统接收【套料图信息】喷码内容（qr_code）与工件数量（part_num）不匹配";
                            iicpResponseBody.setResponse_result(8);
                            iicpResponseBody.setResponse_data(logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                            return iicpResponseBody;
                        }
                    }
                }

                //FTP文件下载
                JSONObject urlCheckReturnJson = new JSONObject();
                String check_part_file_url = casing_local_url.toLowerCase();
                Map<String, String> userAndPasswordMap = getFtpUserNameAndPassword();
                String user = userAndPasswordMap.get("userName");
                String password = userAndPasswordMap.get("password");
                if (check_part_file_url.startsWith("ftp")) {
                    urlCheckReturnJson = DowloadFileUtil.isFTPFileExist(casing_local_url, user, password);
                } else if (check_part_file_url.startsWith("http")) {
                    urlCheckReturnJson = DowloadFileUtil.isHttpFileExist(casing_local_url);
                } else {
                    logMsg += "从中控子系统【接收套料图信息】图纸URL非法";
                    iicpResponseBody.setResponse_result(9);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                String check_part_file_status = urlCheckReturnJson.getString("status");
                String check_part_file_msg = urlCheckReturnJson.getString("msg");
                if ("1".equals(check_part_file_status)) {
                    logMsg += "分拣系统接收钢板排版图接口————文件不存在";
                    iicpResponseBody.setResponse_result(10);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                } else if ("2".equals(check_part_file_status)) {
                    logMsg += "分拣系统接收钢板排版图接口————图纸 HTTP URL 错误";
                    iicpResponseBody.setResponse_result(10);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                } else if ("3".equals(check_part_file_status)) {
                    logMsg += "分拣系统接收钢板排版图接口————图纸 Ftp URL 用户登录 错误";
                    iicpResponseBody.setResponse_result(10);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                } else if ("4".equals(check_part_file_status)) {
                    logMsg += "分拣系统接收钢板排版图接口————图纸 Ftp URL 错误";
                    iicpResponseBody.setResponse_result(10);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                } else if ("5".equals(check_part_file_status)) {
                    logMsg += "分拣系统接收钢板排版图接口————图纸 Ftp URL 用户登录 错误";
                    iicpResponseBody.setResponse_result(10);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                } else if ("6".equals(check_part_file_status)) {
                    logMsg += "分拣系统接收钢板排版图接口————图纸 Ftp URL 切换工作目录 错误";
                    iicpResponseBody.setResponse_result(10);
                    iicpResponseBody.setResponse_data("分拣系统接收钢板排版图接口————图纸 Ftp URL 切换工作目录 错误！");
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                } else if ("7".equals(check_part_file_status)) {
                    logMsg += "分拣系统接收钢板排版图接口————图纸 Ftp URL 文件工作流 错误";
                    iicpResponseBody.setResponse_result(10);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                Casings casings = casingService.findByField("casing_model", casing_model);
                if (casings != null) {
                    int parseStatus = casings.getStatus();
                    if (2 == parseStatus || 3 == parseStatus) {
                        logMsg += "从中控子系统成功【接收套料图信息】图纸已解析仅新增任务";
                        log.info(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    }
                }

            }

            //数据验证----end

            //(1)创建JSONObject requestObj = new JSONObject();
            //(1)创建JSONObject requestObj = new JSONObject();
            //(2)requestObj添加key为request_code，值为UUID。
            //(3)requestObj添加key为request_name，值为“下发任务”。
            //(4)requestObj添加key为request_time，值为当前系统时间。
            //(5)创建Map<String,Object> requestMap = new LinkedHashMap<String,Object>()。
            Map<String, Object> requestMap = new LinkedHashMap<String, Object>();
            //(6)创建List<Map<String,Object>> taskList = new ArrayList();
            List<Map<String, Object>> taskList = new LinkedList<Map<String, Object>>();
            //(7)给obj添加key为task_group_no，值为入参data中的mission_group_no。
            requestMap.put("task_group_no", request_data.get("mission_group_no"));
//            JSONArray mission_list = request_data.getJSONArray("mission_list");
            //(8)遍历入参data中的mission_list列表。
            for (int i = 0; i < mission_list.size(); i++) {
                JSONObject missionData = mission_list.getJSONObject(i);
                //①　声明Map<String,Object> taskMap = new LinkedHashMap<String,Object>()
                Map<String, Object> taskMap = new LinkedHashMap<String, Object>();
                //②　声明工件List<Map<String,Object>> partList = new ArrayList()。
                List<Map<String, Object>> partList = new ArrayList<Map<String, Object>>();
                //③　给taskMap添加key为task_no，值为当前任务的mission_no。
                taskMap.put("task_no", missionData.get("mission_no"));
                //④　给taskMap添加key为casing_model，值为当前任务的casing_model。
                taskMap.put("casing_model", missionData.get("casing_model"));
                //⑤　给taskMap添加key为steel_material，值为当前任务的steel_material。
                taskMap.put("steel_material", missionData.get("steel_material"));
                //⑥　给taskMap添加key为steel_length，值为当前任务的steel_width。
                taskMap.put("steel_length", missionData.get("steel_height"));
                //⑦　给taskMap添加key为steel_width，值为当前任务的steel_height。
                taskMap.put("steel_width", missionData.get("steel_width"));
                //⑧　给taskMap添加key为steel_thickness，值为当前任务的steel_thickness。
                taskMap.put("steel_thickness", missionData.get("steel_thickness"));
                //⑨　给taskMap添加key为casing_url，值为当前任务的casing_local_url。
                taskMap.put("casing_url", missionData.get("casing_local_url"));
                //⑩　给taskMap添加key为part_list_type，值为当前任务的2。
                taskMap.put("part_list_type", 2);
                taskMap.put("steelDegrees", 180);
                //⑪　遍历mission_list的part_list列表。
                JSONArray part_list = missionData.getJSONArray("part_list");
                for (int k = 0; k < part_list.size(); k++) {
                    JSONObject partData = part_list.getJSONObject(k);
                    String partCode = partData.getString("part_code");
                    String qr_code = partData.getString("qr_code");
                    int part_num = partData.getInteger("part_num");
                    for (int l = k + 1; l < part_list.size(); l++) {
                        JSONObject jsonObject = part_list.getJSONObject(l);
                        String part_code = jsonObject.getString("part_code");
                        String qrCode = jsonObject.getString("qr_code");
                        int partNum = jsonObject.getInteger("part_num");
                        if (partCode.equals(part_code)) {
                            part_num += partNum;
                            qr_code += "," + qrCode;
                            part_list.remove(l);
                            l--;
                        }
                    }

                    //A.声明Map<String,Object> partMap = new LinkedHashMap<String,Object>()。
                    Map<String, Object> partMap = new LinkedHashMap<String, Object>();
                    //B.给partMap添加key为part_no，值为当前工件索引值+1。
                    partMap.put("part_no", k + 1);
                    //C.给partMap添加key为part_model_num，值为当前工件part_no值。
                    partMap.put("part_model_num", partData.get("part_no"));
                    //D.给partMap添加key为part_model，值为当前工件part_code值。
                    partMap.put("part_model", partData.get("part_code"));
                    //E.给partMap添加key为size_type，值为当前工件size_type值。
                    partMap.put("size_type", partData.get("size_type"));
                    //F.给partMap添加key为part_num，值为当前工件part_num值。
                    partMap.put("part_num", part_num);
                    //G.给partMap添加key为part_weight，值为当前工件part_weight值。
                    partMap.put("part_weight", partData.get("part_weight"));
                    //H.给partMap添加key为graph_code_content，值为当前工件qr_code值。
                    partMap.put("graph_code_content", qr_code);
                    partMap.put("plain_code_content", qr_code);
                    //I.给partMap添加key为part_url，值为当前工件part_path值。
                    partMap.put("part_url", partData.get("part_path"));
                    //J.给partMap添加key为process_route，值为当前工件craft_rounting值。
                    partMap.put("process_route", partData.get("craft_rounting"));
                    //K.给partMap添加key为is_auto_sorting，
                    // 值为入参is_pk为0（是坡口）并且pk_type为0值为0（不自动分拣），否则值为1（自动分拣）。
                    int is_pk = partData.getIntValue("is_pk");
                    int pk_type = partData.getIntValue("pk_type");
                    if (is_pk == 0 && pk_type == 0) {
                        partMap.put("is_auto_sorting", 0);
                    } else {
                        partMap.put("is_auto_sorting", 1);
                    }
                    //K.组织其他扩展字段属性。声明其他属性对象。JSONObject other = new JSONObject()。2023年11月6日16:02:45
                    JSONObject others = new JSONObject();
                    //给other添加key为“是否坡口”，如果is_pk为0，值为“是”，否则为“否”。
                    if (is_pk == 0) {
                        others.put("是否坡口", "是");
                    } else {
                        others.put("是否坡口", "否");
                    }
                    //给other添加key为“坡口类型”，如果pk_type为0，值为“正向”，否则为“反向”。
                    if (pk_type == 0) {
                        others.put("坡口类型", "正向");
                    } else {
                        others.put("坡口类型", "反向");
                    }
                    //给other添加key为“机型”，值为“m_type”的值。
                    others.put("机型", partData.getString("m_type"));
                    //L.给partMap添加key为other，值为other
                    partMap.put("others", others);
                    //M.将partMap加入到partList列表中。
                    partList.add(partMap);
                }
                //⑫　给taskMap添加key为parts，值为partList。
                taskMap.put("parts", partList);
                taskList.add(taskMap);
            }
            //(9)给requestMap添加key为tasks，值为入参data中的taskList。
            requestMap.put("tasks", taskList);
            //(10)requestObj添加key为request_data，值为requestMap。
            //(11)调用分拣系统核心的“下发任务接口”。
            String requestCode = data.getRequest_code();
            if (StringUtils.isEmpty(requestCode)) {
                requestCode = UUIDGenerator.getUUID();
            }
            sanyRequestBody.setRequest_code(requestCode);
            sanyRequestBody.setRequest_time(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            sanyRequestBody.setRequest_name("下发任务");
            sanyRequestBody.setRequest_data(requestMap);
            sanyRequestBody.setResend_status(1);

            iicpResponseBody = receiveTaskController.autoReceiveTask(sanyRequestBody);
            String toString = iicpResponseBody.getResponse_data().toString();
            replaceResult(iicpResponseBody);//转换异常码
            String replace = replace(toString, 0);
            iicpResponseBody.setResponse_data(replace);
            String result = iicpResponseBody.getResponse_result();
            if ("0".equals(result)) {
                logMsg += "从中控子系统成功接收【套料图信息】";
                log.info(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
            } else {
                logMsg += iicpResponseBody.getResponse_data().toString();
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从中控系统接收【套料图信息】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }

    }


    /**
     * 1.1.2.中控系统接收钢板排版图解析结果
     *
     * @param data
     * @return
     */
    @RequestMapping("/steelParseResult.do")
    @ResponseBody
    public IicpResponseBody steelParseResult(@RequestBody IicpRequestBody data) {
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());

        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String logMsg = "【转换】";
        String logStationNo = data.getStationNo1();
        if (StringUtils.isEmpty(logStationNo)) {
            logStationNo = "XTJK";
        }
        String task_no = "";
        String portUrl = paramsService.getExtendInterfaceUrl("1102");
        //太重原始报文数据
        try {
            JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
            task_no = StringUtils.getStringValue(request_data.get("task_no"));
            JSONObject requestDetailsJson = new JSONObject();
            requestDetailsJson.put("mission_no", task_no);
            requestDetailsJson.put("casing_model", request_data.get("casing_model"));
            int value = StringUtils.getIntegerValue(request_data.get("result"));
            if (value == 0 || value == 1) {
                value = 3;
            } else {
                value = 1;
            }
            requestDetailsJson.put("result", value);
            // requestDetailsJson.put("err_msg", request_data.get("err_msg"));
            requestDetailsJson.put("err_msg", value != 1 ? "解析成功" : request_data.get("err_msg"));
            requestDetailsJson.put("production_line", SysConfig.getString("production_line"));
            sanyRequestBody.setRequest_data(requestDetailsJson);
            keyFieldsMap.put("TASK_NO", request_data.get("task_no"));
            keyFieldsMap.put("CASING_MODEL", request_data.get("casing_model"));
            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
            keyFieldsMap.put("ERROR", request_data.get("err_msg"));


            iicpResponseBody = casingService.sendMESReportPost(portUrl, sanyRequestBody, "1102");
            //打印日志----start
            String result = iicpResponseBody.getResponse_result();

            if ("0".equals(result)) {
                logMsg += "向中控子系统成功发送【套料图解析结果】";
                casingService.writeLogInfo(logMsg,logStationNo,JSON.toJSONString(sanyRequestBody),iicpResponseBody,keyFieldsMap,0,100L);
//                log.info(logService.formatMap(logMsg, logStationNo,
//                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            } else {
                logMsg += "向中控子系统发送【套料图解析结果】通信失败";
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
//                log.error(logService.formatMap(logMsg, logStationNo,
//                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                casingService.writeLogInfo(logMsg,logStationNo,JSON.toJSONString(sanyRequestBody),iicpResponseBody,keyFieldsMap,2,100L);
                /*String sql = "select 1 from send_failure_messages where interface_id = '1102' and need_send = 1 and business_key ='"+task_no+"'";
                List<Map<String, Object>> mapList =  casingService.findListBySql(sql, null);
                if(mapList.isEmpty()) {
                    //发送失败插入发送失败报文记录表
                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                    sendFailureMessages.setSend_to_system(11);
                    sendFailureMessages.setInterface_id("1102");
                    sendFailureMessages.setBusiness_key(task_no);
                    sendFailureMessages.setTrigger_interface_id("");
                    sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                    sendFailureMessages.setPending_url(portUrl);
                    sendFailureMessages.setNeed_send(1);
                    sendFailureMessages.setLast_sent_time(new Date());
                    sendFailureMessages.setStation_no1(logStationNo);
                    keyFieldsMap.remove("ERROR");
                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                    sendFailureMessagesService.save(sendFailureMessages);
                }*/
            }
            //打印日志----end
            replaceResult(iicpResponseBody);//转换异常码
            String replace = replace(iicpResponseBody.getResponse_data().toString(), 1);
            iicpResponseBody.setResponse_data(replace);

        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从内核系统接收【反馈任务解析结果】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
            casingService.writeLogInfo(logMsg,logStationNo,JSON.toJSONString(sanyRequestBody),iicpResponseBody,keyFieldsMap,2,100L,e);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.3.分拣系统接收钢板到达钢板规整工位
     *
     * @param data
     * @return
     */
    @RequestMapping("/steelArriveRegularStation.do")
    @ResponseBody
    public IicpResponseBody steelArriveRegularStation(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/steelArriveRegularStation.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());
        sanyRequestBody.setResend_status(1);

        String logStationNo = "GBYCL";
        String logMsg = "【转换】";
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        iicpResponseBody.setRequest_code(data.getRequest_code());
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //太重原始报文数据
        try {
            String dataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            String requestDataStr = JSON.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            JSONObject request_data = JSON.parseObject(requestDataStr);

            //数据验证----start
            String mission_no = StringUtils.getStringValue(request_data.getString("mission_no"));//任务编号
            String casing_model = StringUtils.getStringValue(request_data.getString("casing_model"));//套料图型号
            String station_no = request_data.getString("station_no");//规整工位号
            String is_manual_sort = request_data.getString("is_manual_sort");//是否存在人工分拣（0：没有被人工分拣，1：被人工分拣部分）

            keyFieldsMap = LogUtil.createSteelArriveRegularStationKeyFieldsMap(mission_no, casing_model, station_no, StringUtils.getIntegerValue(is_manual_sort));
            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
            Tasks sanyMission = null;
            if (StringUtils.isEmpty(mission_no)) {
                logMsg += "从中控子系统接收【到达钢板规整工位信息】任务编号（mission_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo,
                        dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty),
                        keyFieldsMap));
                return iicpResponseBody;
            } else {

                if (StringUtils.isEmpty(is_manual_sort)) {
                    logMsg += "从中控子系统接收【到达钢板规整工位信息】是否存在人工分拣（is_manual_sort）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                sanyMission = receiveTaskService.findByField("task_no", mission_no);
                if (sanyMission == null) {
                    logMsg += "从中控子系统接收【到达钢板规整工位信息】任务编号（mission_no）不存在";
                    iicpResponseBody.setResponse_result(20);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                int mission_status = sanyMission.getTask_status();
                if (1 == mission_status) {
                    logMsg += "从中控子系统接收【到达钢板规整工位信息】任务编号（mission_no）正在分拣";
                    iicpResponseBody.setResponse_result(21);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                if (-1 != mission_status && mission_status != 2) {
                    logMsg += "从中控子系统接收【到达钢板规整工位信息】任务编号（mission_no）已到达钢板规整工位";
                    iicpResponseBody.setResponse_result(22);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
            }

            if (StringUtils.isEmpty(station_no)) {
                logMsg += "从中控子系统接收【到达钢板规整工位信息】钢板工位号（station_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                return iicpResponseBody;
            } else {
                Station station = stationService.getStationByNo(station_no);
                if (station != null) {
                    int stationType = station.getStationTypeL1();
                    if (Global.stationType_1701 != stationType) {
                        logMsg += "从中控子系统接收【到达钢板规整工位信息】钢板工位号（station_no）不是规整工位";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        return iicpResponseBody;
                    }
                }
            }
            if (StringUtils.isEmpty(casing_model)) {
                logMsg += "从中控子系统接收【到达钢板规整工位信息】套料图型号（casing_model）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                return iicpResponseBody;
            } else {
                Casings casings = casingService.findByField("casing_model", casing_model);
                if (casings == null) {
                    logMsg += "从中控子系统接收【到达钢板规整工位信息】套料图型号（casing_model）不存在";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
                int status = casings.getStatus();
                int missionStatus = sanyMission.getStatus();
                // if (status ==0||status==-1||status==1) {
                if (status == 0 || status == -1 || missionStatus == 0 || missionStatus == -1) {
                    logMsg += "从中控子系统接收【到达钢板规整工位信息】套料图型号（casing_model）正在解析，不能下发任务";
                    iicpResponseBody.setResponse_result(23);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }

                if (!sanyMission.getCasing_model().equals(casing_model)) {
                    logMsg += "从中控子系统接收【到达钢板规整工位信息】任务编号（mission_no）与钢板型号（casing_model）不匹配";
                    iicpResponseBody.setResponse_result(24);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    return iicpResponseBody;
                }
            }
            if (StringUtils.isEmpty(is_manual_sort)) {
                logMsg += "从中控子系统接收【到达钢板规整工位信息】是否存在人工分拣（is_manual_sort）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                return iicpResponseBody;
            }
            //数据验证----end

            JSONObject requestDetailsJson = new JSONObject();
            String missionNo = StringUtils.getStringValue(request_data.get("mission_no"));
            requestDetailsJson.put("task_no", request_data.get("mission_no"));
            requestDetailsJson.put("casing_model", request_data.get("casing_model"));
            requestDetailsJson.put("exist_manual_sort", request_data.get("is_manual_sort"));
            sanyRequestBody.setRequest_data(requestDetailsJson);
            //转换后处理
            //(1)获取“是否在自动分拣前有其他系统的人工分拣”属性。
            String exist_manual_sort = requestDetailsJson.getString("exist_manual_sort");
            //(2)获取已人工分拣列表。如果上一步获取的属性值为1（有），
            // 则调用《中控接收分拣系统获取已人工分拣列表》接口获取已人工分拣列表
            // 。如果上一步获取的属性值为0（没有），则结束处理。
            JSONArray part_list = null;
            if ("1".equals(exist_manual_sort)) {
                String url = casingService.getInterfaceUrl("1124");
              /*  if ("1".equals(StringUtils.getStringValue(redisService.get(Global.redis_params_ccs + "production_environment")))) {
                    url = "http://" + CcsParamManage.getCcsServerIp().get(3) + ":" + CcsParamManage.getCcsServerPort().get(3)
                            + "/qgzk/hg-api/qgzk/sorting/sortList" + "" +
                            "?access_token=eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJhcHBpZCI6IkxOMjAyMTEyMDcwMDAwMDMiLCJzZWNyZXQiOiJkY2MxZDAxOGVhYmU0ODMxYjJkNmJjYzQwYTMyYTE5YSIsImlhdCI6MTYzODg2NzU1MywidGltZXN0YW1wIjoiMTYzODg2NzU1MzgyMSJ9.6XxiWsC-9_83cn6QScnAjabkWczh-CpXXq7eEcaSACQ";
                } else {
                    url = "http://127.0.0.1/simulation/simulationSortedPartList.do";

                }*/
                IicpRequestBody requestBody = new IicpRequestBody();
                requestBody.setRequest_code(data.getRequest_code());
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("mission_no", request_data.get("mission_no"));
                requestBody.setRequest_data(linkedHashMap);
                requestBody.setRequest_name(data.getRequest_name());
                requestBody.setRequest_time(data.getRequest_time());
                LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
                logMap.put("url", url);
                iicpResponseBody = casingService.sendMESReportPost(url, requestBody, "1124");

                if (iicpResponseBody.getResponse_result().equals("0")) {
                    Object response_data = iicpResponseBody.getResponse_data();
                    JSONObject jsonObject = JSONObject.parseObject(response_data.toString());
                    part_list = jsonObject.getJSONArray("part_list");
                    if (part_list != null && part_list.size() > 0) {
                        log.info(logService.formatMap("向中控子系统成功发送【获取人工分拣列表信号】", logStationNo,
                                JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), logMap));
                    } else {
                        logMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,url));
                        log.info(logService.formatMap("向中控子系统成功发送【获取人工分拣列表信号】列表为空", logStationNo,
                                JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + ("404".equals(iicpResponseBody.getResponse_result())?iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), logMap));
                    }

                } else {
                    log.error(logService.formatMap("向中控子系统发送【获取人工分拣列表信号】通信失败", logStationNo,
                            JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue) + JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), logMap));
                }
            }
            //(3)设置“生产任务子表”中的“是否自动分拣工件”属性。如果上一步获取的已人工分拣列表不为空，则按以下逻辑处理：
            if (part_list != null) {
                List<TaskParts> taskParts = receiveTaskPartsService.findByTaskId(missionNo);
                //①　获取“生产任务子表”中的工件列表。根据入参任务编号从“生产任务子表”查询获取工件列表。
                //②　遍历“生产任务子表”中的工件列表。
                //修改“生产任务子表”的“是否自动分拣工件”字段。
                // 将第（2）步获取的已人工分拣类别中存在的工件，“是否自动分拣工件”设置为“0（手动分拣）”。
                for (TaskParts parts : taskParts) {
                    for (int i = 0; i < part_list.size(); i++) {
                        JSONObject jsonObject = part_list.getJSONObject(i);
                        String part_model = jsonObject.getString("part_code");
                        if (parts.getPart_model().equals(part_model)) {
                            parts.setAuto_sorting(0);
                        }
                    }

                    receiveTaskPartsService.save(parts);
                }

            }
            iicpResponseBody = notifySteelArriveCacheStationController.notifySteelArriveCacheStation(sanyRequestBody);
            String str = iicpResponseBody.getResponse_data().toString();
            replaceResult(iicpResponseBody);//转换异常码
            String replace = replace(str, 0);
            iicpResponseBody.setResponse_data(replace);
            String result = iicpResponseBody.getResponse_result();
            if ("0".equals(result)) {
                logMsg += "从中控子系统成功接收【到达钢板规整工位信息】";
                iicpResponseBody.setResponse_result(0);
                iicpResponseBody.setResponse_data(logMsg);
              /*  log.info(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));*/
                paramsService.writeLogInfo(logMsg,logStationNo,dataStr, JSON.toJSONString(iicpResponseBody),keyFieldsMap,0,100L);
            } else {
                logMsg += iicpResponseBody.getResponse_data().toString();
               /* log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));*/
                paramsService.writeLogInfo(logMsg,logStationNo,dataStr, JSON.toJSONString(iicpResponseBody),keyFieldsMap,2,100L);
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从中控子系统接收【钢板到达钢板规整工位】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }

    }

    /**
     * 1.1.4.分拣系统接收分拣工位开始分拣
     *
     * @param data
     * @return
     */
    @RequestMapping("/startSteelSort.do")
    @ResponseBody
    public IicpResponseBody startSteelSort(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/startSteelSort.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());
        sanyRequestBody.setResend_status(1);
        JSONObject requestDetailsJson = new JSONObject();
        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(dateFormat.format(new Date()));
        iicpResponseBody.setRequest_code(data.getRequest_code());
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //太重原始报文数据
        try {
            String dataStr = JSONObject.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            String requestDataStr = JSONObject.toJSONString(data.getRequest_data(), SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            JSONObject request_data = JSON.parseObject(requestDataStr);

            requestDetailsJson.put("task_no", request_data.get("mission_no"));
            requestDetailsJson.put("casing_model", request_data.get("casing_model"));
            String station_no = request_data.getString("station_no");
            requestDetailsJson.put("station_no", station_no);

            //数据验证----start
            //任务号(唯一)
            String mission_no = request_data.getString("mission_no");
            //套料图型号
            String casing_model = request_data.getString("casing_model");

            //任务类型，固定值：1打码，2分拣mission_type
            String mission_type = request_data.getString("mission_type");

            //默认机器人分拣工位

            keyFieldsMap = LogUtil.getJQRFJKeyFieldsMap();
            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
            keyFieldsMap.put("TASK_NO", mission_no);
            if (StringUtils.isNotEmpty(station_no)) {
                Station secondLayerStation = stationService.getStationByNo(station_no);
                if (secondLayerStation != null) {
                    keyFieldsMap.put("STATION_NO2", secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName());
                }
            }
            keyFieldsMap.put("CASING_MODEL", casing_model);
            //验证“钢板工位号”是否为空。如果为空，则提示“从中控子系统【接收分拣任务开始信号】钢板工位号（station_no）不能为空”。
            if (StringUtils.isEmpty(station_no)) {
                logMsg += "从中控子系统接收【分拣任务开始信号】钢板工位号（station_no）不能为空";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

            //获取分拣工位信息
            Station sanyStations = null;
            if (StringUtils.isNotEmpty(station_no)) {
                sanyStations = receiveTaskService.getStationByNo(station_no);
            }
            //验证“钢板工位号”是否存在。根据“钢板工位号”从“工位表表”中工位，
            // 如果工位不存在，则提示“从中控子系统【接收分拣任务开始信号】钢板工位号（station_no）不存在”。
            if (sanyStations == null) {
                logMsg += "从中控子系统接收【分拣任务开始信号】钢板工位号（station_no）不存在";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            logStationNo = sanyStations.getStationNoL1();

            //验证“任务编号”是否为空。如果为空，则提示“从中控子系统【接收分拣任务开始信号】任务编号（mission_no）不能为空”。
            if (StringUtils.isEmpty(mission_no)) {
                logMsg += "从中控子系统接收【分拣任务开始信号】任务编号（mission_no）不能为空";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            Tasks task = receiveTaskService.findByStationNoAndStatus(sanyStations.getStationNo(), 1);
            if (task != null) {
                logMsg += "从中控子系统接收【分拣任务开始信号】当前工位已经存在正在进行的任务";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(30);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            //验证“套料图型号”是否为空。如果为空，则提示“从中控子系统【接收分拣任务开始信号】套料图型号（casing_model）不能为空”。
            if (StringUtils.isEmpty(casing_model)) {
                logMsg += "从中控子系统接收【分拣任务开始信号】套料图型号（casing_model）不能为空";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            //验证“任务类型”是否为空
            if (StringUtils.isEmpty(mission_type)) {
                logMsg += "从中控子系统接收【分拣任务开始信号】任务类型（mission_type）不能为空";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

            //验证“任务编号”是否存在。根据“任务编号”从“生产任务表”中查询任务，如果任务不存在，
            // 则提示“从中控子系统【接收分拣任务开始信号】任务编号（mission_no）不存在”。
            Tasks sanyMission = receiveTaskService.findByField("task_no", mission_no);
            if (sanyMission == null) {
                logMsg += "从中控子系统接收【分拣任务开始信号】任务编号（mission_no）不存在";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            Integer mission_status = sanyMission.getTask_status();

            if (mission_status == 1) {
                if (sanyStations.getIsRobotLineType()) {
                    logMsg += "从中控子系统接收【分拣任务开始信号】任务编号（mission_no）正在机器人分拣";
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(32);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                } else {
                    logMsg += "从中控子系统接收【分拣任务开始信号】任务编号（mission_no）正在桁架分拣";
                    iicpResponseBody.setResponse_data(logMsg);
                    iicpResponseBody.setResponse_result(33);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                }
            }

            if (mission_status == -1) {
                logMsg += "从中控子系统接收【分拣任务开始信号】任务编号（mission_no）未到达钢板规整工位";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(31);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

            String model = sanyMission.getCasing_model();
            if (!casing_model.equals(model)) {
                logMsg += "从中控子系统接收【分拣任务开始信号】任务编号（mission_no）与套料图型号（casing_model）不匹配";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(34);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

            if ("2".equals(mission_type) && !sanyStations.getIsSortingType()) {
                logMsg += "从中控子系统【接收分拣任务开始信号】钢板工位号（station_no）不是分拣工位";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

            if ("1".equals(mission_type) && !sanyStations.getIsCodingType()) {
                logMsg += "从中控子系统【接收分拣任务开始信号】钢板工位号（station_no）不是打码工位";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(1);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }

            // (6) 验证“套料图型号”是否存在。根据“套料图型号”调用图纸解析核心模块中的“获取套料图详细信息”接口，
            // 如果接口返回空，则提示“从中控子系统【接收分拣任务开始信号】套料图型号（casing_model）不存在”。
            // 如果接口返回的（解析状态）不等于2，则提示“从中控子系统【接收分拣任务开始信号】套料图型号（casing_model）正在解析或解析失败，不能下发任务”。
            Casings casings = casingService.findByField("casing_model", casing_model);
            if (casings == null) {
                logMsg += "从中控子系统接收【分拣任务开始信号】套料图型号（casing_model）不存在";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(35);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            int casingStatus = casings.getStatus();
            if (-1 == casingStatus || 0 == casingStatus) {
                logMsg += "从中控子系统接收【分拣任务开始信号】套料图型号（casing_model）正在解析，不能下发任务";
                iicpResponseBody.setResponse_data(logMsg);
                iicpResponseBody.setResponse_result(36);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
            //数据验证----end
            sanyRequestBody.setRequest_data(requestDetailsJson);

            //①　获取入参中“任务号”。
            //②　根据入参中“分拣工位号”调用“调取缓存数据通用方法”中getStationByNo方法，获取二级工位实体。
            //③　如果上面获取的二级工位实体中一级工位类型不为“1101（机器人分拣到运动传送带）”或者“前一个二级工位编号”不为空，
            // 则直接调用核心“接收钢板就位”接口，结束逻辑。

            //④　一级工位类型为“1101（机器人分拣到运动传送带）”的第一次二级停靠位进行以下处理：
            //调用“项目模块设计说明书”中“呼叫空托盘”接口。
            //从redis缓存中“iicpWeb:robotSortingStation:plcCountTaskNumber”获取“分拣系统接收中控系统计数信号”可就位任务编号。
            // 如果可就位任务编号不存在，将本接口入参任务编号、套料图型号、分拣工位号、
            // 任务类型存入redis缓存“iicpWeb:robotSortingStation:readyTaskInfo”即将就位任务信息中，
            // 结束逻辑。
            //如果可就位任务编号存在，
            // 从本接口入参中获取“任务编号”。
            // 如果可就位任务编号与入参“任务编号”相同，调用核心“接收钢板就位”接口。
            // 如果不相同，将本接口入参存入redis缓存“iicpWeb:robotSortingStation:readyTaskInfo”即将就位任务信息中，结束逻辑。
            String value = requestDetailsJson.getString("station_no");
            if (!StringUtils.isEmpty(value)) {
                Station stationByNo = casingService.getStationByNo(value);
                if (stationByNo != null) {
                    logStationNo = stationByNo.getStationNoL1();
                    String previousStationNoL2 = stationByNo.getPreviousStationNoL2();
                    if (stationByNo.getStationTypeL1() != Global.stationType_1101 || !StringUtils.isEmpty(previousStationNoL2)) {
                        iicpResponseBody = startSortTaskController.startSortTask(sanyRequestBody);
                        String str = iicpResponseBody.getResponse_data().toString();
                        replaceResult(iicpResponseBody);//转换异常码
                        String replace = replace(str, 0);
                        iicpResponseBody.setResponse_data(replace);
                        if ("从中控子系统【接收分拣任务开始信号】调用分拣完成报工接口".equals(str)) {
                            iicpResponseBody.setResponse_result(38);
                            logMsg += "从中控子系统成功接收【分拣任务开始信号】没有需要在此工位进行分拣的工件";
                            log.info(logService.formatMap(logMsg, logStationNo,
                                    JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                        } else {
                            String result = iicpResponseBody.getResponse_result();
                            if ("0".equals(result)) {
                                logMsg += "从中控子系统成功接收【分拣任务开始信号】";
                                iicpResponseBody.setResponse_result(0);
                                iicpResponseBody.setResponse_data(logMsg);
                                log.info(logService.formatMap(logMsg, logStationNo, dataStr +
                                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                            } else {
                                logMsg += iicpResponseBody.getResponse_data().toString();
                                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                            }
                        }
                        return iicpResponseBody;
                    } else {
                        new Thread(() -> {
                            //呼叫空托盘
                            changePalletService.changePalletReport(null,"1");
                        }).start();

                        mission_no = StringUtils.getStringValue(redisService.get("iicpWeb:robotSortingStation:plcCountTaskNumber"));
                        iicpResponseBody = new IicpResponseBody();
                        if (StringUtils.isEmpty(mission_no)) {
                            redisService.set("iicpWeb:robotSortingStation:readyTaskInfo", JSON.toJSONString(data.getRequest_data()));
                        } else {
                            if (requestDetailsJson.getString("task_no").equals(mission_no)) {
                                iicpResponseBody = startSortTaskController.startSortTask(sanyRequestBody);

                                String str = iicpResponseBody.getResponse_data().toString();
                                replaceResult(iicpResponseBody);//转换异常码
                                String replace = replace(str, 0);
                                iicpResponseBody.setResponse_data(replace);
                                if ("从中控子系统【接收分拣任务开始信号】调用分拣完成报工接口".equals(str)) {
                                    iicpResponseBody.setResponse_result(38);
                                    logMsg += "从中控子系统成功接收【分拣任务开始信号】没有需要在此工位进行分拣的工件";
                                    log.info(logService.formatMap(logMsg, logStationNo,
                                            JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                                } else {
                                    String result = iicpResponseBody.getResponse_result();
                                    if ("0".equals(result)) {
                                        logMsg += "从中控子系统成功接收【分拣任务开始信号】";
                                        iicpResponseBody.setResponse_result(0);
                                        iicpResponseBody.setResponse_data(logMsg);
                                        log.info(logService.formatMap(logMsg, logStationNo, dataStr +
                                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                                        SerializerFeature.QuoteFieldNames), keyFieldsMap));
                                    } else {
                                        logMsg += iicpResponseBody.getResponse_data().toString();
                                        log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                                        SerializerFeature.QuoteFieldNames), keyFieldsMap));
                                    }
                                }
                                return iicpResponseBody;
                            } else {
                                redisService.set("iicpWeb:robotSortingStation:readyTaskInfo", JSON.toJSONString(data.getRequest_data()));
                            }
                        }
                        iicpResponseBody.setResponse_result(37);
                        iicpResponseBody.setResponse_data("从中控子系统成功接收【分拣任务开始信号】需等待计数信号开始");
                        iicpResponseBody.setResponse_time(DateUtils.getDate2());
                        logMsg += "从中控子系统成功接收【分拣任务开始信号】需等待计数信号开始";
                        log.info(logService.formatMap(logMsg, logStationNo,
                                JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                        return iicpResponseBody;
                    }
                } else {
                    iicpResponseBody = new IicpResponseBody();
                    iicpResponseBody.setRequest_code(data.getRequest_code());
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data("工位不存在");
                    iicpResponseBody.setResponse_time(DateUtils.getDate2());
                    logMsg += "从中控子系统接收【分拣任务开始信号】工位号（station_no）不存在";
                    log.error(logService.formatMap(logMsg, logStationNo,
                            JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                }

            } else {
                iicpResponseBody = new IicpResponseBody();
                iicpResponseBody.setRequest_code(data.getRequest_code());
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data("工位不能为空");
                iicpResponseBody.setResponse_time(DateUtils.getDate2());
                logMsg += "从中控子系统接收【分拣任务开始信号】工位号（station_no）不能为空";
                log.error(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                return iicpResponseBody;
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从中控子系统接收【分拣任务开始信号】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * TODO 1.1.5中控接收分拣系统获取已人工分拣列表 不需要写方法，直接调用中控的url地址即可
     */


    /**
     * 1.1.6.中控系统接收分拣工位分拣完成
     *
     * @param data
     * @return
     */
    @RequestMapping("/sortingCompleted.do")
    @ResponseBody
    public IicpResponseBody sortingCompleted(@RequestBody IicpRequestBody data) {
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());

        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        IicpResponseBody iicpResponseBody = new IicpResponseBody();

        //太重原始报文数据
        //production_line	String		产线代码
        //device_code	String		设备编码(固定值，客户提供)
        //mission_no	String		任务编号
        //plate_no	String	Y	钢板编号，每张钢板的唯一编号
        //station_no	String		分拣工位号
        //casing_model	String		套料图型号
        //steel_part_type	Int	Y	钢板分拣类型，2小件、34中大件
        //total	Int	Y	当前钢板工位的需分拣工件总数量
        //success	Int	Y	成功分拣数量
        //end_form	Int	Y	结束方式。1正常结束，2 强制结束
        //start_time	Datetime		分拣开始时间
        //end_time	Datetime		分拣结束时间
        //part_list	Array		工件列表
        //	part_code	String		物料编码
        //	craft_rounting	String		工艺路线编码
        //	part_model	String		工件型号
        //	part_start_time	Datetime		分拣开始时间
        //	part_end_time	Datatime		分拣结束时间
        //	part_sort_result	int	Y	分拣结果。
        //1 成功
        //2 失败（视觉反馈的非成功的工件）
        //3强制结束
        String taskNo = "";
        String casing_model = "";
        try {
            //task_no	String		任务编号
            //casing_model	String		套料图型号
            //station_no	String		分拣工位号（停靠位）
            //total_qty	Int	Y	当前钢板工位的需分拣工件总数量
            //success_qty	Int	Y	成功分拣数量
            //end_form	Int	Y	结束方式。1正常结束，2 强制结束
            //start_time	Datetime		分拣开始时间
            //end_time	Datetime		分拣结束时间
            //parts	Array		工件列表
            //	part_model	String		工件型号（物料编码）
            //	graph_code_content	String	Y	图形码内容(例如二维码打码内容)
            //	plain_code_content	String	Y	明码内容
            //	part_start_time	Datetime		分拣开始时间
            //	part_end_time	Datatime		分拣结束时间
            //	process_route	String		工艺路线编码
            //	part_sort_result	int	Y	分拣结果。
            //1 成功
            //2 失败（视觉反馈的非成功的工件）
            //3强制结束
            JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
            JSONObject requestDetailsJson = new JSONObject();
            taskNo = request_data.getString("task_no");
            String stationNo = request_data.getString("station_no");

            //开始验证302工位反馈时303是否无任务
            Station stationByNo = stationService.getStationByNo(stationNo);
            logStationNo = stationByNo.getStationNoL1();
            boolean isTrussSorting1Type = stationByNo.getIsTrussSorting1Type();

            boolean isTrussSorting2Type = stationByNo.getIsTrussSorting2Type();
            String trussSorting2StationNoL2 = stationByNo.getTrussSorting2StationNoL2();
            boolean flag = redisService.hasKey(Global.redis_existException2);
            if (flag) {
                Tasks task = null;
                if (isTrussSorting1Type) {
                    task = receiveTaskService.findByStationNoAndStatus(trussSorting2StationNoL2, 1);
                }
                if (isTrussSorting2Type){
                    task = receiveTaskService.findByStationNoAndStatus(stationNo, 1);
                }
                if (null == task) {
                    flag = false;
                    redisService.del(Global.redis_existException2);
                }
            }

            if (isTrussSorting1Type && flag){
            // if (isTrussSorting1Type && redisService.hasKey(Global.redis_existException2)){
                String msg = "无法反馈工位分拣完成信号，需要等待桁架分拣二区任务完成";
                log.warn(logService.formatMap("【转换】"+msg, logStationNo, JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                iicpResponseBody.setResponse_data(msg);
                iicpResponseBody.setResponse_result(0);// 0成功  1 失败 2 等待桁架分拣二区任务完成
                return iicpResponseBody;
            }

            casing_model = request_data.getString("casing_model");
            Station station = stationService.getStationByNo(stationNo);
            int steel_part_type = 34;
            if (station.getIsRobotLineType()) {
                steel_part_type = 2;
            }
            requestDetailsJson.put("production_line", SysConfig.getString("production_line"));
            requestDetailsJson.put("device_code", SysConfig.getString("device_code"));
            requestDetailsJson.put("mission_no", request_data.get("task_no"));
            requestDetailsJson.put("plate_no", request_data.get("task_no"));
            requestDetailsJson.put("station_no", request_data.get("station_no"));
            requestDetailsJson.put("casing_model", request_data.get("casing_model"));
            requestDetailsJson.put("total", request_data.get("total_qty"));
            requestDetailsJson.put("steel_part_type", steel_part_type);
            requestDetailsJson.put("success", request_data.get("success_qty"));
            requestDetailsJson.put("end_form", request_data.get("end_form"));
            requestDetailsJson.put("start_time", request_data.get("start_time"));
            requestDetailsJson.put("end_time", request_data.get("end_time"));

            JSONArray parts = request_data.getJSONArray("parts");
            List<Map<String, Object>> partsList = new LinkedList<Map<String, Object>>();
            for (int i = 0; i < parts.size(); i++) {
                JSONObject partData = parts.getJSONObject(i);
                Map<String, Object> partMap = new LinkedHashMap<>();
                partMap.put("part_code", partData.get("part_model"));
                partMap.put("craft_rounting", partData.get("process_route"));
                partMap.put("part_model", partData.get("part_model"));
                partMap.put("part_start_time", partData.get("part_start_time"));
                partMap.put("part_end_time", partData.get("part_end_time"));
                partMap.put("part_sort_result", partData.get("part_sort_result"));
                partsList.add(partMap);
            }
            requestDetailsJson.put("part_list", partsList);
            sanyRequestBody.setRequest_data(requestDetailsJson);

            int end_type = request_data.getIntValue("end_form");
            logStationNo = station.getStationNoL1();

            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
            keyFieldsMap.put("STATION_NO2", station.getStationNo() + ", " + station.getStationShortName());
            keyFieldsMap.put("TASK_NO", taskNo);
            keyFieldsMap.put("CASING_MODEL", casing_model);
            keyFieldsMap.put("END_FORM", end_type == 1 ? "正常结束" : "强制结束");
            keyFieldsMap.put("ERROR", "");
            List<Station> stations = stationService.cloudStations(null, stationNo,null, null);
            if (stations.isEmpty()) {
                keyFieldsMap.put("DETAIL", "当前钢板工位下的所有机器人/桁架工位全部禁用");
            }

            String portUrl = paramsService.getExtendInterfaceUrl("1105");

            iicpResponseBody = casingService.sendMESReportPost(portUrl, sanyRequestBody, "1105");
            //打印日志----start
            String result = iicpResponseBody.getResponse_result();

            if ("0".equals(result)) {
                logMsg += "向中控子系统成功发送【分拣完成信号】";
              /*  log.info(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/
                paramsService.writeLogInfo(logMsg,logStationNo,JSON.toJSONString(sanyRequestBody), JSON.toJSONString(iicpResponseBody),keyFieldsMap,0,100L);

            } else {
                logMsg += "向中控子系统发送【分拣完成信号】通信失败";
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                /*log.error(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/
                paramsService.writeLogInfo(logMsg,logStationNo,JSON.toJSONString(sanyRequestBody), ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)),keyFieldsMap,2,100L);
            }
            //打印日志----end

            replaceResult(iicpResponseBody);//转换异常码
            String replace = replace(iicpResponseBody.getResponse_data().toString(), 1);
            iicpResponseBody.setResponse_data(replace);

//            //调用已使用打码内容----start
//            List<Map<String, Object>> useCodeContent = receiveTaskService.findUseCodeContent(taskNo);
//            SimpleDateFormat sdf = new SimpleDateFormat();
//            SanyRequestBody sanyRequestBodyForCode = new SanyRequestBody();
//            String request_code = UUIDGenerator.getUUID();
//            sanyRequestBodyForCode.setRequest_code(request_code);
//            sanyRequestBodyForCode.setRequest_name("向中控反馈已使用打码内容");
//            sanyRequestBodyForCode.setRequest_time(sdf.format(new Date()));
//            Map<String, Object> dataMap = new HashMap<>();
//            dataMap.put("task_no", taskNo);
//            dataMap.put("casing_model", casing_model);
//            dataMap.put("code_contents", useCodeContent);
//            sanyRequestBody.setRequest_data(dataMap);
//
//            reportUsedCodingContent(sanyRequestBody);
//            //调用已使用打码内容----end

        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从内核系统接收【反馈工位分拣完成】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.7.分拣系统接收桁架分拣工位虚拟托盘就绪
     *
     * @param data
     * @return
     */
    @RequestMapping("/conveyorIsReady.do")
    @ResponseBody
    public IicpResponseBody conveyorIsReady(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/conveyorIsReady.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());
        sanyRequestBody.setResend_status(1);

        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_result(0);
        iicpResponseBody.setResponse_data("从中控子系统成功接收【桁架分拣工位虚拟托盘就绪】");

        //太重原始报文数据
        try {
            String dataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            //数据验证----start
           /* List<Station> station1List = stationService.cloudStations(1,null,1);
            for(Station s : station1List){
                if(Global.stationType_1201 == s.getStationType()){
                    logStationNo = s.getStationNo();
                    break;
                }
            }*/

            String requestDataStr = JSONObject.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            JSONObject jsonObjectBody = JSON.parseObject(dataStr);
            JSONArray jsonArray = jsonObjectBody.getJSONArray("request_data");
            String str = "";

            String production_line = SysConfig.getString("production_line");
            JSONObject stationByProductionLine = getStationByProductionLine(production_line);
            String pallet1 = stationByProductionLine.getString("pallet1");
            String pallet2 = stationByProductionLine.getString("pallet2");
            String L1 = stationByProductionLine.getString("L1");
            String L2 = stationByProductionLine.getString("L2");

            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
            Integer pallet_size_type = null;
            if (jsonArray==null||jsonArray.size()==0){
                logMsg += "从中控子系统接收【虚拟托盘就绪信号】request_data不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return iicpResponseBody;
            }
            for (int i = 0; i < jsonArray.size(); i++) {
                JSONObject jsonObject = JSON.parseObject(jsonArray.get(i).toString());
                String chain_station_no = StringUtils.getStringValue(jsonObject.getString("chain_station_no"));//任务编号

                keyFieldsMap.put("CHAIN_STATION_NO", chain_station_no);
                if (L1.equals(chain_station_no) || L2.equals(chain_station_no)) {
                    String pallet = L1.equals(chain_station_no) ? pallet1 : pallet2;
                    List<String> stationNo3List = new ArrayList<>();
                    List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", pallet);
                    if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
                        for (StationPalletRelation spr : stationPalletRelationList) {
                            String thirdLayerStationNo = spr.getStationId();
                            if (StringUtils.isNotEmpty(thirdLayerStationNo)) {
                                Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                                if (thirdLayerStation != null) {
                                    logStationNo = thirdLayerStation.getStationNoL1();
                                    String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                                    stationNo3List.add(stationNo3ForKeyMap);
                                }
                            }
                        }
                    }

                    keyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
                }
                log.debug(logService.formatMap("太重接收虚拟托盘就绪----开始", logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                if (StringUtils.isEmpty(chain_station_no)) {
                    logMsg += "从中控子系统接收【虚拟托盘就绪信号】链板线编码（chain_station_no）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                    return iicpResponseBody;
                } else {
                    String pallet = L1.equals(chain_station_no) ? pallet1 : pallet2;
                    keyFieldsMap.put("DETAIL", getDetailStr(pallet));
                    if (chain_station_no.equals(L2)) {
                        PalletBasic sanyPalletDynamics = palletBasicService.findByField("pallet_position_id", pallet2);
                        if (sanyPalletDynamics != null && sanyPalletDynamics.getStatus() == 9) {
                            log.debug(logService.formatMap("太重接收虚拟托盘就绪----如果当前托盘就绪状态为9步进中，将就绪状态改为1已就绪直接退出当前逻辑", logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                            //如果当前托盘就绪状态为9步进中，将就绪状态改为1已就绪直接退出当前逻辑
                            sanyPalletDynamics.setStatus(1);
                            palletBasicService.save(sanyPalletDynamics);
                            iicpResponseBody.setResponse_result(40);
                            iicpResponseBody.setResponse_data("从中控子系统成功接收【虚拟托盘就绪信号】！");
                            logMsg += "从中控子系统成功接收【虚拟托盘就绪信号】";
                            log.info(logService.formatMap(logMsg, logStationNo,
                                    JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                            return iicpResponseBody;
                        }
                    }

                    if (!L1.equals(chain_station_no) && !L2.equals(chain_station_no) && !pallet1.equals(chain_station_no) && !pallet2.equals(chain_station_no)) {
                        logMsg += "从中控子系统接收【虚拟托盘就绪信号】链板线编码（chain_station_no）只能为" + L1 + "或" + L2;
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        return iicpResponseBody;
                    }

                    PalletPosition palletPosition = palletPositionService.findByID(pallet);
                    String tempPalletPosition = pallet;
                    if (palletPosition != null) {
                        tempPalletPosition += "," + palletPosition.getPallet_short_name();
                        pallet_size_type = Integer.valueOf(palletPosition.getPallet_type_id());
                    }
                    keyFieldsMap.put("PALLET_POSITION_NO", tempPalletPosition);
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet);
                    if (palletBasic != null) {
                        int palletStatus = palletBasic.getStatus();
                        if (1 == palletStatus || 2 == palletStatus || 4 == palletStatus || 5 == palletStatus || 6 == palletStatus) {
                            logMsg += "从中控子系统接收【虚拟托盘就绪信号】链板线编码（chain_station_no）已存在就绪托盘";
                            //log.error(logService.formatMap("从中控子系统接收【虚拟托盘就绪信号】链板线编码（chain_station_no）已存在就绪托盘", stationNo, datas, keyFieldsMap));
                            iicpResponseBody.setResponse_result(40);
                            iicpResponseBody.setResponse_data(logMsg);
                            log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                            return iicpResponseBody;
                        }
                    }
                    if (str.contains(chain_station_no)) {
                        logMsg += "从中控子系统接收【虚拟托盘就绪信号】链板线编码（chain_station_no）重复";
                        iicpResponseBody.setResponse_result(41);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        return iicpResponseBody;
                    }
                    str += chain_station_no + ",";
                }
                //数据验证----end

                String pallet_position_no = "";
                if (chain_station_no.lastIndexOf("1") != -1) {
                    pallet_position_no = SysConfig.getString("production_line") + "PV1";
                }
                if (chain_station_no.lastIndexOf("2") != -1) {
                    pallet_position_no = SysConfig.getString("production_line") + "PV2";
                }
                JSONObject jsonObject1 = new JSONObject();
                JSONArray pallets = new JSONArray();
                JSONObject jsonObject2 = new JSONObject();
                jsonObject2.put("pallet_position_no", pallet_position_no);
                String css_pallet_no = pallet_position_no + "_" + DateUtils.getCurrentYYYYMMDDHHMMSSSSS();
                keyFieldsMap.put("CCS_PALLET_NO", css_pallet_no);
                jsonObject2.put("pallet_no", css_pallet_no);
                jsonObject2.put("pallet_status", 0);
                jsonObject2.put("pallet_size_type", pallet_size_type);
                jsonObject2.put("pallet_usage", 0);
                jsonObject2.put("partlist", null);
                pallets.add(jsonObject2);
                jsonObject1.put("pallets", pallets);
                sanyRequestBody.setRequest_data(jsonObject1);
                log.debug(logService.formatMap("太重接收虚拟托盘就绪----调用空托盘就绪开始", logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                iicpResponseBody = palletReadyController.palletReady(sanyRequestBody);
                log.debug(logService.formatMap("太重接收虚拟托盘就绪----调用空托盘就绪结束", logStationNo, dataStr + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                replaceResult(iicpResponseBody);//转换异常码


                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
                if (palletBasic != null) {
                    keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
                }

                if (StringUtils.isNotEmpty(iicpResponseBody.getStationNo1())) {
                    logStationNo = iicpResponseBody.getStationNo1();
                }
                String result = iicpResponseBody.getResponse_result();
                // String responseDataStr = JSON.toJSONString(iicpResponseBody.getResponse_data());
                // JSONArray responseDataJsonArray = JSON.parseArray(responseDataStr);
                // JSONObject responseDataJsonObject = responseDataJsonArray.getJSONObject(0);
                iicpResponseBody.setResponse_data(iicpResponseBody.getResponse_data().toString().replace("\\",""));

                if ("0".equals(result)) {
                    keyFieldsMap.put("MODULE", "托盘记录");
                    logMsg += "从中控子系统成功接收【虚拟托盘就绪信号】";
                    log.info(logService.formatMap(logMsg, logStationNo,
                            JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                } else {
                    JSONArray returnPalletArray = new JSONArray();
                    JSONArray returnErrorPalletArray = JSON.parseArray((String) iicpResponseBody.getResponse_data());
                    for (int j = 0; j < returnErrorPalletArray.size(); j++) {
                        JSONObject returnErrorPallet = returnErrorPalletArray.getJSONObject(j);
                        JSONObject returnPallet = new JSONObject();
                        pallet_position_no = returnErrorPallet.getString("pallet_position_no");
                        chain_station_no = SysConfig.getString("production_line");
                        if (chain_station_no.lastIndexOf("1") != -1) {
                            chain_station_no += "L01";
                        } else if (chain_station_no.lastIndexOf("2") != -1) {
                            chain_station_no += "L0";
                        }
                        returnPallet.put("chain_station_no", chain_station_no);
                        String msg = returnErrorPallet.getString("msg");
                        String replace = replace(msg, 0);
                        returnPallet.put("msg", replace);
                        returnPalletArray.add(returnPallet);
                    }
                    iicpResponseBody.setResponse_data(JSON.toJSONString(returnPalletArray));
                    log.error(logService.formatMap("【转换】从中控子系统接收【虚拟托盘就绪信号】接收失败", logStationNo,
                            JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从中控子系统接收【虚拟托盘就绪信号】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
            log.error(logService.formatMap("【转换】从中控子系统接收【虚拟托盘就绪信号】异常", logStationNo,
                    JSON.toJSONString(data) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.8.中控系统接收桁架分拣工位虚拟托盘步进
     *
     * @param data
     * @return
     */
    @RequestMapping("/virtualTrayStep.do")
    @ResponseBody
    public IicpResponseBody virtualTrayStep(@RequestBody IicpRequestBody data) {
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;
        //String sendURL = "http://127.0.0.1/clearResendRecord.do?id="+ID;
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setCLEAR_URL(sendURL);
        // sanyRequestBody.setRequest_name(data.getRequest_name());
        sanyRequestBody.setRequest_name("中控系统接收桁架分拣工位虚拟托盘步进");

        String logMsg = "【转换】";
        String logStationNo = data.getStationNo1();
        if (StringUtils.isEmpty(logStationNo)) {
            logStationNo = "XTJK";
        }
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        //chain_station_no	String 		链板线编码，AL01、或AL02。
        //如果接收到AL01、AL02其中某一段链板线就位，则只对应的那一段链板线可用。
        //steel_station_no	String		分拣工位号
        //mission_no	String		任务号
        //casing_model	String		套料图型号
        //sort_batch_no	String		分拣批次号
        //sort_batch_sn	String		分拣批次顺序号
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        try {

            JSONArray requestDataArray = JSON.parseArray(JSON.toJSONString(data.getRequest_data()));
            JSONObject request_data = null;
            if (requestDataArray != null && requestDataArray.size() > 0) {
                request_data = requestDataArray.getJSONObject(0);
            }
            JSONArray requestDetailsJsonArray = new JSONArray();
            String sort_batch_nos = request_data.getString("sort_batch_nos");
            VirtualPallets virtualPallets = virtualPalletsService.findByID(sort_batch_nos);
            JSONObject requestDetailsJson = new JSONObject();
            Station stationByNo = stationService.getStationByNo(virtualPallets.getSort_station_no());
            String pallet_position_no = virtualPallets.getPallet_position_no();
            PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no);
            requestDetailsJson.put("steel_station_no", virtualPallets.getSort_station_no());
            requestDetailsJson.put("mission_no", virtualPallets.getTask_no());
            requestDetailsJson.put("casing_model", virtualPallets.getCasing_model());
            requestDetailsJson.put("sort_batch_no", sort_batch_nos);
            requestDetailsJson.put("sort_batch_sn", virtualPallets.getSort_number() + "");
            keyFieldsMap.put("module", "中控系统");
            keyFieldsMap.put("station_no2", stationByNo.getStationNo() + "," + stationByNo.getStationShortName());
            keyFieldsMap.put("virtual_steel_no", sort_batch_nos);
            keyFieldsMap.put("pallet_position_no", pallet_position_no + "," + palletPosition.getPallet_short_name());
            boolean isTrussSorting2Type = stationByNo.getIsTrussSorting2Type();
            boolean isTrussSorting1Type = stationByNo.getIsTrussSorting1Type();
            String trussSorting2StationNoL2 = stationByNo.getTrussSorting2StationNoL2();
            String key = Global.redis_virtualPalletStep;
            if (isTrussSorting1Type) {
                String production_line = SysConfig.getString("production_line");
                requestDetailsJson.put("chain_station_no", production_line + "L01");
            } else {

                if (isTrussSorting2Type) {
                    String production_line = SysConfig.getString("production_line");
                    requestDetailsJson.put("chain_station_no", production_line + "L02");
                } else {
                    String production_line = SysConfig.getString("production_line");
                    requestDetailsJson.put("chain_station_no", production_line + "L01");
                }
            }

            requestDetailsJsonArray.add(requestDetailsJson);
            sanyRequestBody.setRequest_data(requestDetailsJsonArray);
            String portUrl = paramsService.getExtendInterfaceUrl("3103");
            // // 如果数据为空，直接向中控发送虚拟托盘步进，记录调试日志“没有第二个虚拟托盘”。
            if (StringUtils.isEmpty(trussSorting2StationNoL2)) { ///桁架分拣2工位的二级工位编号 只有桁架分拣1工位有该值
                try {
                    iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "3103");
                    if ("0".equals(iicpResponseBody.getResponse_result())) {
                        log.info(logService.formatMap("【转换】向中控子系统成功发送【虚拟托盘步进】", logStationNo, JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    } else {
                        if("404".equals(iicpResponseBody.getResponse_result())) {
                            SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            sendFailureMessages.setId(ID);
                            sendFailureMessages.setSend_to_system(11);
                            sendFailureMessages.setInterface_id("3103");
                            sendFailureMessages.setBusiness_key("");
                            sendFailureMessages.setTrigger_interface_id("");
                            sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                            sendFailureMessages.setPending_url(portUrl);
                            sendFailureMessages.setNeed_send(1);
                            sendFailureMessages.setLast_sent_time(new Date());
                            if (stationByNo != null) {
                                sendFailureMessages.setStation_no1(stationByNo.getStationNoL1());
                            }
                            keyFieldsMap.remove("ERROR");
                            sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                            sendFailureMessagesService.save(sendFailureMessages);
                        }
                        keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                        log.error(logService.formatMap("【转换】向中控子系统发送【虚拟托盘步进】通信失败", logStationNo, JSON.toJSONString(sanyRequestBody) + ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                    }
                } catch (Exception e) {
                    keyFieldsMap.put("ERROR", e.getMessage());
                    log.error(logService.formatMap("【转换】向中控子系统发送【虚拟托盘步进】数据异常", logStationNo, JSON.toJSONString(sanyRequestBody), keyFieldsMap));
                }
            } else {
                // 如果数据不为空，则根据“桁架分拣2工位的二级工位编号”调用“调取缓存数据通用方法”中cloudStations方法获取二级工位下三级工位实体列表。
                // 根据三级工位实体列表中任意一个三级工位实体中三级工位编号从“工位托盘关系表”中获取“是否子托盘”为否的托盘位置ID，记录调试日志“有第二个虚拟托盘”。
                List<Station> stations = stationService.cloudStations(1, trussSorting2StationNoL2,null, 3);
                // boolean isPalletReady = false;
                // for (int i = 0; i < stations.size(); i++) {
                //     Station station = stations.get(i);
                //     String stationNo3 = station.getStationNo();
                //     StationPalletRelation stationPalletRelation = stationPalletRelationService.findPalletByStationAndStatus(stationNo3);
                //     if (stationPalletRelation!=null){
                //         String palletPositionId = stationPalletRelation.getPalletPositionId();
                //         //根据托盘位置ID从“托盘基础信息表”中获取就绪状态。
                //         PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionId);
                //         if (palletBasic!=null){
                //             // Integer status = palletBasic.getStatus();
                //             // if (status!=0){
                //             //     isPalletReady = false;
                //             // }else {
                //             //     isPalletReady = true;
                //             // }
                //             isPalletReady = true;
                //             break;
                //         }
                //     }
                // }
                boolean isExsicTask = true;//桁架分拣2工位是否存在任务
                Tasks byStationNoAndStatus = receiveTaskService.findByStationNoAndStatus(trussSorting2StationNoL2, 1);
                log.debug(logService.formatMap("虚拟托盘步进中转接口中判断桁架分拣2工位是否存在任务1"+byStationNoAndStatus, logStationNo, JSON.toJSONString(sanyRequestBody), keyFieldsMap));
                if (byStationNoAndStatus == null) {
                    isExsicTask = false;
                }
                log.debug(logService.formatMap("虚拟托盘步进中转接口中判断桁架分拣2工位是否存在任务2"+isExsicTask, logStationNo, JSON.toJSONString(sanyRequestBody), keyFieldsMap));
                // 如果就绪状态不是未就绪，将入参报文存入redis缓存中“iicpWeb:trussSortingStation1:virtualPalletStep”的值。
                // if (isPalletReady) {
                if (isExsicTask) {
                    redisService.set(key, new JSONArray(requestDetailsJsonArray));
                    iicpResponseBody.setRequest_code(data.getRequest_code());
                    iicpResponseBody.setResponse_time(DateUtils.getDate2());
                    iicpResponseBody.setResponse_result(0);
                    logMsg = "发送步进完成信号无法步进，需要等待桁架分拣二区任务完成"; //发送步进完成信号后面的虚拟托盘为就绪状态无法步进
                    iicpResponseBody.setResponse_data(logMsg);
                    log.warn(logService.formatMap("【转换】"+logMsg, logStationNo, JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                } else { // 如果就绪状态是未就绪，向中控发送步进完成信号。
                    try {
                        iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "3103");
                        if ("0".equals(iicpResponseBody.getResponse_result())) {
                            log.info(logService.formatMap("【转换】向中控子系统成功发送【虚拟托盘步进】", logStationNo, JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                        } else {
                            keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                            log.error(logService.formatMap("【转换】向中控子系统发送【虚拟托盘步进】通信失败", logStationNo, JSON.toJSONString(sanyRequestBody) +("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                        }
                    } catch (Exception e) {
                        keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                        log.error(logService.formatMap("【转换】向中控子系统发送【虚拟托盘步进】出现问题", logStationNo, JSON.toJSONString(sanyRequestBody), keyFieldsMap));
                    }
                }
            }
            //④　如果三级工位实体中是否桁架分拣2工位为true，从redis缓存中获取“iicpWeb:trussSortingStation1:virtualPalletStep”的值，
            if (stationByNo.getIsTrussSorting2Type()) {
                //判断当前工位是否有任务
              //  Tasks byStationNoAndStatus = receiveTaskService.findByStationNoAndStatus(stationByNo.getStationNo(), 1);
                String sql = "select 1 from pallet_pre_allocate_part_realtimes where task_no =:task_no and station_no =:station_no and status = 0";
                Map<String, Object> queryMap = new HashMap<String,Object>();
                queryMap.put("task_no",virtualPallets.getTask_no());
                queryMap.put("station_no",stationByNo.getStationNo());
                List<Map<String, Object>> mapList =  receiveTaskService.findListBySql(sql, queryMap);
                //如果没有桁架分拣2工位没有任务，并且当前是桁架分拣2工位需要步进的时候，执行以下逻辑
                JSONArray virtualPallet1Map = (JSONArray) redisService.get(key);
                if(mapList.isEmpty() && virtualPallet1Map!=null){
                    //  if (byStationNoAndStatus == null) {
                    HashMap<String, Object> map = new LinkedHashMap<>();
                    try {
                        String trussSorting1StationNoL2 = stationByNo.getTrussSorting1StationNoL2();
                        Station trussSorting1StationNo = stationService.getStationByNo(trussSorting1StationNoL2);
                        List<Station> stations = stationService.cloudStations(1, trussSorting1StationNoL2,null, 3);
                        map.put("module", "中控系统");
                        map.put("station_no2", trussSorting1StationNoL2 + "," + trussSorting1StationNo.getStationShortName());
                        //steel_station_no mission_no casing_model sort_batch_no sort_batch_sn
                        JSONObject jsonObject = virtualPallet1Map.getJSONObject(0);
                        String  vp_pallet_id = jsonObject.getString("sort_batch_no");
                        String  task_no = jsonObject.getString("mission_no");
                        String  casing_model = jsonObject.getString("casing_model");
                        String  steel_station_no = jsonObject.getString("steel_station_no");
                        map.put("virtual_steel_no",vp_pallet_id );
                        map.put("pallet_position_no", pallet_position_no + "," + palletPosition.getPallet_short_name());
                        StationPalletRelation stationPalletRelation = stationPalletRelationService.findPalletByStationAndStatus(stations.get(0).getStationNo());
                        if (stationPalletRelation != null) {
                            String palletPositionId = stationPalletRelation.getPalletPositionId();
                            PalletPosition byID = palletPositionService.findByID(palletPositionId);
                            if (byID != null) {
                                map.put("pallet_position_no", palletPositionId + "," + byID.getPallet_short_name());
                            }

                        }


                        // // 如果存在数据，将当前批次对应报文与缓存中报文全部向中控发送步进完成信号。
                        if (virtualPallet1Map != null && virtualPallet1Map.size() > 0) {
                            // iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "发送步进完成信号");

                            sanyRequestBody.setRequest_data(virtualPallet1Map);
                            iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "3103");
                            if ("0".equals(iicpResponseBody.getResponse_result())) {
                                log.info(logService.formatMap("【转换】向中控子系统成功发送【虚拟托盘步进】", trussSorting1StationNo.getStationNoL1(), JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), map));
                                redisService.del(key);
                            } else {
                                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                                log.error(logService.formatMap("【转换】向中控子系统发送【虚拟托盘步进】通信失败",  trussSorting1StationNo.getStationNoL1(), JSON.toJSONString(sanyRequestBody) + ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), map));
                            }
                            redisService.set(Global.redis_existException2,virtualPallet1Map);
                            log.debug(logService.formatMap("虚拟托盘步进中存入redis_existException2数据", logStationNo,
                                    JSON.toJSONString(sanyRequestBody)+JSON.toJSONString(iicpResponseBody), keyFieldsMap));

                        }
                        // else {// 否则只发送当前步进完成信号信号。
                        //     iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "发送步进完成信号");
                        // }


                    } catch (Exception e) {
                        keyFieldsMap.put("ERROR", e.getMessage());
                        log.error(logService.formatMap("【转换】向中控子系统发送【虚拟托盘步进】数据异常", logStationNo, JSON.toJSONString(sanyRequestBody), map));
                    }
                }
            }

//            //打印日志----start
//            String result = iicpResponseBody.getResponse_result();
//            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
//            if("0".equals(result)){
//                logMsg += "向中控子系统成功发送【步进完成信号】";
//                log.info(logService.formatMap(logMsg, logStationNo,
//                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
//            }else{
//                logMsg += "向中控子系统发送【步进完成信号】通信失败";
//                log.error(logService.formatMap(logMsg, logStationNo,
//                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
//            }
            //打印日志----end

        } catch (Exception e) {
            logMsg += "从内核系统接收【虚拟托盘步进】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            replaceResult(iicpResponseBody);//转换异常码
            String replace = replace(iicpResponseBody.getResponse_data().toString(), 1);
            iicpResponseBody.setResponse_data(replace);
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.9.中控系统接收钢板格栅托盘和虚拟托盘同时步进
     *
     * @param data
     * @return
     */
    @RequestMapping("/trayBothStep.do")
    @ResponseBody
    public IicpResponseBody trayBothStep(@RequestBody IicpRequestBody data) {
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());

        String logMsg = "【转换】";
        String logStationNo = data.getStationNo1();
        if (StringUtils.isEmpty(logStationNo)) {
            logStationNo = "XTJK";
        }
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        //request_data	JSON Array		请求数据
        //	steel_station_no	String		钢板工位
        //	chain_station_no	String		链板线编码，AL01、或AL02。
        //                                  如果接收到AL01、AL02其中某一段链板线就位，则只对应的那一段链板线可用。
        //	mission_no	String		任务号
        //	casing_model	String		套料图型号
        //	sort_batch_no	String		分拣批次号
        //	sort_batch_sn	String		分拣批次顺序号

        try {
            JSONArray requestDataArray = JSON.parseArray(JSON.toJSONString(data.getRequest_data()));
            JSONObject request_data = requestDataArray.getJSONObject(0);
            String sort_batch_no = request_data.getString("sort_batch_no");
            String taskNo = request_data.getString("task_no");
            String stationNo = request_data.getString("station_no");
            Tasks tasks = receiveTaskService.findByField("task_no", taskNo);
            JSONObject requestDetailsJson = new JSONObject();
            String pallet_position_no = request_data.getString("pallet_position_no");
            String chain_station_no = "";
            if (StringUtils.isEmpty(pallet_position_no)) {
                List<Station> stationList = stationService.cloudStations(1, stationNo, null,3);
                Station station3 = stationList.get(0);
                StationPalletRelation stationPalletRelation = stationPalletRelationService.findPalletByStationAndStatus(station3.getStationNo());
                pallet_position_no = stationPalletRelation.getPalletPositionId();
            }

            if (pallet_position_no.lastIndexOf("1") != -1) {
                chain_station_no = SysConfig.getString("production_line") + "L01";
            }
            if (pallet_position_no.lastIndexOf("2") != -1) {
                chain_station_no = SysConfig.getString("production_line") + "L02";
            }

            requestDetailsJson.put("steel_station_no", stationNo);
            requestDetailsJson.put("chain_station_no", chain_station_no);
            requestDetailsJson.put("mission_no", taskNo);
            requestDetailsJson.put("casing_model", tasks.getCasing_model());
            requestDetailsJson.put("sort_batch_no", sort_batch_no);
            requestDetailsJson.put("sort_batch_sn", "");
            JSONArray requestDataJsonArray = new JSONArray();
            requestDataJsonArray.add(requestDetailsJson);
            sanyRequestBody.setRequest_data(requestDataJsonArray);

            Station station2 = stationService.getStationByNo(stationNo);
            keyFieldsMap.put("task_no", taskNo);
            keyFieldsMap.put("casing_model", tasks.getCasing_model());
            keyFieldsMap.put("STATION_NO2", station2.getStationNo() + ", " + station2.getStationShortName());
            keyFieldsMap.put("pallet_position_no", pallet_position_no);

            String portUrl = paramsService.getExtendInterfaceUrl("1121");
            iicpResponseBody = casingService.sendMESReportPost(portUrl, sanyRequestBody, "1121");
            //打印日志----start
            String result = iicpResponseBody.getResponse_result();

            if ("0".equals(result)) {
                logMsg += "向中控子系统成功发送【钢板格栅托盘和虚拟托盘同时步进信号】";
                log.info(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            } else {
                logMsg += "向中控子系统发送【钢板格栅托盘和虚拟托盘同时步进信号】通信失败";
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                log.error(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(sanyRequestBody) + ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
            }
            //打印日志----end

            String replace = replace(iicpResponseBody.getResponse_data().toString(), 1);
            iicpResponseBody.setResponse_data(replace);
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从内核系统接收【钢板格栅托盘和虚拟托盘同时步进】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.10.分拣系统接收桁架打码工位开始打码
     *
     * @param data
     * @return
     */
    @RequestMapping("/virtualSteelPlateStartCode.do")
    @ResponseBody
    public IicpResponseBody virtualSteelPlateStartCode(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/virtualSteelPlateStartCode.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());
        sanyRequestBody.setResend_status(1);

        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(dateFormat.format(new Date()));
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_result(0);

        //太重原始报文数据
        try {
            //数据验证----start
            List<Station> station1List = stationService.cloudStations(1, null,null, 1);
            for (Station s : station1List) {
                if (s.getIsCodingType() && s.getIsTrussLineType()) {
                    logStationNo = s.getStationNo();
                    break;
                }
            }
            //准备数据
            String dataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            String requestDataStr = JSON.toJSONString(data.getRequest_data());
            JSONObject request_data = JSON.parseObject(requestDataStr);
            String steel_station_no = request_data.getString("steel_station_no");//钢板工位
            String chain_station_no = request_data.getString("chain_station_no");//传送带码盘工位编号
            String mission_no = request_data.getString("mission_no");//任务号
            String casing_model = request_data.getString("casing_model");//套料图型号
            String sort_batch_no = request_data.getString("sort_batch_no");//分拣批次号
            String sort_batch_sn = request_data.getString("sort_batch_sn");//分拣批次顺序号
            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
            keyFieldsMap.put("TASK_NO", mission_no);
            if (StringUtils.isNotEmpty(steel_station_no)) {
                Station secondLayerStation = stationService.getStationByNo(steel_station_no);
                if (secondLayerStation != null) {
                    keyFieldsMap.put("STATION_NO2", secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName());
                    logStationNo = secondLayerStation.getStationNoL1();
                }
            }
            keyFieldsMap.put("VIRTUAL_STEEL_NO", sort_batch_no);

            //非空验证
            if (StringUtils.isEmpty(mission_no)) {
                logMsg += "从中控子系统接收【开始打码信号】任务编号（mission_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (StringUtils.isEmpty(steel_station_no)) {
                logMsg += "从中控子系统接收【开始打码信号】钢板工位号（steel_station_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (StringUtils.isEmpty(casing_model)) {
                logMsg += "从中控子系统接收【开始打码信号】钢板型号（casing_model）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (StringUtils.isEmpty(chain_station_no)) {
                logMsg += "从中控子系统接收【开始打码信号】传送带码盘工位编号（chain_station_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (StringUtils.isEmpty(sort_batch_no)) {
                logMsg += "从中控子系统接收【开始打码信号】分拣批次号（sort_batch_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (StringUtils.isEmpty(sort_batch_sn)) {
                logMsg += "从中控子系统接收【开始打码信号】分拣批次顺序号（sort_batch_sn）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            //判断任务号是否存在
            Tasks sanyMission = receiveTaskService.findByField("task_no", mission_no);
            if (sanyMission == null) {
                logMsg += "从中控子系统接收【开始打码信号】任务编号（mission_no）不存在";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }


            Station sanySecondLayerStation = stationService.getStationByNo(steel_station_no);
            if (sanySecondLayerStation == null) {
                logMsg += "从中控子系统接收【开始打码信号】钢板工位号（steel_station_no）不存在";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }

            Tasks sanyCasingModel = receiveTaskService.findByField("casing_model", casing_model);
            if (sanyCasingModel == null) {
                logMsg += "从中控子系统接收【开始打码信号】套料图型号（casing_model）不存在";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }

            VirtualPallets sanySortBatchNo = virtualPalletsService.findByField("id", sort_batch_no);
            if (sanySortBatchNo == null) {
                logMsg += "从中控子系统接收【开始打码信号】分拣批次号（sort_batch_no）不存在";
                iicpResponseBody.setResponse_result(81);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            } else {
                int status = sanySortBatchNo.getStatus();
                if (status == 3) {
                    logMsg += "从中控子系统接收【开始打码信号】存在正在打码的任务";
                    iicpResponseBody.setResponse_result(83);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                            JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.QuoteFieldNames), keyFieldsMap));
                    return iicpResponseBody;
                } else if (status == 4) {
                    logMsg += "从中控子系统接收【开始打码信号】分拣批次号（sort_batch_no）中的全部工件已打码完成";
                    iicpResponseBody.setResponse_result(84);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                            JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.QuoteFieldNames), keyFieldsMap));
                    return iicpResponseBody;
                } else if (status == 1) {
                    logMsg += "从中控子系统接收【开始打码信号】分拣批次号（sort_batch_no）还在分拣中";
                    iicpResponseBody.setResponse_result(82);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                            JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.QuoteFieldNames), keyFieldsMap));
                    return iicpResponseBody;
                } else if (status == 5) {
                    logMsg += "从中控子系统接收【开始打码信号】分拣批次号（sort_batch_no）正在码盘中";
                    iicpResponseBody.setResponse_result(92);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                            JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.QuoteFieldNames), keyFieldsMap));
                    return iicpResponseBody;
                }
                List<Map<String, Object>> codeConfigSuccessList = virtualPalletPartsService.getCodeConfigSuccessByVirtualPalletId(sanySortBatchNo.getId());
                if (codeConfigSuccessList == null || codeConfigSuccessList.size() == 0) {
                    logMsg += "从中控子系统接收【开始打码信号】分拣批次号（sort_batch_no）中的全部工件打码位置配置失败";
                    iicpResponseBody.setResponse_result(85);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                            JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.QuoteFieldNames), keyFieldsMap));
                    return iicpResponseBody;
                }
            }

            String production_line = SysConfig.getString("production_line");
            List<VirtualPallets> listByField = virtualPalletsService.findListByField("sort_station_no", production_line + "904");
            if (listByField!=null&& listByField.size()>0){
                for (VirtualPallets virtualPallets : listByField) {
                    int status = virtualPallets.getStatus();
                    if (status == 3){
                        logMsg += "从中控子系统接收【开始打码信号】存在正在打码的任务，不能开始";
                        iicpResponseBody.setResponse_result(83);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames), keyFieldsMap));
                        return iicpResponseBody;
                    }

                }
            }
            //数据验证----end
            JSONObject requestDetailsJson = new JSONObject();
            requestDetailsJson.put("station_no", steel_station_no);
            requestDetailsJson.put("sort_batch_no", sort_batch_no);
            sanyRequestBody.setRequest_data(requestDetailsJson);
            iicpResponseBody = virtualSteelPlateStartPalletController.virtualSteelPlateStartPallet(sanyRequestBody);
            replaceResult(iicpResponseBody);//转换异常码
            String replace = replace(iicpResponseBody.getResponse_data().toString(), 0);
            iicpResponseBody.setResponse_data(replace);

            String result = iicpResponseBody.getResponse_result();
            if ("0".equals(result)) {
                logMsg += "从中控子系统成功接收【开始打码信号】";
                iicpResponseBody.setResponse_result(0);
                iicpResponseBody.setResponse_data(logMsg);
                log.info(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
            } else {
                logMsg += iicpResponseBody.getResponse_data().toString();
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从中控子系统接收【开始打码信号】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }


    /**
     * 1.1.11.分拣系统接收桁架码盘工位开始码盘
     *
     * @param data
     * @return
     */
    @RequestMapping("/virtualSteelPlateStartPallet.do")
    @ResponseBody
    public IicpResponseBody virtualSteelPlateStartPallet(@RequestBody IicpRequestBody data) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/virtualSteelPlateStartPallet.do";
        data.setRESEND_URL(interfaceUrl);
        data.setResend_status(1); // 设置为不需要重发
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());
        sanyRequestBody.setResend_status(1);

        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(dateFormat.format(new Date()));
        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_result(0);

        //太重原始报文数据
        try {
            //数据验证----start
            List<Station> station1List = stationService.cloudStations(1, null,null, 1);
            for (Station s : station1List) {
                if (s.getIsStackType() && s.getIsTrussLineType()) {
                    logStationNo = s.getStationNo();
                    break;
                }
            }

            //准备数据
            String dataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            String requestDataStr = JSON.toJSONString(data.getRequest_data());
            JSONObject request_data = JSON.parseObject(requestDataStr);
            String steel_station_no = request_data.getString("steel_station_no");//钢板工位
            String chain_station_no = request_data.getString("chain_station_no");//传送带码盘工位编号
            String mission_no = request_data.getString("mission_no");//任务号
            String casing_model = request_data.getString("casing_model");//套料图型号
            String sort_batch_no = request_data.getString("sort_batch_no");//分拣批次号
            String sort_batch_sn = request_data.getString("sort_batch_sn");//分拣批次顺序号

            keyFieldsMap.put("REQUEST_ID", data.getRequest_code());
            keyFieldsMap.put("TASK_NO", mission_no);
            if (StringUtils.isNotEmpty(chain_station_no)) {
                Station secondLayerStation = stationService.getStationByNo(chain_station_no);
                if (secondLayerStation != null) {
                    keyFieldsMap.put("STATION_NO2", secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName());
                }
            }
            keyFieldsMap.put("VIRTUAL_STEEL_NO", sort_batch_no);

            //非空验证
            if (StringUtils.isEmpty(steel_station_no)) {
                logMsg += "从中控子系统接收【码盘任务开始信号】钢板工位（steel_station_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (StringUtils.isEmpty(chain_station_no)) {
                logMsg += "从中控子系统接收【码盘任务开始信号】传送带码盘工位（chain_station_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            //验证“传送带码盘工位”是否正确
            String production_line = SysConfig.getString("production_line");
            if (!chain_station_no.equals(production_line + "731") && !chain_station_no.equals(production_line + "732")) {
                logMsg += "从中控子系统接收【码盘任务开始信号】传送带码盘工位（chain_station_no）只能为A731或A732";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }

            //任务号（mission_no）
            if (StringUtils.isEmpty(mission_no)) {
                logMsg += "从中控子系统接收【码盘任务开始信号】任务号（mission_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }

            Tasks sanyMission = receiveTaskService.findByField("task_no", mission_no);
            if (sanyMission == null) {
                logMsg += "从中控子系统接收【码盘任务开始信号】任务号（mission_no）不存在";
                iicpResponseBody.setResponse_result(50);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }

            //套料图型号（casing_model）
            if (StringUtils.isEmpty(casing_model)) {
                logMsg += "从中控子系统接收【码盘任务开始信号】套料图型号（casing_model）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }

            if (StringUtils.isEmpty(sort_batch_no)) {
                logMsg += "从中控子系统接收【码盘任务开始信号】分拣批次号（sort_batch_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (StringUtils.isEmpty(sort_batch_sn)) {
                logMsg += "从中控子系统【码盘任务开始信号】分拣批次顺序号（sort_batch_sn）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }


            VirtualPallets sanySortBatchSn = virtualPalletsService.findByID(sort_batch_no);
            if (sanySortBatchSn == null) {
                logMsg += "从中控子系统接收【码盘任务开始信号】分拣批次号（sort_batch_sn）不存在";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            } else {
                int status = sanySortBatchSn.getStatus();
                if (status == 1) {
                    logMsg += "从中控子系统接收【码盘任务开始信号】分拣批次号（sort_batch_no）还在分拣中";
                    iicpResponseBody.setResponse_result(51);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                            JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.QuoteFieldNames), keyFieldsMap));
                    return iicpResponseBody;
                }
                if (status == 5) {
                    logMsg = "从中控子系统接收【码盘任务开始信号】分拣批次号（sort_batch_no）正在码盘中";
                    iicpResponseBody.setResponse_result(52);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo,
                            dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                }
                if (status == 3) {
                    logMsg = "从中控子系统接收【码盘任务开始信号】分拣批次号（sort_batch_no）正在打码中";
                    iicpResponseBody.setResponse_result(93);
                    iicpResponseBody.setResponse_data(logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo,
                            dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    return iicpResponseBody;
                }
            }
            List<VirtualPallets> virtualPalletsList = virtualPalletsService.findListByField("stack_station_no", chain_station_no);
            if (virtualPalletsList != null && virtualPalletsList.size() > 0) {
                for (VirtualPallets vp : virtualPalletsList) {
                    if (vp.getStatus() == 1 || vp.getStatus() == 5) {
                        logMsg = "从中控子系统接收【码盘任务开始信号】码盘工位编号（chain_station_no）有正在码盘的任务";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, logStationNo,
                                dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                        return iicpResponseBody;
                    }
                }
            }
            //数据验证----end

            JSONObject requestDetailsJson = new JSONObject();
            requestDetailsJson.put("station_no", chain_station_no);
            requestDetailsJson.put("sort_batch_no", sort_batch_no);
            sanyRequestBody.setRequest_data(requestDetailsJson);
            iicpResponseBody = virtualSteelPlateStartPalletController.virtualSteelPlateStartPallet(sanyRequestBody);
            replaceResult(iicpResponseBody);//转换异常码

            String replace = replace(iicpResponseBody.getResponse_data().toString(), 0);
            iicpResponseBody.setResponse_data(replace);

            String result = iicpResponseBody.getResponse_result();
            if ("0".equals(result)) {
                logMsg += "从中控子系统成功接收【码盘任务开始信号】";
                iicpResponseBody.setResponse_result(0);
                iicpResponseBody.setResponse_data(logMsg);
            /*    log.info(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));*/
                paramsService.writeLogInfo(logMsg,logStationNo,dataStr, JSON.toJSONString(iicpResponseBody),keyFieldsMap,0,100L);
            } else {
                logMsg += iicpResponseBody.getResponse_data().toString();
             /*   log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));*/
                paramsService.writeLogInfo(logMsg,logStationNo,dataStr, JSON.toJSONString(iicpResponseBody),keyFieldsMap,2,100L);
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从中控子系统接收【码盘任务开始信号】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.12.中控系统接收桁架码盘工位码盘完成
     *
     * @param data
     * @return
     */
    @RequestMapping("/stackTrayCompleted.do")
    @ResponseBody
    public IicpResponseBody stackTrayCompleted(@RequestBody IicpRequestBody data) {
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(data.getRequest_code());
        sanyRequestBody.setRequest_time(data.getRequest_time());
        sanyRequestBody.setRequest_name(data.getRequest_name());
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String logMsg = "【转换】";
        String logStationNo = data.getStationNo1();
        if (StringUtils.isEmpty(logStationNo)) {
            logStationNo = "XTJK";
        }

        //request_data	JSON Object		请求数据
        //	steel_station_no	String		钢板工位
        //	chain_station_no	String		传送带码盘工位编号（A902、A903、B902、B903）。
        //
        //	mission_no	String		任务号
        //	casing_model	String		套料图型号
        //	sort_batch_no	String		分拣批次号
        //	sort_batch_sn	String		分拣批次顺序号
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        try {
            JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
            //request_data	JSON Object		请求数据
            //	station_no	String		工位编号(二级工位)
            //	sort_batch_no	String		分拣批次号
            String sort_batch_no = request_data.getString("sort_batch_no");
            VirtualPallets virtualPallets = virtualPalletsService.findByID(sort_batch_no);
            JSONObject requestDetailsJson = new JSONObject();
            //String pallet_position_no = virtualPallets.getPallet_position_no();
            String chain_station_no = request_data.getString("station_no");
            String steel_station_no = "";
            if (chain_station_no.lastIndexOf("1") != -1) {
                // chain_station_no=SysConfig.getString("production_line")+"L01";
                steel_station_no = SysConfig.getString("production_line") + "902";
            }
            if (chain_station_no.lastIndexOf("2") != -1) {
                // chain_station_no=SysConfig.getString("production_line")+"L02";
                steel_station_no = SysConfig.getString("production_line") + "903";
            }
            requestDetailsJson.put("steel_station_no", steel_station_no);
            requestDetailsJson.put("chain_station_no", chain_station_no);
            if (virtualPallets != null){
                requestDetailsJson.put("mission_no", virtualPallets.getTask_no());
                requestDetailsJson.put("casing_model", virtualPallets.getCasing_model());
            }else {
                requestDetailsJson.put("mission_no", "");
                requestDetailsJson.put("casing_model","");
            }
            requestDetailsJson.put("sort_batch_no", sort_batch_no);
            requestDetailsJson.put("sort_batch_sn", "1");
            sanyRequestBody.setRequest_data(requestDetailsJson);


            if (virtualPallets != null){
                if (StringUtils.isNotEmpty(virtualPallets.getStack_station_no())) {
                    Station secondLayerStation = stationService.getStationByNo(virtualPallets.getStack_station_no());
                    if (secondLayerStation != null) {
                        keyFieldsMap.put("STATION_NO2", secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName());
                    }
                }
            }
            keyFieldsMap.put("VIRTUAL_STEEL_NO", sort_batch_no);
            keyFieldsMap.put("MODULE", "中控系统");

            String portUrl = paramsService.getExtendInterfaceUrl("3107");
            iicpResponseBody = casingService.sendMESReportPost(portUrl, sanyRequestBody, "3107");
            //打印日志----start
            String result = iicpResponseBody.getResponse_result();

//            virtualPalletPartsService.deleteVirtualPalletId(sort_batch_no);
//            virtualPalletsService.delete(sort_batch_no);

            if ("0".equals(result)) {
                logMsg += "向中控子系统成功发送【桁架码盘完成信号】";
                paramsService.writeLogInfo(logMsg,logStationNo,JSON.toJSONString(sanyRequestBody), JSON.toJSONString(iicpResponseBody),keyFieldsMap,0,100L);
                /*log.info(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/
            } else {
                logMsg += "向中控子系统发送【桁架码盘完成信号】通信失败";
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                paramsService.writeLogInfo(logMsg,logStationNo,JSON.toJSONString(sanyRequestBody), ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)),keyFieldsMap,2,100L);
               /* log.error(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/
            }
            //打印日志----end
            replaceResult(iicpResponseBody);//转换异常码

            if (iicpResponseBody.getResponse_data() != null) {
                String replace = replace(iicpResponseBody.getResponse_data().toString(), 1);
                iicpResponseBody.setResponse_data(replace);
            }
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从内核系统接收【桁架码盘完成信号】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(data), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.13.分拣系统接收空托盘就绪
     */
    @RequestMapping("/trayReady.do")
    @ResponseBody
    public IicpResponseBody palletReady(@RequestBody IicpRequestBody requestBody) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/trayReady.do";
        requestBody.setRESEND_URL(interfaceUrl);
        requestBody.setResend_status(1); // 设置为不需要重发

        String logStationNo = "XTJK";
        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
        IicpResponseBody iicpResponseBody = StringUtils.getIicpResponseBody(requestBody.getRequest_code(),requestBody.getStationNo1());
        String logMsg = "【转换】";
        String dataStr = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
        if (requestBody.getRequest_data() == null && requestBody.getRequest_name() == null && requestBody.getRequest_code() == null) {
            logMsg += "从中控子系统接收【空托盘就绪信号】处理异常";
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, dataStr+JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.QuoteFieldNames), keyMap));
            return iicpResponseBody;
        }
        if (requestBody.getRequest_data() == null || ((LinkedHashMap) requestBody.getRequest_data()).isEmpty()) {
            logMsg += "从中控子系统接收【空托盘就绪信号】请求数据不能为空";
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data(logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, dataStr+JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.QuoteFieldNames), keyMap));
            return iicpResponseBody;
        }


        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        iicpResponseBody.setRequest_code(requestBody.getRequest_code());
        iicpResponseBody.setResponse_time(dateFormat.format(new Date()));

        String requestDataStr = "";
        JSONObject requestDataJsonObject = null;
        String pallet_place_no = null;
        String pallet_rfid = null;
        try {
            //数据验证----start
            requestDataStr = JSON.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            JSONObject request_data = JSON.parseObject(requestDataStr);

            JSONArray pallets = request_data.getJSONArray("pallets");

            String production_line = SysConfig.getString("production_line");
            Map<String, Set<String>> logStationMap = new HashMap<>();

            Map<String, LinkedHashMap<String, Object>> allKeyMap = new HashMap<>();

            if (pallets != null && pallets.size() > 0) {
                for (int j = 0; j < pallets.size(); j++) {
                    JSONObject palletJsonObject = pallets.getJSONObject(j);
                    if (palletJsonObject != null) {
                        LinkedHashMap<String, Object> subkeyFieldsMap = new LinkedHashMap<>();

                        pallet_place_no = palletJsonObject.getString("pallet_place_no");
                        String palletNo = palletJsonObject.getString("pallet_id");
                        subkeyFieldsMap.put("MODULE", "托盘记录");
                        subkeyFieldsMap.put("REQUEST_ID", requestBody.getRequest_code());
                        subkeyFieldsMap.put("STATION_NO3", "");
                        if (StringUtils.isNotEmpty(pallet_place_no)) {
                            PalletPosition palletPosition = palletPositionService.findByID(pallet_place_no);
                            if (palletPosition != null) {
                                subkeyFieldsMap.put("PALLET_POSITION_NO", pallet_place_no + "," + palletPosition.getPallet_short_name());
                            } else {
                                subkeyFieldsMap.put("PALLET_POSITION_NO", pallet_place_no);
                            }
                        } else {
                            subkeyFieldsMap.put("PALLET_POSITION_NO", pallet_place_no);
                        }
                        subkeyFieldsMap.put("CCS_PALLET_NO", palletNo);
                        List<String> stationNo3List = new ArrayList<>();
                        if (StringUtils.isNotEmpty(pallet_place_no)) {
                            List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", pallet_place_no);
                            if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
                                for (StationPalletRelation spr : stationPalletRelationList) {
                                    String thirdLayerStationNo = spr.getStationId();
                                    if (StringUtils.isNotEmpty(thirdLayerStationNo)) {
                                        Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                                        if (thirdLayerStation != null) {
                                            logStationNo = thirdLayerStation.getStationNoL1();
                                            String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                                            stationNo3List.add(stationNo3ForKeyMap);
                                        }
                                    }
                                }
                            }
                            subkeyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));

                            String stationNo = getPalletPalletizingStation(pallet_place_no);//获取一级工位;
                            if (logStationMap.containsKey(stationNo)) {
                                logStationMap.get(stationNo).add(pallet_place_no);
                            } else {
                                Set<String> set = new HashSet<>();
                                set.add(pallet_place_no);
                                logStationMap.put(stationNo, set);
                            }
                            allKeyMap.put(stationNo, subkeyFieldsMap);
                        } else {
                            allKeyMap.put(logStationNo, subkeyFieldsMap);
                        }
                    }
                }
                if (logStationMap != null && logStationMap.size() > 0) {
                    for (Map.Entry<String, Set<String>> m : logStationMap.entrySet()) {
                        String logStationm = m.getKey();
                        Set<String> palletPositionNoSet = m.getValue();
                        LinkedHashMap<String, Object> subkeyFieldsMap = null;
                        if (allKeyMap.containsKey(logStationm)) {
                            subkeyFieldsMap = allKeyMap.get(logStationm);
                        } else {
                            subkeyFieldsMap = new LinkedHashMap<>();
                        }
                        List<String> palletDetailList = new ArrayList<>();
                        for (String s : palletPositionNoSet) {
                            String[] palletDetail = palletPositionService.getPalletDetail(s, null,null);
                            palletDetailList.addAll(Arrays.asList(palletDetail));
                        }
                        subkeyFieldsMap.put("DETAIL", palletDetailList.toArray(new String[palletDetailList.size()]));
                        allKeyMap.put(logStationm, subkeyFieldsMap);
                    }
                }
            } else {
                logMsg += "从中控子系统接收【空托盘就绪信号】已就绪的托盘列表（pallets）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), null));
                return iicpResponseBody;
            }

            Map<String, String> palletPlaceNoMap = new HashMap<>();
            Map<String, String> palletRFIDMap = new HashMap<>();
            for (int i = 0; i < pallets.size(); i++) {
                JSONObject partObj = JSON.parseObject(pallets.get(i).toString());
                pallet_place_no = partObj.getString("pallet_place_no");//托盘位置编号
                pallet_rfid = partObj.getString("pallet_id");
                String stationNo = getPalletPalletizingStation(pallet_place_no);//获取一级工位;
                Map<String, Object> keyFieldsMap2 = allKeyMap.get(stationNo);
                keyFieldsMap2.put("DETAIL", getDetailStr(pallet_place_no));
                if (StringUtils.isEmpty(pallet_place_no)) {
                    logMsg += "从中控子系统接收【空托盘就绪信号】托盘位置编号（pallet_place_no）不能为空";
                    iicpResponseBody.setResponse_result(1);
                    iicpResponseBody.setResponse_data(logMsg);
                    keyFieldsMap2.remove("MODULE");
                    log.error(logService.formatMap(logMsg, stationNo, dataStr +
                            JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                    SerializerFeature.QuoteFieldNames), keyFieldsMap2));
                    return iicpResponseBody;
                } else {
                    if (palletPlaceNoMap.containsKey(pallet_place_no)) {
                        logMsg += "从中控子系统接收【空托盘就绪信号】托盘位置编号（pallet_place_no）重复";
                        iicpResponseBody.setResponse_result(60);
                        iicpResponseBody.setResponse_data(logMsg);
                        keyFieldsMap2.remove("MODULE");
                        log.error(logService.formatMap(logMsg, stationNo, dataStr +
                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames), keyFieldsMap2));
                        return iicpResponseBody;
                    } else {
                        palletPlaceNoMap.put(pallet_place_no, pallet_rfid);
                    }
                    PalletPosition palletPosition = palletPositionService.findByID(pallet_place_no);
                    if (null == palletPosition) {
                        logMsg += "从中控子系统接收【空托盘就绪信号】托盘位置编号（pallet_place_no）不存在";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        keyFieldsMap2.remove("MODULE");
                        log.error(logService.formatMap(logMsg, stationNo, dataStr +
                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames), keyFieldsMap2));
                        return iicpResponseBody;
                    }

                   /* if (0 == palletManage.getPallet_state()) {
                        logMsg += "从中控子系统接收【空托盘就绪信号】托盘位置编号（pallet_place_no）已禁用";
                        iicpResponseBody.setResponse_result(61);
                        iicpResponseBody.setResponse_data(logMsg);
                        log.error(logService.formatMap(logMsg, stationNo, dataStr +
                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames),keyFieldsMap2));
                        return iicpResponseBody;
                    }*/
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_place_no);

                    if (palletBasic != null) {
                        int palletStatus = palletBasic.getStatus();
                        if (1 == palletStatus || 2 == palletStatus || 4 == palletStatus || 5 == palletStatus || 6 == palletStatus) {
                            logMsg += "从中控子系统接收【空托盘就绪信号】托盘位置编号（pallet_place_no）已存在托盘";
                            iicpResponseBody.setResponse_result(62);
                            iicpResponseBody.setResponse_data(logMsg);
                            keyFieldsMap2.remove("MODULE");
                            log.error(logService.formatMap(logMsg, stationNo, dataStr +
                                    JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                            SerializerFeature.QuoteFieldNames), keyFieldsMap2));
                            return iicpResponseBody;
                        }
                    }
                }
                if (StringUtils.isNotEmpty(pallet_rfid)) {

                    // SanyPalletsRFID sanyPalletsRFID = sanyPalletsRFIDService.findByField("pallet_rfid", pallet_rfid);
                    //查询托盘RFID绑定关系表中不是码放结束的信息
//                    List<Map<String, Object>> PalletsRFIDs = sanyPalletsRFIDService.findByRFIDAndStatus(pallet_rfid, 2);
                    PalletBasic palletBasic = palletBasicService.findByField("ccs_pallet_no", pallet_rfid);
                    if (palletBasic != null) {
                        int palletStatus = palletBasic.getStatus();
                        if (1 == palletStatus || 2 == palletStatus || 4 == palletStatus || 5 == palletStatus || 6 == palletStatus) {
                            logMsg += "从中控子系统接收【空托盘就绪信号】托盘编号（pallet_id）已存在";
                            iicpResponseBody.setResponse_result(63);
                            iicpResponseBody.setResponse_data(logMsg);
                            keyFieldsMap2.remove("MODULE");
                            log.error(logService.formatMap(logMsg, stationNo, dataStr +
                                    JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                            SerializerFeature.QuoteFieldNames), keyFieldsMap2));
                            return iicpResponseBody;
                        }
                    }
                    if (palletRFIDMap.containsKey(pallet_rfid)) {
                        logMsg += "从中控子系统接收【空托盘就绪信号】托盘编号（pallet_id）重复";
                        iicpResponseBody.setResponse_result(64);
                        iicpResponseBody.setResponse_data(logMsg);
                        keyFieldsMap2.remove("MODULE");
                        log.error(logService.formatMap(logMsg, stationNo, dataStr +
                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames), keyFieldsMap2));
                        return iicpResponseBody;
                    } else {
                        palletRFIDMap.put(pallet_rfid, pallet_place_no);
                    }
                }
            }
            //数据验证----end

            requestDataStr = JSONObject.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue);
            requestDataJsonObject = JSON.parseObject(requestDataStr);

            JSONObject newRequestDataJsonObject = new JSONObject();

            JSONArray newpalletsJsonArray = new JSONArray();
            JSONArray palletsJsonArray = requestDataJsonObject.getJSONArray("pallets");
            if (palletsJsonArray != null && !palletsJsonArray.isEmpty()) {
                for (int i = 0; i < palletsJsonArray.size(); i++) {
                    JSONObject palletsJsonObject = palletsJsonArray.getJSONObject(i);
                    JSONObject newPalletsJsonObject = new JSONObject();
                    //获取托盘类型编号
                    String pallet_size_type = "";
                    String pallet_position_no = palletsJsonObject.getString("pallet_place_no");
                    if (StringUtils.isNotEmpty(pallet_position_no)) {
                        PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no);
                        if (palletPosition != null) {
                            PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
                            if (palletType != null) {
                                pallet_size_type = palletType.getSize_type_no();
                            }
                        }
                    }

                    newPalletsJsonObject.put("pallet_position_no", pallet_position_no);
                    newPalletsJsonObject.put("pallet_no", palletsJsonObject.getString("pallet_id"));
                    newPalletsJsonObject.put("pallet_status", 0);
                    if (StringUtils.isNotEmpty(pallet_size_type)) {
                        newPalletsJsonObject.put("pallet_size_type", pallet_size_type);
                    }
                    newPalletsJsonObject.put("pallet_usage", 0);
                    newPalletsJsonObject.put("partlist", null);

                    newpalletsJsonArray.add(newPalletsJsonObject);
                }
            }
            newRequestDataJsonObject.put("pallets", newpalletsJsonArray);

            IicpRequestBody newRequestBody = new IicpRequestBody();
            newRequestBody.setRequest_data(newRequestDataJsonObject);
            newRequestBody.setRequest_time(requestBody.getRequest_time());
            newRequestBody.setRequest_code(requestBody.getRequest_code());
            newRequestBody.setRequest_name(requestBody.getRequest_name());
            newRequestBody.setResend_status(1);

            iicpResponseBody = palletReadyController.palletReady(newRequestBody);

            if (StringUtils.isNotEmpty(iicpResponseBody.getStationNo1())) {
                logStationNo = iicpResponseBody.getStationNo1();
            }
            String result = iicpResponseBody.getResponse_result();
            Map<String, Object> keyFieldsMap2 = allKeyMap.get(logStationNo);
            if ("0".equals(result)) {
                String sql = "select id from pallet_basic where pallet_position_id = '" + pallet_place_no + "' ";
                if (StringUtils.isNotEmpty(pallet_rfid)) {
                    sql += " and ccs_pallet_no = '" + pallet_rfid + "'";
                }
                List<Map<String, Object>> mapList = palletPositionService.findListBySql(sql, null);
                if (mapList.size() > 0) {
                    keyFieldsMap2.put("PALLET_NO", mapList.get(0).get("id"));
                }
                logMsg += "从中控子系统成功接收【空托盘就绪信号】";
                iicpResponseBody.setResponse_data(logMsg);
                log.info(logService.formatMap(logMsg, logStationNo,
                        dataStr +
                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames), keyFieldsMap2));
            } else {
                JSONArray returnPalletArray = new JSONArray();
                JSONArray returnErrorPalletArray = JSON.parseArray(JSONObject.toJSONString(iicpResponseBody.getResponse_data(), SerializerFeature.WriteMapNullValue));
                for (int i = 0; i < returnErrorPalletArray.size(); i++) {
                    JSONObject returnErrorPallet = returnErrorPalletArray.getJSONObject(i);
                    JSONObject returnPallet = new JSONObject();
                    String pallet_position_no = returnErrorPallet.getString("pallet_position_no");
                    String pallet_id = returnErrorPallet.getString("pallet_no");
                    returnPallet.put("pallet_place_no", pallet_position_no);
                    returnPallet.put("pallet_id", pallet_id);
                    String msg = returnErrorPallet.getString("msg");
                    String replace = replace(msg, 0);
                    returnPallet.put("msg", replace);
                    returnPalletArray.add(returnPallet);
                }
                iicpResponseBody.setResponse_data(JSON.toJSONString(returnPalletArray));
                logMsg += "从中控子系统接收【空托盘就绪信号】失败";
                log.info(logService.formatMap(logMsg, logStationNo,
                        dataStr +
                                JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames), keyFieldsMap2));
            }
        } catch (Exception e) {
            String msg = "【转换】从中控子系统接收【接收空托盘就绪】报文内容错误";
            iicpResponseBody.setResponse_data(msg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, msg, 1, keyMap, dataStr +
                    JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                            SerializerFeature.QuoteFieldNames), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    public String getDetailStr(String pallet_position_no) {
        if (StringUtils.isEmpty(pallet_position_no)) {
            return "";
        }
        String detailForKeyMap = "";
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
        if (palletPosition != null) {
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
            int pallet_state = palletPosition.getPallet_state();
            String standard_status = dictionaryService.replace("standard_status", pallet_state + "");
            if (palletBasic != null) {
                String palletStatus = dictionaryService.replace("pallet_state", palletBasic.getStatus() + "");
                detailForKeyMap = "托盘就绪前的状态[" + standard_status + "],托盘就绪前的就绪状态[" + palletStatus + "]";
            } else {
                detailForKeyMap = "托盘就绪前的状态[" + standard_status + "],托盘就绪前的就绪状态[未就绪]";
            }
        }
        return detailForKeyMap;
    }

    /**
     * 1.1.14.中控系统接收托盘初始化（更换托盘）
     */
    @RequestMapping("/reportReplacePallet.do")
    @ResponseBody
    public IicpResponseBody reportReplacePallet(@RequestBody IicpRequestBody requestBody) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_time(sdf.format(new Date()));
        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();

        String requestDataStr = "";
        JSONObject requestDataJsonObject = null;
        try {
            requestDataStr = JSONObject.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue);
            JSONObject jsonObject = JSON.parseObject(requestDataStr);
            JSONArray back_pallets = jsonObject.getJSONArray("take_away_pallets");
            if (back_pallets != null && back_pallets.size() > 0) {
                requestDataJsonObject = back_pallets.getJSONObject(0);
            } else {
                JSONArray backPallets = jsonObject.getJSONArray("back_pallets");
                JSONObject jsonObject1 = backPallets.getJSONObject(0);
                String back_pallet_position_no = jsonObject1.getString("back_pallet_position_no");
                String back_pallet_no = jsonObject1.getString("back_pallet_no");
                JSONObject object = new JSONObject();
                object.put("pallet_position_no", back_pallet_position_no);
                object.put("pallet_no", back_pallet_no);
                object.put("palletized_parts", new JSONArray());
                back_pallets.add(object);
                requestDataJsonObject = back_pallets.getJSONObject(0);
            }
            JSONObject newRequestDataJsonObject = new JSONObject();

            JSONArray initPalletsJsonArray = new JSONArray();

            List<String> stationNo3List = new ArrayList<>();
            String palletPositionNoForKeyMap = "";
            String cssPalletNoForKeyMap = "";
            String palletNo = "";
            String pallet_state = "";

            if (requestDataJsonObject != null) {

//                JSONArray takeAwayPalletsJsonArray = requestDataJsonObject.getJSONArray("take_away_pallets");

                if (back_pallets != null && !back_pallets.isEmpty()) {
                    for (int i = 0; i < back_pallets.size(); i++) {
                        JSONObject takeAwayPalletsJsonObject = back_pallets.getJSONObject(i);
                        //监控中心日志----start
                        String palletPositionNo = takeAwayPalletsJsonObject.getString("pallet_position_no");
                        String pallet_no = takeAwayPalletsJsonObject.getString("pallet_no");
                        String ccs_pallet_no = pallet_no;
                        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", palletPositionNo);
                        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionNo);
                        if (palletBasic != null) {
                            palletNo = palletBasic.getPallet_no();
                            pallet_state = palletBasic.getStatus() + "";
                        }
                        List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", palletPosition.getId());
                        if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
                            for (StationPalletRelation spr : stationPalletRelationList) {
                                String thirdLayerStationNo = spr.getStationId();
                                Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                                logStationNo = thirdLayerStation.getStationNoL1();
                                String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                                stationNo3List.add(stationNo3ForKeyMap);
                            }
                        }
                        palletPositionNoForKeyMap += palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
                        if (StringUtils.isNotEmpty(ccs_pallet_no))
                            cssPalletNoForKeyMap += ccs_pallet_no + ", ";

                        //监控中心日志----end

                        JSONObject newInitPalletsJsonObject = new JSONObject();
                        newInitPalletsJsonObject.put("pallet_place_no", takeAwayPalletsJsonObject.getString("pallet_position_no"));
                        // if (pallet_no.startsWith("AP") || pallet_no.startsWith("BP")) {
                        //     newInitPalletsJsonObject.put("pallet_id", null);
                        // } else {
                            newInitPalletsJsonObject.put("pallet_id", pallet_no);
                        // }

                        JSONArray palletizedPartsJsonArray = takeAwayPalletsJsonObject.getJSONArray("palletized_parts");
                        JSONArray newPalletizedPartsJsonArray = new JSONArray();
                        if (palletizedPartsJsonArray != null && !palletizedPartsJsonArray.isEmpty()) {
                            for (int j = 0; j < palletizedPartsJsonArray.size(); j++) {
                                JSONObject palletizedPartsJsonObject = palletizedPartsJsonArray.getJSONObject(j);
                                JSONObject newPalletizedPartsJsonObject = new JSONObject();
                                newPalletizedPartsJsonObject.put("qr_code", palletizedPartsJsonObject.getString("graph_code_content"));
                                newPalletizedPartsJsonObject.put("craft_rounting", palletizedPartsJsonObject.getString("process_route"));
                                newPalletizedPartsJsonObject.put("part_model", palletizedPartsJsonObject.getString("part_model"));
                                newPalletizedPartsJsonArray.add(newPalletizedPartsJsonObject);
                            }
                        }
                        newInitPalletsJsonObject.put("palletized_parts", newPalletizedPartsJsonArray);
                        initPalletsJsonArray.add(newInitPalletsJsonObject);
                    }
                }
                newRequestDataJsonObject.put("initPallets", initPalletsJsonArray);

                IicpRequestBody newRequestBody = new IicpRequestBody();
                newRequestBody.setRequest_data(newRequestDataJsonObject);
                newRequestBody.setRequest_time(requestBody.getRequest_time());
                newRequestBody.setRequest_code(requestBody.getRequest_code());
                newRequestBody.setStationNo1(logStationNo);
                newRequestBody.setRequest_name("中控系统接收托盘初始化（更换托盘）");

                Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                keyFieldsMap.put("REQUEST_ID", requestBody.getRequest_code());
                keyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
                keyFieldsMap.put("PALLET_POSITION_NO", palletPositionNoForKeyMap);
                keyFieldsMap.put("PALLET_NO", palletNo);
                if (!StringUtils.isEmpty(cssPalletNoForKeyMap) && cssPalletNoForKeyMap.trim().endsWith(",")) {

                    cssPalletNoForKeyMap = cssPalletNoForKeyMap.trim().substring(0, cssPalletNoForKeyMap.trim().length() - 1);
                }
                keyFieldsMap.put("CCS_PALLET_NO", cssPalletNoForKeyMap == null ? "" : cssPalletNoForKeyMap);
                String pallet_state_str = dictionaryService.replace("pallet_state", pallet_state);
                String detail = "托盘就绪状态为" + pallet_state_str;
                if (!pallet_state_str.isEmpty()) {
                    keyFieldsMap.put("DETAIL", detail);
                }
                String postUrl = stationService.getExtendInterfaceUrl("1108");
                keyMap.put("postURL", postUrl);
                iicpResponseBody = stationService.sendMESReportPost(postUrl, newRequestBody, "1108");
                //打印日志----start
                String result = iicpResponseBody.getResponse_result();

                logStationNo = requestBody.getStationNo1();
                if (StringUtils.isEmpty(logStationNo)) {
                    logStationNo = "XTJK";
                }
                String jsonString = JSON.toJSONString(newRequestBody, SerializerFeature.WriteMapNullValue);
                if ("0".equals(result)) {
                    logMsg += "向中控子系统成功发送【托盘更换信号】";
                    keyFieldsMap.put("MODULE", "托盘记录");
                    paramsService.writeLogInfo(logMsg,logStationNo,jsonString, JSON.toJSONString(iicpResponseBody),keyFieldsMap,0,100L);
                    /*log.info(logService.formatMap(logMsg, logStationNo,
                            jsonString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/
                } else {
                    logMsg += "向中控子系统发送【托盘更换信号】通信失败";
                    keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,postUrl));
                    paramsService.writeLogInfo(logMsg,logStationNo,jsonString,  ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)),keyFieldsMap,2,100L);
                   /* log.error(logService.formatMap(logMsg, logStationNo,
                            jsonString + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/
                }
                //打印日志----end
                String responseDataStr = iicpResponseBody.getResponse_data().toString();
                replaceResult(iicpResponseBody);//转换异常码
                responseDataStr = replace(responseDataStr, 1);
                iicpResponseBody.setResponse_data(responseDataStr);
            }
        } catch (Exception e) {
            logMsg += "从内核系统接收【托盘初始化（更换托盘）】报文内容错误";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyMap, JSON.toJSONString(requestBody), iicpResponseBody);
        } finally {
            requestBody.setRequest_time(DateUtils.getDate2());
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.15.中控系统接收分拣状态反馈接口(心跳)
     */
    @RequestMapping("/reportHeartbeat.do")
    @ResponseBody
    public IicpResponseBody reportHeartbeat(@RequestBody IicpRequestBody requestBody) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();

        String requestDataStr = "";
        JSONObject requestDataJsonObject = null;
        try {
            requestDataStr = JSONObject.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue);
            requestDataJsonObject = JSON.parseObject(requestDataStr);

            JSONObject newRequestDataJsonObject = new JSONObject();
            String equipment_code = requestDataJsonObject.getString("device_code");
            newRequestDataJsonObject.put("device_code", equipment_code);
            newRequestDataJsonObject.put("production_line", SysConfig.getString("production_line"));

            IicpRequestBody newRequestBody = new IicpRequestBody();
            newRequestBody.setRequest_data(newRequestDataJsonObject);
            newRequestBody.setRequest_time(requestBody.getRequest_time());
            newRequestBody.setRequest_code(requestBody.getRequest_code());
            newRequestBody.setRequest_name(requestBody.getRequest_name());

            String postUrl = stationService.getExtendInterfaceUrl("1109");
            iicpResponseBody = stationService.sendMESReportPost(postUrl, newRequestBody, "1109");
            //打印日志----start
            String result = iicpResponseBody.getResponse_result();

            logStationNo = requestBody.getStationNo1();
            if (StringUtils.isEmpty(logStationNo)) {
                logStationNo = "XTJK";
            }

            keyFieldsMap.put("REQUEST_ID", requestBody.getRequest_code());
            keyFieldsMap.put("MODULE", "心跳");
            keyFieldsMap.put("DETAIL", "当前设备编码[" + equipment_code + "]");

            //获取设备表信息
            EquipmentInfo equipmentInfo = equipmentInfoService.findByField("equipment_code", equipment_code);
            int equipmentInfoStatus = 0;
            if (equipmentInfo != null) {
                equipmentInfoStatus = equipmentInfo.getStatus();
            }
            isPrintLog = false;
            if (EquipmentInfoStatusForTz != equipmentInfoStatus) {
                //如果设备状态改变了需要打印日志
                isPrintLog = true;
            }
            if ("0".equals(result) && isSendSuccess != 0) {
                //如果本次发送成功了并且上次发送失败了，需要打印日志
                isPrintLog = true;
            }
            if (!"0".equals(result) && isSendSuccess == 0) {
                //如果本次发送失败了并且上次发送成功了，需要打印日志
                isPrintLog = true;
            }

            isSendSuccess = StringUtils.getIntegerValue(result);
            EquipmentInfoStatusForTz = equipmentInfoStatus;

            String responseDataStr = iicpResponseBody.getResponse_data().toString();
            replaceResult(iicpResponseBody);//转换异常码
            responseDataStr = replace(responseDataStr, 1);
            iicpResponseBody.setResponse_data(responseDataStr);

            if (isPrintLog) {
                if ("0".equals(result)) {
                    logMsg += "向中控子系统发送【分拣状态反馈接口(心跳)】成功";
                    log.info(logService.formatMap(logMsg, logStationNo,
                            JSON.toJSONString(newRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                } else {
                    logMsg += "向中控子系统发送【分拣状态反馈接口(心跳)】失败";
                    log.error(logService.formatMap(logMsg, logStationNo,
                            JSON.toJSONString(newRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                }
            }
            //打印日志----end


        } catch (Exception e) {
            logMsg += "从内核系统接收【分拣状态反馈接口(心跳)】报文内容错误";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(requestBody), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.16.中控系统接收分拣系统故障反馈
     */

    @RequestMapping("/reportFault.do")
    @ResponseBody
    public IicpResponseBody reportFault(@RequestBody IicpRequestBody requestBody) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();

        String requestDataStr = "";
        JSONObject requestDataJsonObject = null;
        List<String> errorList_log = new ArrayList<>();
        try {
            requestDataStr = JSONObject.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue);
            requestDataJsonObject = JSON.parseObject(requestDataStr);

            JSONObject newRequestDataJsonObject = new JSONObject();
            String device_code = SysConfig.getString("device_code");
            String production_line = SysConfig.getString("production_line");
            newRequestDataJsonObject.put("production_line", production_line);
            newRequestDataJsonObject.put("device_code", device_code);
            newRequestDataJsonObject.put("status", requestDataJsonObject.getIntValue("status"));
            JSONArray newErrorDetailedJsonArray = new JSONArray();
            JSONArray errorDetailedJsonArray = requestDataJsonObject.getJSONArray("error_detailed");
            if (errorDetailedJsonArray != null && !errorDetailedJsonArray.isEmpty()) {
                for (int i = 0; i < errorDetailedJsonArray.size(); i++) {
                    JSONObject errorDetailedJsonObject = errorDetailedJsonArray.getJSONObject(i);
                    JSONObject newErrorDetailedJsonObject = new JSONObject();
                    String ng_message = errorDetailedJsonObject.getString("ng_message");
                    int priority = errorDetailedJsonObject.getIntValue("priority");
                    newErrorDetailedJsonObject.put("ng_code", errorDetailedJsonObject.getString("ng_code"));
                    newErrorDetailedJsonObject.put("priority", errorDetailedJsonObject.getIntValue("priority"));
                    newErrorDetailedJsonObject.put("ngType", errorDetailedJsonObject.getString("ng_type"));
                    newErrorDetailedJsonObject.put("ngMessage", errorDetailedJsonObject.getString("ng_message"));
                    newErrorDetailedJsonArray.add(newErrorDetailedJsonObject);
                    errorList_log.add("当前设备编码[" + device_code + "]，故障信息[" + ng_message + "]，故障等级[" + priority + "]");
                }
            }
            newRequestDataJsonObject.put("error_detailed", newErrorDetailedJsonArray);

            IicpRequestBody newRequestBody = new IicpRequestBody();
            newRequestBody.setRequest_data(newRequestDataJsonObject);
            newRequestBody.setRequest_time(requestBody.getRequest_time());
            newRequestBody.setRequest_code(requestBody.getRequest_code());
            newRequestBody.setRequest_name(requestBody.getRequest_name());

            String postUrl = stationService.getExtendInterfaceUrl("1110");
            iicpResponseBody = stationService.sendMESReportPost(postUrl, newRequestBody, "1110");
            //打印日志----start
            String result = iicpResponseBody.getResponse_result();

            logStationNo = requestBody.getStationNo1();
            if (StringUtils.isEmpty(logStationNo)) {
                logStationNo = "XTJK";
            }
            keyFieldsMap.put("REQUEST_ID", requestBody.getRequest_code());
            keyFieldsMap.put("MODULE", "心跳");
            keyFieldsMap.put("DETAIL", errorList_log.toArray());

            replaceResult(iicpResponseBody);//转换异常码

            if ("0".equals(result)) {
                logMsg += "向中控子系统发送【分拣系统故障反馈)】成功";
                iicpResponseBody.setResponse_data(logMsg);
                log.info(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(newRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            } else {
                logMsg += "向中控子系统发送【分拣系统故障反馈】失败";
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(newRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            }
            //打印日志----end
        } catch (Exception e) {
            logMsg += "从内核系统接收【分拣系统故障反馈】报文内容错误";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(requestBody), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.17.分拣系统接收中控系统计数信号
     */
    @RequestMapping("/smallPartCount.do")
    @ResponseBody
    public IicpResponseBody smallPartCount(@RequestBody IicpRequestBody requestBody) {
        String interfaceUrl = "http://127.0.0.1/services/messer/v1/smallPartCount.do";
        requestBody.setRESEND_URL(interfaceUrl);
        requestBody.setResend_status(1); // 设置为不需要重发
        String requestDataStr = "";
        JSONObject requestDataJsonObject = null;
        String dataStr = "";
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(requestBody.getRequest_code());
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        iicpResponseBody.setResponse_result(0);
        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        try {
            List<Station> station1List = stationService.cloudStations(1, null, null,1);
            for (Station s : station1List) {
                if (Global.stationType_1101 == s.getStationType()) {
                    logStationNo = s.getStationNo();
                    break;
                }
            }

            //数据验证----start
            dataStr = JSON.toJSONString(requestBody, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            requestDataStr = JSON.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
            JSONObject request_data = JSON.parseObject(requestDataStr);

            //产线
            String production_line = request_data.getString("production_line");
            //任务号
            String mission_no = request_data.getString("mission_no");
            keyFieldsMap.put("TASK_NO", mission_no);
            //是否计数完成状态（默认0，1：计数完成，2：强制完成）
            String status = request_data.getString("status");


            keyFieldsMap.put("REQUEST_ID", requestBody.getRequest_code());
            keyFieldsMap.put("TASK_NO", mission_no);

            if (StringUtils.isEmpty(mission_no)) {
                logMsg += "从中控子系统接收【计数信号】任务编号（mission_no）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            Tasks sanyMission = receiveTaskService.findByField("task_no", mission_no);
            if (sanyMission == null) {
                logMsg += "从中控子系统接收【计数信号】任务编号（mission_no）不存在";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            keyFieldsMap.put("casing_model", sanyMission.getCasing_model());
            //keyFieldsMap.put("steel_station", sanyMission.getStation_id());
            //非空校验
            if (StringUtils.isEmpty(production_line)) {
                logMsg += "从中控子系统接收【计数信号】产线代码（production_line）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (!production_line.equals(SysConfig.getString("production_line"))) {
                logMsg += "从中控子系统【接收计数信号】产线代码（production_line）与当前产线不一致";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (StringUtils.isEmpty(status)) {
                logMsg += "从中控子系统接收【计数信号】是否计数完成状态（status）不能为空";
                iicpResponseBody.setResponse_result(1);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }

            if (sanyMission.getTask_status() == -1) {
                logMsg += "从中控子系统接收【计数信号】任务编号（mission_no）未到达钢板规整工位";
                iicpResponseBody.setResponse_result(70);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            if (!status.equals("0") && !status.equals("1") && !status.equals("2")) {
                logMsg += "从中控子系统接收【计数信号】是否计数完成状态（status）只能是0、1、2";
                iicpResponseBody.setResponse_result(71);
                iicpResponseBody.setResponse_data(logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                        JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.QuoteFieldNames), keyFieldsMap));
                return iicpResponseBody;
            }
            //数据验证----end

            requestDataStr = JSONObject.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue);
            //①　获取入参中“任务编号”。
            //②　从redis缓存中“iicpWeb:robotSortingStation:readyTaskInfo”
            String readyTaskInfo = StringUtils.getStringValue(redisService.get("iicpWeb:robotSortingStation:readyTaskInfo"));
            // 获取“分拣系统接收分拣工位开始分拣”的即将就位任务信息数据
            // 。如果即将就位任务信息数据不存在，将本入参任务编号存入redis缓存“iicpWeb:robotSortingStation:plcCountTaskNumber”中,结束逻辑。
            if (StringUtils.isEmpty(readyTaskInfo)) {
                redisService.set("iicpWeb:robotSortingStation:plcCountTaskNumber", mission_no);
            } else {

                //如果即将就位任务信息数据存在，
                // 从中获取“任务编号”。如果即将就位任务信息数据中任务编号与入参“任务编号”相同，
                // 则从“iicpWeb:robotSortingStation:readyTaskInfo”中获取任务编号、套料图型号、分拣工位号、
                // 任务类型等调用核心“接收钢板就位”接口。
                // 如果不相同，将本接口入参存入redis缓存“iicpWeb:robotSortingStation:plcCountTaskNumber”可就位任务编号中，结束逻辑。
                JSONObject jsonObject = JSONObject.parseObject(readyTaskInfo);
                String missionNo = jsonObject.getString("mission_no");
                if (mission_no.equals(missionNo)) {
                    JSONObject requestDetailsJson = new JSONObject();
                    requestDetailsJson.put("task_no", jsonObject.get("mission_no"));
                    requestDetailsJson.put("casing_model", jsonObject.get("casing_model"));
                    Object station_no = jsonObject.get("station_no");
                    requestDetailsJson.put("station_no", station_no);
                    requestBody.setRequest_data(requestDetailsJson);

                    iicpResponseBody = startSortTaskController.startSortTask(requestBody);

                    String str = iicpResponseBody.getResponse_data().toString();
                    replaceResult(iicpResponseBody);//转换异常码
                    String replace = replace(str, 0);
                    iicpResponseBody.setResponse_data(replace);

                    if ("从中控子系统【接收分拣任务开始信号】调用分拣完成报工接口".equals(str)) {
                        iicpResponseBody.setResponse_result(0);
                        logMsg += "从中控子系统成功接收【计数信号】没有需要在此工位进行分拣的工件";
                        log.info(logService.formatMap(logMsg, logStationNo,
                                dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    } else {
                        String result = iicpResponseBody.getResponse_result();
                        if ("0".equals(result)) {
                            logMsg += "从中控子系统接收【计数信号】成功";
                            iicpResponseBody.setResponse_result(0);
                            iicpResponseBody.setResponse_data(logMsg);
                            log.info(logService.formatMap(logMsg, logStationNo, dataStr +
                                    JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                            SerializerFeature.QuoteFieldNames), keyFieldsMap));
                        } else {
                            logMsg += iicpResponseBody.getResponse_data().toString();
                            log.error(logService.formatMap(logMsg, logStationNo, dataStr +
                                    JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                            SerializerFeature.QuoteFieldNames), keyFieldsMap));
                        }
                    }
                    return iicpResponseBody;
                } else {
                    redisService.set("iicpWeb:robotSortingStation:plcCountTaskNumber", mission_no);
                }
            }
            logMsg += "从中控子系统接收【计数信号】成功";
          /*  log.info(logService.formatMap(logMsg, logStationNo,
                    dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));*/
            paramsService.writeLogInfo(logMsg,logStationNo,dataStr, JSON.toJSONString(iicpResponseBody),keyFieldsMap,0,100L);
            iicpResponseBody.setResponse_result(0);
            iicpResponseBody.setResponse_data("计数信号处理完成");
        } catch (Exception e) {
            e.printStackTrace();
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data("处理计数信号异常");
            logMsg += "从中控子系统接收【计数信号】处理异常";
//            log.error(logService.formatMap(logMsg, logStationNo,
//                    dataStr + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            paramsService.writeLogInfo(logMsg,logStationNo,dataStr, JSON.toJSONString(iicpResponseBody),keyFieldsMap,2,100L,e);

        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * 1.1.18.中控系统接收分拣系统单张钢板码盘完成报工
     */
    @RequestMapping("/reportSingleTaskPalletizingComplete.do")
    @ResponseBody
    public IicpResponseBody singleTaskPalletizingComplete(@RequestBody IicpRequestBody requestBody) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        Map<String, Object> keyMap = new LinkedHashMap<String, Object>();

        String requestDataStr = "";
        JSONObject requestDataJsonObject = null;
        try {
            requestDataStr = JSONObject.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue);
            requestDataJsonObject = JSON.parseObject(requestDataStr);

            JSONObject newRequestDataJsonObject = new JSONObject();
            newRequestDataJsonObject.put("production_line", SysConfig.getString("production_line"));
            newRequestDataJsonObject.put("device_code", SysConfig.getString("device_code"));
            JSONArray missionListJsonArray = new JSONArray();
            JSONArray taskJsonArray = requestDataJsonObject.getJSONArray("tasks");
            if (taskJsonArray != null && !taskJsonArray.isEmpty()) {
                for (int i = 0; i < taskJsonArray.size(); i++) {
                    JSONObject taskJsonObject = taskJsonArray.getJSONObject(i);
                    JSONObject newMissionJsonObject = new JSONObject();
                    newMissionJsonObject.put("mission_no", taskJsonObject.getString("task_no"));
                    newMissionJsonObject.put("casing_model", taskJsonObject.getString("casing_model"));
                    newMissionJsonObject.put("plate_no", "");
                    missionListJsonArray.add(newMissionJsonObject);
                }
            }
            newRequestDataJsonObject.put("mission_list", missionListJsonArray);


            IicpRequestBody newRequestBody = new IicpRequestBody();
            newRequestBody.setRequest_data(newRequestDataJsonObject);
            newRequestBody.setRequest_time(requestBody.getRequest_time());
            newRequestBody.setRequest_code(requestBody.getRequest_code());
            newRequestBody.setRequest_name(requestBody.getRequest_name());

            String postUrl = stationService.getExtendInterfaceUrl("1114");
            iicpResponseBody = stationService.sendMESReportPost(postUrl, newRequestBody, "1114");
            //打印日志----start
            String result = iicpResponseBody.getResponse_result();

            logStationNo = requestBody.getStationNo1();
            if (StringUtils.isEmpty(logStationNo)) {
                logStationNo = "XTJK";
            }
            if ("0".equals(result)) {
                logMsg += "向中控子系统成功发送【单张钢板码盘完成】";
                log.info(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(newRequestBody) + JSON.toJSONString(iicpResponseBody), null));
            } else {
                logMsg += "向中控子系统发送【单张钢板码盘完成】通信失败";
                Map<String, Object> map = new HashMap<String,Object>();
                map.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,postUrl));
                log.error(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(newRequestBody) +  ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), map));
            }
            //打印日志----end
            String responseDataStr = iicpResponseBody.getResponse_data().toString();
            replaceResult(iicpResponseBody);//转换异常码
            responseDataStr = replace(responseDataStr, 1);
            iicpResponseBody.setResponse_data(responseDataStr);

        } catch (Exception e) {
            logMsg += "从内核系统接收【分拣系统单张钢板码盘完成报工】报文内容错误";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyMap, JSON.toJSONString(requestBody), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }


    /**
     * 1.1.19.中控接收分拣系统已使用打码内容
     */
    @RequestMapping("/reportUsedCodingContent.do")
    @ResponseBody
    public IicpResponseBody reportUsedCodingContent(@RequestBody IicpRequestBody requestBody) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        String requestDataStr = "";
        JSONObject requestDataJsonObject = null;
        try {
            requestDataStr = JSONObject.toJSONString(requestBody.getRequest_data(), SerializerFeature.WriteMapNullValue);
            requestDataJsonObject = JSON.parseObject(requestDataStr);
        } catch (Exception e) {
            logMsg += "从内核系统接收【分拣系统已使用打码内容】报文内容错误";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(requestBody), iicpResponseBody);
        }
        try {
            JSONObject newRequestDataJsonObject = new JSONObject();
            newRequestDataJsonObject.put("production_line", SysConfig.getString("production_line"));
            newRequestDataJsonObject.put("device_code", SysConfig.getString("device_code"));


            JSONArray missionListJsonArray = new JSONArray();
            JSONObject newMissionJsonObject = new JSONObject();
            newMissionJsonObject.put("mission_no", requestDataJsonObject.getString("task_no"));
            newMissionJsonObject.put("casing_model", requestDataJsonObject.getString("casing_model"));
            newMissionJsonObject.put("plate_no", requestDataJsonObject.getString("task_no"));

            JSONArray partListJsonArray = new JSONArray();

            JSONArray codeContentsJsonArray = requestDataJsonObject.getJSONArray("code_contents");
            String taskNo = "";
            String casingModel = "";
            if (codeContentsJsonArray != null && !codeContentsJsonArray.isEmpty()) {
                for (int i = 0; i < codeContentsJsonArray.size(); i++) {
                    JSONObject codeContentsJsonObject = codeContentsJsonArray.getJSONObject(i);
                    JSONObject partListJsonObject = new JSONObject();
                    partListJsonObject.put("qr_code", codeContentsJsonObject.getString("graph_code_content"));
                    partListJsonArray.add(partListJsonObject);
                }
            }
            newMissionJsonObject.put("part_list", partListJsonArray);
            missionListJsonArray.add(newMissionJsonObject);
            newRequestDataJsonObject.put("mission_list", missionListJsonArray);

            IicpRequestBody newRequestBody = new IicpRequestBody();
            newRequestBody.setRequest_data(newRequestDataJsonObject);
            newRequestBody.setRequest_time(requestBody.getRequest_time());
            newRequestBody.setRequest_code(requestBody.getRequest_code());
            newRequestBody.setRequest_name(requestBody.getRequest_name());

            String postUrl = stationService.getExtendInterfaceUrl("1111");
            iicpResponseBody = stationService.sendMESReportPost(postUrl, newRequestBody, "1111");
            //打印日志----start
            String result = iicpResponseBody.getResponse_result();

            logStationNo = requestBody.getStationNo1();
            if (StringUtils.isEmpty(logStationNo)) {
                logStationNo = "XTJK";
            }
            keyFieldsMap.put("REQUEST_ID", requestBody.getRequest_code());
            keyFieldsMap.put("TASK_NO", taskNo);
            keyFieldsMap.put("CASING_MODEL", casingModel);
            if ("0".equals(result)) {
                logMsg += "向中控子系统成功发送【已使用打码内容】";
                log.info(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(newRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
            } else {
                keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,postUrl));
                logMsg += "向中控子系统发送【已使用打码内容】下发失败";
                log.error(logService.formatMap(logMsg, logStationNo,
                        JSON.toJSONString(newRequestBody) +  ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
            }
            //打印日志----end
            // String responseDataStr = iicpResponseBody.getResponse_data().toString();
            replaceResult(iicpResponseBody);//转换异常码
            // responseDataStr = replace(responseDataStr,1);
            iicpResponseBody.setResponse_data(JSON.toJSONString(iicpResponseBody.getResponse_data()));
        } catch (Exception e) {
            e.printStackTrace();
            logMsg += "从内核系统接收【分拣系统已使用打码内容】异常";
            iicpResponseBody.setResponse_data(logMsg);
            iicpResponseBody.setResponse_result(1);// 0成功  1 失败
            logException(logStationNo, e, logMsg, 1, keyFieldsMap, JSON.toJSONString(requestBody), iicpResponseBody);
        } finally {
            return iicpResponseBody;
        }
    }

    /**
     * key 太重字段  value 内核系统字段
     * type = 1 str.replace(key,value);
     * type = 0 str.replace(value,key);
     */
    public String replace(String str, int type) {
        Map<String, String> responseDataMap = new HashMap<>();
        responseDataMap.put("mission_list", "tasks");
        responseDataMap.put("mission_no", "task_no");
        responseDataMap.put("casing_model", "casing_model");
        responseDataMap.put("part_list", "code_contents");
        responseDataMap.put("qr_code", "graph_code_content");
        responseDataMap.put("ngType", "ng_type");
        responseDataMap.put("ngMessage", "ng_message");
        responseDataMap.put("initPallets", "take_away_pallets");
        responseDataMap.put("pallet_place_no", "pallet_position_no");
        responseDataMap.put("pallet_id", "pallet_no");
        responseDataMap.put("craft_rounting", "process_route");
        responseDataMap.put("steel_height", "steel_length");
        responseDataMap.put("casing_url", "casing_local_url");
        for (Map.Entry<String, String> entry : responseDataMap.entrySet()) {
            String key = type == 0 ? entry.getValue() : entry.getKey();
            String value = type == 0 ? entry.getKey() : entry.getValue();
            if (str.contains(key)) {
                str = str.replace(key, value);
            }
        }
        return str;
    }


    public void replaceResult(IicpResponseBody iicpResponseBody) {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        map.put("未找到2...", 2);//TODO
        map.put("未找到4...", 4);//TODO
        map.put("未找到5...", 5);//TODO
        map.put("未找到7...", 7);//TODO
        map.put("未找到8...", 8);//TODO
        map.put("未找到9...", 9);//TODO
        map.put("未找到10...", 10);//TODO
        map.put("未找到21...", 21);//TODO
        map.put("未找到22...", 22);//TODO
        map.put("未找到24...", 24);//TODO
        map.put("从中控子系统接收【接收钢板就位】当前工位已经有任务正在执行", 30);
        map.put("未找到31...", 31);//TODO
        map.put("未找到32...", 32);//TODO
        map.put("从中控子系统接收【接收钢板就位】套料图型号与任务编号不一致", 33);
        map.put("未找到34...", 34);//TODO
        map.put("从中控子系统接收【接收钢板就位】套料图型号（casing_model）不存在", 35);
        map.put("从中控子系统接收【接收钢板就位】套料图型号（casing_model）正在解析中或解析失败，不能下发任务", 36);
        map.put("未找到37...", 37);//TODO
        map.put("未找到38...", 38);//TODO
        map.put("未找到40...", 40);//TODO
        map.put("未找到41...", 41);//TODO
        map.put("从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）不存在", 50);//TODO 和打码重复
        map.put("从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）正在码盘中", 52);//TODO 和打码重复
        map.put("从中控子系统接收【接收虚拟钢板就位】分拣批次号（sort_batch_no）仍在分拣中", 51);//TODO 和打码重复
        map.put("从中控子系统接收【托盘就绪信号】托盘位置编号（pallet_position_no）重复", 60);
        map.put("未找到61...", 61);//TODO
        map.put("从中控子系统接收【托盘就绪信号】托盘位置编号（pallet_position_no）已存在托盘", 62);
        map.put("从中控子系统接收【托盘就绪信号】托盘编号（pallet_no）已就绪", 63);
        map.put("未找到64...", 64);//TODO
        map.put("未找到70...", 70);//TODO
        map.put("未找到71...", 71);//TODO
        map.put("未找到80...", 80);//TODO
        map.put("未找到81", 81);//TODO
        map.put("待添加82...", 82);//TODO
        map.put("未找到83", 83);//TODO
        map.put("未找到84...", 84);//TODO
        map.put("未找到85...", 85);//TODO
        map.put("从中控子系统接收【下发图纸任务】套料图文件下载路径（casing_url）不能为空", 3);
        map.put("从中控子系统接收【下发图纸任务】明码内容（graph_code_content）不能为空", 6);
        map.put("从中控子系统接收【通知钢板到达缓存工位】任务编号（task_no）不存在", 20);
        map.put("从中控子系统接收【通知钢板到达缓存工位】套料图型号（casing_model）正在解析中或解析失败，不能下发任务", 23);

        for (String key : map.keySet()) {
            String response_data = iicpResponseBody.getResponse_data().toString();
            if (key.equals(response_data)) {
                iicpResponseBody.setResponse_result(map.get(key));
            }
        }
    }

    /**
     * 通过产线获取以下参数值
     *
     * @return * 桁架分拣工位1
     * * 桁架分拣工位2
     * * 机器人分拣工位1
     * * 机器人分拣工位2
     * * 打码工位1
     * * 打码工位2
     */
    public static JSONObject getStationByProductionLine(String productionLine) {
        JSONObject obj = new JSONObject();
        switch (productionLine) {
            case "A":
                obj.put("truss_station1", "A302");
                obj.put("truss_station2", "A303");
                obj.put("robot_station1", "A301_01");
                obj.put("robot_station2", "A301_02");
                obj.put("coding_station1", "AC31");
                obj.put("coding_station2", "AC32");
                obj.put("coding_virtual_station", "A904");
                obj.put("robot_virtual_station", "A711");
                obj.put("pallet1", "APV1");
                obj.put("pallet2", "APV2");
                obj.put("L1", "AL01");
                obj.put("L2", "AL02");
                break;
            case "B":
                obj.put("truss_station1", "B302");
                obj.put("truss_station2", "B303");
                obj.put("robot_station1", "B301_01");
                obj.put("robot_station2", "B301_02");
                obj.put("coding_station1", "BC31");
                obj.put("coding_station2", "BC32");
                obj.put("coding_virtual_station", "B904");
                obj.put("robot_virtual_station", "B711");
                obj.put("pallet1", "BPV1");
                obj.put("pallet2", "BPV2");
                obj.put("L1", "BL01");
                obj.put("L2", "BL02");
                break;
            //待扩展
            default:
        }
        return obj;
    }

    public String getPalletPalletizingStation(String pallet) {
        String stationNo1 = "XTJK";
        if (StringUtils.isNotEmpty(pallet)) {
            StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet);
            if (stationPalletRelation != null) {
                Station station = stationService.getStationByNo(stationPalletRelation.getStationId());
                if (station != null) {
                    stationNo1 = station.getStationNoL1();
                }
            }
        }
        return stationNo1;
    }

    public Map<String, String> getFtpUserNameAndPassword() {
        String filePath = "D:\\website\\iicpService\\iicpService.ini";
        INIFileReader.readINIFile(filePath);
        String userName = INIFileReader.getProperty("drawing.part.centerControl.ftpUser");
        String password = INIFileReader.getProperty("drawing.part.centerControl.ftpPassword");
        Map<String, String> resultMap = new HashMap<>();
        resultMap.put("userName", userName);
        resultMap.put("password", password);
        return resultMap;
    }


    /**
     * 当第一个虚拟托盘需要步进但是第二个虚拟托盘就绪并且是空托盘时，手动将第二个虚拟托盘更换时，查询Redis中是否有第一个虚拟托盘的步进信息，如果有就调用第一个虚拟托盘的步进
     *
     * @param pallet_position_no
     */
    public void palletStep(String pallet_position_no) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();

        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        sanyRequestBody.setRequest_code(UUIDGenerator.getUUID());
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        sanyRequestBody.setRequest_time(dateFormat.format(new Date()));
        sanyRequestBody.setRequest_name("中控系统接收桁架分拣工位虚拟托盘步进");
        String key = Global.redis_virtualPalletStep;
        String portUrl = paramsService.getExtendInterfaceUrl("3103");
        StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_no);
        Station stationByNo = stationService.getStationByNo(stationPalletRelation.getStationId());

        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("module", "中控系统");
        keyFieldsMap.put("station_no2", stationByNo.getParentId() + "," + stationByNo.getStationShortName());
        String logStationNo = "XTJK";
        //④　如果三级工位实体中是否桁架分拣2工位为true，从redis缓存中获取“iicpWeb:trussSortingStation1:virtualPalletStep”的值，
        if (stationByNo.getIsTrussSorting2Type()) {
            JSONArray virtualPallet1Map = (JSONArray) redisService.get(key);
            try {
                // // 如果存在数据，将当前批次对应报文与缓存中报文全部向中控发送步进完成信号，清空redis缓存中“iicpWeb:trussSortingStation1:virtualPalletStep”的值。
                if (virtualPallet1Map != null && virtualPallet1Map.size() > 0) {
                    JSONObject jsonObject = virtualPallet1Map.getJSONObject(0);
                    String sort_batch_no = jsonObject.getString("sort_batch_no");
                    VirtualPallets virtualPallets = virtualPalletsService.findByID(sort_batch_no);
                    String pallet_position_no1 = virtualPallets.getPallet_position_no();
                    PalletPosition palletPosition = palletPositionService.findByID(pallet_position_no1);
                    StationPalletRelation stationPalletRelation1 = stationPalletRelationService.findByField("palletPositionId", pallet_position_no1);
                    Station station1 = stationService.getStationByNo(stationPalletRelation1.getStationId());
                    logStationNo = station1.getStationNoL1();
                    keyFieldsMap.put("virtual_steel_no", sort_batch_no);
                    keyFieldsMap.put("pallet_position_no", pallet_position_no1 + "," + palletPosition.getPallet_short_name());
                    // iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "发送步进完成信号");

                    sanyRequestBody.setRequest_data(virtualPallet1Map);
                    iicpResponseBody = stationService.sendMESReportPost(portUrl, sanyRequestBody, "3103");
                    if ("0".equals(iicpResponseBody.getResponse_result())) {
                      //  log.info(logService.formatMap("【转换】向中控子系统成功发送【步进完成信号】", logStationNo, JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                        paramsService.writeLogInfo("【转换】向中控子系统成功发送【步进完成信号】",logStationNo,JSON.toJSONString(sanyRequestBody), JSON.toJSONString(iicpResponseBody),keyFieldsMap,0,100L);
                        redisService.del(key);
                    } else {
                        keyFieldsMap.put("ERROR", iicpResponseBody.getResponse_data());
                        keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(iicpResponseBody,portUrl));
                        paramsService.writeLogInfo("【转换】向中控子系统发送【步进完成信号】通信失败",logStationNo,JSON.toJSONString(sanyRequestBody),  ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)),keyFieldsMap,2,100L);
                        //  log.error(logService.formatMap("【转换】向中控子系统发送【步进完成信号】通信失败", logStationNo, JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                    }

                    String  vp_pallet_id = jsonObject.getString("sort_batch_no");
                    String  mission_no = jsonObject.getString("mission_no");
                    String  casing_model = jsonObject.getString("casing_model");
                    String  steel_station_no = jsonObject.getString("steel_station_no");
                    Tasks taskParam = receiveTaskService.findByID(mission_no);
                    sortingCompletedStationService.stationCompletionReport(taskParam.getTask_group_no(),  steel_station_no,  casing_model,1);
                }

            } catch (Exception e) {
                keyFieldsMap.put("ERROR", e.getMessage());
                log.error(logService.formatMap("【转换】向中控子系统发送【步进完成信号】数据异常", logStationNo, JSON.toJSONString(sanyRequestBody), keyFieldsMap));
            }
        }
    }

    //模拟反馈套料图解析结果拓展接口
    @RequestMapping("/getReceiveDrawingAnalysis.do")
    @ResponseBody
    public IicpResponseBody getReceiveDrawingAnalysis(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收反馈套料图解析结果");
        return responseBody;

    }

}
