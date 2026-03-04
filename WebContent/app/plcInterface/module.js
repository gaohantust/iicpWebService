angular.module('app')
	.controller('plcInterfaceCtrl', ['$scope', 'commonService','$timeout','$stateParams','$rootScope','$compile', function($scope, commonService, $timeout,$stateParams,$rootScope,$compile) {
		commonService.post("params/getPlcInterfaceNames.do").success(function(data, status, headers, config) {
			$scope.params = data;
			console.log("$scope.params",data);
		});

		$scope.initValue = function(){
			// virtualPalletStep
			// returnVirtualPalletReady
			// virtualPalletReady
			// virtualSteelReady
			// partDistance
			// returnVirtualPalletStep
			// returnVirtualSteelReady
			// virtualSteelSortComplete
			// returnVirtualSteelSortComplete
			// steelThickness
			// stopOrRecover
			// returnStopOrRecover
			// plcStopOrRecover
			console.log("interface_en_name",$scope.interfaceName)
			switch ($scope.interfaceName){
				case "virtualPalletReady" :
					$scope.data = "{\n" +
						"    \"status\":0,\n" +
						"    \"palletPositionNo\":\"String[40]\"\n" +
						"}"
					break;
				case "returnVirtualPalletReady" :
					$scope.data = "{\n" +
						"    \"status\":0,\n" +
						"    \"palletPositionNo\":\"String[40]\",\n" +
						"    \"errorCode\":0\n" +
						"}"
					break;
				case "virtualPalletStep" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"palletPositionNos\":\"String[100]\",\n" +
						"    \"sortBatchNos\":\"String[200]\"\n" +
						"}"
					break;
				case "returnVirtualPalletStep" :
					$scope.data="{\n" +
						"     \"status\": 0,\n" +
						"     \"palletPositionNos\": \"String[100]\",\n" +
						"     \"sortBatchNos\": \"String[200]\",\n" +
						"     \"errorCode\": 0\n" +
						"}";
					break;
				case "virtualSteelReady" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"stationNo\":\"String[40]\",\n" +
						"    \"sortBatchNo\":\"String[40]\"\n" +
						"}";
					break;
				case "returnVirtualSteelReady" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"stationNo\":\"String[40]\",\n" +
						"    \"sortBatchNo\":\"String[40]\",\n" +
						"    \"errorCode\":0\n" +
						"}";
					break;
				case "virtualSteelSortComplete" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"stationNo\":\"String[40]\",\n" +
						"    \"sortBatchNo\":\"String[40]\"\n" +
						"}";
					break;
				case "returnVirtualSteelSortComplete" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"stationNo\":\"String[40]\",\n" +
						"    \"sortBatchNo\":\"String[40]\",\n" +
						"    \"errorCode\":0\n" +
						"}";
					break;
				case "steelThickness" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"stationNo\":\"String[40]\",\n" +
						"    \"thickness\":1.1,\n" +
						"    \"steelMaterial\":\"String[40]\"\n" +
						"}";
					break;
				case "stopOrRecover" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"stopOrRecover\":1,\n" +
						"    \"scope\":1\n" +
						"}";
					break;
				case "returnStopOrRecover" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"stopOrRecover\":1,\n" +
						"    \"scope\":0.0,\n" +
						"    \"errorCode\":1\n" +
						"}";
					break;
				case "plcStopOrRecover" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"stopOrRecover\":1,\n" +
						"    \"scope\":1\n" +
						"}";
					break;

				case "partDistance" :
					$scope.data="{\n" +
						"    \"status\":0,\n" +
						"    \"partKey\":\"String[40]\",\n" +
						"    \"partDistance\":1\n" +
						"}";
					break;
				default:
					break;
			}

		}
		$scope.urlName = "";


		$scope.send = function(){
			if (this.type == null||this.type==''){
				commonService.showErrorMes("请先选择链接方式！");
				return;
			}
			try{
				//var dataObj = JSON.parse($scope.data); //转为json对象
				var dataObj = eval('(' + $scope.data + ')');
				var sendData = {
					"data":dataObj,
				}
			}catch(err){
				commonService.showErrorMes("请输入正确的报文内容！");
				return;
			}
			if (this.type==1){
				var url = "plcInterfaceTest/write.do";
			}else if (this.type==2){
				var url = "plcInterfaceTest/writeKepServer.do";
				var sendData = this.data;
			}else if (this.type==3){
				var url = "plcInterfaceTest/write.do";
			}else{
				commonService.showErrorMes("链接方式错误！");
				return;
			}
			commonService.post(url,sendData).success(function(data, status, headers, config) {
				if (data){
					$scope.result = "PLC接口测试写入成功";
					// commonService.showMes("PLC接口测试写入成功")
				}else {
					$scope.result = "PLC接口测试写入失败，请检查PLC连接相关配置！";
					// commonService.showErrorMes("PLC接口测试写入失败，请检查PLC连接相关配置！")
				}
			});
		}

	}]);