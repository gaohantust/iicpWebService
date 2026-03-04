package com.tjpd.sortingMatching.vision.visionReceiveService;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.synxfj.PrintPalletContentService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.domain.UnSortPartsTemp;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.service.UnSortPartsTempService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author maohaiyang
 * @date 2023/11/16
 */
@Service
public class VisionReceiveService extends DefaultVisionSenderService {
    @Autowired
    private StationService stationService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService partRealtimesService;
    @Autowired
    private UnSortPartsTempService unSortPartsTempService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;


    //打印日志相关------------------------开始
    protected final static Logger log = LoggerFactory.getLogger(PrintPalletContentService.class);
    private LogService logService = new LogService();
    //打印日志相关------------------------结束

    /**
     * @param data            视觉文件内容
     * @param atomicReference
     * @return
     * @desc 3.6.4.宁乡机器人分拣getPart的转换方法
     */

    public JSONObject synxfjProcessGetPart(JSONObject data, AtomicReference<String> atomicReference){
        //{
        //  "sort_no":12,
        //  "station":"STZ1104",
        //  "model":"J231013HG706A09",
        //  "is_needed_pallet":false
        // }
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logStationNo = "XTJK";
        //(1)	获取二级工位编号
        String station_no2 = data.getString("station");
        if (StringUtils.isEmpty(station_no2)) {
            log.error(logService.formatMap("【转换】从视觉子系统【接收视觉系统工件信息的数据接口】钢板工位号（station）不能为空", logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            return null;
        }
        //(2)	验证二级工位信息是否存在。
        Station station2 = stationService.getStationByNo(station_no2);

        if (station2 == null) {
            log.error(logService.formatMap("【转换】从视觉子系统【接收视觉系统工件信息的数据接口】钢板工位号（station）不存在", logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return null;
        }
        atomicReference.set(station2.getStationNoL1());
        if (station2.getIsRobotLineType()&&station2.getIsSortingType()&&!station2.getHasRealPallets()){//是机器人小件线，是分拣工位并且没有实物托盘
            //获取工件序号
            String sort_no = data.getString("sort_no");
            if (StringUtils.isEmpty(sort_no)) {
                log.error(logService.formatMap("【转换】从视觉子系统【接收视觉系统工件信息的数据接口】工件序号（sort_no）不能为空", logStationNo,JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return null;
            }
            //获取套料图型号
            String model = data.getString("model");
            if (StringUtils.isEmpty(model)) {
                log.error(logService.formatMap("【转换】从视觉子系统【接收视觉系统工件信息的数据接口】套料图型号（model）不能为空", logStationNo,JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));

                return null;
            }
            //获取任务信息
            Tasks tasks = receiveTaskService.findBySto2AndStatus(station_no2, 1);
            String taskNo = "";
            if (tasks == null ) {
                log.error(logService.formatMap("【转换】从视觉子系统【接收视觉系统工件信息的数据接口】任务信息不存在", logStationNo,JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));

                return null;
            }
            taskNo = tasks.getTask_no();
            //(4)获取工件信息
            String robot_station = null;
            String steel_no = null;
            PalletPreAllocatePartRealtimes partRealtimes = partRealtimesService.findPartBySortNo(sort_no, model, station_no2, taskNo);
            if (partRealtimes == null) {
                log.debug(logService.formatMap("【转换】从视觉子系统【接收视觉系统工件信息的数据接口】工件信息在实时表中不存在", logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                UnSortPartsTemp unSortPartsTemp = unSortPartsTempService.findPartBySortNo(sort_no, model, station_no2, taskNo);
                if (unSortPartsTemp == null) {
                    // (4)如果获取数据为空记录错误日志。
                    log.error(logService.formatMap("【转换】从视觉子系统【接收视觉系统工件信息的数据接口】工件信息在不分拣工件临时表中不存在", logStationNo, JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), keyFieldsMap));

                    return null;
                }else{
                    robot_station = unSortPartsTemp.getSort_station();
                    steel_no = unSortPartsTemp.getTask_no();
                }
            }else{
                robot_station = partRealtimes.getSort_station();
                steel_no = partRealtimes.getTask_no();
            }
            // 给入参的视觉报文增加key为“station_sn” 值为第（2）步中获取的“station_sn”。
            data.put("station_sn", station2.getStationShortName());
            // 给入参的视觉报文增加key为“robot_station” 值为第（4）步中获取的“机器人/桁架分拣工位编号”的值。
            data.put("robot_station", robot_station);
            // (8)给入参的视觉报文增加key为“steel_no”，值为第（4）步中获取的“任务编号”的值。
            data.put("steel_no", steel_no);
            //(9)给入参的视觉报文增加key为“vision_share_path”，值空字符串。
            data.put("vision_share_path", "");
        }
        return data;
    }

    /**
     * @param object 视觉文件内容
     * @return
     * @desc 3.6.5.宁乡机器人分拣saveDetectionResult的转换方法
     */
    public JSONObject synxfjProcessSaveDetectionResult(JSONObject data,String fileName){
        JSONObject object = new JSONObject();
        if (data.containsKey("data")) {
             object = data.getJSONObject("data");
        }else {
            object = data;
        }
        if (data.containsKey("request_log_id")) {
            object.put("request_log_id",data.get("request_log_id"));
        }else {
            object.put("request_log_id", UUIDGenerator.getUUID().toUpperCase());
        }
        if (data.containsKey("request_file_time")){
            object.put("request_file_time",data.get("request_file_time"));
        }else {
            object.put("request_file_time",new Date().getTime());
        }
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logStationNo = "XTJK";
        //获取二级工位编号
        String stationNo2 = object.getString("station");
        if (!("".equals(stationNo2)) && stationNo2 != null){
            keyFieldsMap.put("STATION_NO2",stationNo2);
        }
        String steelNo = object.getString("steel_no");
        if (!("".equals(steelNo)) && steelNo != null){
            keyFieldsMap.put("TASK_NO",steelNo);
        }
        String casingModel = object.getString("model");
        if (!("".equals(casingModel)) && casingModel != null){
            keyFieldsMap.put("CASING_MODEL", casingModel);
        }
        String sortNo = object.getString("sort_no");
        if (!("".equals(casingModel)) && casingModel != null){
            keyFieldsMap.put("SORT_NUMBER",sortNo);
        }
        String partModel = object.getString("part_model");
        if (!("".equals(partModel)) && partModel != null){
            keyFieldsMap.put("PART_MODEL",partModel);
        }else {
            partModel = "";
        }
        String status = object.getString("sorted_status");
        if (!("".equals(status)) && status != null){
            String sorted_status = dictionaryService.replace("sorted_state", status);
            keyFieldsMap.put("SORTED_STATE",sorted_status);
        }
        String pallet = object.getString("pallet");
        if (!("".equals(pallet)) && pallet!= null){
            keyFieldsMap.put("PALLET_POSITION_NO", pallet);
        }
        StandardParts standardParts = standardPartsService.findByField("part_model", partModel);
        if (standardParts!=null){
            int size_type_no = standardParts.getSize_type_no();
            PartSizeType sizeTypeNo = partSizeTypeService.findByField("sizeTypeNo", size_type_no);
            String sizeTypeName = sizeTypeNo.getSizeTypeName();
            keyFieldsMap.put("SIZE_TYPE_NO",sizeTypeName);
        }
        keyFieldsMap.put("FILE",fileName);
        Station stationByNo;
        if (StringUtils.isEmpty(stationNo2)) {
            log.error(logService.formatMap("【转换】从视觉子系统【接收分拣结果或码盘结果】钢板工位号（station）不能为空", logStationNo,JSON.toJSONString(object, SerializerFeature.WriteMapNullValue),keyFieldsMap));
            return null;
        }else {
            stationByNo = stationService.getStationByNo(stationNo2);
            if (stationByNo == null) {
                log.error(logService.formatMap("【转换】从视觉子系统【接收分拣结果或码盘结果】钢板工位号（station）不存在", logStationNo, JSON.toJSONString(object, SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return null;
            }
            logStationNo = stationByNo.getParentId();
        }
        //验证二级工位信息是否存在
        String steel_no = "";
        if (stationByNo.getIsRobotLineType()&&stationByNo.getIsSortingType()&&!stationByNo.getHasRealPallets()){//是机器人小件线，是分拣工位并且没有实物托盘
            steel_no = StringUtils.getStringValue(object.get("steel_no"));
            if ("".equals(steel_no) || steel_no == null){
                log.error(logService.formatMap("【转换】从视觉子系统【接收分拣结果或码盘结果】任务编号（steel_no）不能为空",logStationNo,JSON.toJSONString(object, SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return null;
            }
            //(2)	获取套料图型号。
            String model = "";
            model = StringUtils.getStringValue(object.get("model"));
            if ("".equals(model)||model == null) {
                log.error(logService.formatMap("【转换】从视觉子系统【接收分拣结果或码盘结果】套料图型号（model）不能为空", logStationNo,JSON.toJSONString(object, SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return null;
            }/*else {
                PalletPreAllocatePartRealtimes PalletPreAllocatePartRealtimes2 = partRealtimesService.findByField("casing_model", model);
                if (PalletPreAllocatePartRealtimes2 == null){
                    log.error(logService.formatMap("【转换】从视觉子系统【接收分拣结果或码盘结果】套料图型号（model）不存在", logStationNo,JSON.toJSONString(object, SerializerFeature.WriteMapNullValue),keyFieldsMap));
                    return null;
                }
            }*/
            //(3)	获取工件序号。
            String sort_no = "";
            sort_no = StringUtils.getStringValue(object.get("sort_no"));
            if ("".equals(sort_no) || sort_no == null) {
                log.error(logService.formatMap("【转换】从视觉子系统【接收分拣结果或码盘结果】工件序号（sort_no）不能为空", logStationNo,JSON.toJSONString(object, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return null;
            }
            //(4)工件信息
            PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = partRealtimesService.findByModelSortnoSta2(sort_no, model, stationNo2, steel_no);
            if (palletPreAllocatePartRealtimes == null) {
                log.error(logService.formatMap("【转换】从视觉子系统【接收分拣结果或码盘结果】钢板工位号、套料图型号、任务编号、工件序号不匹配", logStationNo,JSON.toJSONString(object, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                return null;
            }
            String sort_station = palletPreAllocatePartRealtimes.getSort_station();//机器人/桁架分拣工位编号
            // (6)获取返回returnPart的id。根据任务编号、工件序号和停靠位从“已请求工件信息（托盘位置）未返回码盘结果表”的id   停靠位
            GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findIdByCondition(steel_no, sort_no, stationNo2);
            String id = "";
            if (gotPositionNotReturnResult !=null){
                id = gotPositionNotReturnResult.getId();
            }else {
                log.error(logService.formatMap("【转换】从视觉子系统【接收分拣结果或码盘结果】工件未进行分配，不可进行码放操作",logStationNo,JSON.toJSONString(object, SerializerFeature.WriteMapNullValue),keyFieldsMap));
                return null;
            }
            //声明报文内容对象
            JSONObject dataNew  = new JSONObject();
            dataNew.put("id", id);
            dataNew.put("steel_no", object.getString("steel_no"));
            dataNew.put("detection_time", object.getString("detection_time"));
            dataNew.put("station", sort_station);
            dataNew.put("steel_station", stationNo2);
            dataNew.put("model", model);
            dataNew.put("sort_no", sort_no);
            dataNew.put("part_model", object.getString("part_model"));
            dataNew.put("sorted_status", object.getString("sorted_status"));
            dataNew.put("pallet", null);
            dataNew.put("pallet_area_no", null);
            dataNew.put("pallet_id", null);
            dataNew.put("qr_code", null);
            dataNew.put("request_log_id",object.get("request_log_id"));
            dataNew.put("request_file_time",object.get("request_file_time"));
            // String request_log_id = data.getString("request_log_id");
            // Long request_file_time = data.getLong("request_file_time");

            //将入参视觉文件报文中的“data”，赋值为dataNew对象。
            //object.put("data",dataNew);
            keyFieldsMap.put("MODULE","分拣码盘记录");
            return dataNew;
        }
        keyFieldsMap.put("MODULE","分拣码盘记录");
        //(22)返回入参的视觉报文。
        return object;
    }
}
