angular.module('app')
    .controller('partCodingCtrl',['$scope', 'commonService', '$timeout','$compile','$stateParams', function ($scope, commonService,$timeout,$compile,$stateParams) {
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

        $scope.status;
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
            $scope.status = "";
        };
        $scope.query = () => {
            if ($scope.b_date == null || $scope.e_date == null) {
                commonService.showErrorMes("请先选择时间范围！");
                return;
            }
            var url = "partCodeResult/query.do";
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
                "property": "status",
                "operator": "eq",
                "type": 'String',
                "value": $scope.status
            });
             commonService.post(url, condition).success(function (data, status, headers, config) {
                 $scope.pages = data;
             });
        };
        $scope.queryStationNo = () => {
            var url="/partCodeResult/initStationTree.do"
            commonService.post(url).success(function (data, status, headers, config) {
             /*   data.forEach(item => {
                    var level = item.level;
                    var stationNo = item.stationNo;
                    var stationName = item.stationName;
                    var parent = item.parent;
                    if (level === 2) {
                        item.stationName = "&nbsp" + stationName;
                    }
                    if (level === 3) {
                        item.stationName = "&nbsp&nbsp" + stationName;
                    }
                });*/
                $scope.stations = data;

                console.log("$scope.stations------------------", data);
            });
        }
        $scope.queryStationNo();
        $scope.query();
        $scope.export = () => {
            $("#export2").blur();
            var condition = angular.copy($scope.queryCondition);
            console.log("$scope.queryCondition======",$scope.queryCondition);
            if(!condition.filters){
                condition.filters=[];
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
            //验证24小时时间格式
            var reg = /^([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$/;
            if($scope.b_date1 && !reg.test(b_time1)){
                $scope.b_time1 = "00:00:00";
                commonService.showErrorMes("请输入正确的开始时间！");
                return;
            }
            if($scope.e_date1 && !reg.test(e_time1)){
                $scope.e_time1 = "00:00:00";
                commonService.showErrorMes("请输入正确的结束时间！");
                return;
            }
            if(!$scope.e_date1 && $scope.e_time1){
                $scope.e_time1 = "";
                commonService.showErrorMes("请先输入结束日期！");
                return;
            }
           /* var json = {
                data:$scope.pages.rows
            }*/
            var type = 'application/octet-stream';
            commonService.post('partCodeResult/exportCode.do',condition,{responseType:"arraybuffer"}).success(function (data, status, headers, config) {
                saveAs(new Blob([data], { type: type }), Date.now()+"_工件打码结果查询详情.xlsx");
            });
        }
        $scope.getItemStyleCode = coding_result => {
            var style = {};
            if (coding_result === 1) {
                style.color = 'green'; // 根据条件设置背景颜色
            }else if (coding_result === 0) {
                style.color = 'orange'; // 根据条件设置背景颜色
            } else if (coding_result === -1) {
                style.color = 'blue';
            }
            return style;
        };
    }]);
