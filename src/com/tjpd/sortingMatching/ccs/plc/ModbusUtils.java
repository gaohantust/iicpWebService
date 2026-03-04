package com.tjpd.sortingMatching.ccs.plc;


import com.serotonin.modbus4j.ModbusFactory;
import com.serotonin.modbus4j.ModbusMaster;
import com.serotonin.modbus4j.code.DataType;
import com.serotonin.modbus4j.exception.ErrorResponseException;
import com.serotonin.modbus4j.exception.ModbusInitException;
import com.serotonin.modbus4j.exception.ModbusTransportException;
import com.serotonin.modbus4j.ip.IpParameters;
import com.serotonin.modbus4j.locator.BaseLocator;
import com.serotonin.modbus4j.msg.*;
import com.tjpd.platform.util.StringUtils;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Modbus 工具类
 */
public class ModbusUtils {

    /**
     * 工厂
     */
    static ModbusFactory modbusFactory;

    static Map<String,ModbusMaster> masterMap;
    static {
        if(modbusFactory == null){
            modbusFactory = new ModbusFactory();
        }
    }
    static {
        if(masterMap == null){
            masterMap = new LinkedHashMap<String,ModbusMaster>();
        }
    }


    /**
     * 获取master
     * @return
     */
    public static ModbusMaster getMaster(String ip,int port) throws ModbusInitException {
        ModbusMaster master = masterMap.get(ip + port);

        if(master == null){
            IpParameters ipParameters = new IpParameters();
            ipParameters.setHost(ip);
            ipParameters.setPort(port);

            master = modbusFactory.createTcpMaster(ipParameters, true);
            master.init();
            masterMap.put(ip+port,master);
            return master;
        }
        return master;
    }


    /**
     * 读取线圈开关状态数据  0x01
     * @param slaveId
     * @param offset
     * @return
     * @throws ModbusInitException
     * @throws ModbusTransportException
     * @throws ErrorResponseException
     */
    public static Boolean readCoilStatus(int slaveId,int offset,ModbusMaster master) throws ModbusInitException, ModbusTransportException, ErrorResponseException {
        BaseLocator<Boolean> coilStatus = BaseLocator.coilStatus(slaveId, offset);
        Boolean res = master.getValue(coilStatus);
        return res;
    }

    /**
     * 读离散输入寄存器状态数据  0x02
     * @param slaveId
     * @param offset
     * @return
     * @throws ModbusInitException
     * @throws ModbusTransportException
     * @throws ErrorResponseException
     */
    public static Boolean inputStatus(int slaveId,int offset,ModbusMaster master) throws ModbusInitException, ModbusTransportException, ErrorResponseException {
        BaseLocator<Boolean> inputStatus = BaseLocator.inputStatus(slaveId, offset);
        Boolean res = master.getValue(inputStatus);
        return res;
    }





    /**
     * 读输入寄存器数据   0x04
     * @param slaveId
     * @param offset
     * @param dataType 数据类型,来自com.serotonin.modbus4j.code.DataType
     * @return
     * @throws ModbusInitException
     * @throws ModbusTransportException
     * @throws ErrorResponseException
     */
    public static Number inputRegister(int slaveId, int offset, int dataType,ModbusMaster master) throws ModbusInitException, ModbusTransportException, ErrorResponseException {
        BaseLocator<Number> inputRegister = BaseLocator.inputRegister(slaveId, offset, dataType);
        Number value = master.getValue(inputRegister);
        return value;
    }


    /**
     * 写线圈开关状态数据  0x05
     * @param slaveId
     * @param offset
     * @param status
     * @return
     * @throws ModbusTransportException
     * @throws ModbusInitException
     */
    public static Boolean writeCoilStatus(int slaveId,int offset,boolean status,ModbusMaster master) throws ModbusTransportException, ModbusInitException {
        boolean coilValue = status;
        WriteCoilRequest coilRequest = new WriteCoilRequest(slaveId, offset, coilValue);
        WriteCoilResponse coilResponse = (WriteCoilResponse) master.send(coilRequest);
        return !coilResponse.isException();
    }


