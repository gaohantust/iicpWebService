 angular.module('app')
	.controller('systemParamsCtrl', ['$scope', 'commonService','$timeout','$rootScope', function($scope, commonService, $timeout,$rootScope) {
		$scope.dataLength = 2;
		$scope.query = function() {
			commonService.post("params/getParams/system.do").success(function(data, status, headers, config) {
				$scope.params = data;
				$scope.dataLength = data.length
			});
			commonService.post("getImg.do").success(function(data, status, headers, config) {
				if(data.img)
					$("#demo1").attr("src", "data:image/jpeg;base64,"+data.img);
			});
			commonService.post("getProdLineImage2.do").success(function(data, status, headers, config) {
				if(data.img)
					$("#demo2").attr("src", "data:image/jpeg;base64,"+data.img);
			});
		};
		/**
		 * 将系统参数保存到参数表
		 */
		$scope.save = function() {
			var imgPath = document.getElementById('imgPath').value;
			if(imgPath !== ''){$scope.params[$scope.dataLength-2].paramValue = imgPath;}
			var imgPath2 = document.getElementById('imgPath2').value;
			if(imgPath2 !== ''){$scope.params[$scope.dataLength-1].paramValue = imgPath2;}
			commonService.post("params/saveSystem.do", $scope.params).success(function(data, status, headers, config) {
				commonService.comparisonUrl(data.monitor_center_url);
				commonService.showMes("保存成功");
				$scope.query();
				$rootScope.refreshCenterDate();
			});
		};
		$scope.query();
		angular.element(document).ready(function () {
			$timeout(function(){
				$('#uploader').uploader({
					// 插件初始化的配置项
					url: 'file/fileUpload.do',
					multi_selection: false,
					multipart_params:function(file, params) {
						return { id : $scope.license.id} ;
					},
					rename: false,
					renameExtension: false,
					renameByClick: false,
					drop_element:'fileList',
					fileTemplate:"<div class='file'>"
						+"	<div class='file-progress-bar'></div>"
						+"	<div class='file-wrapper'>"
						+"		<div class='file-icon'><i class='icon icon-file-o'></i></div>"
						+"		<div class='content'>"
						+"			<div class='file-name'></div>"
						+"			<div class='file-size small text-muted'>0KB</div>"
						+"		</div>"
						+"		<div class='actions'>"
						+"			<div class='file-status' data-toggle='tooltip'><i class='icon'></i> <span class='text'></span></div>"
						+"		</div>"
						+"	</div>"
						+"</div>",
					filters:{
						// 只允许上传图片或图标（.ico）
						mime_types: [
							{title: '图片', extensions: 'jpg,jpeg,pjpeg,jfif,gif,png'},
							{title: '图标', extensions: 'ico'}
						],
						// 最大上传文件为 1MB
						/* max_file_size: '200mb', */
						// 不允许上传重复文件
						prevent_duplicates: true
					},
					onQueueChanged: function(){
						//$scope.checkState();
						var files = this.getFiles();
						if(files.length>1){
							this.removeFile(files[0]);
						}
					},
					onFileUploaded: function(file, responseObject){
						var response = eval('('+responseObject.response+')');
						if(response.result == 'success'){
							commonService.showMes("上传成功！");
							$scope.cancel();
						}else{
							commonService.showErrorMes("上传失败！请尝试重新打开页面");
						}
					}
				});
			},200,true);
		});
	}]);