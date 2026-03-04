package com.tjpd.sortingMatching.ccs.plc.plcTimingRead;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.serotonin.modbus4j.ModbusMaster;
import com.serotonin.modbus4j.code.DataType;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.exception.AdsException;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.plc.AdsUtils;
import com.tjpd.sortingMatching.ccs.plc.ChangePalletToPLC.ChangePalletToPLCService;
import com.tjpd.sortingMatching.ccs.plc.ModbusUtils;
import com.tjpd.sortingMatching.ccs.plc.PLCUtils;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.*;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.S7Connector;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.S7Serializer;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.factory.S7SerializerFactory;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import de.beckhoff.jni.tcads.AdsCallDllFunction;
import de.beckhoff.jni.tcads.AmsAddr;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ReadWrite {
    private final static Logger log = LoggerFactory.getLogger(ChangePalletService.class);
    private LogService logService = new LogService();

    @Autowired
    private PLCConfigMainService plcConfigMainService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private ChangePalletToPLCService changePalletToPLCService;
    @Autowired
    private StationService stationService;

    /**
     * S7 读取PLC  （主要用于定时任务读取到信息）
     * @param interfaceName
     * @param
     * @return
     * @throws Exception
     */
    /*public Map<String,Object> readS7PLC(String interfaceName,  S7Serializer serializer) throws Exception{
        //（1）获取所有PLC相关数据。查询“PLC配置表”、“PLC数据接口配置表”中所有数据。
        //（2）遍历第（1）步所有接口名称，读取PLC对应数据。如果入参接口名与当前接口英文名称相同,读取对应PLC数据。
        //（3）返回数据。将读取到的数据转换成Map类型返回。
        List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(1);
        AtomicReference<Map<String, Object>> mapAtomicReference = new AtomicReference<>();

        plcConfigInfo.forEach(map -> {
            //TODO 待修改确认
            String ip = StringUtils.getStringValue(map.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
            int port = StringUtils.getIntegerValue(map.get("plc_post")); //PLC端口，默认端口号
            int slot = StringUtils.getIntegerValue(map.get("sockets")); //PLC插槽
            int rack = StringUtils.getIntegerValue(map.get("rack")); //PLC插槽
            int db = StringUtils.getIntegerValue(map.get("s7_block")); //db块
            int timeout = StringUtils.getIntegerValue(map.get("timeout"));// PLC连接超时限制

            String interface_en_name = StringUtils.getStringValue(map.get("interface_en_name")); // 接口英文名称
            String interface_zh_name = StringUtils.getStringValue(map.get("interface_zh_name")); // 接口中文名称
            int origin_address = StringUtils.getIntegerValue(map.get("origin_address"));// 起始地址
            int interface_type = StringUtils.getIntegerValue(map.get("interface_type"));// 接口类型
            if (interface_en_name.equals(interfaceName)){
                LinkedHashMap<String, Object> dataMap = new LinkedHashMap<>();
                switch (interface_en_name){
                    case "virtualPalletReady" :
                        VirtualPalletReady virtualPalletReady = serializer.dispense(VirtualPalletReady.class, db, origin_address);
                        dataMap.put(interface_en_name,virtualPalletReady);
                        mapAtomicReference.set(dataMap);
//                        mapAtomicReference.set(JSON.parseObject(JSON.toJSONString(virtualPalletReady, SerializerFeature.WriteMapNullValue), new TypeReference<Map<String, Object>>() {
//                        }));
                        break;
                    case "returnVirtualPalletReady" :
                        ReturnVirtualPalletReady returnVirtualPalletReady = serializer.dispense(ReturnVirtualPalletReady.class, db, origin_address);
                        dataMap.put(interface_en_name,returnVirtualPalletReady);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "virtualPalletStep" :
                        VirtualPalletStep virtualPalletStep = serializer.dispense(VirtualPalletStep.class, db, origin_address);
                        dataMap.put(interface_en_name,virtualPalletStep);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "returnVirtualPalletStep" :
                        ReturnVirtualPalletStep returnVirtualPalletStep = serializer.dispense(ReturnVirtualPalletStep.class, db, origin_address);
                        dataMap.put(interface_en_name,returnVirtualPalletStep);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "virtualSteelReady" :
                        VirtualSteelReady virtualSteelReady = serializer.dispense(VirtualSteelReady.class, db, origin_address);
                        dataMap.put(interface_en_name,virtualSteelReady);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "returnVirtualSteelReady" :
                        ReturnVirtualSteelReady returnVirtualSteelReady = serializer.dispense(ReturnVirtualSteelReady.class, db, origin_address);
                        dataMap.put(interface_en_name,returnVirtualSteelReady);
                        mapAtomicReference.set(dataMap);;
                        break;
                    case "virtualSteelSortComplete" :
                        VirtualSteelSortComplete virtualSteelSortComplete = serializer.dispense(VirtualSteelSortComplete.class, db, origin_address);
                        dataMap.put(interface_en_name,virtualSteelSortComplete);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "returnVirtualSteelSortComplete" :
                        ReturnVirtualSteelSortComplete returnVirtualSteelSortComplete = serializer.dispense(ReturnVirtualSteelSortComplete.class, db, origin_address);
                        dataMap.put(interface_en_name,returnVirtualSteelSortComplete);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "steelThickness" :
                        SteelThickness steelThickness = serializer.dispense(SteelThickness.class, db, origin_address);
                        dataMap.put(interface_en_name,steelThickness);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "stopOrRecover" :
                        StopOrRecover stopOrRecover = serializer.dispense(StopOrRecover.class, db, origin_address);
                        dataMap.put(interface_en_name,stopOrRecover);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "returnStopOrRecover" :
                        ReturnStopOrRecover returnStopOrRecover = serializer.dispense(ReturnStopOrRecover.class, db, origin_address);

                        dataMap.put(interface_en_name,returnStopOrRecover);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "plcStopOrRecover" :
                        PlcStopOrRecover plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, db, origin_address);
                        dataMap.put(interface_en_name,plcStopOrRecover);
                        mapAtomicReference.set(dataMap);
                        break;
                    case "partDistance" :
                        PartDistance partDistance = serializer.dispense(PartDistance.class, db, origin_address);
                        dataMap.put(interface_en_name,partDistance);
                        mapAtomicReference.set(dataMap);
                        break;
                    default:
                        Map<String, Object> linkedHashMap = new LinkedHashMap<>();
                        mapAtomicReference.set(linkedHashMap);
                        break;
                }
            }
        });

        return mapAtomicReference.get();
    }*/

    public Map<String,Object> readS7PLC(String interfaceName,String logStationNo) {
        int interval = 5000;// 查询间隔 ms
        int maxRetries = 6;//最大重试次数
        int retryConut = 0;//当前重试次数
        while(retryConut < maxRetries){
            try {
                if(retryConut > 0) {
                    try {
                        Thread.sleep(interval);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }
                Map<String, Object> stringObjectMap = readS7PLC_core(interfaceName);
                if( retryConut > 0){
                    Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
                    keyMap.put("DETAIL","网络异常重发数据，第"+retryConut+"次尝试读取成功。每"+(interval/1000)+"秒重发一次，最多尝试"+(maxRetries-1)+"次");
                    log.info(logService.formatMap("从PLC读取【"+PLCConfigMainService.enZhData.get(interfaceName)+"】数据成功", logStationNo,"", keyMap));
                }
                return stringObjectMap;
            }catch (Exception e){
                if(retryConut == 5) {
                    Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
                    keyMap.put("DETAIL", "网络异常重发数据，"+(maxRetries-1)+"次尝试均读取失败，放弃读取。每"+(interval/1000)+"秒重发一次，最多尝试"+(maxRetries-1)+"次");
                    keyMap.put("ERROR", StringUtils.getExceptionInfo(e));
                    log.error(logService.formatMap("从PLC读取【" + PLCConfigMainService.enZhData.get(interfaceName) + "】数据异常", logStationNo, "", keyMap));
                }
                retryConut++;
            }
        }
        return null;
    }

    private Map<String,Object> readS7PLC_core(String interfaceName) throws Exception{
        //（1）获取所有PLC相关数据。查询“PLC配置表”、“PLC数据接口配置表”中所有数据。
        //（2）遍历第（1）步所有接口名称，读取PLC对应数据。如果入参接口名与当前接口英文名称相同,读取对应PLC数据。
        //（3）返回数据。将读取到的数据转换成Map类型返回。
        List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(1);
        AtomicReference<Map<String, Object>> mapAtomicReference = new AtomicReference<>();
        String systemCode = stationService.getParam("sys_code");
        plcConfigInfo.forEach(map -> {
            //TODO 待修改确认
            String ip = StringUtils.getStringValue(map.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
            int port = StringUtils.getIntegerValue(map.get("plc_post")); //PLC端口，默认端口号
            int slot = StringUtils.getIntegerValue(map.get("sockets")); //PLC插槽
            int rack = StringUtils.getIntegerValue(map.get("rack")); //PLC插槽
            int db = StringUtils.getIntegerValue(map.get("s7_block")); //db块
            int timeout = StringUtils.getIntegerValue(map.get("timeout"));// PLC连接超时限制

            String interface_en_name = StringUtils.getStringValue(map.get("interface_en_name")); // 接口英文名称
            String interface_zh_name = StringUtils.getStringValue(map.get("interface_zh_name")); // 接口中文名称
            int origin_address = StringUtils.getIntegerValue(map.get("origin_address"));// 起始地址
            int interface_type = StringUtils.getIntegerValue(map.get("interface_type"));// 接口类型
            S7Connector connector  = PLCUtils.connect(ip,port,rack,slot,timeout);
            S7Serializer serializer = null;
            try {
                if (connector!=null){
                    if (interface_en_name.equals(interfaceName)){
                        LinkedHashMap<String, Object> dataMap = new LinkedHashMap<>();
                        serializer = S7SerializerFactory.buildSerializer(connector);
                        switch (interface_en_name){
                            case "virtualPalletReady" :
                                VirtualPalletReady virtualPalletReady = serializer.dispense(VirtualPalletReady.class, db, origin_address);
                                dataMap.put(interface_en_name,virtualPalletReady);
                                mapAtomicReference.set(dataMap);
                                //                        mapAtomicReference.set(JSON.parseObject(JSON.toJSONString(virtualPalletReady, SerializerFeature.WriteMapNullValue), new TypeReference<Map<String, Object>>() {
                                //                        }));
                                break;
                            case "returnVirtualPalletReady" :
                                ReturnVirtualPalletReady returnVirtualPalletReady = serializer.dispense(ReturnVirtualPalletReady.class, db, origin_address);
                                dataMap.put(interface_en_name,returnVirtualPalletReady);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "virtualPalletStep" :
                                VirtualPalletStep virtualPalletStep = serializer.dispense(VirtualPalletStep.class, db, origin_address);
                                dataMap.put(interface_en_name,virtualPalletStep);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "returnVirtualPalletStep" :
                                ReturnVirtualPalletStep returnVirtualPalletStep = serializer.dispense(ReturnVirtualPalletStep.class, db, origin_address);
                                dataMap.put(interface_en_name,returnVirtualPalletStep);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "virtualSteelReady" :
                                VirtualSteelReady virtualSteelReady = serializer.dispense(VirtualSteelReady.class, db, origin_address);
                                dataMap.put(interface_en_name,virtualSteelReady);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "returnVirtualSteelReady" :
                                ReturnVirtualSteelReady returnVirtualSteelReady = serializer.dispense(ReturnVirtualSteelReady.class, db, origin_address);
                                dataMap.put(interface_en_name,returnVirtualSteelReady);
                                mapAtomicReference.set(dataMap);;
                                break;
                            case "virtualSteelSortComplete" :
                                VirtualSteelSortComplete virtualSteelSortComplete = serializer.dispense(VirtualSteelSortComplete.class, db, origin_address);
                                dataMap.put(interface_en_name,virtualSteelSortComplete);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "returnVirtualSteelSortComplete" :
                                ReturnVirtualSteelSortComplete returnVirtualSteelSortComplete = serializer.dispense(ReturnVirtualSteelSortComplete.class, db, origin_address);
                                dataMap.put(interface_en_name,returnVirtualSteelSortComplete);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "steelThickness" :
                                SteelThickness steelThickness = serializer.dispense(SteelThickness.class, db, origin_address);
                                dataMap.put(interface_en_name,steelThickness);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "stopOrRecover" :
                                StopOrRecover stopOrRecover = serializer.dispense(StopOrRecover.class, db, origin_address);
                                dataMap.put(interface_en_name,stopOrRecover);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "returnStopOrRecover" :
                                ReturnStopOrRecover returnStopOrRecover = serializer.dispense(ReturnStopOrRecover.class, db, origin_address);

                                dataMap.put(interface_en_name,returnStopOrRecover);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "plcStopOrRecover" :
                                PlcStopOrRecover plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, db, origin_address);
                                dataMap.put(interface_en_name,plcStopOrRecover);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "partDistance" :
                                PartDistance partDistance = serializer.dispense(PartDistance.class, db, origin_address);
                                dataMap.put(interface_en_name,partDistance);
                                mapAtomicReference.set(dataMap);
                                break;
                            case "smallPartRealPalletReady" :
                                SmallPartRealPalletReady smallPartRealPalletReady = serializer.dispense(SmallPartRealPalletReady.class, db, origin_address);
                                dataMap.put(interface_en_name,smallPartRealPalletReady);
                                mapAtomicReference.set(dataMap);
                                break;
                            //bigPartRealPalletReady
                            case "bigPartRealPalletReady" :
                                BigPartRealPalletReady bigPartRealPalletReady = serializer.dispense(BigPartRealPalletReady.class, db, origin_address);
                                dataMap.put(interface_en_name,bigPartRealPalletReady);
                                mapAtomicReference.set(dataMap);
                                break;
                            //palletReady
                            case "palletReady" :
                                PalletReady palletReady = serializer.dispense(PalletReady.class, db, origin_address);
                                if ("njdaquanfj".equals(systemCode)){
//                                    palletReady.palletPositionNo ="-";
//                                    palletReady.ccsPalletNo ="-";
                                    if ("-".equals(palletReady.palletPositionNo)){
                                        palletReady.palletPositionNo = "";
                                    }
                                    if ("-".equals(palletReady.ccsPalletNo)){
                                        palletReady.ccsPalletNo = "";
                                    }
                                }
                                dataMap.put(interface_en_name,palletReady);
                                mapAtomicReference.set(dataMap);

                                break;
                            //startSortTask
                            case "startSortTask" :
                                StartSortTaskS7 startSortTask = serializer.dispense(StartSortTaskS7.class, db, origin_address);
//                                startSortTaskS7.casingModel="-";
//                                startSortTaskS7.taskNo="-";
//
//                                startSortTaskS7.stationNo2="-";
                                if ("njdaquanfj".equals(systemCode)){
                                    if (startSortTask.casingModel.equals("-")){
                                        startSortTask.casingModel="";
                                    }
                                    if (startSortTask.taskNo.equals("-")){
                                        startSortTask.taskNo="";
                                    }
                                    if (startSortTask.stationNo2.equals("-")){
                                        startSortTask.stationNo2="";
                                    }


                                }
                                dataMap.put(interface_en_name,startSortTask);
                                mapAtomicReference.set(dataMap);
                                break;
                            //returnStartSortTask
                            case "returnStartSortTask" :
                                ReturnStartSortTaskS7 returnStartSortTask = serializer.dispense(ReturnStartSortTaskS7.class, db, origin_address);
                                dataMap.put(interface_en_name,returnStartSortTask);
                                mapAtomicReference.set(dataMap);
                                break;
                            //completeSorting
                            case "completeSorting" :
                                CompleteSortingS7 completeSorting = serializer.dispense(CompleteSortingS7.class, db, origin_address);
                                dataMap.put(interface_en_name,completeSorting);
                                mapAtomicReference.set(dataMap);
                                break;
                            //returnPalletReady
                            case "returnPalletReady" :
                                ReturnPalletReadyS7 returnPalletReady = serializer.dispense(ReturnPalletReadyS7.class, db, origin_address);
                                dataMap.put(interface_en_name,returnPalletReady);
                                mapAtomicReference.set(dataMap);
                                break;
                            //changePallet
                            case "changePallet" :
                                ChangePalletS7 changePallet = serializer.dispense(ChangePalletS7.class, db, origin_address);
                                dataMap.put(interface_en_name,changePallet);
                                mapAtomicReference.set(dataMap);
                                break;
                            //returnChangePallet
                            case "returnChangePallet" :
                                ReturnChangePalletS7 returnChangePallet = serializer.dispense(ReturnChangePalletS7.class, db, origin_address);
                                dataMap.put(interface_en_name,returnChangePallet);
                                if ("njdaquanfj".equals(systemCode)){
//                                    returnChangePalletS7.palletPositionNo = "-";
//                                    returnChangePalletS7.ccsPalletNo = "-";
                                    if ("-".equals(returnChangePallet.palletPositionNo)){
                                        returnChangePallet.palletPositionNo = "";
                                    }
                                    if ("-".equals(returnChangePallet.ccsPalletNo)){
                                        returnChangePallet.ccsPalletNo = "";
                                    }

                                }
                                mapAtomicReference.set(dataMap);
                                break;
                            //forceFinishStationSorting
                            case "forceFinishStationSorting" :
                                ForceFinishSortingS7 forceFinishSortingS7 = serializer.dispense(ForceFinishSortingS7.class, db, origin_address);
                                dataMap.put(interface_en_name,forceFinishSortingS7);
                                mapAtomicReference.set(dataMap);
                                break;
                            //returnForceFinishSorting
                            case "returnForceFinishSorting" :
                                ReturnForceFinishSortingS7 returnForceFinishSortingS7 = serializer.dispense(ReturnForceFinishSortingS7.class, db, origin_address);
                                dataMap.put(interface_en_name,returnForceFinishSortingS7);
                                mapAtomicReference.set(dataMap);
                                break;
                            //palletChangeRequestS7
                            case "palletChangeRequest" :
                                PalletChangeRequestS7 palletChangeRequestS7 = serializer.dispense(PalletChangeRequestS7.class, db, origin_address);
                                dataMap.put(interface_en_name,palletChangeRequestS7);
                                mapAtomicReference.set(dataMap);
                                break;
                            //returnPalletChangeRequest
                            case "returnPalletChangeRequest" :
                                ReturnPalletChangeRequestS7 returnPalletChangeRequestS7 = serializer.dispense(ReturnPalletChangeRequestS7.class, db, origin_address);
                                dataMap.put(interface_en_name,returnPalletChangeRequestS7);
                                mapAtomicReference.set(dataMap);
                                break;
                            default:
                                Map<String, Object> linkedHashMap = new LinkedHashMap<>();
                                mapAtomicReference.set(linkedHashMap);
                                break;
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }finally {
                PLCUtils.releaseConnection();
            }


        });

        return mapAtomicReference.get();
    }

    /**
     * S7写入 PLC （主要用于定时任务读取到信息之后的复位操作）
     * @param interfaceName
     * @param map
     * @param
     * @param
     * @return
     */
    /*public boolean writeS7PLC(String interfaceName, Map<String, Object> map, S7Connector connector, S7Serializer serializer){
        //（1）获取所有PLC相关数据。查询“PLC配置表”、“PLC数据接口配置表”中所有数据。
        //（2）遍历所有接口名称，读取PLC对应数据。如果入参接口名与当前接口英文名称相同,将入参Map转换成实体，写入到对应PLC。
        //（3）写入成功返回true，否则返回false。
        List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(1);
        String logStationNo = "XTJK";
        if(plcConfigInfo!=null){
            AtomicBoolean atomicBoolean = new AtomicBoolean(false);
            try {
                plcConfigInfo.forEach(objectMap -> {
                    //TODO 待修改确认
                    String ip = StringUtils.getStringValue(objectMap.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
                    int port = StringUtils.getIntegerValue(objectMap.get("plc_post")); //PLC端口，默认端口号
                    int slot = StringUtils.getIntegerValue(objectMap.get("sockets")); //PLC插槽
                    int rack = StringUtils.getIntegerValue(objectMap.get("rack")); //PLC插槽
                    int db = StringUtils.getIntegerValue(objectMap.get("s7_block")); //db块
                    int timeout = StringUtils.getIntegerValue(objectMap.get("timeout"));// PLC连接超时限制

                    String interface_en_name = StringUtils.getStringValue(objectMap.get("interface_en_name")); // 接口英文名称
                    String interface_zh_name = StringUtils.getStringValue(objectMap.get("interface_zh_name")); // 接口中文名称
                    int origin_address = StringUtils.getIntegerValue(objectMap.get("origin_address"));// 起始地址
                    int interface_type = StringUtils.getIntegerValue(objectMap.get("interface_type"));// 接口类型
                    if (interface_en_name.equals(interfaceName)){
                        switch (interface_en_name){
                            case "virtualPalletReady" :

                                VirtualPalletReady virtualPalletReady = JSON.parseObject(JSON.toJSONString(map),VirtualPalletReady.class);
                                serializer.store(virtualPalletReady,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "returnVirtualPalletReady" :
                                ReturnVirtualPalletReady returnVirtualPalletReady = JSON.parseObject(JSON.toJSONString(map),ReturnVirtualPalletReady.class);
                                serializer.store(returnVirtualPalletReady,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "virtualPalletStep" :
                                VirtualPalletStep virtualPalletStep = JSON.parseObject(JSON.toJSONString(map),VirtualPalletStep.class);
                                serializer.store(virtualPalletStep,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "returnVirtualPalletStep" :
                                ReturnVirtualPalletStep returnVirtualPalletStep = JSON.parseObject(JSON.toJSONString(map),ReturnVirtualPalletStep.class);
                                serializer.store(returnVirtualPalletStep,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "virtualSteelReady" :
                                VirtualSteelReady virtualSteelReady =JSON.parseObject(JSON.toJSONString(map),VirtualSteelReady.class);
                                serializer.store(virtualSteelReady,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "returnVirtualSteelReady" :
                                ReturnVirtualSteelReady returnVirtualSteelReady = JSON.parseObject(JSON.toJSONString(map),ReturnVirtualSteelReady.class);
                                serializer.store(returnVirtualSteelReady,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "virtualSteelSortComplete" :
                                VirtualSteelSortComplete virtualSteelSortComplete = JSON.parseObject(JSON.toJSONString(map),VirtualSteelSortComplete.class);
                                serializer.store(virtualSteelSortComplete,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "returnVirtualSteelSortComplete" :
                                ReturnVirtualSteelSortComplete returnVirtualSteelSortComplete = JSON.parseObject(JSON.toJSONString(map),ReturnVirtualSteelSortComplete.class);
                                serializer.store(returnVirtualSteelSortComplete,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "steelThickness" :
                                SteelThickness steelThickness = JSON.parseObject(JSON.toJSONString(map),SteelThickness.class);
                                serializer.store(steelThickness,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "stopOrRecover" :
                                StopOrRecover stopOrRecover = JSON.parseObject(JSON.toJSONString(map),StopOrRecover.class);
                                serializer.store(stopOrRecover,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "returnStopOrRecover" :
                                ReturnStopOrRecover returnStopOrRecover = JSON.parseObject(JSON.toJSONString(map),ReturnStopOrRecover.class);
                                serializer.store(returnStopOrRecover,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            case "plcStopOrRecover" :
                                PlcStopOrRecover plcStopOrRecover = JSON.parseObject(JSON.toJSONString(map),PlcStopOrRecover.class);
                                serializer.store(plcStopOrRecover,db,origin_address);
                                atomicBoolean.set(true);
                                break;

                            case "partDistance" :
                                PartDistance partDistance = JSON.parseObject(JSON.toJSONString(map),PartDistance.class);
                                serializer.store(partDistance,db,origin_address);
                                atomicBoolean.set(true);
                                break;
                            default:
                                atomicBoolean.set(false);
                                break;
                        }
                    }
                });
            } catch (Exception e) {
                atomicBoolean.set(false);
                Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
                keyMap.put("ERROR",e.getStackTrace());
                log.error(logService.formatMap("PLC写入PLC异常", logStationNo,"", keyMap));
            }
            return atomicBoolean.get();
        }else{
            Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
            keyMap.put("ERROR","系统未配置S7相关配置，请进入【plc参数】页面配置。");
            log.error(logService.formatMap("S7写入PLC异常", logStationNo,"", keyMap));
            return false;
        }
    }*/

    public boolean writeS7PLC(String interfaceName, Map<String, Object> map, String logStationNo) {
        String portUrl = "";
        try{
            List<Map<String, Object>> plcConfigInfos = plcConfigMainService.getPLCConfigInfo(1);
            Map<String, Object> plcConfigInfo = plcConfigInfos.get(0);
            portUrl = StringUtils.getStringValue(plcConfigInfo.get("plc_ip")); // 控制器的ADS地址
            boolean b = writeS7PLC_core(interfaceName, map, logStationNo);
            if(b){
                Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
                log.info(logService.formatMap("向PLC写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】数据成功", logStationNo,"", keyMap));
            }
            return b;
        }catch (Exception e){
            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            String msg = "PLC设备连接不通，connect timed out，设备IP为"+portUrl+"。请按以下步骤排查：（1）PLC设备是否已开机（2）PLC设备是否可以访问（3）分拣系统与PLC设备间网络信号是否稳定";
            keyFieldsMap.put("ERROR",msg);
            String url = plcConfigMainService.getParam("monitor_center_url");
            keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_PLC.replace("{plcType}","1"));
            log.error(logService.formatMap("向PLC写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】信息异常", logStationNo,
                    JSON.toJSONString(map), keyFieldsMap));
            return false;
        }
    }

    /**
     * S7 TCP 写入 PLC 非定时任务 写入是 需要自己创建连接
     * @param interfaceName 接口名
     * @param map 写入数据
     * @param logStationNo 一级工位编号
     * @return
     */
    private boolean writeS7PLC_core(String interfaceName, Map<String, Object> map, String logStationNo) throws Exception{

        final int interval = 500;// 查询间隔 ms
        final int repeat_time = 8;// 循环次数
        final int max_times = interval*repeat_time/1000;// 循环次数
        //获取系统代码
        String systemCode = stationService.getParam("sys_code");
        //（1）获取所有PLC相关数据。查询“PLC配置表”、“PLC数据接口配置表”中所有数据。
        //（2）遍历所有接口名称，读取PLC对应数据。如果入参接口名与当前接口英文名称相同,将入参Map转换成实体，写入到对应PLC。
        //（3）写入成功返回true，否则返回false。
        List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(1);
        if(plcConfigInfo!=null){
            AtomicBoolean atomicBoolean = new AtomicBoolean(false);

            plcConfigInfo.forEach(objectMap -> {

                //TODO 待修改确认
                String ip = StringUtils.getStringValue(objectMap.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
                int port = StringUtils.getIntegerValue(objectMap.get("plc_post")); //PLC端口，默认端口号
                int slot = StringUtils.getIntegerValue(objectMap.get("sockets")); //PLC插槽
                int rack = StringUtils.getIntegerValue(objectMap.get("rack")); //PLC插槽
                int db = StringUtils.getIntegerValue(objectMap.get("s7_block")); //db块
                int timeout = StringUtils.getIntegerValue(objectMap.get("timeout"));// PLC连接超时限制

                String interface_en_name = StringUtils.getStringValue(objectMap.get("interface_en_name")); // 接口英文名称
                String interface_zh_name = StringUtils.getStringValue(objectMap.get("interface_zh_name")); // 接口中文名称
                int origin_address = StringUtils.getIntegerValue(objectMap.get("origin_address"));// 起始地址
                int interface_type = StringUtils.getIntegerValue(objectMap.get("interface_type"));// 接口类型
                S7Connector connector  = PLCUtils.connect(ip,port,rack,slot,timeout);

                Map<String, Object> repeatLog = new HashMap<String,Object>();
                repeatLog.put("DETAIL","PLC超时未消费，"+repeat_time+"次尝试均写入失败，强制写入。最大等待消费时间为"+max_times+"秒");
                try {
                    S7Serializer serializer = S7SerializerFactory.buildSerializer(connector);
                    if (interface_en_name.equals(interfaceName)){
                        switch (interface_en_name){
                            case "virtualPalletReady" :
                                VirtualPalletReady dispenseVirtualPalletReady = serializer.dispense(VirtualPalletReady.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseVirtualPalletReady, SerializerFeature.WriteMapNullValue), null));
                                VirtualPalletReady virtualPalletReady = JSON.parseObject(JSON.toJSONString(map),VirtualPalletReady.class);
                                if (virtualPalletReady.status==0){
                                    serializer.store(virtualPalletReady,db,origin_address);
                                    atomicBoolean.set(true);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));

                                }else {
                                    if (dispenseVirtualPalletReady.status==0){
                                        serializer.store(virtualPalletReady,db,origin_address);
                                        atomicBoolean.set(true);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));

                                    }else {
                                        new Thread(() -> {
//
                                            try {
                                                S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                                S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                                for (int i=1;i<=repeat_time;i++) {
                                                    if (atomicBoolean.get()){
                                                        break;
                                                    }else {
                                                        try {
                                                            Thread.sleep(interval);
                                                        } catch (InterruptedException e) {
                                                            throw new RuntimeException(e);
                                                        }
                                                        VirtualPalletReady dispensedVirtualPalletReady = serializerTemp.dispense(VirtualPalletReady.class, db, origin_address);
                                                        log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedVirtualPalletReady, SerializerFeature.WriteMapNullValue), null));

                                                        if (dispensedVirtualPalletReady.status==0) {
                                                            serializerTemp.store(virtualPalletReady,db,origin_address);
                                                            atomicBoolean.set(true);
                                                            repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                            log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                        }
                                                    }
                                                }
                                                if (!atomicBoolean.get()){
                                                    serializerTemp.store(virtualPalletReady,db,origin_address);
                                                    atomicBoolean.set(true);
                                                    log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                }
                                            } catch (RuntimeException e) {
                                                throw new RuntimeException(e);
                                            }finally {
                                                PLCUtils.releaseConnection();
                                            }
                                        }).start();

                                    }
                                }

                                break;
                            case "returnVirtualPalletReady" :
                                ReturnVirtualPalletReady dispenseReturnVirtualPalletReady= serializer.dispense(ReturnVirtualPalletReady.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnVirtualPalletReady, SerializerFeature.WriteMapNullValue), null));
                                ReturnVirtualPalletReady returnVirtualPalletReady = JSON.parseObject(JSON.toJSONString(map),ReturnVirtualPalletReady.class);
                                LinkedHashMap<String, Object> key = new LinkedHashMap<>();
                                key.put("pallet_position_no",returnVirtualPalletReady.palletPositionNo);
                                if (returnVirtualPalletReady.status==0){
                                    serializer.store(returnVirtualPalletReady,db,origin_address);
                                    atomicBoolean.set(true);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), key));
                                }else {
                                    if (dispenseReturnVirtualPalletReady.status==0){
                                        serializer.store(returnVirtualPalletReady,db,origin_address);
                                        atomicBoolean.set(true);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), key));

                                    }else {
                                        new Thread(() -> {
                                            try {
                                                S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                                S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                                for (int i=1;i<=repeat_time;i++) {
                                                    if (atomicBoolean.get()){
                                                        break;
                                                    }else {
                                                        try {
                                                            Thread.sleep(interval);
                                                        } catch (InterruptedException e) {
                                                            throw new RuntimeException(e);
                                                        }
                                                        ReturnVirtualPalletReady dispensedReturnVirtualPalletReady= serializerTemp.dispense(ReturnVirtualPalletReady.class, db, origin_address);
                                                        log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedReturnVirtualPalletReady, SerializerFeature.WriteMapNullValue), key));
                                                        if (dispensedReturnVirtualPalletReady.status==0) {
                                                            serializerTemp.store(returnVirtualPalletReady,db,origin_address);
                                                            atomicBoolean.set(true);
                                                            repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                            repeatLog.put("pallet_position_no",returnVirtualPalletReady.palletPositionNo);
                                                            log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                            repeatLog.remove("pallet_position_nO");
                                                        }
                                                    }
                                                }
                                                if (!atomicBoolean.get()){
                                                    key.put("pallet_position_no",returnVirtualPalletReady.palletPositionNo);
                                                    serializerTemp.store(returnVirtualPalletReady,db,origin_address);
                                                    atomicBoolean.set(true);
                                                    log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    repeatLog.remove("pallet_position_nO");
                                                }
                                            } catch (RuntimeException e) {
                                                throw new RuntimeException(e);
                                            } finally {
                                                PLCUtils.releaseConnection();
                                            }
                                        }).start();

                                    }
                                }
                                break;
                            case "virtualPalletStep" :
                                VirtualPalletStep dispenseVirtualPalletStep= serializer.dispense(VirtualPalletStep.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseVirtualPalletStep, SerializerFeature.WriteMapNullValue), null));
                                VirtualPalletStep virtualPalletStep = JSON.parseObject(JSON.toJSONString(map),VirtualPalletStep.class);
                                if (virtualPalletStep.status==0){
                                    serializer.store(virtualPalletStep,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    if (dispenseVirtualPalletStep.status==0){
                                        serializer.store(virtualPalletStep,db,origin_address);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                        atomicBoolean.set(true);
                                    }else {
                                        new Thread(() -> {
                                            try {
                                                S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                                S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                                for (int i=1;i<=repeat_time;i++) {
                                                    if (atomicBoolean.get()){
                                                        break;
                                                    }else {
                                                        try {
                                                            Thread.sleep(interval);
                                                        } catch (InterruptedException e) {
                                                            throw new RuntimeException(e);
                                                        }
                                                        VirtualPalletStep dispensedVirtualPalletStep= serializerTemp.dispense(VirtualPalletStep.class, db, origin_address);
                                                        log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedVirtualPalletStep, SerializerFeature.WriteMapNullValue), null));
                                                        if (dispensedVirtualPalletStep.status==0) {
                                                            serializerTemp.store(virtualPalletStep,db,origin_address);
                                                            atomicBoolean.set(true);
                                                            repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                            log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                        }
                                                    }
                                                }
                                                if (!atomicBoolean.get()){
                                                    serializerTemp.store(virtualPalletStep,db,origin_address);
                                                    atomicBoolean.set(true);
                                                    log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                }
                                            } catch (RuntimeException e) {
                                                throw new RuntimeException(e);
                                            } finally {
                                                PLCUtils.releaseConnection();
                                            }
                                        }).start();

                                    }
                                }
                                break;
                            case "returnVirtualPalletStep" :
                                ReturnVirtualPalletStep dispenseReturnVirtualPalletStep= serializer.dispense(ReturnVirtualPalletStep.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnVirtualPalletStep, SerializerFeature.WriteMapNullValue), null));
                                ReturnVirtualPalletStep returnVirtualPalletStep = JSON.parseObject(JSON.toJSONString(map),ReturnVirtualPalletStep.class);
                                if (returnVirtualPalletStep.status==0){
                                    serializer.store(returnVirtualPalletStep,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    if (dispenseReturnVirtualPalletStep.status==0){
                                        serializer.store(returnVirtualPalletStep,db,origin_address);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                        atomicBoolean.set(true);
                                    }else {
                                        new Thread(() -> {
                                            try {
                                                S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                                S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                                for (int i=1;i<=repeat_time;i++) {
                                                    if (atomicBoolean.get()){
                                                        break;
                                                    }else {
                                                        try {
                                                            Thread.sleep(interval);
                                                        } catch (InterruptedException e) {
                                                            throw new RuntimeException(e);
                                                        }
                                                        ReturnVirtualPalletStep dispensedReturnVirtualPalletStep= serializerTemp.dispense(ReturnVirtualPalletStep.class, db, origin_address);
                                                        log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedReturnVirtualPalletStep, SerializerFeature.WriteMapNullValue), null));
                                                        if (dispensedReturnVirtualPalletStep.status==0) {
                                                            serializerTemp.store(returnVirtualPalletStep,db,origin_address);
                                                            atomicBoolean.set(true);
                                                            repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                            log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                        }
                                                    }
                                                }
                                                if (!atomicBoolean.get()){
                                                    serializerTemp.store(returnVirtualPalletStep,db,origin_address);
                                                    atomicBoolean.set(true);
                                                    log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                }
                                            } catch (RuntimeException e) {
                                                throw new RuntimeException(e);
                                            } finally {
                                                PLCUtils.releaseConnection();
                                            }

                                        }).start();
                                    }
                                }

                                break;
                            case "virtualSteelReady" :
                                VirtualSteelReady dispenseVirtualSteelReady= serializer.dispense(VirtualSteelReady.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseVirtualSteelReady, SerializerFeature.WriteMapNullValue), null));
                                VirtualSteelReady virtualSteelReady =JSON.parseObject(JSON.toJSONString(map),VirtualSteelReady.class);

                                LinkedHashMap<String, Object> virtualSteelReadykey = new LinkedHashMap<>();
                                virtualSteelReadykey.put("VIRTUAL_STEEL_NO",virtualSteelReady.sortBatchNo);
                                virtualSteelReadykey.put("station_no2",virtualSteelReady.stationNo);

                                if (dispenseVirtualSteelReady.status==0||virtualSteelReady.status==0){
                                    serializer.store(virtualSteelReady,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), virtualSteelReadykey));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {

                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    VirtualSteelReady dispensedVirtualSteelReady =serializerTemp.dispense(VirtualSteelReady.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedVirtualSteelReady, SerializerFeature.WriteMapNullValue), virtualSteelReadykey));
                                                    if (dispensedVirtualSteelReady.status==0) {
                                                        serializerTemp.store(virtualSteelReady,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("VIRTUAL_STEEL_NO",virtualSteelReady.sortBatchNo);
                                                        repeatLog.put("station_no2",virtualSteelReady.stationNo);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                        repeatLog.remove("VIRTUAL_STEEL_NO");
                                                        repeatLog.remove("station_no2");
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(virtualSteelReady,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }

                                    }).start();
                                }


                                break;
                            case "returnVirtualSteelReady" :
                                ReturnVirtualSteelReady dispenseReturnVirtualSteelReady= serializer.dispense(ReturnVirtualSteelReady.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnVirtualSteelReady, SerializerFeature.WriteMapNullValue), null));
                                ReturnVirtualSteelReady returnVirtualSteelReady = JSON.parseObject(JSON.toJSONString(map),ReturnVirtualSteelReady.class);

                                LinkedHashMap<String, Object> returnVirtualSteelReadyKey = new LinkedHashMap<>();
                                returnVirtualSteelReadyKey.put("station_no2",returnVirtualSteelReady.stationNo);
                                returnVirtualSteelReadyKey.put("VIRTUAL_STEEL_NO",returnVirtualSteelReady.sortBatchNo);


                                if (dispenseReturnVirtualSteelReady.status==0||returnVirtualSteelReady.status==0){
                                    serializer.store(returnVirtualSteelReady,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), returnVirtualSteelReadyKey));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ReturnVirtualSteelReady dispensedReturnVirtualSteelReady= serializerTemp.dispense(ReturnVirtualSteelReady.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedReturnVirtualSteelReady, SerializerFeature.WriteMapNullValue), returnVirtualSteelReadyKey));
                                                    if (dispensedReturnVirtualSteelReady.status==0) {
                                                        serializerTemp.store(returnVirtualSteelReady,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        repeatLog.put("station_no2",returnVirtualSteelReady.stationNo);
                                                        repeatLog.put("VIRTUAL_STEEL_NO",returnVirtualSteelReady.sortBatchNo);
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                        repeatLog.remove("station_no2");
                                                        repeatLog.remove("VIRTUAL_STEEL_NO");
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(returnVirtualSteelReady,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();

                                }

                                break;
                            case "virtualSteelSortComplete" :
                                VirtualSteelSortComplete dispenseVirtualSteelSortComplete= serializer.dispense(VirtualSteelSortComplete.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseVirtualSteelSortComplete, SerializerFeature.WriteMapNullValue), null));
                                VirtualSteelSortComplete virtualSteelSortComplete = JSON.parseObject(JSON.toJSONString(map),VirtualSteelSortComplete.class);

                                LinkedHashMap<String, Object> VirtualSteelSortCompleteKey = new LinkedHashMap<>();
                                VirtualSteelSortCompleteKey.put("station_no2",virtualSteelSortComplete.stationNo);
                                VirtualSteelSortCompleteKey.put("VIRTUAL_STEEL_NO",virtualSteelSortComplete.sortBatchNo);


                                if (dispenseVirtualSteelSortComplete.status==0||virtualSteelSortComplete.status==0){
                                    serializer.store(virtualSteelSortComplete,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), VirtualSteelSortCompleteKey));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    VirtualSteelSortComplete dispensedVirtualSteelSortComplete= serializerTemp.dispense(VirtualSteelSortComplete.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedVirtualSteelSortComplete, SerializerFeature.WriteMapNullValue), VirtualSteelSortCompleteKey));
                                                    if (dispensedVirtualSteelSortComplete.status==0) {
                                                        serializerTemp.store(virtualSteelSortComplete,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        repeatLog.put("station_no2",virtualSteelSortComplete.stationNo);
                                                        repeatLog.put("VIRTUAL_STEEL_NO",virtualSteelSortComplete.sortBatchNo);
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                        repeatLog.remove("station_no2");
                                                        repeatLog.remove("VIRTUAL_STEEL_NO");
                                                    }
                                                }
                                            }

                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(virtualSteelSortComplete,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();

                                }
                                break;
                            case "returnVirtualSteelSortComplete" :
                                ReturnVirtualSteelSortComplete dispenseReturnVirtualSteelSortComplete= serializer.dispense(ReturnVirtualSteelSortComplete.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnVirtualSteelSortComplete, SerializerFeature.WriteMapNullValue), null));
                                ReturnVirtualSteelSortComplete returnVirtualSteelSortComplete = JSON.parseObject(JSON.toJSONString(map),ReturnVirtualSteelSortComplete.class);

                                LinkedHashMap<String, Object> returnVirtualSteelSortCompleteKey = new LinkedHashMap<>();
                                returnVirtualSteelSortCompleteKey.put("station_no2",returnVirtualSteelSortComplete.stationNo);
                                returnVirtualSteelSortCompleteKey.put("VIRTUAL_STEEL_NO",returnVirtualSteelSortComplete.sortBatchNo);

                                if (dispenseReturnVirtualSteelSortComplete.status==0||returnVirtualSteelSortComplete.status==0){
                                    serializer.store(returnVirtualSteelSortComplete,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), returnVirtualSteelSortCompleteKey));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ReturnVirtualSteelSortComplete dispensedReturnVirtualSteelSortComplete= serializerTemp.dispense(ReturnVirtualSteelSortComplete.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedReturnVirtualSteelSortComplete, SerializerFeature.WriteMapNullValue), returnVirtualSteelSortCompleteKey));
                                                    if (dispensedReturnVirtualSteelSortComplete.status==0) {
                                                        serializerTemp.store(returnVirtualSteelSortComplete,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");



                                                        repeatLog.put("station_no2",returnVirtualSteelSortComplete.stationNo);
                                                        repeatLog.put("VIRTUAL_STEEL_NO",returnVirtualSteelSortComplete.sortBatchNo);
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                        repeatLog.remove("station_no2");
                                                        repeatLog.remove("VIRTUAL_STEEL_NO");


                                                    }
                                                }
                                            }

                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(returnVirtualSteelSortComplete,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();

                                }
                                break;
                            case "steelThickness" :
                                SteelThickness dispenseSteelThickness= serializer.dispense(SteelThickness.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseSteelThickness, SerializerFeature.WriteMapNullValue), null));
                                SteelThickness steelThickness = JSON.parseObject(JSON.toJSONString(map),SteelThickness.class);

                                Station station2 = receiveTaskService.getStationByNo(steelThickness.stationNo);
                                LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
                                List<Tasks> byStationNoAndStatuss = receiveTaskService.findAll("from Tasks where station_no='"+steelThickness.stationNo+"' and (task_status =-1 or task_status =1)");//可能会有多条数据但是只取其中一条，只有子任务编号不一致
                                logMap.put("STATION_NO2",station2.getStationNo() + ", " + station2.getStationShortName());
                                if (null!=byStationNoAndStatuss && byStationNoAndStatuss.size()>0){
                                    logMap.put("TASK_NO",byStationNoAndStatuss.get(0).getTask_no());
                                    logMap.put("CASING_MODEL",byStationNoAndStatuss.get(0).getCasing_model());
                                }

                                logMap.put("DETAIL","厚度["+steelThickness.thickness+"]mm 材质["+steelThickness.steelMaterial+"]");

                                if (dispenseSteelThickness.status==0||steelThickness.status==0){
                                    serializer.store(steelThickness,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), logMap));
                                    atomicBoolean.set(true);
                                }else {

                                    new Thread(() -> {

                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    SteelThickness dispensedSteelThickness= serializerTemp.dispense(SteelThickness.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedSteelThickness, SerializerFeature.WriteMapNullValue), null));
                                                    if (dispensedSteelThickness.status==0) {
                                                        serializerTemp.store(steelThickness,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(steelThickness,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            case "stopOrRecover" :
                                StopOrRecover dispenseStopOrRecovers= serializer.dispense(StopOrRecover.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseStopOrRecovers, SerializerFeature.WriteMapNullValue), null));
                                StopOrRecover stopOrRecover = JSON.parseObject(JSON.toJSONString(map),StopOrRecover.class);
                                if (dispenseStopOrRecovers.status==0||stopOrRecover.status==0){
                                    serializer.store(stopOrRecover,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    StopOrRecover dispensedStopOrRecover= serializerTemp.dispense(StopOrRecover.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedStopOrRecover, SerializerFeature.WriteMapNullValue), null));
                                                    if (dispensedStopOrRecover.status==0) {
                                                        serializerTemp.store(stopOrRecover,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }

                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(stopOrRecover,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();

                                }
                                break;
                            case "returnStopOrRecover" :
                                ReturnStopOrRecover dispenseReturnStopOrRecover= serializer.dispense(ReturnStopOrRecover.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnStopOrRecover, SerializerFeature.WriteMapNullValue), null));
                                ReturnStopOrRecover returnStopOrRecover = JSON.parseObject(JSON.toJSONString(map),ReturnStopOrRecover.class);
                                if (dispenseReturnStopOrRecover.status==0||returnStopOrRecover.status==0){
                                    serializer.store(returnStopOrRecover,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {

                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ReturnStopOrRecover dispensedReturnStopOrRecover= serializerTemp.dispense(ReturnStopOrRecover.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedReturnStopOrRecover, SerializerFeature.WriteMapNullValue), null));
                                                    if (dispensedReturnStopOrRecover.status==0) {
                                                        serializerTemp.store(returnStopOrRecover,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(returnStopOrRecover,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();

                                }
                                break;
                            case "plcStopOrRecover" :

                                PlcStopOrRecover dispensePlcStopOrRecover= serializer.dispense(PlcStopOrRecover.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispensePlcStopOrRecover, SerializerFeature.WriteMapNullValue), null));
                                PlcStopOrRecover plcStopOrRecover = JSON.parseObject(JSON.toJSONString(map),PlcStopOrRecover.class);

                                Map<String,Object> keyFieldsMap = new LinkedHashMap<>();
                                String stopOrRecoverName = dictionaryService.replace("stopOrRecover", plcStopOrRecover.stopOrRecover + "");
                                String scopeStr = dictionaryService.replace("scope", plcStopOrRecover.scope + "");
                                keyFieldsMap.put("status",dispensePlcStopOrRecover.status);
                                keyFieldsMap.put("STOPORRECOVER",plcStopOrRecover.stopOrRecover+"_"+stopOrRecoverName);
                                keyFieldsMap.put("scope",plcStopOrRecover.scope+"_"+scopeStr);
                                keyFieldsMap.put("DETAIL","总线PLC向分拣小中控PLC子模块发送停线或恢复信号，例如当砂光机出现故障时");
                                if (dispensePlcStopOrRecover.status==0||plcStopOrRecover.status==0){
                                    serializer.store(plcStopOrRecover,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    PlcStopOrRecover dispensedPlcStopOrRecover= serializerTemp.dispense(PlcStopOrRecover.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedPlcStopOrRecover, SerializerFeature.WriteMapNullValue), null));
                                                    if (dispensedPlcStopOrRecover.status==0) {
                                                        serializerTemp.store(plcStopOrRecover,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(plcStopOrRecover,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();

                                }
                                break;
                            case "partDistance" :
                                PartDistance dispensePartDistance= serializer.dispense(PartDistance.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispensePartDistance, SerializerFeature.WriteMapNullValue), null));
                                PartDistance partDistance = JSON.parseObject(JSON.toJSONString(map),PartDistance.class);
                                if (dispensePartDistance.status==0||partDistance.status==0){
                                    serializer.store(partDistance,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    PartDistance dispensedPartDistance= serializerTemp.dispense(PartDistance.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dispensedPartDistance, SerializerFeature.WriteMapNullValue), null));
                                                    if (dispensedPartDistance.status==0) {
                                                        serializerTemp.store(partDistance,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(partDistance,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();

                                }
                                break;
                            case "smallPartRealPalletReady" :
                                SmallPartRealPalletReady dispenseSmallPartRealPalletReady= serializer.dispense(SmallPartRealPalletReady.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseSmallPartRealPalletReady, SerializerFeature.WriteMapNullValue), null));
                                SmallPartRealPalletReady smallPartRealPalletReady = JSON.parseObject(JSON.toJSONString(map),SmallPartRealPalletReady.class);
                                if (dispenseSmallPartRealPalletReady.status==0||smallPartRealPalletReady.status==0){
                                    serializer.store(smallPartRealPalletReady,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    SmallPartRealPalletReady dataTemp= serializerTemp.dispense(SmallPartRealPalletReady.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(smallPartRealPalletReady,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(smallPartRealPalletReady,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            case "bigPartRealPalletReady" :
                                BigPartRealPalletReady dispenseBigPartRealPalletReady= serializer.dispense(BigPartRealPalletReady.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseBigPartRealPalletReady, SerializerFeature.WriteMapNullValue), null));
                                BigPartRealPalletReady bigPartRealPalletReady = JSON.parseObject(JSON.toJSONString(map),BigPartRealPalletReady.class);
                                if (dispenseBigPartRealPalletReady.status==0||bigPartRealPalletReady.status==0){
                                    serializer.store(bigPartRealPalletReady,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    BigPartRealPalletReady dataTemp= serializerTemp.dispense(BigPartRealPalletReady.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(bigPartRealPalletReady,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(bigPartRealPalletReady,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            case "palletReady" :
                                PalletReady dispensePalletReady= serializer.dispense(PalletReady.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispensePalletReady, SerializerFeature.WriteMapNullValue), null));
                                PalletReady palletReady = JSON.parseObject(JSON.toJSONString(map),PalletReady.class);
                                if ("njdaquanfj".equals(systemCode)){
                                    palletReady.palletPositionNo ="-";
                                    palletReady.ccsPalletNo ="-";

                                }
                                if (dispensePalletReady.status==0||palletReady.status==0){
                                    serializer.store(palletReady,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(palletReady, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    PalletReady dataTemp= serializerTemp.dispense(PalletReady.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(palletReady,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(palletReady, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(palletReady,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(palletReady, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        } catch (RuntimeException e) {
                                            throw new RuntimeException(e);
                                        } finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            //startSortTask
                            case "startSortTask" :
                                StartSortTaskS7 dispenseStartSortTaskS7= serializer.dispense(StartSortTaskS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseStartSortTaskS7, SerializerFeature.WriteMapNullValue), null));
                                StartSortTaskS7 startSortTaskS7 = JSON.parseObject(JSON.toJSONString(map),StartSortTaskS7.class);

                                if ("njdaquanfj".equals(systemCode)){
                                    startSortTaskS7.casingModel="-";
                                    startSortTaskS7.taskNo="-";
                                    startSortTaskS7.stationNo2="-";
                                }

                                if (startSortTaskS7.status==0||dispenseStartSortTaskS7.status==0){
                                    serializer.store(startSortTaskS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(startSortTaskS7, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    StartSortTaskS7 dataTemp= serializerTemp.dispense(StartSortTaskS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(startSortTaskS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(startSortTaskS7, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(startSortTaskS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(startSortTaskS7, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            //returnStartSortTask
                            case "returnStartSortTask" :
                                ReturnStartSortTaskS7  dispenseReturnStartSortTaskS7= serializer.dispense(ReturnStartSortTaskS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnStartSortTaskS7, SerializerFeature.WriteMapNullValue), null));
                                ReturnStartSortTaskS7 returnStartSortTaskS7 = JSON.parseObject(JSON.toJSONString(map),ReturnStartSortTaskS7.class);
                                if (returnStartSortTaskS7.status==0||dispenseReturnStartSortTaskS7.status==0){
                                    serializer.store(returnStartSortTaskS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ReturnStartSortTaskS7 dataTemp= serializerTemp.dispense(ReturnStartSortTaskS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(returnStartSortTaskS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(returnStartSortTaskS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            //completeSorting
                            case "completeSorting" :
                                CompleteSortingS7  dispenseCompleteSortingS7= serializer.dispense(CompleteSortingS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseCompleteSortingS7, SerializerFeature.WriteMapNullValue), null));
                                CompleteSortingS7 completeSortingS7 = JSON.parseObject(JSON.toJSONString(map),CompleteSortingS7.class);
                                if (completeSortingS7.status==0||dispenseCompleteSortingS7.status==0){
                                    serializer.store(completeSortingS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    CompleteSortingS7 dataTemp= serializerTemp.dispense(CompleteSortingS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(completeSortingS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(completeSortingS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            //returnPalletReady
                            case "returnPalletReady" :
                                ReturnPalletReadyS7  dispenseReturnPalletReadyS7= serializer.dispense(ReturnPalletReadyS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnPalletReadyS7, SerializerFeature.WriteMapNullValue), null));
                                ReturnPalletReadyS7 returnPalletReadyS7 = JSON.parseObject(JSON.toJSONString(map),ReturnPalletReadyS7.class);



                                if (returnPalletReadyS7.status==0||dispenseReturnPalletReadyS7.status==0){
                                    serializer.store(returnPalletReadyS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ReturnPalletReadyS7 dataTemp= serializerTemp.dispense(ReturnPalletReadyS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(returnPalletReadyS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(returnPalletReadyS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }

                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }

                                    }).start();
                                }
                                break;
                            //changePallet
                            case "changePallet" :
                                ChangePalletS7 dispenseChangePalletS7 = serializer.dispense(ChangePalletS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseChangePalletS7, SerializerFeature.WriteMapNullValue), null));
                                ChangePalletS7 changePalletS7 = JSON.parseObject(JSON.toJSONString(map),ChangePalletS7.class);
                                if (changePalletS7.status==0||dispenseChangePalletS7.status==0){
//                                    serializer.store(changePalletS7,db,origin_address);
                                    changePalletToPLCService.writeChangePallet(connector,serializer,changePalletS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ChangePalletS7 dataTemp= serializerTemp.dispense(ChangePalletS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
//                                                        serializerTemp.store(changePalletS7,db,origin_address);
                                                        changePalletToPLCService.writeChangePallet(connector,serializer,changePalletS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
//                                                serializerTemp.store(changePalletS7,db,origin_address);
                                                changePalletToPLCService.writeChangePallet(connector,serializer,changePalletS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }

                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            case "returnChangePallet" :
                                ReturnChangePalletS7 dispenseReturnChangePalletS7 = serializer.dispense(ReturnChangePalletS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnChangePalletS7, SerializerFeature.WriteMapNullValue), null));
                                ReturnChangePalletS7 returnChangePalletS7 = JSON.parseObject(JSON.toJSONString(map),ReturnChangePalletS7.class);
                                if ("njdaquanfj".equals(systemCode)){
                                    returnChangePalletS7.palletPositionNo = "-";
                                    returnChangePalletS7.ccsPalletNo = "-";

                                }
                                if (returnChangePalletS7.status==0||dispenseReturnChangePalletS7.status==0){
                                    serializer.store(returnChangePalletS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(returnChangePalletS7, SerializerFeature.WriteMapNullValue), null));
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ReturnChangePalletS7 dataTemp= serializerTemp.dispense(ReturnChangePalletS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(returnChangePalletS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(returnChangePalletS7, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(returnChangePalletS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(returnChangePalletS7, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }

                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            //forceFinishStationSorting
                            case "forceFinishStationSorting" :
                                ForceFinishSortingS7 dispenseForceFinishSortingS7= serializer.dispense(ForceFinishSortingS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseForceFinishSortingS7, SerializerFeature.WriteMapNullValue), null));
                                ForceFinishSortingS7 forceFinishSortingS7 = JSON.parseObject(JSON.toJSONString(map),ForceFinishSortingS7.class);
                                if (forceFinishSortingS7.status==0||dispenseForceFinishSortingS7.status==0){
                                    serializer.store(forceFinishSortingS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ForceFinishSortingS7 dataTemp= serializerTemp.dispense(ForceFinishSortingS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(forceFinishSortingS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(forceFinishSortingS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            //returnForceFinishStationSorting
                            case "returnForceFinishStationSorting" :
                                ReturnForceFinishSortingS7  dispenseReturnForceFinishSortingS7= serializer.dispense(ReturnForceFinishSortingS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnForceFinishSortingS7, SerializerFeature.WriteMapNullValue), null));
                                ReturnForceFinishSortingS7 returnForceFinishSortingS7 = JSON.parseObject(JSON.toJSONString(map),ReturnForceFinishSortingS7.class);
                                if (returnForceFinishSortingS7.status==0||dispenseReturnForceFinishSortingS7.status==0){
                                    serializer.store(returnForceFinishSortingS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ReturnForceFinishSortingS7 dataTemp= serializerTemp.dispense(ReturnForceFinishSortingS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(returnForceFinishSortingS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(returnForceFinishSortingS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            //palletChangeRequest
                            case "palletChangeRequest" :
                                PalletChangeRequestS7 dispensePalletToBeChangedS7= serializer.dispense(PalletChangeRequestS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispensePalletToBeChangedS7, SerializerFeature.WriteMapNullValue), null));
                                PalletChangeRequestS7 palletToBeChangedS7 = JSON.parseObject(JSON.toJSONString(map), PalletChangeRequestS7.class);
                                if (palletToBeChangedS7.status==0||dispensePalletToBeChangedS7.status==0){
                                    serializer.store(palletToBeChangedS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】复位数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                    atomicBoolean.set(true);
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    PalletChangeRequestS7 dataTemp= serializerTemp.dispense(PalletChangeRequestS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(palletToBeChangedS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(palletToBeChangedS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;
                            //returnPalletChangeRequest
                            case "returnPalletChangeRequest" :
                                ReturnPalletChangeRequestS7 dispenseReturnPalletToBeChangedS7= serializer.dispense(ReturnPalletChangeRequestS7.class, db, origin_address);
                                log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据", logStationNo, JSON.toJSONString(dispenseReturnPalletToBeChangedS7, SerializerFeature.WriteMapNullValue), null));
                                ReturnPalletChangeRequestS7 returnPalletToBeChangedS7 = JSON.parseObject(JSON.toJSONString(map), ReturnPalletChangeRequestS7.class);
                                if (returnPalletToBeChangedS7.status==0||dispenseReturnPalletToBeChangedS7.status==0){
                                    serializer.store(returnPalletToBeChangedS7,db,origin_address);
                                    log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), null));
                                }else {
                                    new Thread(() -> {
                                        try {
                                            S7Connector connectorTemp  = PLCUtils.connect(ip,port,rack,slot,timeout);
                                            S7Serializer serializerTemp = S7SerializerFactory.buildSerializer(connectorTemp);
                                            for (int i=1;i<=repeat_time;i++) {
                                                if (atomicBoolean.get()){
                                                    break;
                                                }else {
                                                    try {
                                                        Thread.sleep(interval);
                                                    } catch (InterruptedException e) {
                                                        throw new RuntimeException(e);
                                                    }
                                                    ReturnPalletChangeRequestS7 dataTemp= serializerTemp.dispense(ReturnPalletChangeRequestS7.class, db, origin_address);
                                                    log.debug(logService.formatMap("从PLC成功获取【"+interface_zh_name+"】状态数据 当前尝试次数："+i, logStationNo, JSON.toJSONString(dataTemp, SerializerFeature.WriteMapNullValue), null));
                                                    if (dataTemp.status==0) {
                                                        serializerTemp.store(returnPalletToBeChangedS7,db,origin_address);
                                                        atomicBoolean.set(true);
                                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】数据", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                                    }
                                                }
                                            }
                                            if (!atomicBoolean.get()){
                                                serializerTemp.store(returnPalletToBeChangedS7,db,origin_address);
                                                atomicBoolean.set(true);
                                                log.info(logService.formatMap("向PLC强制写入【"+interface_zh_name+"】数据成功", logStationNo, JSON.toJSONString(map, SerializerFeature.WriteMapNullValue), repeatLog));
                                            }
                                        }catch (Exception e){
                                            throw new RuntimeException(e);
                                        }finally {
                                            PLCUtils.releaseConnection();
                                        }
                                    }).start();
                                }
                                break;


                            default:
                                atomicBoolean.set(false);
                                break;

                        }
                    }}
                catch (Exception e) {
                    atomicBoolean.set(false);
                    throw e;
                }finally {
                    PLCUtils.releaseConnection();
                }

            });

            return atomicBoolean.get();
        }else{
            Map<String, Object> keyMap = new LinkedHashMap<String, Object>();
            keyMap.put("ERROR","系统未配置S7相关配置，请进入【plc参数】页面配置。");
            log.error(logService.formatMap("S7写入PLC异常", logStationNo,"", keyMap));
            return false;
        }
    }
    /**
     * modbus 写入PLC
     * @param interfaceName
     * @param dataMap map中的value必须是String类型或者按要求的数字类型
     * @param log_station 记录日志所用工位编号
     */
    public void writeModbusPLC(String interfaceName,Map<String, Object> dataMap,String log_station) throws ModbusInitException, ErrorResponseException, ModbusTransportException {

        List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(3);

        if (plcConfigInfo!=null&&!plcConfigInfo.isEmpty()){
            String interface_zh_name = "" ;
            for (Map<String,Object> map:plcConfigInfo){
                Object interface_en_name = map.get("interface_en_name");
                if (interfaceName.equals(interface_en_name)) {
                    interface_zh_name = map.get("interface_zh_name").toString();
                    break;
                }
            }

            log.debug(logService.formatMap("向PLC写入【"+interface_zh_name+"】信息开始", log_station,
                    JSON.toJSONString(dataMap), null));

            for (Map<String,Object> map:plcConfigInfo){
                Object interface_en_name = map.get("interface_en_name");
                if (interfaceName.equals(interface_en_name)) {
                    String ip = StringUtils.getStringValue(map.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
                    Integer port = StringUtils.getIntegerValue(map.get("plc_post")); //PLC端口，默认端口号
                    Integer slaveId = StringUtils.getIntegerValue(map.get("s7_block")); //db块/slaveID
                    Integer range = StringUtils.getIntegerValue(map.get("reg_numbers")); //寄存器数量
                    Integer offset = StringUtils.getIntegerValue(map.get("origin_address"));// 起始地址
                    Integer data_type = StringUtils.getIntegerValue(map.get("data_type"));// 1:双字节带符号整数，2：四字节带符号整数，3：八字节带符号整数，4：字符串
                    String description = StringUtils.getStringValue(map.get("description"));
                    ModbusMaster master = ModbusUtils.getMaster(ip, port);
                    dataMap.put("configData",map);
                    for (String key:dataMap.keySet()){
                        Object value = dataMap.get(key);
                        if (!key.equals("status")){
                            if (key.equals(description)){

                                Number number = null;
                                switch (data_type){
                                    case 1:
                                        ModbusUtils.writeHoldingRegister(master,slaveId,offset,(Number)value, DataType.TWO_BYTE_INT_SIGNED);
                                        number = ModbusUtils.readHoldingRegister(slaveId, offset, DataType.TWO_BYTE_INT_SIGNED, master,false);
                                        LinkedHashMap<String, Object> keyMap1 = new LinkedHashMap<>();
                                        keyMap1.put(key,number.intValue());
                                        replaceLogKey(keyMap1);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】", log_station,
                                                JSON.toJSONString(dataMap), keyMap1));
                                        break;
                                    case 2:
                                        ModbusUtils.writeHoldingRegister(master,slaveId,offset,(Number)value, DataType.FOUR_BYTE_INT_SIGNED);
                                        number = ModbusUtils.readHoldingRegister(slaveId, offset,  DataType.FOUR_BYTE_INT_SIGNED, master,false);
                                        LinkedHashMap<String, Object> keyMap2 = new LinkedHashMap<>();
                                        keyMap2.put(key,number.intValue());
                                        replaceLogKey(keyMap2);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】", log_station,
                                                JSON.toJSONString(dataMap), keyMap2));
                                        break;
                                    case 3:
                                        ModbusUtils.writeHoldingRegister(master,slaveId,offset,(Number)value, DataType.EIGHT_BYTE_INT_SIGNED);
                                        number = ModbusUtils.readHoldingRegister(slaveId, offset,  DataType.EIGHT_BYTE_INT_SIGNED, master,false);
                                        LinkedHashMap<String, Object> keyMap3 = new LinkedHashMap<>();
                                        keyMap3.put(key,number.intValue());
                                        replaceLogKey(keyMap3);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】", log_station,
                                                JSON.toJSONString(dataMap)), keyMap3);
                                        break;
                                    case 4:
                                        String stringValue = StringUtils.getStringValue(value);
                                        ModbusUtils.writeStringRegisters(master,slaveId,offset,stringValue,StandardCharsets.UTF_8);
                                        String stringRegisters = ModbusUtils.readStringRegisters(master, slaveId, offset, range, StandardCharsets.UTF_8,false);
                                        LinkedHashMap<String, Object> keyMap4 = new LinkedHashMap<>();
                                        keyMap4.put(key,stringRegisters);
                                        replaceLogKey(keyMap4);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】", log_station,
                                                JSON.toJSONString(dataMap), keyMap4));
                                        break;
                                    default:
                                        //TODO 记录日志
                                        log.error(logService.formatMap("向PLC写入【"+interface_zh_name+"】;"+key+":"+value+"失败，无法写入类型"+data_type, log_station,
                                                JSON.toJSONString(dataMap), null));
                                        break;
                                }
                                // 写物料型号摞列表
                                if (description.equals("modelPileLength")) {//&&key.equals("modelPiles")
                                    List<Map<String, Object>> modelPiles = (List<Map<String, Object>>) dataMap.get("modelPiles");
                                    int pileCount = modelPiles.size();
                                    // 遍历每个摞，写入数据
                                    for (int i = 0; i < pileCount; i++) {
                                        Map<String, Object> pile = modelPiles.get(i);

                                        // 计算当前摞的起始地址
                                        // 第一摞起始地址是  物料型号摞列表长度+1(offset+1)    i是第几摞    25是每摞的长度
                                        int baseAddress = offset+1 + i * 25;

                                        // 写型号 (20个寄存器)
                                        String model = StringUtils.getStringValue(pile.get("modelPilePartModel"));
                                        ModbusUtils.writeStringRegisters(master, slaveId, baseAddress, model, StandardCharsets.UTF_8);
                                        String readModel = ModbusUtils.readStringRegisters(master, slaveId, baseAddress, 20, StandardCharsets.UTF_8, false);

                                        // 写数量 (1个寄存器，地址: baseAddress + 20)
                                        Integer qty = StringUtils.getIntegerValue(pile.get("modelPileQty"));
                                        ModbusUtils.writeHoldingRegister(master, slaveId, baseAddress + 20, qty, DataType.TWO_BYTE_INT_SIGNED);
                                        Number readQty = ModbusUtils.readHoldingRegister(slaveId, baseAddress + 20, DataType.TWO_BYTE_INT_SIGNED, master, false);

                                        // 写X坐标 (1个寄存器，地址: baseAddress + 21)
                                        Integer x = StringUtils.getIntegerValue(pile.get("modelPileX"));
                                        ModbusUtils.writeHoldingRegister(master, slaveId, baseAddress + 21, x, DataType.TWO_BYTE_INT_SIGNED);
                                        Number readX = ModbusUtils.readHoldingRegister(slaveId, baseAddress + 21, DataType.TWO_BYTE_INT_SIGNED, master, false);

                                        // 写Y坐标 (1个寄存器，地址: baseAddress + 22)
                                        Integer y = StringUtils.getIntegerValue(pile.get("modelPileY"));
                                        ModbusUtils.writeHoldingRegister(master, slaveId, baseAddress + 22, y, DataType.TWO_BYTE_INT_SIGNED);
                                        Number readY = ModbusUtils.readHoldingRegister(slaveId, baseAddress + 22, DataType.TWO_BYTE_INT_SIGNED, master, false);

                                        // 写角度 (1个寄存器，地址: baseAddress + 23)
                                        Integer r = StringUtils.getIntegerValue(pile.get("modelPileR"));
                                        ModbusUtils.writeHoldingRegister(master, slaveId, baseAddress + 23, r, DataType.TWO_BYTE_INT_SIGNED);
                                        Number readR = ModbusUtils.readHoldingRegister(slaveId, baseAddress + 23, DataType.TWO_BYTE_INT_SIGNED, master, false);

                                        // 写高度 (1个寄存器，地址: baseAddress + 24)
                                        Integer h = StringUtils.getIntegerValue(pile.get("modelPileH"));
                                        ModbusUtils.writeHoldingRegister(master, slaveId, baseAddress + 24, h, DataType.TWO_BYTE_INT_SIGNED);
                                        Number readH = ModbusUtils.readHoldingRegister(slaveId, baseAddress + 24, DataType.TWO_BYTE_INT_SIGNED, master, false);

                                        // 记录日志
                                        LinkedHashMap<String, Object> logFieldMap = new LinkedHashMap<>();
                                        logFieldMap.put("PART_MODEL", model);
                                        logFieldMap.put("DETAIL", "工件型号["+model+"],数量["+qty+"],X坐标["+x+"],Y坐标["+y+"],角度["+r+"],高度["+h+"]");
                                        log.debug(logService.formatMap("向PLC成功写入【" + interface_zh_name + "】第" + (i + 1) + "摞数据",
                                                log_station, JSON.toJSONString(pile), logFieldMap));
                                    }
                                }
                            }
                        }

                    }
                    //最后写状态
                    for (String key:dataMap.keySet()){
                        Object value = dataMap.get(key);
                        if (key.equals("status")){
                            if (key.equals(description)){
                                Number number = null;
                                switch (data_type){
                                    case 1:
                                        ModbusUtils.writeHoldingRegister(master,slaveId,offset,(Number)value, DataType.TWO_BYTE_INT_SIGNED);
                                        number = ModbusUtils.readHoldingRegister(slaveId, offset, DataType.TWO_BYTE_INT_SIGNED, master,false);
                                        LinkedHashMap<String, Object> keyMap1 = new LinkedHashMap<>();
                                        keyMap1.put(key,number.intValue());
                                        replaceLogKey(keyMap1);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】", log_station,
                                                JSON.toJSONString(dataMap), keyMap1));
                                        break;
                                    case 2:
                                        ModbusUtils.writeHoldingRegister(master,slaveId,offset,(Number)value, DataType.FOUR_BYTE_INT_SIGNED);
                                        number = ModbusUtils.readHoldingRegister(slaveId, offset,  DataType.FOUR_BYTE_INT_SIGNED, master,false);
                                        LinkedHashMap<String, Object> keyMap2 = new LinkedHashMap<>();
                                        keyMap2.put(key,number.intValue());
                                        replaceLogKey(keyMap2);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】", log_station,
                                                JSON.toJSONString(dataMap), keyMap2));
                                        break;
                                    case 3:
                                        ModbusUtils.writeHoldingRegister(master,slaveId,offset,(Number)value, DataType.EIGHT_BYTE_INT_SIGNED);
                                        number = ModbusUtils.readHoldingRegister(slaveId, offset,  DataType.EIGHT_BYTE_INT_SIGNED, master,false);
                                        LinkedHashMap<String, Object> keyMap3 = new LinkedHashMap<>();
                                        keyMap3.put(key,number.intValue());
                                        replaceLogKey(keyMap3);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】", log_station,
                                                JSON.toJSONString(dataMap), keyMap3));
                                        break;
                                    case 4:
                                        String stringValue = StringUtils.getStringValue(value);
                                        ModbusUtils.writeStringRegisters(master,slaveId,offset,stringValue,StandardCharsets.UTF_8);
                                        String stringRegisters = ModbusUtils.readStringRegisters(master, slaveId, offset, range, StandardCharsets.UTF_8,false);
                                        LinkedHashMap<String, Object> keyMap4 = new LinkedHashMap<>();
                                        keyMap4.put(key,stringRegisters);
                                        replaceLogKey(keyMap4);
                                        log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】", log_station,
                                                JSON.toJSONString(dataMap), keyMap4));
                                        break;
                                    default:
                                        //TODO 记录日志
                                        log.error(logService.formatMap("向PLC写入【"+interface_zh_name+"】;"+key+":"+value+"失败，无法写入类型"+data_type, log_station,
                                                JSON.toJSONString(dataMap), null));
                                        break;
                                }
                            }
                        }

                    }
                }
            }
            log.debug(logService.formatMap("向PLC写入【"+interface_zh_name+"】信息结束", log_station, JSON.toJSONString(dataMap), null));
        }
    }

    /**
     *
     * @param interfaceName
     * @param flag 是否读取status之外的属性、在读取status后是否将1置为0
     * @return
     * @throws ModbusTransportException
     * @throws ErrorResponseException
     * @throws ModbusInitException
     */
    public Map<String,Object> readModbusPLC(String interfaceName,boolean flag) throws ModbusTransportException, ErrorResponseException, ModbusInitException {
        List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(3);
        LinkedHashMap<String, Object> returnMap = new LinkedHashMap<>();
        int status = 0;
        if (plcConfigInfo!=null){
            for (Map<String,Object> map:plcConfigInfo){
                if (interfaceName.equals(map.get("interface_en_name"))) {
                    String ip = StringUtils.getStringValue(map.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
                    Integer port = StringUtils.getIntegerValue(map.get("plc_post")); //PLC端口，默认端口号
                    Integer slaveId = StringUtils.getIntegerValue(map.get("s7_block")); //db块/slaveID
                    Integer range = StringUtils.getIntegerValue(map.get("reg_numbers")); //寄存器数量
                    Integer offset = StringUtils.getIntegerValue(map.get("origin_address"));// 起始地址
                    Integer data_type = StringUtils.getIntegerValue(map.get("data_type"));// 1:双字节带符号整数，2：四字节带符号整数，3：八字节带符号整数，4：字符串
                    String description = StringUtils.getStringValue(map.get("description"));
                    ModbusMaster master = ModbusUtils.getMaster(ip, port);
                    Number number = null;
                    if (description.equals("status")) {
                        switch (data_type){
                            case 1:
                                number = ModbusUtils.readHoldingRegister(slaveId, offset, DataType.TWO_BYTE_INT_SIGNED, master,flag);
                                break;
                            case 2:
                                number = ModbusUtils.readHoldingRegister(slaveId, offset, DataType.FOUR_BYTE_INT_SIGNED, master,flag);
                                break;
                            case 3:
                                number = ModbusUtils.readHoldingRegister(slaveId, offset, DataType.EIGHT_BYTE_INT_SIGNED, master,flag);
                                break;
                            case 4:
//                            String value = ModbusUtils.readStringHoldingRegister(slaveId,range,offset,DataType.VARCHAR,range,Charset.defaultCharset(),master);
                                String value = ModbusUtils.readStringRegisters(master, slaveId, offset, range, StandardCharsets.UTF_8,flag);
                                break;
                            default:
                                //TODO 记录日志
                                break;
                        }
                    }
                    status = number.intValue();
                    if (status!=0){
                        if(flag){
                            log.debug(logService.formatMap("定时开始读取--【"+interfaceName+"】状态发生改变。状态："+status, "XTJK",
                                    JSON.toJSONString(map), null));
                        }
                        returnMap.put(description,status);
                    }

                    break;
                }
            }
            if (status!=0 && flag){
                LinkedHashMap<String, Object> dataMap = new LinkedHashMap<>();
                for (Map<String,Object> map:plcConfigInfo){
                    if (interfaceName.equals(map.get("interface_en_name"))) {
                        String ip = StringUtils.getStringValue(map.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
                        Integer port = StringUtils.getIntegerValue(map.get("plc_post")); //PLC端口，默认端口号
                        Integer slaveId = StringUtils.getIntegerValue(map.get("s7_block")); //db块/slaveID
                        Integer range = StringUtils.getIntegerValue(map.get("reg_numbers")); //寄存器数量
                        Integer offset = StringUtils.getIntegerValue(map.get("origin_address"));// 起始地址
                        Integer data_type = StringUtils.getIntegerValue(map.get("data_type"));// 1:双字节带符号整数，2：四字节带符号整数，3：八字节带符号整数，4：字符串
                        String description = StringUtils.getStringValue(map.get("description"));
                        ModbusMaster master = ModbusUtils.getMaster(ip, port);
                        Number number = null;
                        if (!description.equals("status")) {
                            switch (data_type){
                                case 1:
                                    number = ModbusUtils.readHoldingRegister(slaveId, offset, DataType.TWO_BYTE_INT_SIGNED, master,true);
                                    if (number!=null){
                                        returnMap.put(description,number.intValue());
                                    }else {
                                        returnMap.put(description,null);
                                    }

                                    break;
                                case 2:
                                    number = ModbusUtils.readHoldingRegister(slaveId, offset, DataType.FOUR_BYTE_INT_SIGNED, master,true);
                                    if (number!=null){
                                        returnMap.put(description,number.intValue());
                                    }else {
                                        returnMap.put(description,null);
                                    }
                                    break;
                                case 3:
                                    number = ModbusUtils.readHoldingRegister(slaveId, offset, DataType.EIGHT_BYTE_INT_SIGNED, master,true);
                                    if (number!=null){
                                        returnMap.put(description,number.doubleValue());
                                    }else {
                                        returnMap.put(description,null);
                                    }
                                    break;
                                case 4:
                                    String value = ModbusUtils.readStringRegisters(master, slaveId, offset, range, StandardCharsets.UTF_8,true);
                                    returnMap.put(description,value);
                                    break;
                                default:
                                    //TODO 记录日志
                                    break;
                            }
                        }
                    }
                }
                log.debug(logService.formatMap("成功读取--【"+interfaceName+"】数据信息", "XTJK",
                        JSON.toJSONString(returnMap), null));
            }
        }
        return returnMap;
    }

    /**
     * 通过Ads读取PLC数据
     * @param addr
     * @param interfaceName
     * @param plcConfigInfos
     * @param flag 是否读取status之外的属性、在读取status后是否将1置为0
     * @return
     */
    public Map<String,Object> readAdsPLC(long l,AmsAddr addr,String interfaceName,List<Map<String, Object>> plcConfigInfos,boolean flag)  {
        LinkedHashMap<String, Object> returnMap = new LinkedHashMap<>();
        int status = 0;
        Map<String, Object> interfaceNameMap = PLCConfigMainService.statusData.get(interfaceName);
        if (!interfaceNameMap.isEmpty()) {
            Integer data_type = StringUtils.getIntegerValue(interfaceNameMap.get("data_type"));// 1:双字节带符号整数，2：四字节带符号整数，3：八字节带符号整数，4：字符串
            String description = StringUtils.getStringValue(interfaceNameMap.get("description"));
            String plc_var = StringUtils.getStringValue(interfaceNameMap.get("id")); //倍福PLC中定义的参数名称（要求唯一）
            int[] plcAddress  = AdsUtils.getPlcAddress(l,addr,plc_var);
            switch (data_type){
                case 1:
                case 2:
                    status = AdsUtils.getIntValue(l,addr, plcAddress);
                    if(status == 1 && flag){
                        AdsUtils.setIntValue(l,addr, plcAddress,0); //读取后置为0
                    }
                    break;
                case 3:
                    status = (int) AdsUtils.getDoubleValue(l,addr, plcAddress);
                    if(status == 1 && flag){
                        AdsUtils.setDoubleValue(l,addr, plcAddress, 0); //读取后置为0
                    }
                    break;
                case 4:
                    status = Integer.parseInt(AdsUtils.getStringValue(l,addr, plcAddress));
                    if(status == 1 && flag){
                        AdsUtils.setStringValue(l,addr, plcAddress, "0"); //读取后置为0
                    }
                    break;
                default:
                    //TODO 记录日志
                    break;
            }
            if (status!=0){
                if(flag){
                    log.debug(logService.formatMap("定时开始读取--【"+interfaceName+"】状态发生改变。状态："+status, "XTJK",
                            JSON.toJSONString(interfaceNameMap), null));
                }
                returnMap.put(description,status);
            }
        }
        if (status!=0 && flag){
            for (Map<String,Object> map:plcConfigInfos){
                if (interfaceName.equals(map.get("interface_en_name"))) {
                    Integer data_type = StringUtils.getIntegerValue(map.get("data_type"));// 1:双字节带符号整数，2：四字节带符号整数，3：八字节带符号整数，4：字符串
                    String description = StringUtils.getStringValue(map.get("description"));
                    String plc_var = StringUtils.getStringValue(map.get("id")); //倍福PLC中定义的参数名称（要求唯一）
                    int[] plcAddress = new int[3];
                    if (!description.equals("status")) {
                        plcAddress = AdsUtils.getPlcAddress(l,addr, plc_var);
                        switch (data_type){
                            case 1:
                            case 2:
                                int intValue = AdsUtils.getIntValue(l,addr, plcAddress);
                                returnMap.put(description,intValue);
                                break;
                            case 3:
                                double doubleValue = AdsUtils.getDoubleValue(l,addr, plcAddress);
                                returnMap.put(description,doubleValue);
                                break;
                            case 4:
                                String stringValue = AdsUtils.getStringValue(l,addr, plcAddress);
                                returnMap.put(description,stringValue);
                                break;
                            default:
                                //TODO 记录日志
                                break;
                        }
                    }
                }
            }
        }
        return returnMap;
    }

    /**
     * 通过Ads协议向PLC写数据
     */
    public void writeAdsPLC(String interfaceName,Map<String, Object> dataMap,String log_station){
        long l = 0;
        List<Map<String, Object>> plcConfigInfos = plcConfigMainService.getPLCConfigInfo(4);
        String ip = null; // 控制器的ADS地址
        Integer port = null; //PLC端口，默认端口号801
        if (plcConfigInfos!=null&&!plcConfigInfos.isEmpty()){
            String interface_zh_name = "" ;
            for (Map<String,Object> map:plcConfigInfos){
                String interface_en_name = map.get("interface_en_name").toString();
                if (interfaceName.equals(interface_en_name)) {
                    interface_zh_name = map.get("interface_zh_name").toString();
                    ip = StringUtils.getStringValue(map.get("plc_ip")); // 控制器的ADS地址
                    port = StringUtils.getIntegerValue(map.get("plc_post")); //PLC端口，默认端口号801
                    break;
                }
            }

            log.debug(logService.formatMap("向PLC写入【"+interface_zh_name+"】信息开始", log_station,
                    JSON.toJSONString(dataMap), null));

            try{
                //打开端口连接
                AmsAddr addr = AdsUtils.getAmsAddr(ip,port);
                l = AdsCallDllFunction.adsPortOpenEx();

                //1.为防止数据未写完就被中控读取 这里先写其他参数项 最后写状态
                for (Map<String,Object> plcConfigInfo:plcConfigInfos){
                    String interface_en_name = plcConfigInfo.get("interface_en_name").toString();
                    if (interfaceName.equals(interface_en_name)) {
                        String description = StringUtils.getStringValue(plcConfigInfo.get("description"));
                        if (!description.equals("status")) {
                            writeAdsPlc(plcConfigInfo,dataMap,l,addr,interface_zh_name,log_station);
                        }
                    }
                }
                //2.最后写状态
                Map<String, Object> interfaceNameMap = PLCConfigMainService.statusData.get(interfaceName);
                if (!interfaceNameMap.isEmpty()) {
                    writeAdsPlc(interfaceNameMap,dataMap,l,addr,interface_zh_name,log_station);
                }
            }catch (Exception e){
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                linkedHashMap.put("ERROR",e.getStackTrace());
                //TODO 记录日志
                log.error(logService.formatMap("连接PLC读取数据异常,异常信息："+e.getMessage(), log_station,
                        JSON.toJSONString(linkedHashMap), null));
            }finally {
                AdsCallDllFunction.adsPortCloseEx(l);
            }
            log.debug(logService.formatMap("向PLC写入【"+interface_zh_name+"】信息结束", log_station,
                    JSON.toJSONString(dataMap), null));

        }
    }

    /**
     * ads写PLC方法
     * @param plcConfigInfo
     * @param dataMap
     * @param l
     * @param addr
     * @param interface_zh_name
     * @param log_station
     */
    private void writeAdsPlc(Map<String,Object> plcConfigInfo,Map<String, Object> dataMap,long l,AmsAddr addr,String interface_zh_name,String log_station) throws AdsException{
        Integer data_type = StringUtils.getIntegerValue(plcConfigInfo.get("data_type"));// 1:双字节带符号整数，2：四字节带符号整数，3：八字节带符号整数，4：字符串
        String description = StringUtils.getStringValue(plcConfigInfo.get("description"));
        String plc_var = StringUtils.getStringValue(plcConfigInfo.get("id")); //倍福PLC中定义的参数名称（要求唯一）
        int[] plcAddress  = AdsUtils.getPlcAddress(l,addr,plc_var);
        Object value = dataMap.get(description);
        switch (data_type){
            case 1:
            case 2:
                AdsUtils.setIntValue(l,addr, plcAddress, Integer.valueOf((value==null||"".equals(value.toString()))?"0":value.toString()));
                break;
            case 3:
                AdsUtils.setDoubleValue(l,addr, plcAddress, Double.valueOf((value==null||"".equals(value.toString()))?"0":value.toString()));
                break;
            case 4:
                AdsUtils.setStringValue(l,addr, plcAddress, value==null?"":value.toString());
                break;
            default:
                log.info(logService.formatMap("向PLC成功写入【"+interface_zh_name+"】;"+description+":"+value, log_station,
                        JSON.toJSONString(dataMap)+JSON.toJSONString(plcConfigInfo), null));
                break;
        }
    }

    /**
     *  通过ModbusTCP或者Ads协议向PLC中写值通用方法
     * @param interfaceName
     * @param data
     * @param logStation
     * @throws ModbusInitException
     * @throws ModbusTransportException
     * @throws ErrorResponseException
     */
    public Boolean writeModbusAdsPLC(String interfaceName, Map<String, Object> data, String logStation) throws ModbusInitException, ModbusTransportException, ErrorResponseException {
        AtomicBoolean mark = new AtomicBoolean(true);
        final int interval = 500;// 查询间隔 ms
        final int repeat_time = 8;// 循环次数
        final int max_times = interval*repeat_time;// 循环次数
        int status = 1;
        Map<String, Object> repeatLog = new HashMap<String,Object>();
        repeatLog.put("DETAIL","PLC超时未消费，"+repeat_time+"次尝试均写入失败，强制写入。最大等待消费时间为"+max_times+"秒");
        String portUrl = "";
        switch (PLCConfigMainService.plc_type_valid){ //启用的PLC类型，默认1。 1:S7,2:Keepserver,3:ModbusTCP,4:Ads
            case 3:
                try{
                    List<Map<String, Object>> plcConfigInfos = plcConfigMainService.getPLCConfigInfo(3);
                    Map<String, Object> plcConfigInfo = plcConfigInfos.get(0);
                    portUrl = StringUtils.getStringValue(plcConfigInfo.get("plc_ip")); // 控制器的ADS地址
                    Map<String, Object> modbusPlcData = readModbusPLC(interfaceName,false);
                    status = StringUtils.getIntegerValue(modbusPlcData.get("status"));
                    if(status == 0){
                        writeModbusPLC(interfaceName,data,logStation);
                    }else{
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                iicpLock.lock(Global.redis_locks+"interfacename:"+interfaceName);
                                try {
                                    for (int i=1;i<=repeat_time;i++) {
                                        Thread.sleep(interval);
                                        Map<String, Object> modbusPlcData = readModbusPLC(interfaceName,false);
                                        if(StringUtils.getIntegerValue(modbusPlcData.get("status")) == 0 ){
                                            writeModbusPLC(interfaceName,data,logStation);
                                            repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                            log.info(logService.formatMap("向PLC成功写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】数据", logStation,
                                                    JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), repeatLog));
                                            break;
                                        }
                                        if (i==repeat_time){ //如果子线程执行时间超过4s，强制写入，记录错误日志“PLC超时未消费数据”，退出该子线程。
                                            writeModbusPLC(interfaceName,data,logStation);
                                            log.info(logService.formatMap("向PLC强制写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】数据成功", logStation,
                                                    JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), repeatLog));
                                        }
                                    }
                                } catch (Exception e) {
                                    Map<String, Object> map = new HashMap<String,Object>();
                                    map.put("ERROR",StringUtils.getExceptionInfo(e));
                                    log.error(logService.formatMap("PLC超时未消费数据，异常", logStation,
                                            JSON.toJSONString(data), map));
                                }finally {
                                    iicpLock.unLock(Global.redis_locks+"interfacename:"+interfaceName);
                                }

                            }
                        }).start();
                    }
                }catch (Exception e){
                    Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                    String url = dictionaryService.getParam("monitor_center_url");
                    keyFieldsMap.put("error",StringUtils.getExceptionInfo(e));
                    keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_PLC.replace("{plcType}","3"));
                    log.error(logService.formatMap("向PLC写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】信息异常", logStation,
                            JSON.toJSONString(data), keyFieldsMap));
                    mark.set(false);
                }

                break;
            case 4:
                List<Map<String, Object>> plcConfigInfos = plcConfigMainService.getPLCConfigInfo(4);
                Map<String, Object> plcConfigInfo = plcConfigInfos.get(0);
                portUrl = StringUtils.getStringValue(plcConfigInfo.get("plc_ip")); // 控制器的ADS地址
                Integer port = StringUtils.getIntegerValue(plcConfigInfo.get("plc_post")); //PLC端口，默认端口号801
                //打开端口连接
                try{
                    AmsAddr addr = AdsUtils.getAmsAddr(portUrl,port);
                    long l = AdsCallDllFunction.adsPortOpenEx();

                    Map<String, Object> adsPlcData =  readAdsPLC(l, addr, interfaceName, plcConfigInfos,false);
                    status = StringUtils.getIntegerValue(adsPlcData.get("status"));
                    if(status == 0){
                        writeAdsPLC(interfaceName,data,logStation);
                    }else{
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                for (int i=1;i<=repeat_time;i++) {
                                    try {
                                        Thread.sleep(interval);
                                    } catch (InterruptedException e) {
                                        Map<String, Object> map = new HashMap<String,Object>();
                                        map.put("ERROR",StringUtils.getExceptionInfo(e));
                                        log.error(logService.formatMap("PLC超时未消费数据，异常", logStation,
                                                JSON.toJSONString(data), map));
                                    }
                                    Map<String, Object> adsPlcData =  readAdsPLC(l, addr, interfaceName, plcConfigInfos,false);
                                    if(StringUtils.getIntegerValue(adsPlcData.get("status")) == 0 ){
                                        writeAdsPLC(interfaceName,data,logStation);
                                        repeatLog.put("DETAIL","PLC等待时间内已消费，"+i+"次尝试写入成功。最大等待消费时间为"+max_times+"秒");
                                        log.info(logService.formatMap("向PLC成功写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】数据", logStation,
                                                JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), repeatLog));
                                        break;
                                    }
                                    if (i==repeat_time){ //如果子线程执行时间超过4s，强制写入，记录错误日志“PLC超时未消费数据”，退出该子线程。
                                        writeAdsPLC(interfaceName,data,logStation);
                                        log.info(logService.formatMap("向PLC强制写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】数据成功", logStation,
                                                JSON.toJSONString(data, SerializerFeature.WriteMapNullValue), repeatLog));
                                    }
                                }
                            }
                        }).start();
                    }
                }catch (Exception e){
                    Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                    String url = dictionaryService.getParam("monitor_center_url");
                    String msg = "PLC设备连接不通，connect timed out，设备IP为"+portUrl+"。请按以下步骤排查：（1）PLC设备是否已开机（2）PLC设备是否可以访问（3）分拣系统与PLC设备间网络信号是否稳定";
                    keyFieldsMap.put("ERROR",msg);
                    keyFieldsMap.put("ACTION_RESEND_URL", url.substring(0,url.lastIndexOf(":"))+ Global.ACTION_RESEND_URL_PLC.replace("{plcType}","4"));
                    log.error(logService.formatMap("向PLC写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】信息异常", logStation,
                            JSON.toJSONString(data), keyFieldsMap));
                    mark.set(false);
                }
                break;
        }
        return mark.get();
    }

    /**
     * 日志key的替换
     */
    private static void replaceLogKey(Map<String, Object> map){
        /**
         * 将map中的key替换成 驼峰规则替换为下划线
         */
        Map<String, Object> tempMap = new HashMap<>();

        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = entry.getKey();
            String newKey = camelToSnake(key);

            // 直接将值放入临时 Map 中
            tempMap.put(newKey, entry.getValue());
        }

        // 清空原始 Map 并添加转换后的键值对
        map.clear();
        map.putAll(tempMap);


    }


    public static void main(String[] args) {
        String camelCaseStr = "status";
        LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
        hashMap.put("status",1);
        replaceLogKey(hashMap);
        System.out.println(hashMap);
        String snakeCaseStr = camelToSnake(camelCaseStr);
        System.out.println(snakeCaseStr); // 输出: this_is_a_camel_case_string
    }

    public static String camelToSnake(String camelCaseStr) {
        StringBuilder snakeCaseStr = new StringBuilder();
        for (int i = 0; i < camelCaseStr.length(); i++) {
            char ch = camelCaseStr.charAt(i);
            if (Character.isUpperCase(ch)) {
                // 如果不是第一个字符，则添加下划线
                if (i > 0) {
                    snakeCaseStr.append('_');
                }
                snakeCaseStr.append(Character.toLowerCase(ch));
            } else {
                snakeCaseStr.append(ch);
            }
        }
        return snakeCaseStr.toString();
    }





}
