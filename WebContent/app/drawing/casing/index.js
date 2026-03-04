angular.module('app')
    //首页控制器
    .controller('casingIndexCtrl', ['$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', '$state', 'authService','$location', function ($scope, commonService, $timeout, $stateParams, $rootScope, $compile, $state, authService,$location) {
        $scope.getPermissionsBoolean = true;
        //获取“是否拥有打码模块的访问权限
        $scope.getPermissions = function () {
            var url = "/stations/getPermissions.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.getPermissionsBoolean = data;
            });
        };
        $scope.getPermissions();
        //var structure_model = $location.search().structure_model;
        var structure_model = $stateParams.structure_model;
        authService.loadData();
        var store = window.sessionStorage;
        $scope.selectCasings = [];
        /**
         * 缩略图
         *5.5.3.3.返回排版图图片
         *服务URL格式为：
         *http://localhost:9999/iicp/cloud/image/22/[套料图型号]
         *获得套料图型号“J201224HG704A05-v2”的排版图图片的服务URL为：
         *http://localhost:9999/iicp/cloud/image/22/J201224HG704A05-v2
         */
        $scope.iicp_url = store.getItem("monitor_center_url");
        $scope.casing_image_url = '/iicp/cloud/image/22/'
        $scope.currentUser = JSON.parse(store.getItem("currentUser"));

        $scope.getOptions = function () {
            return {
                fixedHeader: true,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
                checkable: true,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
                checkByClickRow: false,
                storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
                fixedLeftWidth: '26%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
                fixedRightWidth: '17%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
                minColWidth: '30',  //数字，默认为20 列的最小宽度
                minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
                minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
                minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
            }
        }

        $scope.reset = function () {
            $stateParams.part_model = "";
            structure_model=undefined;
        }
        var is_first_flag = true;
        $scope.query = function () {
            $scope.displayStatus = 1; //默认显示已解析的套料图
            var url = "drawing/casing/pageQuery.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
                if (structure_model != undefined) {
                    $scope.casing_model = structure_model;
                    condition.filters.push({
                        "property": "casing_model",
                        "operator": "like",
                        "type": 'String',
                        "value": structure_model
                    });
                }
            }else {
                if (structure_model != undefined) {
                    $scope.casing_model = structure_model;
                    condition.filters.push({
                        "property": "casing_model",
                        "operator": "like",
                        "type": 'String',
                        "value": structure_model
                    });
                }
            }
            if ($stateParams.part_model) {
                $scope.part_model = $stateParams.part_model;//套料图型号
                condition.filters.push({
                    "property": "part_model",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.part_model
                });

            }

            condition.filters.push({
                "property": "displayStatus",
                "operator": "eq",
                "type": 'String',
                "value": $scope.displayStatus
            });
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                console.log("$scope.pages",$scope.pages);
                for (var i = 0; i < $scope.pages.rows.length; i++) {
                       $scope.pages.rows[i].casing_model_url = window.sessionStorage.getItem("monitor_center_url") + "/iicp/cloud/image/22/" + $scope.pages.rows[i].casing_model + "?" + Date.now();
                   }
                $timeout(function () {
                    //是否第一次创建表格
                    if (is_first_flag) {
                        $('#casing_datatable table.datatable').datatable($scope.getOptions());
                        is_first_flag = false;
                    } else {
                        $('#casing_datatable table.datatable').datatable('load');
                    }
                    //是否显示滚动条
                    if ($scope.pages.length == 0) {
                        $('#casing_datatable .datatable>.scroll-wrapper').css('display', 'none');
                    }

                    //编译按钮,否则删除按钮失效
                    $compile($('#casing_datatable .controllbtn'))($scope);
                    var myDatatable = $('table.datatable').data('zui.datatable');
                    var checksStatus = myDatatable.checks = null;
                }, 500, true);
            });
        };
        // 清楚缩略图缓存所用的随机数
        $scope.getRandom = function(){
            return Math.random();
        }
        /**
         * 页面切换
         * @param display_status
         */
        $scope.changeDisplayStatus = function (display_status) {
            $scope.displayStatus = display_status;
            $index = 0;
            if (display_status == 1) {
                //查询已解析的套料图
                $scope.query();
            } else {
                //调用接口查询解析中的套料图信息
                //6.6.4.获取待解析和解析中的套料图信息
                //服务URL为
                // http://localhost:9999/iicp/drawing/getUnparsedAndParsingCasings
                // code	状态码 0表示“已成功查询”，其它数字表示处理出错，具体错误信息请参考message属性内容。	是	int32
                // message	处理成功或失败的描述信息	是	string
                // casings	套料图列表		Json Array
                //      casingModel	套料图型号	string
                //      issueTime	下发时间		timex.DateTime
                //      startTime	开始解析时间		timex.DateTime
                //      status	解析状态，-1待解析，0解析中，1解析失败，2解析成功，3部分解析成功		int32
                //      currentStep	当前处理步骤		string
                //      others	其他属性		Map
                // var url = $scope.iicp_url+'/iicp/drawing/getUnparsedAndParsingCasings';
                var url = $scope.iicp_url + '/iicp/drawing/pendingAndParsingCasings';
                $scope.pages = {};
                commonService.post(url).success(function (data, status, headers, config) {
                    $scope.pages = data.data;
                    console.log("$scope.pages",$scope.pages);
                });
            }
        }
        //首次加载页面信息
        $scope.query();
        /**
         * 获取时间差 秒级别
         * @param startTime
         * @returns {string}
         */
        $scope.getSecondsDifference = function (startTime) {
            var time1;
            if (startTime) {
                time1 = new Date(startTime); //转换为中国标准时间
            } else {
                time1 = new Date();
            }
            var time2 = new Date();
            var time1 = time1.getTime(); //转换为时间戳
            var time2 = time2.getTime();
            var runTime = ((time2 - time1) / 1000).toFixed(0); //开始得出时间差,.toFixed(0)保留小数点后0位## 标题
            return runTime;
        }

        /**
         * 查看套料图工件信息
         * @param steel
         */
        $scope.viewCasingPart = function (steel) {
            var url = "app/drawing/casingPart/index.html";
            var style = "width:90%;";
            commonService.open(url, steel, 'casingPartIndexCtrl', style, $scope.query);
        }

        /**
         * 查看标准工件
         * @param casingId
         */
        $scope.viewStdPart = function (casingId) {
            $state.go("app.standardParts", {casing_id: casingId}); //跳转到钢板排版图列表页面
        }

        //查看日志
        $scope.viewLog = function (casing) {
            var parse = JSON.parse(casing);
            var issue_time = new Date(parse.issue_time).format("yyyy-MM-dd hh:mm:ss");
            var end_time = new Date(parse.end_time).format("yyyy-MM-dd hh:mm:ss");
            var url = $scope.iicp_url + '/iicp/devicePanel/iicplog/getStationLogs';
            var dataMap = {
                beginTime: issue_time,
                endTime: end_time,
                level: 1,
                stationNo: "TZJX",
                maxRows: 10,
                keyFields:{
                    "CASING_MODEL": casing.casing_model
                }
            };
            var request_id = "";
            commonService.post(url, dataMap).success(function (data, status, headers, config) {
                console.log("casingLogData",data);
                //遍历data.data 去除其中带有keyFields字段中的REQUEST_ID的值
                for(var i=0;i<data.data.length;i++){
                    if(data.data[i].keyFields){
                        // data.data[i].keyFields = JSON.parse(data.data[i].keyFields);
                        if(data.data[i].keyFields.REQUEST_ID){
                            request_id = data.data[i].keyFields.REQUEST_ID ;
                            break;
                        }
                    }
                }
                var url = $scope.iicp_url + '/devicePanel/index?action=openStationLogsWin&stationNo=TZJX&beginTime='
                    + issue_time + '&endTime=' + end_time + '&level=1'+'&REQUEST_ID='+request_id;
                window.open(url, 'iicpHome');
            });



        }
        //TODO 接口没有呢
        $scope.cancelParsing = function (steel) {
            alert("调用取消解析接口");
        }


        //重新解析
        $scope.reparseCasing = function (casing_model) {
            $scope.casing_model = casing_model;
        }
        $('#reparseCasing').on('shown.zui.modal', function() {
            $scope.checks = [];    //所有选项
            $scope.checks.push($scope.casing_model);
            $scope.un_checks = [];//不满足解析条件的部分选项
            var url = "sortingMatching/ccs/receiveTask/checkCasingsOrParts/1.do";
            commonService.post(url, $scope.casing_model).success(function (data, status, headers, config) {
                if(data.length==0){
                    $scope.confirm_flag = 2;
                }else{
                    $scope.confirm_flag = 3;
                }
                for(var i in data){
                    $scope.un_checks.push(data[i].external_part_model);
                }
            });
        });


        $scope.un_checks = [];//不满足解析条件的部分选项
        $scope.confirm_flag = 2; //1.请选择要重新解析的套料图。 2.是否确认重新解析的选中的套料图？ 3.如下套料图对应的任务状态为执行中、已完成工位、自动强制结束或者手动强制结束。
        //批量重新解析
        $('#batchReparseCasing').on('shown.zui.modal', function() {
                $scope.msg = "";
                $scope.checks = [];    //所有选项
                $scope.un_checks = [];//不满足解析条件的部分选项
                var myDatatable = $('table.datatable').data('zui.datatable');
                var checksStatus = myDatatable.checks;
                if (checksStatus == null || checksStatus == undefined || checksStatus.checks.length == 0) {
                    $scope.confirm_flag = 1;
                    $scope.$apply();
                    return;
                }
                for (let i = 0; i < checksStatus.checks.length; i++) {
                    $scope.checks.push(checksStatus.checks[i]+"");
                }
                var url = "sortingMatching/ccs/receiveTask/checkCasingsOrParts/1.do";
                commonService.post(url, $scope.checks.join(",")).success(function (data, status, headers, config) {
                    if(data.length==0){
                        $scope.confirm_flag = 2;
                    }else{
                        $scope.confirm_flag = 3;
                    }
                    for(var i in data){
                        $scope.un_checks.push(data[i].casing_model+"");
                    }
                });

        });

        $scope.batchReparseCasing = function (isFilter){
            var objs = $scope.checks;
            if (isFilter && $scope.un_checks.length > 0 ) {
                for(var s in $scope.un_checks){
                    var value = $scope.un_checks[s];
                    objs = objs.filter(item => item != value)
                }
            }
            console.log("objs",objs);

            //对objs重新排序  objs 数组的是 是 casing_model 对应 $scope.pages.rows中每个对象中的casing_model,要根据 对应的 start_time 早的在前面
            objs.sort(function(a,b){
                if ($scope.pages.rows){
                    var a = $scope.pages.rows.find(item => item.casing_model == a);
                    var b = $scope.pages.rows.find(item => item.casing_model == b);
                    if(a.issue_time > b.issue_time){
                        return 1;
                    }
                    if(a.issue_time < b.issue_time){
                        return -1;
                    }
                    return 0;
                }
            })


            var name = $scope.currentUser.name;
            var obj = {
                "casingModels": objs,
                "operator": name
            }
            console.log("按照下发时间排序后的套料图数组obj",obj);
            var url = $scope.iicp_url + "/iicp/drawing/reparseCasings";
            commonService.post(url, obj).success(function (data, status, headers, config) {
                commonService.showMes("重新解析指令已下发")
            });
        }

        /**
         * 删除套料图信息
         * @param casing_model
         */
        $scope.deleteSteelInfo = function (casing_model) {
            var url = "sortingMatching/ccs/receiveTask/checkCasingsOrParts/1.do";
            commonService.post(url, casing_model).success(function (data, status, headers, config) {
                if (data.length > 0) {
                    commonService.showErrorMes("套料图对应的任务状态为执行中、已完成工位、自动强制结束或者手动强制结束，不可进行删除。");
                } else {
                    var url = $scope.iicp_url + "/iicp/drawing/deleteCasing";
                    var postData = {};
                    postData.casingModel = casing_model;
                    commonService.showConMes("是否确认删除选中的套料图和与其相关的所有工件信息？", function () {
                        commonService.post(url, postData).success(function (data, status, headers, config) {
                            if (data.code === 0) {
                                commonService.showMes("删除成功");
                            } else {
                                commonService.showErrorMes(data.message);
                            }
                            $scope.query();
                        });
                    })
                }
            });
        }

        //批量删除
        $scope.batchDeleteCasing = function () {
            var myDatatable = $('table.datatable').data('zui.datatable');
            var checksStatus = myDatatable.checks;
            if (checksStatus == null || checksStatus == undefined || checksStatus.checks.length == 0) {
                commonService.showErrorMes("请选择要删除的套料图。");
                return;
            }
            var checks = [];
            for (let i = 0; i < checksStatus.checks.length; i++) {
                checks.push(checksStatus.checks[i]+"");
            }
            var url = "sortingMatching/ccs/receiveTask/checkCasingsOrParts/1.do";
            commonService.post(url, checks.join(",")).success(function (data, status, headers, config) {
                if (data.length == checks.length) {  //所选的都在使用中
                    commonService.showErrorMes("套料图对应的任务状态均为执行中、已完成工位、自动强制结束或者手动强制结束，不可进行删除。");
                } else { //所选的部分在使用中
                    var str = "";
                    for(var s in data){
                        var value = data[s].casing_model;
                        str +=  value + "、";
                        checks = checks.filter(item => item != value)
                    }
                    str = str.substring(0,str.length-1);
                    var msg = "是否确认删除选中的套料图和与其相关的所有工件信息？";
                    if(str != ""){
                        msg += "套料图" +str+"对应的任务状态为执行中、已完成工位、自动强制结束或者手动强制结束，本次不会删除。";
                    }
                    //所选的都不在使用中
                    commonService.showConMes(msg, function () {
                        for (let i = 0; i < checks.length; i++) {
                            var url = $scope.iicp_url + "/iicp/drawing/deleteCasing";
                            var postData = {};
                            postData.casingModel = checks[i];
                            commonService.post(url, postData).success(function (data, status, headers, config) {
                                commonService.showMes(data);
                            });
                        }
                        commonService.showMes("删除套料图指令已下发")
                        $scope.query();
                    })
                }
            });
        }



        $scope.viewCasingPic = function (dataUrl) {
            let url = "app/drawing/casing/casingPic.html";
            commonService.open(url, dataUrl, 'casingPicViewCtrl', 'lg', $scope.query);
        }
    }]).controller('casingPicViewCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', 'Upload', function ($scope, commonService, $modalInstance, data, $timeout, Upload) {
    $scope.showPic = {};
    $scope.showIndexPic = function () {
        //加载图片
        $timeout(function () {
            document.getElementById("cur_pic").src = data;
            $scope.drawingPic();
        }, 150)

        $timeout(function () {
            commonService.showBigPic("part_view_table", data);
        }, 200);
    }


    $scope.showIndexPic();
    $scope.drawingPic = function () {
        var image = new Image();
        image.src = data;
        image.onload = function () {
            //图片的大小
            $scope.showPic.imageHeight = image.height;
            $scope.showPic.imageWidth = image.width;
            //外层div的大小
            var photoW = $("#image_div_id2").width();
            var photoH = $("#image_div_id2").height();
            //计算图片的缩放比例
            var zoomValH = photoH / $scope.showPic.imageHeight;
            var zoomValW = photoW / $scope.showPic.imageWidth;
            var zoomVal = zoomValH < zoomValW ? zoomValH : zoomValW;

            var imageNewW = $scope.showPic.imageWidth * zoomVal;
            var imageNewH = $scope.showPic.imageHeight * zoomVal;
            //设置图片样式
            $("#imageId2").css("left", (photoW - imageNewW) / 2);
            $("#imageId2").css("top", (photoH - imageNewH) / 2);
            $("#imageId2").css("width", imageNewW);
            $("#imageId2").css("height", imageNewH);
            $scope.$apply();
        }
    }
    //关闭
    $scope.cancel = function () {
        $modalInstance.dismiss('cancel');
    };

}])