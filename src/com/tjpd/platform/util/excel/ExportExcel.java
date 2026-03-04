package com.tjpd.platform.util.excel;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletResponse;

import org.apache.poi.hssf.util.HSSFColor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRichTextString;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.tjpd.platform.util.StringUtils;

/**
 * @author CST-TONGLZ
 * @ClassName: ExportExcel
 * @Description:Excel导出
 * @date 2016-2-15 上午9:50:16
 */
public class ExportExcel {
    // 显示的导出表的标题
    private String title;
    // 导出表的列名
    private List<Column> columns;
    private List<ColumnGroup> columnGroups;
    private List<Map<String, Object>> dataList = new ArrayList<Map<String, Object>>();

    // 构造方法，传入要导出的数据
    public ExportExcel(String title, List<Column> columns, List<Map<String, Object>> dataList) {
        this.dataList = dataList;
        this.columns = columns;
        this.title = title;
    }

    public ExportExcel(String title, List<ColumnGroup> columnGroups, List<Map<String, Object>> dataList,
                       List<Column> columns) {
        this.dataList = dataList;
        this.columns = columns;
        this.columnGroups = columnGroups;
        this.title = title;
    }

    public ExportExcel(String title) {
        this.title = title;
    }

    public void export(XSSFWorkbook workbook, HttpServletResponse response) {
        XSSFSheet sheet = workbook.getSheetAt(0);
        int creatIndex = sheet.getLastRowNum();
        createDataRow(workbook, sheet, creatIndex);
        doExport(workbook, response);
    }

