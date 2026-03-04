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
import java.io.IOException;
import java.util.*;

@Service
public class LocalJsonCasingFormat1Service {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(LocalJsonCasingFormat1Service.class);//新增
    private final LogService logService = new LogService();

    /**
     * 入参：file 临时套料图目录对象、临时套料图文件名称、套料图型号、钢板厚度
     * 返回值：Map （key为套料图型号/厚度/验证成功失败标记/工件列表/套料图URL value  对应套料图型号/厚度/验证成功失败标记值/工件列表/套料图URL）
     */
    public Map<String, Object> preprocess(File file, String tempCasingFile, String casing_model, Double thickness) {
        //(1)声明“返回值Map”变量。Map<String,Object> map = new LinkedHashMap<String,Object>()；
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        //(2)声明“验证成功失败标记”变量 boolean flag = true。
        boolean flag = true;
        //(3)声明“套料图URL”变量。
        String casingUrl = "";
        //(4)获取“临时套料图目录下的文件列表”。file.listFiles()。
        File[] files = file.listFiles();
        //(5)遍历“临时套料图目录下的文件列表”，执行以下逻辑：
        LinkedHashMap<String, Object> keyMap = new LinkedHashMap<>();
        keyMap.put("fileName", file.getName());
        if (files != null){
            for (File f : files) {

                keyMap.put("fileName", f.getName());
                //①　如果文件的后缀名不为“.json”，则继续处理下一个文件。
                if (!f.getName().endsWith(".json")) {
                    continue;
                }
                //②　获取“JSON文件内容”。读取当前文件内容。如果文件内容为空,则记录错误日志“JSON文件内容不能为空”，组织“返回值变量（其中flag=false）”并返回。
                String jsonString = null;
                try {
                    jsonString = FileUtils.readFileToString(f, "UTF-8");
                    if (StringUtils.isEmpty(jsonString)) {
                        log.error(logService.formatMap("定时扫描图纸导入失败!JSON文件内容不能为空", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                } catch (IOException e) {
                    keyMap.put("ERROR", StringUtils.getExceptionInfo(e));
                    log.error(logService.formatMap("定时扫描图纸导入失败!读取当前文件内容异常", "TZJX", null,keyMap));
                    flag = false;
                    map.put("flag", flag);
                    return map;
                }
                JSONObject jsonObject =null;
                try {
                    jsonObject = JSONObject.parseObject(jsonString);//解析的数据
                } catch (Exception e) {
                    keyMap.put("ERROR", StringUtils.getExceptionInfo(e));
                    log.error(logService.formatMap("定时扫描图纸导入失败!当前文件内JSON格式错误！", "TZJX", null,keyMap));
                    flag = false;
                    map.put("flag", flag);
                    return map;
                }
                if (jsonObject == null) {
                    log.error(logService.formatMap("定时扫描图纸导入失败!当前文件内JSON内容空！", "TZJX", null,keyMap));
                    flag = false;
                    map.put("flag", flag);
                    return map;
                }
                //③　如果入参的“套料图型号”或“钢板厚度”为空，
                if (StringUtils.isEmpty(casing_model) || thickness == null) {
                    // 则调用“获取工件列表”子方法，获取“套料图型号”或“钢板厚度”，给入参的“套料图型号”和“钢板厚度”赋值。
                    //③　声明“材质”变量。
                    Map<String, Object> partList = getPartList(jsonString);

                    if (partList.containsKey("flag")){
                        log.error(logService.formatMap("定时扫描图纸导入失败!文件内容不符合要求，请检查文件", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    casing_model = StringUtils.getStringValue(partList.get("casing_model"));
//                    thickness = StringUtils.getDoubleValue(partList.get("steel_thickness"));
                    String material = StringUtils.getStringValue(partList.get("material"));
                    map.put("material", material);
                    //④　给“套料图工件列表”变量赋值。
                    // 根据“JSON文件内容”，调用“获取工件列表”子方法，
                    // 获取“套料图工件列表”，将获取到的“套料图工件列表”赋值给“套料图工件列表”变量。
                    Object parts = partList.get("parts");
                    //⑤　验证“套料图工件列表”是否为空，
                    // 如果“套料图工件列表”为空，
                    // 则记录错误日志“套料图目录中不存在工件图纸文件”，组织“返回值变量（其中flag=false）”并返回。
                    if (parts == null) {
                        log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录中不存在工件图纸文件", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    Object steelThickness = partList.get("steel_thickness");
                    if (steelThickness!=null){
                        try {
                            thickness = Double.parseDouble(steelThickness.toString());
                            if (thickness<=0){
                                log.error(logService.formatMap("套料图厚度必须是大于0的数字", "TZJX", null,keyMap));
                                flag = false;
                                map.put("flag", flag);
                                return map;
                            }
                        } catch (NumberFormatException e) {
                            log.error(logService.formatMap("套料图厚度必须是大于0的数字", "TZJX", null,keyMap));
                            flag = false;
                            map.put("flag", flag);
                            return map;
                        }
                    }
                    map.put("parts", parts);
                }

                //⑥　获取“套料图URL”。
                // new File(入参“临时套料图目录对象”，入参“临时套料图文件名称”+“_std.json”).getPath()。
                casingUrl = new File(file, tempCasingFile + "_std.json").getPath();
                //⑦　根据“JSON文件内容”和“套料图URL”，调用“生成转换后的新json文件内容”。
                flag = createNewJsonFile(jsonString, casingUrl);
                //组织返回值变量并返回（其中flag=true；casing_model=“套料图名称”变量；steel_thickness=double类型“钢板厚度”变量，parts=“套料图工件列表”，casingUrl=“套料图URL”变量）。
                map.put("flag", flag);
                map.put("casing_model", casing_model);
                map.put("steel_thickness", thickness);
                map.put("casingUrl", casingUrl);

                return map;
            }
        }else {
            log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录下不存在文件信息", "TZJX", null,keyMap));
            flag = false;
            map.put("flag", flag);
        }

        return map;
    }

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
            JSONObject data = jsonObject.getJSONObject("data");
            JSONObject convertedJson = convertToJsonFormat(data);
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
            if (key.equals("PartName")) {
                convertedPart.put("partModel", part.getString("PartName"));
            } else if (key.equals("contours")) {
                JSONArray contours = part.getJSONArray("contours");
                //转换生成新的contours
                JSONArray extractContours = extractContours(contours);
                convertedPart.put("contours", extractContours);
            }else {
                convertedPart.put(key, part.get(key));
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



    /**
     * 方法名称：getPartList(String fileContent)
     * 入参：fileContent 文件内容
     * 返回值：Map （key为套料图型号/厚度/List 工件列表,value  对应套料图型号/厚度/套料图工件列表）
     */
    public Map<String,Object> getPartList(String fileContent) {
        Map<String,Object> map = new LinkedHashMap<String,Object>();
        //(1)声明“套料图工件列表”变量。
        // List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>()。
        List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>();
        //(2)获取套料图型号和钢板厚度。
        // “json文件内容”中“data”下的“PrgName”为套料图型号，“json文件内容”中“data”下的“Thickness”为钢板厚度。“json文件内容”中“data”下的“Material”为材质。
        String casing_model = null;
        Double steel_thickness = null;
        String material = null;
        JSONArray jsonArray = null;
        try {
            JSONObject jsonObject = JSON.parseObject(fileContent);
            casing_model = jsonObject.getJSONObject("data").getString("PrgName");
            steel_thickness = jsonObject.getJSONObject("data").getDouble("Thickness");
            material = jsonObject.getJSONObject("data").getString("Material");

            //(3)遍历“json文件内容”中“data”属性下的“PartList”，给“套料图工件列表”赋值。
            jsonArray = jsonObject.getJSONObject("data").getJSONArray("PartList");
        } catch (Exception e) {
            map.put("flag",false);
            return map;
        }
        for (int i = 0; i < jsonArray.size(); i++) {
            //①　声明“工件信息”。Map<String,Oject> part = new LinkedHashMap<String,Object>()。
            Map<String,Object> part = new LinkedHashMap<String,Object>();
            //②　获取“工件型号”。获取“PartList”下“PartName”属性值。
            JSONObject partObject = jsonArray.getJSONObject(i);
            //③　给“part”添加key为“partModel”，值上面获取的“工件型号”。
            part.put("partModel", partObject.getString("PartName"));
            //④　给“part”添加key为“partThickness”，值为“PartList”下“Thickness”。
            part.put("partThickness", partObject.getDouble("Thickness"));
            //⑤　给“part”添加key为“partWeight”，值为“PartList”下“PartWeight”。
            part.put("partWeight", partObject.getDouble("PartWeight"));
            //⑥　给“part”添加key为“others”，值为如下map:
            //声明“othersMap”。Map<String,Object> others = new LinkedHashMap<String,Object>()。
            Map<String,Object> others = new LinkedHashMap<String,Object>();
            others.put("WoNo", partObject.get("WoNo"));
            others.put("NestpartID", partObject.get("NestpartID"));
            others.put("Material", partObject.get("Material"));
            others.put("Thickness", partObject.get("Thickness"));
            others.put("PartLength", partObject.get("PartLength"));
            others.put("PartWidth", partObject.get("PartWidth"));
            others.put("Partdata1", partObject.get("Partdata1"));
            others.put("Partdata2", partObject.get("Partdata2"));
            others.put("Partdata3", partObject.get("Partdata3"));
            others.put("Partdata4", partObject.get("Partdata4"));
            others.put("Partdata5", partObject.get("Partdata5"));
            others.put("Partdata6", partObject.get("Partdata6"));
            others.put("Partdata7", partObject.get("Partdata7"));
            others.put("Partdata8", partObject.get("Partdata8"));
            others.put("Partdata9", partObject.get("Partdata9"));
            others.put("Partdata10", partObject.get("Partdata10"));
            others.put("Partdata11", partObject.get("Partdata11"));
            others.put("Partdata12", partObject.get("Partdata12"));
            others.put("Partdata13", partObject.get("Partdata13"));
            others.put("Partdata14", partObject.get("Partdata14"));
            others.put("Cutrowid", partObject.get("Cutrowid"));
            //根据上面截图，将红框中的属性添加到“othersMap”中。
            //⑦　将“part”添加到“parts”。
            part.put("others", others);
            parts.add(part);
        }
        //(4)组织返回值（套料图型号为“套料图型号”，钢板厚度为“钢板厚度”，工件列表为“套料图工件列表”）。
        map.put("casing_model", casing_model);
        map.put("steel_thickness", steel_thickness);
        map.put("material", material);
        map.put("parts", parts);
        return map;
    }

}
