package com.whaa.knowledge.auth.controller;
import com.whaa.knowledge.common.ApiResponse; import java.util.*; import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.web.bind.annotation.*; import org.springframework.transaction.annotation.Transactional;
@RestController @RequestMapping("/api/v1/admin") public class AdminPermissionController {
 private final JdbcTemplate jdbc; AdminPermissionController(JdbcTemplate jdbc){this.jdbc=jdbc;}
 @GetMapping("/roles") ApiResponse<List<Map<String,Object>>> roles(){return ApiResponse.ok(jdbc.queryForList("select id,code,name from sys_role order by id"));}
 @GetMapping("/menus") ApiResponse<List<Map<String,Object>>> menus(){return ApiResponse.ok(jdbc.queryForList("select id,code,name,path,admin_only as adminOnly from sys_menu order by id"));}
 @GetMapping("/roles/{roleId}/menus") ApiResponse<List<Long>> roleMenus(@PathVariable long roleId){return ApiResponse.ok(jdbc.queryForList("select menu_id from sys_role_menu where role_id=?",Long.class,roleId));}
 @PutMapping("/roles/{roleId}/menus") @Transactional ApiResponse<Void> assignMenus(@PathVariable long roleId,@RequestBody MenuIds body){jdbc.update("delete from sys_role_menu where role_id=?",roleId);for(Long id:body.menuIds())jdbc.update("insert into sys_role_menu(role_id,menu_id) values(?,?)",roleId,id);return ApiResponse.ok(null);}
 record MenuIds(List<Long> menuIds){}
}
