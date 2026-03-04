package com.tjpd.extension.synxfj;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.extension.tzfj.SortingSystemDataInterfaceTransitionController;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.ccs.receiveTask.controller.ReceiveTaskController;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.support.util.RedisUtil;
import com.tjpd.system.GlobalLock;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@Controller
@RequestMapping("/extension/synxfj/synxfjCommon")
public class SynxfjCommonController {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(SortingSystemDataInterfaceTransitionController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReceiveTaskController receiveTaskController;
    @Autowired
    private StationService stationService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private SynxfjPalletReadyService synxfjPalletReadyService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private CasingService casingService;


    /**
     * TZ 1.1.1.分拣系统接收钢板排版图
     *
     * @param data
     * @return
     */
    @RequestMapping("/autoReceiveTask.do")
    @ResponseBody
    public JSONObject autoReceiveTask(@RequestBody String data) {
        data = data.replaceAll("\n", "");

        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(UUIDGenerator.getUUID());
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        JSONObject object = new JSONObject();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();

        String logStationNo = "TZJX";
        String logMsg = "";
        JSONArray dataArr = null;
        String dataStr = "";
        logMsg += "";
        log.debug(logService.formatMap("从DIP系统接收【生产计划下发】成功接收请求", logStationNo, data, keyFieldsMap));
        try {
            //(1)获取任务列表对象。将入参对象转成数组对象。
            dataArr = JSON.parseArray(data);
//            dataStr = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue, SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty);
        } catch (Exception e) {
            logMsg = "【转换】从DIP系统接收【生产计划下发】报文内容错误";
            iicpResponseBody.setResponse_result(1);

            iicpResponseBody.setResponse_data(logMsg);
            if (iicpResponseBody.getResponse_result().equals("0")){
                object.put("RESULT", "S");
            }else {
                object.put("RESULT", "E");
            }
            object.put("MESSAGE", iicpResponseBody.getResponse_data());
            log.error(logService.formatMap(logMsg, logStationNo, data+JSON.toJSONString(object), keyFieldsMap));

            return object;
        }

        String productionLine = SysConfig.getString("production_line");//A小件线 B大件线
        if ("A".equals(productionLine)){
            productionLine = "K";
        }
        if ("B".equals(productionLine)) {
            productionLine = "J";
        }

        //(2)遍历任务列表。
        boolean returnMark = true;
        List<JSONObject> arrayList = new ArrayList<>();
        try {
            if (dataArr != null && dataArr.size() > 0) {

                ArrayList<String> nestIDArr = new ArrayList<>();
                keyFieldsMap.put("detail", "共计"+dataArr.size()+"个任务");
                log.info(logService.formatMap("从DIP系统接收【生产计划下发】开始处理", logStationNo, data, keyFieldsMap));
                keyFieldsMap.remove("detail");

                for (int i = 0; i < dataArr.size(); i++) {
                    returnMark = true;
                    //3)获取当前任务对象。
                    JSONObject jsonObject = dataArr.getJSONObject(i);
                    String State = jsonObject.getString("State");
                    String ProductionLineID = jsonObject.getString("ProductionLineID");//小件线是K 大件线是J
                    //1)获取套料图绝对路径。//4)获取任务编号。根据第1)步获取“NestID”属性值。
                    String nestID = jsonObject.getString("NestID");
                    nestIDArr.add(nestID);
                    object.put("NestID", nestIDArr.toArray());
                    String groupID = jsonObject.getString("GroupID");
                    keyFieldsMap.put("REQUEST_ID", nestID);
                    keyFieldsMap.put("task_no", nestID);
                    keyFieldsMap.put("casing_model", groupID);
                    if (StringUtils.isEmpty(ProductionLineID)){
                        logMsg = "【转换】从DIP系统接收【生产计划下发】当前任务生产线不能为空!";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        if (returnMark){
                            returnMark = false;
                        }
                        keyFieldsMap.put("ERROR","当前产线编码不能为空!");
//                        log.error(logService.formatMap(logMsg, logStationNo, data+JSON.toJSONString(object), keyFieldsMap));

                    }
                    if (!productionLine.equals(ProductionLineID)) {
                        logMsg = "【转换】从DIP系统接收【生产计划下发】当前任务不属于当前生产线!";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        if (returnMark){
                            returnMark = false;
                        }
                        if (!keyFieldsMap.containsKey("ERROR")){
                            keyFieldsMap.put("ERROR","当前任务不属于当前生产线!DIP系统提供的产线ID为：【"+ProductionLineID+"】当前系统产线ID为：【"+productionLine+"】");

                        }
//                        log.error(logService.formatMap(logMsg, logStationNo, data+JSON.toJSONString(object), keyFieldsMap));

                    }
                    boolean isSuccess = false;
                    if ("D".equals(State)) {
                        returnMark = false;
                        isSuccess = true;
                        logMsg = "【转换】从DIP系统接收【生产计划下发】当前套料图正在使用!无需处理";
                        iicpResponseBody.setResponse_result(1);
                        iicpResponseBody.setResponse_data(logMsg);
                        if (iicpResponseBody.getResponse_result().equals("0")){
                            object.put("RESULT", "S");
                        }else {
                            object.put("RESULT", "E");
                        }
                        object.put("MESSAGE", logMsg);

                        keyFieldsMap.put("detail","当前套料图正在使用!无需处理!");

                        log.warn(logService.formatMap(logMsg, logStationNo, data + JSONObject.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                    }
                    //开启线程处理图纸文件信息已经调用核心下发图纸
//                    JSONArray finalDataArr = dataArr;
                    if (returnMark){
                        log.info(logService.formatMap("【转换】从DIP系统接收【生产计划下发】开始处理任务", logStationNo, data+JSON.toJSONString(object), keyFieldsMap));
                    }else {
                        if (isSuccess){
                            log.warn(logService.formatMap("【转换】从DIP系统接收【生产计划下发】开始处理任务", logStationNo, data+JSON.toJSONString(object), keyFieldsMap));
                        }else {
                            log.error(logService.formatMap("【转换】从DIP系统接收【生产计划下发】开始处理任务", logStationNo, data+JSON.toJSONString(object), keyFieldsMap));

                        }
                    }

//                    String finalData = data;
//                    if (returnMark){
//                        new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                dealWithDrawings(jsonObject, finalData, logStationNo, keyFieldsMap);
//                            }
//                        }).start();
//                    }
                    if (returnMark){
                        JSONObject dataTemp = new JSONObject();
                        dataTemp.put("jsonObject", jsonObject);
                        dataTemp.put("logStationNo", logStationNo);
                        dataTemp.put("data", data);
                        dataTemp.put("keyFieldsMap", keyFieldsMap);
                        arrayList.add(dataTemp);
                    }
                    if (returnMark){
                        log.info(logService.formatMap("【转换】从DIP系统接收【生产计划下发】结束处理任务", logStationNo, data+JSON.toJSONString(object), keyFieldsMap));

                    }else {
                        if (isSuccess) {
                            log.warn(logService.formatMap("【转换】从DIP系统接收【生产计划下发】结束处理任务", logStationNo, data + JSON.toJSONString(object), keyFieldsMap));
                        } else {
                            log.error(logService.formatMap("【转换】从DIP系统接收【生产计划下发】结束处理任务", logStationNo, data + JSON.toJSONString(object), keyFieldsMap));
                        }
                    }
                    keyFieldsMap.remove("ERROR");
                }

            }
        } catch (Exception e) {
            iicpResponseBody.setResponse_result(1);
            iicpResponseBody.setResponse_data("【转换】从DIP系统接收【生产计划下发】处理异常");
            if (returnMark){
                returnMark = false;
            }
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("ERROR",e.getStackTrace());
            logMsg = "【转换】从DIP系统接收【生产计划下发】处理异常";
            log.debug(logService.formatMap(logMsg, logStationNo, JSONObject.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
        }
        if (returnMark){
            iicpResponseBody.setResponse_result(0);
        }else {
            iicpResponseBody.setResponse_result(1);
        }

        if (iicpResponseBody.getResponse_result().equals("0")){
            object.put("RESULT", "S");
        }else {
            object.put("RESULT", "E");
        }


        if ("0".equals(iicpResponseBody.getResponse_result())) {
            logMsg = "【转换】从DIP系统接收【生产计划下发】接收成功";
            object.put("MESSAGE", logMsg);
            log.info(logService.formatMap(logMsg, logStationNo, data + JSONObject.toJSONString(object, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
        } else {

            object.put("MESSAGE", iicpResponseBody.getResponse_data()==null?"转换】从DIP系统接收【生产计划下发】接收失败":iicpResponseBody.getResponse_data());
            logMsg = "【转换】从DIP系统接收【生产计划下发】接收失败";
            log.error(logService.formatMap(logMsg, logStationNo, data+ JSONObject.toJSONString(object, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
        }
        logMsg = "【转换】从DIP系统接收【生产计划下发】结束处理";
        log.info(logService.formatMap(logMsg, logStationNo, data+ JSONObject.toJSONString(object, SerializerFeature.WriteMapNullValue,
                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
        //开启主线程线程处理图纸解析 调用 dealWithDrawings(List<JSONObject> objectList)；
        if (arrayList.size() > 0){
            new Thread(new Runnable() {
                @Override
                public void run() {
                    long startTime = System.currentTimeMillis();
                    dealWithDrawings(arrayList);
                    long endTime = System.currentTimeMillis();
                    log.info(logService.formatMap("【转换】从DIP系统接收【生产计划下发】结束处理图纸解析数据", logStationNo, "耗时："+(endTime-startTime)+"ms", keyFieldsMap));
                }
            }).start();
        }
        return object;
    }

    public void dealWithDrawings(List<JSONObject> objectList) {

        // 创建一个线程池，线程数最大为 MAX_THREADS
        ExecutorService pool = Executors.newFixedThreadPool(5);
        String logMsg = "【转换】从DIP系统接收【生产计划下发】开启线程处理图纸解析数据";
        log.debug(logService.formatMap(logMsg, "TZJX", null,null));

        // 定义一个列表来存储每个任务对应的 Future 对象
        List<Future<JSONObject>> taskResults = new ArrayList<>(objectList.size());

        // 开启线程，每个线程获取 objectList 中的一个元素进行数据处理
        for (JSONObject jsonObject : objectList) {
            String data = jsonObject.getString("data");
            String logStationNo = jsonObject.getString("logStationNo");
            JSONObject object = jsonObject.getJSONObject("jsonObject");
            Map<String, Object> keyFieldsMap = jsonObject.getJSONObject("keyFieldsMap");

            // 提交任务到线程池并获取 Future 对象
            Future<JSONObject> resultFuture = pool.submit(() -> dealWithDrawings(object, data, logStationNo, keyFieldsMap));
            taskResults.add(resultFuture);
        }
        logMsg = "【转换】从DIP系统接收【生产计划下发】通过线程池处理当前批次数据完成,共计"+objectList.size()+"个图纸";
        log.debug(logService.formatMap(logMsg, "TZJX", null,null));
        // 遍历 taskResults，检查每个任务的返回值，记录处理失败的数据
        List<JSONObject> failedObjects = new ArrayList<>();
        for (Future<JSONObject> resultFuture : taskResults) {
            try {
                JSONObject dataObject = resultFuture.get();
                Boolean mark = dataObject.getBoolean("mark");
                if (!mark) { // 获取并检查任务的返回值
                    JSONObject jsonObject = getJsonObjectFromFuture(resultFuture); // 从 Future 中获取对应的 JSONObject
                    failedObjects.add(jsonObject);
                }
            } catch (InterruptedException | ExecutionException e) {
                // 处理异常，例如记录日志或重新抛出异常
                e.printStackTrace();
                JSONObject jsonObject = getJsonObjectFromFuture(resultFuture); // 从 Future 中获取对应的 JSONObject
                failedObjects.add(jsonObject);
            }
        }
        logMsg = "【转换】从DIP系统接收【生产计划下发】通过线程池处理当前批次数据完成,失败"+failedObjects.size()+"个图纸";
        log.debug(logService.formatMap(logMsg, "TZJX", null,null));
        logMsg = "【转换】从DIP系统接收【生产计划下发】通过线程池处理当前批次数据完成,成功"+(objectList.size()-failedObjects.size())+"个图纸";
        log.debug(logService.formatMap(logMsg, "TZJX", null,null));
        // 关闭线程池
        pool.shutdown();
        if (failedObjects.size()==objectList.size()){
            logMsg = "【转换】从DIP系统接收【生产计划下发】通过线程池处理当前批次数据完成,失败"+failedObjects.size()+"个图纸,怀疑获取图纸坐标系统宕机不在获取图纸坐标，并结束处理";
            ArrayList<Object> objects = new ArrayList<>();
            for (JSONObject jsonObject : failedObjects) {
                objects.add(jsonObject.get("jsonObject"));
            }
            log.error(logService.formatMap(logMsg, "TZJX", JSON.toJSONString(objects),null));
        }
        // 递归处理失败的数据，递归次数由 count 控制
        if (!failedObjects.isEmpty() && failedObjects.size()!=objectList.size()) {
            dealWithDrawings(failedObjects);
        }
    }

    private JSONObject getJsonObjectFromFuture(Future<JSONObject> future) {
        // 在实际应用中，可能需要根据 Future 的实现或上下文来获取对应的 JSONObject。
        // 这里假设 Future 与 JSONObject 之间存在某种关联，如存储在 Future 中或可以通过其他方式获取。
        // 请根据实际情况替换以下代码。
        try {
            return future.get();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } catch (ExecutionException e) {
            throw new RuntimeException(e);
        }

    }


    public JSONObject dealWithDrawings(JSONObject jsonObject,String data,String logStationNo,Map<String, Object> keyFieldsMap) {
        JSONObject returnJsonObject = new JSONObject();
        returnJsonObject.put("data",data);
        returnJsonObject.put("jsonObject",jsonObject);
        returnJsonObject.put("logStationNo",logStationNo);
        returnJsonObject.put("keyFieldsMap",keyFieldsMap);

        String logMsg = "";
        //(2)遍历任务列表。
        boolean returnMark = true;
        try {
            JSONObject object = new JSONObject();
//            if (dataArr != null && dataArr.size() > 0) {
//                ArrayList<String> nestIDArr = new ArrayList<>();
//                for (int i = 0; i < dataArr.size(); i++) {
//                    //3)获取当前任务对象。
//                    JSONObject jsonObject = dataArr.getJSONObject(i);
//
//                }
//            }
            //1)获取套料图绝对路径。//4)获取任务编号。根据第1)步获取“NestID”属性值。
            String nestID = jsonObject.getString("NestID");
//            nestIDArr.add(nestID);
//            object.put("NestID", nestIDArr.toArray());
            object.put("NestID", nestID);
            String groupID = jsonObject.getString("GroupID");
            String texture = jsonObject.getString("Texture");
            String partID = jsonObject.getString("PartID");
            Double length = jsonObject.getDouble("Length");
            Double width = jsonObject.getDouble("Width");
            Double thickness = jsonObject.getDouble("Thickness");
            keyFieldsMap.put("REQUEST_ID", nestID);
            keyFieldsMap.put("task_no", nestID);
            keyFieldsMap.put("casing_model", groupID);

            // 调用“获取JSON坐标数据”中的“processDrawingFiles”方法，获取文件路径。如果返回的文件路径为空，则返回错误信息给dip系统，并继续遍历下一个任务。
            String fileUrl = processDrawingFiles(nestID,0);
            if (StringUtils.isEmpty(fileUrl)) {
                logMsg = "【转换】从DIP系统接收【生产计划下发】文件路径为空";
                object.put("RESULT", "E");
                object.put("MESSAGE", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, data+ JSONObject.toJSONString(object, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                returnJsonObject.put("mark",false);
                return returnJsonObject;
            }

            //2)声明任务对象。JSONObject task = new JSONObject();
            JSONObject task = new JSONObject();

            //6)给task添加key为“task_no”，值为任务编号。
            task.put("task_no", nestID);
            //7)给task添加key为“casing_model”，值为当前任务对象中“GroupID”属性值。
            task.put("casing_model", groupID);
            //8)给task添加key为“steel_material”，值为当前任务对象中“Texture”属性值。
            task.put("steel_material", texture);
            //9)给task添加key为“steel_length”，值为当前任务对象中“Length”属性值。
            task.put("steel_length", length);
            //10)给task添加key为“steel_width”，值为当前任务对象中“Width”属性值。
            task.put("steel_width", width);
            //11)给task添加key为“steel_thickness”，值为当前任务对象中“Thickness”属性值。
            task.put("steel_thickness", thickness);
            //12)给task添加key为“casing_url”，值为当前任务对象中“”。
            task.put("casing_url", fileUrl);
            //13)给task添加key为“refCasingDxfUrl”，值为空字符串。
            task.put("refCasingDxfUrl", "");
            //14)给task添加key为“steelDegrees”，值为0（0°解析）。
            task.put("steelDegrees", 0);
            //15)给task添加key为“part_list_type”，值为1（工件列表）。
            task.put("part_list_type", 1);

            //16)声明工件列表。JsonArray parts = new JSONArray()。
            JSONArray parts = new JSONArray();

            //17)获取工件列表。根据当前任务对象获取PartList工件列表。
            JSONArray partList = jsonObject.getJSONArray("PartList");
            if (partList != null && partList.size() > 0) {
                for (int j = 0; j < partList.size(); j++) {
                    //①　获取当前型号工件的基本信息信息。
                    JSONObject partListJSONObject = partList.getJSONObject(j);
                    String partName = partListJSONObject.getString("PartName");
                    Double netWeight = partListJSONObject.getDouble("NetWeight");
                    String technics = partListJSONObject.getString("Technics");
                    String partID2 = partListJSONObject.getString("PartID");
                    try {
                        int indexOf = technics.indexOf("分拣打磨") + 4;
                        String substring = technics.substring(indexOf);
                        String s3 = substring.replaceAll("[^\u4e00-\u9fa5]", "");
                        int index = s3.indexOf("入库");
                        if (index == 0) {
                            technics = "单道序";
                        } else {
                            technics = "多道序";
                        }
                    } catch (Exception e) {
                        logMsg = "【转换】从DIP系统接收【生产计划下发】工件ID："+partID+"工艺路线：【"+technics+"】异常";
                        object.put("RESULT", "E");
                        object.put("MESSAGE", logMsg);
                        log.warn(logService.formatMap(logMsg, logStationNo, data+ JSONObject.toJSONString(object, SerializerFeature.WriteMapNullValue,
                                SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                        String isWriteErrorJSONLog = SysConfig.getString("isWriteErrorJSONLog");
                        if ("true".equals(isWriteErrorJSONLog)){
                            LinkedHashMap<String, Object> errMap = new LinkedHashMap<>();
                            errMap.put("NestID", nestID);
                            errMap.put("GroupID", groupID);
                            errMap.put("partID", partID);
                            errMap.put("partName", partName);
                            errMap.put("technics", partListJSONObject.getString("Technics"));
                            String path  = "D:\\website\\shareFiles\\synx_fj\\errJson\\errJson.log";
                            File file = new File(path);
                            FileUtils.write(file, JSON.toJSONString(errMap)+"\n",true);
                        }

                        technics = "多道序";
                        returnJsonObject.put("mark",false);
                        return returnJsonObject;
                    }
                    //②　获取同型号的工件列表。根据当前型号工件的基本信息中获取PartMap列表。
                    JSONArray partMap = partListJSONObject.getJSONArray("PartMap");

                    //③　遍历同型号的工件列表。
                    if (partMap != null && partMap.size() > 0) {
                        for (int k = 0; k < partMap.size(); k++) {
                            JSONObject partMapJSONObject = partMap.getJSONObject(k);
                            String partSN = partMapJSONObject.getString("PartSN");
                            // a.申明JSONObject part = new JSONObject();
                            JSONObject part = new JSONObject();

                            //b.part添加key为“part_no”，值为获取工件的PartSN。
                            part.put("part_no", partSN);
                            //c.part添加key为“part_model_num”，值为第①步PartID。
                            //                                part.put("part_model_num",partID);
                            //d.part添加key为“part_model”，值为第①步PartName。
                            part.put("part_model", partName);
                            //e.part添加key为“part_group_name”，值为空字符串。
                            part.put("part_group_name", "");
                            //f.part添加key为“size_type”，值为null。
                            part.put("size_type", null);
                            //g.part添加key为“part_num”，值为1。
                            part.put("part_num", 1);
                            // h.part添加key为“part_weight”，值为第①步的“NetWeight”属性值。
                            part.put("part_weight", netWeight);
                            //i.part添加key为“process_route”，值为第①步的“Technics”属性值。
                            part.put("process_route", technics);
                            //j.part添加key为“graph_code_content”，值为null。
                            part.put("graph_code_content", null);
                            //k.part添加key为“plain_code_content”，值为null。
                            part.put("plain_code_content", null);
                            //l.part添加key为“part_url”，值为null。
                            part.put("part_url", null);
                            //m.part添加key为“is_auto_sorting”，值为1（是）。
                            part.put("is_auto_sorting", 1);
                            //m.part添加key为“is_auto_sorting”，值为1（是）。
                            JSONObject jsonObject1 = new JSONObject();
                            jsonObject1.put("partID",partID2);
                            jsonObject1.put("technics",partListJSONObject.getString("Technics"));
                            part.put("others", jsonObject1);

                            //n.给parts中添加part对象。
                            parts.add(part);
                        }
                    }
                }
            }

            //18)给task添加key为“parts”，值为变量“工件列表（parts）”。
            task.put("parts", parts);

            //19)声明任务数组对象。JSONArray jsonarr = new JSONArray()。
            JSONArray jsonArr = new JSONArray();

            //20)给任务对象添加jsonarr属性值。
            jsonArr.add(task);

            //21)申明任务对象。JSONObject obj = new JSONObject();
            JSONObject obj = new JSONObject();

            //22)给obj添加“key”为“task_group_no”，值为UUID。
            obj.put("task_group_no", nestID);
            //23)给obj添加“key”为“tasks”，值为“任务数组对象（jsonarr）”。
            obj.put("tasks", jsonArr);

            //24)申明报文对象。SanyRequestBody data = new SanyRequestBody ()。
            IicpRequestBody sanyRequestBody = new IicpRequestBody();

            //25)给data添加“key”为“request_code”，值为UUID。
            sanyRequestBody.setRequest_code(nestID);
            //26)给data添加“key”为“request_name”，值为“下发任务”。
            sanyRequestBody.setRequest_name("下发任务");
            //27)给data添加“key”为“request_time”，值为当前系统时间。
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            sanyRequestBody.setRequest_time(dateFormat.format(new Date()));
            //28)给data添加“key”为“request_data”，值为“任务对象（obj）”。
            sanyRequestBody.setRequest_data(obj);

            //29)调用核心系统的“ReceiveTaskController”中的“autoReceiveTask”方法，如果返回正常根据“套料图绝对路径”删除对应的文件。入参为data对象。
            IicpResponseBody iicpResponseBody = receiveTaskController.autoReceiveTask(sanyRequestBody);
            String toString = iicpResponseBody.getResponse_data().toString().replace("从中控子系统", "从DIP系统");
            iicpResponseBody.setResponse_data("【转换】" + toString);
            if ("0".equals(iicpResponseBody.getResponse_result())) {
                if (iicpResponseBody.getResponse_result().equals("0")){
                    object.put("RESULT", "S");
                }else {
                    object.put("RESULT", "E");
                }
                logMsg = "【转换】从DIP系统接收【生产计划下发】单个任务接收成功";
                object.put("MESSAGE", logMsg);
                log.info(logService.formatMap(logMsg, logStationNo, data + JSONObject.toJSONString(object, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
            } else {
                if (iicpResponseBody.getResponse_result().equals("0")){
                    object.put("RESULT", "S");
                }else {
                    object.put("RESULT", "E");
                }
                logMsg = "【转换】从DIP系统接收【生产计划下发】单个任务接收失败";
                object.put("MESSAGE", logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, data+ JSONObject.toJSONString(object, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.WriteNullStringAsEmpty, SerializerFeature.WriteNullListAsEmpty), keyFieldsMap));
                returnJsonObject.put("mark",false);
                return returnJsonObject;
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("ERROR", e.getStackTrace());
            logMsg="【转换】从DIP系统接收【生产计划下发】处理异常";
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap(logMsg, logStationNo,JSON.toJSONString(linkedHashMap) , keyFieldsMap));
            returnJsonObject.put("mark",false);
            return returnJsonObject;
        }
        returnJsonObject.put("mark",true);
        return returnJsonObject;
    }

    /**
     * 获取JSON坐标数据
     *
     * @param nestID
     * @return
     */
    public String processDrawingFiles(String nestID,int count) {
        //(1)组织报文。申明map对象，key为“NestID”，值为入参“NestID”。
        Map<String, Object> requestParam = new HashMap<>();
        requestParam.put("NestID", nestID);
        requestParam.put("Encryption",SysConfig.getString("Encryption"));

        //(2)URL为：http://dip.sany.com.cn/api/mcs2/getjsonmap。
//        String postUrl = "http://dip.sany.com.cn/api/mcs2/getjsonmap";
        String postUrl = "";
        if ("1".equals(stationService.getParam("production_environment"))) {
            postUrl = SysConfig.getString("getJSONDrawingPath");
        } else {
            postUrl = "http://127.0.0.1/simulation/processDrawingFiles.do";
        }
        Map<String, Object> returnMap = null;
        JSONObject jsonObject = new JSONObject();
        //(3)获取JSON报文内容。根据URL和报文调用dip地址，返回JSONObject坐标对象。
        HashMap<String, Object> authorization = new HashMap<>();
        authorization.put("authKey", SysConfig.getString("authKey"));
        LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
        StringBuilder posturl = new StringBuilder(postUrl);
        logMap.put("URL",posturl.toString());
        logMap.put("requestParam",requestParam);
        logMap.put("authorization",authorization);
        log.debug(logService.formatMap("【转换】图纸解析开始获取dip坐标", "TZJX", JSON.toJSONString(logMap), null));
        try {

            returnMap = PostUtil.sendGet(posturl, requestParam,authorization);
            logMap.put("returnMap",returnMap);
            log.debug(logService.formatMap("【转换】图纸解析获取到dip坐标", "TZJX", JSON.toJSONString(logMap), null));
//            if ("1".equals(CcsParamManage.getProductionEnvironment().get(3))) {
//                returnMap = PostUtil.sendPost(postUrl, JSON.toJSONString(requestParam));
//            }else {
//                returnMap = PostUtil.sendGet(postUrl, requestParam,authorization);
//            }
            jsonObject = JSON.parseObject(returnMap.get("response").toString(), JSONObject.class);

        } catch (Exception e) {
            e.printStackTrace();
        }

        //(4)获取JSON主要坐标的内容。
        // 根据上一步获取的JSON报文内容中获取key为“JsonMap”的对象。
        JSONObject jsonMap = jsonObject.getJSONObject("JsonMap");
        if (jsonMap != null) {
            //(7)获取工件列表对象。第（4）步主要坐标的内容中“PartList”对应的值。
            JSONArray partList = jsonMap.getJSONArray("PartList");
            JSONObject plate = jsonMap.getJSONObject("Plate");
            JSONArray segmentList = plate.getJSONArray("SegmentList");
            //修改大写的key为小写
            for (int i = 0; i < segmentList.size(); i++) {
                JSONObject segmentListJSONObject = segmentList.getJSONObject(i);
                segmentListJSONObject.put("x1", segmentListJSONObject.get("X1"));
                segmentListJSONObject.remove("X1");
                segmentListJSONObject.put("x2", segmentListJSONObject.get("X2"));
                segmentListJSONObject.remove("X2");
                segmentListJSONObject.put("y1", segmentListJSONObject.get("Y1"));
                segmentListJSONObject.remove("Y1");
                segmentListJSONObject.put("y2", segmentListJSONObject.get("Y2"));
                segmentListJSONObject.remove("Y2");
                segmentListJSONObject.put("type", segmentListJSONObject.getString("type").toUpperCase());
            }
            //修改排版图的key值为plateContour
            jsonMap.put("plateContour", segmentList);
            jsonMap.remove("Plate");
            //(8)遍历工件列表对象。
            for (int i = 0; i < partList.size(); i++) {
                JSONObject partListJSONObject = partList.getJSONObject(i);
                //PartName 替换为partModel
                String partName = partListJSONObject.getString("PartName");
                partListJSONObject.put("partModel", partName);
                partListJSONObject.remove("PartName");
                JSONArray contours = partListJSONObject.getJSONArray("contours");
                //4)遍历工件轮廓列表。
                for (int j = 0; j < contours.size(); j++) {
                    JSONObject contoursJSONObject = contours.getJSONObject(j);
                    Boolean isOutsideContour = contoursJSONObject.getBoolean("IsOutsideContour");
                    //④　获取工件图元信息列表。从当前轮廓获取“SegmentList”属性列表。
                    JSONArray partSegmentList = contoursJSONObject.getJSONArray("SegmentList");
                    //②　contour添加“contourType”，如果“IsOutsideContour”为true，则值为1，否则为2。
                    contoursJSONObject.put("contourType", isOutsideContour ? 1 : 2);
                    contoursJSONObject.remove("IsOutsideContour");
                    //⑤　遍历工件图元信息列表。
                    for (int k = 0; k < partSegmentList.size(); k++) {
                        JSONObject segmentListJSONObject = partSegmentList.getJSONObject(k);
                        if (segmentListJSONObject.containsKey("X1")) {
                            segmentListJSONObject.put("x1", segmentListJSONObject.get("X1"));
                            segmentListJSONObject.remove("X1");
                        }
                        if (segmentListJSONObject.containsKey("X2")) {
                            segmentListJSONObject.put("x2", segmentListJSONObject.get("X2"));
                            segmentListJSONObject.remove("X2");
                        }
                        if (segmentListJSONObject.containsKey("XC")) {
                            segmentListJSONObject.put("xc", segmentListJSONObject.get("XC"));
                            segmentListJSONObject.remove("XC");
                        }
                        if (segmentListJSONObject.containsKey("YC")) {
                            segmentListJSONObject.put("yc", segmentListJSONObject.get("YC"));
                            segmentListJSONObject.remove("YC");
                        }
                        if (segmentListJSONObject.containsKey("Y1")) {
                            segmentListJSONObject.put("y1", segmentListJSONObject.get("Y1"));
                            segmentListJSONObject.remove("Y1");
                        }
                        if (segmentListJSONObject.containsKey("Y2")) {
                            segmentListJSONObject.put("y2", segmentListJSONObject.get("Y2"));
                            segmentListJSONObject.remove("Y2");
                        }
                        if (segmentListJSONObject.containsKey("R")) {
                            segmentListJSONObject.put("radius", segmentListJSONObject.get("R"));
                            segmentListJSONObject.remove("R");
                        }
                        if (segmentListJSONObject.containsKey("Angle1")) {
                            segmentListJSONObject.put("startRadian", segmentListJSONObject.get("Angle1"));
                            segmentListJSONObject.remove("Angle1");
                        }
                        if (segmentListJSONObject.containsKey("Angle2")) {
                            segmentListJSONObject.put("endRadian", segmentListJSONObject.get("Angle2"));
                            segmentListJSONObject.remove("Angle2");
                        }
                        String type = segmentListJSONObject.getString("type");
                        if (segmentListJSONObject.containsKey("type")) {
                            segmentListJSONObject.put("type", type.toUpperCase());
                            if (type.equals("arc")||type.equals("ARC")) {
                                segmentListJSONObject.put("arcClockwise", segmentListJSONObject.get("clockwise"));
                            }
                            segmentListJSONObject.remove("clockwise");
                        }
                    }
                    contoursJSONObject.put("segments", partSegmentList);
                    contoursJSONObject.remove("SegmentList");

                }
            }
            //将partList 转为parts
            jsonMap.put("parts", partList);
            jsonMap.remove("PartList");
            //(11)组织文件路径。
            // 1)获取根目录。调用stationService.getParam("local_data_folder")获取根目录。
            String url = stationService.getParam("local_data_folder");

            //2)获取项目名称。调用getParam("sys_code")获取项目名称。
            String name = stationService.getParam("sys_code");

            //3)给“根目录变量”赋值。
            // “根目录变量”=第①步获取“根目录”+“\..\..\”+第②步项目名称+“\nxdjfjcasings\”+{入参切割编号}+“.json”。
//        url = url +"\\"+name+"\\nxdjfjcasings\\"+nestID+".json";
            url = url + "\\..\\..\\" + name + "\\nxdjfjcasings\\" + nestID + ".json";
            File file = new File(url);
            // 创建一个ObjectMapper对象
            ObjectMapper objectMapper = new ObjectMapper();
            try {
                // 将Map数据转换为JSON字符串
                String json = objectMapper.writeValueAsString(jsonMap);
                // 将JSON字符串写入文件
//            objectMapper.writeValue(file, json);
                FileUtils.writeStringToFile(file, json, "UTF-8");
            } catch (IOException e) {
                e.printStackTrace();
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("ERROR", e.getStackTrace());
                log.debug(logService.formatMap("【转换】图纸解析写入转换JSON异常", "TZJX", JSON.toJSONString(linkedHashMap), null));

                return null;
            }
            //(13)如果发送成功，返回第（11）步路径，如果发送失败则返回空。
            return url;
        } else {
//            count++;
//            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
//            log.debug(logService.formatMap("【转换】图纸解析为读取到需要转换的json文件无法转换==尝试重新获取，次数："+count, "TZJX", JSON.toJSONString(linkedHashMap), null));
//            try {
//                Thread.sleep(30000); //Thread.sleep(20000);
//            }catch (Exception ignored){
//            }
//            if (count<=3){ // if (count<=50){
//                String s = processDrawingFiles(nestID, count);
//                return s;
//            }else {
//                log.error(logService.formatMap("【转换】图纸解析为读取到需要转换的json文件无法转换共计尝试次数："+count, "TZJX", JSON.toJSONString(linkedHashMap), null));
//                return null;
//            }
            return null;
        }


    }

    /**
     * synxfj 3.3.2.	发送分拣工位分拣完成
     *
     * @param iicpRequestBody
     * @return
     */
    @RequestMapping("/sortingCompletedStation.do")
    @ResponseBody
    public IicpResponseBody sortingCompletedStation(@RequestBody IicpRequestBody iicpRequestBody) {
        String key1 = Global.redis_loadedTaskQueue1;
        String key2 = Global.redis_loadedTaskQueue2;
        String key3 = Global.redis_loadedTaskQueue3;
        String key4 = Global.redis_steelPlateCornerResult;
        Map<String, Object> keyFieldsMap = new HashMap<>();

        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String loading_time = simpleDateFormat.format(date);
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        JSONObject request_data = JSON.parseObject(JSON.toJSONString(iicpRequestBody.getRequest_data()));
        String request_code = request_data.getString("request_code");
        //1)	获取停靠位。从入参报文对象中获取“分拣工位号（停靠位）”
        String station_no = request_data.getString("station_no");
        Station station = stationService.getStationByNo(station_no);
        String stationNameL1 = station.getStationNoL1();//1级工位名称
        //2)	获取任务编号。从入参报文对象中获取“任务编号”。
        String task_no = request_data.getString("task_no");
        String casing_model = request_data.getString("casing_model");//套料图型号
        keyFieldsMap.put("STATION_NO2", station_no+","+station.getStationShortNameL2());
        List<Tasks> tasksList = receiveTaskService.findListByField("task_no", task_no);
        if (tasksList.size() > 1) {
            StringBuilder stringBuilder = new StringBuilder();
            for (Tasks task : tasksList) {
                stringBuilder.append(task.getTask_no() + ",");
            }
            String substring = stringBuilder.substring(0, stringBuilder.length() - 1);
            String newStr = "(" + substring + ")";
            keyFieldsMap.put("TASK_NO", newStr);
        } else {
            keyFieldsMap.put("TASK_NO", task_no);
        }
        keyFieldsMap.put("casing_model", casing_model);
        List<Station> stations = stationService.cloudStations(1, station_no,null, 3);
        if (stations.isEmpty()) {
            keyFieldsMap.put("DETAIL", "当前钢板工位下的所有机器人/桁架工位全部禁用");
        }

        //3)	声明产线变量。
        String productionLine = null;
        //如果工位编号为“STZ1104”、“STZ1105”和“STZ1106”，则产线变量赋值为“A”线。
        if (station_no.equals("STZ1104") || station_no.equals("STZ1105") || station_no.equals("STZ1106")) {
            productionLine = "A";
        }
        //如果工位编号为“STZ2104_01”、“STZ2104_02”和“STZ2105”，则产线变量赋值为“B”线。
        if (station_no.equals("STZ2104_01") || station_no.equals("STZ2104_02") || station_no.equals("STZ2105")) {
            productionLine = "B";
        }
        //4)	给PLC发送分拣完成信号。
        //①　声明map对象并赋值。key为“area_{产线}_1_1_isFinished_{工位编号}”，值为true。
        HashMap<String, Object> map = new HashMap<>();
        map.put("area_" + productionLine + "_1_1_isFinished_" + station_no, true);
        keyFieldsMap.put("点位值",JSON.toJSONString(map));//点位值
        String requestData = JSON.toJSONString(map, SerializerFeature.WriteMapNullValue);
        try {
            GlobalLock.queueLock.lock();
            Map<String, List<Map<String, Object>>> originalMap1 = (Map) redisService.get(key1);
            if (originalMap1 == null) {
                originalMap1 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> originalMap2 = (Map) redisService.get(key2);
            if (originalMap2 == null) {
                originalMap2 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> originalMap3 = (Map) redisService.get(key3);
            if (originalMap3 == null) {
                originalMap3 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> originalMap4 = (Map) redisService.get(key4);
            if (originalMap4 == null) {
                originalMap4 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String,Object> logMap = new HashMap<>();
            logMap.put("originalMap1",originalMap1);
            logMap.put("originalMap2",originalMap2);
            logMap.put("originalMap3",originalMap3);
            logMap.put("originalMap4",originalMap4);
            log.debug(logService.formatMap("【转换】【发送分拣工位分拣完成】上料缓存数据【修改队列前】", stationNameL1, JSON.toJSONString(logMap, SerializerFeature.WriteMapNullValue), keyFieldsMap));
            //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
            UtgardToKepserver.writeOPCServer(map);
            //5)	处理队列数据。
            //①　如果工位为“STZ1104”和“STZ2104_01”，则将任务编号和套料图型号存入key为“iicpWeb:synxfj:loadedTaskQueue2”redis中。
            // 将当前任务编号和套料图型号从key为“iicpWeb:synxfj:loadedTaskQueue1”的redis缓存中移除。
            if (station_no.equals("STZ1104") || station_no.equals("STZ2104_01")) {
                List<Map<String, Object>> redisMapList2 = RedisUtil.redisMapList(task_no, casing_model, loading_time);
                originalMap2.put(task_no, redisMapList2);
                redisService.set(key2, originalMap2);
                if (originalMap1.get(task_no) != null) {
                    originalMap1.remove(task_no);
                    redisService.set(key1, originalMap1);
                }
            }
            //②　如果工位为“STZ1105”和“STZ2104_02”，则将任务编号和套料图型号存入key为“iicpWeb:synxfj:loadedTaskQueue3”redis中。
            // 将当前任务编号和套料图型号从key为“iicpWeb:synxfj:loadedTaskQueue2”的redis缓存中移除。
            //如果工位为“STZ1106”和“STZ2105”，则将当前任务编号和套料图型号从key为“iicpWeb:synxfj:loadedTaskQueue3”的redis缓存中移除。
            if (station_no.equals("STZ1105") || station_no.equals("STZ2104_02")) {
                List<Map<String, Object>> redisMapList3 = RedisUtil.redisMapList(task_no, casing_model, loading_time);
                originalMap3.put(task_no, redisMapList3);
                redisService.set(key3, originalMap3);
                originalMap2.remove(task_no);
                redisService.set(key2, originalMap2);
            }
            if (station_no.equals("STZ1106") || station_no.equals("STZ2105")) {
                originalMap3.remove(task_no);
                redisService.set(key3, originalMap3);
            }
            // 6)	处理当前工位当前钢板的巡边结果数据。
            //根据任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中移除。
            String str = task_no + "-" + station_no;
            originalMap4.remove(str);
            redisService.set(key4, originalMap4);

            iicpResponseBody.setRequest_code(request_code);
            iicpResponseBody.setResponse_time(loading_time);
            iicpResponseBody.setResponse_result(0);
            log.info(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送成功", stationNameL1, requestData, keyFieldsMap));

            Map<String, List<Map<String, Object>>> afterOriginalMap1 = (Map) redisService.get(key1);
            if (afterOriginalMap1 == null) {
                afterOriginalMap1 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> afterOriginalMap2 = (Map) redisService.get(key2);
            if (afterOriginalMap2 == null) {
                afterOriginalMap2 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> afterOriginalMap3 = (Map) redisService.get(key3);
            if (afterOriginalMap3 == null) {
                afterOriginalMap3 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String, List<Map<String, Object>>> afterOriginalMap4 = (Map) redisService.get(key4);
            if (afterOriginalMap4 == null) {
                afterOriginalMap4 = new LinkedHashMap<String, List<Map<String, Object>>>();
            }
            Map<String,Object> afterLogMap = new HashMap<>();
            afterLogMap.put("originalMap1",afterOriginalMap1);
            afterLogMap.put("originalMap2",afterOriginalMap2);
            afterLogMap.put("originalMap3",afterOriginalMap3);
            afterLogMap.put("originalMap4",afterOriginalMap4);
            log.debug(logService.formatMap("【转换】【发送分拣工位分拣完成】上料缓存数据【修改队列后】", stationNameL1, JSON.toJSONString(afterLogMap, SerializerFeature.WriteMapNullValue), keyFieldsMap));

            return iicpResponseBody;
        } catch (Exception e) {
            e.printStackTrace();
            keyFieldsMap.put("ERROR", e.getMessage());
            iicpResponseBody.setResponse_result(1);
            log.error(logService.formatMap("【转换】向PLC系统发送【发送分拣工位分拣完成】发送失败", stationNameL1, requestData, keyFieldsMap));
            iicpResponseBody.setRequest_code(request_code);
            iicpResponseBody.setResponse_time(loading_time);
            iicpResponseBody.setResponse_result(1);
            return iicpResponseBody;
        }finally {
            GlobalLock.queueLock.unlock();
        }
    }

    /**
     * synx 3.3.5.	发送虚拟托盘步进
     *
     * @param data
     * @return
     */
    @RequestMapping("/receiveTask.do")
    @ResponseBody
    public IicpResponseBody virtualTrayStep(@RequestBody IicpRequestBody data) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        //JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
        JSONArray request_data = JSON.parseObject(JSON.toJSONString(data)).getJSONArray("request_data");
        Map<String, Object> keyFieldsMap = new HashMap<>();
        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String loading_time = simpleDateFormat.format(date);
        //String sort_batch_nos = request_data.getString("sort_batch_nos");//分拣批次号
        JSONObject jsonObject = JSONObject.parseObject(request_data.getString(0));
        String sort_batch_nos =jsonObject.getString("sort_batch_nos");//分拣批次号
        keyFieldsMap.put("VIRTUAL_STEEL_NO", sort_batch_nos);
        //String pallet_position_nos = request_data.getString("pallet_position_nos");//托盘位置编号
        String pallet_position_nos = jsonObject.getString("pallet_position_nos");//托盘位置编号
        //2)	声明产线变量。
        String productionLine = "";
        try {
            keyFieldsMap.put("MODULE", new String[]{"分拣码盘记录","托盘记录"});
            //1)	获取停靠位。从入参报文对象中获取“分拣工位号（停靠位）”
            String station_no2 = null;
            String station_no1 = null;
            if (pallet_position_nos.contains(",")) {//如果包含逗号，则表示有多个位置编号
                String[] split = pallet_position_nos.split(",");
                String pallet_position_no = split[0];
                StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_no);
                Station stationByNo = stationService.getStationByNo(stationPalletRelation.getStationId());
                station_no2 = stationByNo.getParentId();//停靠位
                station_no1 = stationByNo.getStationNoL1();//1级工位
            } else {
                StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_nos);
                Station stationByNo = stationService.getStationByNo(stationPalletRelation.getStationId());
                station_no2 = stationByNo.getParentId();//停靠位
                station_no1 = stationByNo.getStationNoL1();//1级工位
            }
            //------------------------------------------------------------------------------
            //根据托盘位置编号获取托盘位置简称
            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_nos);
            String pallet_short_name = palletPosition.getPallet_short_name();
            keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_nos + "," + pallet_short_name);
            //------------------------------------------------------------------------------
            //String station_no = request_data.getString("station_no");
            //-----------------------------------------------------------------------------
            Station stationByNo = stationService.getStationByNo(station_no2);
            String stationShortName = stationByNo.getStationShortName();
            keyFieldsMap.put("STATION_NO2", station_no2 + "," + stationShortName);
            //-----------------------------------------------------------------------------
            String request_code = data.getRequest_code();
            //如果工位编号为“STZ1104”、“STZ1105”和“STZ1106”，则产线变量赋值为“A”线。
            if (station_no2.equals("STZ1104") || station_no2.equals("STZ1105") || station_no2.equals("STZ1106")) {
                productionLine = "A";
            }
            //如果工位编号为“STZ2104_01”、“STZ2104_02”和“STZ2105”，则产线变量赋值为“B”线。
            if (station_no2.equals("STZ2104_01") || station_no2.equals("STZ2104_02") || station_no2.equals("STZ2105")) {
                productionLine = "B";
            }
            //3)	给PLC发送虚拟托盘步进。
            //①　声明map对象并赋值。key为“area_{产线}_3_2_step_{产线}PV01”，值为true。
            HashMap<String, Object> map = new HashMap<>();
            map.put("area_" + productionLine + "_3_2_step_" + productionLine + "PV01", 1);
            keyFieldsMap.put("点位值",JSON.toJSONString(map));
            // ②　调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
            UtgardToKepserver.writeOPCServer(map);
            iicpResponseBody.setRequest_code(request_code);
            iicpResponseBody.setResponse_time(loading_time);
            iicpResponseBody.setResponse_result(0);
            iicpResponseBody.setResponse_data("成功接收虚拟托盘步进信号");
            log.info(logService.formatMap("【转换】向PLC系统发送【发送虚拟托盘步进】发送成功 ", station_no1, JSON.toJSONString(map), keyFieldsMap));
            return iicpResponseBody;
        } catch (Exception e) {
            e.printStackTrace();
            String station_no1 = null;
            if (pallet_position_nos.contains(",")) {//如果包含逗号，则表示有多个位置编号
                String[] split = pallet_position_nos.split(",");
                String pallet_position_no = split[0];
                StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_no);
                Station stationByNo = stationService.getStationByNo(stationPalletRelation.getStationId());
                station_no1 = stationByNo.getStationNoL1();//1级工位
            } else {
                StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_nos);
                Station stationByNo = stationService.getStationByNo(stationPalletRelation.getStationId());
                station_no1 = stationByNo.getStationNoL1();//1级工位
            }
            HashMap<String, Object> map = new HashMap<>();
            map.put("area_" + productionLine + "_3_2_step_" + productionLine + "PV01", 1);
            log.error(logService.formatMap("【转换】向PLC系统发送【发送虚拟托盘步进】发送失败", station_no1, JSON.toJSONString(map), keyFieldsMap));
            String request_code = data.getRequest_code();
            iicpResponseBody.setRequest_code(request_code);
            iicpResponseBody.setResponse_time(loading_time);
            iicpResponseBody.setResponse_result(1);
            return iicpResponseBody;
        }
    }

    /**
     * 发送钢板厚度信息
     *
     * @param data
     * @return
     */
    @RequestMapping("/sendSteelThickness.do")
    @ResponseBody
    public IicpResponseBody steelThickness(@RequestBody IicpRequestBody data) {
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        String requestData = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
        Map<String, Object> keyFieldsMap = new HashMap<>();
        Date date = new Date();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH-mm-ss");
        String response_time = simpleDateFormat.format(date);
        String request_code = request_data.getString("request_code");

        try {
            //①　获取工位编号。从入参对象中获取“stationNo”对应值。
            String station_no = request_data.getString("station_no");
            Station station = stationService.getStationByNo(station_no);
            Tasks tasks = receiveTaskService.findByStationNoAndStatus(station_no,1);
            if (tasks != null){
                String task_no = tasks.getTask_no();//任务编号
                String casing_model = tasks.getCasing_model();//套料图型号
                keyFieldsMap.put("TASK_NO", task_no);
                keyFieldsMap.put("CASING_MODEL", casing_model);
            }
            String logStationNo = station.getStationNoL1();//1级工位名称
            log.debug(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】请求信息已接收", logStationNo, requestData, keyFieldsMap));

            //②　获取钢板厚度。从入参对象中获取“thickness”对应值。
            Double thickness = Math.floor(request_data.getDouble("thickness"));
            //③　获取钢板材质。从入参对象中获取“steelMaterial”对应值。
            String steel_material = request_data.getString("steel_material");
            //④　给PLC发送钢板厚度：//
            //（1）如果停靠位为机器人一次停靠位“STZ1104”，则组织报文给PLC发送钢板厚度。
            if (station_no.equals("STZ1104")) {
                //①　声明map对象并赋值。key为“area_A_1_1_thickness_STZ1104”，值为钢板厚度。
                HashMap<String, Object> map = new HashMap<>();
                map.put("area_A_1_1_thickness_STZ1104", thickness);
                requestData = JSON.toJSONString(map);
                keyFieldsMap.put("点位值", requestData);
                //②　调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                if (aBoolean) {
                    log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】接收成功", logStationNo, requestData, keyFieldsMap));
                } else {
                    log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】处理异常", logStationNo, requestData, keyFieldsMap));
                }

            }
            //（2）如果停靠位为机器人二次停靠位“STZ1105”，则组织报文给PLC发送钢板厚度。
            if (station_no.equals("STZ1105")) {
                //①　声明map对象并赋值。key为“area_A_1_1_thickness_STZ1105”，值为钢板厚度。
                HashMap<String, Object> map = new HashMap<>();
                map.put("area_A_1_1_thickness_STZ1105", thickness);
                requestData = JSON.toJSONString(map);
                //②　 调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                keyFieldsMap.put("点位值", requestData);
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                if (aBoolean) {
                    log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】接收成功", logStationNo, requestData, keyFieldsMap));
                } else {
                    log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】处理异常", logStationNo, requestData, keyFieldsMap));
                }
            }
            //（3）如果停靠位为桁架一次停靠位“STZ1106”，则组织报文给PLC发送钢板厚度。
            if (station_no.equals("STZ1106")) {
                //①　声明map对象并赋值。key为“area_A_1_1_thickness_STZ1106”，值为钢板厚度。
                HashMap<String, Object> map = new HashMap<>();
                map.put("area_A_1_1_thickness_STZ1106", thickness);
                requestData = JSON.toJSONString(map);
                //②　调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                keyFieldsMap.put("点位值", requestData);
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                if (aBoolean) {
                    log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】接收成功", logStationNo, requestData, keyFieldsMap));
                } else {
                    log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】处理异常", logStationNo, requestData, keyFieldsMap));
                }
            }
            //（4）如果停靠位为桁架一次停靠位“STZ1106”，则组织报文给PLC发送钢板材质。
            if (station_no.equals("STZ1106")) {
                //①　声明map对象并赋值。key为“area_A_1_1_thickness_STZ1106”，值为钢板厚度。
                HashMap<String, Object> map = new HashMap<>();
                map.put("area_A_1_1_material_STZ1106", steel_material);
                requestData = JSON.toJSONString(map);
                //②　调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                keyFieldsMap.put("点位值", requestData);
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                if (aBoolean) {
                    log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板材质信息】接收成功", logStationNo, requestData, keyFieldsMap));
                } else {
                    log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板材质信息】处理异常", logStationNo, requestData, keyFieldsMap));
                }
            }
            //（5）如果停靠位为机器人一次停靠位“STZ2104_01”，则组织报文给PLC发送钢板厚度。
            if (station_no.equals("STZ2104_01")) {
                //①　声明map对象并赋值。key为“area_A_1_1_thickness_STZ2104_01”，值为钢板厚度。
                HashMap<String, Object> map = new HashMap<>();
                map.put("area_B_1_1_thickness_STZ2104_01", thickness);
                requestData = JSON.toJSONString(map);
                //②　调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                keyFieldsMap.put("点位值", requestData);
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                if (aBoolean) {
                    log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】接收成功", logStationNo, requestData, keyFieldsMap));
                } else {
                    log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】处理异常", logStationNo, requestData, keyFieldsMap));
                }
            }
            //（6）如果停靠位为机器人二次停靠位“STZ2104_02”，则组织报文给PLC发送钢板厚度。
            if (station_no.equals("STZ2104_02")) {
                //①　声明map对象并赋值。key为“area_A_1_1_thickness_STZ2104_02”，值为钢板厚度。
                HashMap<String, Object> map = new HashMap<>();
                map.put("area_B_1_1_thickness_STZ2104_02", thickness);
                requestData = JSON.toJSONString(map);
                //②　 调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                keyFieldsMap.put("点位值", requestData);
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                if (aBoolean) {
                    log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】接收成功", logStationNo, requestData, keyFieldsMap));
                } else {
                    log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】处理异常", logStationNo, requestData, keyFieldsMap));
                }
            }
            //（7）如果停靠位为桁架一次停靠位“STZ2105”，则组织报文给PLC发送钢板厚度。
            if (station_no.equals("STZ2105")) {
                //①　声明map对象并赋值。key为“area_A_1_1_thickness_STZ2105”，值为钢板厚度。
                HashMap<String, Object> map = new HashMap<>();
                map.put("area_B_1_1_thickness_STZ2105", thickness);
                requestData = JSON.toJSONString(map);
                //② 调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                keyFieldsMap.put("点位值", requestData);
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                if (aBoolean) {
                    log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】接收成功", logStationNo, requestData, keyFieldsMap));
                } else {
                    log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】处理异常", logStationNo, requestData, keyFieldsMap));
                }
            }
            //（8）如果停靠位为恒健一次停靠位“STZ2105”，则组织报文给PLC发送钢板材质。
            if (station_no.equals("STZ2105")) {
                //①　声明map对象并赋值。key为“area_A_1_1_thickness_STZ2105”，值为钢板厚度。
                HashMap<String, Object> map = new HashMap<>();
                map.put("area_B_1_1_material_STZ2105", steel_material);
                requestData = JSON.toJSONString(map);
                //② 调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                keyFieldsMap.put("点位值", requestData);
                Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                if (aBoolean) {
                    log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板材质信息】接收成功", logStationNo, requestData, keyFieldsMap));
                } else {
                    log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板材质信息】处理异常", logStationNo, requestData, keyFieldsMap));
                }
            }
            iicpResponseBody.setRequest_code(request_code);
            iicpResponseBody.setResponse_time(response_time);
            iicpResponseBody.setResponse_result(0);
            //log.info(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】接收成功", logStationNo,requestData, keyFieldsMap));
            return iicpResponseBody;
        } catch (Exception e) {
            iicpResponseBody.setRequest_code(request_code);
            iicpResponseBody.setResponse_time(response_time);
            iicpResponseBody.setResponse_result(1);
            keyFieldsMap.put("ERROR", e.getMessage());
            String station_no = request_data.getString("station_no");
            Station station = stationService.getStationByNo(station_no);
            String logStationNo = station.getStationNoL1();//1级工位名称
            log.error(logService.formatMap("【转换】向PLC系统发送【发送钢板厚度信息】处理异常", logStationNo, requestData, keyFieldsMap));
            return iicpResponseBody;
        }
    }

    /**
     * 3.3.6.	接收RFID发送的托盘就位信号
     *
     * @param data
     * @return
     */
    @RequestMapping("/rfidPalletReady.do")
    @ResponseBody
    public JSONObject rfidPalletReady(@RequestBody String data) {
        JSONObject jsonObject = null;      //入参，应该包含palletRFID设备编号(与托盘位置号相同)、pallet_id托盘编号属性
        String logStationNo = "XTJK";
        String logMsg = "【转换】";
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("MODULE","托盘记录");
        JSONObject returnData = new JSONObject();
        data = data.replaceAll("\\s*|\r|\n|\t", "");
        String jsonString = JSON.toJSONString(data, SerializerFeature.WriteMapNullValue);
        try {
            jsonObject = JSON.parseObject(data);
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getMessage());
            logMsg += "接收【RFID发送的托盘就绪信号】报文内容错误";
            log.error(logService.formatMap(logMsg, logStationNo, jsonString, keyFieldsMap));
            e.printStackTrace();
        }
        String interfaceUrl = "http://127.0.0.1/extension/synxfj/synxfjCommon/rfidPalletReady.do";
        jsonObject.put("RESEND_URL",interfaceUrl);
        //2)获取托盘位置编号。根据入参JSONObject 对象获取“pallet”属性值。
        String pallet = jsonObject.getString("pallet");
        if (StringUtils.isEmpty(pallet) || pallet == null){
            logMsg += "从RFID系统接收【接收RFID发送的托盘就位信号】RFID设备号（pallet）不能为空";
            returnData.put("code",3);
            returnData.put("msg",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, data+JSON.toJSONString(returnData), keyFieldsMap));

            return returnData;
        }
        keyFieldsMap.put("PALLET_POSITION_NO",pallet);
        PalletPosition palletPosition = palletPositionService.findByID(pallet);
        if (palletPosition==null){
            logMsg += "从RFID系统接收【接收RFID发送的托盘就位信号】RFID设备号（pallet）不存在";
            returnData.put("code",1);
            returnData.put("msg",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, data+JSON.toJSONString(returnData), keyFieldsMap));
            return returnData;
        }
        StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet);
        String station3 = stationPalletRelation.getStationId();
        Station stationByNo = stationService.getStationByNo(station3);
        String stationNoL1 = stationByNo.getStationNoL1();
        keyFieldsMap.put("STATION_NO3",station3);
        PalletBasic obj = palletBasicService.findByField("pallet_position_id", pallet);
        if (obj!=null){
            Integer status = obj.getStatus();
            String pallet_state = dictionaryService.replace("pallet_state", String.valueOf(status));
            keyFieldsMap.put("DETAIL","托盘就绪状态为"+pallet_state);
        }else {
            keyFieldsMap.put("DETAIL","托盘就绪状态为未就绪");
        }
        //keyFieldsMap.put("PALLET_NO",pallet);

        //3)获取中控托盘编号。根据入参JSONObject 对象获取“pallet_id”属性值。
        String pallet_id = jsonObject.getString("pallet_id");
        if (StringUtils.isEmpty(pallet_id) || pallet_id == null){
            logMsg += "从RFID系统接收【接收RFID发送的托盘就位信号】托盘编号（pallet_id）不能为空";
            returnData.put("code",3);
            returnData.put("msg",logMsg);
            log.error(logService.formatMap(logMsg, stationNoL1, data+JSON.toJSONString(returnData), keyFieldsMap));
            return returnData;
        }
        keyFieldsMap.put("CCS_PALLET_NO",pallet_id);

        PalletBasic palletBasic = palletBasicService.findByField("ccs_pallet_no", pallet_id);
        if (palletBasic!=null){
            logMsg += "从RFID系统接收【接收RFID发送的托盘就位信号】托盘编号（pallet_ id）已存在";
            returnData.put("code",3);
            returnData.put("msg",logMsg);
//            log.error(logService.formatMap(logMsg, stationNoL1, data+JSON.toJSONString(returnData), keyFieldsMap));
            return returnData;
        }
//        palletBasic = palletBasicService.findByField("pallet_position_id", pallet);
//        if (palletBasic!=null){
//            logMsg += "从RFID系统接收【接收RFID发送的托盘就位信号】RFID设备号（pallet）已存在托盘";
//            returnData.put("code",3);
//            returnData.put("msg",logMsg);
//            log.error(logService.formatMap(logMsg, stationNoL1, data+JSON.toJSONString(returnData), keyFieldsMap));
//            return returnData;
//        }

        JSONObject object = synxfjPalletReadyService.rfidPalletReady(pallet, pallet_id);
        Integer code = object.getInteger("code");
//        Integer message = object.getString("message");
        if (code==0){
            logMsg += "从RFID系统接收【接收RFID发送的托盘就位信号】接收成功";
            returnData.put("code",0);
            returnData.put("msg",logMsg);
            log.info(logService.formatMap(logMsg, stationNoL1, data+JSON.toJSONString(returnData), keyFieldsMap));
            return returnData;
        }else if (code==1){
            logMsg += "从RFID系统接收【接收RFID发送的托盘就位信号】RFID设备号（pallet）已存在RFID";
            returnData.put("code",code);
            returnData.put("msg",logMsg);
//            log.error(logService.formatMap(logMsg, stationNoL1, data+JSON.toJSONString(returnData), keyFieldsMap));
            return returnData;
        }else{
            logMsg += "从RFID系统接收【接收RFID发送的托盘就位信号】接收失败";
            returnData.put("code",code);
            returnData.put("msg",logMsg);
            log.error(logService.formatMap(logMsg, stationNoL1, data+JSON.toJSONString(returnData), keyFieldsMap));
            return returnData;
        }

    }
}