    /**
     * 写单个保持寄存器数据 0x06
     * @param slaveId
     * @param offset
     * @param vlaue
     * @return
     * @throws ModbusTransportException
     * @throws ModbusInitException
     */
    public static Boolean writeRegister(int slaveId,int offset,int vlaue,ModbusMaster master) throws ModbusTransportException, ModbusInitException {
        WriteRegisterRequest registerRequest = new WriteRegisterRequest(slaveId,offset,vlaue);
        WriteRegisterResponse registerResponse = (WriteRegisterResponse) master.send(registerRequest);
        return !registerResponse.isException();

    }

    /**
     * 写线圈开关状态数据【多】  0x0f
     * @param slaveId
     * @param offset
     * @param booleans
     * @return
     * @throws ModbusTransportException
     * @throws ModbusInitException
     */
    public static Boolean writeCoils(int slaveId,int offset,boolean[] booleans,ModbusMaster master) throws ModbusTransportException, ModbusInitException {
        WriteCoilsRequest writeCoils = new WriteCoilsRequest(slaveId, offset, booleans);
        WriteCoilsResponse coilsResponse = (WriteCoilsResponse) master.send(writeCoils);
        return !coilsResponse.isException();
    }


    /**
     * 写保存寄存器数据【多】  0x10
     * @param slaveId
     * @param offset
     * @param nums
     * @return
     * @throws ModbusTransportException
     * @throws ModbusInitException
     */
    public static Boolean writeRegisters(int slaveId,int offset,short[] nums,ModbusMaster master) throws ModbusTransportException, ModbusInitException {
        WriteRegistersRequest writeRegisters = new WriteRegistersRequest(slaveId, offset, nums);
        WriteRegistersResponse registersResponse = (WriteRegistersResponse) master.send(writeRegisters);
        return !registersResponse.isException();
    }


    /**
     * 根据类型写数据（如:写入Float类型的模拟量、Double类型模拟量、整数类型Short、Integer、Long）
     *
     * @param value    写入值
     * @param dataType com.serotonin.modbus4j.code.DataType
     * BINARY: 二进制数据类型。
     * TWO_BYTE_INT_UNSIGNED: 无符号的两个字节整数数据类型（16位）。
     * TWO_BYTE_INT_SIGNED: 有符号的两个字节整数数据类型（16位）。
     * FOUR_BYTE_INT_UNSIGNED: 无符号的四个字节整数数据类型（32位）。
     * FOUR_BYTE_INT_SIGNED: 有符号的四个字节整数数据类型（32位）。
     * FOUR_BYTE_FLOAT: 单精度浮点数数据类型（32位浮点数）。
     * EIGHT_BYTE_INT_UNSIGNED: 无符号的八个字节整数数据类型（64位）。
     * EIGHT_BYTE_INT_SIGNED: 有符号的八个字节整数数据类型（64位）。
     * EIGHT_BYTE_FLOAT: 双精度浮点数数据类型（64位浮点数）
     */
    public static void writeHoldingRegister(ModbusMaster master,int slaveId, int offset, Number value, int dataType)
            throws ModbusTransportException, ErrorResponseException, ModbusInitException {
        // 类型
        BaseLocator<Number> locator = BaseLocator.holdingRegister(slaveId, offset, dataType);

        master.setValue(locator, value);
    }

