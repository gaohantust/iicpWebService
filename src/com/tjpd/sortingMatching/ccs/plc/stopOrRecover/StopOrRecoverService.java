package com.tjpd.sortingMatching.ccs.plc.stopOrRecover;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.PlcStopOrRecover;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnStopOrRecover;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.StopOrRecover;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import com.tjpd.sortingMatching.ccs.plc.virtualPalletReady.VirtualPalletReadyController;
import com.tjpd.sortingMatching.ccs.stopOrRecoverLine.service.StopOrRecoverLineService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class StopOrRecoverService {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualPalletReadyController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private  ReadWrite readWrite;
    @Autowired
    private CasingService casingService;
    @Autowired
    private StopOrRecoverLineService stopOrRecoverLineService;

    /**
     * 1.11.从PLC接收停线或恢复反馈
     *入参：stop_or_recover 1停线或2恢复、scope范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）、error_code 异常码
     * @param stop_or_recover 1停线或2恢复
     * @param scope 范围（1整线；2：机器人小件输送线；3：桁架中大件输送线
     * @param error_code 异常码
     * @param interface_en_name
     * @param connector
     * @param serializer
     */
    public void returnStopOrRecover(int stop_or_recover, int scope, int error_code, String interface_en_name) {
        //（1）根据入参作为关键字生成日志，
        // 如果成功“从PLC【接收停线或恢复反馈】成功”。如果失败“从PLC【接收停线或恢复反馈】失败”+原因描述。
        String logStationNo = "XTJK";
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("STATUS",1);
        linkedHashMap.put("STOPORRECOVER",stop_or_recover);
        linkedHashMap.put("ERRORCODE",scope);
        linkedHashMap.put("DETAIL","总线PLC接收到停线或恢复信号后，反馈接收情况");

        try {
            //（2）组装map，状态改为0，异常码默认0调用“写入PLC数据方法”复位。
            ReturnStopOrRecover returnStopOrRecover = new ReturnStopOrRecover();
            returnStopOrRecover.status = 0;
            returnStopOrRecover.errorCode = error_code;
            returnStopOrRecover.stopOrRecover = stop_or_recover;
            returnStopOrRecover.scope = scope;
            String toJSONString = JSON.toJSONString(returnStopOrRecover, SerializerFeature.WriteMapNullValue);
            Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
            readWrite.writeS7PLC(interface_en_name,map,logStationNo);
            String logMsg = "从总线PLC接收【接收停线或恢复情况】接收成功";
            log.info(logService.formatMap(logMsg, logStationNo, null, linkedHashMap));
        } catch (Exception e) {

            String logMsg = "从总线PLC接收【接收停线或恢复情况】接收失败";
            log.error(logService.formatMap(logMsg, logStationNo, null, linkedHashMap));
        }

    }


    /**
     * 1.10.向PLC发送停线或恢复信号
     * stop_or_recover 1停线或2恢复、scope范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）
     * @param stop_or_recover 1停线或2恢复
     * @param scope 范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）
     */
    public boolean stopOrRecover(Integer stop_or_recover,Integer scope){
        //组装map数据，状态为1，停线或恢复，范围组织报文，调用“写入PLC数据方法”向PLC发送停线或恢复信号。
        //（1）组装map数据，状态为1、托盘位置编号、分拣批次号，调用“写入PLC数据方法”向PLC写入数据。
        String logStationNo = "XTJK";
        try {
            StopOrRecover stopOrRecover = new StopOrRecover();
            stopOrRecover.status = 1;
            stopOrRecover.stopOrRecover = stop_or_recover;
            stopOrRecover.scope = scope;

            String toJSONString = JSON.toJSONString(stopOrRecover, SerializerFeature.WriteMapNullValue);
            Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
            readWrite.writeS7PLC("stopOrRecover",map,logStationNo);
        } catch (Exception e) {

            return false;
        }

        return true;
    }

    /**
     * 1.12.从PLC接收PLC停线或恢复信号
     * stop_or_recover 1停线或2恢复、scope范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）
     * @param stop_or_recover 1停线或2恢复
     * @param scope  范围（1整线；2：机器人小件输送线；3：桁架中大件输送线；）
     * @param interface_en_name
     */
    public void plcStopOrRecover(int stop_or_recover, int scope, String interface_en_name){
        //①　如果系统码为其他，其次组织报文（报文内容为指令，范围，一级工位（空字符串），调用方传入2）
        // ，调用“接收停线/恢复信号”接口。获取发送 URL。传入“1117”，调用“调取缓存数据通用方法”获取URL,没有接口URL 地址无需调用。生成错误日志。
        IicpRequestBody iicpRequestBody = new IicpRequestBody();
        iicpRequestBody.setRequest_code("1117");
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("command",stop_or_recover);
        jsonObject.put("scope",scope);
        iicpRequestBody.setRequest_data(jsonObject);
        iicpRequestBody.setRequest_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
        String interfaceUrl = casingService.getInterfaceUrl("1117");
        if (StringUtils.isEmpty(interfaceUrl)){
            log.error(logService.formatMap("从PLC接收【PLC停线或恢复信号】失败，没有获取到接口地址", "XTJK", null, null));
        }else {
            IicpResponseBody iicpResponseBody = casingService.sendMESReportPost(interfaceUrl, iicpRequestBody, interface_en_name);
            log.info(logService.formatMap("从PLC接收【PLC停线或恢复信号】成功", "XTJK", null, null));
        }

        //组装map，状态改为0，调用“写入PLC数据方法”复位
        String logStationNo = "XTJK";
        PlcStopOrRecover plcStopOrRecover = new PlcStopOrRecover();
        plcStopOrRecover.status = 0;
        plcStopOrRecover.stopOrRecover = stop_or_recover;
        plcStopOrRecover.scope = scope;

        String toJSONString = JSON.toJSONString(plcStopOrRecover, SerializerFeature.WriteMapNullValue);
        Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
        readWrite.writeS7PLC(interface_en_name,map,logStationNo);
    }
}
