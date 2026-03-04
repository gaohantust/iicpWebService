angular.module('app')
    .controller('standardPartsCtrl', ['$rootScope', '$scope', 'commonService', '$timeout', '$stateParams', '$rootScope', '$compile', '$state', function ($rootScope, $scope, commonService, $timeout, $stateParams, $rootScope, $compile, $state) {

        var store = window.sessionStorage;
        $scope.standardPart ={}
        $scope.iicp_url = store.getItem("monitor_center_url");
        $scope.getPermissionsBoolean = true;
        //获取“是否拥有打码模块的访问权限
        $scope.getPermissions = function () {
            var url = "/stations/getPermissions.do";
            commonService.post(url).success(function (data, status, headers, config) {
                $scope.getPermissionsBoolean = data;
            });
        };
        $scope.getPermissions();
        //尺寸类型下拉框默认值为全部
        $scope.size_type_id = "";
        $scope.selectParts = [];
        //获取工件尺寸类型
        $scope.getPartSizeType = function () {
            var url = "partSizeType/getPartSizeType.do";
            commonService.post(url, "1").success(function (data, status, headers, config) {
                $scope.partSizeTypeArray = data;
            });
        }
        $scope.getPartSizeType();
        $scope.reset = function(){
            $stateParams.casing_id = "";
        }
        $scope.query = function () {
            var url = "standardParts/query.do";
            var condition = angular.copy($scope.queryCondition);
            if (!condition.filters) {
                condition.filters = [];
            }
            if ($stateParams.casing_id) {
                $scope.casing_id = $stateParams.casing_id;//套料图id
                condition.filters.push({
                    "property": "casing_id",
                    "operator": "eq",
                    "type": 'String',
                    "value": $scope.casing_id
                });

            }
            commonService.post(url, condition).success(function (data, status, headers, config) {
                $scope.pages = data;
                for(var i =0;i<$scope.pages.rows.length;i++){
                    var part_model = $scope.pages.rows[i].part_model;
                    if(part_model.search("##MIRROR")!=-1){
                        $scope.pages.rows[i].mirror = 1;
                    }else{
                        $scope.pages.rows[i].mirror = 0;
                    }
                }
                $timeout(function(){
                    for (var i = 0; i < $scope.pages.rows.length; i++) {
                        //commonService.showBigPic("standard_part_table"+i,encodeURIComponent(window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/11/"+$scope.pages.rows[i].part_model+"?"+Date.now()));
                        const url = window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/11/"+$scope.pages.rows[i].part_model+"?"+Date.now();
                        const safeUrl = url.replace(/#/g, '%23');
                        commonService.showBigPic("standard_part_table"+i,safeUrl);
                    }
                },200);
            });
        };

        $scope.query();
        $scope.currentUser = JSON.parse(store.getItem("currentUser"));

        $scope.isSel = function (data) {
            return commonService.isInArray($scope.selectParts, data.part_model);
        };
        $scope.addSel = function (data) {
            var isIn = commonService.isInArray($scope.selectParts, data.part_model);
            if (isIn) {
                commonService.removeArrayelement($scope.selectParts, data.part_model);
            } else {
                $scope.selectParts.push(data.part_model);
            }
        };
        $scope.selAll = function () {
            if ($scope.isSelAll()) {
                $scope.selectParts = [];
            } else {
                $scope.selectParts = [];
                for (var i = 0; i < $scope.pages.rows.length; i++) {
                    $scope.selectParts.push($scope.pages.rows[i].part_model);
                }
            }
        };

        $scope.isSelAll = function () {
            if ($scope.pages && $scope.pages.rows.length > 0) {
                return $scope.pages.rows.length == $scope.selectParts.length;
            }
            return false;
        };

        //删除标准工件
        $scope.deletePart = function (data) {
            var url = "sortingMatching/ccs/receiveTask/checkCasingsOrParts2.do";
            $scope.partModel = data.part_model;
            commonService.post(url, data.part_model).success(function (data, status, headers, config) {
                if (data.length > 0) {
                    commonService.showErrorMes("标准工件已被套料图使用，不可进行删除。");
                } else {
                    commonService.showConMes("是否确认删除选中标准工件图？", function () {
                        var url = "standardParts/batchDelete.do";
                        commonService.post(url, $scope.partModel.split(",")).success(function (data, status, headers, config) {
                            $scope.query();
                            if (data.code === 0) {
                                commonService.showMes("删除成功。");
                            } else if (data.code === 2) {
                                commonService.showErrorMes("标准工件已被套料图使用，不可进行删除。");
                            } else {
                                commonService.showErrorMes("删除失败！");
                            }
                        });
                    });
                }
            });
        }

        //批量删除标准工件
        $scope.batchDelete = function () {
            if ($scope.selectParts.length == 0) {
                commonService.showErrorMes("请选择要删除的工件图。");
                return;
            }
            var checks = [];
            for (let i = 0; i < $scope.selectParts.length; i++) {
                if($scope.selectParts[i].indexOf("$$")==-1){
                    checks.push($scope.selectParts[i]);
                }
            }
            console.log("checks",checks);
            var url = "sortingMatching/ccs/receiveTask/checkCasingsOrParts2.do";
            commonService.post(url, checks.join(",")).success(function (data, status, headers, config) {
                console.log("data",data);
                if (data.length == checks.length) {  //所选的都在使用中
                    commonService.showErrorMes("选择的工件图均已被套料图使用，不允许删除。");
                } else { //所选的部分在使用中
                    var str = "";
                    for(var s in data){
                        var value = data[s].external_part_model;
                        str += "工件" + value + "、";
                        checks = checks.filter(item => item != value)
                    }
                    str = str.substring(0, str.length - 1);
                    var msg = "是否确认删除选中的工件图？";
                    if (str != "") {
                        msg += str + "正在使用，本次不会删除。";
                    }
                    //所选的都不在使用中
                    commonService.showConMes(msg, function () {
                        var url = "standardParts/batchDelete.do";
                        commonService.post(url, checks).success(function (data, status, headers, config) {
                            if (data.code === 0) {
                                $scope.query();
                                commonService.showMes("删除成功。");
                            } else if (data.code === 1) {
                                $scope.query();
                                commonService.showErrorMes(data.message);
                            } else {
                                $scope.query();
                                commonService.showErrorMes("删除失败！");
                            }
                        });

                    });
                }
            });
        }

        //重新解析
        $scope.repeatAnalysis = function (data) {
            $scope.partModel = data.part_model;
        }
        $scope.noSortPart = function (data) {
            var url = "standardParts/noSortPart.do";
            console.log("noSortPartdata",data.id);
            commonService.showConMes("确定要该工件设置无需为自动分拣吗？", function () {
                commonService.post(url, data.id).success(function (data, status, headers, config) {
                    commonService.showMes("设置成功。");
                });
            })

        }
        $scope.sortPart = function (data) {

            var parseurl = $scope.iicp_url + "/iicp/drawing/reparseStandardParts";
            var obj = {
                "partModels": [data.part_model],
                "operator": name
            }
            commonService.showConMes("确定要该工件设置为自动分拣吗？", function () {
                var sorturl = "standardParts/sortPart.do";
                console.log("SortPartdata",data.id);
                commonService.post(sorturl, data.id).success(function (data, status, headers, config) {
                    commonService.showMes("设置成功。");
                    commonService.post(parseurl, obj).success(function (data, status, headers, config) {
                        console.log("重新解析指令已下发，设置该工件为自动分拣,参数",obj)


                    });
                })
            });
        }

        $('#reparsePart').on('shown.zui.modal', function() {
            $scope.checks = [];    //所有选项
            $scope.checks.push($scope.partModel);
            $scope.un_checks = [];//不满足解析条件的部分选项
            var url = "sortingMatching/ccs/receiveTask/checkCasingsOrParts/2.do";
            commonService.post(url, $scope.partModel).success(function (data, status, headers, config) {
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
        $scope.confirm_flag = 2; //1.请选择要重新解析的标准工件。 2.是否确认重新解析的选中的标准工件？ 3.如下标准工件对应的任务状态为执行中、已完成工位、自动强制结束或者手动强制结束。
        //批量重新解析
        $('#batchReparsePart').on('shown.zui.modal', function() {
            $scope.checks = [];    //所有选项
            $scope.un_checks = [];//不满足解析条件的部分选项
            if ($scope.selectParts.length == 0) {
                $scope.confirm_flag = 1;
                $scope.$apply();
                return;
            }
            for (let i = 0; i < $scope.selectParts.length; i++) {
                if($scope.selectParts[i].indexOf("$$")==-1){
                    $scope.checks.push($scope.selectParts[i]);
                }
            }
            var url = "sortingMatching/ccs/receiveTask/checkCasingsOrParts/2.do";
            commonService.post(url, $scope.checks.join(",")).success(function (data, status, headers, config) {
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

        $scope.batchReparsePart = function (isFilter){
            var objs = $scope.checks;
            if (isFilter && $scope.un_checks.length > 0 ) {
                for(var s in $scope.un_checks){
                    var value = $scope.un_checks[s];
                    objs = objs.filter(item => item != value)
                }
            }
            console.log("objs",objs);
            var name = $scope.currentUser.name;
            var obj = {
                "partModels": objs,
                "operator": name
            }
            objs.sort(function(a,b){
                if ($scope.pages.rows){
                    var a = $scope.pages.rows.find(item => item.part_model == a);
                    var b = $scope.pages.rows.find(item => item.part_model == b);
                    if(a.issue_time > b.issue_time){
                        return 1;
                    }
                    if(a.issue_time < b.issue_time){
                        return -1;
                    }
                    return 0;
                }
            })
            var url = $scope.iicp_url + "/iicp/drawing/reparseStandardParts";
            commonService.post(url, obj).success(function (data, status, headers, config) {
                commonService.showMes("重新解析指令已下发")
            });
        }


        //查看工件信息界面
        $scope.viewPart = function (data) {
            var url = "app/drawing/standardParts/standardPartsInfo.html";
            // commonService.open(url,data, 'standardPartsInfoCtrl','lg', $scope.query);
            commonService.open(url, data, 'standardPartsInfoCtrl', "width:1270px;", '');
        }

        $scope.viewPartPic = function (data) {
            var part_model = data.part_model;
            var data = $scope.iicp_url + "/iicp/cloud/image/11/" + part_model + "?" + Date.now();
            var url = "app/drawing/standardParts/standardPartsView.html";
            commonService.open(url, data, 'standardPartsViewCtrl', 'lg', $scope.query);
        }

        $scope.steel = function (data) {
            $state.go("app.casings", {part_model: data}); //跳转到钢板排版图列表页面
        }

        /**
         * 配置特征点
         * @param standardPart
         */
        $scope.standardPartFeatures = function (data) {
            //data:标准工件信息
            var url = "app/sortingMatching/standardPartFeatures/standardPartFeatures.html";
            commonService.open(url, data, 'standardPartFeaturesCtrl', 'xlg', $scope.query);
        }

        /**
         * 配置打码位置
         * @param standardPart
         */
        $scope.standardPartCodings = function (data) {
            //data:标准工件信息
            var url = "app/coding/standardPartCodings/standardPartCodings.html";
            commonService.open(url, data, 'standardPartCodingsCtrl', 'xlg', $scope.query);
        }

        $scope.suckerConfig = function (data) {
            var url = "app/sortingMatching/standardPartSucker/index.html";
            commonService.open(url, data, 'standardPartsSuckerCtrl', 'xlg', $scope.query);
        }

        //一键配置端拾器
        $scope.oneKeySucker = function (paramData) {
            var url = $scope.iicp_url + "/iicp/drawing/onekeyConfigureCasingPartSuckers";
            var param = {}
            param.partModel = paramData.part_model;
            param.casingModels = [];
            commonService.post(url,param).success(function(data, status, headers, config) {
                var code = data.code;
                var msg = data.message;
                if(code == 0){
                    commonService.showMes(msg);
                }else{
                    commonService.showErrorMes(msg);
                }
            });
        }

        //一键配置特征点
        $scope.oneKeyFeature = function (paramData) {
            var url = $scope.iicp_url + "/iicp/drawing/onekeyConfigureCasingPartFeatures";
            var param = {}
            param.partModel = paramData.part_model;
            param.casingModels = [];
            commonService.post(url,param).success(function(data, status, headers, config) {
                var code = data.code;
                var msg = data.message;
                if(code == 0){
                    commonService.showMes(msg);
                }else{
                    commonService.showErrorMes(msg);
                }
            });
        }

        $scope.oneKeyCoding = function (data) {
            commonService.showMes("一键配置打码位置");
        }

        //新增
        $scope.save = function (id) {
            var url = 'app/drawing/standardParts/save.html';
            var style = "width:80%;";
            commonService.open(url, id, 'partModelSaveCtrl', style, $scope.query);
        };
        //修改
        $scope.edit = function (standardPart) {
            var url = 'app/drawing/standardParts/edit.html';
            var style = "width:80%;";
            commonService.open(url, standardPart, 'partModelEditCtrl', style, $scope.query);
        };

    }]).controller('partModelSaveCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {

    $scope.getPartSizeType = function () {
        var url = "partSizeType/getPartSizeType.do";
        commonService.post(url, "1").success(function (data, status, headers, config) {
            $scope.partSizeTypeArray = data;
        });
    }
    $scope.getPartSizeType();

    $scope.title = "新增标准工件";
    $scope.standInfo={};
    $scope.standInfo.atta={};
    $scope.standInfo.id = 1234567890;
    $scope.standInfo.id2 = 1123456789;
    $scope.standInfo.atta.file1=[];
    $scope.standInfo.atta.file2=[];
    $scope.standInfo.atta.file3=[];
    $scope.part_model = "";
    $scope.size_type_no = "";
    $scope.part_thickness = "";
    $scope.part_weight = "";
    $scope.data ={}

    $scope.findPartModel = function (date){
        //验证工件是否存在
        var part_model = date;
        var url = "standardParts/findStandardParts.do";
        commonService.post(url, part_model).success(function (data, status, headers, config) {

            if (data.length==0){
            }else{
                commonService.showErrorMes("该工件型号已存在，请重新输入！");
                $scope.part_model = "";
                return;
            }
        });

    }

    $scope.save=function(){
        debugger;
        var file3=$scope.upload3.getFiles();
        if(file3.length==0){
            commonService.showErrorMes("工件图不能为空！");
            return;
        }
        $scope.upload3.getFiles();
        // $rootScope.loading=true;
        $scope.upload3.doUpload();
        $scope.cancel();

    }

    $scope.uploadCallback3=function(){
        $scope.data.part_model = $scope.part_model;
        $scope.data.size_type_no = $scope.size_type_no;
        $scope.data.part_thickness = $scope.part_thickness;
        $scope.data.part_weight = $scope.part_weight;
        var url = "standardParts/importTuzhi.do";
        commonService.post(url,$scope.data).success(function(data, status, headers, config) {
        }).error(function (data, status, headers, config) {
            //去掉定时器的方法
            window.clearTimeout(setTimeout111);

        });
        var setTimeout111= setTimeout(function(){
            $rootScope.loading=false;
            commonService.showMes("开始处理,稍后可查看信息！");
            $modalInstance.close('');
        },1500)
    }

    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]).controller('partModelEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function ($scope, commonService, $modalInstance, data) {
    //获取工件尺寸类型
    $scope.getPartSizeType = function () {
        var url = "partSizeType/getPartSizeType.do";
        commonService.post(url, "1").success(function (data, status, headers, config) {
            $scope.partSizeTypeArray = data;
        });
    }
    $scope.getPartSizeType();
    $scope.standardPart = data;
    $scope.iicp_url = window.sessionStorage.getItem("monitor_center_url");

    //获取工件信息
    $scope.getStandardPartsInfo = function() {
        var url = "standardParts/getStandardPartsInfo.do";
        commonService.post(url,$scope.standardPart.id).success(function(data, status, headers, config) {
            $scope.standardPart = data;
            $scope.standardPart.image_path = $scope.iicp_url+"/iicp/cloud/image/11/"+$scope.standardPart.part_model+"?"+Date.now();
            $scope.drawingPic();
        });
    };
    $scope.drawingPic = function(){
        var image = new Image();
        image.src=$scope.standardPart.image_path;
        image.onload=function(){
            //图片的大小
            $scope.standardPart.imageHeight = image.height;
            $scope.standardPart.imageWidth = image.width;
            //外层div的大小
            var photoW = $("#image_div_id").width();
            var photoH = $("#image_div_id").height();
            //计算图片的缩放比例
            var zoomValH=photoH/$scope.standardPart.imageHeight;
            var zoomValW=photoW/$scope.standardPart.imageWidth ;
            var zoomVal=zoomValH<zoomValW?zoomValH:zoomValW;

            var imageNewW = $scope.standardPart.imageWidth*zoomVal;
            var imageNewH = $scope.standardPart.imageHeight*zoomVal;

            //设置图片样式
            $("#imageId").css("left",(photoW-imageNewW)/2);
            $("#imageId").css("top",(photoH-imageNewH)/2);
            $("#imageId").css("width",imageNewW);
            $("#imageId").css("height",imageNewH);
            $scope.$apply();
        }
    }
    $scope.getStandardPartsInfo();
    $scope.save = function (){
        var url = "standardParts/updateStandardPartsInfo.do";
        commonService.post(url,$scope.standardPart).success(function(data, status, headers, config) {
            commonService.showMes("修改成功");
            $scope.cancel();
        });
    }
    //关闭
    $scope.cancel = function () {
        $modalInstance.close('');
    };

}]);

