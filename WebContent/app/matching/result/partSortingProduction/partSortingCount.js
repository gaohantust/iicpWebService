angular.module('app')
    .controller('partSortingCountCtr',['$scope', 'commonService', '$timeout','$compile','$stateParams', function ($scope, commonService,$timeout,$compile,$stateParams) {
        $scope.viewType = 0;//默认值   默认为”时“
        $scope.stations={}
        $scope.showSuccessRate1 = true;
        $scope.showSuccessRate2 = true;
        $scope.changeSuccessRate1 = function(){
            $scope.showSuccessRate1 =!$scope.showSuccessRate1 ;
            console.log($scope.showSuccessRate1)
            $timeout(function () {
                //是否第一次创建表格
                if (is_first_flag) {
                    $('#partSortingProduction table.datatable').datatable($scope.getOptions());
                    is_first_flag = false;
                } else {
                    $('#partSortingProduction table.datatable').datatable('load');
                }
                //是否显示滚动条
                if ($scope.pages.length == 0) {
                    console.log("不显示")
                    $('.datatable>.scroll-wrapper').css('display', 'none');
                }
                //编译按钮,否则删除按钮失效
                $compile($('#partSortingProduction .controllbtn'))($scope);
            }, 500, true);

        }
        $scope.changeSuccessRate2 = function(){
            $scope.showSuccessRate2 =!$scope.showSuccessRate2 ;
            console.log($scope.showSuccessRate2)
            $timeout(function () {
                //是否第一次创建表格
                if (is_first_flag) {
                    $('#partSortingProduction table.datatable').datatable($scope.getOptions());
                    is_first_flag = false;
                } else {
                    $('#partSortingProduction table.datatable').datatable('load');
                }
                //是否显示滚动条
                if ($scope.pages.length == 0) {
                    console.log("不显示")
                    $('.datatable>.scroll-wrapper').css('display', 'none');
                }
                //编译按钮,否则删除按钮失效
                $compile($('#partSortingProduction .controllbtn'))($scope);
            }, 500, true);
        }
        $scope.pages={
            rows:[]
        }
        $scope.typeName = "时";
        if ($stateParams.b_date) {
            $scope.b_date = $stateParams.b_date;//开始检测时间 起
        }
        if ($stateParams.b_time) {
            $scope.b_time = $stateParams.b_time;//开始检测时间 起
        }
        if ($stateParams.e_date) {
            $scope.e_date = $stateParams.e_date;//开始检测时间 止
        }
        if ($stateParams.e_time) {
            $scope.e_time = $stateParams.e_time;//开始检测时间 止
        }
        $scope.dateFormat = function(date){
            var seperator1 = "-";
            var seperator2 = ":";
            var month = date.getMonth() + 1;
            var strDate = date.getDate();
            var hours = date.getHours();
            var minutes = date.getMinutes();
            var seconds = date.getSeconds();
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
            $scope.stations.station_no = "";
            $scope.part_model = "";
            $scope.viewType = 0;
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
        };
        console.log("$scope.xAxisData",$scope.xAxisData)
        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: false,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                storage: true, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '20%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '17%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '20',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }
        var is_first_flag =true;
        $scope.query = function (type) {
            if ($scope.b_date == null || $scope.e_date == null) {
                commonService.showErrorMes("请先选择时间范围！");
                return;
            }
            var title ="按时统计分拣工件数";//默认按时
            if (type !== undefined){
                if (type === 1){
                    title ="按天统计分拣工件数";
                    $scope.typeName = "天";
                }else if (type == 2){
                    title ="按周统计分拣工件数";
                    $scope.typeName = "周";
                }else if (type == 3){
                    title ="按月统计分拣工件数";
                    $scope.typeName = "月";
                }else if (type == 0){
                    title ="按时统计分拣工件数";
                    $scope.typeName = "时";
                }
            }
            var url = "stationSortingResult/queryList.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if($scope.b_date){
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date +" "+ b_time;
                condition.filters.push({"property":"start_time","operator":"ge","type":'String',"value":b_date});
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
                condition.filters.push({"property":"end_time","operator":"le","type":'String',"value":e_date});
            }
            if ($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)) {
                commonService.showErrorMes("检测时间的开始时间不能大于结束时间！");
                return;
            }
            // if($scope.model_not_null){
            // 	condition.filters.push({"property":"model","operator":"isNotNull","type":'String',"value":true});
            // 	$scope.model_not_null = null; //只用一次
            // }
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
            if ($scope.viewType == 1) {
                //option.title.text = "按天统计分拣钢板数";
                console.log("option", option)
                $scope.XName = "天";
                condition.filters.push({
                    "property": "viewType",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.viewType
                });
            } else if ($scope.viewType == 2) {
                //option.title.text = "按周统计分拣钢板数";
                $scope.XName = "周";
                condition.filters.push({
                    "property": "viewType",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.viewType
                });
            } else if ($scope.viewType == 3) {
                //option.title.text = "按月统计分拣钢板数";
                $scope.XName = "月份";
                condition.filters.push({
                    "property": "viewType",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.viewType
                });
            } else if ($scope.viewType == 0) {
                //option.title.text = "按时统计分拣钢板数";
                $scope.XName = "时";
                condition.filters.push({
                    "property": "viewType",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.viewType
                });
            }
            condition.filters.push({
                "property": "station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.stations.station_no
            })
            var requirement = {
                condition:condition,
                type:2 //工件分拣产量统计
            }
            commonService.post(url,requirement).success(function (data, status, headers, config) {
                $scope.pages = data;
                $scope.sortingSuccessRateAll = "0.00%";
                $scope.sortingSuccessRateAll2 = "0.00%";
                $scope.pages.rows.forEach(function(item) {
                    var sortingSuccessRate = ((item.succeed_nums) / (item.configured_failed_nums + item.succeed_nums+ item.failed_nums+ item.force_finished_nums)) * 100;
                    var sortingSuccessRate2 = ((item.succeed_nums) / (item.configured_failed_nums + item.succeed_nums+ item.failed_nums)) * 100;
                    if (item.sorting_succeed_nums === 0){
                        item.success_rate = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.configured_failed_nums + item.succeed_nums+ item.failed_nums+ item.force_finished_nums) > 0){
                        item.success_rate = sortingSuccessRate.toFixed(2) + "%";//分拣成功率
                    }
                    item.success_rate2 = "0.00%";
                    if (item.sorting_succeed_nums === 0){
                        item.success_rate2 = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.configured_failed_nums + item.succeed_nums+ item.failed_nums) > 0){
                        item.success_rate2 = sortingSuccessRate2.toFixed(2) + "%";//分拣成功率
                    }
                    if ($scope.getTotal('succeed_nums') === 0){
                        $scope.sortingSuccessRateAll = "0.00%";
                    }else if ($scope.getTotal('succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')+$scope.getTotal('force_finished_nums')) > 0){
                        $scope.sortingSuccessRateAll = (($scope.getTotal('succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')+$scope.getTotal('force_finished_nums')))*100).toFixed(2)+"%";
                    }

                    if ($scope.getTotal('succeed_nums') === 0){
                        $scope.sortingSuccessRateAll2 = "0.00%";
                    }else if ($scope.getTotal('succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')) > 0){
                        $scope.sortingSuccessRateAll2 = (($scope.getTotal('succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')))*100).toFixed(2)+"%";
                    }

                    //0时 1天 2周 3月
                    if ($scope.viewType === 0) {
                        item.dateForTable = item.work_hour;
                    }
                    if ($scope.viewType === 1) {
                        item.dateForTable = item.work_date;
                    }
                    if ($scope.viewType === 2) {
                        item.dateForTable = item.work_month + " " + item.work_week;
                    }
                    if ($scope.viewType === 3) {
                        item.dateForTable = item.work_month;
                    }
                });
                console.log("pages",$scope.pages);
                console.log("pages.rows",$scope.pages.rows);
                /*var xAxisData = $scope.pages.rows.map(function(item) {
                    return item.work_date;
                });
                var yAxisData = $scope.pages.rows.map(function (item){
                    return item.part_num;
                })*/
                // 创建一个对象，用于存储每个日期对应的数量
                var dateNumMap = {};

                // 遍历数据，统计每个日期对应的数量
                $scope.pages.rows.forEach(function(item) {
                    //0时 1天 2周 3月
                    var date;
                    if ($scope.viewType === 0) {
                        item.dateForTable = item.work_hour;
                        date = item.work_hour;
                    }
                    if ($scope.viewType === 1) {
                        item.dateForTable = item.work_date;
                        date = item.work_date;
                    }
                    if ($scope.viewType === 2) {
                        /*item.dateForTable = item.work_month.split("-")[0] + " " + item.work_week;
                        date = item.work_week;*/
                        var workDate = new Date(item.work_date);
                        var firstDayOfMonth = new Date(workDate.getFullYear(), workDate.getMonth(), 1);
                        var daysDiff = workDate.getDate() - firstDayOfMonth.getDate();
                        var weekOfMonth = Math.ceil((daysDiff + firstDayOfMonth.getDay() + 1) / 7);

                        item.dateForTable = item.work_date.split("-")[0] + "-" + item.work_date.split("-")[1] + " " + weekOfMonth;
                        date = item.work_date.split("-")[0] + "-" + item.work_date.split("-")[1] + "-" + weekOfMonth;
                    }
                    if ($scope.viewType === 3) {
                        item.dateForTable = item.work_month;
                        date = item.work_month;
                    }
                    var num = item.part_num;

                    // 如果日期已存在，则累加数量
                    if (dateNumMap[date]) {
                        dateNumMap[date] += num;
                    } else {
                        dateNumMap[date] = num;
                    }
                });

                // 从对象中提取日期和对应的数量
                var xAxisData = Object.keys(dateNumMap);
                var yAxisData = xAxisData.map(function(date) {
                    return dateNumMap[date];
                });
                if ($scope.viewType == 0){

                }
                // 定义图表的配置项和数据
                option = {
                    title: {
                        text: title,
                        textStyle: {
                            fontSize: 16,
                            color: '#333',
                            fontWeight: 'bold'
                        },
                        left: 'center',
                        top: '2%'
                    },
                    tooltip: {},
                    xAxis: {
                        name: '分拣时间'+"("+$scope.typeName+")",
                        data: xAxisData
                    },
                    yAxis: {
                        name: '工件数'
                    },
                    series: [{
                        name: '工件数',
                        type: 'line',
                        smooth: true,//将折线改成平滑曲线
                        data: yAxisData
                    }]
                };
                // 初始化图表
                var chart = echarts.init(document.getElementById('lineChart'));
                // 使用指定的配置项和数据渲染图表
                chart.setOption(option);
                $timeout(function () {
                    //是否第一次创建表格
                    if (is_first_flag) {
                        $('#partSortingProduction table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                    } else {
                        $('#partSortingProduction table.datatable').datatable('load');
                    }
                    //是否显示滚动条
                    if ($scope.pages.length == 0) {
                        console.log("不显示")
                        $('.datatable>.scroll-wrapper').css('display', 'none');
                    }
                    //编译按钮,否则删除按钮失效
                    $compile($('#partSortingProduction .controllbtn'))($scope);
                }, 500, true);
                $scope.query1(type);
            });

        };

        $scope.query1 = function (type) {
            var url = "stationSortingResult/queryList.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            condition.pageSize = -1;
            var requirement = {
                condition:condition,
                type:2 //工件分拣产量统计
            }

            if ($scope.b_date == null || $scope.e_date == null) {
                commonService.showErrorMes("请先选择时间范围！");
                return;
            }
            var title ="按时统计分拣工件数";//默认按时
            if (type !== undefined){
                if (type === 1){
                    title ="按天统计分拣工件数";
                    $scope.typeName = "天";
                }else if (type == 2){
                    title ="按周统计分拣工件数";
                    $scope.typeName = "周";
                }else if (type == 3){
                    title ="按月统计分拣工件数";
                    $scope.typeName = "月";
                }else if (type == 0){
                    title ="按时统计分拣工件数";
                    $scope.typeName = "时";
                }
            }



            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if($scope.b_date){
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date +" "+ b_time;
                condition.filters.push({"property":"start_time","operator":"ge","type":'String',"value":b_date});
            }
            if($scope.e_date){
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date +" "+ e_time;
                condition.filters.push({"property":"end_time","operator":"le","type":'String',"value":e_date});
            }
            if ($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)) {
                commonService.showErrorMes("检测时间的开始时间不能大于结束时间！");
                return;
            }
            // if($scope.model_not_null){
            // 	condition.filters.push({"property":"model","operator":"isNotNull","type":'String',"value":true});
            // 	$scope.model_not_null = null; //只用一次
            // }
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
            if ($scope.viewType == 1) {
                //option.title.text = "按天统计分拣钢板数";
                console.log("option", option)
                $scope.XName = "天";
                condition.filters.push({
                    "property": "viewType",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.viewType
                });
            } else if ($scope.viewType == 2) {
                //option.title.text = "按周统计分拣钢板数";
                $scope.XName = "周";
                condition.filters.push({
                    "property": "viewType",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.viewType
                });
            } else if ($scope.viewType == 3) {
                //option.title.text = "按月统计分拣钢板数";
                $scope.XName = "月份";
                condition.filters.push({
                    "property": "viewType",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.viewType
                });
            } else if ($scope.viewType == 0) {
                //option.title.text = "按时统计分拣钢板数";
                $scope.XName = "时";
                condition.filters.push({
                    "property": "viewType",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.viewType
                });
            }
            condition.filters.push({
                "property": "station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.stations.station_no
            })
            commonService.post(url,requirement).success(function (data, status, headers, config) {
                $scope.pages1 = data;
                $scope.sortingSuccessRateAll21 = "0.00%";
                $scope.sortingSuccessRateAll = "0.00%";
                $scope.pages1.rows.forEach(function(item) {
                    var sortingSuccessRate = ((item.succeed_nums) / (item.configured_failed_nums + item.succeed_nums+ item.failed_nums+ item.force_finished_nums)) * 100;
                    var sortingSuccessRate2 = ((item.succeed_nums) / (item.configured_failed_nums + item.succeed_nums+ item.failed_nums)) * 100;

                    if (item.sorting_succeed_nums === 0){
                        item.success_rate = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.configured_failed_nums + item.succeed_nums+ item.failed_nums+ item.force_finished_nums) > 0){
                        item.success_rate = sortingSuccessRate.toFixed(2) + "%";//分拣成功率
                    }
                    item.success_rate2 = "0.00%";
                    if (item.sorting_succeed_nums === 0){
                        item.success_rate2 = "0.00%";
                    }else if (item.disk_succeed_nums !== 0 && (item.configured_failed_nums + item.succeed_nums+ item.failed_nums) > 0){
                        item.success_rate2 = sortingSuccessRate2.toFixed(2) + "%";//分拣成功率
                    }


                    if ($scope.getTotal('succeed_nums') === 0){
                        $scope.sortingSuccessRateAll = "0.00%";
                    }else if ($scope.getTotal('succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')+$scope.getTotal('force_finished_nums')) > 0){
                        $scope.sortingSuccessRateAll = (($scope.getTotal('succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')+$scope.getTotal('force_finished_nums')))*100).toFixed(2)+"%";
                    }

                    if ($scope.getTotal('succeed_nums') === 0){
                        $scope.sortingSuccessRateAll21 = "0.00%";
                    }else if ($scope.getTotal('succeed_nums') !== 0 && ($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')) > 0){
                        $scope.sortingSuccessRateAll21 = (($scope.getTotal('succeed_nums')/($scope.getTotal('configured_failed_nums')+$scope.getTotal('succeed_nums')+$scope.getTotal('failed_nums')))*100).toFixed(2)+"%";
                    }

                    //0时 1天 2周 3月
                    if ($scope.viewType === 0) {
                        item.dateForTable = item.work_hour;
                    }
                    if ($scope.viewType === 1) {
                        item.dateForTable = item.work_date;
                    }
                    if ($scope.viewType === 2) {
                        item.dateForTable = item.work_month + " " + item.work_week;
                    }
                    if ($scope.viewType === 3) {
                        item.dateForTable = item.work_month;
                    }
                });
                console.log("pages1",$scope.pages1);

                var dateNumMap = {};

                // 遍历数据，统计每个日期对应的数量
                $scope.pages1.rows.forEach(function(item) {
                    //0时 1天 2周 3月
                    var date;
                    if ($scope.viewType === 0) {
                        item.dateForTable = item.work_hour;
                        date = item.work_hour;
                    }
                    if ($scope.viewType === 1) {
                        item.dateForTable = item.work_date;
                        date = item.work_date;
                    }
                    if ($scope.viewType === 2) {
                        /*item.dateForTable = item.work_month.split("-")[0] + " " + item.work_week;
                        date = item.work_week;*/
                        var workDate = new Date(item.work_date);
                        var firstDayOfMonth = new Date(workDate.getFullYear(), workDate.getMonth(), 1);
                        var daysDiff = workDate.getDate() - firstDayOfMonth.getDate();
                        var weekOfMonth = Math.ceil((daysDiff + firstDayOfMonth.getDay() + 1) / 7);

                        item.dateForTable = item.work_date.split("-")[0] + "-" + item.work_date.split("-")[1] + " " + weekOfMonth;
                        date = item.work_date.split("-")[0] + "-" + item.work_date.split("-")[1] + "-" + weekOfMonth;
                    }
                    if ($scope.viewType === 3) {
                        item.dateForTable = item.work_month;
                        date = item.work_month;
                    }
                    var num = item.part_num;

                    // 如果日期已存在，则累加数量
                    if (dateNumMap[date]) {
                        dateNumMap[date] += num;
                    } else {
                        dateNumMap[date] = num;
                    }
                });

                // 从对象中提取日期和对应的数量
                var xAxisData = Object.keys(dateNumMap);
                var yAxisData = xAxisData.map(function(date) {
                    return dateNumMap[date];
                });
                if ($scope.viewType == 0){

                }
                // 定义图表的配置项和数据
                option = {
                    title: {
                        text: title,
                        textStyle: {
                            fontSize: 16,
                            color: '#333',
                            fontWeight: 'bold'
                        },
                        left: 'center',
                        top: '2%'
                    },
                    tooltip: {},
                    xAxis: {
                        name: '分拣时间'+"("+$scope.typeName+")",
                        data: xAxisData
                    },
                    yAxis: {
                        name: '工件数'
                    },
                    series: [{
                        name: '工件数',
                        type: 'line',
                        smooth: true,//将折线改成平滑曲线
                        data: yAxisData
                    }]
                };
                // 初始化图表
                var chart = echarts.init(document.getElementById('lineChart'));
                // 使用指定的配置项和数据渲染图表
                chart.setOption(option);

            });
        };
        $scope.getTotal = function (column) {
            let total = 0;
            for (let i = 0; i < $scope.pages.rows.length; i++) {
                total += parseFloat($scope.pages.rows[i][column]) || 0;
            }
            return total;
        };
        $scope.queryStationNo = () => {
            var url="/sortingResults/initStationTree.do"
            commonService.post(url,1).success(function (data, status, headers, config) {
                $scope.stations = data;
                console.log("$scope.stations------------------",$scope.stations)
            });
        }
        $scope.queryStationNo();
        $scope.query();
        //导出
        $scope.export = () => {
            var type = 'application/octet-stream';
            var time = "";
            if ($scope.viewType === 0) {
                time = "分拣时间（时）";
            }
            if ($scope.viewType === 1) {
                time = "分拣时间（天）";
            }
            if ($scope.viewType === 2) {
                time = "分拣时间（周）";
            }
            if ($scope.viewType === 3) {
                time = "分拣时间（月）";
            }
            var json = {
                data:$scope.pages.rows,
                type:2, //工件分拣结果按人任务统计
                successRateAll:$scope.sortingSuccessRateAll,//总分拣成功率
                successRateAll2:$scope.sortingSuccessRateAll21,//总分拣成功率
                time: time
            }
            commonService.post('stationSortingResult/export.do',json,{responseType:"arraybuffer"}).success(function (data, status, headers, config) {
                saveAs(new Blob([data], { type: type }),Date.now()+"_工件分拣产量统计表.xlsx");
            });
        }
    }]);
