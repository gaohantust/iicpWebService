package com.tjpd.sortingMatching.ccs.receivePLCStopOrRecover.service;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.fault.damain.Fault;
import com.tjpd.common.fault.service.FaultService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.UUIDGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ReceivePLCStopOrRecoverService {

    @Autowired
    private FaultService faultService;
    public IicpResponseBody dataProcessing(JSONObject jsonObject) {
        //（1）存入“故障表”数据，故障等级为3高，其他为空。
        Fault fault = new Fault();
        fault.setId(UUIDGenerator.getUUID());
        fault.setFault_priority(3);
        faultService.save(fault);

        //（2）组织报文。调用“启用或停用工位”公共方法。


        return null;
    }
}
