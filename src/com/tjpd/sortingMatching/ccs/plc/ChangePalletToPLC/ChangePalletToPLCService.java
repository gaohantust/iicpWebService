package com.tjpd.sortingMatching.ccs.plc.ChangePalletToPLC;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.plc.PLCUtils;
import com.tjpd.sortingMatching.ccs.plc.bean.ChangePallet;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ChangePalletS7;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.damain.PLCConfigMain;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.DaveArea;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.S7Connector;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.S7Serializer;
import com.tjpd.sortingMatching.ccs.plc.task.ModbusTCPJob;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * 1.20.通知PLC更换/呼叫托盘（森峰）
 */
@Service
public class ChangePalletToPLCService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ModbusTCPJob.class);
    private final LogService logService = new LogService();

    @Autowired
    private ReadWrite readWrite;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PLCConfigMainService plcConfigMainService;

    public void process(@RequestBody IicpRequestBody sanyRequestBody) throws ErrorResponseException, ModbusTransportException, ModbusInitException {
        //从入参对象中获取“需要拉走的的托盘列表”列表。
        // 遍历列表获取托盘位置编号、中控托盘编号。组织报文调用工具类“写入PLC数据方法”，
        JSONObject datas = JSON.parseObject(JSON.toJSONString(sanyRequestBody.getRequest_data()));
        JSONArray take_away_pallets = datas.getJSONArray("take_away_pallets");

        List<PLCConfigMain> plcConfigMainServiceAll = plcConfigMainService.findAll();
        int plcType = -1;
        for (PLCConfigMain plcConfigMain : plcConfigMainServiceAll) {
            int status = plcConfigMain.getStatus();
            if (status == 1){
                plcType = plcConfigMain.getPlc_type();
            }
        }


        for (int i = 0; i < take_away_pallets.size(); i++) {
            JSONObject jsonObject = take_away_pallets.getJSONObject(i);
            String pallet_position_no = jsonObject.getString("pallet_position_no");
            String pallet_no = jsonObject.getString("pallet_no");
            String pallet_status = jsonObject.getString("pallet_status");
            JSONArray materialPiles = jsonObject.getJSONArray("materialPiles");//当前托盘中的物料型号摞列表

            String[] palletPositionNos = pallet_position_no.split(";");

            LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
            logMap.put("MODULE","托盘记录");
            logMap.put("STATUS","1_正常");

            String stationL1 = "";
            String[] strings = new String[palletPositionNos.length];
            for (int j = 0; j < palletPositionNos.length; j++) {
                String positionNo = palletPositionNos[j];
                PalletPosition palletPosition = palletPositionService.findByID(positionNo);
                String pallet_short_name = palletPosition.getPallet_short_name();
                strings[j] = positionNo + pallet_short_name;
                if (stationL1.equals("")) {
                    StationPalletRelation palletRelation = stationPalletRelationService.findByField("palletPositionId", positionNo);
                    if (palletRelation != null) {
                        String stationId = palletRelation.getStationId();
                        Station stationByNo = stationPalletRelationService.getStationByNo(stationId);
                        stationL1 = stationByNo.getStationNoL1();
                    }
                }
            }
            //处理物料型号列表长度、物料型号列表和物料型号数量列表
            List<String> partModelList = new ArrayList<>();
            List<Integer> partModelQtyList = new ArrayList<>();
            List<ChangePallet.ModelPile> list = new ArrayList<>();
            if(materialPiles!=null){
                for(int j=0;j<materialPiles.size();j++){
                    JSONObject material = materialPiles.getJSONObject(j);
                    String materialModel = material.getString("materialModel");
                    int materialModelQty = StringUtils.getIntegerValue(material.getInteger("materialModelQty"));
                    if(!partModelList.contains(materialModel)){
                        partModelList.add(materialModel);
                        partModelQtyList.add(materialModelQty);
                    }else {
                        if(partModelList.contains(materialModel)){
                            int index = partModelList.indexOf(materialModel);
                            int qty = partModelQtyList.get(index);
                            partModelQtyList.set(index,qty+materialModelQty);
                        }
                    }
                    ChangePallet.ModelPile modelPile = new ChangePallet.ModelPile();
                    modelPile.setModelPilePartModel(materialModel);
                    modelPile.setModelPileQty(materialModelQty);
                    modelPile.setModelPileX(material.getInteger("takePhotosX"));
                    modelPile.setModelPileY(material.getInteger("takePhotosY"));
                    modelPile.setModelPileR(material.getInteger("takePhotosR"));
                    modelPile.setModelPileH(material.getInteger("takePhotosHeight"));
                    list.add(modelPile);
                }
                if(partModelList.size()>=10){
                    log.debug(logService.formatMap("【转换】向总线PLC发送【通知PLC更换/呼叫托盘】发送失败，工件型号列表超过10种，不能写入",stationL1, JSON.toJSONString(sanyRequestBody), logMap));
                    return;
                }
            }
            String[] partModels = null;
            int[] partModelQtys = null;
            if(partModelList.size()>0){
                partModels = partModelList.toArray(new String[0]);
                partModelQtys = partModelQtyList.stream().mapToInt(Integer::intValue).toArray();
            }

            logMap.put("PALLET_POSITION_NO",strings);
            if (plcType == 1){
                ChangePalletS7 changePallet = new ChangePalletS7();
                changePallet.setCcsPalletNo(pallet_no);
                changePallet.setPalletPositionNo(pallet_position_no);
                changePallet.setPartModelLength(partModelList.size());
                changePallet.setPartModels(partModels);
                changePallet.setPartModelQtys(partModelQtys);
                changePallet.setStatus(1);
                Map<String,Object> map = JSON.parseObject(JSON.toJSONString(changePallet),new TypeReference< Map<String,Object>>(){});
                readWrite.writeS7PLC("changePallet",map,stationL1);
                log.debug(logService.formatMap("【转换】向总线PLC发送【通知PLC更换/呼叫托盘】发送成功",stationL1,
                        JSON.toJSONString(changePallet), logMap));
            }

            if (plcType==3||plcType==4){
                ChangePallet changePallet = new ChangePallet();
                changePallet.setCcsPalletNo(pallet_no);
                changePallet.setPalletPositionNo(pallet_position_no);
                changePallet.setStatus(1);
                changePallet.setModelPiles(list);
                changePallet.setModelPileLength(list.size());
                Map<String,Object> map = JSON.parseObject(JSON.toJSONString(changePallet),new TypeReference< Map<String,Object>>(){});
                readWrite.writeModbusAdsPLC("changePallet",map,stationL1);
                log.debug(logService.formatMap("【转换】向总线PLC发送【通知PLC更换/呼叫托盘】发送成功",stationL1,
                        JSON.toJSONString(changePallet), logMap));
            }

        }

    }
    // 使用 Stream API 将 int[] 转换为 Byte[]
    public static Byte[] intArrayToByteObjectArrayWithStream(int[] intArray) {
        if (intArray == null) {
            return new Byte[0];
        }

        // 首先转换为原始 byte 数组
        byte[] primitiveBytes = intArrayToByteArrayBigEndian(intArray);

        // 使用 Stream API 将原始 byte 数组转换为 Byte 对象数组
        return IntStream.range(0, primitiveBytes.length)
                .mapToObj(i -> primitiveBytes[i])
                .toArray(Byte[]::new);
    }

    // 辅助方法：将 int[] 转换为 byte[]（大端序）
    private static byte[] intArrayToByteArrayBigEndian(int[] intArray) {
        ByteBuffer byteBuffer = ByteBuffer.allocate(intArray.length * 4);
        byteBuffer.order(ByteOrder.BIG_ENDIAN);
        for (int value : intArray) {
            byteBuffer.putInt(value);
        }
        return byteBuffer.array();
    }

    /**
     * 写入字符串数组的方式
     * @param connector
     * @param array
     * @param db
     * @param startAddress
     * @param stringSize
     */
    public void sendStringArraySafely(S7Connector connector, String[] array, int db, int startAddress, int stringSize) {
        try {
            for (int i = 0; i < array.length; i++) {
                if (array[i] != null) {
                    // 确保字符串不超过最大长度
                    String safeString = array[i];
                    if (safeString.length() > stringSize) {
                        safeString = safeString.substring(0, stringSize);
                    }
                    // 使用方式
                    byte[] s7FormattedString = PLCUtils.createS7String(safeString, stringSize);
                    // 逐个发送字符串
                    connector.write(DaveArea.DB,db,startAddress + i * (stringSize + 2), s7FormattedString);
                }
            }
        } catch (Exception e) {
            Map map = new LinkedHashMap();
            map.put("message",e.getMessage());
            log.debug(logService.formatMap("【转换】向总线PLC发送【通知PLC更换/呼叫托盘】发送字符串数组失败","JKZX", JSON.toJSONString(array), map));
        }
    }

    /**
     * 写入字符串整数方式
     * @param connector
     * @param array
     * @param db
     * @param startAddress
     */
    public void sendIntArraySafely(S7Connector connector,int[] array, int db, int startAddress) {
        try {
            int bufferSize = array.length * 2;
            ByteBuffer buffer = ByteBuffer.allocate(bufferSize);
            buffer.order(ByteOrder.BIG_ENDIAN);
            for (int value : array) {
                // 确保值在 16 位整数范围内
                if (value < Short.MIN_VALUE || value > Short.MAX_VALUE) {
                    System.out.println("警告: 值 " + value + " 超出 16 位整数范围");
                    value = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
                }
                buffer.putShort((short) value);
            }
            // 确保缓冲区已准备好读取
            buffer.flip();
            connector.write(DaveArea.DB,db, startAddress, buffer.array());
        } catch (Exception e) {
            Map map = new LinkedHashMap();
            map.put("message",e.getMessage());
            log.debug(logService.formatMap("【转换】向总线PLC发送【通知PLC更换/呼叫托盘】发送整数数组失败","JKZX", JSON.toJSONString(array), map));
        }
    }
    /**
     * 发送更换托盘，创建简单数据类型的实体
     * @param data
     * @return
     */
    private ChangePalletS7 createSimpleVersion(ChangePalletS7 data) {
        ChangePalletS7 simple = new ChangePalletS7();
        simple.status = data.status;
        simple.palletPositionNo = data.palletPositionNo;
        simple.ccsPalletNo = data.ccsPalletNo;
        simple.partModelLength = data.partModelLength;
        return simple;
    }
    /**
     * 由于更换托盘不是普通的数据类型，是数组类型，写入时特殊写入
     */
    public void writeChangePallet(S7Connector connector,S7Serializer serializer,ChangePalletS7 changePalletS7,int db,int origin_address){
        // 先尝试发送简化版本
        ChangePalletS7 simpleData = createSimpleVersion(changePalletS7);
        serializer.store(simpleData,db,origin_address);
        // 然后分批发送复杂部分
        if (changePalletS7.partModels != null) {
            sendStringArraySafely(connector,changePalletS7.partModels, db, origin_address + 68, 38);
        }
        if (changePalletS7.partModelQtys != null) {
            sendIntArraySafely(connector,changePalletS7.partModelQtys, db, origin_address + 468);
        }
    }
}
