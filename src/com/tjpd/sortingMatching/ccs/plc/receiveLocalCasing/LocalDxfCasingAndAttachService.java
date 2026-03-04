package com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing;

import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.excel.ReadExcelUtil;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.util.*;

@Service
public class LocalDxfCasingAndAttachService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(LocalDxfCasingAndAttachService.class);//新增
    private final LogService logService = new LogService();


    /**
     *方法名称：preprocess(File file，String tempCasingFile,String casing_model,Double steel_thickness)
     * 入参：file 临时套料图目录对象、临时套料图文件名称、套料图型号、钢板厚度
     * 返回值：Map （key为套料图型号/厚度/验证成功失败标记/工件列表/套料图URL value  对应套料图型号/厚度/验证成功失败标记值/工件列表/套料图URL）
     */
    public Map<String, Object> preprocess(File file, String tempCasingFile, String casing_model, Double thickness) throws Exception {
        //(1)声明“返回值Map”变量。Map<String,Object> map = new LinkedHashMap<String,Object>()；
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        //(2)声明“验证成功失败标记”变量 boolean flag = true。
        boolean flag = true;
        //(3)声明“套料图工件列表”变量。List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>()。
        List<Map<String, Object>> parts = new ArrayList<Map<String, Object>>();
        //(4)声明“套料图URL”变量。
        String casingUrl = "";
        //(5)获取“临时套料图目录下的文件列表”。file.listFiles()。
        //(5)声明“是否有工件附属文件”变量。默认为“false”。
        boolean hasAttachFile = false;
        File[] files = file.listFiles();
        if (files != null) {
            //(6)遍历“临时套料图目录下的文件列表”，执行以下逻辑：
            for (File f : files){
                LinkedHashMap<String, Object> keyMap = new LinkedHashMap<>();
                keyMap.put("fileName",f.getName());
                if (f.getName().endsWith(".dxf")) {
                    //①　如果文件的后缀名为“.dxf”，则将当前套料图文件的全路径赋值给“套料图URL”，继续处理下一个文件。
                    casingUrl = f.getAbsolutePath();
                    continue;
                }
                //②　获取“附属文件工件列表”。
                //如果文件的后缀名为“.xls”和“.xlsx”，则调用“ReadExcelUtil”类的“readExcel”方法，将文件内容转换成List<Map<String,Object>>。
                List<Map<String, Object>> dataMapList = new ArrayList<Map<String, Object>>();
                if (f.getName().endsWith(".xls") || f.getName().endsWith(".xlsx")) {
                    List<Map<String, Object>> mapList = ReadExcelUtil.readExcel(f);
                    if (mapList == null || mapList.size() == 0) {
                        log.error(logService.formatMap("读取套料图附属文件内容为空", "TZJX", null,keyMap));
                    }else {
                        Object o = mapList.get(0).get("data");
                        if (o != null){
                            dataMapList = (List<Map<String, Object>>) o;
                        }
                    }
                }
                //如果文件的后缀名为“.csv”,则通过读取文本文件，将文件内容转换成List<Map<String,Object>>。
                if (f.getName().endsWith(".csv")) {
                    dataMapList = getCsvData(f);
                }
                //③　声明“工件型号”变量。字符串，默认为空。
                Set<String> partModelSet = new HashSet<String>();
                //④　声明“材质”变量。字符串，默认为空。
                String material = "";
                //⑤　遍历“附属文件工件列表”，给“套料图工件列表”赋值。
                //⑤　如果“附属文件工件列表”不为空，则将“是否有工件附属文件”变量赋值为“true”。
                if (!dataMapList.isEmpty()){
                    hasAttachFile = true;
                }
                for (int i = 0; i < dataMapList.size(); i++) {
                    //A.如果当前的工件型号为空，则记录错误日志“第XX行工件型号列不能为空”，结束处理。
                    Map<String, Object> objectMap = dataMapList.get(i);
                    String part_model = StringUtils.getStringValue(objectMap.get("工件型号"));
                    if (StringUtils.isEmpty(part_model)) {
                        log.error(logService.formatMap("第"+(i+2)+"行工件型号列不能为空", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    String partModelNum = StringUtils.getStringValue(objectMap.get("工件型号对应的数字编号"));
                    if (StringUtils.isEmpty(partModelNum)) {
                        partModelNum = "0";
                    }
                    //B.如果当前的工件型号不为空：
                        //如果“工件型号”变量为空，则当前工件型号赋值给“工件型号”变量。
//                    if (StringUtils.isEmpty(partModelSet)) {
//                        partModelSet = part_model;
//                    }
                        //如果“工件型号”变量不为空并且当前工件型号和“工件型号”变量相同，则记录错误日志“第XX行工件型号列内容相同”，结束处理。
                    if (partModelSet.contains(part_model)) {
                        log.error(logService.formatMap("第"+(i+2)+"行工件型号列内容重复", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    partModelSet.add(part_model);
                    //C.如果当前的型号数量为空，则记录错误日志“第XX行型号数量列不能为空”，结束处理。
                    String partModelQty = StringUtils.getStringValue(objectMap.get("型号数量"));
                    if (StringUtils.isEmpty(partModelQty)) {
                        log.error(logService.formatMap("第"+(i+2)+"行型号数量列不能为空", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    //D.如果当前的型号数量小于等于0，则记录错误日志“第XX行型号数量列必须为大于0的整数”，结束处理。
                    try {
                        Integer.parseInt(partModelQty);
                    } catch (NumberFormatException e) {
                        log.error(logService.formatMap("第"+(i+2)+"行型号数量列必须为大于0的整数", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    if (StringUtils.getIntegerValue(partModelQty) <= 0) {
                        log.error(logService.formatMap("第"+(i+2)+"行型号数量列必须为大于0的整数", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    //E.如果工件重量不为空并且工件重量小于等于0，则记录错误日志“第XX行工件重量列必须为大于0的数字”，结束处理
                    String partWeight = StringUtils.getStringValue(objectMap.get("工件重量（KG）"));
                    try {
                        Double.parseDouble(partWeight);
                    } catch (NumberFormatException e) {
                        log.error(logService.formatMap("第"+(i+2)+"行工件重量列必须为大于0的数字", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    if (!StringUtils.isEmpty(partWeight) && StringUtils.getDoubleValue(partWeight) <= 0) {
                        log.error(logService.formatMap("第"+(i+2)+"行工件重量列必须为大于0的数字", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    //F.如果当前的材质不为空：
                    String partMaterial = StringUtils.getStringValue(objectMap.get("材质"));
                        //如果“材质”变量为空，则当前材质赋值给“材质”变量。
                    if (StringUtils.isEmpty(material)) {
                        material = partMaterial;
                    }
                        //如果“材质”变量不为空并且当前材质和“材质”变量不同，则记录错误日志“第XX行材质列内容不同”，结束处理。
                    if (!StringUtils.isEmpty(material) && !material.equals(partMaterial)) {
                        log.error(logService.formatMap("第"+(i+2)+"行材质列内容不同", "TZJX", null,keyMap));
                        flag = false;
                        map.put("flag", flag);
                        return map;
                    }
                    //G.声明“工件信息”。Map<String,Oject> part = new LinkedHashMap<String,Object>()。
                    Map<String, Object> part = new LinkedHashMap<String, Object>();
                    //H.给“part”添加key为“partModelSet”，值为当前“工件型号”。
                    part.put("partModel", part_model);
                    //H.给“part”添加key为“partModelNum”，值为当前“工件型号”。
                    part.put("partModelNum", partModelNum);
                    //I.给“part”添加key为“partModelQty”，值为整数型的当前“工件型号数量”。
                    part.put("partModelQty", StringUtils.getIntegerValue(partModelQty));
                    //J.给“part”添加key为“partWeight”，值为数字型的当前“工件重量”。
                    part.put("partWeight", StringUtils.getDoubleValue(partWeight));
                    //K.给“part”添加key为“processRoute”，值为当前“工艺路线”。
                    String processRoute = StringUtils.getStringValue(objectMap.get("工艺路线"));
                    part.put("processRoute", processRoute);
                    //L.给“part”添加key为“others”，值为如下map:
                    Map<String, Object> othersMap = new LinkedHashMap<String, Object>();
                //声明“othersMap”。Map<String,Object> othersMap= new LinkedHashMap<String,Object>()。
                //只有列表中“H”列及以后所有列才需要添加到“othersMap”中，只有值非空时才需要添加到othersMap中，key取列表中第一行对应的值（列标题）。
                   //列名
                    //工位	用户名称	产品名称	生产令号	制作班组	备注	订单号	工程编号	工作令	构件号	规格	厂编号	钻孔
                    String station = StringUtils.getStringValue(objectMap.get("工位"));
                    if (!StringUtils.isEmpty(station)) {
                        othersMap.put("工位", station);
                    }
                    String userName = StringUtils.getStringValue(objectMap.get("用户名称"));
                    if (!StringUtils.isEmpty(userName)) {
                        othersMap.put("用户名称", userName);
                    }
                    String productName = StringUtils.getStringValue(objectMap.get("产品名称"));
                    if (!StringUtils.isEmpty(productName)) {
                        othersMap.put("产品名称", productName);
                    }
                    String productionLet = StringUtils.getStringValue(objectMap.get("生产令号"));
                    if (!StringUtils.isEmpty(productionLet)) {
                        othersMap.put("生产令号", productionLet);
                    }
                    String productionTeam = StringUtils.getStringValue(objectMap.get("制作班组"));
                    if (!StringUtils.isEmpty(productionTeam)) {
                        othersMap.put("制作班组", productionTeam);
                    }
                    String remarks = StringUtils.getStringValue(objectMap.get("备注"));
                    if (!StringUtils.isEmpty(remarks)) {
                        othersMap.put("备注", remarks);
                    }
                    String orderNumber = StringUtils.getStringValue(objectMap.get("订单号"));
                    if (!StringUtils.isEmpty(orderNumber)) {
                        othersMap.put("订单号", orderNumber);
                    }
                    String projectNumber = StringUtils.getStringValue(objectMap.get("工程编号"));
                    if (!StringUtils.isEmpty(projectNumber)) {
                        othersMap.put("工程编号", projectNumber);
                    }
                    String workLet = StringUtils.getStringValue(objectMap.get("工作令"));
                    if (!StringUtils.isEmpty(workLet)) {
                        othersMap.put("工作令", workLet);
                    }
                    String componentNumber = StringUtils.getStringValue(objectMap.get("构件号"));
                    if (!StringUtils.isEmpty(componentNumber)) {
                        othersMap.put("构件号", componentNumber);
                    }
                    String spec = StringUtils.getStringValue(objectMap.get("规格"));
                    if (!StringUtils.isEmpty(spec)) {
                        othersMap.put("规格", spec);
                    }
                    String factoryNumber = StringUtils.getStringValue(objectMap.get("厂编号"));
                    if (!StringUtils.isEmpty(factoryNumber)) {
                        othersMap.put("厂编号", factoryNumber);
                    }
                    String drillHole = StringUtils.getStringValue(objectMap.get("钻孔"));
                    if (!StringUtils.isEmpty(drillHole)) {
                        othersMap.put("钻孔", drillHole);
                    }
                    part.put("others", othersMap);
                //M.将“part”添加到“parts”。
                    parts.add(part);
                }
                map.put("material", material);
            }
            //(7)验证“套料图URL”是否为空。如果“套料图URL”为空，则记录错误日志“套料图目录下不存在套料图图纸文件”，组织“返回值变量（其中flag=false）”并返回。
            if (StringUtils.isEmpty(casingUrl)) {
                LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                hashMap.put("fileName", file.getName());
                log.error(logService.formatMap("套料图目录下不存在套料图图纸文件", "TZJX", null,hashMap));
                flag = false;
                map.put("flag", flag);
                return map;
            }
            //(8)验证“套料图工件列表”是否为空，如果“套料图工件列表”为空，则记录错误日志“套料图目录下不存在工件图纸文件”，组织“返回值变量（其中flag=false）”并返回。
//            if (parts.isEmpty()) {
//                LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
//                hashMap.put("fileName", file.getName());
//                log.error(logService.formatMap("套料图目录下不存在工件图纸文件或未在附属文件找到工件信息，请检查附属文件是否正确提供", "TZJX", null,hashMap));
//                flag = false;
//                map.put("flag", flag);
//                return map;
//            }
            //组织返回值变量并返回（其中flag=true；casing_model=“套料图名称”变量；steel_thickness=double类型“钢板厚度”变量；steel_material=“材质”；
            // parts=“套料图工件列表”；casingUrl=“套料图URL”变量） partExtendFile。
            map.put("flag", flag);
            map.put("casing_model", casing_model);
            map.put("steel_thickness", thickness);
            map.put("casingUrl", casingUrl);
            map.put("parts", parts);
            map.put("partExtendFile", hasAttachFile);
        }
        return map;
    }

    public static List<Map<String, Object>> getCsvData(File file) throws Exception {
        List<Map<String, Object>> csvFileList = new ArrayList<>();
        InputStreamReader in = null;
        String s = null;
        try {
            InputStream inputStream = Files.newInputStream(file.toPath());
            in = new InputStreamReader(inputStream, "gb2312");
            BufferedReader bufferedReader = new BufferedReader(in);
            String line = null;
            LinkedHashMap<Integer, String> integerStringLinkedHashMap = new LinkedHashMap<>();
            //序号	套料图型号	工件型号	型号数量	工件重量（KG）	材质	工艺路线	工位	用户名称	产品名称	生产令号	制作班组	备注	订单号	工程编号	工作令	构件号	规格	厂编号	钻孔
            integerStringLinkedHashMap.put(0,"序号");
            integerStringLinkedHashMap.put(1,"套料图型号");
            integerStringLinkedHashMap.put(2,"工件型号");
            integerStringLinkedHashMap.put(3,"型号数量");
            integerStringLinkedHashMap.put(4,"工件型号对应的数字编号");
            integerStringLinkedHashMap.put(5,"工件重量（KG）");
            integerStringLinkedHashMap.put(6,"材质");
            integerStringLinkedHashMap.put(7,"工艺路线");
            integerStringLinkedHashMap.put(8,"工位");
            integerStringLinkedHashMap.put(9,"用户名称");
            integerStringLinkedHashMap.put(10,"产品名称");
            integerStringLinkedHashMap.put(11,"生产令号");
            integerStringLinkedHashMap.put(12,"制作班组");
            integerStringLinkedHashMap.put(13,"备注");
            integerStringLinkedHashMap.put(14,"订单号");
            integerStringLinkedHashMap.put(15,"工程编号");
            integerStringLinkedHashMap.put(16,"工作令");
            integerStringLinkedHashMap.put(17,"构件号");
            integerStringLinkedHashMap.put(18,"规格");
            integerStringLinkedHashMap.put(19,"厂编号");
            integerStringLinkedHashMap.put(20,"钻孔");

            while ((line = bufferedReader.readLine()) != null) {
                String[] split = line.split(",");
                Map<String, Object> map = new HashMap<>();
                for (int i = 0; i < split.length; i++) {
                    if (StringUtils.getStringValue(integerStringLinkedHashMap.get(i)).equals(split[i])){
                        continue;
                    }
                    map.put(StringUtils.getStringValue(integerStringLinkedHashMap.get(i)), split[i]);
                }
                if (map.isEmpty()){
                    continue;
                }
                csvFileList.add(map);
            }
        } finally{
            if(in!=null)in.close();
        }
        return csvFileList;
    }

    public static void main(String[] args) throws Exception {
        File file = new File("D:\\puda\\100-工业智能制造项目公用文档\\04_设计文档\\套料图型号_钢板厚度（模板）.csv");
         getCsvData(file);
    }
}
