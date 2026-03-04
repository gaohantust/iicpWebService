package com.tjpd.common.visionAbnormalResend.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.*;
import java.util.Date;

@Table(name = "send_failure_messages")
@Entity
@org.hibernate.annotations.Table(appliesTo = "send_failure_messages", comment = "发送失败报文记录表")
public class SendFailureMessages extends BusinessEntity {

    /*
    *   11:分拣系统与中控系统
        21:分拣系统与视觉系统
        31：分拣系统与小中控系统
        41：分拣系统与PDA
        51：小中控系统与PLC
        * 52：小中控系统与中控系统
61:配盘合盘系统与中控系统
62:配盘合盘系统与视觉系统
63:配盘合盘系统与小中控系统

    * */
    @Column(nullable = true)
    @ColumnExt(comment = "对方系统", order = 1)
    private int send_to_system;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "数据接口编号", order = 10)
    private String interface_id;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "一级工位", order = 11)
    private String station_no1;

    @Column(nullable = true, length = 1000)
    @ColumnExt(comment = "关键字文本信息", order = 12)
    private String key_fields;

    @Column(nullable = true, length = 60)
    @ColumnExt(comment = "业务主键", order = 20)
    private String business_key;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "触发数据接口编号", order = 30)
    private String trigger_interface_id;

    @Column(nullable = true, length = 4000)
    @ColumnExt(comment = "待发送内容", order = 40)
    private String pending_content;

    @Column(nullable = true, length = 500)
    @ColumnExt(comment = "发送到地址", order = 50)
    private String pending_url;

    @Column(nullable = true)
    @ColumnExt(comment = "是否需要重发", order = 60)
    private int need_send;

    @Column(nullable = true)
    @ColumnExt(comment = "首次发送时间", order = 70)
    private Date first_sent_time;

    @Column(nullable = true)
    @ColumnExt(comment = "最后发送时间", order = 80)
    private Date last_sent_time;

    @Column(nullable = true)
    @ColumnExt(comment = "已重发次数", order = 90)
    private int sent_times;


    public String getStation_no1() {
        return station_no1;
    }

    public void setStation_no1(String station_no1) {
        this.station_no1 = station_no1;
    }

    public String getKey_fields() {
        return key_fields;
    }

    public void setKey_fields(String key_fields) {
        this.key_fields = key_fields;
    }

    public int getSend_to_system() {
        return send_to_system;
    }

    public void setSend_to_system(int send_to_system) {
        this.send_to_system = send_to_system;
    }

    public String getInterface_id() {
        return interface_id;
    }

    public void setInterface_id(String interface_id) {
        this.interface_id = interface_id;
    }

    public String getBusiness_key() {
        return business_key;
    }

    public void setBusiness_key(String business_key) {
        this.business_key = business_key;
    }

    public String getTrigger_interface_id() {
        return trigger_interface_id;
    }

    public void setTrigger_interface_id(String trigger_interface_id) {
        this.trigger_interface_id = trigger_interface_id;
    }

    public String getPending_content() {
        return pending_content;
    }

    public void setPending_content(String pending_content) {
        this.pending_content = pending_content;
    }

    public String getPending_url() {
        return pending_url;
    }

    public void setPending_url(String pending_url) {
        this.pending_url = pending_url;
    }

    public int getNeed_send() {
        return need_send;
    }

    public void setNeed_send(int need_send) {
        this.need_send = need_send;
    }

    public Date getFirst_sent_time() {
        return first_sent_time;
    }

    public void setFirst_sent_time(Date first_sent_time) {
        this.first_sent_time = first_sent_time;
    }

    public Date getLast_sent_time() {
        return last_sent_time;
    }

    public void setLast_sent_time(Date last_sent_time) {
        this.last_sent_time = last_sent_time;
    }

    public int getSent_times() {
        return sent_times;
    }

    public void setSent_times(int sent_times) {
        this.sent_times = sent_times;
    }
}
