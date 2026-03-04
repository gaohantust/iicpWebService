package com.tjpd.drawing.standardParts.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "standard_parts")
@Entity
@org.hibernate.annotations.Table(appliesTo="standard_parts",comment="标准工件表")
public class StandardParts extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件型号",order=1)
    private String part_model;

    @Column(nullable = true,length = 60)
    @ColumnExt(comment="工件型号编号",order=10)
    private String part_model_no;

    @Column(nullable = true)
    @ColumnExt(comment="旋转角度(单位：度)",order=20)
    private double rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment="工件长度(单位mm)",order=30)
    private double part_length;

    @Column(nullable = true)
    @ColumnExt(comment="工件宽度(单位mm)",order=40)
    private double part_width;

    @Column(nullable = true)
    @ColumnExt(comment="工件厚度(单位mm)",order=50)
    private double part_thickness;

    @Column(nullable = true)
    @ColumnExt(comment="工件重量(单位kg)",order=60)
    private double part_weight;

    @Column(nullable = true)
    @ColumnExt(comment="工件尺寸类型编号",order=70)
    private int size_type_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件尺寸类型id",order=80)
    private String size_type_id;

    @Column(nullable = true)
    @ColumnExt(comment="抓取工件类型 1：单抓，2：桁架双抓",order=81)
    private int grab_type;

    @Column(nullable = true,length = 30)
    @ColumnExt(comment="模板组号",order=82)
    private String template_group_no;

//    @Column(nullable = true,length = 200)
//    @ColumnExt(comment="工艺路线",order=90)
//    private String process_route;

//    @Column(nullable = true,length = 40)
//    @ColumnExt(comment="机型",order=100)
//    private String machine_type;

//    @Column(nullable = true,length = 500)
//    @ColumnExt(comment="工件流向",order=110)
//    private String part_flow;

//    @Column(nullable = true,length = 200)
//    @ColumnExt(comment="图形码内容,二维码或条形码的打码内容。",order=111)
//    private String graph_code_content;

