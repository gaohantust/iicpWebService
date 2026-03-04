package com.tjpd.platform.util.excel;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: Column
 * @Description: TODO 列
 * @date 2017年6月7日 下午4:50:13
 */
public class Column {
    private String key;
    private String title;
    private String fmt;

    public Column(String key, String title) {
        this.key = key;
        this.title = title;
    }

    public Column(String key, String title, String fmt) {
        this.key = key;
        this.title = title;
        this.fmt = fmt;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getFmt() {
        return fmt;
    }

    public void setFmt(String fmt) {
        this.fmt = fmt;
    }

}
