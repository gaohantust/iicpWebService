package com.tjpd.matching.vision.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.matchingpartrealtimes.domain.MatchingPartRealtimes;
import com.tjpd.matching.matchingpartrealtimes.service.MatchingPartRealtimesService;
import com.tjpd.matching.sourcepallet.SourcePalletPartModelDetailService;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.tasktargetpallets.domain.TaskTargetPallets;
import com.tjpd.matching.tasktargetpallets.service.TaskTargetPalletsService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;

import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.casingPartSucker.domain.CasingPartSucker;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.standardPartFeatures.service.StandardPartFeaturesService;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSuckerSub;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerService;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerSubService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author maohaiyang
 * @date 2023/11/27
 */
@Service
public class GrabablePartDetailsService {
    @Autowired
    private StandardPartSuckerService standardPartSuckerService;
    @Autowired
    private SourcePalletPartModelDetailService sourcePalletPartModelDetailService;
    @Autowired
    private StandardPartFeaturesService partFeaturesService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private MatchingPartRealtimesService matchingPartRealtimesService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    @Autowired
    private StandardPartSuckerSubService standardPartSuckerSubService;
    @Autowired
    private CasingPartSuckerService casingPartSuckerService;
    @Autowired
    private ReceiveTaskService taskService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private TaskTargetPalletsService taskTargetPalletsService;

    //打印日志相关------------------------开始
    protected final static Logger log = LoggerFactory.getLogger(IdentifyPalletService.class);
    private LogService logService = new LogService();
    //打印日志相关------------------------结束

