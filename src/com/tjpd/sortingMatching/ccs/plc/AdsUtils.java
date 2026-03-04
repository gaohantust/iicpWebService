package com.tjpd.sortingMatching.ccs.plc;

import com.tjpd.platform.exception.AdsException;
import com.tjpd.platform.util.Global;
import de.beckhoff.jni.Convert;
import de.beckhoff.jni.JNIByteBuffer;
import de.beckhoff.jni.tcads.AdsCallDllFunction;
import de.beckhoff.jni.tcads.AmsAddr;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * ADS通信PLC 工具类
 */
public class AdsUtils {

    private final static Logger logger = LoggerFactory.getLogger(AdsUtils.class);
    private static final int BUFF_LENGTH_MAX = 81;
    public static volatile long exception_code = 0;
    public static JNIByteBuffer hdlBuff = new JNIByteBuffer(4);

    /**
     * 获取AmsAddr
     */
    public static AmsAddr getAmsAddr(String netId, int port) throws Exception {
        AmsAddr addr = new AmsAddr();
        addr.setNetIdStringEx(netId);
        addr.setPort(port);
        return addr;
    }

    void test() throws Exception {
        long l=0;
        try{
            AmsAddr addr = getAmsAddr("192.168.1.253.1.1",801);
            l = AdsCallDllFunction.adsPortOpenEx();
            Thread.sleep(2000);

            String PLC_VAR = "";
            int[] plcAddress = new int[3];
            //整形
            PLC_VAR = "startSortTask_status";
            plcAddress = getPlcAddress(l,addr,PLC_VAR);
            setIntValue(l,addr, plcAddress, 1);
            System.out.println(getIntValue(l,addr, plcAddress));

        /*    //双精度
            PLC_VAR = ".doubleText";
            plcAddress = getPlcAddress(l,addr,PLC_VAR);
            setDoubleValue(l,addr, plcAddress, 9999.123456);
            System.out.println(getDoubleValue(l,addr, plcAddress));

            //字符串
            PLC_VAR = ".strText";
            plcAddress = getPlcAddress(l,addr,PLC_VAR);
            setStringValue(l,addr, plcAddress, "J231122HG78512asdfghjkl12345678901234567890");
            System.out.println(getStringValue(l,addr, plcAddress));*/
        }catch (AdsException e){
            System.out.println("异常信息："+e.getMessage());
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            // Close communication
            AdsCallDllFunction.adsPortCloseEx(l);
        }
    }

    public static void main(String[] args) throws Exception{
        for(int i=0;i<5;i++){
            new AdsUtils().test();
        }
    }

    /**
     * 读取变量地址信息
     * @param PLC_VAR
     * @param addr
     * @return
     */
    public static int[] getPlcAddress(long l,AmsAddr addr, String PLC_VAR) throws AdsException{
        PLC_VAR = Global.adsAddressPre + PLC_VAR;
        int [] address = new int[3];
        JNIByteBuffer symbolInfoBuff = new JNIByteBuffer(BUFF_LENGTH_MAX);
        JNIByteBuffer symbolBuff = new JNIByteBuffer(PLC_VAR.getBytes());
        long err = AdsCallDllFunction.adsSyncReadWriteReqEx2(l,addr, AdsCallDllFunction.ADSIGRP_SYM_INFOBYNAME, 0x0,
                symbolInfoBuff.getUsedBytesCount(), symbolInfoBuff, symbolBuff.getUsedBytesCount(), symbolBuff,0);
        if(err!=0) {
            throw new AdsException(err,"ADS通信PLC工具类AdsUtils   getPlcAddress Error: 0x"+ Long.toHexString(err));
        }else{
            byte[] bArr = symbolInfoBuff.getByteArray();
            ByteBuffer wrapped = ByteBuffer.wrap(bArr);
            wrapped.order(ByteOrder.LITTLE_ENDIAN);
            int group = wrapped.getInt();
            address[0] = group;
            int offset = wrapped.getInt();
            address[1] = offset;
            int len = wrapped.getInt();
            address[2] = len;
        }
        return address;
    }

