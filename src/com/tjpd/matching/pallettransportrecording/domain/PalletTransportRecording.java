package com.tjpd.matching.pallettransportrecording.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import org.springframework.stereotype.Repository;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * @author hanyubao
 */
@Table(name = "pallet_transport_recording")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_transport_recording",comment="托盘转运记录表")
public class PalletTransportRecording extends BusinessEntity {

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "任务编号", order = 1)
    private String task_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "托盘编号", order = 10)
    private String pallet_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "托盘中控编号", order = 20)
    private String ccs_pallet_no;

    @Column(nullable = true)
    @ColumnExt(comment = "托盘用途", order = 30)
    private Integer pallet_purpose;//1来料托盘，2目标托盘

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "转出二级工位编号", order = 40)
    private String from_station_no2;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "转入二级工位编号", order = 50)
    private String to_station_no2;//目标区域是缓存区或人工区时此字段为空

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "转入三级工位编号", order = 55)
    private String to_station_no3;//目标区域是缓存区或人工区时此字段为空

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "转入工位托盘位置编号", order = 60)
    private String pallet_position_no;

    @Column(nullable = true)
    @ColumnExt(comment = "托盘转运状态", order = 70)
    private Integer status;//1等待转运到缓存区，2缓存区转运中，3等待转运到目标工位，4目标工位转运中，5等待转运到人工工位，6人工工位转运中，7 需人工工位转运到目标工位

    @Column(nullable = true)
    @ColumnExt(comment = "已发送转运次数", order = 80)
    private Integer sent_count;

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getPallet_no() {
        return pallet_no;
    }

    public void setPallet_no(String pallet_no) {
        this.pallet_no = pallet_no;
    }

    public String getCcs_pallet_no() {
        return ccs_pallet_no;
    }

    public void setCcs_pallet_no(String ccs_pallet_no) {
        this.ccs_pallet_no = ccs_pallet_no;
    }

    public Integer getPallet_purpose() {
        return pallet_purpose;
    }

    public void setPallet_purpose(Integer pallet_purpose) {
        this.pallet_purpose = pallet_purpose;
    }

    public String getFrom_station_no2() {
        return from_station_no2;
    }

    public void setFrom_station_no2(String from_station_no2) {
        this.from_station_no2 = from_station_no2;
    }

    public String getTo_station_no2() {
        return to_station_no2;
    }

    public void setTo_station_no2(String to_station_no2) {
        this.to_station_no2 = to_station_no2;
    }

    public String getTo_station_no3() {
        return to_station_no3;
    }

    public void setTo_station_no3(String to_station_no3) {
        this.to_station_no3 = to_station_no3;
    }

    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getSent_count() {
        return sent_count;
    }

    public void setSent_count(Integer sent_count) {
        this.sent_count = sent_count;
    }
}
