<%@ page contentType="text/html;charset=UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn"%>
<div id="main">
	<header class="header bg-primary">
		<div class="header-left">
			<div class="logo">三一重工智能制造项目</div>
		</div>
		<div class="header-user">
			<div class="item dropdown">
				<span data-toggle="dropdown" ui-sref="app.index"> <i class="icon icon-home"></i><span></span>
				</span>
			</div>
			<div class="item dropdown">
				<span data-toggle="dropdown"> <i class="icon icon-user"></i><span>{{cur_user.name}}</span>
					<span class="caret"></span>
				</span>
				<ul class="dropdown-menu pull-right">
					<li><a href="#" ui-sref="app.sys_user_pwd">修改密码</a></li>
					<li class="divider"></li>
					<li><a ng-click="logout()">注销</a></li>
				</ul>
			</div>
			<div class="item dropdown">
				<span data-toggle="dropdown"> <i class="icon icon-th-large"></i>
					<span></span> <span class="caret"></span>
				</span>
				<ul class="dropdown-menu pull-right">
					<li><a ng-click="changeTheme('default')">蓝色(默认)</a></li>
					<li><a ng-click="changeTheme('green')">绿色</a></li>
					<li><a ng-click="changeTheme('purple')">紫色</a></li>
					<li><a ng-click="changeTheme('brown')">棕色</a></li>
					<li><a ng-click="changeTheme('yellow')">黄色</a></li>
					<li><a ng-click="changeTheme('indigo')">靛蓝色</a></li>
					<li><a ng-click="changeTheme('bluegrey')">蓝灰色</a></li>
				</ul>
			</div>
			<div class="item dropdown" id="menuOffSet">
				<i class="icon icon-bars"></i>
			</div>
		</div>
	</header>
	<aside class="sidebar ">
		<div class="sidebar-menu ">
			<nav class="menu" data-ride="menu">
				<ul id="treeMenu" class="tree tree-menu" data-ride="tree">
					<c:forEach var="pm" items="${menu}">
						<li class="open" ng-class="{'active': include('${pm.route}')}">
							<a href="#"
							<c:if test="${pm.type==2}">
									ui-sref="${pm.route}"
								</c:if>><i
								class="iconmenu icon icon-${pm.icon }"></i>${pm.name } </a> <c:if
								test="${fn:length(pm.list) > 0}">
								<ul>
									<c:forEach var="m" items="${pm.list}">
										<li ng-class="{'active': include('${m.route }')}">
										<a href="#" <c:if test="${m.type==2}">
																ui-sref="${m.route }"
													</c:if>
											><i class="icon icon-${m.icon }"></i>${m.name}</a>
											<c:if test="${fn:length(m.list) > 0}">
												<ul>
													<c:forEach var="tm" items="${m.list}">
														<li ng-class="{'active': include('${tm.route }')}">
														<a href="#" ui-sref="${tm.route}"><i
																class="icon icon-${tm.icon }"></i>${tm.name}</a></li>
													</c:forEach>
												</ul>
											</c:if></li>
									</c:forEach>
								</ul>
							</c:if>
						</li>
					</c:forEach>
				</ul>
			</nav>
		</div>
	</aside>
	<div class="main-content">
		<div class="wrapper" ui-view></div>
	</div>
	<div class="main-footer text-center ">
		<i class="icon icon-star"></i>版权所有 &copy;天津普达软件<i
			class="icon icon-star"></i>
	</div>
</div>
<script>
	var ms = 200;
	var showSidebar = function() {
		$('.sidebar .sidebar-menu').show(ms);
		$('.main-content').css({
			'margin-left' : '180px'
		});
		$('.sidebar').css({
			'margin-left' : '0'
		});
		$("#main").removeClass("sidebar-closed");
	}
	var hideSidebar = function() {
		$('.sidebar .sidebar-menu').slideUp(ms, function() {
			$('.main-content').css({
				'margin-left' : '0px'
			});
			$('.sidebar').css({
				'margin-left' : '-180px'
			});
			$("#main").addClass("sidebar-closed");
		});
	}
</script>
<script>
	$(function() {
		$("#treeMenu").tree({
			'animate' : false
		});
		$('#menuOffSet').click(function() {
			if ($('.sidebar .sidebar-menu').is(":visible") === true) {
				hideSidebar();
			} else {
				showSidebar();
			}
		});
		window.onresize = function() {
			changeDivHeight();
		}
		function changeDivHeight() {
			var w = document.documentElement.clientWidth;//获取页面可见高度  
			if (w <= 760) {
				hideSidebar();
			} else {
				showSidebar();
			}
		}
		changeDivHeight();
	});
</script>