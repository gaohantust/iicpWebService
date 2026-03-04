package com.tjpd.sortingMatching.ccs.plc.kepserverConnector;


import com.alibaba.fastjson.JSON;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.extension.synxfj.ReceivePLCCHangePalletService;
import com.tjpd.extension.synxfj.SteelPlatesFeedingService;
import com.tjpd.extension.synxfj.SynxfjVirtuallyPalletReadyService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.system.BeanUtil;

import com.tjpd.setting.station.controller.StationController;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import org.jinterop.dcom.common.JIException;
import org.jinterop.dcom.core.JIArray;
import org.jinterop.dcom.core.JIVariant;
import org.openscada.opc.lib.common.AlreadyConnectedException;
import org.openscada.opc.lib.common.ConnectionInformation;
import org.openscada.opc.lib.common.NotConnectedException;
import org.openscada.opc.lib.da.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.UnknownHostException;
import java.util.*;
import java.util.concurrent.*;

/**
 * @创建人 hexj
 * @创建时间 2023/11/6
 * @描述
 */
public class UtgardToKepserver {
    private final static Logger logger = LoggerFactory.getLogger(PLCConfigMainService.class);
    private static LogService logService = new LogService();
    private static String logStationNo = "XTJK";
    private static  Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
    private static Map<String,Object> errorMap = new LinkedHashMap<>();
    private static Server server = null;
    private static Integer reloadNum=0;
    public static AccessBase access = null;
    private static ThreadFactory nameFactory = new ThreadFactoryBuilder().setNameFormat("demo-pool-%d").build();
    private static ExecutorService pool = new ThreadPoolExecutor(5, 200, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>(1024), nameFactory, new ThreadPoolExecutor.AbortPolicy());
    private static  ConnectionInformation ci = new ConnectionInformation();
    //key:标记1 value:通道1.设备1.标记1
    public  static Map<String, String> idPMap=new HashMap<>();
    //key:通道1.设备1.标记1 value:对相的值
    public  static Map<String, String> kvMap=new HashMap<>();
    //key:通道1.设备1.标记1 value:标记1
    public  static Map<String, String> nameMap=new HashMap<>();

    public static void connectionKepserver() {
        List<Map<String, Object>> paraamList = PLCConfigMainService.data.get(2);
        ci.setHost(StringUtils.getStringValue(paraamList.get(0).get("plc_ip")));          // 电脑IP
        ci.setDomain("");                   // 域，为空就行
        ci.setUser(StringUtils.getStringValue(paraamList.get(0).get("kep_username")));              // 用户名，配置DCOM时配置的
        ci.setPassword(StringUtils.getStringValue(paraamList.get(0).get("kep_password")));           // 密码
        // 使用KEPServer的配置
        ci.setClsid(StringUtils.getStringValue(paraamList.get(0).get("kep_clsid"))); // KEPServer的注册表ID，可以在“组件服务”里看到

        server = new Server(ci, Executors.newSingleThreadScheduledExecutor());
        try {
            // connect to server，连接到服务
            logger.debug(logService.formatMap("=====kepserver开始连接=====", logStationNo,  JSON.toJSONString(ci), keyFieldsMap));
            server.connect();
            logger.debug(logService.formatMap("=====kepserver开始成功=====", logStationNo,  JSON.toJSONString(ci), keyFieldsMap));
            access = new org.openscada.opc.lib.da.SyncAccess(server, 1000);
            List<String> list = getPointPositionData(paraamList);
            for (String s : list) {
                syncRead(s, access);
            }
        } catch (JIException e) {
            logger.debug(logService.formatMap("=====kepserver连接失败=====", logStationNo,  JSON.toJSONString(e.getMessage()), keyFieldsMap));
        } catch (DuplicateGroupException e) {
            logger.debug(logService.formatMap("=====kepserver连接失败=====", logStationNo,  JSON.toJSONString(e.getMessage()), keyFieldsMap));
//            e.printStackTrace();
        } catch (AlreadyConnectedException e) {
            logger.debug(logService.formatMap("=====kepserver连接失败=====", logStationNo,  JSON.toJSONString(e.getMessage()), keyFieldsMap));
//            e.printStackTrace();
        } catch (UnknownHostException e) {
            logger.debug(logService.formatMap("=====kepserver连接失败=====", logStationNo,  JSON.toJSONString(e.getMessage()), keyFieldsMap));
//            e.printStackTrace();
        } catch (NotConnectedException e) {
            logger.debug(logService.formatMap("=====kepserver连接失败=====", logStationNo,  JSON.toJSONString(e.getMessage()), keyFieldsMap));
//            e.printStackTrace();
        } catch (Exception e) {
            logger.debug(logService.formatMap("=====kepserver连接失败=====", logStationNo,  JSON.toJSONString(e.getMessage()), keyFieldsMap));
//            e.printStackTrace();
        }
    }

