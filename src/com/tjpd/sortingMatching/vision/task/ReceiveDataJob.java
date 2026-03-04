package com.tjpd.sortingMatching.vision.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.parser.Feature;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.tjpd.iicp.log.LogService;
import com.tjpd.iicp.log.LogUtil;
import com.tjpd.matching.vision.abnormal.ReceiveAbnormalService;
import com.tjpd.matching.vision.pallet.IdentifyPalletService;
import com.tjpd.matching.vision.pallet.MatchingResultService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.*;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.vision.codeResult.CodeResultService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import com.tjpd.sortingMatching.vision.deviceSecurity.DeviceSecurityService;
import com.tjpd.sortingMatching.vision.malfunction.MalfunctionService;
import com.tjpd.sortingMatching.vision.returnPallet.ReturnPalletService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.sortingMatching.vision.stackTransfer.StackTransferService;
import com.tjpd.sortingMatching.vision.visionReceiveService.VisionReceiveService;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang.StringUtils;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class ReceiveDataJob extends WebApplicationObjectSupport implements Job {
    private static boolean isRunning = false;
    private static ThreadFactory nameFactory = new ThreadFactoryBuilder().setNameFormat("demo-pool-%d").build();
    private static ExecutorService pool = new ThreadPoolExecutor(24, 24, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<Runnable>(1024), nameFactory, new ThreadPoolExecutor.AbortPolicy());
    private static Map<String,ExecutorService> threadPoolMap = new HashMap<>();
    private static int isBakShareFiles = SysConfig.getInt("isBakShareFiles"); //是否备份视觉发来的文件。 0不备份，1备份

    public static boolean isIsRunning() {
        return isRunning;
    }

    public static synchronized void setIsRunning(boolean isRunning) {
        ReceiveDataJob.isRunning = isRunning;
    }

    public static FileFilter fileFilter = new FileFilter() {
        public boolean accept(File pathname) {
            return System.currentTimeMillis()-pathname.lastModified()>100;
        }
    };

    private static SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveDataJob.class);
    private final LogService logService = new LogService();

    @Scheduled(initialDelay = 1000, fixedDelay = 100)
    public void scheduled() {
        try {
            this.execute(null);
        } catch (JobExecutionException e) {
            logger.error("", e);
        }
    }

    @Override
    public void execute(JobExecutionContext arg0) throws JobExecutionException {
//        DetectionResultService detectionResultService = BeanUtil.getBean(DetectionResultService.class);
//        RedisService redisService = BeanUtil.getBean(RedisService.class);
//        ReturnPartService returnPartService = BeanUtil.getBean(ReturnPartService.class);
//        CodeResultService codeResultService = BeanUtil.getBean(CodeResultService.class);
//        ReturnPalletService returnPalletService = BeanUtil.getBean(ReturnPalletService.class);
//        DeviceSecurityService deviceSecurityService = BeanUtil.getBean(DeviceSecurityService.class);
//        MalfunctionService malfunctionService = BeanUtil.getBean(MalfunctionService.class);
//        StackTransferService stackTransferService = BeanUtil.getBean(StackTransferService.class);
        StationService stationService = BeanUtil.getBean(StationService.class);
//        VisionReceiveService visionReceiveService = BeanUtil.getBean(VisionReceiveService.class);
//        IdentifyPalletService identifyPalletService = BeanUtil.getBean(IdentifyPalletService.class);
//        MatchingResultService matchingResultService = BeanUtil.getBean(MatchingResultService.class);
//        ReceiveAbnormalService receiveAbnormalService = BeanUtil.getBean(ReceiveAbnormalService.class);
//        IicpLock iicpLock = BeanUtil.getBean(IicpLock.class);
        String scanFilePath = stationService.getParam("local_data_folder");
        if (isIsRunning()) {
            return;
        }
        setIsRunning(true);
        try {
            File scanFile = new File(scanFilePath);
            String interfaceName = "";

            if (scanFile == null || !scanFile.exists()) {
                logger.error("视觉共享文件夹'" + scanFilePath + "'不存在！");
                return;
            }
//            File[] scanFiles = scanFile.listFiles();
            File[] scanFiles = scanFile.listFiles(fileFilter);
            if (scanFiles == null || scanFiles.length <= 0) {
                return;
            }
            List<File> desFiles = new ArrayList<>();
            for (File file : scanFiles) {
                if (file.isDirectory()) {
                    continue;
                }
                if (!file.getName().endsWith(".json")){
                    continue;
                }
                desFiles.add(file);
            }
            if (desFiles.size() <= 0) {
                return;
            }
            //把saveDetectionResult文件排到getPart文件前面
//            Collections.sort(desFiles, new Comparator<File>() {
//                @Override
//                public int compare(File o1, File o2) { //返回值为int类型，大于0表示正序，小于0表示逆序
//                    String[] s = o1.getName().split("_");
//                    String[] s1 = o2.getName().split("_");
//                    int s2 = s[s.length - 1].length();
//                    int s3 = s1[s1.length - 1].length();
//                    if (s2 < s3) {
//                        return o1.compareTo(o2);
//                    } else {
//                        return o2.compareTo(o1);
//                    }
//                }
//            });
            //按照文件名中的时间排序
            Collections.sort(desFiles, new Comparator<File>() {
                @Override
                public int compare(File o1, File o2) { //返回值为int类型，大于0表示正序，小于0表示逆序
                    return o1.getName().compareTo(o2.getName());
                }
            });
//            List<Map<String, Object>> jsonList = new ArrayList<>();
            Map<String, String> taskNumberMap = new HashMap<String, String>();
            for (File file : desFiles) {
                if (!file.isDirectory()) {
                    String jsonString = "";
                    try {
                        Map<String, Object> map = new HashMap<String, Object>();
                        String[] fileNames = file.getName().split("_");
                        //   long aa = new Date().getTime();
                        jsonString = FileUtils.readFileToString(file);
                        try {
                            JSON.parse(jsonString);
                        } catch (JSONException e) {
                            LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
                            keyFieldsMap.put("ERROR",e.getMessage());
                            String title = "";
                            String fileName = fileNames[fileNames.length-1];
                            if (StringUtils.equals(fileName, "getPart.json")) {
                                title = "请求工件信息";
                            } else if (StringUtils.equals(fileName, "saveDetectionResult.json")) {
                                title = "分拣系统保存工件分拣或码盘结果的数据接口";
                            } else if (StringUtils.equals(fileName, "getRobotStation.json")) {
                                title = "返回预抓取智能相机机器人信息";
                            } else if (StringUtils.equals(fileName, "getPallet.json")) {
                                title = "请求工件托盘位置信息";
                            } else if (StringUtils.equals(fileName, "saveCodeResult.json")) {
                                title = "接收工件打码结果";
                            } else if (StringUtils.equals(fileName, "saveCornerResult.json")) {
                                title = "接收钢板实际位置";
                            } else if (StringUtils.equals(fileName, "deviceSecurity.json")) {
                                title = "安全信号";
                            } else if (StringUtils.equals(fileName, "malfunction.json")) {
                                title = "接收桁架或机器人故障";
                            } else if (StringUtils.equals(fileName, "stackTransfer.json")) {
                                title = "接收桁架或机器人故障";
                            }
                            Map<String, Object> dataMap = new HashMap<String,Object>();
                            dataMap.put("请求报文内容",jsonString);
                            dataMap.put("异常信息",e.getStackTrace());
                            log.error(logService.formatMap("从视觉子系统接收【"+title+"】报文内容错误", "XTJK", JSON.toJSONString(dataMap), keyFieldsMap));
//                            if (isBakShareFiles == 1) {
//                                File fileBak = new File(scanFilePath + "/saveBak/" + file.getName());
//                                if (!fileBak.getParentFile().exists()) {
//                                    fileBak.getParentFile().mkdirs();
//                                }
//                                copyFileUsingFileStreams(file, fileBak);
//                            }
//                            file.delete();
                            if (isBakShareFiles==1){
                                backupFiles(jsonString,file.getName(),scanFilePath,file);
                            }
                            continue;
                        }
                        JSONObject jsonObject = JSON.parseObject(jsonString, Feature.OrderedField);//解析的数据

                        String fileName = fileNames[fileNames.length - 1];//文件名数组
                        long timestamp = file.lastModified();//文件最后创建时间
                        map.put("time", timestamp);
                        //备份文件
                        if (isBakShareFiles==1){
                            backupFiles(jsonString,file.getName(),scanFilePath,file);
                        }
                        if (StringUtils.equals(fileName, "getPart.json")) {
                            //延时五秒
                   /*         try {
                                Thread.sleep(5000);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }*/
                            file.delete();
                        } else {
                            if (StringUtils.equalsIgnoreCase(fileName, "getPallet.json")) {
                                String logStation = "XTJK";
                             /*   String datas = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames);*/
                                //     long timestamp = file.lastModified();//文件最后创建时间
                                //    SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
                                LinkedHashMap<String, Object> linMap = new LinkedHashMap<>();
                                String task_number = jsonObject.getString("task_number");
                                String station = jsonObject.getString("station");
                                String part_model = jsonObject.getString("part_model");
                                Station stationByNo = stationService.getStationByNo(station);
                                if (stationByNo != null ){
                                    logStation = stationByNo.getStationNoL1();
                                }
                                linMap.put("station_no3", station);
                                linMap.put("part_model", part_model);
                                linMap.put("task_no", task_number);
                                //  linMap.put("request_file_time", sdfTemp.format(timestamp));
                                linMap.put("file", file.getName());
                                // log.info(logService.formatMap("开始处理getPallet请求", logStation, datas, linMap));
                                String stationTemp = taskNumberMap.get(task_number + "&" + station);
                                if (StringUtils.isNotEmpty(stationTemp) && stationTemp.equals(station)) {
                                    Map<String, Object> keyFieldsMap = new HashMap<String, Object>();
                                    keyFieldsMap.put("robot_station", station);
                                    keyFieldsMap.put("part_model", part_model);
                                    keyFieldsMap.put("task_no", task_number);
                                    String message = "从视觉子系统接收【请求工件信息】任务编号（task_number）已处理";
                                    log.debug(logService.formatMap(message, logStation, jsonString, keyFieldsMap));
                                    file.delete();
                                    continue;
                                }
                                taskNumberMap.put(task_number + "&" + station, station);
                            }
                            file.delete();
                        }


                        map.put("name", fileName);
                        map.put("data", jsonObject);
                        map.put("fileName", file.getName());
//                        jsonList.add(map);

                        //获取三级工位
                        String stationL3 = "";
                        if (StringUtils.equals(fileName, "getPart.json")) {
                            stationL3 = jsonObject.getString("robot_station");
                        }else if (StringUtils.equals(fileName, "saveDetectionResult.json")) {
                            stationL3 = jsonObject.getString("station");
                        }else if (StringUtils.equals(fileName, "getRobotStation.json")) {

                        }else if (StringUtils.equals(fileName, "getPallet.json")) {
                            stationL3 = jsonObject.getString("station");
                        }else if (StringUtils.equals(fileName, "saveCodeResult.json")) {
                            stationL3 = jsonObject.getString("station");
                        }else if (StringUtils.equals(fileName, "saveCornerResult.json")) {

                        }else if (StringUtils.equals(fileName, "deviceSecurity.json")) {
                            JSONObject dataJsonObject = jsonObject.getJSONObject("data");
                            if(dataJsonObject != null && !dataJsonObject.isEmpty()){
                                stationL3 = dataJsonObject.getString("station_no");
                                if(StringUtils.isEmpty(stationL3)){
                                    stationL3 = dataJsonObject.getString("station_no3");
                                }
                            }
                        }else if (StringUtils.equals(fileName, "malfunction.json")) {
                            stationL3 = jsonObject.getString("robot_station");
                        }else if (StringUtils.equals(fileName, "stackTransfer.json")) {
                            stationL3 = jsonObject.getString("robot_station");
                        }else if(StringUtils.equals(fileName, "returnIdentifyPallet.json")){
                            JSONObject dataJsonObject = jsonObject.getJSONObject("data");
                            if(dataJsonObject != null && !dataJsonObject.isEmpty()){
                                stationL3 = dataJsonObject.getString("station_no3");
                            }
                        } else if(StringUtils.equals(fileName, "saveMatchingResult.json")){
                            stationL3 = jsonObject.getString("station_no3");
                        }else if(StringUtils.equals(fileName, "sortingAbnormal.json")){
                            stationL3 = jsonObject.getString("station_no3");
                        }

                        if(StringUtils.isEmpty(stationL3)){
                            log.debug(logService.formatMap("从视觉系统接收数据未获取到三级工位号", "XTJK", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue)));
                        }

                        // 获得线程池
                        ExecutorService executor = null; // 单线程顺序执行的线程池
                        if (threadPoolMap.containsKey(stationL3)) {
                            executor = threadPoolMap.get(stationL3);
                        } else {
                            executor = Executors.newSingleThreadExecutor();
                            threadPoolMap.put(stationL3, executor);
                        }
                        executor.execute(new ReceiveDataExecuteThread(map));

                    } catch (IOException e) {
                        e.printStackTrace();
                        String msg = com.tjpd.platform.util.StringUtils.getExceptionInfo(e);
                        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                        logException("XTJK", e, "JSON文件处理异常", linkedHashMap,null);
                    } finally {
//								try {
//									AddLogUtil.addReceiveLog(interfaceName, jsonString, file.getName());
//								} catch (IOException e1) {
//									e1.printStackTrace();
//								}
                    }
                }
            }
//            for (Map<String, Object> map2 : jsonList) {
//                String jsonString = "";
//                String Name = map2.get("fileName").toString();
//                String fileName = map2.get("name").toString();
//
//                try {
//                    JSONObject jsonObject = (JSONObject) map2.get("data");//解析的数据
//                    jsonObject.put("request_file_time", (long) map2.get("time"));
//                    if (StringUtils.equals(fileName, "getPart.json")) {
//                        interfaceName = "返回钢板的工件信息的数据接口";
//                        //获取系统代码
//                        String systemCode = stationService.getParam("sys_code");
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                AtomicReference<String> atomicReference = new AtomicReference<>();
//                                String stationL3 = jsonObject.getString("robot_station");
//                                String station2 = jsonObject.getString("station");
//                                try {
//                                    jsonObject.put("request_log_id",UUIDGenerator.getUUID().toUpperCase());
//
//                                    if(StringUtils.isNotEmpty(stationL3)) {
//                                        while(redisService.hasKey(Global.redis_asynKeyForSaveGet+stationL3)){
//                                            Thread.sleep(300);
//                                        }
//                                    }
//                                    if("synx_fj".equals(systemCode)) {////宁乡分拣
//                                        JSONObject jsonObject2 = visionReceiveService.synxfjProcessGetPart(jsonObject,atomicReference);
//                                        if (jsonObject2 != null){
//                                            returnPartService.visionRequestGetPart(jsonObject2,Name,atomicReference,keyFieldsMap,map2);
//                                        }
//                                    }else if ("tz_fj".equals(systemCode)){
//                                        Station stationByNo = stationService.getStationByNo(station2);
//                                        if (stationByNo.getStationTypeL1()==Global.stationType_1101){
//                                            if (station2.contains("301_01")){
//                                                jsonObject.put("robot_station",stationL3+"_01");
//                                            }else {
//                                                jsonObject.put("robot_station",stationL3+"_02");
//                                            }
//                                        }
//                                        returnPartService.visionRequestGetPart(jsonObject,Name,atomicReference,keyFieldsMap,map2);
//                                    }else{
//                                        returnPartService.visionRequestGetPart(jsonObject,Name,atomicReference,keyFieldsMap,map2);
//                                    }
//                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//
//                                } catch (Exception e) {
//                                    e.printStackTrace();
//                                    String msg = com.tjpd.platform.util.StringUtils.getExceptionInfo(e);
//                                    keyFieldsMap.put("ERROR",msg);
//                                    logException(atomicReference.get(), e, "向视觉子系统发送【钢板的工件信息】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                    LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
//                                    linkedHashMap.put("ERROR",msg);
//                                    log.debug(logService.formatMap("向视觉子系统发送【钢板的工件信息】处理异常。", "HJFJ01", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//
//                                } finally {
//                                    log.debug(logService.formatMap("向视觉子系统发送【钢板的工件信息】退出处理。", "HJFJ01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if (StringUtils.equals(fileName, "saveDetectionResult.json")) {
//                        //分拣码盘
//                        interfaceName = "WEB保存工件分拣或码盘结果的数据接口";
////									relatedVisualSystem.sortingCodeTrayResults(jsonObject);
//                        //获取系统代码
//                        String systemCode = stationService.getParam("sys_code");
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                StopWatch stopWatch = new StopWatch();
//                                stopWatch.start("saveDetectionResultTask");
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
//                                jsonObject.put("request_log_id",UUIDGenerator.getUUID().toUpperCase());
//                                String stationL3 = jsonObject.getString("station");
//                                if(StringUtils.isNotEmpty(stationL3)){
//                                    redisService.set(Global.redis_asynKeyForSaveGet+stationL3,"",3);
//                                }
//                                try {
//                                    if("synx_fj".equals(systemCode)) {////宁乡分拣
//                                        JSONObject jsonObject2 = visionReceiveService.synxfjProcessSaveDetectionResult(jsonObject,desFiles.get(0).getName());
//                                        if (jsonObject2 != null){
//                                            detectionResultService.saveSinglePart(jsonObject2, Name);
//                                        }
//                                    }else{
//                                        detectionResultService.save(jsonObject, Name,2);
//                                    }
//                                    redisService.del(Global.redis_asynKeyForSaveGet+stationL3);
//                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    String exceptionInfo = com.tjpd.platform.util.StringUtils.getExceptionInfo(e);
//                                    keyFieldsMap.put("ERROR", exceptionInfo);
//                                    logException("HJMP01", e, "向中控子系统发送【反馈工件码盘结果】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
//                                    log.debug(logService.formatMap("向中控子系统发送【反馈工件码盘结果】退出处理。", "HJMP01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                stopWatch.stop();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if (StringUtils.equals(fileName, "getRobotStation.json")) {
//                        interfaceName = "返回预抓取智能相机机器人信息数据接口";
////									palletInforInterface.getRobotStation(jsonObject);
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                try {
//                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    keyFieldsMap.put("ERROR", e.getMessage());
//                                    logException("JQRFJ01", e, "向视觉子系统发送【返回预抓取智能相机机器人信息】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
//                                    log.debug(logService.formatMap("向视觉子系统发送【返回预抓取智能相机机器人信息】退出处理。", "JQRFJ01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if (StringUtils.equals(fileName, "getPallet.json")) {
//                        interfaceName = "6.3.10.分拣系统提供托盘区域位置的数据接口 传送带机器人码盘提供托盘位置方法";
//                        //获取系统代码
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                StopWatch stopWatch = new StopWatch();
//                                stopWatch.start("getPalletTask");
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getJQRMPKeyFieldsMap();
//                                AtomicReference<String> atomicReference = new AtomicReference<>();
//                                atomicReference.set("XTJK");
//                                String logMsg = "向视觉子系统发送【托盘区域位置信息】数据异常。";
//                                try {
//                                    String stationL3 = jsonObject.getString("station");
//                                    jsonObject.put("request_log_id", UUIDGenerator.getUUID().toUpperCase());
//                                    if(StringUtils.isNotEmpty(stationL3)) {
//                                        while(redisService.hasKey(Global.redis_asynKeyForSaveGet+stationL3)){
//                                            Thread.sleep(300);
//                                        }
//                                    }
//                                    returnPalletService.receivePartPalletLocationRequest(jsonObject, Name, atomicReference);
//                                    //     palletInforInterface.providePalletPositionJob(jsonObject,fileName,reciveTime);
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    String exceptionInfo = com.tjpd.platform.util.StringUtils.getExceptionInfo(e);
//                                    keyFieldsMap.put("ERROR", exceptionInfo);
//                                    log.error(logService.formatMap("向视觉子系统发送【托盘区域位置信息】数据异常。", atomicReference.get(), e.getMessage(), null));
//                                    logException("XTJK", e, "向视觉子系统发送【托盘区域位置信息】数据异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
//                                    logMsg = "向视觉子系统发送【托盘区域位置信息】退出处理";
//                                    log.debug(logService.formatMap(logMsg, "XTJK", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                stopWatch.stop();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if (StringUtils.equals(fileName, "saveCodeResult.json")) {
//                        interfaceName = "WEB保存工件打码结果的数据接口";
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                try {
//                                    codeResultService.saveCodeResult(jsonObject, Name);
//                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    keyFieldsMap.put("ERROR", e.getMessage());
//                                    logException("DM01", e, "向视觉子系统发送【保存工件打码结果】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
//                                    log.debug(logService.formatMap("向视觉子系统发送【保存工件打码结果】退出处理。", "DM01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if (StringUtils.equals(fileName, "saveCornerResult.json")) {
//                        interfaceName = "4.4WEB接收钢板实际位置的数据接口";
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                try {
//                                    //TODO 等待加入业务逻辑
//                                    detectionResultService.saveCornerResult(jsonObject);
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    keyFieldsMap.put("ERROR", e.getMessage());
//                                    logException("DM01", e, "向视觉子系统发送【接收钢板实际位置】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
//                                    log.debug(logService.formatMap("向视觉子系统发送【接收钢板实际位置】退出处理。", "DM01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if (StringUtils.equals(fileName, "deviceSecurity.json")) {
//                        interfaceName = "分拣系统接收桁架或机器人request_data的数据接口";
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                try {
//                                    //TODO 待确定
//                                    deviceSecurityService.receiveSafetyMark(jsonObject,Name);
//                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    keyFieldsMap.put("ERROR", e.getMessage());
//                                    logException("DM01", e, "向视觉子系统发送【安全信号】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
//                                    log.debug(logService.formatMap("向视觉子系统发送【安全信号】退出处理。", "DM01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if (StringUtils.equals(fileName, "malfunction.json")) {
//                        interfaceName = "分拣系统接收桁架或机器人故障的数据接口";
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                try {
//                                    //TODO 待确定
//                                    malfunctionService.malfunction(jsonObject.getString("robot_station"),jsonObject);
//                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    keyFieldsMap.put("ERROR", e.getMessage());
//                                    logException("DM01", e, "向视觉子系统发送【接收桁架或机器人故障】处理异常。", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
//                                    log.debug(logService.formatMap("向视觉子系统发送【接收桁架或机器人故障】退出处理。", "DM01", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if (StringUtils.equals(fileName, "stackTransfer.json")) {
//                        interfaceName = "分拣系统接收托盘倒跺信号的数据接口";
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                String logStationNo = "XTJK";
//                                try {
//                                    //TODO 待确定
//                                    stackTransferService.stackTransfer(jsonObject, Name);
//                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    keyFieldsMap.put("ERROR", e.getMessage());
//                                    logException(logStationNo, e, "向视觉子系统发送【接收桁架或机器人故障】处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
//                                    log.debug(logService.formatMap("向视觉子系统发送【接收桁架或机器人故障】退出处理。", logStationNo, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    }else if(StringUtils.equals(fileName, "returnIdentifyPallet.json")){
//                        interfaceName = "【配盘合盘】接收识别托盘工件码放位置信息";
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                String logStationNo = "XTJK";
//                                try {
//                                    identifyPalletService.returnIdentifyPallet(jsonObject, Name);
////                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    e.printStackTrace();
////                                    keyFieldsMap.put("ERROR", e.getMessage());
////                                    logException(logStationNo, e, "收到视觉子系统发送【托盘工件码放位置信息】处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
////                                    log.debug(logService.formatMap("收到视觉子系统发送【托盘工件码放位置信息】退出处理。", logStationNo, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if(StringUtils.equals(fileName, "saveMatchingResult.json")){
//                        interfaceName = "【配盘合盘】接收工件配盘/合盘结果信息";
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                String logStationNo = "XTJK";
//                                try {
//                                    matchingResultService.saveMatchingResult(jsonObject, Name);
////                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
////                                    keyFieldsMap.put("ERROR", e.getMessage());
////                                    logException(logStationNo, e, "收到视觉子系统发送【托盘工件码放位置信息】处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                } finally {
////                                    log.debug(logService.formatMap("收到视觉子系统发送【托盘工件码放位置信息】退出处理。", logStationNo, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    } else if(StringUtils.equals(fileName, "sortingAbnormal.json")){
//                        interfaceName = "【配盘合盘】接收异常信息";
//                        Thread thread = new Thread(new Runnable() {
//                            @Override
//                            public void run() {
//                                Date dealStartTime = new Date();
//                                LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                                String logStationNo = "XTJK";
//                                try {
//                                    receiveAbnormalService.process(jsonObject, Name);
////                                    //TODO 等待加入业务逻辑
//                                    if (isSimulatedException(jsonObject)) {
//                                        throw new Exception("模拟异常信号");
//                                    }
//                                } catch (Exception e) {
//                                    e.printStackTrace();
//                                    logException(logStationNo, e, "【配盘合盘】接收异常信息处理异常", keyFieldsMap, JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue));
//                                }
//                                Date dealEndTime = new Date();
//                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + (dealEndTime.getTime() - dealStartTime.getTime()) + "ms");
//                            }
//                        });
//                        pool.execute(thread);
//                    }else {
//                        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJFJKeyFieldsMap();
//                        keyFieldsMap.put("file",fileName);
//                        interfaceName = fileName;
//                        log.error(logService.formatMap("从视觉子系统接收【接收安全标志】文件名字不规范", "XTJK", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), keyFieldsMap));
//
//                    }
//                } catch (Exception e) {
//                    e.printStackTrace();
//                } finally {
////								try {
////									 AddLogUtil.addReceiveLog(interfaceName, jsonString, Name);
////								} catch (Exception e1) {
////									e1.printStackTrace();
////								}
//                }
//            }
            //logger.warn("【视觉通讯】完成"+sdf.format(scanTime)+"批次文件的处理,结束时间"+sdf.format(new Date()));
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            setIsRunning(false);
        }
    }


    /**
     * @param files
     * @param orderStr 排序:asc,des,不区分大小写
     * @return
     */
    public static List<File> sortFileByName(List<File> files, final String orderStr) {
        if (!orderStr.equalsIgnoreCase("asc") && orderStr.equalsIgnoreCase("desc")) {
            return files;
        }
        File[] files1 = files.toArray(new File[0]);
        Arrays.sort(files1, new Comparator<File>() {
            @Override
            public int compare(File o1, File o2) {
                int n1 = extractNumber(o1.getName());
                int n2 = extractNumber(o2.getName());
                if (orderStr == null || orderStr.length() < 1 || orderStr.equalsIgnoreCase("asc")) {
                    return n1 - n2;
                } else {
                    //降序
                    return n2 - n1;
                }
            }
        });
        //优先处理getPallt


        return new ArrayList<File>(Arrays.asList(files1));
    }

    private static int extractNumber(String name) {
        int i;
        try {
            String number = name.replaceAll("[^\\d]", "");
            i = Integer.parseInt(number);
        } catch (Exception e) {
            i = 0;
        }
        return i;
    }

    public static void copyFileUsingFileStreams(File source, File dest) {
        InputStream input = null;
        OutputStream output = null;
        try {
            input = new FileInputStream(source);
            output = new FileOutputStream(dest);
            byte[] buf = new byte[1024];
            int bytesRead;
            while ((bytesRead = input.read(buf)) > 0) {
                output.write(buf, 0, bytesRead);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                input.close();
                output.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void logException(String log_station, Exception e, String logMsg, Map<String, Object> log_map, String requestLogString) {
        String message = e.getMessage();
        log_map.put("ERROR",message);
        if(com.tjpd.platform.util.StringUtils.isEmpty(message)){
            log_map.put("ERROR",e.toString());
        }
        log.error(logService.formatMap(logMsg, log_station, requestLogString, log_map));
    }

    public boolean isSimulatedException(JSONObject data) {
        int action = data.getIntValue("action");
        return action != 0;
    }

    /**
     * 修饰符：private
     * static
     * 方法名称：backupFiles(String jsonString,String filename,String local_data_folder,File file)
     * 入参：jsonString 文件内容、filename 文件名称,local_data_folder 扫描文件路径，file 需要重命名的文件
     */
    private void backupFiles(String jsonString, String filename, String local_data_folder, File file) {
        LinkedHashMap<String, Object> key = new LinkedHashMap<>();
        key.put("fileName",filename);
        try {
            log.debug(logService.formatMap("【视觉通讯】备份文件开始", "XTJK", null, key));
            //(1)声明“新的文件名称”变量。String newfileName=“”。
            String newFileName = filename;
            //(2)如果文件名称为“getPart.json”，则执行以下逻辑：
            JSONObject jsonObject = JSON.parseObject(jsonString);
            if (filename.contains("getPart.json")) {
                //①　获取任务编号和工件序号。
                String task_no = jsonObject.getString("steel_no");
                String sort_number = jsonObject.getString("sort_no");
                //②　给“新的文件名称”赋值为“（任务编号_工件序号）”。//在.json前拼接
                newFileName= filename.replace("getPart.json", "getPart(" + task_no + "_" + sort_number + ").json");
            }
            //(3)如果文件名称为“saveDetectionResult.json”，则执行以下逻辑：
            if (filename.contains("saveDetectionResult.json")) {
                //①　获取任务编号、工件序号、工位编号和工件型号。
                String task_no = jsonObject.getString("steel_no");
                String sort_number = jsonObject.getString("sort_no");
                String part_model = jsonObject.getString("part_model");
                //station	String	是	机器人或桁架工位号，根据机器人或桁架工位号可以查询出相应的停靠位。
                String station = jsonObject.getString("station");
                //②　如果“任务编号”不为空，则给“新的文件名称”赋值为“（任务编号_工件序号）”。
                if (!com.tjpd.platform.util.StringUtils.isEmpty(task_no)) {
                    newFileName = filename.replace("saveDetectionResult.json", "saveDetectionResult(" + task_no + "_" + sort_number + ").json");
                }else {
                    //③　如果“任务编号”为空，则给“新的文件名称”赋值为“（工位编号_工件型号）”。
                    newFileName = filename.replace("saveDetectionResult.json", "saveDetectionResult(" + station + "_" + part_model + ").json");

                }
            }
            //(4)如果文件名称为“getPallet.json”，则执行以下逻辑：
            if (filename.contains("getPallet.json")) {
                //①　获取工位编号和工件型号。
                String station = jsonObject.getString("station");
                String part_model = jsonObject.getString("part_model");
                //②　给“新的文件名称”赋值为“（工位编号_工件型号）”。
                newFileName = filename.replace("getPallet.json", "getPallet(" + station + "_" + part_model + ").json");
            }
            //(5)如果文件名称为“saveCodeResult.json”，则执行以下逻辑：
            if (filename.contains("saveCodeResult.json")) {
                //①　获取任务编号、工件序号、工位编号和工件型号。
                String task_no = jsonObject.getString("steel_no");
                String sort_number = jsonObject.getString("sort_no");
                String part_model = jsonObject.getString("part_model");
                String station = jsonObject.getString("station");
                //②　如果“任务编号”不为空，则给“新的文件名称”赋值为“（任务编号_工件序号）”。
                if (!com.tjpd.platform.util.StringUtils.isEmpty(task_no)) {
                    newFileName = filename.replace("saveCodeResult.json", "saveCodeResult(" + task_no + "_" + sort_number + ").json");
                }else {
                    //③　如果“任务编号”为空，则给“新的文件名称”赋值为“（工位编号_工件型号）”。
                    newFileName = filename.replace("saveCodeResult.json", "saveCodeResult(" + station + "_" + part_model + ").json");
                }
            }
            //(6)如果文件名称为“deviceSecurity.json”，则执行以下逻辑：
            if (filename.contains("deviceSecurity.json")) {
                JSONObject data = jsonObject.getJSONObject("data");
                //①　获取三级工位编号。
                String station = data.getString("station_no3");
                if (StringUtils.isEmpty(station)){
                    station = data.getString("station_no");
                }
                //②　给“新的文件名称”赋值为“（三级工位编号）”。
                newFileName = filename.replace("deviceSecurity.json", "deviceSecurity(" + station + ").json");
            }
            //配盘合盘项目视觉文件----start
            if (filename.contains("returnIdentifyPallet.json")) {
                JSONObject data = jsonObject.getJSONObject("data");
                if(data != null && !data.isEmpty()){
                    String stationNo3 = data.getString("station_no3");
                    String palletUsage = data.getString("pallet_usage");
                    String palletNo = data.getString("pallet_no");
                    newFileName = filename.replace("returnIdentifyPallet.json",
                            "returnIdentifyPallet(" + stationNo3 + "_" + palletUsage + "_" + palletNo + ").json");
                }
            }
            if (filename.contains("sortingAbnormal.json")) {
                String stationNo3 = jsonObject.getString("station_no3");
                String palletPositionNo = jsonObject.getString("pallet_position_no");
                String palletNo = jsonObject.getString("pallet_no");
                newFileName = filename.replace("sortingAbnormal.json",
                        "sortingAbnormal(" + stationNo3 + "_" + palletPositionNo + "_" + palletNo + ").json");
            }
            if (filename.contains("saveMatchingResult.json")) {
                String stationNo3 = jsonObject.getString("station_no3");
                String partModel = jsonObject.getString("part_model");
                String sortNumber = jsonObject.getString("sort_number");
                newFileName = filename.replace("saveMatchingResult.json",
                        "saveMatchingResult(" + stationNo3 + "_" + partModel + "_" + sortNumber + ").json");
                newFileName = filename;
            }
            //配盘合盘项目视觉文件----end
            //(7)声明新文件对象。例如：File fileBak = new File(入参的“扫描文件路径” + "/../backupFiles/" + “新的文件名称”);
            File fileBak = new File(local_data_folder + "/../../backupFiles/" + newFileName);
            //(8)拷贝文件。
            //①　判断新文件对象目录是否存在，如果不存在进行创建。
            File parentFile = fileBak.getParentFile();
            if (!parentFile.exists()) {
                fileBak.getParentFile().mkdirs();
            }
            //②　调用拷贝文件。copyFileUsingFileStreams(file, fileBak);
            copyFileUsingFileStreams(file, fileBak);
            //(9)删除旧文件。file.delete()
            file.delete();

        }catch (Exception e){
            key.put("error", com.tjpd.platform.util.StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("【视觉通讯】备份文件异常", "XTJK", null, key));
        }
        log.debug(logService.formatMap("【视觉通讯】备份文件结束", "XTJK", null, key));

    }

}