    /**
     * 写int变量
     * @param plc_var
     * @param value
     */
    public static int getIntValue(long l,AmsAddr addr, int [] plcAddress) throws AdsException{
        JNIByteBuffer dataBuff = new JNIByteBuffer(16);
        long err = AdsCallDllFunction.adsSyncReadReqEx2(l,addr, plcAddress[0], plcAddress[1], plcAddress[2], dataBuff,0);
        if(err!=0) {
            throw new AdsException(err,"ADS通信PLC工具类AdsUtils   getIntValue Error: 0x"+ Long.toHexString(err));
        }
        ByteBuffer wrapped2 = ByteBuffer.wrap(dataBuff.getByteArray());
        wrapped2.order(ByteOrder.LITTLE_ENDIAN);
        return wrapped2.getShort();
    }

    /**
     *  读取字符串变量
     * @param plc_var
     * @return
     */
    public static String getStringValue(long l,AmsAddr addr,int [] plcAddress) throws AdsException{

        /*byte[] byteArr = new byte[4];
        byteArr = hdlBuff.getByteArray();
        int symHandle = Convert.ByteArrToInt(byteArr);*/
        // read variable by handle
        JNIByteBuffer databuff = new JNIByteBuffer(BUFF_LENGTH_MAX);
        long err = AdsCallDllFunction.adsSyncReadReqEx2(l,addr, plcAddress[0], plcAddress[1], plcAddress[2], databuff,0);
        if(err!=0) {
            throw new AdsException(err,"ADS通信PLC工具类AdsUtils   getStringValue Error: 0x"+ Long.toHexString(err));
        }
        byte[] byteArr1 = new byte[81];
        byteArr1 = databuff.getByteArray();
        return Convert.ByteArrToString(byteArr1);
    }

    /**
     * 读取double变量
     * @param plc_var
     * @return
     */
    public static double getDoubleValue(long l,AmsAddr addr,int [] plcAddress) throws AdsException{
        JNIByteBuffer dataBuff = new JNIByteBuffer(BUFF_LENGTH_MAX);
        long err = AdsCallDllFunction.adsSyncReadReqEx2(l,addr, plcAddress[0], plcAddress[1], plcAddress[2], dataBuff,0);
        if(err!=0) {
            throw new AdsException(err,"ADS通信PLC工具类AdsUtils   getDoubleValue Error: 0x"+ Long.toHexString(err));
        }
        ByteBuffer wrapped2 = ByteBuffer.wrap(dataBuff.getByteArray());
        wrapped2.order(ByteOrder.LITTLE_ENDIAN);
        return wrapped2.getDouble();
    }

    /**
     * 写int变量
     * @param plc_var
     * @param value
     */
    public static void setIntValue(long l,AmsAddr addr, int [] plcAddress, int value) throws AdsException{
        JNIByteBuffer dataBuff = new JNIByteBuffer(4);
        byte[] bytes = Convert.IntToByteArr(value);
        JNIByteBuffer symBuff = new JNIByteBuffer(bytes);
        long err = AdsCallDllFunction.adsSyncWriteReqEx(l,addr,
                plcAddress[0],
                plcAddress[1],
                4,
                symBuff);
        if(err!=0) {
            throw new AdsException(err,"ADS通信PLC工具类AdsUtils   setIntValue Error: 0x"+ Long.toHexString(err));
        }
    }

    /**
     * 写double变量
     * @param plc_var
     * @param value
     */
    public static void setDoubleValue(long l,AmsAddr addr,int [] plcAddress,double value) throws AdsException{
        JNIByteBuffer dataBuff = new JNIByteBuffer(8);
        byte[] bytes = Convert.DoubleToByteArr(value);
        JNIByteBuffer symBuff = new JNIByteBuffer(bytes);
        long err = AdsCallDllFunction.adsSyncWriteReqEx(l,addr,
                plcAddress[0],
                plcAddress[1],
                8,
                symBuff);
        if(err!=0) {
            throw new AdsException(err,"ADS通信PLC工具类AdsUtils   setDoubleValue Error: 0x"+ Long.toHexString(err));
        }
    }

    /**
     * 写字符串变量
     * @param plc_var
     * @param value
     */
    public static void setStringValue(long l,AmsAddr addr,int [] plcAddress,String value) throws AdsException{
        JNIByteBuffer dataBuff = new JNIByteBuffer(81);
        byte[] bytes = Convert.StringToByteArr(value,true);
        JNIByteBuffer symBuff = new JNIByteBuffer(bytes);
        long err = AdsCallDllFunction.adsSyncWriteReqEx(l,addr,
                plcAddress[0],
                plcAddress[1],
                81,
                symBuff);
        if(err!=0) {
            throw new AdsException(err,"ADS通信PLC工具类AdsUtils   setStringValue Error: 0x"+ Long.toHexString(err));
        }
    }
}
