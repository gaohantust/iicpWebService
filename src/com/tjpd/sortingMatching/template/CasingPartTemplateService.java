package com.tjpd.sortingMatching.template;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.taskAnalysisResult.service.TaskAnalysisResultService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnPartVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnTemplateVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CasingPartTemplateService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(CasingPartTemplateService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private CasingService casingService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private StationService stationService;

    /**
     * sendTemplate(String casing,List<CasingPart> parts,Station station3，int generationType)
     * 入参：casing 套料图型号，parts 套料图工件实体列表，station3三级工位实体,generationType 模板生成方式（1：先删除目录下所有模板文件，然后重新生成模板文件，2：先删除同名模板文件，然后重新生成模板文件，3：同名模板不存在时生成模板文件）
     * 返回值：无
     */
    public void sendTemplate(String casing, List<CasingPart> parts, Station station3, int generationType) {
        Map<String, Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("casing_model", casing);
        String stationNo = station3.getStationNo();
        keyFieldsMap.put("station_no3", stationNo);
        //1.获取“套料图实体”。根据入参的“套料图型号”从“套料图表”获取。
        Casings casingEntity = casingService.findByID(casing);
        //2.声明“目标主机套料图型号模板目录”变量，赋值为：入参“三级工位实体”的“当前发送模板根目录”+“//”+套料图型号。
        String visionTemplatesShareFolders = station3.getVisionTemplatesShareFolders();
        if (visionTemplatesShareFolders.contains("=")){
            //截取字符 = 之后的字符为目标主机套料图型号模板目录
            visionTemplatesShareFolders = visionTemplatesShareFolders.substring(visionTemplatesShareFolders.indexOf("=") + 1);
        }

        String folder = visionTemplatesShareFolders + "\\" + casing;
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //3.如果“模版生成方式”为1（先删除目录下所有模板文件，然后重新生成模板文件）。则删除“目标主机套料图型号模板目录”对应的目录。
        if (generationType== 1 && "0".equals(visionInterfaceType)){
            File file = new File(folder);
            if (file.exists()) {
                try {
                    FileUtil.deleteDirectory(file);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        }
        //4.如果入参的“套料图工件实体列表”为空，则记录信息日志“需发送的套料图工件列表为空，无需发送模板”，结束处理。
        if (parts == null || parts.isEmpty()) {
            log.debug(logService.formatMap("需发送的套料图工件列表为空，无需发送模板", station3.getStationNoL1(), null, keyFieldsMap));
        }

        int successNum = 0;
        int errorNum = 0;

        //5.遍历入参“套料图工件实体列表”，对每个工件进行发送模板处理。
        for (CasingPart part : parts) {
            //1)获取“工件信息”。调用“ReturnPartService”的“getPartInfo”方法。入参为：
            //“套料图型号”：当前套料图工件的“套料图ID”。
            String casing_model = casingEntity.getId();
            //“工件序号”：当前套料图工件的“工件序号”。
            int sortNumber = part.getSort_number();
            //“三级工位编号”：“三级工位实体”的“工位编号”。
            //“工位类型”：“三级工位实体”的“工位类型”。
            int stationType = station3.getStationType();
            //“三级工位的工位SN”:“三级工位实体”的“工位顺序号”。
            int stationSortNumber = station3.getSortNumber();
            //“工位坐标原点”：“三级工位实体”的“工位坐标原点”。
            int originPosition = station3.getOriginPosition();
            //“钢板长度”：“套料图实体”的“钢板长度”。
            double plateLength = casingEntity.getSteel_length();
            //“钢板宽度”：“套料图实体”的“钢板宽度”。
            double plateWidth = casingEntity.getSteel_width();
            //“工件图路径”：套料图工件的“图片路径”。
            String imagePath = part.getImage_path();
            //“偏移量”：0。
            //“是否虚拟钢板”：0否。



            Map partInfo = returnPartService.getPartInfo(casing_model,null,sortNumber,stationNo,stationType,stationSortNumber,originPosition,plateLength,plateWidth,0,imagePath,0);
            //2)获取“特征点信息”。调用“ReturnPartService”的“getFeaturePoints”方法。
            //“二级工位编号”:“三级工位实体”的“上级工位id”。
            //“三级工位编号”：“三级工位实体”的“工位编号”。
            //“任务编号”：空字符串。
            //“套料图型号”：当前套料图工件的“套料图ID”。
            //“工件序号”：当前套料图工件的“工件序号”。
            //“工位类型”：“三级工位”的“工位类型”。
            //“工位坐标原点”：“三级工位”的“工位坐标原点”。
            //“钢板长度”：“套料图实体”的“钢板长度”。
            //“钢板宽度”：“套料图实体”的“钢板宽度”。
            //“偏移量”：0。
            //“是否虚拟钢板”：0否。
            List<LinkedHashMap<String, Object>> featurePoints = returnPartService.getFeaturePoints(stationService.getStationByNo(station3.getParentId()), station3, null, casing_model, sortNumber, stationType, originPosition, plateLength, plateWidth, 0, 0);
            //3)组织发送报文内容。根据上面获取的工件信息和特征点信息组织报文。
            //4)JSON文件名称为：当前工件序号.json。模板图片文件名称为：当前工件序号.png。
            String jsonFileName = sortNumber + ".json";
//            String pngFileName = sortNumber + ".png";
            JSONObject jsonObject = new JSONObject();
            JSONObject data = new JSONObject();
            data.put("casing_model", casing_model);
            data.put("use_type", 11);
            data.put("is_sort", 1);
            data.put("is_immediate_pallet", 1);

            data.put("part_info", partInfo);
            data.put("feature_points", featurePoints);
            data.put("suckers", new JSONArray());
            data.put("code_info", new JSONArray());
            data.put("polish_edge_info", new JSONArray());
            jsonObject.put("status", 0);
            jsonObject.put("message", "成功");
            jsonObject.put("data", data);
            jsonObject.put("web_share_path", data);
            String web_share_path = stationService.getParam("local_share_folder");
            jsonObject.put("web_share_path", web_share_path);
            String drawing_dir = stationService.getParam("drawing_dir");
            imagePath = drawing_dir + imagePath;
            //①　本机源模板图片文件路径为：图纸根目录+“图片本地相对路径”。带图片扩展名。
            //②　目标主机模板图片文件路径为：目标主机套料图型号模板目录+“//”+“工件序号”。不带图片扩展名。
            //④　调用模板发送器进行发送模板。

            //南通项目工作站解析发送模版会将所有工件的模板一条一条都打印出来，这里修改成，记录工发送多少模板成功多少失败多少，并且发送模版方法中如果是这种工作站解析调用的需要将单个工件模板日志改成debug级别
            keyFieldsMap.put("SORT_NUMBER",sortNumber);
            keyFieldsMap.put("drawingTemplate",1);


            log.debug(logService.formatMap("发送套料图工件模板开始", station3.getStationNoL1(), null, keyFieldsMap));
            DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(station3.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                    .send(station3, folder, jsonFileName, jsonObject, imagePath, null, keyFieldsMap);


            if (isSend.getCode()==0){
                log.debug(logService.formatMap("发送套料图工件模板结束", station3.getStationNoL1(), null, keyFieldsMap));
                successNum++;
            }else {
                errorNum++;
                keyFieldsMap.put("error", isSend.getMessage());
                log.error(logService.formatMap("发送套料图工件模板结束", station3.getStationNoL1(), null, keyFieldsMap));
            }
        }

        keyFieldsMap.put("detail","发送模板总数为["+parts.size()+"]，发送成功数为["+successNum+"]，发送失败数为["+errorNum+"]");
        log.info(logService.formatMap("已发送完成套料图工件模板", station3.getStationNoL1(), null, keyFieldsMap));
    }
}
