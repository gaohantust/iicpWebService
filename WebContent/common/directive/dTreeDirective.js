angular.module("directiveModule")
	.directive("dTree", ['$parse', 'commonService', function($parse, commonService) {
		return {
			restrict: 'A',
			require: "^ngModel",
			link: function(scope, element, attr, ngModel) {
				element.attr('id',commonService.uuid());
				var treeDataName = attr.dTree;
				var treeCheckModelName = attr.dTreeCheckModel;
				var setting = {
					data: {
						key: {
							title: "name",
							name: 'name'
						},
						simpleData: {
							enable: true,
							idKey: "id",
							pIdKey: "parent",
							rootPId: null
						}
					},
					callback: {
						onClick: function(event, treeId, treeNode, clickFlag) {
							selectNode = treeNode;
							scope.$apply(function() {
								ngModel.$setViewValue(angular.copy(treeNode));
							});
						}

					}
				};
				if(treeCheckModelName) {
					setting.check = {};
					setting.check.enable = true;
					setting.callback.onCheck = function(event, treeId, treeNode) {
						var isChecked = treeNode.checked;
						var id = treeNode.id;
						if(isChecked) {
							scope[treeCheckModelName].push(id);
						} else {
							commonService.removeArrayelement(scope[treeCheckModelName], id);
						}
					};
					if(attr.dTreeCheck) {
						var fn = $parse(attr.dTreeCheck);
						var checkModel = attr.dCheckModel;
						setting.callback.beforeCheck = function(treeId, node) {
							scope[checkModel] = node;
							return scope.$apply(function() { return fn(scope); });
						};
					}
				}
				var view = {};
				var getBtn = function(icon, title, fun) {
					var btn = {};
					btn.icon = icon;
					btn.title = title;
					btn.fun = fun;
					return btn;
				};
				var btns = [];
				if(attr.dTreeAdd) {
					var addFn = $parse(attr.dTreeAdd);
					var btn = getBtn('add', '添加', addFn);
					if(attr.dTreeAddCreate) {
						var addFnCreate = $parse(attr.dTreeAddCreate);
						btn.canCreate = addFnCreate;
					}
					btns.push(btn);
				}
				if(attr.dTreeEdit) {
					var editFn = $parse(attr.dTreeEdit);
					btns.push(getBtn('edit', '修改', editFn));
				}
				if(attr.dTreeDelete) {
					var delFn = $parse(attr.dTreeDelete);
					btns.push(getBtn('remove', '删除', delFn));
				}
				if(btns.length > 0) {
					view.addHoverDom = function(id, node) {
						var elId = node.tId;
						var el = $("#" + elId + "_span");
						var hoverModel = attr.dHoverModel;
						if(node.editNameFlag || $(".cls_tree_edit" + id).length > 0) return;
						for(var i = btns.length - 1; i >= 0; i--) {
							var btn = btns[i];
							var str = "<span class='button cls_tree_edit" + id + " " + btn.icon + "' title='" + btn.title + "' onfocus='this.blur();'></span>";
							var bel = angular.element(str);
							scope[hoverModel] = node;
							if(btn.canCreate) {
								if(!btn.canCreate(scope))
									continue;
							}
							bel.bind("click", function(fun) {
								return function() {
									scope.$apply(function() { fun(scope); });
									return false;
								};
							}(btn.fun));
							el.after(bel);
						}
					};
					view.removeHoverDom = function(id, treeNode) { $(".cls_tree_edit" + id).unbind().remove(); };
					setting.view = view;
				}
				var tree;
				scope.$watchCollection(treeDataName, function(data) {
					if(data){
						for(var i=0;i<data.length;i++){
							delete data[i].icon;
						}
						tree = $.fn.zTree.init(element, setting, data);
						tree.expandAll(false);
					}
				});
				scope.$watchCollection(treeCheckModelName, function(data) {
					if(!tree){
						return;
					}
					if(!data){
						return;
					}
					var nodes = tree.transformToArray(tree.getNodes());
					for(var i = 0; i < nodes.length; i++) {
						var id = nodes[i].id;
						nodes[i].checked = commonService.isInArray(data, id);
					}
					tree.refresh();
				});
			}
		};
	}]);