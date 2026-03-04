package com.tjpd.platform.util.excel;

import java.util.List;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: ColumnGroup  列组
 * @Description: TODO
 * @date 2017年6月7日 下午4:50:28
 */
public class ColumnGroup {
    private String key;
    private String title;
    private List<Column> column;

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public List<Column> getColumn() {
        return column;
    }

    public void setColumn(List<Column> column) {
        this.column = column;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

}
