package com.tjpd.drawing.partCategories.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "part_categories")
@Entity
@org.hibernate.annotations.Table(appliesTo="part_categories",comment="工件分类配置表")
@Data
public class PartCategories extends BusinessEntity {
    @Column(nullable = true,length = 30)
    @ColumnExt(comment="工件分类名称",order=1)
    private String part_category_name;

    @Column(nullable = true)
    @ColumnExt(comment="工件姿态基准",order=10)
    private int pose_baseline;

    @Column(nullable = true)
    @ColumnExt(comment="镜像工件类型",order=20)
    private int mirror_type;

    @Column(nullable = true)
    @ColumnExt(comment="抓取点X位置",order=30)
    private int grab_x_position;

    @Column(nullable = true)
    @ColumnExt(comment="抓取点Y位置",order=40)
    private int grab_y_position;

    @Column(nullable = true)
    @ColumnExt(comment="顺序号",order=50)
    private int sort_number;

    @Column(nullable = true)
    @ColumnExt(comment="状态",order=60)
    private int status;
}
