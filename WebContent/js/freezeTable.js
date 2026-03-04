/*
 * 锁定表头和列
 * 
 * 参数定义
 *   table - 要锁定的表格元素或者表格ID
 *   freezeRowNum - 要锁定的前几行行数，如果行不锁定，则设置为0
 *   freezeColumnNum - 要锁定的前几列列数，如果列不锁定，则设置为0
 *   width - 表格的滚动区域宽度
 *   height - 表格的滚动区域高度
 *   
 *   父级窗口定义了宽和高时，可以直接调用 initFreezeTable(),需要以下条件
 *   1. table标签指定class样式名 .freezeTable
 *   2. autoinit="true" freezeRowNum="2" freezeColumnNum="2" 
 */
function freezeTable(table, freezeRowNum, freezeColumnNum, width, height) {
	if (typeof (freezeRowNum) == 'string')
		freezeRowNum = parseInt(freezeRowNum)

	if (typeof (freezeColumnNum) == 'string')
		freezeColumnNum = parseInt(freezeColumnNum)

	var tableId;
	if (typeof (table) == 'string') {
		tableId = table;
		table = $('#' + tableId);
	} else
		tableId = table.attr('id');

	var divTableLayout = $("#" + tableId + "_tableLayout");

//	if (divTableLayout.length != 0) {
//		divTableLayout.before(table);
//		divTableLayout.empty();
//	} else {
	if(divTableLayout!=null)
		divTableLayout.remove();
	
	table.before("<div id='" + tableId
			+ "_tableLayout' style='overflow:hidden;height:" + height
			+ "px; width:" + width + "px;'></div>");

	divTableLayout = $("#" + tableId + "_tableLayout");
//	}

	var html = '';
	if (freezeRowNum > 0 && freezeColumnNum > 0)
		html += '<div id="' + tableId
				+ '_tableFix" style="padding: 0px;"></div>';

	if (freezeRowNum > 0)
		html += '<div id="' + tableId
				+ '_tableHead" style="padding: 0px;"></div>';

	if (freezeColumnNum > 0)
		html += '<div id="' + tableId
				+ '_tableColumn" style="padding: 0px;"></div>';

	html += '<div id="' + tableId + '_tableData" style="padding: 0px;"></div>';

	$(html).appendTo("#" + tableId + "_tableLayout");

	var divTableFix = freezeRowNum > 0 && freezeColumnNum > 0 ? $("#" + tableId
			+ "_tableFix") : null;
	var divTableHead = freezeRowNum > 0 ? $("#" + tableId + "_tableHead")
			: null;
	var divTableColumn = freezeColumnNum > 0 ? $("#" + tableId + "_tableColumn")
			: null;
	var divTableData = $("#" + tableId + "_tableData");
	var tableDataBak = table.clone(true);
	tableDataBak.attr("id", tableId + "_tableDataClone");
	divTableData.append(tableDataBak);

	if (divTableFix != null) {
		var tableFixClone = table.clone(true);
		tableFixClone.attr("id", tableId + "_tableFixClone");
		divTableFix.append(tableFixClone);
	}

	if (divTableHead != null) {
		var tableHeadClone = table.clone(true);
		tableHeadClone.attr("id", tableId + "_tableHeadClone");
		divTableHead.append(tableHeadClone);
	}

	if (divTableColumn != null) {
		var tableColumnClone = table.clone(true);
		tableColumnClone.attr("id", tableId + "_tableColumnClone");
		divTableColumn.append(tableColumnClone);
	}
	
	//原始表格隐藏
	table.hide();
	
	$("#" + tableId + "_tableLayout table").css("margin", "0");

	if (freezeRowNum > 0) {
		var HeadHeight = 0;
		var ignoreRowNum = 0;
		$("#" + tableId + "_tableHead tr:lt(" + freezeRowNum + ")").each(function() {
			if (ignoreRowNum > 0)
				ignoreRowNum--;
			else {
				var td = null;
				$(this).find('th, td').each(function() {
					if($(this).css("display")=='none'){
						//隐藏的列不计算在冻结列内,跳过
						return true;
					}else{
						td = $(this);
						return;
					}
				});
				HeadHeight += td.outerHeight(true);
	
				ignoreRowNum = td.attr('rowSpan');
				if (typeof (ignoreRowNum) == 'undefined')
					ignoreRowNum = 0;
				else
					ignoreRowNum = parseInt(ignoreRowNum) - 1;
			}
		});
		HeadHeight += 2;

		divTableHead.css("height", HeadHeight);
		divTableFix != null && divTableFix.css("height", HeadHeight);
	}

	if (freezeColumnNum > 0) {
		var ColumnsWidth = 0;
		var ColumnsNumber = 0;
		$("#" + tableId + "_tableColumn tr:eq(0)").find("td:lt(" + freezeColumnNum + "), th:lt(" + freezeColumnNum + ")").each(function () {
			if (ColumnsNumber >= freezeColumnNum)
				return;
			//隐藏的列不计算在冻结列内,跳过
			if($(this).css("display")=='none'){
				return true;
			}else{
				ColumnsWidth += $(this).outerWidth(true);
				ColumnsNumber += $(this).attr('colSpan') ? parseInt($(this).attr('colSpan')) : 1;
			}
		});
		ColumnsWidth += 2;

		divTableColumn.css("width", ColumnsWidth);
		divTableFix != null && divTableFix.css("width", ColumnsWidth);
	}

	divTableData.scroll(function() {
		divTableHead != null && divTableHead.scrollLeft(divTableData.scrollLeft());
		divTableColumn != null && divTableColumn.scrollTop(divTableData.scrollTop());
	});

	divTableFix != null && divTableFix.css({
		"overflow" : "hidden",
		"position" : "absolute",
		"z-index" : "50"
	});
	divTableHead != null && divTableHead.css({
		"overflow" : "hidden",
		"width" : width - 11,
		"position" : "absolute",
		"z-index" : "45"
	});
	divTableColumn != null && divTableColumn.css({
		"overflow" : "hidden",
		"height" : height - 10,
		"position" : "absolute",
		"z-index" : "40"
	});
	divTableData.css({
		"overflow" : "scroll",
		"width" : width,
		"height" : height,
		"position" : "absolute"
	});

	divTableFix != null && divTableFix.offset(divTableLayout.offset());
	divTableHead != null && divTableHead.offset(divTableLayout.offset());
	divTableColumn != null && divTableColumn.offset(divTableLayout.offset());
	divTableData.offset(divTableLayout.offset());
}