    /**
     * 读保持寄存器数据  0x03 (Float类型的模拟量、Double类型模拟量、整数类型Short、Integer、Long)
     * @param slaveId
     * @param offset
     * @param dataType  数据类型,来自com.serotonin.modbus4j.code.DataType
     *                  BINARY: 二进制数据类型。
     *       TWO_BYTE_INT_UNSIGNED: 无符号的两个字节整数数据类型（16位）。
     *       TWO_BYTE_INT_SIGNED: 有符号的两个字节整数数据类型（16位）。
     *       FOUR_BYTE_INT_UNSIGNED: 无符号的四个字节整数数据类型（32位）。
     *       FOUR_BYTE_INT_SIGNED: 有符号的四个字节整数数据类型（32位）。
     *       FOUR_BYTE_FLOAT: 单精度浮点数数据类型（32位浮点数）。
     *       EIGHT_BYTE_INT_UNSIGNED: 无符号的八个字节整数数据类型（64位）。
     *       EIGHT_BYTE_INT_SIGNED: 有符号的八个字节整数数据类型（64位）。
     *       EIGHT_BYTE_FLOAT: 双精度浮点数数据类型（64位浮点数）
     * @return
     * @throws ModbusInitException
     * @throws ModbusTransportException
     * @throws ErrorResponseException
     */
    public static Number readHoldingRegister(int slaveId, int offset, int dataType,ModbusMaster master,boolean isResetValue) throws ModbusInitException, ModbusTransportException, ErrorResponseException {
        BaseLocator<Number> holdingRegister = BaseLocator.holdingRegister(slaveId, offset, dataType);
        Number value = master.getValue(holdingRegister);
        if (isResetValue){
            // 重置保持寄存器的值为默认值
            master.setValue(holdingRegister, 0);
        }

        return value;
    }

    /**
     * 重置保存寄存器的值
     * @param slaveId
     * @param offset
     * @param dataType
     * @param master
     */
    public static void resetHoldingRegister(int slaveId, int offset, int dataType,ModbusMaster master) throws ErrorResponseException, ModbusTransportException {
        BaseLocator<Number> holdingRegister = BaseLocator.holdingRegister(slaveId, offset, dataType);
        master.setValue(holdingRegister, 0);
    }


    public static void resetHoldingRegister(ModbusMaster master, int slaveId, int start, int length) throws ModbusTransportException {
        //         重置字符串寄存器的值为默认值
        short[] resetValues = new short[length];
        for (int i = 0; i < length; i++) {
            resetValues[i] = 0; // 将0替换为你想要设定的默认值
        }
        WriteRegistersRequest writeRequest = new WriteRegistersRequest(slaveId, start, resetValues);
        WriteRegistersResponse writeResponse = (WriteRegistersResponse) master.send(writeRequest);
        if (writeResponse.isException()) {
            throw new RuntimeException("Modbus response exception: " + writeResponse.getExceptionCode());
        }

    }

