package com.tjpd.sortingMatching.vision.codingContent;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnCodingContentVisionSenderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class CodingContentService {
    private final static Logger log = LoggerFactory.getLogger(CodingContentService.class);

    private LogService logService = new LogService();
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;

    //发送工件打码内容
    public boolean sendPartCodingContentInfo(String station_no, String task_no, String part_model, String sort_number) {
        String visionInterfaceType = receiveTaskPartsService.getParam("vision_interface_type");
        /**
         * 20240830 新增列表存储共享根目录
         */
        ArrayList<String> rootList = new ArrayList<>();
        //监控中心日志----start
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("MODULE", "打码");
        keyFieldsMap.put("PART_MODEL", part_model);
        keyFieldsMap.put("station_no3", station_no);
        keyFieldsMap.put("task_no", task_no);
        keyFieldsMap.put("sort_number", sort_number);

        long startTime = new Date().getTime();


        boolean returnValue = true;
        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String msg = "";

        if (StringUtils.isEmpty(station_no)) {
            msg = "station_no为空";
            return false;
        }
        if (StringUtils.isEmpty(task_no)) {
            msg = "task_no为空";
            return false;
        }
        if (StringUtils.isEmpty(part_model)) {
            msg = "part_model为空";
            return false;
        }
        if (StringUtils.isEmpty(sort_number)) {
            msg = "sort_number为空";
            return false;
        }
        Station station = receiveTaskPartsService.getStationByNo(station_no);
        logStationNo = station.getStationNoL1();
        if (station == null) {
            msg = "获取station失败";
            return false;
        }
        String codeContentShareFolderStr = station.getCodeContentShareFolder();
        if (StringUtils.isEmpty(codeContentShareFolderStr)) {
            msg = "打码共享文件夹根目录为空,直接返回";
            return false;
        }

        List<Map<String, Object>> taskParts = receiveTaskPartsService.getByTaskNoAndPartModelAndSortNum(task_no,
                part_model, sort_number);
        if (taskParts == null || taskParts.size() == 0) {
            msg = "获取打码内容失败";
            return false;
        }
        log.debug(logService.formatMap("向视觉子系统发送【发送工件打码内容】开始处理", logStationNo, null,keyFieldsMap));

        String taskPartId = StringUtils.getStringValue(taskParts.get(0).get("id"));
        String sortNumber = StringUtils.getStringValue(taskParts.get(0).get("sort_number"));
        String plainCodeContent = StringUtils.getStringValue(taskParts.get(0).get("plain_code_content"));
        String graphCodeContent = StringUtils.getStringValue(taskParts.get(0).get("graph_code_content"));

        //更多打码显示方式觉得发送那种打码内容
        // String codeForm = palletPreAllocatePartRealtimesService.getParam("coding_form");
        // String codeContent = "";
        // if ("2".equals(codeForm)) {
        //     codeContent = plainCodeContent;
        //     keyFieldsMap.put("PLAIN_CODE_CONTENT", plainCodeContent);
        // } else {
        //     codeContent = graphCodeContent;
        //     keyFieldsMap.put("GRAPH_CODE_CONTENT", graphCodeContent);
        // }
        //确定文件名组织报文
        String fileName = "code_" + sdfsss.format(new Date()) + "_" + part_model + ".json";
        JSONObject codeFileJsonObject = new JSONObject();
        codeFileJsonObject.put("part_model", part_model);
        codeFileJsonObject.put("qr_code", graphCodeContent);
        codeFileJsonObject.put("plain_code_content", plainCodeContent);

        keyFieldsMap.put("graph_code_content",graphCodeContent);
        keyFieldsMap.put("plain_code_content",plainCodeContent);


        keyFieldsMap.put("FILE", fileName);

        String[] codeContentShareFolders = codeContentShareFolderStr.split(",");
        for(String codeContentShareFolder:codeContentShareFolders){
            if(!codeContentShareFolder.endsWith(File.separator)){
                codeContentShareFolder = codeContentShareFolder + File.separator;
                //发送打码内容文件
//                File jsonFile = new File(codeContentShareFolder + fileName);
                String writeStr = JSON.toJSONString(codeFileJsonObject, SerializerFeature.WriteMapNullValue,
                        SerializerFeature.QuoteFieldNames);

                try {
//                    FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                    DefaultVisionSenderService.OperationResult operationResult = DefaultVisionSenderService.getSender(station.getReturnCodingContentBeanName(), ReturnCodingContentVisionSenderService.class)
                            .send(station,codeContentShareFolder,fileName,codeFileJsonObject,task_no,keyFieldsMap);
                    rootList.add(codeContentShareFolder);
                    long endTime = new Date().getTime();
                    keyFieldsMap.put("SPENT", endTime - startTime);
                    returnValue = operationResult.getCode()==0;
                } catch (Exception e) {
                    returnValue = false;
                    keyFieldsMap.put("ERROR", e.getMessage());
                }

                if (returnValue) {//发送成功更新“生产任务子表”中“是否已下发打码内容”为是（1）
                    TaskParts taskPart = receiveTaskPartsService.findByID(taskPartId);
                    taskPart.setSent_content(1);
                    receiveTaskPartsService.save(taskPart);
//                    log.info(logService.formatMap("向视觉子系统发送【发送工件打码内容】成功发送", logStationNo, writeStr, keyFieldsMap));
//                    log.info(logService.formatMap("向视觉子系统发送【发送工件打码内容】成功发送", SysConfig.getString("production_line")+"52000", writeStr, keyFieldsMap));
                }

//                else {//发送失败将数据插入到“发送失败报文记录表”
//                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
//                    sendFailureMessages.setSend_to_system(21);
//                    sendFailureMessages.setInterface_id("2105");
//                    sendFailureMessages.setBusiness_key(taskPartId);
//                    sendFailureMessages.setPending_content(writeStr);
//                    sendFailureMessages.setPending_url(codeContentShareFolder + fileName);
//                    sendFailureMessages.setNeed_send(1);
//                    sendFailureMessages.setLast_sent_time(new Date());
//                    sendFailureMessages.setStation_no1(logStationNo);
//                    keyFieldsMap.remove("ERROR");
//                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
//                    sendFailureMessagesService.save(sendFailureMessages);
//                    log.error(logService.formatMap("向视觉子系统发送【发送工件打码内容】超时未发送成功，需检查网络情况", logStationNo, writeStr, keyFieldsMap));
//                }
            }
        }

        //更新“托盘预分配工件实时表”表的“图形码内容”和“明码内容”字段
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes =
                palletPreAllocatePartRealtimesService.findByParams(task_no, sortNumber, part_model);
        if (palletPreAllocatePartRealtimes == null) {
            msg = "更新“托盘预分配工件实时表”失败";
            log.debug(logService.formatMap("向视觉子系统发送【发送工件打码内容】完成处理", logStationNo, null,keyFieldsMap));
            return false;
        }
        palletPreAllocatePartRealtimes.setGraph_code_content(graphCodeContent);
        palletPreAllocatePartRealtimes.setPlain_code_content(plainCodeContent);
        palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
        log.debug(logService.formatMap("向视觉子系统发送【发送工件打码内容】完成处理", logStationNo, null,keyFieldsMap));

        if (!"1".equals(visionInterfaceType)){
            for (String filePath : rootList) {
                String[] rootSplit = filePath.split("\\\\");
                String rootPath =rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";
                DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
            }
        }
        return returnValue;
    }
}
