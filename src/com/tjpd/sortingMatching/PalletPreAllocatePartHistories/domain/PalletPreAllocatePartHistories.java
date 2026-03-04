package com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;
import java.util.Objects;


@Table(name = "pallet_pre_allocate_part_histories")
@Entity
@org.hibernate.annotations.Table(appliesTo = "pallet_pre_allocate_part_histories", comment = "托盘预分配工件历史表")
public class PalletPreAllocatePartHistories extends BusinessEntity {
//
    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "任务编号", order = 1)
    private String task_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "图纸型号", order = 10)
    private String casing_model;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "工件型号", order = 20)
    private String part_model;

    @Column(nullable = true)
    @ColumnExt(comment = "工件序号", order = 30)
    private int sort_number;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "套料图工件ID", order = 31)
    private String casing_part_id;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "工件尺寸类型编号", order = 32)
    private Integer size_type_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "工件SN", order = 40)
    private String part_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "同工件形状组名", order = 45)
    private String part_group_name;

    @Column(nullable = true)
    @ColumnExt(comment = "预分配时间", order = 50)
    private Date insert_time;

    @Column(nullable = true, length = 500)
    @ColumnExt(comment = "工件流向", order = 51)
    private String part_flow;

    @Column(nullable = true, length = 200)
    @ColumnExt(comment = "图形码内容", order = 60)
    private String graph_code_content;

    @Column(nullable = true, length = 200)
    @ColumnExt(comment = "明码内容", order = 61)
    private String plain_code_content;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "工位号", order = 70)
    private String station_no;

    /**
     * 0：未分拣，1：已分拣，2：分拣中，3：无法分拣
     */
    @Column(nullable = true)
    @ColumnExt(comment = "状态", order = 80)
    private int status;

    @Column(nullable = true)
    @ColumnExt(comment = "分拣顺序号", order = 90)
    private Integer sort_order_num;

    @Column(nullable = true)
    @ColumnExt(comment = "是否曾经分拣", order = 95)
    private Integer sorted_ever;

    /**
     * 三级工位号
     */
    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "机器人/桁架分拣工位号", order = 100)
    private String sort_station;

    @Column(nullable = true)
    @ColumnExt(comment="抓取工件类型 1：单抓，2：桁架双抓",order=101)
    private int grab_type;

    @Column(nullable = true)
    @ColumnExt(comment="抓取点x坐标",order=102)
    private Double grab_x_steel;

    @Column(nullable = true)
    @ColumnExt(comment="抓取点y坐标",order=103)
    private Double grab_y_steel;

    @Column(nullable = true)
    @ColumnExt(comment = "工件放置编码器值", order = 110)
    private long start_position;

    //根据编码器值的差值计算代表到达分拣工位出口的先后顺序
    @Column(nullable = true)
    @ColumnExt(comment = "码盘顺序号", order = 111)
    private Long stack_order_num;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "分配码盘机器人", order = 120)
    private String stack_station;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "分配托盘位置编号", order = 130)
    private String pallet_position_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "分配托盘id", order = 140)
    private String pallet_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "托盘预码放工件信息表ID", order = 150)
    private String pallet_pre_stack_part_id;

    /**
     * 0：未分配，1：已分配，2：无法分配
     */
    @Column(nullable = true)
    @ColumnExt(comment = "是否已分配", order = 160)
    private int allocated;


    @Column(nullable = true)
    @ColumnExt(comment = "打码状态 0：未打码，1：打码成功，2：打码失败", order = 170)
    private Integer code_status;

    @Column(nullable = true)
    @ColumnExt(comment = "码盘工位码盘状态 0：未码盘，1：码盘成功，2：码盘失败，3：无法码盘（超出托盘等原因）", order = 180)
    private Integer stack_status;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "请求报文ID ", order = 190)
    private String request_id;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "小塑箱编号 ", order = 210)
    private String pvc_box_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "中控托盘编号 ", order = 195)
    private String ccs_pallet_no;

    public String getCcs_pallet_no() {
        return ccs_pallet_no;
    }

    public void setCcs_pallet_no(String ccs_pallet_no) {
        this.ccs_pallet_no = ccs_pallet_no;
    }

    public String getPvc_box_no() {
        return pvc_box_no;
    }

    public void setPvc_box_no(String pvc_box_no) {
        this.pvc_box_no = pvc_box_no;
    }

    public void setSort_order_num(Integer sort_order_num) {
        this.sort_order_num = sort_order_num;
    }

    public Integer getCode_status() {
        if (code_status==null){
            code_status=0;
        }
        return code_status;
    }

    public void setCode_status(Integer code_status) {
        if (code_status==null){
            code_status=0;
        }
        this.code_status = code_status;
    }

    public Integer getStack_status() {
        if (stack_status==null){
            stack_status=0;
        }
        return stack_status;
    }

    public void setStack_status(Integer stack_status) {
        if (stack_status==null){
            stack_status=0;
        }
        this.stack_status = stack_status;
    }

    public String getTask_no() {
        return task_no;
    }

    public void setTask_no(String task_no) {
        this.task_no = task_no;
    }

    public String getCasing_model() {
        return casing_model;
    }

    public void setCasing_model(String casing_model) {
        this.casing_model = casing_model;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public String getCasing_part_id() {
        return casing_part_id;
    }

    public void setCasing_part_id(String casing_part_id) {
        this.casing_part_id = casing_part_id;
    }

    public Integer getSize_type_no() {
        return size_type_no;
    }

    public void setSize_type_no(Integer size_type_no) {
        this.size_type_no = size_type_no;
    }

    public int getSort_number() {
        return sort_number;
    }

    public void setSort_number(int sort_number) {
        this.sort_number = sort_number;
    }

    public String getPart_no() {
        return part_no;
    }

    public void setPart_no(String part_no) {
        this.part_no = part_no;
    }

    public Date getInsert_time() {
        return insert_time;
    }

    public void setInsert_time(Date insert_time) {
        this.insert_time = insert_time;
    }

    public String getPart_flow() {
        return part_flow;
    }

    public void setPart_flow(String part_flow) {
        this.part_flow = part_flow;
    }

    public String getGraph_code_content() {
        return graph_code_content;
    }

    public void setGraph_code_content(String graph_code_content) {
        this.graph_code_content = graph_code_content;
    }

    public String getPlain_code_content() {
        return plain_code_content;
    }

    public void setPlain_code_content(String plain_code_content) {
        this.plain_code_content = plain_code_content;
    }

    public String getStation_no() {
        return station_no;
    }

    public void setStation_no(String station_no) {
        this.station_no = station_no;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public Integer getSort_order_num() {
        return sort_order_num;
    }

    public void setSort_order_num(int sort_order_num) {
        this.sort_order_num = sort_order_num;
    }

    public String getSort_station() {
        return sort_station;
    }

    public void setSort_station(String sort_station) {
        this.sort_station = sort_station;
    }

    public long getStart_position() {
        return start_position;
    }

    public void setStart_position(long start_position) {
        this.start_position = start_position;
    }

    public String getStack_station() {
        return stack_station;
    }

    public void setStack_station(String stack_station) {
        this.stack_station = stack_station;
    }

    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
    }

    public String getPallet_no() {
        return pallet_no;
    }

    public void setPallet_no(String pallet_no) {
        this.pallet_no = pallet_no;
    }

    public String getPallet_pre_stack_part_id() {
        return pallet_pre_stack_part_id;
    }

    public void setPallet_pre_stack_part_id(String pallet_pre_stack_part_id) {
        this.pallet_pre_stack_part_id = pallet_pre_stack_part_id;
    }

    public int getGrab_type() {
        return grab_type;
    }

    public void setGrab_type(int grab_type) {
        this.grab_type = grab_type;
    }

    public Double getGrab_x_steel() {
        return grab_x_steel;
    }

    public void setGrab_x_steel(Double grab_x_steel) {
        this.grab_x_steel = grab_x_steel;
    }

    public Double getGrab_y_steel() {
        return grab_y_steel;
    }

    public void setGrab_y_steel(Double grab_y_steel) {
        this.grab_y_steel = grab_y_steel;
    }

    public int getAllocated() {
        return allocated;
    }

    public void setAllocated(int allocated) {
        this.allocated = allocated;
    }

    public Long getStack_order_num() {
        if (stack_order_num==null){
            stack_order_num=0L;
        }
        return stack_order_num;
    }

    public void setStack_order_num(Long stack_order_num) {
        if (stack_order_num==null){
            stack_order_num=0L;
        }
        this.stack_order_num = stack_order_num;
    }

    public String getPart_group_name() {
        return part_group_name;
    }

    public void setPart_group_name(String part_group_name) {
        this.part_group_name = part_group_name;
    }

    public Integer getSorted_ever() {
        return sorted_ever;
    }

    public void setSorted_ever(Integer sorted_ever) {
        this.sorted_ever = sorted_ever;
    }

    public String getRequest_id() {
        return request_id;
    }

    public void setRequest_id(String request_id) {
        this.request_id = request_id;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PalletPreAllocatePartHistories)) return false;
        PalletPreAllocatePartHistories that = (PalletPreAllocatePartHistories) o;
        return getSort_number() == that.getSort_number() &&
                getStatus() == that.getStatus() &&
                getGrab_type() == that.getGrab_type() &&
                getStart_position() == that.getStart_position() &&
                getStack_order_num() == that.getStack_order_num() &&
                getAllocated() == that.getAllocated() &&
                getTask_no().equals(that.getTask_no()) &&
                getCasing_model().equals(that.getCasing_model()) &&
                getPart_model().equals(that.getPart_model()) &&
                getCasing_part_id().equals(that.getCasing_part_id()) &&
                getSize_type_no().equals(that.getSize_type_no()) &&
                getPart_no().equals(that.getPart_no()) &&
                getInsert_time().equals(that.getInsert_time()) &&
                getPart_flow().equals(that.getPart_flow()) &&
                getGraph_code_content().equals(that.getGraph_code_content()) &&
                getPlain_code_content().equals(that.getPlain_code_content()) &&
                getStation_no().equals(that.getStation_no()) &&
                getSort_order_num().equals(that.getSort_order_num()) &&
                getSort_station().equals(that.getSort_station()) &&
                getStack_station().equals(that.getStack_station()) &&
                getPallet_position_no().equals(that.getPallet_position_no()) &&
                getPallet_no().equals(that.getPallet_no()) &&
                getPallet_pre_stack_part_id().equals(that.getPallet_pre_stack_part_id());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getTask_no(), getCasing_model(), getPart_model(), getSort_number(), getCasing_part_id(), getSize_type_no(), getPart_no(), getInsert_time(), getPart_flow(), getGraph_code_content(), getPlain_code_content(), getStation_no(), getStatus(), getSort_order_num(), getSort_station(), getGrab_type(), getStart_position(), getStack_order_num(), getStack_station(), getPallet_position_no(), getPallet_no(), getPallet_pre_stack_part_id(), getAllocated());
    }
}
