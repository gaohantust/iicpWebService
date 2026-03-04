angular.module('app').controller('viewOpenManualStationCtrl', ['$scope', 'commonService', '$timeout','$compile','$interval','$window', function ($scope, commonService, $timeout,$compile,$interval,$window) {
    // 解析URL参数
    var search = $window.location.search;
    var params = new URLSearchParams(search);
// 将获取到的参数赋值到$scope中
    $scope.data = {};
    $scope.data.is_manual_sorting_type=params.get('is_manual_sorting_type');
    $scope.data.is_matching_combining_type=params.get('is_matching_combining_type');
    $scope.data.is_matching_type=params.get('is_matching_type');
    $scope.data.manual_pvc_no_rule=params.get('manual_pvc_no_rule');
    $scope.data.manual_pvc_type=params.get('manual_pvc_type');
    $scope.data.manual_sort_type=params.get('manual_sort_type');
    $scope.data.manual_sort_type_str=params.get('manual_sort_type_str');
    $scope.data.parent_id=params.get('parent_id');
    $scope.data.parent_name=params.get('parent_name');
    $scope.data.part_size_type_nos=params.get('part_size_type_nos');
    $scope.data.station_name=params.get('station_name');
    $scope.data.station_name_l1=params.get('station_name_l1');
    $scope.data.station_no=params.get('station_no');
    $scope.data.station_no_l1=params.get('station_no_l1');
    $scope.data.station_type=params.get('station_type');
    $scope.data.station_type_l1=params.get('station_type_l1');
    $scope.data.station_type=params.get('station_type');
    $scope.data.casing_model=params.get('casing_model');
    $scope.data.task_no=params.get('task_no');
    $scope.data.task_status=params.get('task_status');
    $scope.data.manual_std_no_rule=params.get('manual_std_no_rule');

    $scope.manualStation = $scope.data;
    console.log("$scope.manualStation", $scope.data);
    $scope.scanContent = "";
    $scope.isOpenPort = true;
    console.log("$scope.isOpenPort", $scope.isOpenPort);
    $scope.stationL1s = null;
    $scope.getOptions = function () {
        return {
            fixedHeader: false,  //是否固定表格头部，如果启用当页面滚动到下方导致表头不可见时重新定位表头到页面顶部保持可见。固定头部是相对页面 <body> 元素，如果数据表格已经在一个已被固定的元素中，此功能可能无法生效。
            checkable: true,   //是否启用行选中状态维护，启用后将在列首显示多选按钮
            checkByClickRow: false,
            storage: false, //true (默认)是否启用本地存储来增强用户体验。启用该选项之后，表格排序状态及选中的行在用户刷新页面之后仍然会还原为之前的状态。
            fixedLeftWidth: '10%',  //数字或者表示百分比的字符串，默认值为"30%"  左侧固定的所有列的宽度，可以指定为百分比
            fixedRightWidth: '15%', //数字或者表示百分比的字符串，默认值为"30%"  右侧固定的所有列的宽度，可以指定为百分比
            minColWidth: '30',  //数字，默认为20 列的最小宽度
            minFixedLeftWidth: '100',   //数字，默认为200    左侧所有固定列的最小宽度
            minFixedRightWidth: '100',  //数字，默认为200    右侧所有固定列的最小宽度
            minFlexAreaWidth: '100' //数字，默认为200    中间可变区域最小宽度
        }
    }

    //获取人工分拣的任务和图纸
    $scope.loadTaskData=function (){
        var obj = {
            "station_no": $scope.manualStation.station_no,
            "task_no": $scope.manualStation.task_no
        }
        commonService.post("/loadTaskData.do", obj).success(function (data, status, headers, config) {
            $scope.tasks = data;
            console.log("$scope.tasks",$scope.tasks);
            if($scope.tasks==null){
                $scope.manualStation.casing_model='';
                $scope.manualStation.task_no='';
                $scope.manualStation.task_status=null
            }else{
                $scope.manualStation.casing_model=$scope.tasks.casing_model;
                $scope.manualStation.task_no=$scope.tasks.task_no;
                $scope.manualStation.task_status=$scope.tasks.task_status;
            }
        })
        const ytDiv = document.getElementById('yt');
        const wtDiv = document.getElementById('wt');
        if ($scope.manualStation.casing_model !== '' && $scope.manualStation.casing_model != undefined) {
            // 显示YT，隐藏WT
            ytDiv.classList.remove('ng-hide');
            wtDiv.classList.add('ng-hide');
        } else {
            // 显示WT，隐藏YT
            ytDiv.classList.add('ng-hide');
            wtDiv.classList.remove('ng-hide');
        }
    }

    //获取停靠位 （机器人码盘和异常件工位暂不显示）
    $scope.refresh = function () {
        $.ajax({
            url: "/getTabData.do",
            type: 'post',
            dataType: 'json',
            global: false,
            timeout: 2000,
            success: function (data) {
                $scope.sysCode = data.sysCode;
                let arr = convertKeysToUnderscore(data.secondStations);
                console.log("arr",arr);
                for (var i = 0; i < arr.length; i++) {
                    var resultElement = arr[i].station_type;
                    if (resultElement === 1701 ||
                        resultElement === 1401 ||
                        resultElement === 1602 ||
                        resultElement === 1701 ||
                        resultElement === 1502 ||
                        resultElement === 1405 ||
                        resultElement === 1999
                    ) {
                        // 找到要移除的项，从数组中移除
                        arr.splice(i, 1);
                        i--; // 注意这里需要将 i 减一，因为数组长度已经减小了
                    }
                }
                $scope.stationL1s = arr;
                console.log("$scope.stationL1s>>>>>>>>>>>>>>>>>>>>>>>", $scope.stationL1s);

                if ($scope.stationL1s.length > 0) {
                    let foundStation = null;

                    for (let i = 0; i < $scope.stationL1s.length && !foundStation; i++) {
                        let sub_station_list = $scope.stationL1s[i].sub_station_list;

                        if (sub_station_list.length > 0) {
                            foundStation = sub_station_list.find(station => station.id === $scope.manualStation.id);
                        }
                    }

                    if (foundStation) {
                        $scope.manualStation = foundStation;
                    }

                    // 执行后续操作
                    $scope.loadManualData();
                    $scope.loadingImage();
                    $scope.loadScanMessage();
                    $scope.selectButton($scope.selectedButton)
                }
            }
        });
    }


    function convertKeysToUnderscore(data) {
        if (typeof data !== 'object' || data === null) {
            return data;
        }

        if (Array.isArray(data)) {
            return data.map(convertKeysToUnderscore);
        }

        var result = {};
        for (var key in data) {
            if (data.hasOwnProperty(key)) {
                var convertedKey = key.replace(/([A-Z])/g, '_$1').toLowerCase();
                result[convertedKey] = convertKeysToUnderscore(data[key]);
            }
        }
        return result;
    }

    //(一)点击界面任何按钮或空白区域后，
    // 均需将输入焦点重新切换到扫描框中，
    // 并全选扫码框内的文本。
    // 每次扫描处理完成后，均需清空扫描框。
    // 在您的控制器中定义一个事件处理程序的方法
    $scope.handleClickEvent = function (event) {
        // console.log("点击空盘区域1")
        // 获取被点击的元素
        const clickedElement = event.target;
        // 检查点击的元素是否是扫描输入框或其祖先元素
        if (angular.element(clickedElement).closest("#scannerInput").length > 0) {
            // console.log("点击空盘区域2")
            return;
        }
        if (angular.element(clickedElement).closest("#myModal").length > 0) {
            // console.log("点击空盘区域2")
            return;
        }
        // 如果点击的不是扫描输入框，则将焦点切换到输入框并全选
        angular.element("#scannerInput").focus().select();
        // console.log("点击空盘区域3")

    };

    //为扫码框添加监听按下回车键的事件处理。
    $scope.checkEnterKey = function (event) {
        if (event.keyCode === 13) { // 13表示回车键的键码
            $scope.scanContent=document.getElementById("scannerInput").value;
            //获取并验证扫码内容
            // $scope.scanContent = "";
            $scope.scanMessage = "";
            console.log("回车验证扫码内容！2");
            console.log("$scope.manualStation.manual_pvc_type====",$scope.manualStation.manual_pvc_type);
            //如果扫码内容符合二级工位实体的
            // “人工分拣标准料箱编码规则”，
            // 则该扫码内容为“标准料箱编号”。
            let prefix = "";
            let suffix = "";
            let index = -1;

            if ($scope.manualStation.manual_pvc_type == 2) {
                // 如果二级工位实体的“人工分拣小塑箱方式”为“2（小塑箱扫描验证编码规则）”，
                // 并且扫码内容符合二级工位实体的“人工分拣小塑箱编码规则”，则该扫码内容为“小塑箱编号”。
                index = $scope.manualStation.manual_pvc_no_rule.indexOf('*');
                if (index != -1) {
                    if (index == 0) {
                        //使用 replace 方法和一个正则表达式来替换字符串中的 charToRemove。通过指定 g 标志，它将从字符串中删除所有匹配项而不仅仅是首次匹配。
                        prefix = scope.manualStation.manual_pvc_no_rule.replaceAll("*", "");
                    } else {
                        suffix = scope.manualStation.manual_pvc_no_rule.replaceAll("*", "");

                    }
                }
                if ($scope.validate($scope.scanContent, prefix, suffix)) {
                    $scope.scanMessage = "小托盘编号";
                }
            } else {
                index = $scope.manualStation.manual_std_no_rule.indexOf('*');
                console.log("index<><><><><><>",index)
                if (index != -1) {
                    if (index == 0) {
                        //使用 replace 方法和一个正则表达式来替换字符串中的 charToRemove。通过指定 g 标志，它将从字符串中删除所有匹配项而不仅仅是首次匹配。
                        prefix = scope.manualStation.manual_std_no_rule.replace("*", "");
                    } else {
                        suffix = scope.manualStation.manual_std_no_rule.replace("*", "");

                    }
                }
                console.log("$scope.scanContent===",$scope.scanContent)
                console.log("prefix===",prefix)
                console.log("suffix===",suffix)+
                console.log("<><><><><><><><><><>",$scope.validate($scope.scanContent, prefix, suffix))
                if ($scope.validate($scope.scanContent, prefix, suffix)) {
                    $scope.scanMessage = "标准托盘编号";
                }
            }
            // 如果扫码内容为“未分拣工件列表”中的“工件打码内容”，则标记为“未分拣工件扫码内容”。
            console.log("$scope.result3====",$scope.result3);
            console.log("$scope.scanContent===",$scope.scanContent);
            var part_info;
            if ($scope.result3) {
                for (let i = 0; i < $scope.result3.length; i++) {
                    var result = $scope.result3[i]
                    var graphCodeContent = result.graph_code_content;
                    var plain_code_content = result.plain_code_content;
                    if (graphCodeContent == $scope.scanContent || $scope.scanContent == plain_code_content) {
                        $scope.scanMessage = "未分拣工件扫码内容"
                        part_info = result;
                        break;
                    }
                }
            }

            // 如果扫码内容为“已分拣工件列表”中的“工件打码内容”则标记为“已分拣工件扫码内容”。
            console.log("$scope.result2====",$scope.result2)
            if ($scope.result2 && $scope.scanMessage!='未分拣工件扫码内容') {
                for (let i = 0; i < $scope.result2.length; i++) {
                    var result = $scope.result2[i]
                    var graphCodeContent = result.graph_code_content;
                    var plain_code_content = result.plain_code_content;
                    if (graphCodeContent == $scope.scanContent || $scope.scanContent == plain_code_content) {
                        $scope.scanMessage = "已分拣工件扫码内容"
                        part_info = result;
                        console.log("part_info<><><>2<><>",part_info);
                        break;
                    }
                }
            }
            // 如果扫码内容不是以上类型的文本，则标记为“非法扫码内容”。
            //扫描“人工分拣小塑箱方式”配置为“无小塑箱”，并且“人工分拣标准料箱编码规则”为空
            if ($scope.manualStation.manual_pvc_type == 1 && $scope.manualStation.manual_std_no_rule=='' && !$scope.scanMessage) {
                $scope.scanMessage = "标准托盘编号";
            }
            console.log("$scope.scanMessage<><><><>",$scope.scanMessage)
            if (!$scope.scanMessage) {
                $scope.scanMessage = "非法扫码内容";
            }
            $scope.scanDealWith($scope.scanContent, part_info);
        }
    }
    //点击回车之后调用扫描后的处理
    $scope.scanDealWith = function (content, partInfo) {
        //如果二级工位实体的“人工分拣小塑箱方式”为“2（小塑箱扫描验证编码规则）”，则执行以下两段逻辑：
        // 如果扫码内容不为“小塑箱编号”，并且还没有为该标准料箱扫描至少一个小塑箱编号，则在界面中间的错误信息框中提示“请先扫描小塑箱！”。
        // 如果扫码内容为“小塑箱编号”，更新小塑箱文本标签值，清空工件的文本标签值。在界面中间的正常信息框中提示“请扫描工件”。
        if ($scope.scanMessage!='非法扫码内容'){
            if ($scope.manualStation.manual_pvc_type == 2) {
                if ($scope.scanMessage != '小托盘编号') {
                    if (!$scope.pvcPallet) {
                        $scope.scanMessage = "请先扫描小托盘";
                    }
                } else {
                    $scope.pvcPallet = content;
                    $scope.partName = "";
                    $scope.scanMessage = "请扫描工件";
                }
            } else {
                //如果扫码内容不为“标准料箱编号”，
                // 并且还没有扫描标准料箱编号，则在界面中间的错误信息框中提示“请先扫描标准料箱！”。
                //如果扫码内容为“标准料箱编号”，
                // 更新标准料箱文本标签值，清空小塑箱、工件的文本标签值。
                // 如果二级工位实体的“人工分拣小塑箱方式”为“1（无小塑箱）”，在界面中间的正常信息框中提示“请扫描工件”，否则提示“请扫描小塑箱”。
                if ($scope.scanMessage != '标准托盘编号') {
                    if (!$scope.stdPallet) {
                        $scope.scanMessage = "请先扫描标准托盘";
                    }
                } else {
                    $scope.stdPallet = content;
                    $scope.pvcPallet = "";
                    $scope.partName = "";
                    if ($scope.manualStation.manual_pvc_type == 1) {
                        $scope.scanMessage = "请扫描工件";
                    } else {
                        $scope.scanMessage = "请扫描小托盘";
                    }
                }
            }

            $scope.getTrayNo($scope.stdPallet);


            //如果扫码内容为“非法扫码内容”，则在界面中间的错误信息框中提示“请扫描有效二维码！”。
            if ($scope.scanMessage == "非法扫码内容") {
                $scope.scanMessage = "请扫描有效二维码！"
            }

            //如果扫码内容为“已分拣工件扫码内容”，则在界面中间的错误信息框中提示“工件xxxx已分拣，无需再次分拣！
            if ($scope.scanMessage == "已分拣工件扫码内容") {
                $scope.scanMessage = "工件" + content + "已分拣，无需再次分拣!"
            }

            if ($scope.scanMessage == "未分拣工件扫码内容") {
                //更新工件的文本标签值，
                $scope.partName = content;
                if (true) {
                    // 人工分拣成功执行以下逻辑。
                    // 修改“托盘预分配工件实时表”中“分拣状态”为1已分拣（分拣成功），“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                    // 修改“分拣/码盘结果工件记录表”中“分拣状态”为8（人工分拣（码盘）成功），“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                    // 如果是最后一个工件，组织数据调起“反馈工位分拣完成”接口。
                    //中控托盘编号	ccs_pallet_no	varchar(40)
                    // 小塑箱编号	pvc_box_no	varchar(40)
                    if (partInfo) {
                        $scope.sortingSuccessful(partInfo.id,0)

                    }
                }

                // 最后在界面中间的正常信息框中提示“工件XXXX已分拣成功。请扫描下一个工件”。
                $scope.scanMessage = "工件" + content + "已分拣成功。请扫描下一个工件";
            }
        }
        var input = document.getElementById('scannerInput');
        if (input) {
            // 使用 setTimeout 确保在 Angular 更新后执行
            setTimeout(function() {
                input.select();
            }, 0);
        }
    }
    //加载分拣首页数据
    $scope.loadManualData = function () {
        var obj = {
            "station_no": $scope.manualStation.station_no,
            "task_no": $scope.manualStation.task_no
        }
        commonService.post("/loadManualData.do", obj).success(function (data, status, headers, config) {
            $scope.tabData = data;
            console.log("manualTabData",data);
        })
    }
    $scope.loadManualData();//加载分拣统计信息
    //加载图片信息
    $scope.loadingImage = function () {
        //延迟加载排版图的大图预览功能
        $timeout(function () {
            if ($scope.manualStation.casing_model) {
                var ORIGINAL_URL = window.sessionStorage.getItem("monitor_center_url") + '/iicp/cloud/image/22/' + $scope.manualStation.casing_model + "?" + Date.now();
                var id = 'iicp_image' + $scope.manualStation.station_no;
                commonService.showBigPic(id, ORIGINAL_URL);
            }
        }, 200);
    }
    $scope.loadingImage();//加载图片信息
    //加载分拣工件列表数据信息
    $scope.loadManualStationData = function (index) {
        let pvc_box_no = "";
        if (!!$scope.stdPallet) {
            // 变量存在值
            pvc_box_no = $scope.stdPallet;
        }
        if (!!$scope.pvcPallet) {
            pvc_box_no = $scope.pvcPallet;
        }
        var obj = {
            "station_no": $scope.manualStation.station_no,
            "task_no": $scope.manualStation.task_no,
            "pvc_box_no": pvc_box_no,
            "pallet_no":$scope.pallet_no
        };
        commonService.post("/loadManualStationData.do", obj).success(function (data, status, headers, config) {
            $scope.result1 = data.result1;//所有需分拣工件
            $scope.result2 = data.result2;//已分拣工件
            $scope.result3 = data.result3;//未分拣工件
            $scope.result4 = data.result4;//当前标准料箱已分拣工件】/【当前小塑箱已分拣工件
            $scope.result5 = data.result4;//当前标准料箱已分拣工件】/【当前小塑箱已分拣工件
            console.log("loadManualStationData", data);
            if (index){
                $scope.selectedButton = index;
                switch (index) {
                    case 'button1':
                        $scope.result = $scope.result1;
                        break;
                    case 'button2':
                        $scope.result = $scope.result2;
                        break;
                    case 'button3':
                        $scope.result = $scope.result3;
                        break;
                    case 'button4':
                        $scope.result = $scope.result4;
                        break;
                    case 'button5':
                        $scope.result = $scope.result5;
                        break;
                }
                console.log("result=========", $scope.result);
                $scope.loadPartInfo();
            }


        });
    }
    $scope.loadManualStationData();
    //加载提示信息
    $scope.loadScanMessage = function () {
        //如果二级工位实体的“人工分拣小塑箱方式”为“1（无小塑箱）”，界面中初始提示“请先扫描标准料箱，再扫描工件”。
        //如果二级工位实体的“人工分拣小塑箱方式”为“2（小塑箱扫描验证编码规则）”，界面中初始提示“请先选择标准料箱，再扫描小塑箱，最后扫描工件”。
        $scope.scanMessage = "";
        var pallet_no = $scope.pallet_no;
        if (pallet_no !== null && pallet_no !== undefined && pallet_no !== ''){
            $scope.scanMessage = "工件已分拣成功。请扫描下一个工件";
        }else{
            if ($scope.manualStation.manual_pvc_type == 1) {
                $scope.scanMessage = "请先扫描标准托盘，再扫描工件";

            }
            if ($scope.manualStation.manual_pvc_type == 2) {
                $scope.scanMessage = "请先选择标准托盘，再扫描小托盘，最后扫描工件";

            }
        }
    }
    $scope.loadScanMessage();
    //工件列表按钮切换
    $scope.selectButton = function (index) {
        $scope.loadManualStationData(index);

        // $scope.$apply();
    }
    var is_first_flag = true;

    $scope.loadPartInfo = function (){

        $timeout(function () {
            //是否第一次创建表格
            if (is_first_flag) {
                $('#manual_part_datatable table.datatable').datatable($scope.getOptions());
                is_first_flag = false;
            } else {
                $('#manual_part_datatable table.datatable').datatable('load');
            }
            //是否显示滚动条
            console.log("$scope.result.length", $scope.result);
            if ($scope.result.length === 0) {
                $('#manual_part_datatable .datatable>.scroll-wrapper').css('display', 'none');
            }

            //编译按钮,否则删除按钮失效
            $compile($('#manual_part_datatable .controllbtn'))($scope);
            var myDatatable = $('table.datatable').data('zui.datatable');
            var checksStatus = myDatatable.checks = null;
            $scope.$apply();
        }, 200, true);
    }
    $timeout(function () {
        $scope.selectButton('button3')
    }, 200, true);

    //强制结束人工分拣
    $scope.stopSortingRGFJ = function () {
        if ($scope.manualStation.task_status != 1) {
            commonService.showErrorMes("当前工位没有进行中的钢板任务。");
            return;
        }
        var obj = {
            "station_no": $scope.manualStation.station_no,
            "task_no": $scope.manualStation.task_no
        }
        commonService.showConMes("是否确认强制结束钢板分拣？", function () {
            commonService.post("/stopSortingRGFJ.do", obj).success(function (data, status, headers, config) {
                $scope.loadData();
                commonService.showMes("人工点击强制分拣成功！")
            })
        });

    };
    $scope.loadData = function (){
        $scope.loadTaskData();//加载人工分拣工位正在执行的任务
        $scope.refresh();
    }
    // 启动定时任务，每10秒执行一次query函数
    $scope.loadData2= function (){
        var myDatatable = $('table.datatable').data('zui.datatable');
        var checksStatus = myDatatable.checks;
        if (!(checksStatus == null || checksStatus == undefined || checksStatus.length == 0)) {
            return;
        }
        $scope.loadData()
    }
    $scope.loadData();
    var intervalPromise = $interval($scope.loadData2, 5000);
    // 当控制器销毁时（如路由切换或视图卸载），取消定时器以防止内存泄漏
    $scope.$on('$destroy', function() {
        $interval.cancel(intervalPromise);
    });
    //更换料箱
    $scope.repalcingBox = function () {
        //更换料箱：更换最近的标准料箱。
        // 如果需要更换不是当前使用的料箱，需要先重新扫料箱然后点击更换料箱按钮，
        // 调用“更换料箱接口”，入参需要从“托盘预分配工件实时表”获取数据
        // 组织完成报文调起。更换料箱拉走什么规格料箱，拉回同规格料箱。
        let pvc_box_no = "";
        if (!!$scope.stdPallet) {
            // 变量存在值
            pvc_box_no = $scope.stdPallet;
        }
        if (!!$scope.pvcPallet) {
            pvc_box_no = $scope.pvcPallet;
        }
        if (pvc_box_no) {
            commonService.post("/changePallet.do", pvc_box_no).success(function (data, status, headers, config) {
                commonService.showMes("更换托盘成功！")
                $scope.getTrayNo();
            })
        } else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }

        //TODO
        console.log("更换托盘")
    }
    //拉走料箱
    $scope.pullingAwayBox = function () {
        //拉走料箱：
        // 拉走最近的标准料箱。
        // 如果需要拉走不是当前使用的料箱，
        // 重新扫料箱然后点击更换料箱按钮，调用“更换料箱接口”。此处只拉走，不拉回料箱。
        //TODO
        let pvc_box_no = "";
        if (!!$scope.stdPallet) {
            // 变量存在值
            pvc_box_no = $scope.stdPallet;
        }
        if (!!$scope.pvcPallet) {
            pvc_box_no = $scope.pvcPallet;
        }
        if (pvc_box_no) {
            commonService.post("/artificialChangePallet.do", pvc_box_no).success(function (data, status, headers, config) {
                commonService.showMes("拉走托盘成功！")
                $scope.getTrayNo();
            })
        } else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")

        }

        console.log("拉走托盘")
    }
    //呼叫料箱
    $scope.callingBox = function () {
        //弹出窗体，
        // 选择料箱类型（托盘类型管理中获取）。
        // 点击【保存】按钮，调用“更换料箱接口”，
        // 入参需要从“托盘预分配工件实时表”获取数据，
        // 组织完成报文调起。此处只呼叫空料箱，不拉走任何托盘，只呼叫拉回托盘。
        //TODO
        //获取所有料箱类型
        commonService.post("/lodaPalletType.do").success(function (data, status, headers, config) {
            $scope.palletTypeList = data;
            var url = "/app/setting/station/callingBox.html";
            var dataMap = {
                "station_no":$scope.manualStation.station_no,
                "palletTypeList":$scope.palletTypeList
            }
            commonService.open(url, dataMap, "callingBoxCtrl", 'width:35%;height:27%', '');
            console.log("呼叫托盘")
        })
    }

    //批量跳过 （非当前批次可用）
    $scope.batchSkip = function () {
        var myDatatable = $('table.datatable').data('zui.datatable');
        var checksStatus = myDatatable.checks;
        if (checksStatus == null || checksStatus == undefined || checksStatus.checks.length == 0) {
            commonService.showErrorMes("请选择需要删除的无需码盘工件！");
            return;
        }

        commonService.showConMes("确定删除勾选的无需码盘工件吗？", function () {
            var url = "/batchSkip.do";
            commonService.post(url, checksStatus).success(function (data, status, headers, config) {
                commonService.showMes("操作成功！");
                $scope.load();
            });
        });
    };

    //批量分拣成功
    $scope.batchSortingSuccessful = function () {
        var myDatatable = $('table.datatable').data('zui.datatable');
        var checksStatus = myDatatable.checks;
        if (checksStatus == null || checksStatus == undefined || checksStatus.length == 0) {
            commonService.showErrorMes("请先选择需要分拣成功的工件。");
            return;
        }
        if ($scope.stdPallet||$scope.pallet_no){
            commonService.showConMes("是否确认分拣成功？", function () {
                //批量分拣成功：如果没有选择工件，则提示“请先选择需要分拣成功的工件”。
                // 可以先选择未分拣的工件，也只能选择未分拣的工件。
                // 点击此按钮，对选择的工件执行以下逻辑：
                // 首先修改“托盘预分配工件实时表”中“分拣状态”为“1已分拣（分拣成功）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“10（人工分拣（码盘）成功）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号
                // 最后判断所有的工件都分拣完成，组织数据调起“反馈工位分拣完成”接口
                let mark = true;
                var arr=[];
                for (let i = 0; i < checksStatus.checks.length; i++) {
                    let obj={};
                    obj.id = checksStatus.checks[i];
                    obj.pvc_box_no= $scope.pvcPallet;
                    obj.std_pallet_no= $scope.stdPallet;
                    obj.ccs_pallet_no= $scope.ccs_pallet_no;
                    obj.pallet_no= $scope.pallet_no;
                    obj.station_no= $scope.manualStation.station_no;
                    // 将对象推送到数组中
                    arr.push(obj);
                }
                commonService.post("/sortingSuccessfuls.do", arr).success(function (data, status, headers, config) {
                    $timeout(function () {
                        $scope.loadData();
                        if (data) {
                            commonService.showMes("人工批量分拣成功，执行成功。")
                        } else {
                            commonService.showErrorMes("人工批量分拣成功，执行失败。")
                        }
                    },500)

                })
            })
            console.log("checksStatus",checksStatus)
        }else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }

    }

    //批量分拣失败
    $scope.batchSortingFailed = function () {
        var myDatatable = $('table.datatable').data('zui.datatable');
        var checksStatus = myDatatable.checks;
        if (checksStatus == null || checksStatus == undefined || checksStatus.length == 0) {
            commonService.showErrorMes("请先选择需要分拣失败的工件。");
            return;
        }
        console.log("checksStatus",checksStatus)
        //批量分拣失败：
        // 如果没有选择工件，
        // 则提示“请先选择需要分拣失败的工件”。可以先选择未分拣的工件，也只能选择未分拣的工件。
        // 点击此按钮，对选择的工件执行以下逻辑：
        // 首先修改“托盘预分配工件实时表”中“分拣状态”为“4（分拣失败）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
        // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“9（人工分拣失败）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
        // 最后判断所有的工件都分拣完成，调用“反馈工位分拣完成”。
        if ($scope.stdPallet||$scope.pallet_no){
            commonService.showConMes("是否确认分拣失败？", function () {
                let mark = true;
                var arr=[];
                for (let i = 0; i < checksStatus.checks.length; i++) {
                    let obj={};
                    obj.id = checksStatus.checks[i];
                    obj.pvc_box_no= $scope.pvcPallet;
                    obj.std_pallet_no= $scope.stdPallet;
                    obj.ccs_pallet_no= $scope.ccs_pallet_no;
                    obj.pallet_no= $scope.pallet_no;
                    // 将对象推送到数组中
                    arr.push(obj);
                }
                commonService.post("/sortingFaileds.do", arr).success(function (data, status, headers, config) {
                    console.log("boolean",data);
                    $timeout(function () {
                        $scope.loadData();
                        if (data) {
                            commonService.showMes("人工批量分拣失败，执行成功。")
                        } else {
                            commonService.showErrorMes("人工批量分拣失败，执行失败。")
                        }

                        console.log("mark",mark);
                    },500)
                })

            })
        }else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }


    }



    //分拣成功
    $scope.sortingSuccessful = function (partInfo,flag) {
        if ($scope.stdPallet||$scope.pallet_no){
            // alert(1)
            if(flag==1){
                commonService.showConMes("是否确认分拣成功？", function () {
                    var obj = {};
                    obj.id = partInfo;
                    obj.pvc_box_no= $scope.pvcPallet;
                    obj.std_pallet_no= $scope.stdPallet;
                    obj.ccs_pallet_no= $scope.ccs_pallet_no;
                    obj.pallet_no= $scope.pallet_no;
                    obj.station_no= $scope.manualStation.station_no;

                    //TODO
                    //首先修改“托盘预分配工件实时表”中“分拣状态”为“1已分拣（分拣成功）”
                    // ，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                    // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“10（人工分拣（码盘）成功）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                    // 最后判断是最后一个工件，组织数据调起“反馈工位分拣完成”接口。
                    var mark = false;
                    commonService.post("/sortingSuccessful.do", obj).success(function (data, status, headers, config) {
                        $scope.loadData();
                        $timeout(function () {

                            if (data) {
                                commonService.showMes("人工分拣成功，执行成功。")
                            } else {
                                commonService.showErrorMes("人工分拣成功，执行失败。")
                            }
                        },600)
                    })
                })
            }else{
                var obj = {};
                obj.id = partInfo;
                obj.pvc_box_no= $scope.pvcPallet;
                obj.std_pallet_no= $scope.stdPallet;
                obj.ccs_pallet_no= $scope.ccs_pallet_no;
                obj.pallet_no= $scope.pallet_no;
                obj.station_no= $scope.manualStation.station_no;

                //TODO
                //首先修改“托盘预分配工件实时表”中“分拣状态”为“1已分拣（分拣成功）”
                // ，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“10（人工分拣（码盘）成功）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 最后判断是最后一个工件，组织数据调起“反馈工位分拣完成”接口。
                var mark = false;
                commonService.post("/sortingSuccessful.do", obj).success(function (data, status, headers, config) {
                    $scope.loadData();
                    $timeout(function () {

                        if (data) {
                            commonService.showMes("人工分拣成功，执行成功。")
                        } else {
                            commonService.showErrorMes("人工分拣成功，执行失败。")
                        }
                    },600)
                })
            }
        }else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }



    }
    //分拣失败
    $scope.sortingFailed = function (partInfo) {
        if ($scope.stdPallet||$scope.pallet_no){
            commonService.showConMes("是否确认分拣失败？", function () {
                var obj = {};
                obj.id = partInfo;
                obj.std_pallet_no= $scope.stdPallet;
                obj.pvc_box_no= $scope.pvcPallet;
                obj.ccs_pallet_no= $scope.ccs_pallet_no;
                obj.pallet_no= $scope.pallet_no;
                //TODO
                //首先修改“托盘预分配工件实时表”中“分拣状态”为“4（分拣失败）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 其次修改“分拣/码盘结果工件记录表”中“分拣状态”为“9（人工分拣失败）”，“中控托盘编号”为标准料箱编号，“小塑箱编号”为小塑箱编号。
                // 最后判断是最后一个工件，组织数据调起“反馈工位分拣完成”接口。
                commonService.post("/sortingFailed.do", obj).success(function (data, status, headers, config) {
                    $timeout(function () {
                        $scope.loadData();
                        if (data) {
                            commonService.showMes("人工分拣失败，执行成功。")
                        } else {
                            commonService.showErrorMes("人工分拣失败，执行失败。")
                        }

                    },500)
                })
            })
        }else {
            commonService.showErrorMes("请先扫描（或选择）标准料筐")
        }

    }


    /**
     *
     * @param code 验证内容
     * @param prefix 固定前缀
     * @param suffix 固定后缀
     * @returns {boolean}
     */
    $scope.validate = function (code, prefix, suffix) {
        // 构建正则表达式
        var pattern;

        // 如果同时指定了前缀和后缀
        if (prefix && suffix) {
            pattern = new RegExp('^' + prefix + '.*' + suffix + '$');
        }
        // 只有前缀
        else if (prefix) {
            pattern = new RegExp('^' + prefix + '.*');
        }
        // 只有后缀
        else if (suffix) {
            pattern = new RegExp('.*' + suffix + '$');
        }
        // 没有指定前缀和后缀，则无法进行匹配
        else {
            return false;
        }
        // 进行匹配
        return pattern.test(code);
    }

    $scope.configConnect = function () {
        var url = '/app/setting/station/manualStationConnectConfig.html'
        commonService.open(url, "", "configConnectCtrl", 'width:25%;height:35%', $scope.callBackData);

    }
    $scope.callBackData = function (data) {
        $scope.connectConfig = data;
        $scope.serial = $scope.connectConfig.serialData;
        var url = $scope.connectConfig.websocket + "/" + $scope.serial.portId;

        // $scope.serial.station = $scope.manualStation.station_no;
        $scope.addsocket(url)
    }

    /**
     * webSocket 相关
     */
    var websocket;

    $scope.addsocket = function (url) {
        var wsaddr = url;
        if (wsaddr == '') {
            commonService.showErrorMes("webSocket连接路径不能为空")
            return false;
        }
        console.log("开始连接websocket！")
        $scope.StartWebSocket(wsaddr);
    }

    $scope.closesocket = function () {
        websocket.close();
        commonService.showMes("关闭连接成功!")

    }

    $scope.StartWebSocket = function (wsUri) {
        websocket = new WebSocket(wsUri);
        websocket.onopen = function (evt) {
            $scope.onOpen(evt)
        };
        websocket.onclose = function (evt) {
            $scope.onClose(evt)
        };
        websocket.onmessage = function (evt) {
            $scope.onMessage(evt)
        };
        websocket.onerror = function (evt) {
            $scope.onError(evt)
        };
    }

    $scope.onOpen = function (evt) {
        commonService.showMes("连接成功!")
    }

    $scope.onClose = function (evt) {
        websocket.close();
        commonService.showMes("连接已经关闭!")
    }

    $scope.onMessage = function (evt) {
        console.log("接收到推送信息：", evt.data);
        $scope.scanContent = evt.data;
        $scope.$apply();
    }

    $scope.onError = function (evt) {
    }
    /**
     * 串口相关
     */
    $scope.openProt = function () {
        if (!$scope.isOpenPort) {
            if ($scope.serial) {
                var url = "serial/232/close/" + $scope.serial.portId + ".do";
                commonService.post(url).success(function (data, status, headers, config) {
                    // commonService.showMes("关闭串口成功")
                    $scope.isOpenPort = true;
                })
            } else {
                // commonService.showErrorMes("请先配置串口连接参数");
            }

        } else {
            var url = "serial/232/open.do"
            if ($scope.serial) {
                commonService.post(url, $scope.serial).success(function (data, status, headers, config) {
                    if (data) {
                        commonService.showMes("打开串口成功")
                        $scope.isOpenPort = false;
                    } else {
                        commonService.showErrorMes("打开串口失败")

                    }
                    return data;
                    ;
                })
            } else {
                commonService.showErrorMes("请先配置串口连接参数");
            }

        }

    }
    $scope.cancel = function () {
        $modalInstance.dismiss('');
        $scope.isOpenPort = false;
        $scope.openProt()
    };
    /**
     * 基础分拣方式相关
     */
    //获取托盘编号
    $scope.getTrayNo = function (stdPallet) {
        var url = "/getTrayNo.do";
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.trayNos = data;
            if (stdPallet){
                //遍历$scope.trayNos 找到其中 css_pallet_no 和 stdPallet 相同的
                var flag = 0;
                for (var i = 0; i < $scope.trayNos.length; i++) {
                    var ccs_pallet_no = $scope.trayNos[i].ccs_pallet_no
                    var pallet_position_id = $scope.trayNos[i].pallet_position_id;
                    if (ccs_pallet_no == stdPallet || stdPallet==pallet_position_id) {
                        $scope.pallet_no = $scope.trayNos[i].pallet_no;
                        $scope.ccs_pallet_no = $scope.trayNos[i].ccs_pallet_no;
                        $scope.stdPallet = $scope.trayNos[i].pallet_position_id;
                        flag=1;
                        break
                    }
                }
                //如果都没有找到，则获取第一条托盘信息记录
                if(flag == 0 && $scope.trayNos.length > 0){
                    $scope.pallet_no = $scope.trayNos[0].pallet_no;
                    $scope.ccs_pallet_no = $scope.trayNos[0].ccs_pallet_no;
                    $scope.stdPallet = $scope.trayNos[0].pallet_position_id;
                }
            }
            if(stdPallet==undefined && stdPallet==''){
                $scope.pallet_no="";
                $scope.ccs_pallet_no="";
                $scope.stdPallet="";
            }
            if ($scope.trayNos.length==0){
                $scope.scanMessage = "没有就绪可用的托盘，请先就绪托盘";
                $scope.pallet_no="";
                $scope.ccs_pallet_no="";
                $scope.stdPallet="";
                // $scope.changePallet('');
            }
        });
    }
    $scope.getTrayNo();
    $scope.palletPosition = '';
    $scope.changePallet = function (data) {
        // $scope.pallet_no = $scope.pallet.pallet_no;
        if (data){
            for (var i = 0; i < $scope.trayNos.length; i++) {
                if ($scope.trayNos[i].pallet_position_id == data) {
                    $scope.pallet_no = $scope.trayNos[i].pallet_no;
                    $scope.ccs_pallet_no = $scope.trayNos[i].ccs_pallet_no;
                    $scope.stdPallet = $scope.trayNos[i].pallet_position_id;
                    break
                }
            }
            let jsonObject = JSON.parse($scope.trayNos[i]);
            // let jsonObject = JSON.parse(data);
            $scope.pallet_no = jsonObject.pallet_no;
            $scope.ccs_pallet_no = jsonObject.ccs_pallet_no;
            $scope.stdPallet = jsonObject.pallet_position_id;
            $scope.palletPosition =  jsonObject.pallet_position_id;
        }else {
            $scope.pallet_position_id = "";
            $scope.pallet_no = "";
            $scope.ccs_pallet_no = "";
            $scope.stdPallet = "";
            $scope.palletPosition ='false';
        }
        $scope.loadData();
    }

}]).controller('configConnectCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', function ($scope, commonService, $modalInstance, data, $timeout) {
    var http = "/serial";
    var httpSerial = "/serial/232";
    $scope.cancel = function () {
        var webSocket = $("#wsaddr").val()
        var bitRate = $("#bitRate").val();
        var dataBit = $("#dataBit").val();
        var stopBit = $("#stopBit").val();
        var checkBit = $("#checkBit").val();
        var format = $("#receiveDataType").val();
        var portId = $("#serialPortList").val();
        $scope.serialData = {
            "portId": portId,
            "bitRate": bitRate,
            "dataBit": dataBit,
            "stopBit": stopBit,
            "checkBit": checkBit,
            "format": format
        };
        var dataMap = {
            "serialData": $scope.serialData,
            "websocket": webSocket
        }
        $modalInstance.close(dataMap);
    };
    /**
     * 获取串口信息
     */
    $scope.getSerialPortList = function () {
        var url = http + "/getSerialPortList.do"
        commonService.post(url).success(function (data, status, headers, config) {
            $scope.serialPortList = data;
            console.log("$scope.serialPortList", $scope.serialPortList);

        })
    }
    $scope.getSerialPortList();


}]).controller('callingBoxCtrl', ['$scope', 'commonService', '$modalInstance', 'data', '$timeout', function ($scope, commonService, $modalInstance, data, $timeout) {
    $scope.palletTypeList = data.palletTypeList;
    $scope.station_no = data.station_no;
    console.log("$scope.palletTypeList",$scope.palletTypeList)
    $scope.palletSizeTypeNo=null;
    $scope.cancel = function () {
        $modalInstance.dismiss('');
    };
    $scope.savePalletType = function (){
        $scope.palletSizeTypeNo;
        if ($scope.palletSizeTypeNo==null){
            commonService.showErrorMes("请选择托盘类型。")
            return;
        }
        var obj = {
            "palletTypeList":$scope.palletTypeList,
            "station_no":$scope.station_no,
            "palletSizeTypeNo":$scope.palletSizeTypeNo,
        }
        console.log("呼叫空托盘",obj)
        commonService.post("/xgCallingBox.do", obj).success(function (data, status, headers, config) {
            commonService.showMes("呼叫空托盘成功")
            $modalInstance.dismiss('');
        })
    }
}]);
