package com.whaa.knowledge.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.whaa.knowledge.auth.pojo.SysRole;
import com.whaa.knowledge.auth.pojo.SysUser;
import com.whaa.knowledge.auth.mapper.*;
import com.whaa.knowledge.auth.mapper.RoleMapper;
import com.whaa.knowledge.auth.mapper.UserMapper;
import com.whaa.knowledge.config.AppProperties;
import jakarta.annotation.PostConstruct;

import java.util.*;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9]{3,64}$");
    private final UserMapper users;
    private final RoleMapper roles;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final AppProperties app;

    AuthService(UserMapper users, RoleMapper roles, JdbcTemplate jdbc, PasswordEncoder encoder, JwtService jwt, AppProperties app) {
        this.users = users;
        this.roles = roles;
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.jwt = jwt;
        this.app = app;
    }

    @PostConstruct
    @Transactional
    public void seed() {
        ensureRole("ADMIN", "管理员");
        ensureRole("USER", "普通用户");
        seedMenu("dashboard", "知识概览", "/", true);
        seedMenu("users", "用户管理", "/users", true);
        seedMenu("roles", "角色权限", "/roles", true);
        seedMenu("documents", "文档管理", "/documents", true);
        seedMenu("chat", "知识问答", "/chat", false);
        if (users.selectCount(new QueryWrapper<SysUser>().eq("username", app.initialAdmin().username())) == 0)
            create(app.initialAdmin().username(), app.initialAdmin().password(), "系统管理员", List.of("ADMIN"));
    }

    private void ensureRole(String code, String name) {
        if (roles.selectCount(new QueryWrapper<SysRole>().eq("code", code)) == 0) {
            var r = new SysRole();
            r.setCode(code);
            r.setName(name);
            roles.insert(r);
        }
    }

    private void seedMenu(String code, String name, String path, boolean admin) {
        if (jdbc.queryForObject("select count(*) from sys_menu where code=?", Integer.class, code) == 0)
            jdbc.update("insert into sys_menu(code,name,path,admin_only) values(?,?,?,?)", code, name, path, admin);
    }

    @Transactional
    public UserView create(String username, String password, String displayName, List<String> roleCodes) {
        String normalizedUsername = username == null ? "" : username.trim();
        if (!USERNAME_PATTERN.matcher(normalizedUsername).matches())
            throw new IllegalArgumentException("用户名只能包含英文字母和数字，长度为 3-64 位");
        if (users.selectCount(new QueryWrapper<SysUser>().eq("username", normalizedUsername)) > 0)
            throw new IllegalArgumentException("用户名已存在");
        var u = new SysUser();
        u.setUsername(normalizedUsername);
        u.setPasswordHash(encoder.encode(password));
        u.setDisplayName(requireDisplayName(displayName));
        u.setEnabled(true);
        users.insert(u);
        assignRoles(u.getId(), roleCodes);
        return view(u);
    }

    @Transactional
    public UserView updateUser(long id, String displayName, List<String> roleCodes) {
        var user = Objects.requireNonNull(users.selectById(id), "用户不存在");
        user.setDisplayName(requireDisplayName(displayName));
        List<Long> roleIds = resolveRoleIds(roleCodes);
        users.updateById(user);
        jdbc.update("delete from sys_user_role where user_id=?", id);
        roleIds.forEach(roleId -> jdbc.update("insert into sys_user_role(user_id,role_id) values(?,?)", id, roleId));
        return view(user);
    }

    private String requireDisplayName(String displayName) {
        String normalized = displayName == null ? "" : displayName.trim();
        if (normalized.isEmpty() || normalized.length() > 100) throw new IllegalArgumentException("显示名称不能为空且不能超过 100 个字符");
        return normalized;
    }

    private void assignRoles(long userId, List<String> roleCodes) {
        resolveRoleIds(roleCodes).forEach(roleId -> jdbc.update("insert into sys_user_role(user_id,role_id) values(?,?)", userId, roleId));
    }

    private List<Long> resolveRoleIds(List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) throw new IllegalArgumentException("至少选择一个角色");
        return roleCodes.stream().map(code -> code == null ? "" : code.trim().toUpperCase(Locale.ROOT)).distinct().map(code -> {
            SysRole role = roles.selectOne(new QueryWrapper<SysRole>().eq("code", code));
            if (role == null) throw new IllegalArgumentException("角色不存在：" + code);
            return role.getId();
        }).toList();
    }

    public LoginResult login(String username, String password) {
        var u = users.selectOne(new QueryWrapper<SysUser>().eq("username", username));
        if (u == null || !Boolean.TRUE.equals(u.getEnabled()) || !encoder.matches(password, u.getPasswordHash()))
            throw new IllegalArgumentException("用户名或密码错误");
        var v = view(u);
        return new LoginResult(jwt.issue(u, v.roles()), v);
    }

    public UserView view(SysUser u) {
        List<String> rs = jdbc.queryForList("select r.code from sys_role r join sys_user_role ur on r.id=ur.role_id where ur.user_id=?", String.class, u.getId());
        return new UserView(u.getId(), u.getUsername(), u.getDisplayName(), u.getAvatar(), u.getSignature(), rs, Boolean.TRUE.equals(u.getEnabled()));
    }

    public UserView byId(long id) {
        return view(Objects.requireNonNull(users.selectById(id), "用户不存在"));
    }

    @Transactional
    public UserView updateProfile(long id, String displayName, String avatar, String signature) {
        var user = Objects.requireNonNull(users.selectById(id), "用户不存在");
        user.setDisplayName(displayName.trim());
        user.setAvatar(avatar == null ? null : avatar.trim());
        user.setSignature(signature == null ? null : signature.trim());
        users.updateById(user);
        return view(user);
    }

    public List<UserView> list() {
        return users.selectList(null).stream().map(this::view).toList();
    }

    public record LoginResult(String accessToken, UserView user) {
    }

    public record UserView(Long id, String username, String displayName, String avatar, String signature, List<String> roles, boolean enabled) {
    }
}
