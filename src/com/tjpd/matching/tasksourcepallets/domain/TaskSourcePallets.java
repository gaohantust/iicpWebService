package com.tjpd.matching.tasksourcepallets.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * @author zhangyong
 * @date 2023/9/26 14:09
 */
@Table(name = "task_source_pallets")
@Entity
@org.hibernate.annotations.Table(appliesTo="task_source_pallets",comment="生产任务来料托盘表")
public class TaskSourcePallets extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="来料托盘编号",order=1)
    private String source_pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="来料托盘位置编号",order=10)
    private String source_pallet_position_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="来料托盘中控编号",order=20)
    private String source_ccs_pallet_no;

    @Column(nullable = true)
    @ColumnExt(comment="来料托盘执行状态(-1初始，0未执行，1执行中)",order=30)
    private Integer source_pallet_status;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="预规划状态:0未规划，1已规划（已插入规划表），2已完成（新规划托盘已呼叫）",order=31)
    private Integer preplan_status;


    @Column(nullable = true,length = 40)
    @ColumnExt(comment="任务编号",order=40)
    private String task_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="目标托盘编号",order=50)
    private String target_pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="三级工位编号",order=60)
    private String station_no3;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="二级工位编号",order=70)
    private String station_no2;

    public Integer getPreplan_status() {
        return preplan_status;
    }

    public void setPreplan_status(Integer preplan_status) {
        this.preplan_status = preplan_status;
    }

    public String getSource_pallet_no() {
        return source_pallet_no;
    }

    public void setSource_pallet_no(String source_pallet_no) {
        this.source_pallet_no = source_pallet_no;
    }

    public String getSource_pallet_position_no() {
        return source_pallet_position_no;
    }

    public void setSource_pallet_position_no(String source_pallet_position_no) {
        this.source_pallet_position_no = source_pallet_position_no;
    }

    public String getSource_ccs_pallet_no() {
        return source_ccs_pallet_no;
    }

    public void setSource_ccs_pallet_no(String source_ccs_pallet_no) {
        this.source_ccs_pallet_no = source_ccs_pallet_no;
    }

    public Integer getSource_pallet_status() {
        return source_pallet_status;
    }

    public void setSource_pallet_status(Integer source_pallet_status) {
        this.source_pallet_status = source_pallet_status;
    }

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getTarget_pallet_no() {
        return target_pallet_no;
    }

    public void setTarget_pallet_no(String target_pallet_no) {
        this.target_pallet_no = target_pallet_no;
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

}
