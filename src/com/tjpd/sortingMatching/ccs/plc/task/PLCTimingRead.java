package com.tjpd.sortingMatching.ccs.plc.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.StaticMethodGetBean;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.palletReady.service.PalletReadyCCSService;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.*;
import com.tjpd.sortingMatching.ccs.plc.forceFinishSorting.ForceFinishSortingFromPLCService;
import com.tjpd.sortingMatching.ccs.plc.palletReadyFromPLCService.PalletReadyFromPLCService;
import com.tjpd.sortingMatching.ccs.plc.palletChangeRequest.PalletChangeRequestFromPLCService;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.startSortTaskFromPLC.StartSortTaskFromPLCService;
import com.tjpd.sortingMatching.ccs.plc.stopOrRecover.StopOrRecover;
import com.tjpd.sortingMatching.ccs.plc.stopOrRecover.StopOrRecoverService;
import com.tjpd.sortingMatching.ccs.plc.virtualPalletReady.VirtualPalletReadyService;
import com.tjpd.sortingMatching.ccs.plc.virtualPalletStep.VirtualPalletStepService;
import com.tjpd.sortingMatching.ccs.plc.virtualSteelReady.VirtualSteelReadyService;
import com.tjpd.sortingMatching.ccs.plc.virtualSteelSortComplete.VirtualSteelSortCompleteService;
import com.tjpd.system.GlobalLock;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Component
public class PLCTimingRead extends WebApplicationObjectSupport implements Job {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(PLCTimingRead.class);
    private final LogService logService = new LogService();
    private static Integer palletReadyStatus = 0;
    private static boolean isRunning = false;
    private static final ExecutorService executorService = Executors.newFixedThreadPool(11);

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        if (isRunning){
            return;
        }

        isRunning = true;
        String UUID = UUIDGenerator.getUUID();

