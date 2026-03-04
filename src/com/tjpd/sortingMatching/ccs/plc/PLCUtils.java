package com.tjpd.sortingMatching.ccs.plc;


import com.tjpd.sortingMatching.ccs.plc.dbBlocks.PalletReady;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.DaveArea;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.S7Connector;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.S7Serializer;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.factory.S7ConnectorFactory;
import com.tjpd.sortingMatching.ccs.plc.s7connector.api.factory.S7SerializerFactory;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

public class PLCUtils {
//Java读写操作西门子S7系列PLC
//https://blog.csdn.net/pnoter/article/details/90231852

//    public static void main(String[] args) throws IOException {
//        String ip = "192.168.1.25"; // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
//        int port = 102; //PLC端口，默认端口号
//        int slot = 1; //PLC插槽
//        int rack = 0; //PLC机架
//        int timeout = 10000; // PLC连接超时限制
//
//        S7Connector connector = connect(ip,port,rack,slot,timeout);
//        S7Serializer serializer = S7SerializerFactory.buildSerializer(connector);
//        PlcStopOrRecover plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, 21, 90);
//        plcStopOrRecover.status = 0;
//        plcStopOrRecover.stopOrRecover = 10;
//        plcStopOrRecover.scope=100;
//        serializer.store(plcStopOrRecover, 21, 90);
//        plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, 21, 90);
//        System.out.println(plcStopOrRecover);
//        releaseConnection(connector);
//        // 创建线程
//        Thread thread = new Thread(new Runnable() {
//            @Override
//            public void run() {
//                String ip = "192.168.1.25"; // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
//                int port = 102; //PLC端口，默认端口号
//                int slot = 1; //PLC插槽
//                int rack = 0; //PLC机架
//                int timeout = 10000; // PLC连接超时限制
//
//                S7Connector connector = connect(ip,port,rack,slot,timeout);
//                System.out.println("线程1获取的连接地址"+connector);
//                S7Serializer serializer = S7SerializerFactory.buildSerializer(connector);
////                PlcStopOrRecover plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, 21, 90);
//
//                if (connector != null) {
//                    System.out.println("plc连接成功 读取线程等待");
//                }
//                try {
//                    Thread.sleep(15000);
//                    releaseConnection(connector);
//                } catch (InterruptedException e) {
//                    throw new RuntimeException(e);
//                }
//            }
//        });
//        // 启动线程
//        thread.start();
//
//        Thread thread2 = new Thread(new Runnable() {
//            @Override
//            public void run() {
//                try {
//                    Thread.sleep(5000);
//                } catch (InterruptedException e) {
//                    throw new RuntimeException(e);
//                }
//                String ip = "192.168.1.25"; // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
//                int port = 102; //PLC端口，默认端口号
//                int slot = 1; //PLC插槽
//                int rack = 0; //PLC机架
//                int timeout = 10000; // PLC连接超时限制
//
//                S7Connector connector = connect(ip,port,rack,slot,timeout);
//                System.out.println("线程2获取的连接地址"+connector);
//
//                S7Serializer serializer = S7SerializerFactory.buildSerializer(connector);
//                PlcStopOrRecover plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, 21, 90);
//                System.out.println("读取："+plcStopOrRecover.toString());
//
//
//
//                for (int i = 0; i < 100; i++) {
//                    try {
//                        Thread.sleep(1000);
//                    } catch (InterruptedException e) {
//                        throw new RuntimeException(e);
//
//                    }
//                    plcStopOrRecover.status = 0;
//                    plcStopOrRecover.stopOrRecover = i;
//                    plcStopOrRecover.scope = i;
//                    serializer.store(plcStopOrRecover,21,90);
//                    System.out.println("写入："+plcStopOrRecover.toString());
//                    plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, 21, 90);
//                    System.out.println("读取："+plcStopOrRecover.toString());
//                }
//                releaseConnection(connector);
//
//            }
//        });
//        thread2.start();
//
//    }
//
//
//    public static synchronized S7Connector connect(String plc_ip, int plc_port, int plc_rack, int plc_slot, int connect_timeout) {
//        S7ConnectorLock.lock();
//
//        return getConnection(plc_ip, plc_port, plc_rack, plc_slot, connect_timeout);
//
//    }
//
//    // 当资源释放时调用此方法
//    public static void releaseConnection(S7Connector connector) {
//
//        try {
//            if (connector != null) {
//                try {
//                    connector.close();
//                } catch (IOException e) {
//                    // 处理异常
//                } finally {
//                    connector = null; // 释放连接并解锁
//                }
//            }
//        } finally {
//            S7ConnectorLock.unlock();
//        }
//    }
//
//    private static S7Connector getConnection(String plc_ip, int plc_port, int plc_rack, int plc_slot, int connect_timeout) {
//        // 连接逻辑...
//        return S7ConnectorFactory
//                .buildTCPConnector()
//                .withHost(plc_ip)
//                .withPort(plc_port)
//                .withRack(plc_rack) //optional
//                .withSlot(plc_slot) //optional
//                .withTimeout(connect_timeout) //optional
//                .build(); // 返回已建立连接的对象
//    }