    /**
     * 获取点位数据
     * @return
     */
    private static List<String> getPointPositionData(List<Map<String, Object>> list){
        List<String> listData = new ArrayList<>();
        for(Map<String, Object> map : list){
            String point = StringUtils.getStringValue(map.get("rack"))+"."+StringUtils.getStringValue(map.get("sockets"))+"."+StringUtils.getStringValue(map.get("interface_en_name"));
            int data_type = StringUtils.getIntegerValue(map.get("data_type"));
            listData.add(point);
            idPMap.put(StringUtils.getStringValue(map.get("interface_en_name")), point);
            nameMap.put(point, StringUtils.getStringValue(map.get("interface_en_name")));
            if(data_type==5){//表示布尔值
                kvMap.put(point,"false");
            }else if(data_type==4){//表示字符串
                kvMap.put(point,"");
            }else {
                kvMap.put(point,"0");
            }
        }
        return listData;
    }
    public static void syncRead(final String itemId, AccessBase access) {
        // 每隔1秒同步读
        try {
            access.addItem(itemId, new DataCallback() {
                @Override
                public void changed(Item item, ItemState itemState) {
                    Object value = "";
                    try {
                        String m_value = kvMap.get(itemId);
                        // 如果读到的值类型时UnsignedInteger，即无符号整形数值
                        if (itemState.getValue().getType() == JIVariant.VT_BSTR) {
                            value = itemState.getValue().getObjectAsString().getString();
                        } else if (itemState.getValue().getType() == JIVariant.VT_BOOL) {
                            value = itemState.getValue().getObjectAsBoolean();
                        } else if (itemState.getValue().getType() == JIVariant.VT_I2) {
                            value = itemState.getValue().getObjectAsShort();
                        } else if (itemState.getValue().getType() == JIVariant.VT_EMPTY) {
                            value = 0;
                        } else if(itemState.getValue().getType() == 8194){//JIVariant.VT_ARRAY||itemState.getValue().getType() == JIVariant.VT_UI1
                            value = itemState.getValue().getObjectAsArray();
                        } else {
                            value = itemState.getValue().toString();
                        }
                        kvMap.put(itemId, value.toString());
                        String key = nameMap.get(itemId);
                        StationService stationService = BeanUtil.getBean(StationService.class);
                        String systemCode = stationService.getParam("sys_code");
                        Map<String,Object> errorMap = new LinkedHashMap<>();
                        Map<String,Object> para = new LinkedHashMap<>();
                        para.put(key,value);
                        if (!value.toString().equals(m_value)) {
                            logger.debug(logService.formatMap("=====kepserver数据更新=====", logStationNo,  JSON.toJSONString(kvMap), keyFieldsMap));
                            if("synx_fj".equals(systemCode)){////宁乡分拣
                                if (key.contains("1_1_isReady_")) {//接收钢板就位
                                    if(Boolean.valueOf(value.toString())){
                                        try {
                                            logger.debug(logService.formatMap("接收到PLC通知钢板就位信号", logStationNo,  JSON.toJSONString(para), keyFieldsMap));
                                            SteelPlatesFeedingService steelPlatesFeedingService = BeanUtil.getBean(SteelPlatesFeedingService.class);
                                            steelPlatesFeedingService.steelReady(para);
                                        } catch (Exception e) {
                                            errorMap.put("date",DateUtils.getCurrentYYYYMMDDHHMMSS());
                                            errorMap.put("massage",e.getStackTrace());
                                            logger.debug(logService.formatMap("调用钢板就绪异常,异常信息为===", logStationNo,  JSON.toJSONString(errorMap), keyFieldsMap));
                                        }
                                    }
                                }
                                if (key.contains("_isInitPallet_PAL")) {//PLC通知更换托盘/呼叫托盘
                                    if(Boolean.valueOf(value.toString())){
                                        try {
                                            logger.debug(logService.formatMap("接收到PLC通知更换托盘/呼叫托盘信号", logStationNo,  JSON.toJSONString(para), keyFieldsMap));
                                            ReceivePLCCHangePalletService receivePLCCHangePalletService = BeanUtil.getBean(ReceivePLCCHangePalletService.class);
                                            receivePLCCHangePalletService.receivePLCCHangePallet(para);
                                        } catch (Exception e) {
                                            errorMap.put("date",DateUtils.getCurrentYYYYMMDDHHMMSS());
                                            errorMap.put("massage",e.getStackTrace());
                                            logger.debug(logService.formatMap("PLC通知更换托盘/呼叫托盘异常,异常信息为===", logStationNo,  JSON.toJSONString(errorMap), keyFieldsMap));
                                        }
                                    }
                                }
                                if (key.contains("_3_2_isReady_")) {//接收虚拟托盘就绪
                                    if(Integer.parseInt(String.valueOf(value))>0){
                                        try {
                                            logger.debug(logService.formatMap("接收到PLC接收虚拟托盘就绪信号", logStationNo,  JSON.toJSONString(para), keyFieldsMap));
                                            SynxfjVirtuallyPalletReadyService synxfjVirtuallyPalletReadyService = BeanUtil.getBean(SynxfjVirtuallyPalletReadyService.class);
                                            synxfjVirtuallyPalletReadyService.palletReady(para);
                                        } catch (Exception e) {
                                            errorMap.put("date",DateUtils.getCurrentYYYYMMDDHHMMSS());
                                            errorMap.put("massage",e.getStackTrace());
                                            logger.debug(logService.formatMap("接收虚拟托盘就绪异常,异常信息为===", logStationNo,  JSON.toJSONString(errorMap), keyFieldsMap));
                                        }
                                    }
                                }
                                if (key.contains("_1_1_forcedEnd")){
                                    String stringValue = StringUtils.getStringValue(value);
                                    if (StringUtils.isNotEmpty(stringValue)&&!stringValue.contains("String")&&!"0".equals(stringValue)){
                                        CasingService casingService = BeanUtil.getBean(CasingService.class);
                                        Station stationByNo = casingService.getStationByNo(stringValue);
                                        String stationNoL1 = "XTJK";
                                        if (stationByNo!=null){
                                            keyFieldsMap.put("点位值",JSON.toJSONString(para));//
                                            stationNoL1 = stationByNo.getStationNoL1();
                                            logger.info(logService.formatMap("接收到PLC通知钢板结束分拣", stationNoL1,  JSON.toJSONString(para), keyFieldsMap));
                                        }
                                        logger.debug(logService.formatMap("接收到PLC通知钢板结束分拣", logStationNo,  JSON.toJSONString(para), keyFieldsMap));
                                        StationController stationController = BeanUtil.getBean(StationController.class);

                                        stationController.stopSortingFJ_ForceFinish(stringValue);

                                        String productionLine = SysConfig.getString("production_line");
                                        HashMap<String, Object> map = new HashMap<>();
                                        String point ="area_"+productionLine+"_1_1_forcedEnd";
                                        map.put(point,"");
                                        //②调用工具类的UtgardToKepserver.writeOPCServer（map），发送完成信号。
                                        Boolean aBoolean = UtgardToKepserver.writeOPCServer(map);
                                        keyFieldsMap.put("点位值",JSON.toJSONString(para));//
                                        keyFieldsMap.put("复位点位值",JSON.toJSONString(map));//
                                        String requestData = JSON.toJSONString(map);
                                        if (aBoolean){
                                            logger.info(logService.formatMap("从PLC系统接收【接收到PLC通知钢板结束分拣】接收成功",stationNoL1, requestData,keyFieldsMap));
                                        }else {
                                            logger.error(logService.formatMap("从PLC系统接收【接收到PLC通知钢板结束分拣】接收失败",stationNoL1, requestData,keyFieldsMap));
                                        }

                                    }
                                }
                            }

                        }
                    } catch (JIException e) {
                        errorMap.put("date",DateUtils.getCurrentYYYYMMDDHHMMSS());
                        errorMap.put("massage",e.getStackTrace());
                        logger.debug(logService.formatMap("异常信息为===", logStationNo,  JSON.toJSONString(errorMap), keyFieldsMap));
                        e.printStackTrace();
                        reInitServer();
                    }
                }
            });
            // start reading
            access.bind();
        } catch (JIException | AddFailedException e) {
            errorMap.put("date",DateUtils.getCurrentYYYYMMDDHHMMSS());
            errorMap.put("massage",e.getStackTrace());
            logger.debug(logService.formatMap("异常信息为===", logStationNo,  JSON.toJSONString(errorMap), keyFieldsMap));
            e.printStackTrace();
            reInitServer();
        }
    }