    /**
     * @param
     * @return void
     * @throws
     * @Title: export
     * @Description:导出数据
     * @author CST-TONGLZ
     */
    @SuppressWarnings("deprecation")
    public void export(HttpServletResponse response) throws Exception {
        try {
            XSSFWorkbook workbook = new XSSFWorkbook(); // 创建工作簿对象
            XSSFSheet sheet = workbook.createSheet(title); // 创建工作表
            if (columnGroups != null && columnGroups.size() > 0) {
                if (columns == null) {
                    columns = new ArrayList<Column>();
                }
                columns.clear();
                for (int i = 0; i < columnGroups.size(); i++) {
                    ColumnGroup g = columnGroups.get(i);
                    columns.addAll(g.getColumn());
                }
            }
            // 产生表格标题行-->title 第一行
            XSSFRow rowm = sheet.createRow(0);
            XSSFCell cellTiltle = rowm.createCell(0);
            XSSFCell cellTiltle2 = rowm.createCell(columns.size() - 1);
            XSSFRow rowm1 = sheet.createRow(1);
            XSSFCell cellTiltle1 = rowm1.createCell(columns.size() - 1);
            // sheet样式定义【getColumnTopStyle()/getStyle()均为自定义方法 - 在下面 - 可扩展】
            XSSFCellStyle columnTopStyle = getColumnTopStyle(workbook);// 获取列头样式对象
            /**
             * 导出前两行加边框
             * @author 张亚亮
             */
            columnTopStyle.setBorderBottom(BorderStyle.THIN); //下边框
            columnTopStyle.setBorderLeft(BorderStyle.THIN);//左边框
            columnTopStyle.setBorderTop(BorderStyle.THIN);//上边框
            columnTopStyle.setBorderRight(BorderStyle.THIN);//右边框
            columnTopStyle.setAlignment(HorizontalAlignment.CENTER);//水平居中
            sheet.addMergedRegion(new CellRangeAddress(0, 1, 0, (columns.size() - 1)));
            cellTiltle.setCellStyle(columnTopStyle);
            cellTiltle2.setCellStyle(columnTopStyle);
            cellTiltle1.setCellStyle(columnTopStyle);
            cellTiltle.setCellValue(title);
            int creatIndex = 2;
            if (columnGroups != null && columnGroups.size() > 0) {
                XSSFRow groupName = sheet.createRow(creatIndex); // 第二行为组
                int columnCount = 0;
                XSSFCell groupCell;
                for (int i = 0; i < columnGroups.size(); i++) {
                    ColumnGroup g = columnGroups.get(i);
                    int size = g.getColumn().size();
                    groupCell = groupName.createCell(columnCount);
                    sheet.addMergedRegion(
                            new CellRangeAddress(creatIndex, creatIndex, columnCount, columnCount + size - 1));
                    groupCell.setCellStyle(columnTopStyle);
                    groupCell.setCellValue(g.getTitle());
                    columnCount += size;
                }
                creatIndex++;
            }
            // 定义所需列数--->第三行
            int columnNum = columns.size();
            XSSFRow rowRowName = sheet.createRow(creatIndex); //
            // 将列头设置到sheet的单元格中
            for (int n = 0; n < columnNum; n++) {
                XSSFCell cellRowName = rowRowName.createCell(n); // 创建列头对应个数的单元格
                cellRowName.setCellType(Cell.CELL_TYPE_STRING); // 设置列头单元格的数据类型
                XSSFRichTextString text = new XSSFRichTextString(columns.get(n).getTitle());
                cellRowName.setCellValue(text); // 设置列头单元格的值
                cellRowName.setCellStyle(columnTopStyle); // 设置列头单元格样式
            }
            creatIndex++;
            // 将查询出的数据设置到sheet对应的单元格中
            createDataRow(workbook, sheet, creatIndex);
            doExport(workbook, response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 生成execl
     *
     * @param workbook
     * @param response
     */
    public void doExport(XSSFWorkbook workbook, HttpServletResponse response) {
        if (workbook != null) {
            try {
                String fileName = title + ".xlsx";
                fileName = new String(fileName.getBytes("gb2312"), "ISO8859-1");
                String headStr = "attachment; filename=\"" + fileName + "\"";
                response.setContentType("application/octet-stream");
                response.setHeader("Content-Disposition", headStr);
                response.setHeader("x-filename", fileName);
                OutputStream out = response.getOutputStream();
                workbook.write(out);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 创建Excel的列
     *
     * @param workbook
     * @param sheet
     * @param creatIndex
     */
    @SuppressWarnings("deprecation")
    private void createDataRow(XSSFWorkbook workbook, XSSFSheet sheet, int creatIndex) {
        XSSFCellStyle style = getStyle(workbook); // 单元格样式对象
        String key;
        Object value;
        int columnNum = columns.size();
        SimpleDateFormat format;
        for (int i = 0; i < dataList.size(); i++) {
            Map<String, Object> obj = dataList.get(i);// 遍历每个对象
            XSSFRow row = sheet.createRow(i + creatIndex);// 创建所需的行数
            for (int j = 0; j < columns.size(); j++) {
                Column c = columns.get(j);
                key = c.getKey();
                XSSFCell cell = null; // 设置单元格的数据类型
                if (j == 0) {
                    cell = row.createCell(j, Cell.CELL_TYPE_NUMERIC);
                    cell.setCellValue(i + 1);
                } else {
                    cell = row.createCell(j, Cell.CELL_TYPE_STRING);
                    value = obj.get(key);
                    if (value != null && value instanceof Date && StringUtils.isNotEmpty(c.getFmt())) {
                        format = new SimpleDateFormat(c.getFmt());
                        value = format.format(value);
                    }
                    if (value != null && !"".equals(value)) {
                        cell.setCellValue(value.toString()); // 设置单元格的值
                    }
                }
                cell.setCellStyle(style); // 设置单元格样式
            }
        }
        // 让列宽随着导出的列长自动适应
        for (int colNum = 0; colNum < columnNum; colNum++) {
            int columnWidth = sheet.getColumnWidth(colNum) / 256;
            for (int rowNum = 0; rowNum < sheet.getLastRowNum(); rowNum++) {
                XSSFRow currentRow;
                // 当前行未被使用过
                if (sheet.getRow(rowNum) == null) {
                    currentRow = sheet.createRow(rowNum);
                } else {
                    currentRow = sheet.getRow(rowNum);
                }
                if (currentRow.getCell(colNum) != null) {
                    XSSFCell currentCell = currentRow.getCell(colNum);
                    if (currentCell == null)
                        continue;
                    if (currentCell.getCellType() == Cell.CELL_TYPE_STRING) {
                        int length = currentCell.getStringCellValue().getBytes().length;
                        if (columnWidth < length) {
                            columnWidth = length;
                        }
                    }
                }
            }
            if (colNum == 0) {
                sheet.setColumnWidth(colNum, (columnWidth - 2) * 256);
            } else {
                sheet.setColumnWidth(colNum, (columnWidth + 4) * 256);
            }
        }
    }

    /*
     * 列头单元格样式
     */
    public XSSFCellStyle getColumnTopStyle(XSSFWorkbook workbook) {
        // 设置字体
        XSSFFont font = workbook.createFont();
        // 设置字体大小
        font.setFontHeightInPoints((short) 11);
        // 字体加粗
        font.setBold(true);
        // 设置字体名字
        font.setFontName("Courier New");
        // 设置样式;
        XSSFCellStyle style = workbook.createCellStyle();
        // 设置底边框;
        // style.setBorderBottom(XSSFCellStyle.BORDER_THIN);
        // 设置底边框颜色;
        // style.setBottomBorderColor(XSSFColor.BLACK.index);
        // 设置左边框;
        // style.setBorderLeft(XSSFCellStyle.BORDER_THIN);
        // 设置左边框颜色;
        // style.setLeftBorderColor(XSSFColor.BLACK.index);
        // 设置右边框;
        // style.setBorderRight(XSSFCellStyle.BORDER_THIN);
        // 设置右边框颜色;
        // style.setRightBorderColor(XSSFColor.BLACK.index);
        // 设置顶边框;
        // style.setBorderTop(XSSFCellStyle.BORDER_THIN);
        // 设置顶边框颜色;
        // style.setTopBorderColor(XSSFColor.BLACK.index);
        // 在样式用应用设置的字体;
        style.setFont(font);
        // style.setFillBackgroundColor(XSSFColor.AQUA.index);
        // style.setFillPattern(XSSFCellStyle.SOLID_FOREGROUND);
        // 设置自动换行;
        style.setWrapText(false);
        // 设置水平对齐的样式为居中对齐;
        style.setAlignment(HorizontalAlignment.CENTER);
        // 设置垂直对齐的样式为居中对齐;
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        return style;
    }

    /*
     * 列数据信息单元格样式
     */
    @SuppressWarnings("deprecation")
    public XSSFCellStyle getStyle(XSSFWorkbook workbook) {
        // 设置字体
        XSSFFont font = workbook.createFont();
        // 设置字体大小
        // font.setFontHeightInPoints((short)10);
        // 字体加粗
        // font.setBoldweight(XSSFFont.BOLDWEIGHT_BOLD);
        // 设置字体名字
        font.setFontName("Courier New");
        // 设置样式;
        XSSFCellStyle style = workbook.createCellStyle();
        // 设置底边框;
        style.setBorderBottom(BorderStyle.THIN);
        // 设置底边框颜色;
        style.setBottomBorderColor(HSSFColor.BLACK.index);
        // 设置左边框;
        style.setBorderLeft(BorderStyle.THIN);
        // 设置左边框颜色;
        style.setLeftBorderColor(HSSFColor.BLACK.index);
        // 设置右边框;
        style.setBorderRight(BorderStyle.THIN);
        // 设置右边框颜色;
        style.setRightBorderColor(HSSFColor.BLACK.index);
        // 设置顶边框;
        style.setBorderTop(BorderStyle.THIN);
        // 设置顶边框颜色;
        style.setTopBorderColor(HSSFColor.BLACK.index);
        // 在样式用应用设置的字体;
        style.setFont(font);
        // 设置自动换行;
        style.setWrapText(false);
        // 设置水平对齐的样式为居中对齐;
        style.setAlignment(HorizontalAlignment.CENTER);
        // 设置垂直对齐的样式为居中对齐;
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    /**
     * @param
     * @return void
     * @throws
     * @Title: exe
     * @Description:使用测试
     * @author CST-TONGLZ
     */
    public void exe(HttpServletResponse response) {
        String title = "测试";
        List<Column> cs = new ArrayList<Column>();
        cs.add(new Column("seq", "序号"));
        cs.add(new Column("code", "帐号"));
        cs.add(new Column("name", "姓名"));
        List<Map<String, Object>> data = new ArrayList<Map<String, Object>>();// 实际使用从DAO中获取
        ExportExcel ex = new ExportExcel(title, cs, data);
        try {
            ex.export(response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /*-------------------------------------------------以下专门用于系统中的报表统计-----------------------------------------------------*/
    @SuppressWarnings("deprecation")
    public void export2(HttpServletResponse response,Map<String,String> percentageMap,Integer type) throws Exception {
        try {
            XSSFWorkbook workbook = new XSSFWorkbook(); // 创建工作簿对象
            XSSFSheet sheet = workbook.createSheet(title); // 创建工作表
            if (columnGroups != null && columnGroups.size() > 0) {
                if (columns == null) {
                    columns = new ArrayList<Column>();
                }
                columns.clear();
                for (int i = 0; i < columnGroups.size(); i++) {
                    ColumnGroup g = columnGroups.get(i);
                    columns.addAll(g.getColumn());
                }
            }
            // 产生表格标题行-->title 第一行
            XSSFRow rowm = sheet.createRow(0);
            XSSFCell cellTiltle = rowm.createCell(0);
            XSSFCell cellTiltle2 = rowm.createCell(columns.size() - 1);
            XSSFRow rowm1 = sheet.createRow(1);
            XSSFCell cellTiltle1 = rowm1.createCell(columns.size() - 1);
            // sheet样式定义【getColumnTopStyle()/getStyle()均为自定义方法 - 在下面 - 可扩展】
            XSSFCellStyle columnTopStyle = getColumnTopStyle(workbook);// 获取列头样式对象
            /**
             * 导出前两行加边框
             */
            columnTopStyle.setBorderBottom(BorderStyle.THIN); //下边框
            columnTopStyle.setBorderLeft(BorderStyle.THIN);//左边框
            columnTopStyle.setBorderTop(BorderStyle.THIN);//上边框
            columnTopStyle.setBorderRight(BorderStyle.THIN);//右边框
            columnTopStyle.setAlignment(HorizontalAlignment.CENTER);//水平居中
            sheet.addMergedRegion(new CellRangeAddress(0, 1, 0, (columns.size() - 1)));
            cellTiltle.setCellStyle(columnTopStyle);
            cellTiltle2.setCellStyle(columnTopStyle);
            cellTiltle1.setCellStyle(columnTopStyle);
            cellTiltle.setCellValue(title);
            int creatIndex = 2;
            if (columnGroups != null && columnGroups.size() > 0) {
                XSSFRow groupName = sheet.createRow(creatIndex); // 第二行为组
                int columnCount = 0;
                XSSFCell groupCell;
                for (int i = 0; i < columnGroups.size(); i++) {
                    ColumnGroup g = columnGroups.get(i);
                    int size = g.getColumn().size();
                    groupCell = groupName.createCell(columnCount);
                    sheet.addMergedRegion(
                            new CellRangeAddress(creatIndex, creatIndex, columnCount, columnCount + size - 1));
                    groupCell.setCellStyle(columnTopStyle);
                    groupCell.setCellValue(g.getTitle());
                    columnCount += size;
                }
                creatIndex++;
            }
            // 定义所需列数--->第三行
            int columnNum = columns.size();
            XSSFRow rowRowName = sheet.createRow(creatIndex); //
            // 将列头设置到sheet的单元格中
            for (int n = 0; n < columnNum; n++) {
                XSSFCell cellRowName = rowRowName.createCell(n); // 创建列头对应个数的单元格
                cellRowName.setCellType(Cell.CELL_TYPE_STRING); // 设置列头单元格的数据类型
                XSSFRichTextString text = new XSSFRichTextString(columns.get(n).getTitle());
                cellRowName.setCellValue(text); // 设置列头单元格的值
                cellRowName.setCellStyle(columnTopStyle); // 设置列头单元格样式
            }
            creatIndex++;
            // 将查询出的数据设置到sheet对应的单元格中

            createDataRow2(workbook, sheet, creatIndex,percentageMap,type);
            doExport(workbook, response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 创建Excel的列
     *
     * @param workbook
     * @param sheet
     * @param creatIndex
     */
    @SuppressWarnings("deprecation")
    private void createDataRow2(XSSFWorkbook workbook, XSSFSheet sheet, int creatIndex,Map<String,String> percentageMap,Integer type) {
        String diskSuccessRateAll = percentageMap.get("diskSuccessRateAll");
        String diskSuccessProportionAll = percentageMap.get("diskSuccessProportionAll");
        String sortingSuccessRateAll = percentageMap.get("sortingSuccessRateAll");
        String sortingSuccessRateAll2 = percentageMap.get("sortingSuccessRateAll2");
        String successRateAll = percentageMap.get("successRateAll");
        String successRateAll2 = percentageMap.get("successRateAll2");

        XSSFCellStyle style = getStyle(workbook); // 单元格样式对象
        String key;
        Object value;
        int columnNum = columns.size();
        int diskSuccessRateNum = 0;
        int diskSuccessProportionNum = 0;
        int sortingSuccessRateNum = 0;
        int sortingSuccessRateNum2 = 0;
        int successRateNum = 0;
        int successRateNum2= 0;
        boolean isDiskSuccessRate = true;
        boolean isDiskSuccessProportion = true;
        boolean isSortingSuccessRate = true;
        boolean isSortingSuccessRate2 = true;
        boolean isSuccessRate = true;
        boolean isSuccessRate2 = true;
        SimpleDateFormat format;
        int[] columnSums = new int[columnNum]; // 用于存放每一列的数字值总和
        for (int i = 0; i < dataList.size(); i++) {
            Map<String, Object> obj = dataList.get(i);// 遍历每个对象
            XSSFRow row = sheet.createRow(i + creatIndex);// 创建所需的行数
            for (int j = 0; j < columns.size(); j++) {
                Column c = columns.get(j);
                key = c.getKey();
                XSSFCell cell = null; // 设置单元格的数据类型
                if (j == 0) {
                    cell = row.createCell(j, Cell.CELL_TYPE_NUMERIC);
                    cell.setCellValue(i + 1);
                } else {
                    cell = row.createCell(j, Cell.CELL_TYPE_STRING);
                    value = obj.get(key);
                    String keyStr = StringUtils.getStringValue(key);
                    if (diskSuccessRateNum == 0 && isDiskSuccessRate){
                        if (keyStr.equals("disk_success_rate")){
                            diskSuccessRateNum = cell.getColumnIndex();
                        }
                    }
                    if (diskSuccessProportionNum == 0 && isDiskSuccessProportion){
                        if (keyStr.equals("disk_success_proportion")){
                            diskSuccessProportionNum = cell.getColumnIndex();
                        }
                    }
                    if (sortingSuccessRateNum == 0 && isSortingSuccessRate){
                        if (keyStr.equals("sorting_success_rate")){
                            sortingSuccessRateNum = cell.getColumnIndex();
                        }
                    }
                    if (sortingSuccessRateNum2== 0 && isSortingSuccessRate2){
                        if (keyStr.equals("sorting_success_rate2")){
                            sortingSuccessRateNum2 = cell.getColumnIndex();
                        }
                    }
                    if (successRateNum == 0 && isSuccessRate){
                        if (keyStr.equals("success_rate")){
                            successRateNum = cell.getColumnIndex();
                        }
                    }
                    if (successRateNum2 == 0 && isSuccessRate2){
                        if (keyStr.equals("success_rate2")){
                            successRateNum2 = cell.getColumnIndex();
                        }
                    }

                    // 检查单元格的类型是否为数字类型，如果是则进行求和
                    if (value != null && value instanceof Number) {
                        double numericValue = ((Number) value).doubleValue();
                        cell.setCellValue(numericValue);
                        columnSums[j] += numericValue; // 将数字值添加到对应列的总和中
                    } else {
                        if (value != null && !"".equals(value)) {
                            cell.setCellValue(StringUtils.getStringValue(value));
                        }
                    }
                }
                cell.setCellStyle(style); // 设置单元格样式
            }
        }
        if (type != 5){
            // 在表格最后一行添加统计行
            XSSFRow totalRow = sheet.createRow(sheet.getLastRowNum() + 1);
            for (int colNum = 0; colNum < columnNum; colNum++) {
                XSSFCell totalCell = totalRow.createCell(colNum);

                if (colNum == 0) {
                    // 合并第一个被计算总和的列对应的单元格，并填入 "总计" 的内容
                    CellRangeAddress mergedRegion = new CellRangeAddress(totalRow.getRowNum(), totalRow.getRowNum(), colNum, colNum);
                    sheet.addMergedRegion(mergedRegion);
                    totalCell.setCellValue("总计");
                } else {
                    // 将每列的数字值总和填充到相应的单元格中
                    totalCell.setCellValue(columnSums[colNum]);
                    if (colNum == diskSuccessRateNum && isDiskSuccessRate){
                        totalCell.setCellValue(diskSuccessRateAll);
                        isDiskSuccessRate = false;
                    }
                    if (colNum == diskSuccessProportionNum && isDiskSuccessProportion){
                        totalCell.setCellValue(diskSuccessProportionAll);
                        isDiskSuccessProportion = false;
                    }
                    if (colNum == sortingSuccessRateNum && isSortingSuccessRate){
                        totalCell.setCellValue(sortingSuccessRateAll);
                        isSortingSuccessRate = false;
                    }
                    if (colNum == sortingSuccessRateNum2 && isSortingSuccessRate2){
                        totalCell.setCellValue(sortingSuccessRateAll2);
                        isSortingSuccessRate2 = false;
                    }
                    if (colNum == successRateNum && isSuccessRate){
                        totalCell.setCellValue(successRateAll);
                        isSuccessRate = false;
                    }
                    if (colNum == successRateNum2 && isSuccessRate2){
                        totalCell.setCellValue(successRateAll2);
                        isSuccessRate2 = false;
                    }
                }
                totalCell.setCellStyle(style);
            }
        }
        // 让列宽随着导出的列长自动适应
        for (int colNum = 0; colNum < columnNum; colNum++) {
            int columnWidth = sheet.getColumnWidth(colNum) / 256;
            for (int rowNum = 0; rowNum < sheet.getLastRowNum(); rowNum++) {
                XSSFRow currentRow;
                // 当前行未被使用过
                if (sheet.getRow(rowNum) == null) {
                    currentRow = sheet.createRow(rowNum);
                } else {
                    currentRow = sheet.getRow(rowNum);
                }
                if (currentRow.getCell(colNum) != null) {
                    XSSFCell currentCell = currentRow.getCell(colNum);
                    if (currentCell == null)
                        continue;
                    if (currentCell.getCellType() == Cell.CELL_TYPE_STRING) {
                        int length = currentCell.getStringCellValue().getBytes().length;
                        if (columnWidth < length) {
                            columnWidth = length;
                        }
                    }
                }
            }
            if (colNum == 0) {
                sheet.setColumnWidth(colNum, (columnWidth - 2) * 256);
            } else {
                sheet.setColumnWidth(colNum, (columnWidth + 4) * 256);
            }
        }
    }
}