    private static final AtomicInteger connectionRefCount = new AtomicInteger(0);//共享连接计数器
    private static volatile S7Connector sharedConnector = null;//共享连接
    private static volatile long lastConnectionTime = 0L;//共享连接初始化时间
    private static final int CONNECT_TIMEOUT_MS = 60000; // 设置你的连接超时时间（例如：10秒）
    private static final ReentrantLock releaseLock = new ReentrantLock();//释放锁
    private static final ReentrantLock connectLock = new ReentrantLock();//连接锁


//    public static void main(String[] args) {
//        Thread thread = new Thread(new Runnable() {
//            @Override
//            public void run() {
//                String ip = "192.168.1.25"; // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
//                int port = 102; //PLC端口，默认端口号
//                int slot = 1; //PLC插槽
//                int rack = 0; //PLC机架
//                int timeout = 10000; // PLC连接超时限制
//
//
//                try {
//                    for (int i = 0; i < 100000; i++) {
//                        Thread.sleep(100);
//                        sharedConnector = connect(ip,port,rack,slot,timeout);
//                        S7Serializer serializer = S7SerializerFactory.buildSerializer(sharedConnector);
//                        if (sharedConnector != null) {
//                            System.out.println("线程1，plc连接成功第"+i+"次,地址"+sharedConnector);
//                        }
//
//                        SteelThickness steelThickness = serializer.dispense(SteelThickness.class, 21, 0);
//                        System.out.println("线程1读取数据"+steelThickness.toString());
//                        releaseConnection();
//                    }
//                } catch (Exception e) {
//                    throw new RuntimeException(e);
//                }
//            }
//        });
//        // 启动线程
//        thread.start();
//
//        Thread thread3 = new Thread(new Runnable() {
//            @Override
//            public void run() {
//                String ip = "192.168.1.25"; // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
//                int port = 102; //PLC端口，默认端口号
//                int slot = 1; //PLC插槽
//                int rack = 0; //PLC机架
//                int timeout = 10000; // PLC连接超时限制
//
//                try {
//                    for (int i = 0; i < 100000; i++) {
//                        Thread.sleep(100);
//                        sharedConnector = connect(ip,port,rack,slot,timeout);
//                        S7Serializer serializer = S7SerializerFactory.buildSerializer(sharedConnector);
//                        if (sharedConnector != null) {
//                            System.out.println("线程,3，plc连接成功第"+i+"次,地址"+sharedConnector);
//                        }
//                        PlcStopOrRecover  plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, 21, 90);
//                        System.out.println("线程3读取数据"+plcStopOrRecover.toString());
//                        releaseConnection();
//                    }
//                } catch (Exception e) {
//                    throw new RuntimeException(e);
//                }
//            }
//        });
//        // 启动线程
//        thread3.start();
//
//        Thread thread2 = new Thread(new Runnable() {
//            @Override
//            public void run() {
//                try {
//                    String ip = "192.168.1.25"; // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
//                    int port = 102; //PLC端口，默认端口号
//                    int slot = 1; //PLC插槽
//                    int rack = 0; //PLC机架
//                    int timeout = 10000; // PLC连接超时限制
//
//
//
//                    for (int i = 0; i < 100000; i++) {
//                        try {
//                            Thread.sleep(100);
//                        } catch (InterruptedException e) {
//                            throw new RuntimeException(e);
//
//                        }
//                        sharedConnector = connect(ip,port,rack,slot,timeout);
//                        if (sharedConnector != null) {
//                            System.out.println("线程,2，plc连接成功第"+i+"次,地址"+sharedConnector);
//                        }
//                        S7Serializer serializer = S7SerializerFactory.buildSerializer(sharedConnector);
//                        PlcStopOrRecover plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, 21, 90);
//
//                        plcStopOrRecover.status = 0;
//                        plcStopOrRecover.stopOrRecover = i;
//                        plcStopOrRecover.scope = i;
//                        serializer.store(plcStopOrRecover,21,90);
//                        System.out.println("线程2第"+i+"次写入："+plcStopOrRecover.toString());
//                        plcStopOrRecover = serializer.dispense(PlcStopOrRecover.class, 21, 90);
//                        System.out.println("线程2第"+i+"次获取2："+plcStopOrRecover.toString());
//                        releaseConnection();
//                    }
//                } catch (Exception e) {
//                    throw new RuntimeException(e);
//                }
//
//
//            }
//        });
//        thread2.start();
//
//        Thread thread4 = new Thread(new Runnable() {
//            @Override
//            public void run() {
//                try {
//                    String ip = "192.168.1.25"; // PLC IP,连接PLC的主机与PLC要同网段，例如 192.168.0.35
//                    int port = 102; //PLC端口，默认端口号
//                    int slot = 1; //PLC插槽
//                    int rack = 0; //PLC机架
//                    int timeout = 10000; // PLC连接超时限制
//
//                    for (int i = 0; i < 100000; i++) {
//                        Thread.sleep(100);
//                        sharedConnector = connect(ip,port,rack,slot,timeout);
//                        if (sharedConnector != null) {
//                            System.out.println("线程4，plc连接成功第"+i+"次,地址"+sharedConnector);
//                        }
//                        S7Serializer serializer = S7SerializerFactory.buildSerializer(sharedConnector);
//                        SteelThickness steelThickness = serializer.dispense(SteelThickness.class, 21, 0);
//                        steelThickness.status = 0;
//                        steelThickness.stationNo = i+"";
//                        steelThickness.thickness = i+1;
//                        steelThickness.steelMaterial = i+2+"";
//                        serializer.store(steelThickness,21,0);
//                        System.out.println("线程4第"+i+"次写入："+steelThickness.toString());
//                        steelThickness = serializer.dispense(SteelThickness.class, 21, 0);
//                        System.out.println("线程4第"+i+"次获取2："+steelThickness.toString());
//                        releaseConnection();
//                    }
//                } catch (Exception e) {
//                    throw new RuntimeException(e);
//                }
//
//
//            }
//        });
//        thread4.start();
//
//    }
//public static void main(String[] args) {
//    String ip = "192.168.1.25";
//    int port = 102;
//    int slot = 1;
//    int rack = 0;
//    int timeout = 10000;
//    try {
//        S7Connector connect = connect(ip,port,rack,slot,timeout);
//        if (connect != null){
//            S7Serializer serializer = S7SerializerFactory.buildSerializer(connect);
//            PalletReady palletReady = serializer.dispense(PalletReady.class, 121, 1386);
//            palletReady.isStacking = 1;
//            serializer.store(palletReady,121,1386);
//        }
//    }catch (Exception e){
//        e.printStackTrace();
//    }
//
//}
    public static synchronized S7Connector connect(String plc_ip, int plc_port, int plc_rack, int plc_slot, int connect_timeout) {
        connectLock.lock();
        try {
            if (sharedConnector == null) {
                // 连接逻辑...
                sharedConnector = S7ConnectorFactory
                        .buildTCPConnector()
                        .withHost(plc_ip)
                        .withPort(plc_port)
                        .withRack(plc_rack) //optional
                        .withSlot(plc_slot) //optional
                        .withTimeout(CONNECT_TIMEOUT_MS) //optional
                        .build();
                // 初始化当前共享连接初始化时间
                lastConnectionTime = System.currentTimeMillis();
            }else {
                releaseLock.lock();
                try {
                    if (releaseLock.isHeldByCurrentThread()){
                        //sharedConnector 不是空说明有其他线程正在使用共享连接
                        //首先判断当前时间与上次连接时间的间隔是否超过 CONNECT_TIMEOUT_MS/4*3
                        long l = System.currentTimeMillis() - lastConnectionTime;
                       // System.out.println("共享连接已经使用时长："+l+"ms");
                        if (l > CONNECT_TIMEOUT_MS/6*4) {
                           // System.out.println("即将超出连接时长，等待所有共享连接线程处理完毕重新建立新的连接");
                            if (connectionRefCount.get()==0) {
                                if (sharedConnector !=null){
                                    try {
                                        sharedConnector.close();
                                    } catch (IOException e) {
                                        throw new RuntimeException(e);
                                    }
                                    sharedConnector = null;
                                }
                                //重新建立共享连接
                                sharedConnector = S7ConnectorFactory
                                        .buildTCPConnector()
                                        .withHost(plc_ip)
                                        .withPort(plc_port)
                                        .withRack(plc_rack) //optional
                                        .withSlot(plc_slot) //optional
                                        .withTimeout(CONNECT_TIMEOUT_MS) //optional
                                        .build();
                                // 初始化当前共享连接初始化时间
                                lastConnectionTime = System.currentTimeMillis();
                               // System.out.println("重新建立共享连接");
                            }
                        }
                    }
                }catch (Exception e){
                    throw new RuntimeException(e);
                }finally {
                    releaseLock.unlock();
                }
            }
            connectionRefCount.incrementAndGet();
           // System.out.println("共享连接已经使用数量："+connectionRefCount.get()+"个");
        } catch (RuntimeException e) {
            throw new RuntimeException(e);
        } finally {
            connectLock.unlock();

        }
        return sharedConnector; // 返回已建立连接的对象
    }
    public static synchronized void releaseConnection( ) {
        releaseLock.lock();
        connectionRefCount.decrementAndGet();
        try {
            connectLock.lock();
            if (connectLock.isHeldByCurrentThread()){
               // System.out.println("释放链接时==共享连接已经使用数量："+connectionRefCount.get()+"个");
                if (connectionRefCount.get()==0) {
                    try {
                        if (sharedConnector !=null){
                            sharedConnector.close();
                        }
                        sharedConnector = null;
                        lastConnectionTime = 0;
                      //  System.out.println("共享连接使用完成释放资源");
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            releaseLock.unlock();
            connectLock.unlock();
        }
    }

///**
// * 连接PLC
// * @param plc_ip    IP
// * @param plc_port  端口
// * @param plc_rack  机架
// * @param plc_slot  插槽
// * @param connect_timeout  超时
// * @return
// */
//    public static S7Connector connect(String plc_ip, int plc_port, int plc_rack, int plc_slot, int connect_timeout){
//        if (connector == null) {
//            connector = S7ConnectorFactory
//                    .buildTCPConnector()
//                    .withHost(plc_ip)
//                    .withPort(plc_port)
//                    .withRack(plc_rack) //optional
//                    .withSlot(plc_slot) //optional
//                    .withTimeout(connect_timeout) //optional
//                    .build();
//        }
//
//    	return connector;
//
//    }

    public static int readPLCInt(S7Connector connector, int db_num, int offest){
        byte[] bs = connector.read(DaveArea.DB, db_num, 2, offest);
        int high = bs[0];
        int low = bs[0 + 1];
        int ret =(high << 8 & 0xFF00) | (low & 0xFF);
        return  ret;
    }

    public static int readPLCDint(S7Connector connector, int db_num, int offest){
        byte[] bs = connector.read(DaveArea.DB, db_num, 4, offest);
        int high = bs[0];
        int middle1 = bs[1];
        int middle2 = bs[2];
        int low = bs[3];
        int ret = ((high << 24) & 0xFF000000) | ((middle1 << 16) & 0x00FF0000) | ((middle2 << 8) & 0x0000FF00) | ((low << 0) & 0x000000FF);
        // int ret = (high << 24 & 0xFF00) | (middle1 << 16 & 0xFF00) | (middle2 << 8 & 0xFF00) | (low & 0xFF);

        // int ret =(high << 8 & 0xFF00) | (low & 0xFF);
        return  ret;
    }

    public static boolean readPLCBoolean(S7Connector connector, int db_num, int offest){
        byte[] bs = connector.read(DaveArea.DB, db_num, 2, offest);
        if(bs[0]==0){
            return  false;
        }else {
            return  true;
        }
    }

    public static String readPLCString(S7Connector connector, int db_num, int offest){
      //System.out.println("readPLCString begin");
        byte[] bs = connector.read(DaveArea.DB, db_num, 256, offest);
      //System.out.println("readPLCString mid");
      //System.out.println("db_num=="+db_num);
      //System.out.println("offest=="+offest);
        byte[] bytes = new byte[bs.length-2];
        int y= bs[1]+2;
        for (int i = 2;i<bs.length;i++){
            if(y>i){
                bytes[i-2]=bs[i];
            }else {
                break;
            }
        }
        return  new String(bytes);
    }

    public static void writePLCInt(S7Connector connector, int db_num, int offest, int value){
        //System.out.println("into offest==="+offest);
        byte[] targets = new byte[2];
        targets[0] = (byte) (value >> 8 & 0xFF);
        targets[1] = (byte) (value & 0xFF);
        connector.write(DaveArea.DB, db_num, offest, targets);
        //System.out.println("into offest end==="+offest);
    }

    public static void writePLCDint(S7Connector connector, int db_num, int offest, int value){
        //System.out.println("into offest==="+offest);
        byte[] targets = new byte[4];
        targets[0] = (byte) (value >> 8 & 0xFF);
        targets[1] = (byte) (value >> 16 & 0xFF);
        targets[2] = (byte) (value >> 24 & 0xFF);
        targets[3] = (byte) (value & 0xFF);
        connector.write(DaveArea.DB, db_num, offest, targets);
        //System.out.println("into offest end==="+offest);
    }

    public static void writePLCDint2(S7Connector connector, int db_num, int offest, int value){
        //System.out.println("into offest==="+offest);
        byte[] targets = new byte[4];
        targets[0] = (byte) (value >> 24 & 0xFF);
        targets[1] = (byte) (value >> 16 & 0xFF);
        targets[2] = (byte) (value >> 8 & 0xFF);
        targets[3] = (byte) (value & 0xFF);
        connector.write(DaveArea.DB, db_num, offest, targets);
        //System.out.println("into offest end==="+offest);
    }

    public static void writePLCBoolean(S7Connector connector, int db_num, int offest, boolean value){
        byte[] targets = new byte[2];
        if(value){
            targets[0]=1;
            targets[1]=0;
        }else {
            targets[0]=0;
            targets[1]=0;
        }
        connector.write(DaveArea.DB, db_num, offest, targets);
    }

    public static void writePLCString(S7Connector connector, int db_num, int offest, String value){
        byte[] bytes =StringtoBytes(value);
        connector.write(DaveArea.DB, db_num, offest, bytes);
    }

    public static int byte2ToUnsignedShort(byte[] bytes, int off) {
        int high = bytes[off];
        int low = bytes[off + 1];
        return (high << 8 & 0xFF00) | (low & 0xFF);
    }
    /**
        * short整数转换为2字节的byte数组
        *
        * @param s
        *      short整数
        * @return byte数组
        */
    public static byte[] unsignedShortToByte2(int s) {
        byte[] targets = new byte[2];
        targets[0] = (byte) (s >> 8 & 0xFF);
        targets[1] = (byte) (s & 0xFF);
        return targets;
    }
    public static String toHexString(byte[] byteArray) {
        if (byteArray == null || byteArray.length < 1){
            throw new IllegalArgumentException("this byteArray must not be null or empty");
        }
        final StringBuilder hexString = new StringBuilder();
        for (int i = 0; i < byteArray.length; i++) {
            if ((byteArray[i] & 0xff) < 0x10) {//0~F前面不零
                hexString.append("0");
                hexString.append(Integer.toHexString(0xFF & byteArray[i]));
            }
        }
        return hexString.toString().toLowerCase();
    }

    public static String bytes2HexString(byte[] b) {
        String a = "";
        byte[] bytes = new byte[b.length-2];
        int y= b[1]+2;
        for (int i = 2;i<b.length;i++){
            if(y>i){
                bytes[i-2]=b[i];
            }else {
                break;
            }
        }
        return new String(bytes);
    }

    public static byte[] StringtoBytes(String a){
        byte[] b=new byte[a.length()+2];
        int length = a.length();
        b[0]=-2;
        b[1]= (byte) length;
        byte[] bytes = a.getBytes();
        for (int i = 0; i < bytes.length; i++) {
            b[i+2]=bytes[i];
        }
        return  b;
    }
    // 创建符合 Siemens S7 格式的字符串字节数组
    public static byte[] createS7String(String text, int totalLength) {
        byte[] result = new byte[totalLength];

        // 第一个字节：最大长度（不包括头部）
        result[0] = (byte) (totalLength - 2);

        // 第二个字节：实际长度
        int actualLength = Math.min(text.length(), totalLength - 2);
        result[1] = (byte) actualLength;

        // 字符串内容（使用 ISO-8859-1 编码）
        byte[] textBytes = text.getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(textBytes, 0, result, 2, Math.min(textBytes.length, totalLength - 2));

        // 剩余部分填充 0
        if (totalLength > textBytes.length + 2) {
            Arrays.fill(result, textBytes.length + 2, totalLength, (byte) 0);
        }

        return result;
    }

	/**
	 *PLC中可以创建多个数据块 
	 * 测试数据块DB2：第一层
	 * 
	 * @author janny
	 *
	 */
    public static class DB2
	{
		@S7Variable(type= S7Type.WORD, byteOffset=0)
		public int Static_1;
		
		@S7Variable(type= S7Type.DWORD, byteOffset=2)
		public long Static_2;
		
		@S7Variable(type= S7Type.BOOL, byteOffset=6, bitOffset = 0)
		public boolean Static_3;

		@S7Variable(type= S7Type.BOOL, byteOffset=6, bitOffset = 1)
		public boolean Static_4;
		
		@S7Variable(type= S7Type.DATE, byteOffset=8)
		public Date Static_5;
		
		@S7Variable(type= S7Type.STRUCT, byteOffset=10, arraySize=2)
		public StructArrayTest[] Static_6;
		
		@S7Variable(type= S7Type.REAL, byteOffset=22)
		public double Static_7;
		

		@S7Variable(type= S7Type.STRUCT, byteOffset=30)
		public PartStruct Static_13;
		
	}
    
  //测试数据块DB2：第二层 struct 数组
    public static class StructArrayTest
	{
		@S7Variable(type= S7Type.DWORD, byteOffset=0)
		public long ry;
		
		@S7Variable(type= S7Type.BOOL, byteOffset=4)
		public boolean nam;
		
	}
    
    //测试数据块DB2：第二层 struct
    public static class PartStruct
	{
		@S7Variable(type= S7Type.WORD, byteOffset=0)
		public int sort_no;
		
		@S7Variable(type= S7Type.STRING, byteOffset=2, size=20)
		public String part_name;
		
	}

}
