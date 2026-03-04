package com.tjpd.extension.xgxf.ccs;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.BeanUtil;

import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.controller.ReceiveTaskController;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import org.apache.commons.io.Charsets;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
public class SortingSystemDataInterfaceTransitionJSONFileXGXFServic {
    private final static Logger log = LoggerFactory.getLogger(SortingSystemDataInterfaceTransitionJSONFileXGXFServic.class);
    private LogService logService = new LogService();
    @Autowired
    private ReceiveTaskController receiveTaskController;
    /**
     *
     * @param jsonObject 主方法RequestBody转换后的对象
     * @param parts parts 工件清单
     * @return
     */
    public IicpResponseBody process(JSONObject jsonObject,JSONArray parts){
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setRequest_code(jsonObject.getString("request_code"));
        iicpResponseBody.setResponse_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
        //1)获取下载文件的存储路径。
        // 调用stationService.getParam("local_data_folder")
        // +getParam("sys_code")+“\\casings\initial\”。
        StationService stationService = BeanUtil.getBean(StationService.class);
        String localDataFolder = stationService.getParam("local_data_folder");
        String sysCode = stationService.getParam("sys_code");
        String filePath = localDataFolder+sysCode+"\\"+"casings"+"\\"+"initial"+"\\";
        //2)获取JSON套料图文件路径和文件名称。
        // 从入参的“data”中获取request_data下tasks对象下对应的“casing_url”文件路径和文件名称。
        JSONObject requestData = jsonObject.getJSONObject("request_data");
        JSONObject dataJSONObject= requestData.getJSONArray("tasks").getJSONObject(0);
        String casingUrl = dataJSONObject.getString("casing_url");
        String[] split = casingUrl.split("/");
        String fileName = split[split.length-1];

        //3)下载第2）
        // 步中JSON套料图文件路径对应的文件存储到第1）获取的路径。
        String logStationNo = "TZJX";
        String jsonString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
//        File sourceDirectory = new File(casingUrl);
        File destinationDirectory = new File(filePath);
        if (!destinationDirectory.exists()){
            destinationDirectory.mkdirs();
        }
        try {
            URL url = new URL(casingUrl);
            FileUtil.downloadFromUrl(url,filePath+fileName);
        } catch (IOException e) {
            //TODO
            // 如果下载失败，则提示“从中控子系统接收【下发图纸任务】从casing_url中下载文件失败”
            // ，记录错误日志返回。
            log.error(logService.formatMap("【转换】从中控子系统接收【下发图纸任务】下载图纸失败", logStationNo, jsonString, keyFieldsMap));
            iicpResponseBody.setResponse_result(-1);
            iicpResponseBody.setResponse_data("【转换】从中控子系统接收【下发图纸任务】下载图纸失败");
            return iicpResponseBody;
        }

        // 如果下载成功执行第4）步。
        //4)声明转换后的JSON对象。JSONObject jsonObjectNew = new JSONObject()。
        JSONObject jsonObjectNew = new JSONObject();
        //5)读取下载后的文件，转成JSONObject对象。读取【第1）步的路径+“\”+第2）步的文件名称】。
            //①　读取文件。String temp = IOUtils.toString(new FileInputStream(file), Charsets.UTF_8.toString());
        String temp = null;
        try {
            temp = IOUtils.toString(Files.newInputStream(Paths.get(filePath+fileName)), Charsets.UTF_8);
        } catch (IOException e) {
            log.error(logService.formatMap("【转换】从中控子系统接收【下发图纸任务】读取图纸文件内容失败", logStationNo, jsonString, keyFieldsMap));
            iicpResponseBody.setResponse_result(-1);
            iicpResponseBody.setResponse_data("【转换】从中控子系统接收【下发图纸任务】读取图纸文件内容失败");
            return iicpResponseBody;
        }
            //②　转换成 jsonObject对象。JSONObject jsonObject = JSONObject.parseObject(temp)。
        JSONObject tempData = JSONObject.parseObject(temp);
            //③　给jsonObjectNew 赋值。key为“plateContour”，值为jsonObject 中“Plate”的SegmentList赋值给“plateContour数组对象。
//        jsonObjectNew.put("plateContour",tempData.getJSONObject("Plate").get("SegmentList"));

            //⑤　获取PartList数组对象。从JSONObject中“PartList”数组对象。JSONArray PartList = jsonObject.getJSONArray("PartList")。
        JSONArray partList = tempData.getJSONArray("PartList");
            //⑥　根据下图JSON报文转换属性对应关系组织报文。
        for (int i = 0; i < partList.size(); i++) {
            JSONObject partListJSONObject = partList.getJSONObject(i);
            partListJSONObject.put("graph_code_content",partListJSONObject.get("PartSN"));
            JSONArray codePosition = partListJSONObject.getJSONArray("CodePosition");
            if (codePosition!=null){
                codePosition.forEach(item -> {
                    if (item instanceof JSONObject){
                        JSONObject jsonObject1 = (JSONObject) item;
                        if (jsonObject1.containsKey("R")){
                            jsonObject1.put("codeR",jsonObject1.get("R"));
                            jsonObject1.remove("R");
                        }
                    }
                });
            }
//            codePosition.put("codeR",codePosition.get("R"));
//            codePosition.remove("R");
            JSONArray contours = partListJSONObject.getJSONArray("contours");
            if (contours==null){
                contours = partListJSONObject.getJSONArray("Contours");
            }
            for (int k = 0; k < contours.size(); k++) {
                JSONObject contoursJSONObject = contours.getJSONObject(k);
                Boolean isOutsideContour = contoursJSONObject.getBoolean("IsOutsideContour");
                if (isOutsideContour){
                    contoursJSONObject.put("IsOutsideContour",1);
                }else {
                    contoursJSONObject.put("IsOutsideContour",2);
                }
                JSONArray segmentList = contoursJSONObject.getJSONArray("SegmentList");
                for (int j = 0; j < segmentList.size(); j++) {
                    JSONObject segmentListJSONObject = segmentList.getJSONObject(j);
                    segmentListJSONObject.put("type",segmentListJSONObject.getString("type").toUpperCase());
                }
            }
        }
        Map<String, String> changKey = new LinkedHashMap<>();
        changKey.put("PartSN","part_no");
        changKey.put("Plate","plateContour");
        changKey.put("PartName","partModel");
        changKey.put("UserData2","part_weight");
        changKey.put("UserData1","process_route");
        changKey.put("Angle1","startRadian");
        changKey.put("Angle2","endRadian");

//        changKey.put("PartSN","graph_code_content"); TODO 这个要单独加
        changKey.put("X1","x1");
        changKey.put("X2","x2");
        changKey.put("Y1","y1");
        changKey.put("Y2","y2");
        changKey.put("XC","xc");
        changKey.put("YC","yc");
        changKey.put("R","radius");// TODO SegmentList 对于不同级别的R 更改的不一样
        changKey.put("clockwise","arcClockwise");
        changKey.put("CodePosition","codePositions");
        changKey.put("X","xc");
        changKey.put("Y","yc");
        changKey.put("codeR","angle");// TODO
        changKey.put("PartList","parts");
        changKey.put("IsOutsideContour","contourType");
        changKey.put("SegmentList","segments");

        JSONObject changedJsonObj = changeJsonObj(tempData, changKey);
        int index = fileName.lastIndexOf(".");
        String newFileName = fileName.substring(0, index) + "_new" + fileName.substring(index);
        JSONArray jsonArray = changedJsonObj.getJSONObject("plateContour").getJSONArray("segments");
        for (int i = 0; i < jsonArray.size(); i++) {
            JSONObject palteContourJSONObject = jsonArray.getJSONObject(i);
            if (palteContourJSONObject.containsKey("type")){
                palteContourJSONObject.put("type",palteContourJSONObject.getString("type").toUpperCase());
            }
        }

        changedJsonObj.put("plateContour",jsonArray);

        FileUtil.writeFile(filePath+newFileName,JSON.toJSONString(changedJsonObj),logStationNo,keyFieldsMap);
        //7)写入文件。将jsonObjectNew对象转换成文件内容，写入到新文件路径下。
        //8)返回新文件路径和工件清单（Parts）。
        //--后道工序获取规则
        String rules = "后道工序获取规则：1.如果“UserData1”为空，则设置为空。2.给“UserData1”值后面添加一个“||”字符。3.如果“UserData1”包含“调平”，则取“调平”后的第一个“|”到下一个“|”之间的内容。4.否则如果“UserData1”包含“切割”，则取“切割”后的第一个“|”到下一个“|”之间的内容。5.否则设置为空。";
        LinkedHashMap<String, Object> rulesKeyFieldsMap = new LinkedHashMap<>();
        rulesKeyFieldsMap.put("DETAIL",rules);
        log.info(logService.formatMap("工件流向取自后道工序，后道工序获取规则", logStationNo, "", rulesKeyFieldsMap));
        //--后道工序获取规则
        for (int i = 0; i < partList.size(); i++) {
            JSONObject partListJSONObject = partList.getJSONObject(i);
            JSONObject object = new JSONObject();
            object.put("part_no",partListJSONObject.get("PartSN"));
            object.put("part_model_num",1);
            object.put("part_model",partListJSONObject.get("PartName"));

            object.put("part_num",1);
            object.put("part_weight",partListJSONObject.get("UserData2"));
            //-- 后道工序获取规则 开始
            String next_process = StringUtils.getStringValue(partListJSONObject.get("UserData1"));
            Map<String, Object> map = new HashMap<>();
            try {
                if (StringUtils.isEmpty(next_process)){
                    map.put("next_process", next_process);//1.如果“UserData1”为空，则设置为空。
                }else{
                    //2.给“UserData1”值后面添加一个“||”字符。
                    next_process+="||";
                    //3.如果“UserData1”包含“调平”，则取“调平”后的第一个“|”到下一个“|”之间的内容。
                    String[] strSplit = next_process.split("\\|");
                    if (next_process.contains("调平")) {
                        int number = findElementIndex(strSplit, "调平");
                        next_process = strSplit[number + 1];
                    }else if (next_process.contains("切割")){
                        //4.否则如果“UserData1”包含“切割”，则取“切割”后的第一个“|”到下一个“|”之间的内容。
                        int number = findElementIndex(strSplit, "切割");
                        next_process = strSplit[number + 1];
                    }else{
                        //5.否则设置为空。
                        next_process = "";
                    }
                    map.put("next_process", next_process);
                }
            } catch (Exception e) {
                map.put("next_process", "");
//                log.warn(logService.formatMap("【转换】从中控子系统接收【下发图纸任务】字段'UserData1'不符合规范:"+next_process, logStationNo, jsonString, keyFieldsMap));
            }
            object.put("others", map);
            object.put("process_route", StringUtils.getStringValue(partListJSONObject.get("UserData1")));
            //--后道工序获取规则修改 结束
//            Object value = partListJSONObject.get("UserData1");
//            if (value instanceof String){
//                String str = (String) value;
//                if (str.contains("调平")){
//                    object.put("size_type",30);
//                }
//            }
//            object.put("process_route", value);
            object.put("graph_code_content",partListJSONObject.get("graph_code_content"));
            object.put("plain_code_content",partListJSONObject.get("graph_code_content"));
            object.put("part_url",null);
            object.put("is_auto_sorting",null);
            object.put("is_pk",null);
            object.put("pk_type",null);
            object.put("sort_area",null);
            parts.add(object);
        }
        //(2)“SortingSystemDataInterfaceTransitionService”类中组织数据，调起核心的下发任务。

        //1)获取任务列表。JSONArray taskList = jsonObject.getJSONArray("tasks");
        //2)遍历任务列表,组织报文。
        //①　获取任务对象。JSONObject obj = JSON.parseObject(taskList.get(索引).toString());
        //②　给任务对象添加工件列表类型。key为“part_list_type”，值为1（工件列表）
        //③　给任务对象添加工件列表。key为“parts”，值为入参的parts。
        dataJSONObject.put("part_list_type",1);
        dataJSONObject.put("parts",parts);
        //3)调用分拣核心的“下发任务”接口并返回。
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        iicpRequestBody.setRequest_code(iicpResponseBody.getRequest_code());
        iicpRequestBody.setRequest_name("下发任务");
        iicpRequestBody.setRequest_time(iicpResponseBody.getResponse_time());
        dataJSONObject.put("casing_url",filePath+newFileName);
        iicpRequestBody.setRequest_data(requestData);
        iicpRequestBody.setResend_status(1);

        iicpResponseBody = receiveTaskController.autoReceiveTask(iicpRequestBody);
        return iicpResponseBody;
    }

