package com.tjpd.platform.util.excel;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @创建人 hexj
 * @创建时间 2024/7/22
 * @描述
 */
public class ReadExcelUtil {
    /**
     * 读取excel文件数据，所有的sheet数据
     * 返回数据格式 [{sheetName=用户信息, data=[{姓名=王海, 年龄=1}, {姓名=李四, 年龄=2}]}, {sheetName=操作记录, data=[{操作记录=方法, 操作人=25}, {操作记录=发发发, 操作人=25}]}, {sheetName=Sheet3, data=[]}]
     * @param file
     * @return
     * @throws IOException
     */
    public static List<Map<String, Object>> readExcel(File file) throws IOException {
        List<Map<String, Object>> allList = new ArrayList<>();
        // 获取excel工作簿对象
        String fileName = file.getName();
        String substring = fileName.substring(fileName.lastIndexOf("."));
        HSSFWorkbook workbook = null;
        XSSFWorkbook workbookXss = null;
        if (".xls".equals(substring)) {
            workbook = new HSSFWorkbook(new FileInputStream(file));
            allList = readSheet(workbook, null);
        } else if (".xlsx".equals(substring)) {
            workbookXss = new XSSFWorkbook(new FileInputStream(file));
            allList = readSheet(null, workbookXss);
        }
      //  System.out.println(allList);
        return allList;
    }

    /**
     * 读取所有sheet数据
     * @param workbooks
     * @param workbookXss
     * @return
     */
    public static List<Map<String, Object>> readSheet(HSSFWorkbook workbooks, XSSFWorkbook workbookXss){
        List<Map<String, Object>> allList = new ArrayList<>();
        Workbook sheets = workbooks != null ? workbooks : workbookXss;
        Sheet sheet = sheets.getSheetAt(0);
        List<String> headerList = new ArrayList<>();
        List<Map<String, Object>> dataList = new ArrayList<>();
        int i =0;
        for (Row row : sheet) {
            if (i == 0) {
                for (Cell cell : row) {
                    headerList.add(CellValueUtil.getCellValue(cell)+"");
                }
            } else {
                Map<String, Object> map = new HashMap<>();
                int j = 0;
                for (Cell cell : row) {
                    map.put(headerList.get(j), CellValueUtil.getCellValue(cell));
                    j++;
                }
                dataList.add(map);
            }
            i++;
        }
        Map<String, Object> map = new HashMap<>();
        map.put("sheetName",sheet.getSheetName());
        map.put("data",dataList);
        allList.add(map);
        return allList;
    }

    public static void main(String[] args) throws IOException {

        File file = new File("D:\\测试excel.xlsx");
        readExcel(file);
        File file1 = new File("D:\\测试excel.xls");
        readExcel(file1);
    }

}