/*
 * 调整锁定表的宽度和高度，这个函数在resize事件中调用
 * 
 * 参数定义
 *   table - 要锁定的表格元素或者表格ID
 *   width - 表格的滚动区域宽度
 *   height - 表格的滚动区域高度
 */
function adjustTableSize(table, width, height) {
	var tableId;
	if (typeof (table) == 'string')
		tableId = table;
	else
		tableId = table.attr('id');
	
	var divTableLayout = $("#" + tableId + "_tableLayout");
	divTableLayout.width(width).height(height);
	$("#" + tableId + "_tableFix").offset(divTableLayout.offset());
	$("#" + tableId + "_tableHead").width(width - 11).offset(divTableLayout.offset());
	$("#" + tableId + "_tableColumn").height(height - 10).offset(divTableLayout.offset());
	$("#" + tableId + "_tableData").width(width).height(height).offset(divTableLayout.offset());
}

function pageHeight(tableId) {
	//下面这个算法高度少了10px
	//return document.getElementById(tableId).parentElement.clientHeight;
	return $('#'+tableId).parent().height();
};

//返回当前页面宽度
function pageWidth(tableId) {
	//下面这个算法宽度少了10px
	//return document.getElementById(tableId).parentElement.clientWidth;
	return $('#'+tableId).parent().width();
};

/**
 * 表格初始化
 */
var FREEZE_TABLE_IS_INIT = false;
var FREEZE_TABLE_TIMEOUT = null;
function initFreezeTable(rows, cols) {
	if (FREEZE_TABLE_IS_INIT)
		return;
	var table = $(".freezeTable").eq(0);
	var tableId = table.attr('id');
	var freezeRowNum = table.attr('freezeRowNum');
	var freezeColumnNum = table.attr('freezeColumnNum');
	if (typeof (rows) != 'undefined' || typeof (cols) != 'undefined'){
		freezeTable(table, rows || 0, cols || 0, pageWidth(tableId), pageHeight(tableId));
		//修改初始化标记
		FREEZE_TABLE_IS_INIT = true;
	}else if(typeof (freezeRowNum) != 'undefined' || typeof (freezeColumnNum) != 'undefined') {
		freezeTable(table, freezeRowNum || 0, freezeColumnNum || 0, pageWidth(tableId), pageHeight(tableId));
		//修改初始化标记
		FREEZE_TABLE_IS_INIT = true;
		//完成尺寸变化监听flag;
		 var flag = false;
		 $('#'+tableId).parent().resize(function() {
		   if (flag) return ;
		   FREEZE_TABLE_TIMEOUT = setTimeout(function() { 
		     adjustTableSize(tableId, pageWidth(tableId), pageHeight(tableId)); 
		     flag = false; 
		   }, 100);
		   flag = true;
		 });
	}
}

function destroyFreezeTable() {
	var table = $(".freezeTable").last();
	var tableId = table.attr('id');
	//冻结表格删除
	var freezeTableObj = $("#" + tableId + "_tableLayout");
	if (freezeTableObj!=null)
		freezeTableObj.remove();
	//修改标记
	FREEZE_TABLE_IS_INIT = false;
}

$(document).ready(function() {
	var table = $(".freezeTable").eq(0);
	var autoinit = table.attr('autoinit');
	if (typeof (autoinit) != 'undefined' && autoinit == "true") {
		initFreezeTable();
	}
});