        try {
            long startNanoTime1 = System.nanoTime();
            String startDate1 = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt","周期开始===主id:"+UUID+"===时间："+ startDate1 +"\n");

            VirtualPalletReadyService virtualPalletReadyService= BeanUtil.getBean(VirtualPalletReadyService.class);
            VirtualPalletStepService virtualPalletStepService= BeanUtil.getBean(VirtualPalletStepService.class);
            VirtualSteelReadyService virtualSteelReadyService= BeanUtil.getBean(VirtualSteelReadyService.class);
            VirtualSteelSortCompleteService virtualSteelSortCompleteService= BeanUtil.getBean(VirtualSteelSortCompleteService.class);
            StopOrRecoverService stopOrRecoverService= BeanUtil.getBean(StopOrRecoverService.class);
            PLCConfigMainService plcConfigMainService= BeanUtil.getBean(PLCConfigMainService.class);
            ReadWrite readWrite= BeanUtil.getBean(ReadWrite.class);

            StartSortTaskFromPLCService startSortTaskFromPLCService = BeanUtil.getBean(StartSortTaskFromPLCService.class);
            ForceFinishSortingFromPLCService forceFinishSortingFromPLCService = BeanUtil.getBean(ForceFinishSortingFromPLCService.class);
            PalletChangeRequestFromPLCService palletToBeChangedFromPLCService = BeanUtil.getBean(PalletChangeRequestFromPLCService.class);

            List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(1);
            CompletableFuture<Void> allTasksFuture = CompletableFuture.completedFuture(null);

            if (plcConfigInfo!=null) {
                // 并行处理所有PLC接口
                CompletableFuture<?>[] futures = plcConfigInfo.stream()
                        .map(map -> CompletableFuture.runAsync(() -> {
                            String interface_en_name = StringUtils.getStringValue(map.get("interface_en_name"));
                            processInterface(interface_en_name, map, UUID, readWrite,
                                    virtualPalletReadyService, virtualPalletStepService,
                                    virtualSteelReadyService, virtualSteelSortCompleteService,
                                    stopOrRecoverService, startSortTaskFromPLCService,
                                    forceFinishSortingFromPLCService, palletToBeChangedFromPLCService);
                        }, executorService))
                        .toArray(CompletableFuture[]::new);

                // 等待所有任务完成，设置超时时间
                allTasksFuture = CompletableFuture.allOf(futures);
            }

            try {
                // 等待所有任务完成，最多等待30秒
                allTasksFuture.get(30, TimeUnit.SECONDS);


            } catch (Exception e) {
                log.error("等待PLC任务完成时超时或出现异常", e);
                FileUtil.writeFile("E://plc定时扫描超时.txt", "周期结束===主id:"+UUID+"===时间："+ DateUtils.getDate2() );
            }

            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime1) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "周期结束===主id:"+UUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");

        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            isRunning = false;
        }
    }

    private void processInterface(String interface_en_name, Map<String, Object> map, String UUID,
                                  ReadWrite readWrite,
                                  VirtualPalletReadyService virtualPalletReadyService,
                                  VirtualPalletStepService virtualPalletStepService,
                                  VirtualSteelReadyService virtualSteelReadyService,
                                  VirtualSteelSortCompleteService virtualSteelSortCompleteService,
                                  StopOrRecoverService stopOrRecoverService,
                                  StartSortTaskFromPLCService startSortTaskFromPLCService,
                                  ForceFinishSortingFromPLCService forceFinishSortingFromPLCService,
                                  PalletChangeRequestFromPLCService palletToBeChangedFromPLCService) {

        if ("virtualPalletReady".equals(interface_en_name)){
            processVirtualPalletReady(UUID, readWrite, virtualPalletReadyService);
        } else if ("returnVirtualPalletStep".equals(interface_en_name)){
            processReturnVirtualPalletStep(UUID, readWrite, virtualPalletStepService);
        } else if ("virtualSteelReady".equals(interface_en_name)){
            processVirtualSteelReady(UUID, readWrite, virtualSteelReadyService);
        } else if ("returnVirtualSteelSortComplete".equals(interface_en_name)){
            processReturnVirtualSteelSortComplete(UUID, readWrite, virtualSteelSortCompleteService);
        } else if ("returnStopOrRecover".equals(interface_en_name)){
            processReturnStopOrRecover(UUID, readWrite, stopOrRecoverService);
        } else if ("plcStopOrRecover".equals(interface_en_name)){
            processPlcStopOrRecover(UUID, map, readWrite, stopOrRecoverService);
        } else if ("palletReady".equals(interface_en_name)){
            processPalletReady(UUID, readWrite);
        } else if ("startSortTask".equals(interface_en_name)){
            processStartSortTask(UUID, readWrite, startSortTaskFromPLCService);
        } else if ("returnChangePallet".equals(interface_en_name)){
            processReturnChangePallet(UUID, readWrite);
        } else if ("forceFinishStationSorting".equals(interface_en_name)){
            processForceFinishStationSorting(UUID, readWrite, forceFinishSortingFromPLCService);
        } else if ("palletChangeRequest".equals(interface_en_name)){
            processPalletChangeRequest(UUID, readWrite, palletToBeChangedFromPLCService);
        }
    }

    private void processVirtualPalletReady(String UUID, ReadWrite readWrite,
                                           VirtualPalletReadyService virtualPalletReadyService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","virtualPalletReady接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("virtualPalletReady","XTJK");
            VirtualPalletReady virtualPalletReady = JSON.parseObject(JSON.toJSONString(readPLC.get("virtualPalletReady")),VirtualPalletReady.class);

            if (virtualPalletReady.status == 1){
                log.debug(logService.formatMap("从PLC成功接收虚拟托盘就绪", "XTJK", JSON.toJSONString(readPLC, SerializerFeature.WriteMapNullValue), null));
                String pallet_position_no = virtualPalletReady.palletPositionNo;
                virtualPalletReadyService.virtualPalletReady(pallet_position_no);
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("向PLC反馈接收虚拟托盘就绪情况", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "virtualPalletReady接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processReturnVirtualPalletStep(String UUID, ReadWrite readWrite,
                                                VirtualPalletStepService virtualPalletStepService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","returnVirtualPalletStep接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("returnVirtualPalletStep","XTJK");
            ReturnVirtualPalletStep returnVirtualPalletStep = JSON.parseObject(JSON.toJSONString(readPLC.get("returnVirtualPalletStep")),ReturnVirtualPalletStep.class);
            if (returnVirtualPalletStep.status == 1){
                log.debug(logService.formatMap("从PLC接收虚拟托盘步进情况", "XTJK", JSON.toJSONString(readPLC, SerializerFeature.WriteMapNullValue), null));
                String palletPositionNos = returnVirtualPalletStep.palletPositionNos;
                String sortBatchNos = returnVirtualPalletStep.sortBatchNos;
                int errorCode = returnVirtualPalletStep.errorCode;
                virtualPalletStepService.returnVirtualPalletStep(palletPositionNos,sortBatchNos, errorCode,"returnVirtualPalletStep");
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC接收虚拟托盘步进情况", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "returnVirtualPalletStep接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processVirtualSteelReady(String UUID, ReadWrite readWrite,
                                          VirtualSteelReadyService virtualSteelReadyService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","virtualSteelReady接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("virtualSteelReady","XTJK");
            VirtualSteelReady virtualSteelReady = JSON.parseObject(JSON.toJSONString(readPLC.get("virtualSteelReady")),VirtualSteelReady.class);

            if (virtualSteelReady.status == 1){
                log.debug(logService.formatMap("从PLC接收虚拟钢板就位", "XTJK", JSON.toJSONString(readPLC, SerializerFeature.WriteMapNullValue), null));
                String station_no = virtualSteelReady.stationNo;
                String sort_batch_no = virtualSteelReady.sortBatchNo;
                virtualSteelReadyService.virtualSteelReady(station_no,sort_batch_no,"virtualSteelReady");
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC接收虚拟钢板就位", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "virtualSteelReady接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processReturnVirtualSteelSortComplete(String UUID, ReadWrite readWrite,
                                                       VirtualSteelSortCompleteService virtualSteelSortCompleteService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","returnVirtualSteelSortComplete接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("returnVirtualSteelSortComplete","XTJK");
            ReturnVirtualSteelSortComplete returnVirtualSteelSortComplete = JSON.parseObject(JSON.toJSONString(readPLC.get("returnVirtualSteelSortComplete")),ReturnVirtualSteelSortComplete.class);

            if (returnVirtualSteelSortComplete.status == 1){
                log.debug(logService.formatMap("从PLC接收虚拟钢板码盘完成情况", "XTJK", JSON.toJSONString(readPLC, SerializerFeature.WriteMapNullValue), null));
                String station_no = returnVirtualSteelSortComplete.stationNo;
                String sort_batch_no = returnVirtualSteelSortComplete.sortBatchNo;
                int error_code = returnVirtualSteelSortComplete.errorCode;
                virtualSteelSortCompleteService.returnVirtualSteelSortComplete(station_no,sort_batch_no, error_code,"returnVirtualSteelSortComplete");
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC接收虚拟钢板码盘完成情况", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "returnVirtualSteelSortComplete接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processReturnStopOrRecover(String UUID, ReadWrite readWrite,
                                            StopOrRecoverService stopOrRecoverService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","returnStopOrRecover接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("returnStopOrRecover","XTJK");
            if(readPLC != null){
                ReturnStopOrRecover returnStopOrRecover = JSON.parseObject(JSON.toJSONString(readPLC.get("returnStopOrRecover")),ReturnStopOrRecover.class);
                int stopOrRecover = returnStopOrRecover.stopOrRecover;
                if (returnStopOrRecover.status==1) {
                    log.debug(logService.formatMap("从PLC成功接收停线或恢复反馈", "XTJK", JSON.toJSONString(readPLC, SerializerFeature.WriteMapNullValue), null));
                    int scope =  returnStopOrRecover.scope;
                    int error_code =  returnStopOrRecover.errorCode;
                    stopOrRecoverService.returnStopOrRecover(stopOrRecover,scope,error_code,"returnStopOrRecover");
                }
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC接收停线或恢复反馈", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "returnStopOrRecover接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processPlcStopOrRecover(String UUID, Map<String, Object> map, ReadWrite readWrite,
                                         StopOrRecoverService stopOrRecoverService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","plcStopOrRecover接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("plcStopOrRecover","XTJK");
            if(readPLC != null){
                PlcStopOrRecover plcStopOrRecover = JSON.parseObject(JSON.toJSONString(readPLC.get("plcStopOrRecover")),PlcStopOrRecover.class);
                int stopOrRecover = plcStopOrRecover.stopOrRecover;
                if (plcStopOrRecover.status==1) {
                    log.debug(logService.formatMap("从PLC成功接收PLC停线或恢复信号", "XTJK", JSON.toJSONString(readPLC, SerializerFeature.WriteMapNullValue), null));
                    int scope =  plcStopOrRecover.scope;
                    String bean_name = StringUtils.getStringValue(map.get("bean_name"));
                    if(StringUtils.isEmpty(bean_name)){
                        stopOrRecoverService.plcStopOrRecover(stopOrRecover,scope,"plcStopOrRecover");
                    }else{
                        StopOrRecover autoService = StaticMethodGetBean.getBean(bean_name);
                        autoService.process(plcStopOrRecover.status,stopOrRecover,scope, "plcStopOrRecover");
                    }
                }
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC成功接收PLC停线或恢复信号异常", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "plcStopOrRecover接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processPalletReady(String UUID, ReadWrite readWrite) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","palletReady接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("palletReady","XTJK");
            if(readPLC != null){
                PalletReady palletReady = JSON.parseObject(JSON.toJSONString(readPLC.get("palletReady")),PalletReady.class);
                PalletReadyFromPLCService palletReadyFromPLCService = BeanUtil.getBean(PalletReadyFromPLCService.class);

                if (palletReady.status==1) {
                    log.info(logService.formatMap("从PLC成功接收托盘就绪信号（包含否倒垛信号）", "XTJK", JSON.toJSONString(readPLC, SerializerFeature.WriteMapNullValue), null));
                    if (palletReady.getStatus() == 1 && palletReadyStatus == 0){
                        palletReadyFromPLCService.process(palletReady.getPalletPositionNo(),palletReady.getCcsPalletNo(),1);
                    }
                    palletReady.status = palletReadyStatus = 0;
                    Map<String, Object> parseObject = JSON.parseObject(JSON.toJSONString(palletReady, SerializerFeature.WriteMapNullValue), new TypeReference<Map<String, Object>>() {});
                    readWrite.writeS7PLC("palletReady",parseObject,"XTJK");
                }
            }
        } catch (Exception e) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC成功接收托盘就绪信号（包含否倒垛信号）异常", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "palletReady接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processStartSortTask(String UUID, ReadWrite readWrite,
                                      StartSortTaskFromPLCService startSortTaskFromPLCService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","startSortTask接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("startSortTask","XTJK");

            if(readPLC != null){
                StartSortTaskS7 startSortTask = JSON.parseObject(JSON.toJSONString(readPLC.get("startSortTask")), StartSortTaskS7.class);
                if (startSortTask!=null && startSortTask.status==1){
                    String stationNo2 = startSortTask.getStationNo2();
                    StationService stationService = BeanUtil.getBean(StationService.class);
                    Station station = stationService.getStationByNo(stationNo2);
                    if(StringUtils.isNotEmpty(startSortTask.getCasingModel())){
                        String casingModel = startSortTask.getCasingModel().trim();
                        startSortTask.setCasingModel(casingModel);
                    }
                    boolean validate = startSortTaskFromPLCService.validate(startSortTask.getTaskNo(), startSortTask.getCasingModel(), stationNo2,
                            startSortTask.getSteel_x_offset(),startSortTask.getSteel_y_offset(),startSortTask.getSteel_angle_offset(),startSortTask.getCenterReachLeft(),startSortTask.getCenterReachRight(),station.getStationNoL1(),1);
                    if (validate){
                        startSortTaskFromPLCService.process(startSortTask.getTaskNo(), startSortTask.getCasingModel(), stationNo2,
                                startSortTask.getSteel_x_offset(),startSortTask.getSteel_y_offset(),startSortTask.getSteel_angle_offset(),startSortTask.getCenterReachLeft(),startSortTask.getCenterReachRight(),station.getStationNoL1(),1);
                    }
                    //复位
                    startSortTask.status = 0;
                    Map<String, Object> parseObject = JSON.parseObject(JSON.toJSONString(startSortTask, SerializerFeature.WriteMapNullValue), new TypeReference<Map<String, Object>>() {});
                    readWrite.writeS7PLC("startSortTask",parseObject,"XTJK");
                }
            }
        } catch (Exception e){
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC接收钢板就绪信号异常", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "startSortTask接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processReturnChangePallet(String UUID, ReadWrite readWrite) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","returnChangePallet接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        String log_station = "XYJK";
        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            PalletPositionService palletPositionService = BeanUtil.getBean(PalletPositionService.class);
            StationService stationService = BeanUtil.getBean(StationService.class);
            StationPalletRelationService palletRelationService = BeanUtil.getBean(StationPalletRelationService.class);
            Map<String, Object> readPLC = readWrite.readS7PLC("returnChangePallet","XTJK");
            if(readPLC != null){
                ReturnChangePalletS7 returnChangePallet = JSON.parseObject(JSON.toJSONString(readPLC.get("returnChangePallet")), ReturnChangePalletS7.class);
                Integer status = returnChangePallet.getStatus();
                String palletPositionNo = returnChangePallet.getPalletPositionNo();
                String[] palletPositionNos = palletPositionNo.split(";");

                String[] strings = new String[palletPositionNos.length];
                for (int i = 0; i < palletPositionNos.length; i++) {
                    String positionNo = palletPositionNos[i];
                    PalletPosition palletPosition = palletPositionService.findByID(positionNo);
                    if(palletPosition!=null){
                        String pallet_short_name = palletPosition.getPallet_short_name();
                        strings[i] = positionNo+","+pallet_short_name;
                    }
                    StationPalletRelation palletRelation = palletRelationService.findByField("palletPositionId", positionNo);
                    if (palletRelation != null ) {
                        String stationId = palletRelation.getStationId();
                        Station stationByNo = stationService.getStationByNo(stationId);
                        log_station = stationByNo.getStationNoL1();
                    }
                }
                LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
                logMap.put("MODULE","托盘记录");
                logMap.put("STATUS","1_正常");
                logMap.put("PALLET_POSITION_NO",strings);
                if (status == 2){
                    logMap.put("STATUS","2_异常");
                    log.error(logService.formatMap("【转换】从总线PLC接收【反馈PLC更换/呼叫托盘】接收成功", log_station,
                            JSON.toJSONString(returnChangePallet), logMap));
                }else if (status == 1){
                    log.debug(logService.formatMap("【转换】从总线PLC接收【反馈PLC更换/呼叫托盘】接收成功", log_station,
                            JSON.toJSONString(returnChangePallet), logMap));
                }
                if (returnChangePallet.status==1){
                    returnChangePallet.status  = 0;
                    Map<String, Object> parseObject = JSON.parseObject(JSON.toJSONString(returnChangePallet, SerializerFeature.WriteMapNullValue), new TypeReference<Map<String, Object>>() {});
                    readWrite.writeS7PLC("returnChangePallet",parseObject,log_station);
                }
            }
        } catch (Exception e){
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC接收反馈PLC更换/呼叫托盘异常", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "returnChangePallet接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processForceFinishStationSorting(String UUID, ReadWrite readWrite,
                                                  ForceFinishSortingFromPLCService forceFinishSortingFromPLCService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","forceFinishStationSorting接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("forceFinishStationSorting","XTJK");

            if(readPLC != null){
                ForceFinishSortingS7 forceFinishSortingS7 = JSON.parseObject(JSON.toJSONString(readPLC.get("forceFinishStationSorting")), ForceFinishSortingS7.class);
                if (forceFinishSortingS7!=null && forceFinishSortingS7.status==1){
                    String stationNo2 = forceFinishSortingS7.getStationNo2();
                    StationService stationService = BeanUtil.getBean(StationService.class);
                    Station station = stationService.getStationByNo(stationNo2);
                    String stationNo1 = "XTJK";
                    if(station!=null)stationNo1=station.getStationNoL1();
                    boolean validate = forceFinishSortingFromPLCService.validate(forceFinishSortingS7.getTaskNo(), stationNo2,stationNo1,1);
                    if (validate){
                        forceFinishSortingFromPLCService.process(forceFinishSortingS7.getTaskNo(),  stationNo2, stationNo1,1);
                    }
                    //复位
                    forceFinishSortingS7.status = 0;
                    Map<String, Object> parseObject = JSON.parseObject(JSON.toJSONString(forceFinishSortingS7, SerializerFeature.WriteMapNullValue), new TypeReference<Map<String, Object>>() {});
                    readWrite.writeS7PLC("forceFinishStationSorting",parseObject,"XTJK");
                }
            }
        } catch (Exception e){
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC接收强制结束工位分拣信号异常", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "forceFinishStationSorting接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }

    private void processPalletChangeRequest(String UUID, ReadWrite readWrite,
                                            PalletChangeRequestFromPLCService palletToBeChangedFromPLCService) {
        String threadUUID = UUIDGenerator.getUUID();
        long startNanoTime = System.nanoTime();
        String startDate = DateUtils.getDate2();
        FileUtil.writeFile("E://plc定时扫描.txt","palletChangeRequest接口开始===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ startDate +"\n");

        try {
            GlobalLock.plcReadWriteLock.readLock().lock();
            Map<String, Object> readPLC = readWrite.readS7PLC("palletChangeRequest","XTJK");

            if(readPLC != null){
                PalletChangeRequestS7 palletChangeRequestS7 = JSON.parseObject(JSON.toJSONString(readPLC.get("palletChangeRequest")), PalletChangeRequestS7.class);
                if (palletChangeRequestS7!=null && palletChangeRequestS7.status==1){
                    String stationNo2 = palletChangeRequestS7.getStationNo2();
                    StationService stationService = BeanUtil.getBean(StationService.class);
                    Station station = stationService.getStationByNo(stationNo2);
                    String stationNo1 = "XTJK";
                    if(station!=null)stationNo1=station.getStationNoL1();
                    boolean validate = palletToBeChangedFromPLCService.validate(palletChangeRequestS7.getPalletPositionNo(), stationNo2,stationNo1,1);
                    if (validate){
                        palletToBeChangedFromPLCService.process(palletChangeRequestS7.getPalletPositionNo(),  stationNo2, stationNo1,1);
                    }
                    //复位
                    palletChangeRequestS7.status = 0;
                    Map<String, Object> parseObject = JSON.parseObject(JSON.toJSONString(palletChangeRequestS7, SerializerFeature.WriteMapNullValue), new TypeReference<Map<String, Object>>() {});
                    readWrite.writeS7PLC("palletChangeRequest",parseObject,"XTJK");
                }
            }
        } catch (Exception e){
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("从PLC接收更换托盘请求信号异常", "XTJK", JSON.toJSONString(linkedHashMap, SerializerFeature.WriteMapNullValue), null));
        } finally {
            GlobalLock.plcReadWriteLock.readLock().unlock();
            long endNanoTime = System.nanoTime();
            long executionTimeMs = (endNanoTime - startNanoTime) / 1_000_000;
            String endDate = DateUtils.getDate2();
            FileUtil.writeFile("E://plc定时扫描.txt", "palletChangeRequest接口结束===主id:"+UUID+"===线程id："+threadUUID+"===时间："+ endDate +"===执行耗时：" + executionTimeMs + "ms\n");
        }
    }
}
