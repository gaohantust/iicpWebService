package com.tjpd.sortingMatching.ccs.plc.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.serotonin.modbus4j.ModbusMaster;
import com.serotonin.modbus4j.code.DataType;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sortingMatching.ccs.plc.AdsUtils;
import com.tjpd.sortingMatching.ccs.plc.ModbusUtils;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import de.beckhoff.jni.tcads.AdsCallDllFunction;
import de.beckhoff.jni.tcads.AmsAddr;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Controller
@RequestMapping("/plcInterfaceTest")
public class PLCInterfaceTest {

    private final static Logger log = LoggerFactory.getLogger(PLCInterfaceTest.class);
    private LogService logService = new LogService();

    @Autowired
    private PLCConfigMainService plcConfigMainService;
    @Autowired
    private ReadWrite readWrite;
    /**
     * plc写入
     */
    @RequestMapping("/writeS7.do")
    @ResponseBody
    public boolean writeS7(@RequestBody Map<String,Object> jsonObject) {
        String log_station = "XTJK";
        String interfaceName = StringUtils.getStringValue(jsonObject.get("interfaceName"));
        Map<String,Object> data = (Map<String, Object>) jsonObject.get("data");
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        if(PLCConfigMainService.plc_type_valid != 1 ){
            keyFieldsMap.put("detail","写入PLC失败,请排查PLC配置和网络环境!");
            log.error(logService.formatMap("向PLC写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】异常", log_station,
                    JSON.toJSONString(data), keyFieldsMap));
            return false;
        }
        return readWrite.writeS7PLC(interfaceName, data,log_station);
    }

