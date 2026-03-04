angular.module('app')
    .controller('partMatchingCtrl',['$scope', 'commonService', '$timeout','$compile','$stateParams', function ($scope, commonService,$timeout,$compile,$stateParams) {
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
        $scope.stations={}
        /*type:0  成功  1 失败*/
        $scope.status=[
            {
                name:"码盘成功",
                type:0,
            },
            {
                name:"抓取失败",
                type:1,
            }
        ]
        $scope.statusDetail=[
            {
                status: 5,
                statusName:'|--5_自动码盘成功',
                type:0
            },
            {
                status: 8,
                statusName:'|--8_人工码盘成功',
                type:0
            },
            {
                status: 3,
                statusName:'|--3_自动码盘失败',
                type:1
            },
            {
                status: 9,
                statusName:'|--9_人工码盘失败',
                type:1
            },
            {
                status: 1,
                statusName:'|--1_无工件',
                type:1
            },
            {
                status: 2,
                statusName:'|--2_未识别',
                type:1
            },
            {
                status: 4,
                statusName:'--4_无法码盘（超出托盘）',
                type:1
            },
            {
                status: 6,
                statusName:'--6_托盘无法放置该工件（虚拟托盘剩余空间不足）',
                type:1
            },
            {
                status: 7,
                statusName:'--7_行程受限无法抓取',
                type:1
            }
        ]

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
        $scope.reset = () => {
            $scope.b_date = new Date();
            $scope.b_time = "00:00:00";
            $scope.e_date = new Date();
            $scope.e_time = "23:59:59";
            $scope.stations.station_no = "";
            $scope.sorted_state = "";
            $scope.part_no = "";
            $scope.part_model = "";
        };
        $scope.statusDetails = function (data) {
            let url = "app/matching/result/partMatchingResult/statusDetails.html";
            commonService.open(url, data, 'statusDetailsCtr', 'width:30%', $scope.query);
        }
        $scope.updateSortState = function () {
            var url = "app/matching/result/partMatchingResult/statusDetails.html";
            var myDatatable = $('table.datatable').data('zui.datatable');
            var checksStatus = myDatatable.checks;

            if (checksStatus == null || checksStatus == undefined || checksStatus.checks.length == 0) {
                commonService.showErrorMes("请选择要更新的数据！");
                return;
            }
            commonService.open(url, checksStatus, 'statusDetailsCtr', "lg", $scope.query);
        }
        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: true,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                checkByClickRow: false,
                storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '20%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '15%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '20',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }
        var is_first_flag = true
        $scope.query = () => {
            var url = "partMatchResult/query.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if ($scope.b_date) {
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date + " " + b_time;
                //obj.start_time=b_date;
                condition.filters.push({"property": "start_time", "operator": "ge", "type": 'String', "value": b_date});
            }
            if ($scope.e_date) {
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date + " " + e_time;
                //obj.end_time=e_date;
                condition.filters.push({"property": "end_time", "operator": "le", "type": 'String', "value": e_date});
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
            condition.filters.push({
                "property": "station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.stations.station_no
            });
            condition.filters.push({
                "property": "sorted_state",
                "operator": "eq",
                "type": 'String',
                "value": $scope.sorted_state
            });
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                console.log("$scope.pages", $scope.pages);
                $timeout(function () {
                    //是否第一次创建表格
                    if (is_first_flag) {
                        $('#partMatchingResult table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                    } else {
                        $('#partMatchingResult table.datatable').datatable('load');
                    }
                    //是否显示滚动条
                    if ($scope.pages.length == 0) {
                        $('#partMatchingResult .datatable>.scroll-wrapper').css('display', 'none');
                    }

                    //编译按钮,否则删除按钮失效
                    $compile($('#partMatchingResult .controllbtn'))($scope);
                }, 500, true);
                $scope.query1();
            });
        };
        $scope.query1 = () => {
            var url = "partMatchResult/query.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            condition.pageSize = -1;
            var b_date = ""; //开始日期
            var b_time = ""; //开始时间
            var e_date = ""; //结束日期
            var e_time = ""; //结束时间
            if ($scope.b_date) {
                b_date = $scope.dateFormat($scope.b_date);
                b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
                b_date = b_date + " " + b_time;
                //obj.start_time=b_date;
                condition.filters.push({"property": "start_time", "operator": "ge", "type": 'String', "value": b_date});
            }
            if ($scope.e_date) {
                e_date = $scope.dateFormat($scope.e_date);
                e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '00:00:00' : $scope.e_time);
                e_date = e_date + " " + e_time;
                //obj.end_time=e_date;
                condition.filters.push({"property": "end_time", "operator": "le", "type": 'String', "value": e_date});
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
            condition.filters.push({
                "property": "station_no",
                "operator": "eq",
                "type": 'String',
                "value": $scope.stations.station_no
            });
            condition.filters.push({
                "property": "sorted_state",
                "operator": "eq",
                "type": 'String',
                "value": $scope.sorted_state
            });
            console.log("condition1", condition);
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages1 = data;
                console.log("$scope.pages1", $scope.pages1);

            });
        };
        $scope.queryStationNo = () => {
            var url="/sortingResults/initStationTree.do"
            commonService.post(url,2).success(function (data, status, headers, config) {
                $scope.stations = data;
                console.log("$scope.stations------------------",$scope.stations)
            });
        }
        $scope.initSortingResultTree = () => {
            var url="/sortingResults/initSortingResultTree.do"
            commonService.post(url,2).success(function (data, status, headers, config) {
                $scope.statusTree = data;
            });
        }
        $scope.queryStationNo();
        $scope.initSortingResultTree();
        $scope.query();

        $scope.getItemStyle = sorted_state => {
            var style = {};
            if (sorted_state == 5||sorted_state==8) {
                style.color = 'green'; // 根据条件设置背景颜色
            }else if (sorted_state ==-1) {
                style.color ='orange'; // 根据条件设置背景颜色
            }else {
                style.color ='red';
            }
            return style;
        };
        $scope.export = () => {
            $("#export2").blur();

            var json = {
                data:$scope.pages1.rows
            }
            var type = 'application/octet-stream';
            commonService.post('partMatchResult/exportCode.do',json,{responseType:"arraybuffer"}).success(function (data, status, headers, config) {
                saveAs(new Blob([data], { type: type }),Date.now()+"_工件码盘结果查询统计表.xlsx");
            });
        }
    }]);