    private int findElementIndex(String[] array, String element) {
        for (int i = 0; i < array.length; i++) {
            if (array[i].contains(element)) {
                return i; // 找到元素，返回索引位置
            }
        }
        return -1; // 数组中不存在该元素
    }

    /**
     * 替换 key
     * @param jsonObj
     * @param keyMap {"old","new"}
     * @return
     */
    public static JSONObject changeJsonObj(JSONObject jsonObj,Map<String, String> keyMap) {
        JSONObject resJson = new JSONObject();
        Set<String> keySet = jsonObj.keySet();
        for (String key : keySet) {
            String resKey = keyMap.get(key) == null ? key : keyMap.get(key);
            try {
                JSONObject jsonobj1 = jsonObj.getJSONObject(key);
                resJson.put(resKey, changeJsonObj(jsonobj1, keyMap));
            } catch (Exception e) {
                try {
                    JSONArray jsonArr = jsonObj.getJSONArray(key);
                    resJson.put(resKey, changeJsonArr(jsonArr, keyMap));
                } catch (Exception x) {
                    resJson.put(resKey, jsonObj.get(key));
                }
            }
        }
        return resJson;
    }

    public static JSONArray changeJsonArr(JSONArray jsonArr, Map<String, String> keyMap) {
        JSONArray resJson = new JSONArray();
        for (int i = 0; i < jsonArr.size(); i++) {
            JSONObject jsonObj = jsonArr.getJSONObject(i);
            resJson.add(changeJsonObj(jsonObj, keyMap));
        }
        return resJson;
    }

}
