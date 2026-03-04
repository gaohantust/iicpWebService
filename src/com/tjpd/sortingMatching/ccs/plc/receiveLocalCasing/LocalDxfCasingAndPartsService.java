package com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing;

import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.tasks.ReceiveLocalCasingSF;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
@Service
public class LocalDxfCasingAndPartsService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(LocalDxfCasingAndPartsService.class);//新增
    private final LogService logService = new LogService();

    /**
     * 方法名称：preprocess(File file，String tempCasingFile,String casing_model,Double steel_thickness)
     * 入参：file 临时套料图目录对象、临时套料图文件名称、套料图型号、钢板厚度
     * 返回值：Map （key为套料图型号/厚度/验证成功失败标记/工件列表/套料图URL value  对应套料图型号/厚度/验证成功失败标记值/工件列表/套料图URL）
     */
    public Map<String,Object> preprocess(File file, String tempCasingFile, String casing_model, Double steel_thickness) {
        //(1)声明返回值变量Map<String,Object> map = new LinkedHashMap<String,Object>()；
        Map<String,Object> map = new LinkedHashMap<String,Object>();
        //(2)声明“验证成功失败标记”变量 boolean flag = true。
        boolean flag = true;
        //(3)获取“临时套料图目录下的文件列表”。file.listFiles()。
        File[] files = file.listFiles();
        //(4)声明“套料图URL”变量。
        String casingUrl = "";
        //(5)声明“套料图工件列表”变量。List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>()。
        List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>();
        //(6)遍历“临时套料图目录下的文件列表”，执行以下逻辑：
        if (files != null) {
            for (File f : files) {
                //①　如果文件的后缀名不为“.dxf”，则继续处理下一个文件。
                if (!f.getName().endsWith(".dxf")) {
                    continue;
                }
                //②　如果当前文件的文件名去掉扩展名后与“临时套料图文件名称”相同，则首先将当前文件的全路径赋值给“套料图URL”，然后继续处理下一个文件。
                if (f.getName().replace(".dxf", "").equals(tempCasingFile)) {
                    casingUrl = f.getAbsolutePath();
                    continue;
                }
                //③　组织工件信息并添加到工件列表。声明“工件信息”Map<String,Object> part = new LinkedHashMap<String,Object>()。
                Map<String,Object> part = new LinkedHashMap<String,Object>();
                //partModel:不带后缀的当前文件名称。
                String partModel = f.getName().substring(0, f.getName().lastIndexOf("."));
                part.put("partModel", partModel);
                //partUrl：当前文件的全路径。
                part.put("partUrl", f.getAbsolutePath());
                //partThickness：“钢板厚度”变量。
                part.put("partThickness", steel_thickness);
                //将“工件信息”添加到“套料图工件列表”变量中。
                part.put("partModelQty", -1);
                parts.add(part);

            }
            //(7)验证“套料图URL”是否为空。如果“套料图URL”为空，
            // 则记录错误日志“套料图目录下不存在套料图图纸文件”，组织“返回值变量（其中flag=false）”并返回。
            if (StringUtils.isEmpty(casingUrl)){
                log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录下不存在套料图图纸文件", "TZJX", null,null));
                flag = false;
            }
            //(8)验证“套料图工件列表”是否为空，如果“套料图工件列表”为空，
            // 则记录错误日志“套料图目录下不存在工件图纸文件”，组织“返回值变量（其中flag=false）”并返回。
            if (parts.size() == 0) {
                log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录下不存在工件图纸文件", "TZJX", null,null));
                flag = false;
            }
            //(9)组织返回值变量并返回（其中flag=true；casing_model=“套料图名称”变量；steel_thickness=double类型“钢板厚度”变量，parts=“套料图工件列表”，casingUrl=“套料图URL”变量）。
            map.put("flag", flag);
            map.put("casing_model", casing_model);
            map.put("steel_thickness", steel_thickness);
            map.put("parts", parts);
            map.put("casingUrl", casingUrl);
            map.put("material", null);

        }else {
            log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录下不存在套料图以及工件图纸文件", "TZJX", null,null));
            flag = false;
            map.put("flag", flag);
        }
        return map;
    }

}
