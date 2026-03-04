package com.tjpd.matching.tasktargetpallets.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
/**
 * @author hanyubao
 */
@Table(name = "task_target_pallets")
@Entity
@org.hibernate.annotations.Table(appliesTo="task_target_pallets",comment="生产任务目标托盘表")
public class TaskTargetPallets extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="目标托盘编号",order=1)
    private String target_pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="目标托盘位置编号",order=10)
    private String target_pallet_position_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="目标托盘中控编号",order=20)
    private String target_ccs_pallet_no;

    @Column(nullable = true)
    @ColumnExt(comment="目标托盘执行状态(-1初始，0未执行，1执行中 2已完成)",order=30)
    private Integer target_pallet_status;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=40)
    private String task_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="三级工位编号",order=50)
    private String station_no3;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="二级工位编号",order=60)
    private String station_no2;

    @Column(nullable = true)
    @ColumnExt(comment="托盘就绪角度",order=60)
    private Double pallet_ready_angle;

    @Column(nullable = true)
    @ColumnExt(comment="是否转运后第一次使用",order=70)
    private Integer is_first_use;

    public String getTarget_pallet_no() {
        return target_pallet_no;
    }

    public void setTarget_pallet_no(String target_pallet_no) {
        this.target_pallet_no = target_pallet_no;
    }

    public String getTarget_pallet_position_no() {
        return target_pallet_position_no;
    }

    public void setTarget_pallet_position_no(String target_pallet_position_no) {
        this.target_pallet_position_no = target_pallet_position_no;
    }

    public String getTarget_ccs_pallet_no() {
        return target_ccs_pallet_no;
    }

    public void setTarget_ccs_pallet_no(String target_ccs_pallet_no) {
        this.target_ccs_pallet_no = target_ccs_pallet_no;
    }

    public Integer getTarget_pallet_status() {
        return target_pallet_status;
    }

    public void setTarget_pallet_status(Integer target_pallet_status) {
        this.target_pallet_status = target_pallet_status;
    }

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getStation_no3() {
        return station_no3;
    }

    public void setStation_no3(String station_no3) {
        this.station_no3 = station_no3;
    }

    public String getStation_no2() {
        return station_no2;
    }

    public void setStation_no2(String station_no2) {
        this.station_no2 = station_no2;
    }

    public Double getPallet_ready_angle() {
        return pallet_ready_angle;
    }

    public void setPallet_ready_angle(Double pallet_ready_angle) {
        this.pallet_ready_angle = pallet_ready_angle;
    }

    public Integer getIs_first_use() {
        return is_first_use;
    }

    public void setIs_first_use(Integer is_first_use) {
        this.is_first_use = is_first_use;
    }
}