    /**
     * @desc 发送可抓取工件详细信息
     * @param standardPart 标准工件实体（非标件）
     * @param station3 三级工位实体
     * @param targetPalletBasic 目标托盘基础信息实体
     * @param sourcePalletBasic 来料托盘基础信息实体
     * @param palletPostStackPartId 托盘已码放工件信息表ID
     * @param partModelJsonObject 可抓取工件信息
     */
    public void grabablePartDetails(StandardParts standardPart,
                                    CasingPart casingPart,
                                    Station station3,
                                    PalletBasic targetPalletBasic,
                                    PalletBasic sourcePalletBasic,
                                    String palletPostStackPartId,
                                    JSONObject partModelJsonObject,
                                    JSONObject identifyPartModelJsonObject,
                                    StructureParts structureParts,
                                    String partModel) {
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        String logStationNo = "XTJK";

        String part_model = standardPart.getPart_model();
        String stationNoL1 = station3.getStationNoL1();
        if (StringUtils.isNotEmpty(stationNoL1)) {
            logStationNo = stationNoL1;
        }
        List<MatchingPartRealtimes> matchingPartRealtimesList = matchingPartRealtimesService.getMatchingPartRealtimes(
                partModel,null,null,station3.getStationNo(),
                sourcePalletBasic.getPallet_no(),targetPalletBasic.getPallet_no(),0,true);
        MatchingPartRealtimes matchingPartRealtimes = matchingPartRealtimesList.get(0);
        Integer sort_number = matchingPartRealtimes.getSort_number();
        String task_no = matchingPartRealtimes.getTask_no();
        keyFieldsMap.put("MODULE", "托盘记录");
        keyFieldsMap.put("TASK_NO", task_no);
        Tasks tasks = taskService.findByID(task_no);
        int task_type = tasks.getTask_type();
        keyFieldsMap.put("TASK_TYPE", task_type==1?"配盘":"合盘");
        keyFieldsMap.put("STATION_NO3", station3.getStationNo() + "," + station3.getStationShortName());
        String pallet_position_id = sourcePalletBasic.getPallet_position_id();
        PalletPosition sourcePalletPosition = palletPositionService.findByID(pallet_position_id);
        PalletPosition targetPalletPosition = palletPositionService.findByID(targetPalletBasic.getPallet_position_id());
        PalletType targetPalletType = palletTypeService.findByID(targetPalletBasic.getPallet_type_id());
        PalletType SourcePalletType = palletTypeService.findByID(sourcePalletBasic.getPallet_type_id());
        TaskTargetPallets taskTargetPallets = taskTargetPalletsService.findByField("target_pallet_no",targetPalletBasic.getPallet_no());
        keyFieldsMap.put("SOURCE_PALLET_POSITION_NO", pallet_position_id + "," + sourcePalletPosition.getPallet_short_name());
        keyFieldsMap.put("SOURCE_PALLET_NO", sourcePalletBasic.getPallet_no());
        keyFieldsMap.put("SOURCE_CCS_PALLET_NO", sourcePalletBasic.getCcs_pallet_no());

        keyFieldsMap.put("PALLET_POSITION_NO", targetPalletBasic.getPallet_position_id() + "," + targetPalletPosition.getPallet_short_name());
        keyFieldsMap.put("PALLET_NO", targetPalletBasic.getPallet_no());
        keyFieldsMap.put("CCS_PALLET_NO", targetPalletBasic.getCcs_pallet_no());
        keyFieldsMap.put("SORT_NUMBER", matchingPartRealtimes.getSort_number());
        keyFieldsMap.put("PART_MODEL", standardPart.getPart_model());
        if(task_type == 1){
            String detail = palletPositionService.getPalletDetailPre(targetPalletBasic.getPallet_position_id());
            String palletDetailStr = palletPositionService.getPalletDetail2(targetPalletBasic.getPallet_position_id(),keyFieldsMap,detail);
            keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
            if(StringUtils.isNotEmpty(palletPostStackPartId)){
                PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(palletPostStackPartId);
                if(palletPostStackPart != null){
                    String palletPartStr = palletPositionService.getPalletPart(targetPalletBasic.getPallet_position_id(),
                            palletPostStackPart.getPart_position_no()+"", UUIDGenerator.getUUID(),0);
                    keyFieldsMap.put("PALLET_PART", palletPartStr);
                }
            }
            keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
        }

        double height = partModelJsonObject.getDouble("height");

        //获取标准工件端拾器信息 suckList
        List<Map<String, Object>> suckList = standardPartSuckerService.getSuckList(part_model, stationNoL1);
        //获取标准工件打码位置信息列表 List<Map<String,Object>> partModelCodingList。

        List<Map<String, Object>> partModelCodingList = sourcePalletPartModelDetailService.getCodingListByPartModel(part_model);
        //获取标准工件特征点信息 partFeaturesList
        List<Map<String, Object>> partFeaturesList = partFeaturesService.getPartFeatures(part_model);
        PalletPostStackPart palletPostStackPart = null;
        PalletPreStackPart palletPreStackPart = null;
        if(casingPart == null){
            //获取 托盘已码放工件信息 palletPostStackPart
            palletPostStackPart = palletPostStackPartService.findByID(palletPostStackPartId);
            //获取托盘预码放工件信息 palletPreStackPart
            palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPartId);
        }

        //（6）根据接口报文组织数据。
        JSONObject allDataObj = new JSONObject();
        JSONObject allDataObj2 = new JSONObject();

        //①　来料托盘信息  source_pallet_info 内容通过入参来料托盘基础信息实体sourcePalletBasic获取。
        JSONObject source_pallet_info = new JSONObject();
        source_pallet_info.put("source_pallet_position_no",pallet_position_id );
        source_pallet_info.put("source_pallet_no", sourcePalletBasic.getPallet_no());
        source_pallet_info.put("source_pallet_size_type_no", sourcePalletBasic.getPallet_type_id());
        source_pallet_info.put("source_pallet_sort_number", Integer.parseInt(sourcePalletPosition.getPallet_short_name()));

