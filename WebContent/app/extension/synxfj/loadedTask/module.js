angular.module('app')
    .controller('steelPlateFeedingCtr', ['$rootScope', '$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', '$state','$interval', function ($rootScope, $scope, commonService, $timeout, $stateParams, $rootScope, $compile, $state,$interval) {

        //初始化
        $scope.task_no = ""
        $scope.task_no_shangliao = ""
        $scope.casing_model = ""
        $scope.codemessage = "请扫描正确二维码"
        //焦点转移函数
        $scope.focusTargetInput= function () {
            $timeout(function() {
                var targetInput = document.getElementById('targetInput');
                if (targetInput) {
                    targetInput.focus();
                }
            });
        }

        // let taskAll = [];
        // $scope.taskAll = [];
        // $scope.queryAll = function () {
        //     var condition = $scope.queryCondition;
        //     commonService.post("/extension/synxfj/steelPlateFeeding/query.do", condition).success(function (data, status, headers, config) {
        //         taskAll = data;
        //         $scope.taskAll = taskAll;
        //         console.log("$scope.taskAll", $scope.taskAll);
        //     });
        // };
        // $scope.queryAll();
        $scope.query = function () {
            var condition = angular.copy($scope.queryCondition);
            commonService.post("/extension/synxfj/steelPlateFeeding/query.do", condition).success(function (data, status, headers, config) {
                $scope.tasks1 = data;
            });
            $scope.loadingTask();
            $scope.focusTargetInput();
            // $scope.query2();
        };
        $scope.query2 = function (task_no) {

            // $scope.loadingTask();
            // $scope.focusTargetInput();
            // console.log("$scope.tasks3", $scope.tasks3);
        };
        $scope.reset = function (){
            $scope.task_no = "";
            $scope.focusTargetInput();
        }

        $scope.loadingTask = function () {
            var condition = angular.copy($scope.queryCondition)

            commonService.post("/extension/synxfj/steelPlateFeeding/loadingTask.do", condition).success(function (data, status, headers, config) {
                $scope.tasks2 = data;
            });
            $scope.focusTargetInput();
            $scope.loadingTask2();
        }

        $scope.loadingTask2 = function () {
            let condition = angular.copy($scope.queryCondition);
            condition.filters = [];
            commonService.post("/extension/synxfj/steelPlateFeeding/loadingTask.do", condition).success(function (data, status, headers, config) {
                $scope.tasks4 = data;
            });
            console.log("$scope.tasks4", $scope.tasks4);
            $scope.focusTargetInput();

        }

        $scope.noSteelPlate = function () {
            commonService.showConMes("确定要上料无钢板任务吗？", function () {
                var url = "extension/synxfj/steelPlateFeeding/noSteelPlate.do";
                commonService.post(url).success(function (data, status, headers, config) {
                    $scope.query();
                    $scope.loadingTask();
                    commonService.showMes("上料成功！");
                });
            })
            $scope.focusTargetInput();
        };
        $scope.noSteelPlate1 = function () {
            var url = "extension/synxfj/steelPlateFeeding/noSteelPlate.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.task_no = "";
                $scope.query();
                $scope.loadingTask();
                commonService.showMes("上料成功！");
            });
            $scope.focusTargetInput();
        };

        $scope.stackedSteelPlate = function () {
            commonService.showConMes("确定要上料叠料钢板任务吗？", function () {
                var url = "extension/synxfj/steelPlateFeeding/stackedSteelPlate.do";
                commonService.post(url).success(function (data, status, headers, config) {
                    $scope.task_no = "";
                    $scope.query();
                    $scope.loadingTask();
                    commonService.showMes("上料成功！");
                });
            })
            $scope.focusTargetInput();
        };
        $scope.stackedSteelPlate1 = function () {
            var url = "extension/synxfj/steelPlateFeeding/stackedSteelPlate.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.task_no = "";

                $scope.query();
                $scope.loadingTask();
                commonService.showMes("上料成功！");
            });
            $scope.focusTargetInput();
        };
        $scope.loading = function (task) {
            commonService.showConMes("确定要上料此任务吗？", function () {
                var url = "extension/synxfj/steelPlateFeeding/loading.do";
                commonService.post(url,task).success(function (data, status, headers, config) {
                    $scope.query();
                    $scope.loadingTask();
                    commonService.showMes("上料成功！");
                });
            })
            $scope.focusTargetInput();
        }
        $scope.loading1 = function (task) {
            var url = "extension/synxfj/steelPlateFeeding/loading.do";
            commonService.post(url,task).success(function (data, status, headers, config) {
                $scope.task_no = "";
                $scope.query();
                $scope.loadingTask();
                commonService.showMes("上料成功！");
            });
            $scope.focusTargetInput();
        }
        $scope.revoke = function (task) {
            commonService.showConMes("确定要撤销此任务吗？", function () {
                var url = "extension/synxfj/steelPlateFeeding/revoke.do";
                commonService.post(url,task).success(function (data, status, headers, config) {
                    $scope.query();
                    $scope.loadingTask();
                    commonService.showMes("撤销成功！");
                });
            })
            $scope.focusTargetInput();
        }
        $scope.topping = function (task) {
            commonService.showConMes("确定要置顶此任务吗？", function () {
                var url = "extension/synxfj/steelPlateFeeding/topping.do";
                commonService.post(url,task).success(function (data, status, headers, config) {
                    $scope.query();
                    $scope.loadingTask();
                    commonService.showMes("置顶成功！");
                });
            })
            $scope.focusTargetInput();
        }
        $scope.query();
        $scope.loadingTask();

        // $scope.hanlderClick = function (){
        //
        //     $scope.focusTargetInput();
        // }
        // $scope.query2();
        $scope.loadingTask2();
        $scope.$watch('task_no', function(newValue, oldValue) {
            $scope.task_no_shangliao = ""
            if (newValue !== "") {
                console.log("$scope.tasks3", $scope.tasks3);
                console.log("$scope.tasks4", $scope.tasks4);
                console.log("newValue:", newValue);
                //如果扫码内容中的“|”分隔符不为三个，则在图1提示区提示“非法二维码，请扫码正确二维码”，
                if (newValue.split("|").length !== 4) {
                    $scope.codemessage = "非法二维码，请扫码正确二维码";
                    return;
                }
                //如果扫码内容中包含三个“|”，截取最后一个“|”分隔符后的内容为“任务编号”。
                if (newValue.split("|").length === 4) {
                    $scope.task_no_shangliao = newValue.split("|")[3];
                }
                $scope.codemessage = "二维码内容中任务号为："+$scope.task_no_shangliao;
                console.log("$scope.task_no_shangliao:", $scope.task_no_shangliao);
                //④　如果“任务编号”为“88888”，则自动调用“无钢板”按钮的前端逻辑。在无钢板上料逻辑中清空任务编号扫描框，提示“无钢板上料成功”。
                if ($scope.task_no_shangliao === "88888") {
                    $scope.noSteelPlate1();
                    $scope.codemessage = "二维码内容中任务号为："+$scope.task_no_shangliao+",无钢板上料成功";
                    return;

                }
                //如果“任务编号”为“99999”，则自动调用“叠料钢板”按钮的前端逻辑。在叠料钢板上料逻辑中清空任务编号扫描框，提示“叠料钢板上料成功”。
                if ($scope.task_no_shangliao === "99999") {
                    $scope.stackedSteelPlate1();
                    $scope.codemessage = "二维码内容中任务号为："+$scope.task_no_shangliao+",叠料钢板上料成功";
                    return;
                }
                //⑥　如果“任务编号”在“已上料任务列表”中，则在图1提示区提示“该钢板已经上料，不能对该任务重复上料”，清空任务编号扫描框。
                for (var i = 0; i < $scope.tasks4.length; i++) {
                    if ($scope.task_no_shangliao === $scope.tasks4[i].task_no) {
                        $scope.codemessage = "该钢板已经上料，不能对该任务重复上料";
                        $scope.reset();
                        return;
                    }
                }
                //⑦　如果“任务编号”不在“已下发任务列表”中，则提示“任务编号XXX不存在”。
                var mark = false;
                var task_shangliao = $scope.task_no_shangliao;
                // mark = $scope.query2(task_shangliao);

                var condition = angular.copy($scope.queryCondition);
                condition.filters = [];
                condition.filters.push({
                    "property": "task_no",
                    "operator": "eq",
                    "type": 'String',
                    "value": task_shangliao
                });
                console.log("condition", condition);
                commonService.post("/extension/synxfj/steelPlateFeeding/query.do", condition).success(function (data, status, headers, config) {
                    $scope.tasks3 = data;
                    console.log("$scope.tasks3 data", data);
                    if ($scope.tasks3.rows.length > 0){
                        console.log("task_shangliao", task_shangliao);
                        for (var i = 0; i < $scope.tasks3.rows.length; i++) {
                            if (task_shangliao === $scope.tasks3.rows[i].task_no) {
                                task_shangliao = $scope.tasks3.rows[i];
                                mark = true;
                            }
                        }
                        if (!mark) {
                            $scope.codemessage = "任务编号"+$scope.task_no_shangliao+"不存在";
                        }else {
                            //⑧　如果“任务编号”在“已下发任务列表”存在并且不在“已上料任务列表”中，
                            // 则自动调用“确认上料”按钮的前端逻辑。在确认上料逻辑中清空任务编号扫描框，提示“任务编号XXX上料成功”。
                            $scope.loading1(task_shangliao);
                            $scope.codemessage = "任务编号"+$scope.task_no_shangliao+"上料成功";
                        }
                    }else {
                        $scope.codemessage = "任务编号"+$scope.task_no_shangliao+"不存在";
                    }
                });

            }else {
                //③　如果“任务编号”为空，则在图1提示区提示“扫码内容中任务编号为空”，结束处理。
                // $scope.codemessage = "扫码内容中任务编号为空,请扫描二维码";
            }

            $scope.focusTargetInput();
        });

    }])
