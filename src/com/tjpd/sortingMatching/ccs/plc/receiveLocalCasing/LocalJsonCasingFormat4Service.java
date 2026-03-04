package com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.*;

@Service
public class LocalJsonCasingFormat4Service {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(LocalJsonCasingFormat4Service.class);//新增
    private final LogService logService = new LogService();

    /**
     * 方法名称：getPartList(String fileContent)
     * 入参：fileContent 文件内容
     * 返回值：Map （key为套料图型号/厚度/材质/List 工件列表）
     */
    public Map<String,Object> getPartList(String fileContent) {
        /**
         * (1)声明“套料图工件列表”变量。List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>()。
         */
        List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>();
        Map<String,Object> map = new LinkedHashMap<String,Object>();
        /**
         * (2)获取套料图型号、钢板厚度和材质。“json文件内容”中“NestID”为套料图型号，“json文件内容”中“Thickness”为钢板厚度，“json文件内容”中“Material”为材质。
         */
        String casing_model = null;
        Double steel_thickness = null;
        String material = null;
        JSONObject data = null;
        JSONArray jsonArray = null;
        try {
            data =  JSONObject.parseObject(fileContent);
            casing_model = data.getString("NestID");
            steel_thickness = data.getDouble("Thickness");
            material = data.getString("Material");
            jsonArray = data.getJSONArray("PartList");
        }catch (Exception e){
            map.put("flag",false);
            return map;
        }
        /**
         * (3)遍历“json文件内容”中“PartList”，给“套料图工件列表”赋值。
         */
        for (int i = 0; i < jsonArray.size(); i++){
            /**
             * ①　声明“工件信息”。Map<String,Oject> part = new LinkedHashMap<String,Object>()。
             */
            Map<String,Object> part = new LinkedHashMap<String,Object>();
            /**
             * ②　获取“工件型号”。获取“PartList”下“partModel”属性值，如果“PartList”下“partModel”属性值为空，获取“PartList”下“PartName”属性值。
             */
            JSONObject partObject = jsonArray.getJSONObject(i);
            String partModel = partObject.getString("partModel");
            if (StringUtils.isEmpty(partModel)){
                partModel = partObject.getString("PartName");
            }
            /**
             * ③　获取“工件净重”。如果“PartList”下“PartWeight”的属性值为空，默认为0，否则获取“PartList”下“PartWeight”属性值。
             */
            Double partWeight = partObject.getDouble("partWeight");
            if (partWeight == null){
                partWeight = 0.0;
            }
            /**
             *④　获取“工艺路线”。如果“PartList”下“ProcessRoute”属性值为空，则为空字符串，否则获取“PartList”下“ProcessRoute”属性值。
             */
            String processRoute = partObject.getString("processRoute");
            if (processRoute == null){
                processRoute = "";
            }
            /**
             * ⑤　给“part”添加key为“partModel”，值上面获取的“工件型号”。
             */
            part.put("partModel", partModel);
            /**
             * ⑥　给“part”添加key为“partThickness”，值为“钢板厚度”。
             */
            part.put("partThickness", steel_thickness);
            /**
             * ⑦　给“part”添加key为“partWeight”，值为上面获取的“工件净重”。
             */
            part.put("partWeight", partWeight);
            /**
             * ⑧　给“part”添加key为“processRoute”，值为上面获取的“工艺路线”。
             */
            part.put("processRoute", processRoute);
            /**
             * ⑨　将“part”添加到“parts”。
             */
            parts.add(part);
        }
        /**
         * (4)组织返回值（套料图型号为“套料图型号”，钢板厚度为“钢板厚度”，材质为“材质”，工件列表为“套料图工件列表”）。
         */
        map.put("casing_model", casing_model);
        map.put("steel_thickness", steel_thickness);
        map.put("material", material);
        map.put("parts", parts);
        return map;
    }
    /**
     * 方法名称：createNewJsonFile(String fileContent，String newFilePath)
     * 入参：fileContent 文件内容,newFilePath 生成新文件的路径
     * 返回值：boolean(true 成功，false 失败)
     */
    public boolean createNewJsonFile(String fileContent, String newFilePath) {
        try {
            /**
             * (1)声明“是否生成新文件”变量。booean flag = false。
             */
            boolean flag = false;
            String modifyJson = modifyJson(fileContent);
            if (!StringUtils.isEmpty(modifyJson)) {
                FileUtils.writeStringToFile(new File(newFilePath), modifyJson, "UTF-8");
            }else {
                return false;
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> keyMap = new LinkedHashMap<>();
            keyMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("定时扫描图纸导入失败!创建新JSON文件异常", "TZJX", null, keyMap));
            return false;
        }
        return true;
    }
    public  String modifyJson(String originalJson) {
        try {
            // 将原始JSON字符串转换为JSONObject
            JSONObject jsonObject = JSON.parseObject(originalJson);
            JSONObject convertedJson = convertToJsonFormat(jsonObject);
            return convertedJson.toJSONString();
        } catch (Exception e) {
            LinkedHashMap<String, Object> keyMap = new LinkedHashMap<>();
            keyMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("定时扫描图纸导入失败!创建新JSON文件异常", "TZJX", null,keyMap));
            return null;
        }
    }
    private static JSONObject convertToJsonFormat(JSONObject originalJson) {
        if (originalJson.containsKey("Plate")) {
            JSONObject plate = originalJson.getJSONObject("Plate");
            JSONArray plateContour = extractPlateContour(plate);
            originalJson.remove("Plate");
            originalJson.put("plateContour", plateContour);
        }
        if (originalJson.containsKey("Thickness")){
            Double thickness = originalJson.getDouble("Thickness");
            originalJson.remove("Thickness");
            originalJson.put("steelThickness", thickness);
        }
        if (originalJson.containsKey("PlatNo")){
            String plateNo = originalJson.getString("PlatNo");
            originalJson.remove("PlatNo");
            originalJson.put("plateNo", plateNo);
        }
        if (originalJson.containsKey("Material")){
            String material = originalJson.getString("Material");
            originalJson.remove("Material");
            originalJson.put("steelMaterial", material);
        }

        if (originalJson.containsKey("PartList")) {
            JSONArray partList = originalJson.getJSONArray("PartList");
            JSONArray parts = new JSONArray();
            for (Object partObj : partList) {
                JSONObject part = (JSONObject) partObj;
                JSONObject convertedPart = extractPartData(part);
                parts.add(convertedPart);
            }
            originalJson.remove("PartList");
            originalJson.put("parts", parts);
        }
        return originalJson;
    }

    private static JSONArray extractPlateContour(JSONObject plate) {
        JSONArray plateContour = new JSONArray();
        JSONArray segments = plate.getJSONArray("SegmentList");
        for (int i = 0; i < segments.size(); i++) {
            JSONObject object = new JSONObject();
            JSONObject jsonObject = segments.getJSONObject(i);
            object.put("x1", jsonObject.getDouble("X1"));
            object.put("y1", jsonObject.getDouble("Y1"));
            object.put("x2", jsonObject.getDouble("X2"));
            object.put("y2", jsonObject.getDouble("Y2"));
            plateContour.add(object);
        }
        return plateContour;
    }

    private static JSONObject extractPartData(JSONObject part) {
        JSONObject convertedPart = new JSONObject();
        for (String key : part.keySet()) {
            if (key.equals("partModel")||key.equals("PartName")) {
                //中控提供的“PartList/partModel”属性值为空，则取“PartList/partName”
                String partModel = part.getString("partModel");
                if (StringUtils.isEmpty(partModel)){
                    convertedPart.put("partModel", part.getString("PartName"));
                }else {
                    convertedPart.put("partModel", partModel);
                }
            } else if (key.equals("contours")) {
                JSONArray contours = part.getJSONArray("contours");
                //转换生成新的contours
                JSONArray extractContours = extractContours(contours);
                convertedPart.put("contours", extractContours);
            }
        }
        return convertedPart;
    }

    private static JSONArray extractContours(JSONArray contours) {
        JSONArray extractContours = new JSONArray();

        for (Object contourObj : contours) {
            JSONObject contour = (JSONObject) contourObj;
            Iterator<String> iterator = contour.keySet().iterator();
            JSONObject jsonObject = new JSONObject();
            while (iterator.hasNext()) {
                String key = iterator.next();
                if (key.equals("IsOutsideContour")){
                    Integer contourType = convertContourType(contour.getBoolean("IsOutsideContour"));
                    jsonObject.put("contourType", contourType);
                }else if (key.equals("SegmentList")){
                    JSONArray segments = contour.getJSONArray("SegmentList");
                    JSONArray extractSegments =extractSegment(segments);
                    jsonObject.put("segments", extractSegments);
                }
            }
            extractContours.add(jsonObject);
        }
        return extractContours;
    }
    private static Integer convertContourType(boolean isOutside) {
        return isOutside ? 1 : 2;
    }

    private static JSONArray extractSegment(JSONArray segments) {
        JSONArray extractSegments = new JSONArray();
        for (Object segmentObj : segments) {
            JSONObject segment = (JSONObject) segmentObj;
            JSONObject jsonObject = new JSONObject();
            for (String key : segment.keySet()) {
                if (key.equals("type")) {
                    String type = convertType(segment.getString("type"));
                    jsonObject.put("type",type);
                    if ("LINE".equals(type)){
                        jsonObject.put("x1",segment.getDoubleValue("X1") );
                        jsonObject.put("y1",segment.getDoubleValue("Y1") );
                        jsonObject.put("x2",segment.getDoubleValue("X2") );
                        jsonObject.put("y2",segment.getDoubleValue("Y2") );
                    }
                    if ("ARC".equals(type)){
                        jsonObject.put("x1",segment.getDoubleValue("X1") );
                        jsonObject.put("y1",segment.getDoubleValue("Y1") );
                        jsonObject.put("x2",segment.getDoubleValue("X2") );
                        jsonObject.put("y2",segment.getDoubleValue("Y2") );
                        jsonObject.put("xc",segment.getDoubleValue("XC") );
                        jsonObject.put("yc",segment.getDoubleValue("YC") );
                        jsonObject.put("radius",segment.getDoubleValue("R") );
                        jsonObject.put("arcClockwise",segment.getBooleanValue("Clockwise") );
                    }
                    if ("CIRCLE".equals(type)){
                        jsonObject.put("xc",segment.getDoubleValue("XC") );
                        jsonObject.put("yc",segment.getDoubleValue("YC") );
                        jsonObject.put("radius",segment.getDoubleValue("R") );
                    }
                }
            }
            extractSegments.add(jsonObject);
        }
        return extractSegments;
    }

    private static String convertType(String type) {
        switch (type.toLowerCase()) {
            case "line":
                return "LINE";
            case "arc":
                return "ARC";
            case "circle":
                return "CIRCLE";
            default:
                return type;
        }
    }
}