    @RequestMapping("/writeModBus.do")
    @ResponseBody
    public boolean writeModBus(@RequestBody Map<String,Object> jsonObject){
        AtomicBoolean mark = new AtomicBoolean(true);
        String interfaceName = "";
        String log_station = "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        if(PLCConfigMainService.plc_type_valid != 3 && PLCConfigMainService.plc_type_valid !=4){
            mark.set(false);
            keyFieldsMap.put("detail","写入PLC失败,请排查PLC配置和网络环境!");
            log.error(logService.formatMap("向PLC写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】异常", log_station,
                    JSON.toJSONString(jsonObject), keyFieldsMap));
            return mark.get();
        }
        try {
            interfaceName = StringUtils.getStringValue(jsonObject.get("interfaceName"));
            String palletPositionNo = StringUtils.getStringValue(jsonObject.get("palletPositionNo"));
            String sql = "select station_id from station_pallet_relations where pallet_position_id = '"+palletPositionNo+"' ";
            List<Map<String, Object>> mapList =  plcConfigMainService.findListBySql(sql, null);
            if(!mapList.isEmpty()){
                String station_no = mapList.get(0).get("station_id").toString();
                log_station = plcConfigMainService.getStationByNo(station_no).getStationNoL1();
            }
            mark.set(readWrite.writeModbusAdsPLC(interfaceName, jsonObject, log_station));
        } catch (Exception e) {
            mark.set(false);
            keyFieldsMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("向PLC写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】异常", log_station,
                    JSON.toJSONString(jsonObject), keyFieldsMap));
        }
        return mark.get();
    }


    @RequestMapping("/writeListModBus.do")
    @ResponseBody
    public boolean writeModBus(@RequestBody List<Map<String,Object>> jsonObject){
       jsonObject.forEach(this::writeModBus);
       return true;
    }

    @RequestMapping("/readModBus.do")
    @ResponseBody
    public  String readModBus() throws ModbusInitException, ModbusTransportException, ErrorResponseException {
        List<Map<String, Object>> plcConfigInfo = plcConfigMainService.getPLCConfigInfo(3);
        ArrayList list = new ArrayList();
        int status = 0;
        boolean flag = true;
        if (plcConfigInfo!=null){
            for (Map<String,Object> map:plcConfigInfo){
                LinkedHashMap<String, Object> returnMap = new LinkedHashMap<>();
                {
                    String ip = StringUtils.getStringValue(map.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
                    Integer port = StringUtils.getIntegerValue(map.get("plc_post")); //PLC端口，默认端口号
                    Integer slaveId = StringUtils.getIntegerValue(map.get("s7_block")); //db块/slaveID
                    Integer range = StringUtils.getIntegerValue(map.get("reg_numbers")); //寄存器数量
                    Integer offset = StringUtils.getIntegerValue(map.get("origin_address"));// 起始地址
                    Integer data_type = StringUtils.getIntegerValue(map.get("data_type"));// 1:双字节带符号整数，2：四字节带符号整数，3：八字节带符号整数，4：字符串
                    String description = StringUtils.getStringValue(map.get("description"));
                    String interfaceName = StringUtils.getStringValue(map.get("interface_en_name"));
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
                                String value = ModbusUtils.readStringRegisters(master, slaveId, offset, range, StandardCharsets.UTF_8,flag);
                                break;
                            default:
                                //TODO 记录日志
                                break;
                        }
                    }
                    if (number != null) {
                        status = number.intValue();
                    }
                    if (status!=0){
                        returnMap.put(description,status);
                        list.add(returnMap);
                    }

                    break;
                }


            }
            if (status!=0){
                for (Map<String,Object> map:plcConfigInfo){
                    LinkedHashMap<String, Object> returnMap = new LinkedHashMap<>();
                    {
                        String ip = StringUtils.getStringValue(map.get("plc_ip")); // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
                        Integer port = StringUtils.getIntegerValue(map.get("plc_post")); //PLC端口，默认端口号
                        Integer slaveId = StringUtils.getIntegerValue(map.get("s7_block")); //db块/slaveID
                        Integer range = StringUtils.getIntegerValue(map.get("reg_numbers")); //寄存器数量
                        Integer offset = StringUtils.getIntegerValue(map.get("origin_address"));// 起始地址
                        Integer data_type = StringUtils.getIntegerValue(map.get("data_type"));// 1:双字节带符号整数，2：四字节带符号整数，3：八字节带符号整数，4：字符串
                        String description = StringUtils.getStringValue(map.get("description"));
                        String interfaceName = StringUtils.getStringValue(map.get("interface_en_name"));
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
                        if (returnMap.size()>0){
                            list.add(returnMap);
                        }

                    }
                }
            }
        }
        return JSONUtil.getJson(list);
    }

    @RequestMapping("/readAdsModBus.do")
    @ResponseBody
    public String readAdsModBus(@RequestBody JSONObject data){
        long l = 0; //ads连接句柄
        JSONArray jsonArray = data.getJSONArray("params");
        JSONObject objReturn = new JSONObject();
        try {
            List<Map<String, Object>> plcConfigInfos = plcConfigMainService.getPLCConfigInfo(4);
            Map<String, Object> plcConfigInfo = plcConfigInfos.get(0);
            String ip = StringUtils.getStringValue(plcConfigInfo.get("plc_ip")); // 控制器的ADS地址
            Integer port = StringUtils.getIntegerValue(plcConfigInfo.get("plc_post")); //PLC端口，默认端口号801
            //打开端口连接
            AmsAddr addr = AdsUtils.getAmsAddr(ip,port);
            l = AdsCallDllFunction.adsPortOpenEx();

            for (int i = 0; i < jsonArray.size(); i++) {
                JSONObject temp = jsonArray.getJSONObject(i);
                String key = temp.getString("key");
                int data_type = temp.getInteger("data_type");
                int[] plcAddress = AdsUtils.getPlcAddress(l, addr, key);
                switch (data_type){
                    case 1:
                    case 2:
                        int intValue = AdsUtils.getIntValue(l,addr, plcAddress);
                        objReturn.put(key,intValue);
                        break;
                    case 3:
                        double doubleValue = AdsUtils.getDoubleValue(l,addr, plcAddress);
                        objReturn.put(key,doubleValue);
                        break;
                    case 4:
                        String stringValue = AdsUtils.getStringValue(l,addr, plcAddress);
                        objReturn.put(key,stringValue);
                        break;
                    default:
                        //TODO 记录日志
                        break;
                }
            }
        } catch (Exception e) {
            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            keyFieldsMap.put("error",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("向PLC写入信息异常", "XTJK",
                    null, keyFieldsMap));
        }finally {
            AdsCallDllFunction.adsPortCloseEx(l);
        }
        return objReturn.toJSONString();
    }

    @RequestMapping("/writeKepServer.do")
    @ResponseBody
    public boolean writeKepServer(@RequestBody Map<String,Object> jsonObject){
        AtomicBoolean mark = new AtomicBoolean(true);
        String interfaceName = "";
        String log_station = "XTJK";
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        try {
            Boolean aBoolean = UtgardToKepserver.writeOPCServer(jsonObject);
            mark.set(aBoolean);
        } catch (Exception e) {
            mark.set(false);
            keyFieldsMap.put("error",e.getStackTrace());
            log.error(logService.formatMap("向PLC写入【"+PLCConfigMainService.enZhData.get(interfaceName)+"】信息异常", log_station,
                    JSON.toJSONString(jsonObject), keyFieldsMap));
        }
        return mark.get();

    }

}