    /**
     * kepserver写入点位置方法
     * @param map
     * @return
     */
    public static Boolean writeOPCServer(Map<String, Object> map) {
        Group group = null;
        Item item = null;
        boolean returnFlag = false;
        try {
            group = server.addGroup(UUIDGenerator.getUUID());
            if (group == null) {
                logger.error(logService.formatMap("kepserver写入点位信息添加组失败", logStationNo,  JSON.toJSONString(map), keyFieldsMap));
                return returnFlag;
            }


            if (map != null && !map.isEmpty()) {
                for (String key : map.keySet()) {
                    String itemId = key;
                    String value = map.get(key).toString();
                    itemId = idPMap.get(itemId);
                    logger.debug(logService.formatMap("kepserver写入点位信息==获取设备ID", logStationNo,  JSON.toJSONString(map), keyFieldsMap));
                    item = group.addItem(itemId);
                    logger.debug(logService.formatMap("kepserver写入点位信息==获取设备", logStationNo,  JSON.toJSONString(map), keyFieldsMap));

                    JIVariant o_value = null;
                    try {
                        if(StringUtils.isEmpty(value)){
                            o_value = new JIVariant("");
                        }else if(StringUtils.isNumeric(value)){//判断是否是数字
                            o_value = new JIVariant(StringUtils.getIntegerValue(value));
                        }else if(value.indexOf(",")>0){
                            String str = value.substring(1,value.length()-1);
                            String arr[] = str.split(",");
                            Integer[] nowArr = new Integer[arr.length];
                            for(int i =0 ;i< arr.length;i++){
                                nowArr[i] = Integer.parseInt(arr[i].trim());
                            }
                            List<Integer> IntList = StringUtils.getArrayList(50,nowArr);
                            Integer[] arrayV = StringUtils.toIntArray(IntList);
                            JIArray array = new JIArray(arrayV, false);
                            o_value = new JIVariant(array);
                        }else{
                            o_value = new JIVariant(value);
                        }
                    } catch (Exception e) {
                        o_value = new JIVariant(value);
                        map.put("ERROR",e.getStackTrace());
                        map.put("ERROR_DATE",DateUtils.getCurrentYYYYMMDDHHMMSS());
                        map.put("o_value",o_value);
                        logger.debug(logService.formatMap("kepserver写入点位信息==获取值异常重新转换", logStationNo,  JSON.toJSONString(map), keyFieldsMap));

                    }
                    item.write(o_value);
                }
                returnFlag = true;
                return returnFlag;
            } else {
                return returnFlag;
            }
        } catch (Exception e) {
            //捕捉到异常，重新连接server
            errorMap.put("date",DateUtils.getCurrentYYYYMMDDHHMMSS());
            errorMap.put("massage",e.getStackTrace());
            logger.debug(logService.formatMap("异常信息为===", logStationNo,  JSON.toJSONString(errorMap), keyFieldsMap));

            e.printStackTrace();
            group = null;
            item = null;
            reInitServer();
            return returnFlag;
        }
    }
    /**
     * 重新初始化一下Server
     */
    public static void reInitServer() {
        if (server != null) {
            server.disconnect();
        }
        pool.execute(new Thread() {
            @Override
            public void run() {
                try {
                    connectionKepserver();
                } catch (Exception e) {
                    reInitServer();// 连接失败， 再来过， 直到成功为止
                }
            }
        });
    }

    public static void stopServer() {
        if (server != null) {
            server.disconnect();
        }
    }
}
