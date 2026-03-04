angular.module('app')
    .controller('loadPlatesStatisticsCtrl',['$scope', 'commonService', '$timeout','$compile','$stateParams', function ($scope, commonService,$timeout,$compile,$stateParams) {

        var is_first_flag =true;
        $scope.loadPlate ={}
        $scope.pages={
            rows:[]
        }
        $scope.loadPlate.casing_modle= "";
        $scope.loadPlate.viewType = 1;//默认值   默认为”天“
        $scope.typeName = "天";

        $scope.dateFormat = function(date){
            var month = date.getMonth() + 1;
            var strDate = date.getDate();
            if (month >= 1 && month <= 9) {
                month = "0" + month;
            }
            if (strDate >= 0 && strDate <= 9) {
                strDate = "0" + strDate;
            }
            var currentdate = date.getFullYear() + "-" + month + "-" + strDate;
            return currentdate;
        };

        if(!$scope.b_date){
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
        }
        if(!$scope.be_date){
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        }
        $scope.initValue = function (val){
            if(val == 'b_time'){
                $scope[val] = "00:00:00";
            }
            if(val == 'e_time'){
                $scope[val] = "23:59:59";
            }
        }
        $scope.reset = function () {
            $scope.loadPlate.casing_model = "";
            $scope.loadPlate.viewType = 1;
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        };

        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: false,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                storage: true, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '15%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '17%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '20',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }

        $scope.query = function (type) {

            //数据验证
            if ($scope.b_date == null || $scope.e_date == null) {
                commonService.showErrorMes("请先选择时间范围！");
                return;
            }

            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if($scope.b_date){
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date +" "+ b_time;
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
            }
            if ($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)) {
                commonService.showErrorMes("检测时间的开始时间不能大于结束时间！");
                return;
            }
            //验证24小时时间格式
            var reg = /^([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$/;
            if ($scope.b_date && !reg.test(b_time)) {
                $scope.b_time = "00:00:00";
                commonService.showErrorMes("请输入正确的开始时间！");
                return;
            }
            if ($scope.e_date && !reg.test(e_time)) {
                $scope.e_time = "00:00:00";
                commonService.showErrorMes("请输入正确的结束时间！");
                return;
            }
            if (!$scope.e_date && $scope.e_time) {
                $scope.e_time = "";
                commonService.showErrorMes("请先输入结束日期！");
                return;
            }
            if(!$scope.b_date || !$scope.b_time){
                commonService.showErrorMes("请输入开始时间！");
                return;
            }
            if(!$scope.e_date || !$scope.e_time){
                commonService.showErrorMes("请输入结束时间！");
                return;
            }

            //填充查询参数
            if (type !== undefined){
                if (type === 1){
                    $scope.typeName = "天";
                }else if (type == 2){
                    $scope.typeName = "周";
                }else if (type == 3){
                    $scope.typeName = "月";
                }
            }

            if ($scope.loadPlate.viewType == 1) {
                $scope.XName = "天";
            } else if ($scope.loadPlate.viewType == 2) {
                $scope.XName = "周";
            } else if ($scope.loadPlate.viewType == 3) {
                $scope.XName = "月份";
            }
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            if($scope.b_date){
                condition.filters.push({
                    "property":"start_time",
                    "operator":"ge",
                    "type":'String',
                    "value":b_date
                });
            }
            if($scope.e_date){
                condition.filters.push({
                    "property":"end_time",
                    "operator":"le",
                    "type":'String',
                    "value":e_date
                });
            }
            condition.filters.push({
                "property": "viewType",
                "operator": "eq",
                "type": 'String',
                "value": $scope.loadPlate.viewType
            });
            condition.filters.push({
                "property": "casing_model",
                "operator": "eq",
                "type": 'String',
                "value": $scope.loadPlate.casing_model
            })

            var url = "extension/synxfj/steelPlateFeeding/loadPlatesStatistics.do";
            commonService.post(url,condition).success(function (data, status, headers, config) {
                $scope.pages.rows = data;
                console.log(data);
                var xAxisData = [];
                var yAxisDataForB=[];
                var yAxisDataForC=[];
                var yAxisDataForD=[];
                var yAxisDataForE=[];

                data.forEach(function(item) {
                    if("总计" != item.loadStartTimeStr){
                        xAxisData.push(item.loadStartTimeStr);
                        yAxisDataForB.push(item.bqty);
                        yAxisDataForC.push(item.cqty);
                        yAxisDataForD.push(item.dqty);
                        yAxisDataForE.push(item.qty);
                    }
                })

                // 定义图表的配置项和数据
                option = {
                    tooltip: {},
                    legend: {
                        data:[  {name:'无钢板',icon:'rect'},
                            {name:'叠料钢板',icon:'rect'},
                            {name:'正常上料钢板',icon:'rect'},
                            {name:'上料钢板总数',icon:'rect'}],
                    },
                    xAxis: {
                        name: $scope.typeName,
                        data: xAxisData
                    },
                    yAxis: {
                        name: '数量'
                    },
                    series: [{
                        name: '无钢板',
                        type: 'line',
                        data: yAxisDataForB
                    },{
                        name: '叠料钢板',
                        type: 'line',
                        data: yAxisDataForC
                    },{
                        name: '正常上料钢板',
                        type: 'line',
                        data: yAxisDataForD
                    },{
                        name: '上料钢板总数',
                        type: 'line',
                        data: yAxisDataForE
                    },
                    ]
                };
                // 初始化图表
                var chart = echarts.init(document.getElementById('partCodingDiskLineChart'));
                // 使用指定的配置项和数据渲染图表
                chart.setOption(option);
                $timeout(function () {
                    //是否第一次创建表格
                    if (is_first_flag) {
                        $('#partCodingDiskStatistics table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                    } else {
                        $('#partCodingDiskStatistics table.datatable').datatable('load');
                    }
                    //编译按钮,否则删除按钮失效
                    $compile($('#partCodingDiskStatistics .controllbtn'))($scope);
                }, 500, true);
            });
        };

        $scope.query();
        //导出
        $scope.export = () => {
            //数据验证
            if ($scope.b_date == null || $scope.e_date == null) {
                commonService.showErrorMes("请先选择时间范围！");
                return;
            }

            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if($scope.b_date){
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date +" "+ b_time;
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
            }
            if ($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)) {
                commonService.showErrorMes("检测时间的开始时间不能大于结束时间！");
                return;
            }
            //验证24小时时间格式
            var reg = /^([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$/;
            if ($scope.b_date && !reg.test(b_time)) {
                $scope.b_time = "00:00:00";
                commonService.showErrorMes("请输入正确的开始时间！");
                return;
            }
            if ($scope.e_date && !reg.test(e_time)) {
                $scope.e_time = "00:00:00";
                commonService.showErrorMes("请输入正确的结束时间！");
                return;
            }
            if (!$scope.e_date && $scope.e_time) {
                $scope.e_time = "";
                commonService.showErrorMes("请先输入结束日期！");
                return;
            }
            if(!$scope.b_date || !$scope.b_time){
                commonService.showErrorMes("请输入开始时间！");
                return;
            }
            if(!$scope.e_date || !$scope.e_time){
                commonService.showErrorMes("请输入结束时间！");
                return;
            }

            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            if($scope.b_date){
                condition.filters.push({
                    "property":"start_time",
                    "operator":"ge",
                    "type":'String',
                    "value":b_date
                });
            }
            if($scope.e_date){
                condition.filters.push({
                    "property":"end_time",
                    "operator":"le",
                    "type":'String',
                    "value":e_date
                });
            }
            condition.filters.push({
                "property": "viewType",
                "operator": "eq",
                "type": 'String',
                "value": $scope.loadPlate.viewType
            });
            condition.filters.push({
                "property": "casing_model",
                "operator": "eq",
                "type": 'String',
                "value": $scope.loadPlate.casing_model
            })

            commonService.post('/extension/synxfj/steelPlateFeeding/export.do',condition,{responseType:"arraybuffer"}).success(function (data, status, headers, config) {
                saveAs(new Blob([data], { type: 'application/octet-stream' }),Date.now()+"_上料钢板数统计表.xlsx");
            });
        }
    }]);
