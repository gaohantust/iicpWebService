package com.tjpd.pulish.PartPolishTemplate.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.MapUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.pulish.polisher.domain.Polisher;
import com.tjpd.pulish.polisher.service.PolisherService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sorting.stationPartTemplateRealtimes.damain.StationPartTemplateRealtimes;
import com.tjpd.sorting.stationPartTemplateRealtimes.service.StationPartTemplateRealtimesService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.PolishVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnTemplateVisionSenderService;
import com.tjpd.sortingMatching.vision.SteelReadyVisionSenderService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

@Service
public class PartPolishTemplateService {
    protected final static org.slf4j.Logger logger = LoggerFactory.getLogger(PartPolishTemplateService.class);
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private StationPartTemplateRealtimesService stationPartTemplateRealtimesService;
    @Autowired
    private PolisherService polisherService;
    @Autowired
    private TemplateService templateService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private RedisService redisService;

    public Map<String, Object> startPolish(String stationNo1, String polisherNo,String polisherNo2, String visionDir, Double partThickness, Double polisherLength, Double polisherWidth) {
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        Map<String, Object> resultMap = new HashMap<String,Object>();
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        //1)获取工位信息。根据入参的“工位编号”，调用“BaseService”类的“getStationByNo”方法获取工位信息。
        Station stationByNo = stationService.getStationByNo(stationNo1);
        int stationType = stationByNo.getStationType();
        keyFieldsMap.put("station_type",stationType);
        //2)验证当前工位是否存在正在执行中的任务。
        // 根据入参的“工位编号”，从“生产任务表”中查询数据，如果数据存在，则返回错误信息“该工位有正在执行中的任务，不能再次下发”，显示在前端的“信息提示区”。退出处理。
        String hql = "select station_no from tasks";
        List<Map<String,Object>> taskList = receiveTaskService.findListBySql(hql, null);
        Map<Object, Object> taskMap = taskList.stream().collect(Collectors.toMap(s->s.get("station_no"), s -> s.get("station_no")));
        if(taskMap.get(stationNo1) != null){
            resultMap.put("code", 3);
            resultMap.put("message", "该工位有正在执行中的任务，不能再次下发");
            logger.error(logService.formatMap("【下发图纸任务】 该工位有正在执行中的任务，不能再次下发", stationNo1, "", keyFieldsMap));
            return resultMap;
        }
        //3)验证当前工位对应的互斥工位是否有正在执行中的任务。
        // 从上面的“工位信息”中获取“打磨互斥工位”，根据“,”拆分为“打磨互斥工位数组”，每个数组元素从“生产任务表”中查询数据是否存在，
        // 如果存在则返回错误信息“xxxx工位正在执行打磨任务，须等待该工位完成后才能启动当前工位的打磨任务”，显示在前端的“信息提示区”。退出处理。
        String polishExcludeStationsStr = stationByNo.getPolishExcludeStations();
        if(StringUtils.isNotEmpty(polishExcludeStationsStr)){
            String[] polishExcludeStations = polishExcludeStationsStr.split(",");
            for (String polishExcludeStation : polishExcludeStations) {
                if(taskMap.get(polishExcludeStation) != null){
                    resultMap.put("code", 3);
                    resultMap.put("message", polishExcludeStation+"工位正在执行打磨任务，须等待该工位完成后才能启动当前工位的打磨任务");
                    logger.error(logService.formatMap("【下发图纸任务】 工位正在执行打磨任务，须等待该工位完成后才能启动当前工位的打磨任务", stationNo1, "", keyFieldsMap));
                    return resultMap;
                }
            }
        }
        keyFieldsMap.put("polisher_no",polisherNo);
        String web_share_path = stationService.getParam("local_share_folder");
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String num = dateFormat.format(new Date());
        //将磨具编号存储到redis缓存中，key为“iicpWeb:polish:polisherNo:”+“当前工位”，值为磨具编号，缓存时间2小时。
        redisService.set(Global.redis_polishPolisherNo+stationNo1,polisherNo+","+polisherNo2,0);
        //8)生成任务编号。规则为：“DM_”+{yyyyMMddHHMMSS}
        String taskNo = "DM_"+num;
        //9)生成任务。给“生产任务表”插入数据，只插入三个字段，分别为：
        //“任务编号”。上边生成的任务编号。
        //“二级工位编号”：入参的工位编号
        //“状态”：1 执行中。
        Tasks task = new Tasks();
        task.setId(taskNo);
        //增加task.setCasing_model("")的原因为：生产任务管理页面查询sql中有casing_model !='DUMMY'条件，如果casing_model为null，查询不到数据
        task.setCasing_model("");
        task.setTask_no(taskNo);
        task.setStation_no(stationNo1);
        task.setTask_status(1);
        task.setTask_type(0);
        task.setStatus(2);
        receiveTaskService.save(task);
        LinkedHashMap<String, Object> content = new LinkedHashMap<>();
        JSONObject needJsonObject = new JSONObject(new LinkedHashMap<>());
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        content.put("status", 0);
        content.put("message", "ok");
        needJsonObject.put("status", 0);
        needJsonObject.put("message", "ok");
        data.put("task_no",taskNo);
        data.put("station_no",stationNo1);
        data.put("station_type",stationType);
        data.put("polisher_no",polisherNo+","+polisherNo2);
        if(Global.stationType_1902 == stationType){ //工件上表面打磨时以下三项为必须项
            data.put("part_thickness",partThickness);
            data.put("polisher_length",polisherLength);
            data.put("polisher_width",polisherWidth);
        }
        content.put("data", data);
        content.put("web_share_path", web_share_path);
        needJsonObject.put("data", data);
        needJsonObject.put("web_share_path", web_share_path);
        String fileName = num +"_polish.json";
        String path = visionDir + "\\" + fileName;
//        File jsonFile = new File(path);
        //11)验证当前工位对应的打磨等待工位是否有正在执行中的任务。
        // 从上面的“工位信息”中获取“打磨等待工位”，根据“,”拆分为“打磨等待工位数组”，每个数组元素从“生产任务表”中查询数据是否存在，
        // 如果存在则返回错误信息“xxxx工位正在执行打磨任务，已将当前打磨任务缓存到队列中，请耐心等待...”，显示在前端的“信息提示区”。
        // 并设置redis缓存中“iicpWeb:polishersStation1:notSendInfo:”+“工位编号”的值为Map（包含发送报文内容和路径），结束处理并返回。
        String polishWaitStationsStr = stationByNo.getPolishWaitStations();
        if(StringUtils.isNotEmpty(polishWaitStationsStr)){
            String[] polishWaitStations = polishWaitStationsStr.split(",");
            for (String polishWaitStation : polishWaitStations) {
                if(taskMap.get(polishWaitStation) != null){
                    Map<String, Object> map = new HashMap<String,Object>();
                    map.put("path",path);
                    map.put("content",content);
                    redisService.set(Global.redis_polishPolishMessage+polishWaitStation,map,86400);

                    resultMap.put("code", 1);
                    resultMap.put("message", polishWaitStation+"工位正在执行打磨任务，已将当前打磨任务缓存到队列中，请耐心等待...");
                    logger.error(logService.formatMap("【下发图纸任务】 工位正在执行打磨任务，已将当前打磨任务缓存到队列中，请耐心等待...", stationNo1, "", keyFieldsMap));
                    return resultMap;
                }
            }
        }

        // 12)根据报文内容和路径，给视觉发送文件，发送成功后，则返回信息“已通知视觉开始打磨”，显示在前端的“信息提示区”。
        keyFieldsMap.put("task_no",taskNo);
        keyFieldsMap.put("fileName",fileName);
        String writeStr = JSONObject.toJSONString(content, SerializerFeature.WriteMapNullValue);
        try {
            logger.debug(logService.formatMap("向视觉子系统发送【开始打磨工件】开始处理", stationNo1, null,keyFieldsMap));
            DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender("", PolishVisionSenderService.class)
                    .send(stationByNo,visionDir,fileName,needJsonObject,taskNo,keyFieldsMap);

          if (!"1".equals(visionInterfaceType)){
              String[] rootSplit = visionDir.split("\\\\");
              String rootPath = rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";
              DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
          }
//            FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
            if(isSend.getCode()==0){
                logger.info(logService.formatMap("向视觉子系统发送【开始打磨工件】发送成功", stationNo1, writeStr, keyFieldsMap));
                resultMap.put("code", 0);
                resultMap.put("message", "已通知视觉开始打磨");
            }else{
                resultMap.put("code", 99);
                resultMap.put("message", "通知视觉开始打磨失败，请检查视觉通讯");
            }
//            logger.debug(logService.formatMap("向视觉子系统发送【开始打磨工件】完成处理", stationNo1, null,keyFieldsMap));
        } catch (Exception e) {
            resultMap.put("code", 99);
            resultMap.put("message", "通知视觉开始打磨失败，请检查视觉通讯");
            keyFieldsMap.put("error", StringUtils.getExceptionInfo(e));
            logger.error(logService.formatMap("向视觉子系统发送【开始打磨工件】发送失败", stationNo1, "", keyFieldsMap));
        }
        logger.debug(logService.formatMap("向视觉子系统发送【开始打磨工件】完成处理", stationNo1, null,keyFieldsMap));
        return resultMap;
    }

