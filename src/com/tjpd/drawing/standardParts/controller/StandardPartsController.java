package com.tjpd.drawing.standardParts.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.standardpart.SynchronizeStandardPartService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.json.JSONUtil;

import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.standardpartattributes.domain.StandardPartAttributes;
import com.tjpd.sortingMatching.standardpartattributes.service.StandardPartAttributesService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/standardParts")
public class StandardPartsController extends BaseController<StandardParts> {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(StandardPartsController.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private SynchronizeStandardPartService synchronizeStandardPartService;
    @Autowired
    private StandardPartAttributesService standardPartAttributesService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    @Override
    public BaseService<StandardParts> getService() {
        return standardPartsService;
    }

    @RequestMapping(value = "/batchDelete.do")
    @ResponseBody
    public String batchDelete(@RequestBody List<String> partModelList) {
        partModelList = partModelList.stream().distinct().collect(Collectors.toList());
        Map<String, Object> returnMap = new HashMap<>();
        Map<String, Object> requestMap;
        //监控中心网址前缀  例如：http://192.168.1.2:9999
        String monitor_center_url = standardPartsService.getParam("monitor_center_url");
        int code;
        String message = "";
        String messageTemp = "";
        String resp = "";
        JSONObject jsonObject;
        int deleteFailedNum = 0;
        try {
            List<StandardParts> list = new ArrayList<>();
            for (String partModel : partModelList) {
                //1.查询标准工件实体
                StandardParts standardPart = standardPartsService.findByID(partModel);
                requestMap = new HashMap<>();
                requestMap.put("partModel", partModel);
                returnMap = PostUtil.sendPost("",monitor_center_url + "/iicp/drawing/deleteStandardPart", JSON.toJSONString(requestMap));
                //响应数据
                resp = StringUtils.getStringValue(returnMap.get("response"));
                jsonObject = JSON.parseObject(resp);
                code = jsonObject.getInteger("code");
                messageTemp = jsonObject.getString("message");
                if (code != 0) {
                    deleteFailedNum++;
                    message += "工件型号为：" + partModel + "的标准工件删除失败, " + messageTemp + "</br>";
                }else{
                    list.add(standardPart);
                }
            }
            if (list.size()>0){
                synchronizeStandardPartService.synchronizeStandardPart(list,3);
            }
        } catch (Exception e) {
            e.printStackTrace();
            returnMap.put("code", "1");
            returnMap.put("message", e.getMessage());
        }
        Map<String, Object> responseMap = new HashMap<>();
        if (deleteFailedNum == 0) {
            responseMap.put("code", 0);
        } else if (deleteFailedNum >= 0 && deleteFailedNum < partModelList.size()) {
            responseMap.put("code", 1);
            responseMap.put("message", message);
        } else {
            responseMap.put("code", 2);
        }
        return JSONUtil.getJson(responseMap);
    }

    @RequestMapping(value = "/getStandardPartsInfo.do")
    @ResponseBody
    public String getStandardPartsInfo(@RequestBody String standardPartId) {
        return JSONUtil.getJson(standardPartsService.getStandardPartsInfo(standardPartId));
    }

    @RequestMapping(value = "/updateStandardPartsInfo.do")
    @ResponseBody
    public String updateStandardPartsInfo(@RequestBody Map<String ,Object> standardPart) {
        return JSONUtil.getJson(standardPartsService.updateStandardPartsInfo(standardPart));
    }

    @RequestMapping(value = "/getStandardParts.do")
    @ResponseBody
    public String getStandardParts(@RequestBody String partModel) {
        return JSONUtil.getJson(standardPartsService.findByField("part_model",partModel));
    }

    @RequestMapping(value = "/findStandardParts.do")
    @ResponseBody
    public String findStandardParts(@RequestBody String partModel) {
        return JSONUtil.getJson(standardPartsService.findByPartModel(partModel));
    }

    @RequestMapping("/importTuzhi.do")
    @ResponseBody
    public String importTuzhi(@RequestBody Map<String ,Object> data)throws Exception {
        return standardPartsService.importTuzhi(data);
    }
    @RequestMapping("/noSortPart.do")
    @ResponseBody
    public void noSortPart(@RequestBody String id){
        LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
        hashMap.put("part_model",id);
        log.info(logService.formatMap("手动点击【无需自动分拣】菜单按钮，将该工件型号设置为无需自动分拣的工件", "TZJX","",hashMap));

        //a.处理“标准工件属性表”数据。
        // 首先根据当前工件型号从“标准工件属性表”查询数据，
        // 如果数据不存在，则将“工件型号”和“设置为无需自动分拣”为“1 是”插入到“标准工件属性表”中，
        StandardPartAttributes standardPartAttributes = standardPartAttributesService.findByID(id);
        if(standardPartAttributes == null){
            standardPartAttributes = new StandardPartAttributes();
            standardPartAttributes.setId(id);
        }
        // 如果数据存在，则将“标准工件属性表”中的“无需自动分拣”设置为“1 是”。
        standardPartAttributes.setNoneed_sorting(1);
        standardPartAttributesService.save(standardPartAttributes);
        //b.更新“更新套料图工件表”。通过当前工件型号，修改“套料图工件表”中的“是否自动分拣工件”为“0”。
        List<CasingPart> casingPartList = casingPartService.findListByField("external_part_model", id);
        for (CasingPart casingPart : casingPartList) {
            casingPart.setAuto_sorting(0);
            casingPartService.save(casingPart);
        }
        //c.更新“生产任务子表”。通过当前工件型号，修改“生产任务子表”中的“是否自动分拣工件”为“0”。
        List<TaskParts> taskPartsList = receiveTaskPartsService.findListByField("ccs_part_model", id);
        for (TaskParts taskParts : taskPartsList) {
            taskParts.setAuto_sorting(0);
            receiveTaskPartsService.save(taskParts);
        }

    }

    @RequestMapping("/sortPart.do")
    @ResponseBody
    public void sortPart(@RequestBody String id){
        LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
        hashMap.put("part_model",id);
        log.info(logService.formatMap("手动点击【需自动分拣】菜单按钮，将该工件型号设置为需自动分拣的工件,并且重新解析该标准工件", "TZJX","",hashMap));
        StandardPartAttributes standardPartAttributes = standardPartAttributesService.findByID(id);
        if(standardPartAttributes == null){
            standardPartAttributes = new StandardPartAttributes();
            standardPartAttributes.setId(id);
        }
        // 如果数据存在，则将“标准工件属性表”中的“无需自动分拣”设置为“0 是”。
        standardPartAttributes.setNoneed_sorting(0);
        standardPartAttributesService.save(standardPartAttributes);
        //重新解析在前端调用了
        //a.更新“更新套料图工件表”。通过当前工件型号，修改“套料图工件表”中的“是否自动分拣工件”为“1”。
        List<CasingPart> casingPartList = casingPartService.findListByField("external_part_model", id);
        for (CasingPart casingPart : casingPartList) {
            casingPart.setAuto_sorting(1);
            casingPartService.save(casingPart);
        }
        //b.更新“生产任务子表”。通过当前工件型号，修改“生产任务子表”中的“是否自动分拣工件”为“1”。
        List<TaskParts> taskPartsList = receiveTaskPartsService.findListByField("ccs_part_model", id);
        for (TaskParts taskParts : taskPartsList) {
            taskParts.setAuto_sorting(1);
            receiveTaskPartsService.save(taskParts);
        }

    }
}
