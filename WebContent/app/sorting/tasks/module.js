angular.module('app')
    .controller('tasksParamsCtrl', ['$scope', 'commonService', function ($scope, commonService) {
        // 初始化选中任务数组
        $scope.selectedTasks = [];
        $scope.selectAll = false;

        // 全选/取消全选
        $scope.toggleSelectAll = function() {
            angular.forEach($scope.pages.rows, function(page) {
                page.selected = $scope.selectAll;
            });
            $scope.updateSelection();
        };

        // 更新选中任务列表
        $scope.updateSelection = function() {
            $scope.selectedTasks = $scope.pages.rows.filter(function(page) {
                return page.selected;
            });
            // 更新全选复选框状态
            if ($scope.pages.rows && $scope.pages.rows.length > 0) {
                var allSelected = $scope.pages.rows.every(function(page) {
                    return page.selected;
                });
                $scope.selectAll = allSelected;
            }
        };


        //任务编号
        //套料图型号
        //查询
        $scope.query = function () {
            var condition = angular.copy($scope.queryCondition) ;
            console.log("condition",condition)
            if (!condition.filters) {
                condition.filters = [];
            }
            condition.filters.push({
                "property": "t.task_type",
                "operator": "eq",
                "type": 'String',
                "value": 0
            });
            // commonService.post("sortingMatching/ccs/receiveTask/query.do", condition).success(function (data, status, headers, config) {
            commonService.post("sortingMatching/ccs/receiveTask/findPageInfo.do", condition).success(function (data, status, headers, config) {
                $scope.pages = data;

                // 初始化选中状态
                if ($scope.pages.rows) {
                    angular.forEach($scope.pages.rows, function(page) {
                        page.selected = false;
                    });
                }

                console.log("任务管理", data);
            });
        };
        //批量删除
        $scope.delBatch = function () {
            // 如果有选中的任务，直接删除选中的任务
            if ($scope.selectedTasks && $scope.selectedTasks.length > 0) {
                $scope.delSelectedTasks();
            } else {
                // 没有选中的任务，保持原来的逻辑弹出页面
                var url = "app/sorting/tasks/delTasks.html";
                commonService.open(url, '', 'delTasksCtrl', '', $scope.query);
            }
        }

        // 删除选中的任务
        $scope.delSelectedTasks = function() {
            var selectedTaskNos = $scope.selectedTasks.map(function(task) {
                return task.task_no;
            });


            // 检查所有选中的任务是否满足删除条件
            var canDeleteAll = true;
            var cannotDeleteTasks = [];

            angular.forEach($scope.selectedTasks, function(task) {
                // 检查删除条件：task_status != 1 || station_type == 1901 || station_type == 1902
                if (!(task.task_status != 1 || task.station_type == 1901 || task.station_type == 1902)) {
                    canDeleteAll = false;
                    cannotDeleteTasks.push({
                        task_no: task.task_no,
                        task_status: task.task_status,
                        station_type: task.station_type
                    });
                }
            });

            if (!canDeleteAll) {
                var errorMessage = "您勾选的任务中存在执行中的任务，不能删除。\n\n无法删除的任务：";
                angular.forEach(cannotDeleteTasks, function(task, index) {
                    errorMessage += "\n" + (index + 1) + ". 任务编号：" + task.task_no ;
                        // "，任务状态：" + (task.task_status == 1 ? "执行中" : task.task_status) +
                        // "，工位类型：" + task.station_type;
                });
                commonService.showErrorMes(errorMessage);
                return;
            }



            commonService.showConMes("确定要删除选中的 " + selectedTaskNos.length + " 个任务吗？删除后将无法恢复！", function () {
                // 逐个删除选中的任务
                var deletePromises = [];

                angular.forEach($scope.selectedTasks, function(task) {
                    var promise = $scope.deleteSingleTask(task.task_no);
                    deletePromises.push(promise);
                });

                // 等待所有删除操作完成
                Promise.all(deletePromises).then(function() {
                    commonService.showMes("批量删除成功！");
                    $scope.query(); // 刷新列表
                }).catch(function(error) {
                    commonService.showErrorMes("删除过程中出现错误：" + error);
                });
            });
        };


        // 单个任务删除的封装方法
        $scope.deleteSingleTask = function(taskNo) {
            return new Promise(function(resolve, reject) {
                var obj = {id: taskNo};
                commonService.post("sortingMatching/ccs/receiveTask/findIsDoubleSteel.do", obj).success(function (data, status, header, config) {
                    if (data) {
                        commonService.post("sortingMatching/ccs/receiveTask/delDoubleData.do", obj).success(function (data, status, header, config) {
                            resolve();
                        }).error(function(error) {
                            reject(error);
                        });
                    } else {
                        commonService.post("sortingMatching/ccs/receiveTask/delData.do", obj).success(function (data, status, header, config) {
                            resolve();
                        }).error(function(error) {
                            reject(error);
                        });
                    }
                }).error(function(error) {
                    reject(error);
                });
            });
        };



        //查看详情
        $scope.viewSub = function (obj) {
            var url = 'app/sorting/taskParts/index.html';
            commonService.open(url, obj, 'taskPartsCtrl', 'width:80%;', $scope.query);
        };
        $scope.creatTask = function () {
            var url = 'app/sorting/tasks/createTask.html';
            commonService.open(url, null, 'creatTaskCtrl', 'width:50%;', $scope.query);
        };
        //删除
        $scope.remove = function (id) {
            var obj = {id: id};
            commonService.post("sortingMatching/ccs/receiveTask/findIsDoubleSteel.do", obj).success(function (data, status, header, config) {
                if (data) {
                    commonService.showConMes("当前删除的任务为双板，会同时删除其对应子任务A和B，确认删除该任务信息吗？", function () {
                        commonService.post("sortingMatching/ccs/receiveTask/delDoubleData.do", obj).success(function (data, status, header, config) {
                            $scope.query();
                            commonService.showMes("删除成功！");
                        });
                    })
                } else {
                    commonService.showConMes("你确定要删除当前生产任务及任务信息吗?", function () {
                        commonService.post("sortingMatching/ccs/receiveTask/delData.do", obj).success(function (data, status, header, config) {
                            $scope.query();
                            commonService.showMes("删除成功！");
                        })
                    });
                }
            });
        }
        //重置状态
        $scope.resetsStatus = function (page) {
            //判断任务是否在分拣状态
            if (page.task_status == 1) {
                commonService.showErrorMes("当前正在分拣，不能重置状态");
                return;
            }
            commonService.showConMes("你确定要重置当前任务状态吗?", function () {
                commonService.post("sortingMatching/ccs/receiveTask/resetsStatus.do", page.id).success(function (data, status, header, config) {
                    var code = data.code;
                    var msg = data.msg;
                    if(code == "0"){
                        commonService.showMes(msg);
                    }else{
                        commonService.showErrorMes(msg);
                    }
                    $scope.query();
                });
            });
        }

        //任务重置
        $scope.resetsTask = function (page) {

            if (page.station_no != null && page.station_no!= "") {
                var url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/station";
                var obj = {ignoreLoadedError: true, stationNo: page.station_no};
                commonService.post(url, obj).success(function (data, status, headers, config) {
                    if (data.code != 0) {
                        commonService.showErrorMes(data.message);
                    } else {
                        $scope.parent_station = data.data;
                    }
                });
            }

            //判断任务是否在分拣状态
            if ((page.task_status == 1 && (page.station_no == null || page.station_no== "")) || (page.task_status == 1 && $scope.parent_station!=undefined && !$scope.parent_station.isCodingType)) {
                commonService.showErrorMes("当前正在分拣，不能重发任务");
                return;
            }
            //打开页面,选择工位号(停靠位)
            var url = 'app/sorting/tasks/resetsTask.html';
            commonService.open(url, page, 'changeStationCtrl', '', $scope.query);
            $scope.query();
        }
        //继续任务
        $scope.continueTask = function (page) {
            if (page.task_status == 1) {
                commonService.showErrorMes("当前正在分拣，不能继续任务");
                return;
            }
            $scope.arr = {};
            $scope.arr.id = page.id;
            $scope.arr.station_no = page.station_no;
            commonService.showConMes("你确定要继续当前任务吗?", function () {
                commonService.post("sortingMatching/ccs/receiveTask/continueTask.do",$scope.arr ).success(function (data, status, header, config) {
                    if (data.includes("继续任务成功")) {
                        commonService.showMes(data);
                    } else {
                        commonService.showErrorMes(data);
                    }
                    $scope.query();
                });
            });
        }

        $scope.query();
    }]).controller('creatTaskCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', function ($scope, commonService, $modalInstance, data, $timeout){
        //获取数据字典的值
        $scope.findDic = function () {
            var url = "/dic/findByCodeSub.do";
            var obj = "taskOthers";
            commonService.post(url, obj).success(function (data, status, headers, config) {
                $scope.taskOthers = data;
            });
        }
        $scope.findDic();
        $scope.creatTaskStation= null;
        $scope.isCreatTaskNow = false;
        //初始化工位信息
        $scope.initStation = function () {
            var url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/stations";
            var obj = {
                status:1,
                parentId:null,
                topStationNo:null,
                stationLevel:2
            }
            commonService.post(url, obj).success(function (data, status, headers, config) {
                if (data.code != 0) {
                    commonService.showErrorMes(data.message);
                } else {
                    $scope.creatTaskStations = data.data;
                }
                console.log("$scope.creatTaskStations",$scope.creatTaskStations);
            });
        }
        $scope.initStation();
        $scope.cancel = function () {
            $modalInstance.close('');
        };
        $scope.save = function () {
            $scope.otherCode = {};
            for (let i = 0; i < $scope.taskOthers.length; i++) {
                let taskOther = $scope.taskOthers[i];
                if (taskOther.value!=''){
                    $scope.otherCode[taskOther.name]= taskOther.value;
                }
            }
            var obj = {
                task_no:$scope.task_no,
                casing_model:$scope.casing_model,
                station_no:$scope.creatTaskStation,
                isCreatTaskNow:$scope.isCreatTaskNow,
                otherAttributeNamesBySysCode:$scope.otherCode
            }
            console.log("手动创建任务请求数据",obj);
            var url = "sortingMatching/ccs/receiveTask/creatTask.do";
            commonService.post(url, obj).success(function (data, status, headers, config) {
                if (data.code != 0) {
                    commonService.showErrorMes(data.message);
                } else {
                    commonService.showMes("手动创建任务成功");
                    $scope.cancel();
                }

                console.log("$scope.creatTaskStations",$scope.creatTaskStations);
            });
        };
    }])
    .controller('delTasksCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', function ($scope, commonService, $modalInstance, data, $timeout) {
    $scope.dateFormat = function (date) {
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
    $scope.initValue = function (val) {
        if (val == 'b_time') {
            $scope[val] = "00:00:00";
        }
        if (val == 'e_time') {
            $scope[val] = "23:59:59";
        }
    }

    var b_date = ""; //开始日期
    var b_time = ""; //开始时间
    var e_date = ""; //结束日期
    var e_time = ""; //结束时间
    //批量删除
    $scope.del = function () {
        if ($scope.b_date) {
            b_date = $scope.dateFormat($scope.b_date);
            b_time = ($scope.b_time == undefined || $scope.b_time == '' ? '00:00:00' : $scope.b_time);
            b_date = b_date + " " + b_time;
        }
        if ($scope.e_date) {
            e_date = $scope.dateFormat($scope.e_date);
            e_time = ($scope.e_time == undefined || $scope.e_time == '' ? '23:59:59' : $scope.e_time);
            e_date = e_date + " " + e_time;
        }
        if ($scope.b_date && $scope.e_date && new Date(b_date) > new Date(e_date)) {
            commonService.showErrorMes("开始日期不能大于结束日期！");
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
        if (!$scope.b_date) {
            commonService.showErrorMes("请输入开始时间！");
            return;
        }
        commonService.showConMes("确定要删除该段时间的任务吗？", function () {
            var url = "sortingMatching/ccs/receiveTask/delData.do";
            var obj = {b_date: b_date, e_date: e_date};
            commonService.post(url, obj).success(function (data, status, headers, config) {
                $modalInstance.close('');
                commonService.showMes("已开始删除钢板，可稍后确认！");
            });
        });
    }
    //重置
    $scope.reset = function () {
        $scope.b_date = ""; //开始日期
        $scope.e_date = ""; //结束日期
        $scope.b_time = "";
        $scope.e_time = "";
    };
    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };
}]).controller('taskPartsCtrl', ['$rootScope', '$scope', 'commonService', '$modalInstance', 'data', '$timeout', 'Upload', '$state','$compile', function ($rootScope, $scope, commonService, $modalInstance, data, $timeout, Upload, $state,$compile) {
    $scope.tasks = data;
    var is_first_flag = true;
    $scope.getOptions = function () {
        return {
            fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
            checkable: true,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
            checkByClickRow: false,
            storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
            fixedLeftWidth: '10%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
            fixedRightWidth: '17%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
            minColWidth: '30',  //数字，默认为20 列的最小宽度
            minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
            minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
            minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
        }
    }


    $scope.getPermissionsBoolean = true;
    //获取“是否拥有打码模块的访问权限
    $scope.getPermissions = function () {
        var url = "/stations/getPermissions.do";
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.getPermissionsBoolean = data;
        });
    };
    $scope.getPermissions();
    //查询
    $scope.query = function () {
        console.log("///////////////////////")
        //var condition = $scope.queryCondition;
        var url = "receiveTaskPartsController/findDetails.do";
        var params = {
            'part_model': $scope.part_model,
            'part_no': $scope.part_no,
            'tasks_id': data.id,
            'graph_code_content': $scope.graph_code_content,
            'plain_code_content': $scope.plain_code_content
        }

        commonService.post(url, params).success(function (data, status, headers, config) {
            $scope.taskParts = data;
            // $timeout(function () {
            //     //是否第一次创建表格
            //     if (is_first_flag) {
            //         $('#task_part_datatable table.datatable').datatable($scope.getOptions());
            //         is_first_flag = false;
            //     } else {
            //         $('#task_part_datatable table.datatable').datatable('load');
            //     }
            //     //是否显示滚动条
            //     if ($scope.taskParts.length == 0) {
            //         $('#task_part_datatable .datatable>.scroll-wrapper').css('display', 'none');
            //     }
            //
            //     //编译按钮,否则删除按钮失效
            //     $compile($('#task_part_datatable .controllbtn'))($scope);
            //     var myDatatable = $('#task_part_datatable table.datatable').data('zui.datatable');
            //     console.log("刷新表格",myDatatable);
            //     var checksStatus = myDatatable.checks = null;
            //     $scope.$apply();
            // }, 500, true);
        });
    };
    $scope.remove = function (sort_number,part_model,size_type_name) {
        commonService.showConMes("如果当前工件在使用中，则不再分拣该工件。确认删除当前工件吗？", function () {
            var url = "receiveTaskPartsController/deletePart.do";
            var obj = {
                task_no:$scope.tasks.task_no,
                sort_number:sort_number,
                part_model:part_model,
                station_no2:data.station_no,
                casing_model:data.casing_model,
                size_type_name:size_type_name
            };
            commonService.post(url, obj).success(function (data, status, headers, config) {
                if (data == 0){
                    commonService.showErrorMes("当前工件正在分拣/码盘中，不能删除。");
                }else if (data == 1){
                    commonService.showMes("删除成功！");
                    $scope.query();
                }else{
                    commonService.showErrorMes("该工件不存在于实时表中，无法删除！");
                }
            })
        })
    };
    $scope.getStatusText = function(status) {
        switch (status) {
            case -1:
                return '无需配置';
            case 0:
                return '配置中';
            case 1:
                return '配置失败';
            case 2:
                return '配置成功';
            default:
                return '未知状态';
        }
    }


    //批量删除
    $scope.batchDeletePart = function () {
        var myDatatable = $('#task_part_datatable table.datatable').data('zui.datatable');
        console.log("批量删除工件myDatatable",myDatatable)
        var checksStatus = myDatatable.checks;
        if (checksStatus == null || checksStatus == undefined || checksStatus.checks.length == 0) {
            commonService.showErrorMes("请选择要删除的工件。");
            return;
        }
        var checks = [];
        for (let i = 0; i < checksStatus.checks.length; i++) {
            checks.push(checksStatus.checks[i]);
        }
        console.log("批量删除工件",checks)
        var objs = [];
        console.log("$scope.taskParts",$scope.taskParts)
        for (let i = 0; i < checks.length; i++) {
            console.log("批量删除工件checks[i]",checks[i])
            for (let j = 0; j < $scope.taskParts.length; j++) {
                console.log("$scope.taskParts[j].sort_number",$scope.taskParts[j].sort_number);
                console.log("checks[i] === $scope.taskParts[j].sort_number",checks[i] === $scope.taskParts[j].sort_number);
                if (checks[i] === $scope.taskParts[j].sort_number) {
                    console.log("$scope.taskParts",$scope.taskParts[j])
                    var obj = {
                        task_no:$scope.tasks.task_no,
                        sort_number:$scope.taskParts[j].sort_number,
                        part_model:$scope.taskParts[j].part_model,
                        station_no2:data.station_no,
                        casing_model:data.casing_model,
                        size_type_name:$scope.taskParts[j].size_type_name
                    };
                    objs.push(obj);
                    break;
                }
            }
        }
        var url = "receiveTaskPartsController/deleteParts.do";
        console.log("批量删除工件obj",objs)
        commonService.post(url, objs).success(function (data, status, headers, config) {
            commonService.showMes("批量删除工件已下发")
            $scope.query();
        })
    }

    $scope.query();
    //关闭
    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };
}]).controller('changeStationCtrl', ['$rootScope', '$scope', 'commonService', '$modalInstance', 'data', '$timeout', function ($rootScope, $scope, commonService, $modalInstance, data, $timeout) {
    $scope.stationInfos = [];
    $scope.page = data;
    $scope.page.station_no_new = $scope.page.station_no;
    $scope.initData = function () {
        var url = "sortingMatching/ccs/receiveTask/findStation.do";
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.stationInfos = data.stationInfos;
        });
    };
    $scope.initData();
    $scope.save = function (page) {
        commonService.post("sortingMatching/ccs/receiveTask/resetTask.do", page).success(function (data, status, header, config) {
            var code = data.code;
            var msg = data.msg;
            if(code == "0"){
                commonService.showMes(msg);
            }else{
                commonService.showErrorMes(msg);
            }
            $scope.cancel();
            // if (data=='重发任务成功'){
            //     commonService.showMes(data);
            //     $scope.cancel();
            // }else{
            //     commonService.showErrorMes(data);
            //     $scope.cancel();
            // }
        });
    };
    // $scope.resetsTask = function (page) {
    //     commonService.post("sortingMatching/ccs/receiveTask/resetTask.do", page).success(function (data, status, header, config) {
    //         $timeout(function () {
    //             commonService.showMes(data);
    //             $scope.cancel();
    //         }, 3000, true)//这里加延时是确保任务确实已经被重置完成了，这样回到页面之后才会看到任务状态发送改变
    //     });
    // }
    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };
}]);
