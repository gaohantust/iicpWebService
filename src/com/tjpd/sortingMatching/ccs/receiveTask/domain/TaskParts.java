package com.tjpd.sortingMatching.ccs.receiveTask.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import com.tjpd.platform.util.json.annotation.RefJsonWrite;

import javax.persistence.*;
import java.util.Date;

@Table(name = "task_parts")
@Entity
@org.hibernate.annotations.Table(appliesTo="task_parts",comment="生产任务子表")
public class TaskParts extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="生产任务ID",order=1)
    private String task_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="中控记录行号",order=10)
    private String ccs_line_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件型号",order=20)
    private String part_model;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件SN",order=30)
    private String part_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="同工件形状组名",order=35)
    private String part_group_name;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="中控工件型号",order=36)
    private String ccs_part_model;

    public String getPart_group_name() {
        return part_group_name;
    }

    public void setPart_group_name(String part_group_name) {
        this.part_group_name = part_group_name;
    }

    @Column(nullable = true,length = 255)
    @ColumnExt(comment="原始图纸路径",order=40)
    private String part_url;

    @Column(nullable = true)
    @ColumnExt(comment="工件序号",order=50)
    private int sort_number;

    @Column(nullable = true,length = 20)
    @ColumnExt(comment="联抓编号",order=54)
    private String joint_grab_no;

    @Column(nullable = true)
    @ColumnExt(comment="工件型号数量",order=60)
    private int part_model_qty;

    @Column(nullable = true)
    @ColumnExt(comment="工件长度（mm）",order=70)
    private double part_lenth;

    @Column(nullable = true)
    @ColumnExt(comment="工件宽度(mm)",order=80)
    private double part_width;

    @Column(nullable = true)
    @ColumnExt(comment="工件厚度",order=90)
    private double part_thickness;

    @Column(nullable = true)
    @ColumnExt(comment="工件重量",order=100)
    private Double part_weight;

    @Column(nullable = true)
    @ColumnExt(comment="工件尺寸类型编号",order=110)
    private int size_type_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件尺寸类型id",order=120)
    private String size_type_id;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="工艺路线",order=130)
    private String process_route;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="机型",order=140)
    private String machine_type;

    @Column(nullable = true,length = 500)
    @ColumnExt(comment="工件流向",order=150)
    private String part_flow;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="图形码内容(例如二维码打码内容)",order=160)
    private String graph_code_content;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="明码内容",order=170)
    private String plain_code_content;

    /**
     * 1：自动分拣，默认值  0：手动分拣 对于过大或过小的件可以不进行机器人或桁架自动分拣
     */
    @Column(nullable = true)
    @ColumnExt(comment="是否自动分拣工件",order=180)
    private int auto_sorting;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件的打码位置中心点X坐标",order=190)
    private double code_x_part;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件的打码位置中心点Y坐标",order=200)
    private double code_y_part;

    @Column(nullable = true)
    @ColumnExt(comment="打码位置配置状态,-1 无需配置，0：配置中，1：配置失败，2：配置成功",order=201)
    private Integer coding_status;

    /**
     * 0:否，1：是
     */
    @Column(nullable = true)
    @ColumnExt(comment="是否已人工分拣",order=210)
    private int manual_sorted;

    /**
     * 0:未发送，1：已发送
     */
    @Column(nullable = true)
    @ColumnExt(comment="是否已下发打码内容",order=220)
    private int sent_content;

    @Column(nullable = true,length = 4000)
    @ColumnExt(comment="其它属性",order=230)
    private String others;

    /**
     * -1未打码，0打码失败，1打码成功，2异常报警、3.配置打码失败、4无需打码，98自动强制结束、99手动强制结束
     */
    @Column(nullable = true)
    @ColumnExt(comment="打码结果",order=240)
    private Integer coding_result;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = true)
    @RefJsonWrite
    @ColumnExt(comment="分拣时间",order=240)
    private Date sort_time;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = true)
    @RefJsonWrite
    @ColumnExt(comment="码盘时间",order=250)
    private Date palletize_time;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘类型编号",order=260)
    private String pallet_type_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘位置编号",order=270)
    private String pallet_position_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="中控托盘编号",order=280)
    private String ccs_pallet_no;

    public Date getSort_time() {
        return sort_time;
    }

    public void setSort_time(Date sort_time) {
        this.sort_time = sort_time;
    }

    public Date getPalletize_time() {
        return palletize_time;
    }

    public void setPalletize_time(Date palletize_time) {
        this.palletize_time = palletize_time;
    }



    public Integer getCoding_result() {
        return coding_result;
    }

    public void setCoding_result(Integer coding_result) {
        this.coding_result = coding_result;
    }

    public Integer getCoding_status() {
        if (coding_status == null){
            coding_status = 1;
        }
        return coding_status;
    }

    public void setCoding_status(Integer coding_status) {
        this.coding_status = coding_status;
    }

    public String getTask_id() {
        return task_id;
    }

    public void setTask_id(String task_id) {
        this.task_id = task_id;
    }

    public String getCcs_line_no() {
        return ccs_line_no;
    }

    public void setCcs_line_no(String ccs_line_no) {
        this.ccs_line_no = ccs_line_no;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public String getPart_no() {
        return part_no;
    }

    public void setPart_no(String part_no) {
        this.part_no = part_no;
    }

    public String getPart_url() {
        return part_url;
    }

    public void setPart_url(String part_url) {
        this.part_url = part_url;
    }

    public int getSort_number() {
        return sort_number;
    }

    public void setSort_number(int sort_number) {
        this.sort_number = sort_number;
    }

    public int getPart_model_qty() {
        return part_model_qty;
    }

    public void setPart_model_qty(int part_model_qty) {
        this.part_model_qty = part_model_qty;
    }

    public double getPart_lenth() {
        return part_lenth;
    }

    public void setPart_lenth(double part_lenth) {
        this.part_lenth = part_lenth;
    }

    public double getPart_width() {
        return part_width;
    }

    public void setPart_width(double part_width) {
        this.part_width = part_width;
    }

    public double getPart_thickness() {
        return part_thickness;
    }

    public void setPart_thickness(double part_thickness) {
        this.part_thickness = part_thickness;
    }

    public Double getPart_weight() {
        if (part_weight == null){
            part_weight = 0.0;
        }
        return part_weight;
    }

    public void setPart_weight(Double part_weight) {
        if (part_weight == null){
            part_weight = 0.0;
        }
        this.part_weight = part_weight;
    }

    public double getSize_type_no() {
        return size_type_no;
    }

    public void setSize_type_no(int size_type_no) {
        this.size_type_no = size_type_no;
    }

    public String getSize_type_id() {
        return size_type_id;
    }

    public void setSize_type_id(String size_type_id) {
        this.size_type_id = size_type_id;
    }

    public String getProcess_route() {
        return process_route;
    }

    public void setProcess_route(String process_route) {
        this.process_route = process_route;
    }

    public String getMachine_type() {
        return machine_type;
    }

    public void setMachine_type(String machine_type) {
        this.machine_type = machine_type;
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

    public int getAuto_sorting() {
        return auto_sorting;
    }

    public void setAuto_sorting(int auto_sorting) {
        this.auto_sorting = auto_sorting;
    }

    public double getCode_x_part() {
        return code_x_part;
    }

    public void setCode_x_part(double code_x_part) {
        this.code_x_part = code_x_part;
    }

    public double getCode_y_part() {
        return code_y_part;
    }

    public void setCode_y_part(double code_y_part) {
        this.code_y_part = code_y_part;
    }

    public int getManual_sorted() {
        return manual_sorted;
    }

    public void setManual_sorted(int manual_sorted) {
        this.manual_sorted = manual_sorted;
    }

    public int getSent_content() {
        return sent_content;
    }

    public void setSent_content(int sent_content) {
        this.sent_content = sent_content;
    }

    public String getCcs_part_model() {
        return ccs_part_model;
    }

    public void setCcs_part_model(String ccs_part_model) {
        this.ccs_part_model = ccs_part_model;
    }

    public String getOthers() {
        return others;
    }

    public void setOthers(String others) {
        this.others = others;
    }

    public String getPallet_type_no() {
        return pallet_type_no;
    }

    public void setPallet_type_no(String pallet_type_no) {
        this.pallet_type_no = pallet_type_no;
    }

    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
    }

    public String getCcs_pallet_no() {
        return ccs_pallet_no;
    }

    public void setCcs_pallet_no(String ccs_pallet_no) {
        this.ccs_pallet_no = ccs_pallet_no;
    }

    public String getJoint_grab_no() {
        return joint_grab_no;
    }

    public void setJoint_grab_no(String joint_grab_no) {
        this.joint_grab_no = joint_grab_no;
    }
}