    /**
     * 2.5.2.推送工件模板
     * @param flag 同步标志（0 自动，1 手动）
     * @param polisherNo 磨具编号
     * @param partModels 需推送的工件型号列表
     * @param stationNo1 一级工位编号
     * */
    public String pushPartTemplate(String flag,String polisherNo,String[] partModels,String stationNo1,String type){
        Map<String,String> flagMap = new HashMap<>();
        flagMap.put("0","自动");
        flagMap.put("1","手动");

        //1)创建写锁，获取写锁，用try...finally包裹所有业务代码。在finally中释放锁。
        ReentrantReadWriteLock reentrantReadWriteLock = new ReentrantReadWriteLock();
        ReentrantReadWriteLock.WriteLock writeLock = reentrantReadWriteLock.writeLock();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("flag", flagMap.get(flag));
        try {
            writeLock.lock();
            //2)在“图纸解析”工位，记录“开始推送工件模板”的日志，详情中记录逗号分隔的工件型号。
            String partModelDetail = "";
            if(partModels != null && partModels.length > 0){
                for(String s : partModels){
                    partModelDetail += s + ",";
                }
                if(partModelDetail.endsWith(",")){
                    partModelDetail = partModelDetail.substring(0,partModelDetail.length()-1);
                }
            }
            keyFieldsMap.put("DETAIL", partModelDetail);
            logger.info(logService.formatMap("开始推送工件模板", "TZJX", null, keyFieldsMap));
            //3)获取“已推送工件模板列表”。
            // 如果入参“同步标志”为“1 手动”，根据入参工位编号从“工位工件模板实时表”获取工件模板列表。否则从“工位工件模板实时表”获取工件模板列表。
            List<StationPartTemplateRealtimes> pushedStationPartTemplateRealtimesList = new ArrayList<>();
            if("1".equals(flag)){
                pushedStationPartTemplateRealtimesList = stationPartTemplateRealtimesService.findListByField("station_id",stationNo1);
            }else{
                pushedStationPartTemplateRealtimesList = stationPartTemplateRealtimesService.findAll();
            }
            //②　如果入参“同步标志”为“0 自动”，执行一下逻辑：
//            if("0".equals(flag)){
//                //获取“当前模具数据”。根据入参的“模具编号”从“磨具配置参数表”获取。
//                Polisher polisher = polisherService.findByField("polisher_no",polisherNo);
//                //如果“当前模具数据”的状态为“-1 已删除”或“0 已禁用”，则执行下面逻辑，否则不执行后面逻辑。
//                if(polisher.getStatus() == -1 || polisher.getStatus() == 0){
//                    //获取“当前磨具对应的视觉工控机报文目录列表”。根据“当前模具数据”中“视觉工控机报文目录”，按照“，”拆分，将拆分后的数组赋值到“当前磨具对应的视觉工控机报文目录列表”。
//                    List<String> dirList = new ArrayList<>();
//                    String visionDirs = polisher.getVision_dirs();
//                    if(StringUtils.isNotEmpty(visionDirs)){
//                        String[] dirArray = visionDirs.split(",");
//                        dirList = Arrays.asList(dirArray);
//                    }
//
//                    //遍历“已推送工件模板列表”，执行以下逻辑：
//                    //如果当前工件模板的“发送URL”在“当前磨具对应的视觉工控机报文目录列表”中，则首先需要根据路径删除对应的工件模板文件和图片，其次从“已推送工件模板列表”中移除当前记录。
//                    Iterator<StationPartTemplateRealtimes> iterator = pushedStationPartTemplateRealtimesList.iterator();
//                    while (iterator.hasNext()){
//                        StationPartTemplateRealtimes sptr = iterator.next();
//                        String sendUrl = sptr.getSend_url();
//                        String part_model = sptr.getPart_model();
//                        String id = sptr.getId();
//                        if(dirList.contains(sendUrl)){
//                            File file = new File(sendUrl);
//                            if (file != null && file.exists()) {
//                                File[] partModelFiles = file.listFiles();
//                                for(File f : partModelFiles){
//                                    String partModelFileName = f.getName();
//                                    if(partModelFileName.startsWith(part_model)){
//                                        f.delete();
//                                    }
//                                }
//                                iterator.remove();
//                            }
//                        }
//                    }
//                }
//            }
            //4)获取“需推送的工件列表”。List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>()。
            List<Map<String,Object>> parts = new ArrayList<>();
            if("0".equals(flag)){
                //①　如果入参的“同步标志”为“0 自动”，表示自动推送，则执行以下逻辑:
                //A.获取“当前磨具对应的视觉工控机报文目录列表”。List<String> dir = new ArrayList<String>()。
                List<String> dir = new ArrayList<String>();
                //a.获取磨具信息。根据入参的“磨具编号”，从“磨具配置参数表”中获取磨具信息。
                Polisher polisher = polisherService.findByField("polisher_no",polisherNo);
                //b.获取视觉工控机报文目录。根据上面磨具信息中的“视觉工控机报文目录”，根据“，”拆分，将拆分后的数组赋值到“当前磨具对应的视觉工控机报文目录列表”。
                String visionDirs = polisher.getVision_dirs();
                String[] visionDirArray = visionDirs.split(",");
                dir = Arrays.asList(visionDirArray);
                //B.外层遍历“已推送工件模板列表”，内层遍历“当前磨具对应的视觉工控机报文目录列表”。
                for(StationPartTemplateRealtimes sptr : pushedStationPartTemplateRealtimesList){
                    String sptrSendUrl = sptr.getSend_url();
                    for(String s : dir){
                        //	如果内层的当前的视觉工控机报文目录与外层的“发送URL”相同，则将外层的当前工件模板对应数据添加到“需推送的工件列表”。
                        if(sptrSendUrl.equals(s)){
                            Map<String,Object> partMap = MapUtils.objectToMap(sptr);
                            parts.add(partMap);
                            break;
                        }
                    }
                }
            }else if("1".equals(flag)){
                //②　如果入参的“同步标志”为“1”，表示手动推送，遍历入参“需推送的工件型号列表”，执行以下逻辑：
                sptrloop:
                for(String partModel : partModels){
                    //A.获取“视觉工控机报文目录”。
                    String dir = null;
                    //a.获取“磨具信息列表”。从“磨具配置参数表”中获取。查询条件：“磨具类型”为“1 锥形”，“状态”为“1 已启用”。
                    List<Polisher> polisherList = polisherService.getByTypeAndStatus(1,1);
                    //b.遍历“磨具信息列表”，执行以下逻辑：
                    ploop:
                    for(Polisher p : polisherList){
                        //	将当前磨具信息中的“视觉工控机报文目录”根据“，”拆分为“临时视觉工控机报文目录列表”。
                        String visionDirs = p.getVision_dirs();
                        String[] visionDirArray = visionDirs.split(",");
                        //	遍历“临时视觉工控机报文目录列表”，如果当前临时目录中包含入参工位编号，则赋值给“视觉工控机报文目录”，退出外层“磨具信息列表”循环。
                        sloop:
                        for(String s : visionDirArray){
                            if(s.contains(stationNo1)){
                                dir = s;
                                break  ploop;
                            }
                        }
                    }

                    //B.如果上面获取的“视觉工控机报文目录”为空，则记录错误日志并返回错误信息“未配置当前工位的视觉工控机报文目录，无法推送工件模板”，结束处理。
                    if(StringUtils.isEmpty(dir)){
                        logger.error(logService.formatMap("未配置当前工位的视觉工控机报文目录，无法推送工件模板", "TZJX", null, keyFieldsMap));
                        return "未配置当前工位的视觉工控机报文目录，无法推送工件模板";
                    }
                    //C.组装“需推送的工件列表”。遍历入参的“工件型号列表”：
                   // for(String s : partModels){
                        //声明“工件信息”变量。Map<String,Object>  partMap = new LinkedHashMap<String,Object>()。
                        Map<String,Object>  partMap = new LinkedHashMap<>();
                        //给“工件信息”添加“key”为“station_id”，值为当前入参工位编号。
                        partMap.put("station_id",stationNo1);
                        //给“工件信息”添加“key”为“part_model”，值为“工件型号列表”中的工件型号。
                        partMap.put("part_model",partModel);
                        //给“工件信息”添加“key”为“send_url”，值为“视觉工控机报文目录”。
                        partMap.put("send_url",dir);
                        //组装完成将“工件信息”添加到“需推送的工件列表”中。parts.add(partMap)。
                        parts.add(partMap);
                   // }
                }
            }

            //日志中的关键字，与逻辑无关----start
            String dbPartModelDetail = "";
            if(parts != null && parts.size() > 0){
                for(Map<String,Object> map : parts){
                    String partModel = StringUtils.getStringValue(map.get("part_model"));
                    dbPartModelDetail += partModel + ",";
                }
                if(partModelDetail.endsWith(",")){
                    dbPartModelDetail = dbPartModelDetail.substring(0,dbPartModelDetail.length()-1);
                }
            }
            keyFieldsMap.put("DETAIL", dbPartModelDetail);
            //日志中的关键字，与逻辑无关----end

            //5)如果入参的“同步标志”为“1 手动”时，需要校验模板工件中是否存在相似工件。
            if("1".equals(flag)){
                //①　声明“工件型号列表”变量。List<String> partModelList = new ArrayList<String>().
                List<String> partModelList = new ArrayList<String>();
                //将“需推送的工件型号列表”批量添加到“工件型号列表”。
                //遍历“已推送工件模板列表”，如果当前记录的工件型号不在“需推送的工件型号列表”中，则添加到“工件型号列表”。
                maploop:
                for(Map<String,Object> map : parts){
                    String partModel = StringUtils.getStringValue(map.get("part_model"));
                    sptrloop:
                    for(StationPartTemplateRealtimes sptr : pushedStationPartTemplateRealtimesList){
                        String pushedPartModel = sptr.getPart_model();
                        if(partModel.equals(pushedPartModel)){
                            continue maploop;
                        }
                    }
                    partModelList.add(partModel);
                }
                //②　根据“工件型号列表”组装报文，调用“设备面板模块内部开发参考手册”中“检查工件型号中的所有相似工件”方法。
                String[] partModelArray = partModelList.toArray(new String[partModelList.size()]);
                Map<String,Object> param = new HashMap<>();
                param.put("partModels",partModelArray);
                JSONObject respnseObject = stationPartTemplateRealtimesService.checkSimilarParts(param);
                logger.debug(logService.formatMap("调用【检查工件型号中的所有相似工件】方法", "TZJX",
                        JSON.toJSONString(param,SerializerFeature.WriteMapNullValue)+JSON.toJSONString(respnseObject,SerializerFeature.WriteMapNullValue), keyFieldsMap));
                int code = respnseObject.getIntValue("code");
                //如果返回值中的“code”为“0”，则表示验证成功。
                //如果返回值中的“code”不为“0”，记录错误日志为返回值中的错误信息，返回错误信息，结束处理。
                if(0 != code){
                    String msg = respnseObject.getString("message");
//                    keyFieldsMap.put("ERROR",msg);
                    logger.debug(logService.formatMap("检查工件型号中的所有相似工件验证未通过", "TZJX", null, keyFieldsMap));
                    logger.error(logService.formatMap(msg, "TZJX", null, keyFieldsMap));
                    return msg;
                }
            }

            //6)异步推送工件模板。
            new Thread(new Runnable() {
                @Override
                public void run() {
                    //①　遍历“需推送的工件型号列表”：
                    int successCount = 0;
                    List<String> successSendPartModelList = new ArrayList<>();
                    List<String> failedSendPartModelList = new ArrayList<>();
                    //如果是http形式删除原有工件模板
                    String visionInterfaceType = stationService.getParam("vision_interface_type");
                    if("1".equals(visionInterfaceType)){

                        LinkedHashMap<String, List<Map<String, Object>>> hashMap = new LinkedHashMap<>();
                        for (Map<String, Object> part : parts) {
                            String part_model = StringUtils.getStringValue(part.get("part_model"));
                            String vision_templates_share_folders = StringUtils.getStringValue(part.get("send_url"));
                            if(hashMap.containsKey(vision_templates_share_folders)){
                                hashMap.get(vision_templates_share_folders).add(part);
                            }else{
                                hashMap.put(vision_templates_share_folders, new ArrayList<Map<String, Object>>());
                                hashMap.get(vision_templates_share_folders).add(part);
                            }
                        }

                        for (Map.Entry<String, List<Map<String, Object>>> entry : hashMap.entrySet()) {
                            String vision_templates_share_folders = entry.getKey();
                            List<Map<String, Object>> partList = entry.getValue();


                            JSONObject deleteTemplateJson = new JSONObject();
                            JSONArray deleteParts = new JSONArray();
                            for (int i = 0; i < partList.size(); i++) {
                                String part_model = StringUtils.getStringValue(parts.get(i).get("part_model"));
                                deleteParts.add(part_model);
                            }
                            deleteTemplateJson.put("part_models", deleteParts);
                            if(!deleteParts.isEmpty()){
                                String visionTargetUrl = vision_templates_share_folders.split("=")[1];
                                DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender("", ReturnTemplateVisionSenderService.class)
                                        .sendVisionReportPost("2113",visionTargetUrl,deleteTemplateJson,stationService.getStationByNo(stationNo1),"",keyFieldsMap);
                            }

                        }

                    }


                    for(Map<String,Object> map : parts){
                        //a.调用“TemplateService”类的“returnPartTemplate”方法组织报文发送模板。入参为：
                        //task_no：为空。
                        //station_no：入参工位编号。
                        //part_model：当前工件型号。
                        //vision_templates_share_folders：视觉工控机报文目录。
                        //is_coerce_synchronization：false。
                        String paramStationNo1 = stationNo1;
                        if(StringUtils.isEmpty(paramStationNo1)){
                            paramStationNo1 = StringUtils.getStringValue(map.get("station_id"));
                        }
                        String partModel = StringUtils.getStringValue(map.get("part_model"));
                        String vision_templates_share_folders = StringUtils.getStringValue(map.get("send_url"));
                        int result = templateService.returnPartTemplate(null,paramStationNo1,partModel,null,vision_templates_share_folders,false);
                        int sendStatus = 0;
                        if(1 == result){
                            successSendPartModelList.add(partModel);
                            sendStatus = 1;
                        }else {
                            failedSendPartModelList.add(partModel);
                        }
                        if(result != 3){
                            //b.删除“工位工件模板实时表”。根据工位编号和工件型号从“工位工件模板实时表”中删除。
                            stationPartTemplateRealtimesService.deleteByStationIdAndPartModel(paramStationNo1,partModel);
                            //c.插入“工位工件模板实时表”。
                            //Id：UUID。
                            //工位编号：入参的工位编号。
                            //工件型号：当前工件型号。
                            //发送URL:视觉工控机报文目录。
                            //发送状态：如果a步返回值为“true”，则值为1，如果a步返回值为“false”，则值为0。
                            //实体创建时间：为当前系统时间。
                            //实体修改时间：为当前系统时间。
                            StationPartTemplateRealtimes stationPartTemplateRealtimes = new StationPartTemplateRealtimes();
                            stationPartTemplateRealtimes.setStation_id(paramStationNo1);
                            stationPartTemplateRealtimes.setPart_model(partModel);
                            stationPartTemplateRealtimes.setSend_url(vision_templates_share_folders);
                            stationPartTemplateRealtimes.setSend_status(sendStatus);
                            stationPartTemplateRealtimesService.save(stationPartTemplateRealtimes);
                            successCount++;
                        }
                    }
                    keyFieldsMap.put("send_successed",successSendPartModelList.toArray(new String[successSendPartModelList.size()]));
                    keyFieldsMap.put("send_failed",failedSendPartModelList.toArray(new String[failedSendPartModelList.size()]));
                    logger.info(logService.formatMap("向视觉子系统推送工件模板", "TZJX", null, keyFieldsMap));
                    //②　如果入参“同步标志”的值为“0 自动”并且所有模板工件数据已更新，则根据“磨具编号”，更新“磨具配置参数表”中的“最后更新时间”为当前系统时间。
                    if("0".equals(flag) && successCount == parts.size()){
                        Polisher polisher = polisherService.findByField("polisher_no",polisherNo);
                        polisher.setLast_update_time(new Date());
                        polisherService.save(polisher);
                    }
                    if("1".equals(flag)){
                        keyFieldsMap.put("part_model",partModels);
                        keyFieldsMap.put("polisher_no",polisherNo);
                        if("single".equals(type)){
                            if(successCount>0){
                                logger.info(logService.formatMap("人工点击【生成模板】按钮，向视觉子系统发送模板文件发送成功", stationNo1, null, keyFieldsMap));
                            }else{
                                logger.error(logService.formatMap("人工点击【生成模板】按钮，向视觉子系统发送模板文件发送失败", stationNo1, null, keyFieldsMap));
                            }
                        }else{
                            if(successCount == parts.size()){
                                logger.info(logService.formatMap("人工点击【批量生成模板】按钮，向视觉子系统发送模板文件发送成功", stationNo1, null, keyFieldsMap));
                            }else{
                                logger.error(logService.formatMap("人工点击【批量生成模板】按钮，向视觉子系统发送模板文件发送失败", stationNo1, null, keyFieldsMap));
                            }
                        }
                    }
                }
            }).start();

            //7)在“图纸解析”工位，记录“结束推送工件模板”的日志，详情中记录逗号分隔的工件型号。
            logger.info(logService.formatMap("结束推送工件模板", "TZJX", null, keyFieldsMap));
        }catch (Exception e){
            keyFieldsMap.put("error",StringUtils.getExceptionInfo(e));
            logger.error(logService.formatMap("生成模板方法异常", "TZJX", null, keyFieldsMap));
        }finally {
            writeLock.unlock();
            return null;
        }
    }

