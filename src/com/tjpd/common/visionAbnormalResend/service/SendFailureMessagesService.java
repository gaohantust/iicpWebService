package com.tjpd.common.visionAbnormalResend.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.visionAbnormalResend.dao.SendFailureMessagesDao;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SendFailureMessagesService extends BaseService<SendFailureMessages> {
    @Autowired
    private SendFailureMessagesDao sendFailureMessagesDao;
    @Override
    public BaseDao<SendFailureMessages> getDao() {
        return sendFailureMessagesDao;
    }

    public List<Map<String, Object>> getSendFailureInfo() {
         return sendFailureMessagesDao.getSendFailureInfo();
    }

    public void deleteByBusinessKey(String businessKey){
        sendFailureMessagesDao.deleteByBusinessKey(businessKey);
    }

    /**
     *
     * @param send_to_system 对方系统
     * @param toJSONString 发送内容
     * @param firstSentTime 首次发送时间
     * @param interfaceUrl url
     * @param urlId  urlId
     * @param sendNum 是否需要重发 0否 1是
     * @param sentTimes 已重发次数
     * @param business_key 业务主键
     * @param trigger_interface_id 触发数据接口编号   当前报文发送成功后需要启动的数据接口，为空串表示无需触发其它接口
     */
    public void addFailuerMessage(Integer send_to_system,String toJSONString,Date firstSentTime,String interfaceUrl,String urlId,Integer sendNum,Integer sentTimes,String business_key,String trigger_interface_id,String logStationNo,Map<String,Object> keyFieldsMap) {
        SendFailureMessages sendFailureMessages = new SendFailureMessages();
        sendFailureMessages.setSend_to_system(send_to_system);//11:分拣系统与中控系统
        sendFailureMessages.setInterface_id(urlId);//接口id
        sendFailureMessages.setPending_content(toJSONString);//发送内容
        sendFailureMessages.setPending_url(interfaceUrl);//发送到地址
        sendFailureMessages.setFirst_sent_time(firstSentTime);//首次发送时间
        sendFailureMessages.setNeed_send(sendNum);//是否需要重发
        sendFailureMessages.setSent_times(sentTimes);//已重发次数
        sendFailureMessages.setBusiness_key(business_key);//业务主键
        sendFailureMessages.setTrigger_interface_id(trigger_interface_id);
        sendFailureMessages.setStation_no1(logStationNo);
        if (keyFieldsMap == null){
            keyFieldsMap = new HashMap<String,Object>();
        }
        keyFieldsMap.remove("ERROR");
        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
        super.save(sendFailureMessages);
    }

    public void addFailuerMessage(String id,Integer send_to_system,String toJSONString,Date firstSentTime,String interfaceUrl,String urlId,Integer sendNum,Integer sentTimes,String business_key,String trigger_interface_id,String logStationNo,Map<String,Object> keyFieldsMap) {
        SendFailureMessages sendFailureMessages = new SendFailureMessages();
        sendFailureMessages.setSend_to_system(send_to_system);//11:分拣系统与中控系统
        sendFailureMessages.setInterface_id(urlId);//接口id
        sendFailureMessages.setPending_content(toJSONString);//发送内容
        sendFailureMessages.setPending_url(interfaceUrl);//发送到地址
        sendFailureMessages.setFirst_sent_time(firstSentTime);//首次发送时间
        sendFailureMessages.setNeed_send(sendNum);//是否需要重发
        sendFailureMessages.setSent_times(sentTimes);//已重发次数
        sendFailureMessages.setBusiness_key(business_key);//业务主键
        sendFailureMessages.setTrigger_interface_id(trigger_interface_id);
        sendFailureMessages.setStation_no1(logStationNo);
        sendFailureMessages.setId(id);
        if (keyFieldsMap == null){
            keyFieldsMap = new HashMap<String,Object>();
        }
        keyFieldsMap.remove("ERROR");
        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
        super.save(sendFailureMessages);
    }

    public void deleteByBusinessKeyAndPendingContent(String pallet_position_no) {
        sendFailureMessagesDao.deleteByBusinessKeyAndPendingContent(pallet_position_no);
    }
}
