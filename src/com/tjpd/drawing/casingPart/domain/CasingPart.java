package com.tjpd.drawing.casingPart.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.Date;

@Table(name = "casing_parts")
@Entity
@org.hibernate.annotations.Table(appliesTo="casing_parts",comment="套料图工件表")
public class CasingPart extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="套料图ID",order=1)
    private String casing_id;

    @Column(nullable = true)
    @ColumnExt(comment="工件序号",order=10)
    private int sort_number;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件编号,用于工件追踪或打码内容为工件编号",order=20)
    private String part_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="外部工件型号 不同旋转角度的型号名称相同 在套料图管理界面中显示该字段",order=21)
    private String external_part_model;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件型号,工件型号名称",order=30)
    private String part_model;

    @Column(nullable = true,length = 60)
    @ColumnExt(comment="工件型号编号,同一型号编号唯一",order=40)
    private String part_model_no;

    @Column(nullable = true,length = 4)
    @ColumnExt(comment="工件型号编号,同一型号编号唯一",order=41)
    private String ccs_line_no;

    @Column(nullable = true,length = 6)
    @ColumnExt(comment="数字编号,工件型号对应的数字编号",order=50)
    private String part_model_num;

    @Column(nullable = true)
    @ColumnExt(comment="工件型号数量",order=60)
    private int part_model_qty;

    @Column(nullable = true)
    @ColumnExt(comment="工件长度 mm",order=70)
    private double part_length;

    @Column(nullable = true)
    @ColumnExt(comment="工件宽度 mm",order=80)
    private double part_width;

    @Column(nullable = true)
    @ColumnExt(comment="工件厚度 mm",order=90)
    private double part_thickness;

    @Column(nullable = true)
    @ColumnExt(comment="工件重量 kg",order=100)
    private double part_weight;

    @Column(nullable = true)
    @ColumnExt(comment="工件尺寸类型编号 ",order=110)
    private int size_type_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="工件尺寸类型id",order=120)
    private String size_type_id;

    @Column(nullable = true)
    @ColumnExt(comment="抓取工件类型",order=121)
    private int grab_type;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="工艺路线",order=130)
    private String process_route;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="机型,用于码盘策略",order=140)
    private String machine_type;

    @Column(nullable = true,length = 500)
    @ColumnExt(comment="工件流向,用于码盘策略，如果按工艺路线、机型、厚度码盘，该值为[工艺路线][机型][厚度]。",order=150)
    private String part_flow;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="图形码内容,二维码或条形码的打码内容。",order=160)
    private String graph_code_content;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="明码内容,文本码的打码内容。",order=170)
    private String plain_code_content;

    @Column(nullable = true)
    @ColumnExt(comment="旋转角度 相对于标准工件的旋转角度",order=180)
    private double rotation_angle;

    @Column(nullable = true)
    @ColumnExt(comment="工件状态",order=190)
    private int status;

    @Column(nullable = true)
    @ColumnExt(comment="图纸解析状态",order=191)
    private int parse_status;

    @Column(nullable = true)
    @ColumnExt(comment="特征点配置状态 " +
            "-1 无需配置， " +
            "0配置中， " +
            "1配置失败， " +
            "2配置成功 " +
            "3部分配置成功",order = 200)
    private int feature_status;

    @Column(nullable = true)
    @ColumnExt(comment="端拾器配置状态 " +
            "-1 无需配置， " +
            "0配置中， " +
            "1配置失败， " +
            "2配置成功 " +
            "3部分配置成功",order=210)
    private int sucker_status;

    @Column(nullable = true)
    @ColumnExt(comment="打码位置配置状态 " +
            "-1 无需配置， " +
            "0配置中， " +
            "1配置失败， " +
            "2配置成功 " +
            "3部分配置成功",order=220)
    private int coding_status;

    @Column(nullable = true)
    @ColumnExt(comment="是否自动分拣工件 " +
            "1：自动分拣，默认值 " +
            "0：手动分拣 " +
            "直切钢板自动分拣，坡口切割钢板手动分拣",order=230)
    private int auto_sorting;

    @Column(nullable = true,length = 120)
    @ColumnExt(comment="工件图路径 ",order=235)
    private String image_path;

    @Column(nullable = true)
    @ColumnExt(comment="工件左上角X坐标：基于钢板左上角的工件外接矩形左上角X坐标毫米值",order=240)
    private double left_top_x;

    @Column(nullable = true)
    @ColumnExt(comment="工件左上角Y坐标：基于钢板左上角的工件外接矩形左上角Y坐标毫米值",order=250)
    private double left_top_y;

    @Column(nullable = true)
    @ColumnExt(comment="工件重心X坐标：基于钢板左上角的工件重心X坐标毫米值",order=260)
    private double core_x;

    @Column(nullable = true)
    @ColumnExt(comment="工件重心Y坐标：基于钢板左上角的工件重心Y坐标毫米值",order=270)
    private double core_y;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角重心X坐标：基于工件左上角的工件重心X坐标毫米值",order=280)
    private double core_x_base_part;

    @Column(nullable = true)
    @ColumnExt(comment="基于工件左上角重心Y坐标：基于工件左上角的工件重心Y坐标毫米值",order=290)
    private double core_y_base_part;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="明码内容,文本码的打码内容。",order=300)
    private String std_part_model;

    @Column(nullable = true,length = 4000)
    @ColumnExt(comment="其它属性 ",order=310)
    private String others;

    public String getExternal_part_model() {
        return external_part_model;
    }

    public void setExternal_part_model(String external_part_model) {
        this.external_part_model = external_part_model;
    }

    public int getGrab_type() {
        return grab_type;
    }

    public void setGrab_type(int grab_type) {
        this.grab_type = grab_type;
    }

    public String getCasing_id() {
        return casing_id;
    }

    public void setCasing_id(String casing_id) {
        this.casing_id = casing_id;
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

    public String getPart_model_num() {
        return part_model_num;
    }

    public void setPart_model_num(String part_model_num) {
        this.part_model_num = part_model_num;
    }

    public int getPart_model_qty() {
        return part_model_qty;
    }

    public void setPart_model_qty(int part_model_qty) {
        this.part_model_qty = part_model_qty;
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

    public double getRotation_angle() {
        return rotation_angle;
    }

    public void setRotation_angle(double rotation_angle) {
        this.rotation_angle = rotation_angle;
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

    public int getAuto_sorting() {
        return auto_sorting;
    }

    public void setAuto_sorting(int auto_sorting) {
        this.auto_sorting = auto_sorting;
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

    public double getCore_x() {
        return core_x;
    }

    public void setCore_x(double core_x) {
        this.core_x = core_x;
    }

    public double getCore_y() {
        return core_y;
    }

    public void setCore_y(double core_y) {
        this.core_y = core_y;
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

    public String getStd_part_model() {
        return std_part_model;
    }

    public void setStd_part_model(String std_part_model) {
        this.std_part_model = std_part_model;
    }

    public String getOthers() {
        return others;
    }

    public void setOthers(String others) {
        this.others = others;
    }

    public String getCcs_line_no() {
        return ccs_line_no;
    }

    public String getImage_path() {
        return image_path;
    }

    public void setImage_path(String image_path) {
        this.image_path = image_path;
    }

    public void setCcs_line_no(String ccs_line_no) {
        this.ccs_line_no = ccs_line_no;
    }

    public int getParse_status() {
        return parse_status;
    }

    public void setParse_status(int parse_status) {
        this.parse_status = parse_status;
    }

    @Override
    public String toString() {
        return "CasingPart{" +
                "casing_id='" + casing_id + '\'' +
                ", sort_number=" + sort_number +
                ", part_no='" + part_no + '\'' +
                ", part_model='" + part_model + '\'' +
                ", part_model_no='" + part_model_no + '\'' +
                ", ccs_line_no='" + ccs_line_no + '\'' +
                ", part_model_num='" + part_model_num + '\'' +
                ", part_model_qty=" + part_model_qty +
                ", part_length=" + part_length +
                ", part_width=" + part_width +
                ", part_thickness=" + part_thickness +
                ", part_weight=" + part_weight +
                ", size_type_no=" + size_type_no +
                ", size_type_id='" + size_type_id + '\'' +
                ", grab_type=" + grab_type +
                ", process_route='" + process_route + '\'' +
                ", machine_type='" + machine_type + '\'' +
                ", part_flow='" + part_flow + '\'' +
                ", parse_status='" + parse_status + '\'' +
                ", graph_code_content='" + graph_code_content + '\'' +
                ", plain_code_content='" + plain_code_content + '\'' +
                ", rotation_angle=" + rotation_angle +
                ", status=" + status +
                ", feature_status=" + feature_status +
                ", sucker_status=" + sucker_status +
                ", coding_status=" + coding_status +
                ", auto_sorting=" + auto_sorting +
                ", left_top_x=" + left_top_x +
                ", left_top_y=" + left_top_y +
                ", core_x=" + core_x +
                ", core_y=" + core_y +
                ", core_x_base_part=" + core_x_base_part +
                ", core_y_base_part=" + core_y_base_part +
                ", std_part_model='" + std_part_model + '\'' +
                ", others='" + others + '\'' +
                '}';
    }
}
