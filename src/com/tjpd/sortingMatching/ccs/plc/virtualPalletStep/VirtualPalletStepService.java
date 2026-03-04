package com.tjpd.sortingMatching.ccs.plc.virtualPalletStep;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.ReturnVirtualPalletStep;
import com.tjpd.sortingMatching.ccs.plc.dbBlocks.VirtualPalletStep;
import com.tjpd.sortingMatching.ccs.plc.plcTimingRead.ReadWrite;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class VirtualPalletStepService {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualPalletStepService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private ReadWrite readWrite;
    /**
     * 从PLC接收虚拟托盘步进情况
     * @param pallet_position_nos 托盘位置编号（多个以逗号分割）
     * @param sort_batch_nos 分拣批次号（多个以逗号分割）
     * @param error_code 异常码
     * @param interface_en_name
     * @param connector
     * @param serializer
     * @return
     */
    public boolean returnVirtualPalletStep(String pallet_position_nos, String sort_batch_nos, int error_code, String interface_en_name) {
        String logStationNo = "XTJK";
        String logMsg = "";
        //（1）如果入参异常码为1异常，生成日志，
        // “从PLC（接收虚拟托盘步进）数据异常。”，
        // 否则生成日志“从PLC（接收虚拟托盘步进）数据正常。”。
        if (error_code == 1){
            //（2）写入成功时，生成日志“内部中控系统向PLC发送【钢板厚度】成功”，返回true。
            logMsg = "从PLC（接收虚拟托盘步进）数据异常。";
            log.error(logService.formatMap(logMsg, logStationNo, "", null));
        }else {
            logMsg = "从PLC（接收虚拟托盘步进）数据正常。";
            log.info(logService.formatMap(logMsg, logStationNo, "", null));
        }
        //组装map数据，状态为0、托盘位置编号为空、分拣批次号为空、异常码为0，调用“写入PLC数据方法”向PLC写入数据复位
        ReturnVirtualPalletStep returnVirtualPalletStep = new ReturnVirtualPalletStep();
        returnVirtualPalletStep.status = 0;
        returnVirtualPalletStep.palletPositionNos = null;
        returnVirtualPalletStep.sortBatchNos = null;
        returnVirtualPalletStep.errorCode = 0;
        String toJSONString = JSON.toJSONString(returnVirtualPalletStep, SerializerFeature.WriteMapNullValue);
        Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
        readWrite.writeS7PLC(interface_en_name,map,logStationNo);
        return true;
    }

    /**
     * 向PLC发送虚拟托盘步进
     * @param pallet_position_nos
     * @param sort_batch_nos
     * @return
     */
    public boolean virtualPalletStep(String pallet_position_nos, String sort_batch_nos) {
        String logStationNo = "XTJK";
        //（1）组装map数据，状态为1、托盘位置编号、分拣批次号，调用“写入PLC数据方法”向PLC写入数据。
        try {
            VirtualPalletStep virtualPalletStep = new VirtualPalletStep();
            virtualPalletStep.status = 1;
            virtualPalletStep.palletPositionNos = pallet_position_nos;
            virtualPalletStep.sortBatchNos = sort_batch_nos;
            String toJSONString = JSON.toJSONString(virtualPalletStep, SerializerFeature.WriteMapNullValue);
            Map<String,Object> map = JSON.parseObject(toJSONString,new TypeReference<Map<String,Object>>(){});
            return readWrite.writeS7PLC("virtualPalletStep",map,logStationNo);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


}