        //②　标准工件信息part_info内容通过入参标准工件实体standardPart获取。
        JSONObject part_info = new JSONObject();
        String imgPath = standardPart.getImage_path();
        String imageSuffix = imgPath.substring(imgPath.lastIndexOf("."),imgPath.length());
        if (partModel.contains("$$")){
            partModel = partModel.split("\\$\\$")[0];
        }
        part_info.put("part_model", partModel);
        part_info.put("sort_number", sort_number);

        part_info.put("girder_sync_flag",standardPart.getGrab_type() == 2?1:0);//是否双桁架联抬工件  1是，0否
        part_info.put("img_path ", partModel + imageSuffix);
        part_info.put("part_weight", standardPart.getPart_weight());
        part_info.put("part_thickness", standardPart.getPart_thickness());
        part_info.put("part_size_type_no", standardPart.getSize_type_no());
        part_info.put("scaling_factor", 1);
        part_info.put("width_mm", standardPart.getPart_length());
        part_info.put("height_mm", standardPart.getPart_width());
        part_info.put("core_x_mm", standardPart.getCore_x_base_part());
        part_info.put("core_y_mm", standardPart.getCore_y_base_part());

        //工件的端拾器配置信息 suckers 内容通过 标准工件端拾器 信息suckList获取
        JSONArray suckers = new JSONArray();
        JSONArray suckers2 = new JSONArray();

        double grabXOnPallet = identifyPartModelJsonObject.getDoubleValue("grabXOnPallet");
        double grabYOnPallet = identifyPartModelJsonObject.getDoubleValue("grabYOnPallet");
        double grabAngle = identifyPartModelJsonObject.getDoubleValue("grabSuckerAngle");

        Map<String, Object> standPartSucker = suckList.get(0);
        double grab_x_mm = StringUtils.getDoubleValue(standPartSucker.get("grab_x"));
        double grab_y_mm = StringUtils.getDoubleValue(standPartSucker.get("grab_y"));
        double screw_config = StringUtils.getDoubleValue(standPartSucker.get("screw_distance"));
        int magnetic_force_grade = StringUtils.getIntegerValue(standPartSucker.get("magnetic_grade"));

