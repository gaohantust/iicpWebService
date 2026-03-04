package com.tjpd.iicp.log;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 使用日志服务框架客户端的示例代码
 *
 * @author icerain
 * 2022-11-9
 */
public class WrittingLogSample {
    protected final static Logger log = LoggerFactory.getLogger(WrittingLogSample.class);

    private LogService logService = new LogService();

    /**
     * 输出格式化的日志信息
     */
    public WrittingLogSample() {
        // 工位编号（物理工位，一级工位） TZJX：图纸解析 A304：3D分拣工位1 TPGH：托盘更换 XTXH：心跳信号
        String stationNo = "AFJ01";
        // 数据报文
        String data = "{\"key1\":123,\"key2\":\"abc\"}";
        // 关键字段map
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        keyFieldsMap.put("steel_station_no", "AGW007");
        keyFieldsMap.put("plate_no", "STL0001"); // 单钢板工位验证数据接口使用此钢板编号
        keyFieldsMap.put("plate_no", new String[]{"STL0001", "STL0002"}); // 双钢板工位验证数据接口使用此钢板编号

        //
        // 开发人员使用的日志
        //
        // 1.对于经常出现问题的关键数据接口（比如返回托盘位置信息、保存结果），在接口处理开始记录带关键字段的开发人员DEBUG日志。 - 记录数据接口开始处理
        log.debug(logService.formatMap("", stationNo, keyFieldsMap));
        //
        // 2.在一个请求过程中，打印调试级别的关键功能块的中间变量值
        //   这种方式生成的日志不会显示在监控中心页面中，开发人员只能通过日志文件查看
        //   这个例子演示使用占位符组织日志内容
        log.debug("调试变量 num={}", 123);
        log.debug("调试变量 num={}, str = {}", 123, "字符串值");
        //
        // 3.在业务处理抛出异常时，打印异常堆栈信息 这种方式生成的日志不会显示在监控中心页面中，开发人员只能通过日志文件查看
        log.error("", new java.io.IOException("模拟一个IO异常"));

        //
        // 现场技术支持人员使用的日志
        //
        // 4.对于每个发送和接收的数据接口均记录带数据报文和关键字段的前台日志。发送或接收成功后记录INFO日志，发送或接收错误后记录ERROR日志。
        // 5.对于向视觉写入的报文文件，如果第一次写文件失败记录WARN日志，然后再发送一次。如果第二次还是写文件失败，记录ERROR日志。日志要带数据报文和关键字段。
        //   对于向PLC写入数据，如果第一次写数据失败记录WARN日志，然后再写入一次。如果第二次还是写数据失败，记录ERROR日志。日志要带数据报文和关键字段。
        //
        // 记录现场技术支持人员查看的一般信息 - 向视觉子系统发送成功
        log.info(logService.formatMap("已向视觉子系统成功【发送开始分拣钢板概要信息】", stationNo, data, keyFieldsMap));
        // 记录现场技术支持人员查看的警告信息（不包含数据报文内容） - 向视觉子系统前几次发送失败
        log.warn(logService.formatMap("向视觉子系统第x次【发送开始分拣钢板概要信息】写文件失败", stationNo, keyFieldsMap));
        // 记录现场技术支持人员查看的错误信息 - 向视觉子系统最后一次发送失败
        log.error(logService.formatMap("向视觉子系统【发送开始分拣钢板概要信息】写文件失败", stationNo, data, keyFieldsMap));

        //
        // 开发人员使用的日志
        //
        // 6.对于经常出现问题的关键数据接口（比如返回托盘位置信息、保存结果），在接口处理完成时记录带关键字段的开发人员DEBUG日志，记录业务数据处理消耗时间
        //
        keyFieldsMap.put("plate_no", "STL0001");
        log.debug(logService.formatMap("结束处理【发送开始分拣钢板概要信息】", stationNo, 100L, keyFieldsMap));


        //
        // 心跳检测信号日志
        //
        // 7.自动检测PLC工作状况，只在PLC工作状态改变时记录日志
        //
        String xtxhStationNo = "XTJK"; // 心跳信号工位编号
        // 心跳信号关键字段map
        Map<String, Object> xtxhKeyFieldsMap = new LinkedHashMap<String, Object>();
        xtxhKeyFieldsMap.put("subsystem_no", "1#PLC"); // PLC编号（唯一识别编号）
        xtxhKeyFieldsMap.put("kepserver_ip", "192.168.1.100");
        xtxhKeyFieldsMap.put("reg_addr", "5");
        log.info(logService.formatMap("转运托盘的PLC数据交互正常", xtxhStationNo, xtxhKeyFieldsMap));
        log.error(logService.formatMap("转运托盘的PLC数据交互未获得正常结果", xtxhStationNo, xtxhKeyFieldsMap));


//        for (int i=0; i<2000; i++) {
//            log.debug("这是第{}个日志 日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志日志", i);
//            try { Thread.sleep(100); } catch (InterruptedException e) {}
//        }
        try { Thread.sleep(200); } catch (InterruptedException e) {}
    }

    public static void main(String[] args) {
        new WrittingLogSample();
    }

}