angular.module('app')
	.controller('ccsInterfaceCtrl', ['$scope', 'commonService','$timeout','$stateParams','$rootScope','$compile','$http', function($scope, commonService, $timeout,$stateParams,$rootScope,$compile,$http) {
		commonService.post("params/getInterfaceNames.do").success(function(data, status, headers, config) {
			$scope.params = data;
		});

		var url = "";
		$scope.initValue = function(interfaceName){
			$scope.params.forEach(function (item) {
				if(item.url == interfaceName){
					$scope.getExampleJson(item.id)
				}
			})
			var curWwwPath = window.document.location.href;
			var pos = curWwwPath.indexOf("#");
			var pathName = curWwwPath.substring(0,pos);
			url = $scope.interfaceName;
			if(url != "")
				$scope.urlName = pathName +url.replace("http://127.0.0.1/","");
			else
				$scope.urlName = "";
		}
		$scope.getExampleJson = function (id) {
			var path = '/app/ccsInterface/example/'+id+'.json';
			try{
				$http.get(path)
					.then(function (response) {
						$scope.data = angular.toJson(response.data);
						$scope.formatJson()
					}),function (errorResponse) {
					console.error('Error:', errorResponse);
				}
			}catch (e) {

			}
		}
		$scope.formatJson = function() {
			try {
				//尝试解析jsonData为一个对象。
				var obj = JSON.parse($scope.data);
				//使用JSON.stringify来格式化JSON对象，第二个参数为null，第三个参数是缩进空格数。
				$scope.data = JSON.stringify(obj, null, 4);
			} catch (e) {
				commonService.showErrorMes("报文格式错误！");
			}
		};
		$scope.formatJson2 = function() {
			try {
				//尝试解析jsonData为一个对象。
				var obj = JSON.parse($scope.result);
				//使用JSON.stringify来格式化JSON对象，第二个参数为null，第三个参数是缩进空格数。
				$scope.result = JSON.stringify(obj, null, 4);
			} catch (e) {
				commonService.showErrorMes("报文格式错误！");
			}
		};
		$scope.send = function(){
			if(!$scope.interfaceName){
				commonService.showErrorMes("请输入接口名称！");
				return;
			}
			try{
				//var dataObj = JSON.parse($scope.data); //转为json对象
				var dataObj = eval('(' + $scope.data + ')');
			}catch(err){
				commonService.showErrorMes("请输入正确的报文内容！");
				return;
			}
			commonService.post($scope.urlName,dataObj).success(function(data, status, headers, config) {
				$scope.result = JSON.stringify(data);
				$scope.formatJson2()
			});
		}

	}]);
