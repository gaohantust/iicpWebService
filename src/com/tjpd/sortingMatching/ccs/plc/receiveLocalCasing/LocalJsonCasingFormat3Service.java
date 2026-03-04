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
public class LocalJsonCasingFormat3Service {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(LocalJsonCasingFormat3Service.class);//新增
    private final LogService logService = new LogService();

    /**
     * 方法名称：getPartList(String fileContent)
     * 入参：fileContent 文件内容
     * 返回值：Map （key为套料图型号/厚度/材质/List 工件列表）
     */
    public Map<String, Object> getPartList(String fileContent) {
        //(1)声明“套料图工件列表”变量。List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>()。
        List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>();
        Map<String,Object> map = new LinkedHashMap<String,Object>();
        //(2)获取套料图型号、钢板厚度和材质。
        // “json文件内容”中“NestID”为套料图型号，
        // “json文件内容”中“Thickness”为钢板厚度，
        // “json文件内容”中“Material”为材质。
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
        //(3)遍历“json文件内容”中“PartList”，给“套料图工件列表”赋值。

        for (int i = 0; i < jsonArray.size(); i++){
            JSONObject partObject = jsonArray.getJSONObject(i);
            //①　声明“工件信息”。Map<String,Oject> part = new LinkedHashMap<String,Object>()。
            Map<String,Object> part = new LinkedHashMap<String,Object>();
            //②　获取“工件型号”。获取“PartList”下“partModel”属性值，
            // 如果“PartList”下“partModel”属性值为空，获取“PartList”下“partName”属性值。
            if (StringUtils.isEmpty(partObject.getString("partModel"))){
                part.put("partModel", partObject.get("partName"));
            }else {
                part.put("partModel", partObject.get("partModel"));
            }
            //③　获取“工件净重”。获取“PartList”下“partWeight”属性值。
            //④　获取“工艺路线”。获取“PartList”下“processRoute”属性值。
            //⑤　获取“图形码打码内容”。获取“PartList”下“graphCodeContent”属性值。
            //⑥　获取“明码打码内容”。获取“PartList”下“plainCodeContent”属性值。
            //⑦　给“part”添加key为“partModel”，值上面获取的“工件型号”。
            //⑧　给“part”添加key为“partThickness”，值为“钢板厚度”。
            part.put("partThickness", steel_thickness);
            //⑨　给“part”添加key为“partWeight”，值为上面获取的“工件净重”。
            part.put("partWeight", partObject.getDoubleValue("partWeight"));
            //⑩　给“part”添加key为“processRoute”，值为上面获取的“工艺路线”。
            part.put("processRoute", partObject.getString("processRoute"));
            //⑪　给“part”添加key为“graph_code_content”，值为上面获取的“图形码打码内容”。
            part.put("graphCodeContent", partObject.getString("graphCodeContent"));
            //⑫　给“part”添加key为“plain_code_content”，值为上面获取的“明码打码内容”。
            part.put("plainCodeContent", partObject.getString("plainCodeContent"));
            //⑬　将“part”添加到“parts”。
            parts.add(part);
        }
        //组织返回值（套料图型号为“套料图型号”，钢板厚度为“钢板厚度”，材质为“材质”，工件列表为“套料图工件列表”）。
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
    /**
     * 方法名称：createNewJsonFile(String fileContent，String newFilePath)
     * 入参：fileContent 文件内容,newFilePath 生成新文件的路径
     * 返回值：boolean(true 成功，false 失败)
     */
    public boolean createNewJsonFile(String fileContent, String newFilePath) {
        try {
            //(1)声明“是否生成新文件”变量。booean flag = false。
            //(2)根据“json文件内容”，组织“生成新的json报文内容”。根据表格JSON报文转换属性对应关系组织报文。
            String modifyJson = modifyJson(fileContent);
            if (!StringUtils.isEmpty(modifyJson)) {
                FileUtils.writeStringToFile(new File(newFilePath), modifyJson, "UTF-8");
            }else {
                return false;
            }
        }catch (Exception e) {
            LinkedHashMap<String, Object> keyMap = new LinkedHashMap<>();
            keyMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("定时扫描图纸导入失败!创建新JSON文件异常", "TZJX", null,keyMap));
            return false;
        }
        return true;
    }