    //删除工件模板
    public String deletePartTemplate(String partModels,String stationNo1,String polisherNo,String type) {
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        String sql = "select id,send_url,part_model from station_part_template_realtimes pt   where pt.station_id =:station_id   ";
        Map<String, Object> queryMap = new HashMap<String,Object>();
        queryMap.put("station_id",stationNo1);
        sql += " and pt.part_model in ("+StringUtils.parseToSqlUse(partModels)+")  ";
        List<Map<String, Object>> pushedPartTemplates = stationPartTemplateRealtimesService.findListBySql(sql, queryMap);

        //如果是http形式删除原有工件模板
        if("1".equals(visionInterfaceType)){
            LinkedHashMap<String, List<Map<String, Object>>> hashMap = new LinkedHashMap<>();
            for (Map<String, Object> pushedPartTemplate : pushedPartTemplates) {
                String sendUrl = StringUtils.getStringValue(pushedPartTemplate.get("send_url"));
                if(hashMap.containsKey(sendUrl)){
                    hashMap.get(sendUrl).add(pushedPartTemplate);
                }else {
                    hashMap.put(sendUrl,new ArrayList<Map<String, Object>>());
                    hashMap.get(sendUrl).add(pushedPartTemplate);
                }
            }

            for (Map.Entry<String, List<Map<String, Object>>> entry : hashMap.entrySet()) {
                String sendUrl = entry.getKey();
                List<Map<String, Object>> partTemplates = entry.getValue();
                JSONObject deleteTemplateJson = new JSONObject();
                JSONArray deleteParts = new JSONArray();
                for (int i = 0; i < partTemplates.size(); i++) {
                    String part_model = StringUtils.getStringValue(pushedPartTemplates.get(i).get("part_model"));
                    deleteParts.add(part_model);
                }
                deleteTemplateJson.put("part_models", deleteParts);
                if(!deleteParts.isEmpty()){
                    String visionTargetUrl = sendUrl.split("=")[1];
                    DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender("", ReturnTemplateVisionSenderService.class)
                            .sendVisionReportPost("2113",visionTargetUrl,deleteTemplateJson,stationService.getStationByNo(stationNo1),"",keyFieldsMap);
                }

            }

        }

        for(Map<String,Object> pushedPartTemplate:pushedPartTemplates){
            String id = StringUtils.getStringValue(pushedPartTemplate.get("id"));
            String sendUrl = StringUtils.getStringValue(pushedPartTemplate.get("send_url"));
            String part_model = StringUtils.getStringValue(pushedPartTemplate.get("part_model"));
            if (StringUtils.isNotEmpty(sendUrl) && sendUrl.contains("=")){
                sendUrl = sendUrl.substring(sendUrl.indexOf("=")+1);
            }
            keyFieldsMap.put("send_url",sendUrl);
            keyFieldsMap.put("part_model",part_model);
            keyFieldsMap.put("polisher_no",polisherNo);
            try {
                //如果视觉使用HTTP访问，不做文件处理
                if(!"1".equals(visionInterfaceType)){
                    File jsonFile = new File(sendUrl + "//" + part_model + ".json");
                    if (jsonFile.exists()){
                        FileUtil.fileDelete(jsonFile);
                    }else{
                        logger.error(logService.formatMap("人工点击【"+("batch".equals(type)?"批量":"")+"删除模板】按钮，json文件不存在", stationNo1, "", keyFieldsMap));
                    }
                    File bmpFile = new File(sendUrl + "//" + part_model + ".bmp");
                    if(bmpFile.exists()){
                        FileUtil.fileDelete(bmpFile);
                    }else{
                        File pngFile = new File(sendUrl + "//" + part_model + ".png");
                        if(pngFile.exists()){
                            FileUtil.fileDelete(pngFile);
                        }else{
                            logger.error(logService.formatMap("人工点击【"+("batch".equals(type)?"批量":"")+"删除模板】按钮，图片文件不存在", stationNo1, "", keyFieldsMap));
                        }
                    }
                }
                stationPartTemplateRealtimesService.delete(id);
                logger.info(logService.formatMap("人工点击【"+("batch".equals(type)?"批量":"")+"删除模板】按钮，删除模板文件成功", stationNo1, "", keyFieldsMap));
            } catch (IOException e) {
                keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
                logger.error(logService.formatMap("人工点击【"+("batch".equals(type)?"批量":"")+"删除模板】按钮，删除模板文件失败", stationNo1, "", keyFieldsMap));
            }
        }
        return "";
    }
}