    public static String readStringRegisters(ModbusMaster master, int slaveId, int start, int length, Charset cs,boolean isResetValue)
            throws ModbusTransportException{
        ReadHoldingRegistersRequest request = new ReadHoldingRegistersRequest(slaveId, start, length * 2); // 每个字符占两个字节
        ReadHoldingRegistersResponse response = (ReadHoldingRegistersResponse) master.send(request);
        if (response.isException()) {
            throw new RuntimeException("Modbus response exception: " + response.getExceptionCode());
        }

        short[] data = response.getShortData();

        byte[] bytes = new byte[length * 2];
        for (int i = 0; i < length; i++) {
            bytes[i * 2] = (byte) ((data[i] >> 8) & 0xFF); // 高位字节
            bytes[i * 2 + 1] = (byte) (data[i] & 0xFF);    // 低位字节
        }
        if (isResetValue){
            //         重置字符串寄存器的值为默认值
            short[] resetValues = new short[length];
            for (int i = 0; i < length; i++) {
                resetValues[i] = 0; // 将0替换为你想要设定的默认值
            }
            WriteRegistersRequest writeRequest = new WriteRegistersRequest(slaveId, start, resetValues);
            WriteRegistersResponse writeResponse = (WriteRegistersResponse) master.send(writeRequest);
            if (writeResponse.isException()) {
                throw new RuntimeException("Modbus response exception: " + writeResponse.getExceptionCode());
            }
        }

//        Charset cs = StandardCharsets.UTF_8; // 指定字符集
        String value = new String(bytes, cs);
        StringBuilder sb = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (c != '\u0000') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static void writeStringRegisters(ModbusMaster master, int slaveId, int start, String value, Charset cs)
            throws ModbusTransportException {
        if(StringUtils.isEmpty(value)){
            return;
        }

        byte[] bytes = value.getBytes(cs);

        // 创建一个short数组，将字节数组中的每两个字节转换为一个short值
        short[] data = new short[(int) Math.ceil((double) bytes.length / 2)];
        for (int i = 0; i < bytes.length; i += 2) {
            if (i == bytes.length - 1) {
                // 最后一个字节，只转换一个字节（高位为0）
                data[i / 2] = (short) ((bytes[i] & 0xFF) << 8);
            } else {
                // 转换两个字节（高位和低位）
                data[i / 2] = (short) (((bytes[i] & 0xFF) << 8) | (bytes[i + 1] & 0xFF));
            }
        }

        WriteRegistersRequest request = new WriteRegistersRequest(slaveId, start, data);
        WriteRegistersResponse response = (WriteRegistersResponse) master.send(request);
        if (response.isException()) {
            throw new RuntimeException("Modbus response exception: " + response.getExceptionCode());
        }
    }
    public static void main(String[] args) throws ModbusInitException, ModbusTransportException, ErrorResponseException {

        ModbusMaster master = ModbusUtils.getMaster("127.0.0.1", 502);
        int status = 1;
        String  taskNo = "M001-TEST003";
        String  casingModel = "TEST003";
        String  stationNo2 = "A22A00";
        Double  steel_x_offset = 100.00;
        Double  steel_y_offset = 1001.00;
        Double  steel_angle_offset = 90.00;
        //{
        //    "interfaceName":"startSortTask",
        //    "status":1,
        //    "taskNo":"1000",
        //    "casingModel":"test1",
        //    "stationNo2":"1000",
        //    "steel_x_offset":100,
        //    "steel_y_offset":1000,
        //    "steel_angle_offset":90
        //}
//        ModbusUtils.writeHoldingRegister(master,1,0,status, DataType.TWO_BYTE_INT_SIGNED);
//        ModbusUtils.writeStringRegisters(master,1,1,taskNo,StandardCharsets.UTF_8);
//        ModbusUtils.writeStringRegisters(master,1,21,casingModel,StandardCharsets.UTF_8);
//        ModbusUtils.writeStringRegisters(master,1,41,stationNo2,StandardCharsets.UTF_8);
//        ModbusUtils.writeHoldingRegister(master,1,51,steel_x_offset, DataType.EIGHT_BYTE_INT_SIGNED);
//        ModbusUtils.writeHoldingRegister(master,1,59,steel_y_offset, DataType.EIGHT_BYTE_INT_SIGNED);
//        ModbusUtils.writeHoldingRegister(master,1,67,steel_angle_offset, DataType.EIGHT_BYTE_INT_SIGNED);

        Number number = ModbusUtils.readHoldingRegister(1, 0, DataType.TWO_BYTE_INT_SIGNED, master,true);
        String value0 = ModbusUtils.readStringRegisters(master, 1, 1, 20, StandardCharsets.UTF_8,true);
        String value = ModbusUtils.readStringRegisters(master, 1, 21, 20, StandardCharsets.UTF_8,true);
        String value1 = ModbusUtils.readStringRegisters(master, 1, 41, 10, StandardCharsets.UTF_8,true);
        Number number1 = ModbusUtils.readHoldingRegister(1, 51, DataType.EIGHT_BYTE_INT_SIGNED, master,true);
        Number number2 = ModbusUtils.readHoldingRegister(1, 59, DataType.EIGHT_BYTE_INT_SIGNED, master,true);
        Number number3 = ModbusUtils.readHoldingRegister(1, 67, DataType.EIGHT_BYTE_INT_SIGNED, master,true);


        System.out.println(number.intValue());
        System.out.println(value0);
        System.out.println(value);
        System.out.println(value1);
        System.out.println(number1.doubleValue());
        System.out.println(number2.doubleValue());
        System.out.println(number3.doubleValue());





        //写数字
        ModbusUtils.writeHoldingRegister(master,1,0,1, DataType.TWO_BYTE_INT_SIGNED);
        //读数字
        System.out.println(ModbusUtils.readHoldingRegister(1, 0, DataType.TWO_BYTE_INT_SIGNED, master,true));

        //写字符串
        ModbusUtils.writeStringRegisters(master,1,20,"abc", StandardCharsets.UTF_8);
        //读字符串
        System.out.println(ModbusUtils.readStringRegisters(master, 1, 20, 10, StandardCharsets.UTF_8,true));
    }



}
