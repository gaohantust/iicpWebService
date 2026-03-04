package com.tjpd.tasks;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.system.BeanUtil;

import com.tjpd.setting.station.service.StationService;
import com.tjpd.support.service.ReceiveDataService;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

@Component
public class ReceiveSupportDataJob extends WebApplicationObjectSupport implements Job {
    //扫描文件夹路径
    private static Logger logger = Logger.getLogger(ReceiveSupportDataJob.class);
    private static boolean isRunning = false;
    private static ThreadFactory nameFactory = new ThreadFactoryBuilder().setNameFormat("demo-pool-%d").build();
    private static ExecutorService pool = new ThreadPoolExecutor(12, 2000, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<Runnable>(1024), nameFactory, new ThreadPoolExecutor.AbortPolicy());
    private static ExecutorService getPalletPool = new ThreadPoolExecutor(12, 2000, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<Runnable>(1024), nameFactory, new ThreadPoolExecutor.AbortPolicy());
    private static ExecutorService savePool = new ThreadPoolExecutor(1, 2000, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<Runnable>(1024), nameFactory, new ThreadPoolExecutor.AbortPolicy());
    private static int isBakShareFiles = SysConfig.getInt("isBakShareFiles"); //是否备份视觉发来的文件。 0不备份，1备份
    public static boolean isIsRunning() {
        return isRunning;
    }
    public static synchronized void setIsRunning(boolean isRunning) {
        ReceiveSupportDataJob.isRunning = isRunning;
    }
    private static SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveSupportDataJob.class);

    private final LogService logService = new LogService();
    @Override
    public void execute(JobExecutionContext arg0) throws JobExecutionException {
        if (isIsRunning()) {
            return;
        }
        setIsRunning(true);
        try {
            StationService stationService = BeanUtil.getBean(StationService.class);
            String scanFilePath =  stationService.getParam("local_data_folder");
            File scanFile = new File(scanFilePath);
            String interfaceName = "";

            if (scanFile == null || !scanFile.exists()) {
                logger.error("视觉共享文件夹'" + scanFilePath + "'不存在！");
                return;
            }
            File[] scanFiles = scanFile.listFiles();
            if (scanFiles == null || scanFiles.length <= 0) {
                return;
            }
            List<File> desFiles = new ArrayList<>();
            for (File file : scanFiles) {
                if (file.isDirectory()) {
                    continue;
                }
                desFiles.add(file);
            }
            if (desFiles.size() <= 0) {
                return;
            }
            //把saveDetectionResult文件排到getPart文件前面
            Collections.sort(desFiles, new Comparator<File>() {
                @Override
                public int compare(File o1, File o2) {
                    String[] s = o1.getName().split("_");
                    String[] s1 = o2.getName().split("_");
                    int s2 = s[s.length - 1].length();
                    int s3 = s1[s1.length - 1].length();
                    if (s2 > s3) {
                        return o1.compareTo(o2);
                    } else {
                        return o2.compareTo(o1);
                    }
                }
            });
            List<Map<String, Object>> jsonList = new ArrayList<>();
            ReceiveDataService receiveDataService =  BeanUtil.getBean(ReceiveDataService.class);
            for (File file : desFiles) {
                if (!file.isDirectory()) {
                    String jsonString = "";
                    try {
                        Map<String, Object> map = new HashMap<String, Object>();
                        String[] fileNames = file.getName().split("_");
                        jsonString = FileUtils.readFileToString(file);
                        JSONObject jsonObject = JSON.parseObject(jsonString);//解析的数据
                        //备份文件
                        if (isBakShareFiles == 1) {
                            File fileBak = new File(scanFilePath + "/saveBak/" + file.getName());
                            if (!fileBak.getParentFile().exists()) {
                                fileBak.getParentFile().mkdirs();
                            }
                            copyFileUsingFileStreams(file, fileBak);
                        }
                        String fileName = fileNames[fileNames.length - 1];//文件名数组
                        if (StringUtils.equals(fileName, "getPart.json")){
                            //延时五秒
                            try {
                                long timestamp = file.lastModified();//文件最后创建时间
                                SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
                                LinkedHashMap<String, Object> linMap = new LinkedHashMap<>();
                                String robot_station = jsonObject.getString("robot_station");
                                linMap.put("robot_station", robot_station);
                                linMap.put("sort_no", jsonObject.getString("sort_no"));
                                linMap.put("request_file_time", sdfTemp.format(timestamp));
                                linMap.put("file", file.getName());
                                boolean is_needed_code = jsonObject.getBoolean("is_needed_code");

                                String logStation = is_needed_code?("HJDM01"):receiveDataService.getLogStationNoByStation(robot_station);
                                String datas = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames);
                                map.put("time", timestamp);
                                log.info(logService.formatMap("开始处理getPart请求", logStation, datas, linMap));
                                Thread.sleep(5000);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                            file.delete();
                        }else{
                            if (StringUtils.equalsIgnoreCase(fileName, "getPallet.json")) {
                                long timestamp = file.lastModified();//文件最后创建时间
                                SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
                                LinkedHashMap<String, Object> linMap = new LinkedHashMap<>();
                                String task_number = jsonObject.getString("task_number");
                                String station = jsonObject.getString("station");
                                linMap.put("robot_station", station);
                                linMap.put("part_model", jsonObject.getString("part_model"));
                                linMap.put("task_no", task_number);
                                linMap.put("request_file_time", sdfTemp.format(timestamp));
                                linMap.put("file", file.getName());
                                String logStation =  "JQRMP01";
                                String datas = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue,
                                        SerializerFeature.QuoteFieldNames);
                                map.put("time", timestamp);
                                log.info(logService.formatMap("开始处理getPart请求", logStation, datas, linMap));
                            }
                            file.delete();
                        }

                        map.put("name", fileName);
                        map.put("data", jsonString);
                        map.put("fileName", file.getName());
                        jsonList.add(map);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }

            for (Map<String, Object> map2 : jsonList) {
                String Name = map2.get("fileName").toString();
                String fileName = map2.get("name").toString();

                try {
                    JSONObject jsonObject = JSON.parseObject(map2.get("data").toString());//解析的数据
                    if (StringUtils.equals(fileName, "getPart.json")) {
                        // "返回钢板的工件信息的数据接口";
                        Thread thread = new Thread(new Runnable() {
                            @Override
                            public void run() {
                                Date dealStartTime = new Date();
                                StopWatch stopWatch = new StopWatch();
                                stopWatch.start("getPartTask");
                                receiveDataService.getPart(Name,jsonObject);
                                stopWatch.stop();
                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
                            }
                        });
                        pool.execute(thread);
                    } else if (StringUtils.equals(fileName, "saveDetectionResult.json")) {
                        // "保存工件分拣或码盘结果的数据接口";
                        Thread thread = new Thread(new Runnable() {
                            @Override
                            public void run() {
                                Date dealStartTime = new Date();
                                StopWatch stopWatch = new StopWatch();
                                stopWatch.start("saveDetectionResultTask");
                                receiveDataService.saveDetectionResult(Name,jsonObject);
                                stopWatch.stop();
                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) +"，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
                            }
                        });
                        savePool.execute(thread);
                    } else if (StringUtils.equals(fileName, "getPallet.json")) {
                        // "分拣系统提供托盘区域位置的数据接口 传送带机器人码盘提供托盘位置方法";
                        Thread thread = new Thread(new Runnable() {
                            @Override
                            public void run() {
                                Date dealStartTime = new Date();
                                StopWatch stopWatch = new StopWatch();
                                stopWatch.start("getPalletTask");
                                receiveDataService.getPallet(fileName,jsonObject);
                                stopWatch.stop();
                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime)  + "，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
                            }
                        });
                        getPalletPool.execute(thread);
                    }else if (StringUtils.equals(fileName, "saveCodeResult.json")) {
                        // "保存工件打码结果的数据接口";
                        Thread thread = new Thread(new Runnable() {
                            @Override
                            public void run() {
                                Date dealStartTime = new Date();
                                StopWatch stopWatch = new StopWatch();
                                stopWatch.start("saveCodeResultTask");
                                receiveDataService.saveCodeResult(fileName,jsonObject);
                                stopWatch.stop();
                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
                            }
                        });
                        pool.execute(thread);
                    }else if (StringUtils.equals(fileName, "deviceSecurity.json")) {
                        // "分拣系统接收桁架或机器人安全标示的数据接口";
                        Thread thread = new Thread(new Runnable() {
                            @Override
                            public void run() {
                                Date dealStartTime = new Date();
                                StopWatch stopWatch = new StopWatch();
                                stopWatch.start("deviceSecurityTask");
                                receiveDataService.deviceSecurity(fileName,jsonObject);
                                stopWatch.stop();
                                logger.warn("【视觉通讯】" + Name + "文件开始处理时间：" + sdf.format(dealStartTime) + "，处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
                            }
                        });
                        pool.execute(thread);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            setIsRunning(false);
        }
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

}
