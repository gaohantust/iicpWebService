angular.module("directiveModule")
	.directive("dUpload", ['commonService','$parse','$timeout',function(commonService,$parse,$timeout) {
		return {
			restrict: 'A',
			require: "?ngModel",
			templateUrl: "common/template/upload.html",
			link: function(scope, element, attr, ngModel) {
				var uploadName=attr.dUpload;
				var uploadSteel=attr.uploadSteel;
				var key=attr.dUploadKey;
				var idName=attr.dUploadId;
				var staticFileName=attr.dUploadFile;
				var callback=$parse(attr.dUploadCallback);
				var isEditName=attr.dUploadEdit;
				var uploader ;
				console.log("uploadSteel====",uploadSteel)
				scope.$watch(staticFileName, function(newValue) {
					if(!newValue){
						return;
					}
					if(uploader){
						uploader.destroy();
					}
					
					var isEdit=true;
					if(isEditName){
						isEdit=scope.$eval(isEditName);
					}
					var types=null;
					if(attr.dUploadTypes){
						types=attr.dUploadTypes;
					}
					var option=getOption(key,newValue,callback);
					if(types!=null){
						option.filters.mime_types=[];
						var mimeType={title: '自定义', extensions: types};
						option.filters.mime_types.push(mimeType);
					}
					var uploadId=commonService.uuid();
					$("#uploader-actions").attr("id","action-"+uploadId);
					$("#uploader-actions-remove").attr("id","remove-"+uploadId);
					if(!isEdit){
						$("#remove-"+uploadId).remove();
						$("#action-"+uploadId).remove();
					}
					var id="#fileUploader";
					$(id).attr("id",uploadId);
					id="#"+uploadId;
					$(id).uploader(option);
					$timeout(function(){
						uploader = $(id).data('zui.uploader');
						uploader.doUpload=function(){
							uploader.start();
						}
						scope[uploadName]=uploader;
					},100,true);
				
				
				});
				element.on("$destroy", function() {
					if(uploader){
						uploader.destroy();
						//scope[uploadName]=null;
					}
				});
				var getOption=function(key,files,cb){
					var option = {
							url: 'file/fileUpload/'+key+'.do',
							drop_element : 'fileList',
							staticFiles : files,
							onFilesAdded:function(fs){
								if(scope.onFilesAdded){
									scope.$apply(function(){
										scope.onFilesAdded(fs);
									});
								}
							},
							deleteActionOnDone: function(file, doRemoveFile) {
								console.log("file=================",file,key)
								
								if(file.status == 1){ //文件还没上传
								
									commonService.showConMes("确定要删除吗？", function(){
										//文件视图删除
										doRemoveFile();
									});
								}else{ //文件已经上传
									commonService.showConMes("确定要删除吗？", function(){
										if(uploadSteel==1){
											//先在后台服务器删除
											var url = "file/deleteByName/"+file.name+"/"+key+".do";
											commonService.post(url).success(function(data, status, headers, config) {
												//文件视图删除
												doRemoveFile();
											}).error(function (data, status, headers, config) {
												if(uploadSteel==1){
													doRemoveFile();
												}else{
													commonService.showErrorMes("删除文件失败！");
												}
											});	
										}else{
											//先在后台服务器删除
											var url = "file/delete/"+file.id+".do";
											commonService.post(url).success(function(data, status, headers, config) {
												//文件视图删除
												doRemoveFile();
											}).error(function (data, status, headers, config) {
												if(uploadSteel==1){
													doRemoveFile();
												}else{
													commonService.showErrorMes("删除文件失败！");
												}
											});	
										}
									});
								}
						    },
							multipart_params:function(file, params) {
								var data={};
								data.id=scope.$eval(idName);
							    return data;
							},
							filters: {
							    max_file_size: '150mb',
							    // 不允许上传重复文件
							    prevent_duplicates: true
							},
							rename: false,	
							renameExtension: false,	
							renameByClick:false,
							lang:'zh_cn',
							onUploadComplete:function(files){
								cb(scope);
							}
						};
					return option;
				};
			}
		};
	}]);