        List<StandardPartSuckerSub> suckerSubList = standardPartSuckerSubService.findListByField("standard_part_sucker_id",
                StringUtils.getStringValue(standPartSucker.get("id")));
        long[] electric = {0,0,0,0,0,0,0,0};
        if (null != suckerSubList && suckerSubList.size() > 0) {
            for (StandardPartSuckerSub sub : suckerSubList) {
                long electrified3 = sub.getElectrified3();
                long electrified2 = sub.getElectrified2();
                long electrified1 = sub.getElectrified1();
                long electrified0 = sub.getElectrified0();
                if (1 == sub.getSlice_sort_number()) {
                    electric[0] = electrified3;
                    electric[1] = electrified2;
                    electric[2] = electrified1;
                    electric[3] = electrified0;
                } else if (2 == sub.getSlice_sort_number()) {
                    electric[4] = electrified3;
                    electric[5] = electrified2;
                    electric[6] = electrified1;
                    electric[7] = electrified0;
                }
            }
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("sucker_no", "");
        jsonObject.put("slide_no","");// 吸盘片编号，用于调试
        jsonObject.put("magnetic_tool_type","");// 端拾器类型，用于调试
        jsonObject.put("grab_x_mm",grab_x_mm);//基于标准工件左上角的抓取位置X坐标毫米值
        jsonObject.put("grab_y_mm",grab_y_mm);//基于标准工件左上角的抓取位置Y坐标毫米值
        jsonObject.put("grab_pallet_x_mm",grabXOnPallet);// 基于来料托盘左上角的抓取位置X坐标毫米值
        jsonObject.put("grab_pallet_y_mm",grabYOnPallet);// 基于来料托盘左上角的抓取位置Y坐标毫米值
        jsonObject.put("grab_rotation_angle",grabAngle);//抓取工件前端拾器旋转角度
        jsonObject.put("grab_pallet_h_mm",height);// 基于来料托盘底部的抓取高度mm值
        jsonObject.put("screw_config",screw_config);//丝杠长度
        jsonObject.put("cylinder_config", electric);// 吸柱通电情况
        jsonObject.put("magnetic_force_grade", magnetic_force_grade);//吸力档位
        suckers.add(jsonObject);

        double grab_x_mm2 = 0;
        double grab_y_mm2 = 0;
        if(standardPart.getGrab_type() == 2){

            double grabXOnPallet2 = identifyPartModelJsonObject.getDoubleValue("grabXOnPallet2");
            double grabYOnPallet2 = identifyPartModelJsonObject.getDoubleValue("grabYOnPallet2");
            double grabAngle2 = identifyPartModelJsonObject.getDoubleValue("grabSuckerAngle2");

            Map<String, Object> standPartSucker2 = suckList.get(1);
            grab_x_mm2 = StringUtils.getDoubleValue(standPartSucker2.get("grab_x"));
            grab_y_mm2 = StringUtils.getDoubleValue(standPartSucker2.get("grab_y"));
            double screw_config2 = StringUtils.getDoubleValue(standPartSucker2.get("screw_distance"));
            int magnetic_force_grade2 = StringUtils.getIntegerValue(standPartSucker2.get("magnetic_grade"));

            List<StandardPartSuckerSub> suckerSubList2 = standardPartSuckerSubService.findListByField("standard_part_sucker_id",
                    StringUtils.getStringValue(standPartSucker2.get("id")));
            long[] electric2 = {0,0,0,0,0,0,0,0};
            if (null != suckerSubList2 && suckerSubList2.size() > 0) {
                for (StandardPartSuckerSub sub : suckerSubList2) {
                    long electrified3 = sub.getElectrified3();
                    long electrified2 = sub.getElectrified2();
                    long electrified1 = sub.getElectrified1();
                    long electrified0 = sub.getElectrified0();
                    if (1 == sub.getSlice_sort_number()) {
                        electric2[0] = electrified3;
                        electric2[1] = electrified2;
                        electric2[2] = electrified1;
                        electric2[3] = electrified0;
                    } else if (2 == sub.getSlice_sort_number()) {
                        electric2[4] = electrified3;
                        electric2[5] = electrified2;
                        electric2[6] = electrified1;
                        electric2[7] = electrified0;
                    }
                }
            }
            JSONObject jsonObject2 = new JSONObject();
            jsonObject2.put("sucker_no", "");
            jsonObject2.put("slide_no","");// 吸盘片编号，用于调试
            jsonObject2.put("magnetic_tool_type","");// 端拾器类型，用于调试
            jsonObject2.put("grab_x_mm",grab_x_mm2);//基于标准工件左上角的抓取位置X坐标毫米值
            jsonObject2.put("grab_y_mm",grab_y_mm2);//基于标准工件左上角的抓取位置Y坐标毫米值
            jsonObject2.put("grab_pallet_x_mm",grabXOnPallet2);// 基于来料托盘左上角的抓取位置X坐标毫米值
            jsonObject2.put("grab_pallet_y_mm",grabYOnPallet2);// 基于来料托盘左上角的抓取位置Y坐标毫米值
            jsonObject2.put("grab_rotation_angle",grabAngle2);//抓取工件前端拾器旋转角度
            jsonObject2.put("grab_pallet_h_mm",height);// 基于来料托盘底部的抓取高度mm值
            jsonObject2.put("screw_config",screw_config2);//丝杠长度
            jsonObject2.put("cylinder_config", electric2);// 吸柱通电情况
            jsonObject2.put("magnetic_force_grade", magnetic_force_grade2);//吸力档位
            suckers2.add(jsonObject2);
        }


        //④　局部识别特征点位置信息 feature_points 内容通过标准工件特征点信息 partFeaturesList 获取。
        JSONArray feature_points = new JSONArray();
        for (Map<String, Object> map : partFeaturesList) {
            JSONObject featureJsonObject = new JSONObject();
            featureJsonObject.put("feature_x_mm", map.get("left_top_x_part"));
            featureJsonObject.put("feature_y_mm", map.get("left_top_y_part"));
            feature_points.add(featureJsonObject);
        }
        //⑤　打码位置和打码内容信息 codings 内容通过标准工件打码位置信息列表  partModelCodingList 获取。
        JSONArray codings = new JSONArray();
        for (Map<String, Object> map : partModelCodingList) {
            JSONObject codingsJsonObject = new JSONObject();
            String graph_code_content = StringUtils.getStringValue(map.get("graph_code_content"));
            String plain_code_content = StringUtils.getStringValue(map.get("plain_code_content"));
            if (StringUtils.isNotEmpty(graph_code_content)) {
                codingsJsonObject.put("code_content", graph_code_content.split(","));
            }
            if (StringUtils.isNotEmpty(plain_code_content)) {
                codingsJsonObject.put("code_content", plain_code_content.split(","));
            }
            codingsJsonObject.put("code_x_mm", map.get("code_x_part"));
            codingsJsonObject.put("code_y_mm", map.get("code_y_part"));
            codings.add(codingsJsonObject);
        }
        //⑥　目标托盘信息target_pallet_info内容通过入参“目标托盘基础信息实体”targetPalletBasic、“托盘已码放工件信息” palletPostStackPart 和“
        // 托盘预码放工件信息” palletPreStackPart 获取。
        JSONObject target_pallet_info = new JSONObject();
        target_pallet_info.put("target_pallet_no", targetPalletBasic.getPallet_no());
        target_pallet_info.put("target_pallet_position_no", targetPalletBasic.getPallet_position_id());
        target_pallet_info.put("target_pallet_size_type_no", targetPalletBasic.getPallet_type_id());
        target_pallet_info.put("is_first_used", targetPalletBasic.getIs_first_use());
        target_pallet_info.put("target_pallet_sort_number", Integer.parseInt(targetPalletPosition.getPallet_short_name()));
        target_pallet_info.put("pallet_post_stack_part_id", palletPostStackPartId);

        List<CasingPartSucker> casingPartSuckerList = new ArrayList<>();
        double palletReadyAngle = taskTargetPallets.getPallet_ready_angle() == null ? 0 : taskTargetPallets.getPallet_ready_angle();
        if(casingPart == null){
            double[] putmmArray = getConverCoordinate(targetPalletType.getLength(),targetPalletType.getWidth(),
                    palletPreStackPart.getPut_x(),palletPreStackPart.getPut_y(),palletReadyAngle);
            double putAngle = palletPreStackPart.getPut_rotation_angle();
            if(standardPart.getGrab_type() != 2){
                putAngle = getConverAngle( palletPreStackPart.getPut_rotation_angle(),palletReadyAngle);
            }
            target_pallet_info.put("put_rotation_angle", putAngle);
            target_pallet_info.put("put_x_mm",putmmArray[0] );// 经过托盘旋转后的放置点位置X坐标毫米值
            target_pallet_info.put("put_y_mm",putmmArray[1] );// 经过托盘旋转后的放置点位置Y坐标毫米值
            target_pallet_info.put("put_height_mm",palletPreStackPart.getPut_height());// 端拾器放置高度mm值，即当前已码放工件高度再加一个工件的厚度
        }else{
            casingPartSuckerList = casingPartSuckerService.findListByField("casing_part_id",casingPart.getId());

            for(CasingPartSucker cps : casingPartSuckerList){
                if(cps.getSub_sucker_sort_number() == 0 || cps.getSub_sucker_sort_number() == 1){
                    double[] putmmArray = new double[2];
                    double putAngle = cps.getGrab_rotation_angle();
                    if(standardPart.getGrab_type() != 2){
                        putmmArray = getConverCoordinate(targetPalletType.getLength(),targetPalletType.getWidth(),
                                cps.getGrab_x_steel(),cps.getGrab_y_steel(),palletReadyAngle);
                        putAngle = getConverAngle(  cps.getGrab_rotation_angle(),palletReadyAngle);
                    }else{
                        putmmArray = getConverCoordinate(targetPalletType.getLength(),targetPalletType.getWidth(),
                                grab_x_mm,grab_y_mm,palletReadyAngle,casingPart,cps);
                    }
                    target_pallet_info.put("put_rotation_angle",  putAngle);
                    target_pallet_info.put("put_x_mm",putmmArray[0]);// 经过托盘旋转后的放置点位置X坐标毫米值
                    target_pallet_info.put("put_y_mm",putmmArray[1]);// 经过托盘旋转后的放置点位置Y坐标毫米值
                }
            }
            double partHeight = standardPart.getPart_thickness() * matchingPartRealtimes.getLayer_number();
            double stakeHeight = structureParts.getStake_height();
            double putHeight = stakeHeight < partHeight ? partHeight : stakeHeight;

            target_pallet_info.put("put_height_mm",putHeight);// 端拾器放置高度mm值，即当前已码放工件高度再加一个工件的厚度
        }



        JSONObject target_pallet_info2 = new JSONObject();
        target_pallet_info2.put("target_pallet_no", targetPalletBasic.getPallet_no());
        target_pallet_info2.put("target_pallet_position_no", targetPalletBasic.getPallet_position_id());
        target_pallet_info2.put("target_pallet_size_type_no", targetPalletBasic.getPallet_type_id());
        target_pallet_info2.put("is_first_used", targetPalletBasic.getIs_first_use());
        target_pallet_info2.put("target_pallet_sort_number", Integer.parseInt(targetPalletPosition.getPallet_short_name()));
        target_pallet_info2.put("pallet_post_stack_part_id", palletPostStackPartId);
        if(casingPart == null){
            double[] putmmArray = getConverCoordinate(targetPalletType.getLength(),targetPalletType.getWidth(),
                    palletPreStackPart.getPut_x2(),palletPreStackPart.getPut_y2(),palletReadyAngle);
            double putAngle = palletPreStackPart.getPut_rotation_angle();
            if(standardPart.getGrab_type() != 2){
                putAngle = getConverAngle( palletPreStackPart.getPut_rotation_angle(),palletReadyAngle);
            }
            target_pallet_info2.put("put_rotation_angle", putAngle);
            target_pallet_info2.put("put_x_mm",putmmArray[0]);// 经过托盘旋转后的放置点位置X坐标毫米值
            target_pallet_info2.put("put_y_mm",putmmArray[1]);// 经过托盘旋转后的放置点位置Y坐标毫米值
            target_pallet_info2.put("put_height_mm",palletPreStackPart.getPut_height());// 端拾器放置高度mm值，即当前已码放工件高度再加一个工件的厚度
        }else{

            for(CasingPartSucker cps : casingPartSuckerList){
                if(cps.getSub_sucker_sort_number() == 2){
                    double[] putmmArray = new double[2];
                    double putAngle = cps.getGrab_rotation_angle();
                    if(standardPart.getGrab_type() != 2){
                        putmmArray = getConverCoordinate(targetPalletType.getLength(),targetPalletType.getWidth(),
                                cps.getGrab_x_steel(),cps.getGrab_y_steel(),palletReadyAngle);
                        putAngle = getConverAngle(  cps.getGrab_rotation_angle(),palletReadyAngle);
                    }else{
                        putmmArray = getConverCoordinate(targetPalletType.getLength(),targetPalletType.getWidth(),
                                grab_x_mm2,grab_y_mm2,palletReadyAngle,casingPart,cps);
                    }
                    target_pallet_info2.put("put_rotation_angle",putAngle);
                    target_pallet_info2.put("put_x_mm",putmmArray[0]);// 经过托盘旋转后的放置点位置X坐标毫米值
                    target_pallet_info2.put("put_y_mm",putmmArray[1]);// 经过托盘旋转后的放置点位置Y坐标毫米值
                }
            }
            double partHeight = standardPart.getPart_thickness() * matchingPartRealtimes.getLayer_number();
            double stakeHeight = structureParts.getStake_height();
            double putHeight = stakeHeight < partHeight ? partHeight : stakeHeight;
            target_pallet_info2.put("put_height_mm",putHeight);// 端拾器放置高度mm值，即当前已码放工件高度再加一个工件的厚度
        }


        allDataObj.put("station_no3", station3.getStationNo());
        allDataObj.put("station_sort_number", station3.getSortNumber());
        allDataObj.put("source_pallet_info", source_pallet_info);
        allDataObj.put("part_info", part_info);
        allDataObj.put("feature_points", feature_points);
        allDataObj.put("codings", codings);
        allDataObj.put("web_share_path", standardPartSuckerSubService.getParam("local_share_folder"));
        if(taskTargetPallets.getPallet_ready_angle() != null && taskTargetPallets.getPallet_ready_angle() > 0
                && standardPart.getGrab_type() == 2 && casingPart == null){
            allDataObj.put("suckers", suckers2);
            allDataObj.put("target_pallet_info", target_pallet_info2);
        }else{
            allDataObj.put("suckers", suckers);
            allDataObj.put("target_pallet_info", target_pallet_info);
        }


        String jsonString = JSON.toJSONString(allDataObj);
        allDataObj2.put("station_no3", station3.getStationNo());
        allDataObj2.put("station_sort_number", station3.getSortNumber());
        allDataObj2.put("source_pallet_info", source_pallet_info);
        allDataObj2.put("part_info", part_info);
        allDataObj2.put("suckers", suckers2);
        allDataObj2.put("feature_points", feature_points);
        allDataObj2.put("codings", codings);
        allDataObj2.put("target_pallet_info", target_pallet_info2);
        allDataObj2.put("web_share_path", standardPartSuckerSubService.getParam("local_share_folder"));
        if(taskTargetPallets.getPallet_ready_angle() != null && taskTargetPallets.getPallet_ready_angle() > 0
                && standardPart.getGrab_type() == 2 && casingPart == null){
            allDataObj2.put("suckers", suckers);
            allDataObj2.put("target_pallet_info", target_pallet_info);
        }else{
            allDataObj2.put("suckers", suckers2);
            allDataObj2.put("target_pallet_info", target_pallet_info2);
        }
        String jsonString2 = JSON.toJSONString(allDataObj2);
        List<String> jsonStringList = new ArrayList<>();
        jsonStringList.add(jsonString);
        jsonStringList.add(jsonString2);
        //（7）向三级工位共享文件夹写“发送可抓取工件详细信息”JSON文件。
        /**
         * 如果三级工位为双桁架工位，
         * 通过“三级工位实体”的“双桁架使用的单桁架工位编号”属性值（多个工位编号时逗号分隔）获取双桁架对应的单桁架工位，
         * 将JSON文件放置到每一个单桁架工位视觉共享文件夹下。
         */
        boolean writeFlag = true;
        if (station3.getIsDoubleTruss()) {
            // 如果三级工位为双桁架工位，
            //通过“三级工位实体”的“双桁架使用的单桁架工位编号”属性值（多个工位编号时逗号分隔）获取双桁架对应的单桁架工位，
            //将JSON文件放置到每一个单桁架工位视觉共享文件夹下。
            String[] doubleTrussStationNos = station3.getSingleTrussStationNos().split(",");
            for (int i=0;i<doubleTrussStationNos.length;i++) {
                String stationNo = doubleTrussStationNos[i];
                long now = System.currentTimeMillis();
                SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
                String fileName = sdfsss.format(now)+ "_grabablePartDetails.json";
                Station stationByNo = palletPostStackPartService.getStationByNo(stationNo);
                String visionShareFolder = stationByNo.getVisionShareFolder();
                visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",stationByNo.getStationShortName());
                writeFlag = writeJsonFile(jsonStringList.get(i), visionShareFolder,fileName);
                keyFieldsMap.put("vision_share_folder",visionShareFolder);
                // 如果“发送可抓取工件详细信息”JSON报文文件写入成功
                if (writeFlag) {
                    keyFieldsMap.put("FILE", fileName);
                    log.info(logService.formatMap("向视觉子系统【发送可抓取工件详细信息】成功", logStationNo, jsonStringList.get(i), keyFieldsMap));
                }else {
                    keyFieldsMap.put("FILE", fileName);
                    //否则，记录日志“向视觉子系统【发送可抓取工件详细信息】写入文件失败”。*/
                    log.error(logService.formatMap("向视觉子系统【发送可抓取工件详细信息】写入文件失败", logStationNo, jsonStringList.get(i), keyFieldsMap));
                }
                if (!writeFlag) {
                    break;
                }
            }
        }else {
            /* 如果三级工位不为双桁架工位，将JSON文件放置到机器人或单桁架视觉共享文件夹。
           “发送可抓取工件详细信息”JSON报文文件名为{yyyyMMddHHmmssSSS}_grabablePartDetails.json*/
            long now = System.currentTimeMillis();
            SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            String fileName = sdfsss.format(now)+ "_grabablePartDetails.json";
            String visionShareFolder = station3.getVisionShareFolder();
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
            writeFlag = writeJsonFile(jsonStringList.get(0), visionShareFolder,fileName);
            // 如果“发送可抓取工件详细信息”JSON报文文件写入成功
            if (writeFlag) {
                keyFieldsMap.put("FILE", fileName);
                log.info(logService.formatMap("向视觉子系统【发送可抓取工件详细信息】成功", logStationNo, jsonStringList.get(0), keyFieldsMap));
            }else {
                keyFieldsMap.put("FILE", fileName);
                //否则，记录日志“向视觉子系统【发送可抓取工件详细信息】写入文件失败”。*/
                log.error(logService.formatMap("向视觉子系统【发送可抓取工件详细信息】写入文件失败", logStationNo, jsonStringList.get(0), keyFieldsMap));
            }
        }
    }
    //视觉共享文件夹添加json文件
    public boolean writeJsonFile(String jsonString, String visionShareFolder,String fileName) {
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


    private double[] getConverCoordinate(double palletLength,double palletWidth,double x,double y,double palletAngle){
        double[] result = new double[2];
        result[0] = x;
        result[1] = y;
       if(palletAngle == 90){
            result[0] = palletWidth - y;
            result[1] = x;
        }else if(palletAngle == 180){
            result[0] = palletLength - x;
            result[1] = palletWidth - y;
        }else if(palletAngle == 270){
            result[0] = y;
            result[1] = palletLength - x;
        }
       return result;
    }
    private double getConverAngle(double partAngle,double palletAngle){
        double result = partAngle;
        result = partAngle + palletAngle;
        if(result > 180){
            result = result - 360;
        }
        return result;
    }

    private double[] getConverCoordinate(double palletLength,double palletWidth,double x,double y,double palletAngle,CasingPart casingPart,CasingPartSucker cps){
        double[] result = new double[2];
        result[0] = x;
        result[1] = y;
        double leftTopX = casingPart.getLeft_top_x();
        double leftTopY = casingPart.getLeft_top_y();
        double partLength = casingPart.getPart_length();
        double partWidth = casingPart.getPart_width();
        double rightBottomX = leftTopX + partLength;
        double rightBottomY = leftTopY + partWidth;
        if(palletAngle == 180){
            result[0] = palletLength - rightBottomX + x;
            result[1] = palletWidth - rightBottomY + y;
        }else{
            result[0] = cps.getGrab_x_steel();
            result[1] = cps.getGrab_y_steel();
        }
        return result;
    }
}
