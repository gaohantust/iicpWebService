package com.tjpd.sortingMatching.virtualPalletParts.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "virtual_pallet_parts")
@Entity
@org.hibernate.annotations.Table(appliesTo = "virtual_pallet_parts", comment = "虚拟托盘工件表")
public class VirtualPalletParts extends BusinessEntity {

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "虚拟托盘基础信息表ID", order = 1)
    private String virtual_pallet_id;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "二级码盘工位编号", order = 2)
    private String station_no2;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "三级码盘工位编号", order = 3)
    private String station_no3;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "虚拟托盘位置编号", order = 4)
    private String pallet_position_no;

    @Column(nullable = true, length = 255)
    @ColumnExt(comment = "任务编号", order = 5)
    private String task_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "套料图型号", order = 6)
    private String casing_model;

    @Column(nullable = true)
    @ColumnExt(comment = "工件尺寸类型编号", order = 7)
    private int size_type_no;

    @Column(nullable = true, length = 500)
    @ColumnExt(comment = "工件流向", order = 8)
    private String part_flow;


    @Column(nullable = true)
    @ColumnExt(comment = "抓取工件类型", order = 9)
    private int grab_type;


    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "工件型号", order = 10)
    private String part_model;

    @Column(nullable = true)
    @ColumnExt(comment = "原钢板上工件序号", order = 20)
    private int sort_number;

    @Column(nullable = true)
    @ColumnExt(comment = "放置工件序号", order = 30)
    private int new_sort_number;

    @Column(nullable = true)
    @ColumnExt(comment = "抓取工件序号 码盘工位从虚拟钢板抓取工件的顺序号", order = 35)
    private Integer sort_order_num;


    public Integer getSort_order_num() {
        return sort_order_num;
    }

    public void setSort_order_num(Integer sort_order_num) {
        this.sort_order_num = sort_order_num;
    }
    /**
     * 基于虚拟托盘左上角的工件外接矩形左上角的X坐标毫米值
     */
    @Column(nullable = true)
    @ColumnExt(comment = "工件左上角X坐标", order = 40)
    private double left_top_x;

    /**
     * 基于虚拟托盘左上角的工件外接矩形左上角的Y坐标毫米值
     */
    @Column(nullable = true)
    @ColumnExt(comment = "工件左上角Y坐标", order = 50)
    private double left_top_y;

    @Column(nullable = true)
    @ColumnExt(comment = "开始时间", order = 60)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment = "结束时间", order = 70)
    private Date end_time;

    /**
     * 1：已码盘（码盘成功），2：码盘中（发送returnPart或returnPallet后更新为此状态）
     */
    @Column(nullable = true)
    @ColumnExt(comment = "分拣工位码盘状态", order = 80)
    private int sort_status;

    /**
     * 可空，包括-1未打码，0打码失败，1打码成功，2异常报警，99跳过
     */
    @Column(nullable = true)
    @ColumnExt(comment = "打码状态", order = 80)
    private int coding_status;

    /**
     * 例如二维码打码内容
     */
    @Column(nullable = true, length = 200)
    @ColumnExt(comment = "图形码内容", order = 90)
    private String graph_code_content;

    @Column(nullable = true, length = 200)
    @ColumnExt(comment = "明码内容", order = 100)
    private String plain_code_content;

    @Column(nullable = true)
    @ColumnExt(comment = "码盘状态 0：未码盘，1：码盘成功，2：码盘失败", order = 110)
    private int stack_status;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "托盘预码放工件信息表id", order = 120)
    private String pallet_pre_stack_part_id;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "子托盘编号", order = 130)
    private String sub_pallet_no;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "三级分拣工位编号", order = 140)
    private String sort_station_no3;

    @Column(nullable = true)
    @ColumnExt(comment = "基于虚拟托盘左上角的打码位置X坐标", order = 150)
    private double code_rect_top_left_x_mm;
    @Column(nullable = true)
    @ColumnExt(comment = "基于虚拟托盘左上角的打码位置y坐标", order = 160)
    private double code_rect_top_left_y_mm;


    @Column(nullable = true)
    @ColumnExt(comment = "子托盘顺序号", order = 170)
    private Integer sub_pallet_sort_number;

    public double getCode_rect_top_left_x_mm() {
        return code_rect_top_left_x_mm;
    }

    public void setCode_rect_top_left_x_mm(double code_rect_top_left_x_mm) {
        this.code_rect_top_left_x_mm = code_rect_top_left_x_mm;
    }

    public double getCode_rect_top_left_y_mm() {
        return code_rect_top_left_y_mm;
    }

    public void setCode_rect_top_left_y_mm(double code_rect_top_left_y_mm) {
        this.code_rect_top_left_y_mm = code_rect_top_left_y_mm;
    }

    public String getPallet_pre_stack_part_id() {
        return pallet_pre_stack_part_id;
    }

    public void setPallet_pre_stack_part_id(String pallet_pre_stack_part_id) {
        this.pallet_pre_stack_part_id = pallet_pre_stack_part_id;
    }

    public String getSub_pallet_no() {
        return sub_pallet_no;
    }

    public void setSub_pallet_no(String sub_pallet_no) {
        this.sub_pallet_no = sub_pallet_no;
    }

    public int getStack_status() {
        return stack_status;
    }

    public void setStack_status(int stack_status) {
        this.stack_status = stack_status;
    }

    public String getVirtual_pallet_id() {
        return virtual_pallet_id;
    }

    public void setVirtual_pallet_id(String virtual_pallet_id) {
        this.virtual_pallet_id = virtual_pallet_id;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public int getSort_number() {
        return sort_number;
    }

    public void setSort_number(int sort_number) {
        this.sort_number = sort_number;
    }

    public int getNew_sort_number() {
        return new_sort_number;
    }

    public void setNew_sort_number(int new_sort_number) {
        this.new_sort_number = new_sort_number;
    }

    public double getLeft_top_x() {
        return left_top_x;
    }

    public void setLeft_top_x(double left_top_x) {
        this.left_top_x = left_top_x;
    }

    public double getLeft_top_y() {
        return left_top_y;
    }

    public void setLeft_top_y(double left_top_y) {
        this.left_top_y = left_top_y;
    }

    public Date getStart_time() {
        return start_time;
    }

    public void setStart_time(Date start_time) {
        this.start_time = start_time;
    }

    public Date getEnd_time() {
        return end_time;
    }

    public void setEnd_time(Date end_time) {
        this.end_time = end_time;
    }

    public int getCoding_status() {
        return coding_status;
    }

    public void setCoding_status(int coding_status) {
        this.coding_status = coding_status;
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

    public String getStation_no2() {
        return station_no2;
    }

    public void setStation_no2(String station_no2) {
        this.station_no2 = station_no2;
    }

    public String getStation_no3() {
        return station_no3;
    }

    public void setStation_no3(String station_no3) {
        this.station_no3 = station_no3;
    }

    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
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

    public int getSize_type_no() {
        return size_type_no;
    }

    public void setSize_type_no(int size_type_no) {
        this.size_type_no = size_type_no;
    }

    public String getPart_flow() {
        return part_flow;
    }

    public void setPart_flow(String part_flow) {
        this.part_flow = part_flow;
    }

    public int getGrab_type() {
        return grab_type;
    }

    public void setGrab_type(int grab_type) {
        this.grab_type = grab_type;
    }

    public int getSort_status() {
        return sort_status;
    }

    public void setSort_status(int sort_status) {
        this.sort_status = sort_status;
    }

    public String getSort_station_no3() {
        return sort_station_no3;
    }

    public void setSort_station_no3(String sort_station_no3) {
        this.sort_station_no3 = sort_station_no3;
    }

    public Integer getSub_pallet_sort_number() {
        return sub_pallet_sort_number;
    }

    public void setSub_pallet_sort_number(Integer sub_pallet_sort_number) {
        this.sub_pallet_sort_number = sub_pallet_sort_number;
    }
}