    public  String modifyJson(String originalJson) {
        try {
            // 将原始JSON字符串转换为JSONObject
            JSONObject jsonObject = JSON.parseObject(originalJson);
//            JSONObject data = jsonObject.getJSONObject("data");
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
        for (Object segmentObj : segments) {
            JSONObject segment = (JSONObject) segmentObj;
            JSONObject jsonObject = new JSONObject();
            Set<String> keySet = segment.keySet();
            for (String key : keySet) {
                if (key.equals("type")) {
                    jsonObject.put("type", convertType(segment.getString("type")));
                }else if (key.equals("CCW")){
                    jsonObject.put(convertKey(key), !segment.getBoolean(key));
                } else {
                    jsonObject.put(convertKey(key), segment.get(key));
                }


            }
            plateContour.add(jsonObject);
        }
        return plateContour;
    }
    private static JSONObject extractPartData(JSONObject part) {
        JSONObject convertedPart = new JSONObject();
        for (String key : part.keySet()) {
            if (key.equals("partModel")||key.equals("PartName")) {
                //中控提供的“PartList/partModel”属性值为空，则娶“PartList/partName”
                String partModel = part.getString("partModel");
                if (StringUtils.isEmpty(partModel)){
                    convertedPart.put("partModel", part.getString("partName"));
                }else {
                    convertedPart.put("partModel", partModel);
                }
            } else if (key.equals("Contours")) {
                JSONArray contours = part.getJSONArray("Contours");
                //转换生成新的contours
                JSONArray extractContours = extractContours(contours);
                convertedPart.put("contours", extractContours);
            }else if (key.equals("CodePosition")){
                JSONArray codePosition = part.getJSONArray("CodePosition");
                //转换生成新的codePositions
                JSONArray extractCodePosition = extractCodePosition(codePosition);
                convertedPart.put("codePositions", extractCodePosition);

            } else {
                convertedPart.put(key, part.get(key));
            }
        }


        return convertedPart;
    }

    private static JSONArray extractCodePosition(JSONArray codePositions) {

        JSONArray extractSegments = new JSONArray();
        for (Object codePositionObj : codePositions) {
            JSONObject codePosition = (JSONObject) codePositionObj;
            JSONObject jsonObject = new JSONObject();
            for (String key : codePosition.keySet()) {
                if (key.equals("Size")){
                    jsonObject.put("length", codePosition.get("Size"));
                    jsonObject.put("width", codePosition.get("Size"));
                }else {
                    jsonObject.put(convertCodeKey(key), codePosition.get(key));
                }
            }
            extractSegments.add(jsonObject);
        }

        return extractSegments;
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
                } else {
                    jsonObject.put(key, contour.get(key));
                }
            }
            extractContours.add(jsonObject);
        }
        return extractContours;
    }

    private static JSONArray extractSegment(JSONArray segments) {
        JSONArray extractSegments = new JSONArray();
        for (Object segmentObj : segments) {
            JSONObject segment = (JSONObject) segmentObj;
            JSONObject jsonObject = new JSONObject();
            for (String key : segment.keySet()) {
                if (key.equals("type")) {
                    jsonObject.put("type", convertType(segment.getString("type")));
                }else if (key.equals("CCW")){
                    jsonObject.put(convertKey(key), !segment.getBoolean(key));
                }else {
                    jsonObject.put(convertKey(key), segment.get(key));
                }

            }
            extractSegments.add(jsonObject);
        }

        return extractSegments;
    }

    private static String convertCodeKey(String key) {
        switch (key) {
            case "X":
                return "xc";
            case "Y":
                return "yc";
            case "R":
                return "angle";
            default:
                return key;
        }
    }

    private static String convertKey(String key) {
        switch (key) {
            case "X1":
                return "x1";
            case "Y1":
                return "y1";
            case "X2":
                return "x2";
            case "Y2":
                return "y2";
            case "XC":
                return "xc";
            case "YC":
                return "yc";
            case "R":
                return "radius";
            case "clockwise":
            case "CCW":
                return "arcClockwise";
            case "Angle1":
                return "startAngle";
            case "Angle2":
                return "endAngle";
            default:
                return key;
        }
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

    private static Integer convertContourType(boolean isOutside) {
        return isOutside ? 1 : 2;
    }
}
