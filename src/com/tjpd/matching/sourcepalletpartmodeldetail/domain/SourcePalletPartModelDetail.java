package com.tjpd.matching.sourcepalletpartmodeldetail.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * @author hanyubao
 */
@Table(name = "source_pallet_part_model_detail")
@Entity
@org.hibernate.annotations.Table(appliesTo="source_pallet_part_model_detail",comment="来料托盘工件型号详情表")
public class SourcePalletPartModelDetail extends BusinessEntity {
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘编号",order=1)
    private String pallet_no;

    @Column(nullable = true,length = 50)
    @ColumnExt(comment="工件型号",order=10)
    private String part_model;

    @Column(nullable = true)
    @ColumnExt(comment="初始工件总数量",order=20)
    private Integer palletized_qty;

    @Column(nullable = true)
    @ColumnExt(comment="上一次工件总数量",order=30)
    private Integer last_palletized_qty;

    @Column(nullable = true,length = 1024)
    @ColumnExt(comment="图形码内容",order=40)
    private String graph_code_content;//多个打码内容使用“,”拼接

    @Column(nullable = true,length = 1024)
    @ColumnExt(comment="明码内容",order=7450)
    private String plain_code_content;//多个打码内容使用“,”拼接

    public String getPallet_no() {
        return pallet_no;
    }

    public void setPallet_no(String pallet_no) {
        this.pallet_no = pallet_no;
    }

    public String getPart_model() {
        return part_model;
    }

    public void setPart_model(String part_model) {
        this.part_model = part_model;
    }

    public Integer getPalletized_qty() {
        return palletized_qty;
    }

    public void setPalletized_qty(Integer palletized_qty) {
        this.palletized_qty = palletized_qty;
    }

    public Integer getLast_palletized_qty() {
        return last_palletized_qty;
    }

    public void setLast_palletized_qty(Integer last_palletized_qty) {
        this.last_palletized_qty = last_palletized_qty;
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
}