//    @Column(nullable = true,length = 200)
//    @ColumnExt(comment="明码内容,文本码的打码内容。",order=112)
//    private String plain_code_content;

    @Column(nullable = true)
    @ColumnExt(comment="下发时间",order=120)
    private Date issue_time;

    @Column(nullable = true)
    @ColumnExt(comment="开始解析时间",order=130)
    private Date start_time;

    @Column(nullable = true)
    @ColumnExt(comment="结束解析时间",order=140)
    private Date end_time;

    @Column(nullable = true)
    @ColumnExt(comment="工件状态",order=150)
    private int status;

    @Column(nullable = true)
    @ColumnExt(comment="图纸解析状态",order=151)
    private int parse_status;

    @Column(nullable = true)
    @ColumnExt(comment="特征点配置状态",order=160)
    private int feature_status;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器配置状态",order=170)
    private int sucker_status;

    @Column(nullable = true)
    @ColumnExt(comment="打码位置配置状态 -1 无需配置，0：配置中，1：配置失败，2：配置成功，3：部分配置成功",order=180)
    private int coding_status;

    @Column(nullable = true,length = 120)
    @ColumnExt(comment="图片本地相对路径 像视觉系统发送图片时，需要使用“图纸根目录（drawing_dir）”和工件图路径拼合获得完整路径",order=181)
    private String image_path;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角重心X坐标(单位mm)",order=190)
    private double core_x_base_part;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角重心Y坐标(单位mm)",order=200)
    private double core_y_base_part;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="网格数据ID",order=210)
    private String grid_data_id;

    @Column(nullable = true,length = 4000)
    @ColumnExt(comment="其它属性",order=220)
    private String others;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图ID",order=230)
    private String casing_id;

    @Column(nullable = true)
    @ColumnExt(comment="图纸来源(1上位系统接口导入;2人工导入)",order=240)
    private int source;

    @Column(nullable = true)
    @ColumnExt(comment="是否坡口切(0是;1否)",order=250)
    private int is_pk;

    @Column(nullable = true)
    @ColumnExt(comment="坡口类型(0正向;1反向)",order=260)
    private int pk_type;

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public String getPart_model_no() {
        return part_model_no;
    }

    public void setPart_model_no(String part_model_no) {
        this.part_model_no = part_model_no;
    }

    public double getRotation_angle() {
        return rotation_angle;
    }

    public void setRotation_angle(double rotation_angle) {
        this.rotation_angle = rotation_angle;
    }

    public double getPart_length() {
        return part_length;
    }

    public void setPart_length(double part_length) {
        this.part_length = part_length;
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

    public double getPart_weight() {
        return part_weight;
    }

    public void setPart_weight(double part_weight) {
        this.part_weight = part_weight;
    }

    public int getSize_type_no() {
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

    public String getTemplate_group_no() {
        return template_group_no;
    }

    public void setTemplate_group_no(String template_group_no) {
        this.template_group_no = template_group_no;
    }

    //    public String getProcess_route() {
//        return process_route;
//    }
//
//    public void setProcess_route(String process_route) {
//        this.process_route = process_route;
//    }

//    public String getMachine_type() {
//        return machine_type;
//    }

//    public void setMachine_type(String machine_type) {
//        this.machine_type = machine_type;
//    }

//    public String getPart_flow() {
//        return part_flow;
//    }

//    public void setPart_flow(String part_flow) {
//        this.part_flow = part_flow;
//    }

    public Date getIssue_time() {
        return issue_time;
    }

    public void setIssue_time(Date issue_time) {
        this.issue_time = issue_time;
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

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public int getFeature_status() {
        return feature_status;
    }

    public void setFeature_status(int feature_status) {
        this.feature_status = feature_status;
    }

    public int getSucker_status() {
        return sucker_status;
    }

    public void setSucker_status(int sucker_status) {
        this.sucker_status = sucker_status;
    }

    public int getCoding_status() {
        return coding_status;
    }

    public void setCoding_status(int coding_status) {
        this.coding_status = coding_status;
    }

    public double getCore_x_base_part() {
        return core_x_base_part;
    }

    public void setCore_x_base_part(double core_x_base_part) {
        this.core_x_base_part = core_x_base_part;
    }

    public double getCore_y_base_part() {
        return core_y_base_part;
    }

    public void setCore_y_base_part(double core_y_base_part) {
        this.core_y_base_part = core_y_base_part;
    }

    public String getGrid_data_id() {
        return grid_data_id;
    }

    public void setGrid_data_id(String grid_data_id) {
        this.grid_data_id = grid_data_id;
    }

    public String getOthers() {
        return others;
    }

    public void setOthers(String others) {
        this.others = others;
    }

    public String getCasing_id() {
        return casing_id;
    }

    public void setCasing_id(String casing_id) {
        this.casing_id = casing_id;
    }

    public int getSource() {
        return source;
    }

    public void setSource(int source) {
        this.source = source;
    }

    public int getIs_pk() {
        return is_pk;
    }

    public void setIs_pk(int is_pk) {
        this.is_pk = is_pk;
    }

    public int getPk_type() {
        return pk_type;
    }

    public void setPk_type(int pk_type) {
        this.pk_type = pk_type;
    }

    public String getImage_path() {
        return image_path;
    }

    public void setImage_path(String image_path) {
        this.image_path = image_path;
    }

    public int getGrab_type() {
        return grab_type;
    }

    public void setGrab_type(int grab_type) {
        this.grab_type = grab_type;
    }

    public int getParse_status() {
        return parse_status;
    }

    public void setParse_status(int parse_status) {
        this.parse_status = parse_status;
    }

    //    public String getGraph_code_content() {
//        return graph_code_content;
//    }
//
//    public void setGraph_code_content(String graph_code_content) {
//        this.graph_code_content = graph_code_content;
//    }
//
//    public String getPlain_code_content() {
//        return plain_code_content;
//    }
//
//    public void setPlain_code_content(String plain_code_content) {
//        this.plain_code_content = plain_code_content;
//    }

    @Override
    public String toString() {
        return "StandardParts{" +
                "part_model='" + part_model + '\'' +
                ", part_model_no='" + part_model_no + '\'' +
                ", rotation_angle=" + rotation_angle +
                ", part_length=" + part_length +
                ", part_width=" + part_width +
                ", part_thickness=" + part_thickness +
                ", part_weight=" + part_weight +
                ", size_type_no=" + size_type_no +
                ", size_type_id='" + size_type_id + '\'' +
                ", grab_type=" + grab_type +
                ", issue_time=" + issue_time +
                ", start_time=" + start_time +
                ", end_time=" + end_time +
                ", status=" + status +
                ", feature_status=" + feature_status +
                ", sucker_status=" + sucker_status +
                ", coding_status=" + coding_status +
                ", image_path='" + image_path + '\'' +
                ", core_x_base_part=" + core_x_base_part +
                ", core_y_base_part=" + core_y_base_part +
                ", grid_data_id='" + grid_data_id + '\'' +
                ", others='" + others + '\'' +
                ", casing_id='" + casing_id + '\'' +
                ", source=" + source +
                ", is_pk=" + is_pk +
                ", pk_type=" + pk_type +
                '}';
    }
}
