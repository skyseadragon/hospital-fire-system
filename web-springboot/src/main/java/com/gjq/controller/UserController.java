package com.gjq.controller;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gjq.common.Result;
import com.gjq.common.exception.BusinessException;
import com.gjq.entity.User;
import com.gjq.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户控制器（不再使用 DTO，业务逻辑集中在 Controller）
 */
@Tag(name = "用户管理", description = "用户管理相关接口")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final HttpSession session;

    /**
     * 用户登录
     */
    @Operation(summary = "用户登录", description = "用户登录接口")
    @PostMapping("/login")
    public Result<User> login(@RequestBody User loginForm) {
        if (loginForm == null || StrUtil.isBlank(loginForm.getUsername()) || StrUtil.isBlank(loginForm.getPassword())) {
            throw new BusinessException("用户名或密码不能为空");
        }

        User user = userService.lambdaQuery()
                .eq(User::getUsername, loginForm.getUsername()).one();
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        if (!SecureUtil.md5(loginForm.getPassword()).equals(user.getPassword())) {
            throw new BusinessException("密码错误");
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }

        // 保存登录信息到会话
        session.setAttribute("user", user);

        // 不返回密码
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 用户注册
     */
    @Operation(summary = "用户注册", description = "用户注册接口")
    @PostMapping("/register")
    public Result<Void> register(@RequestBody User user) {
        if (user == null || StrUtil.isBlank(user.getUsername()) || StrUtil.isBlank(user.getPassword())) {
            throw new BusinessException("用户名或密码不能为空");
        }

        long count = userService.lambdaQuery()
                .eq(User::getUsername, user.getUsername())
                .count();
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }

        // 初始化用户信息
        user.setId(null);
        user.setPassword(SecureUtil.md5(user.getPassword()));
        if (user.getRole() == null) {
            user.setRole(0);
        }
        if (user.getStatus() == null) {
            user.setStatus(1);
        }

        userService.save(user);
        return Result.success();
    }

    /**
     * 修改密码
     */
    @Operation(summary = "修改密码", description = "修改用户密码接口")
    @PostMapping("/password")
    public Result<Void> updatePassword(@RequestBody Map<String, String> body) {
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        String idStr = body.get("id");
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");

        if (StrUtil.isBlank(idStr) || StrUtil.isBlank(oldPassword) || StrUtil.isBlank(newPassword)) {
            throw new BusinessException("用户ID、原密码和新密码不能为空");
        }

        Long id;
        try {
            id = Long.valueOf(idStr);
        } catch (NumberFormatException e) {
            throw new BusinessException("用户ID格式不正确");
        }

        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        if (!SecureUtil.md5(oldPassword).equals(user.getPassword())) {
            throw new BusinessException("原密码错误");
        }

        user.setPassword(SecureUtil.md5(newPassword));
        userService.updateById(user);
        return Result.success();
    }

    /**
     * 更新用户信息
     */
    @Operation(summary = "更新用户信息", description = "更新用户基本信息接口")
    @PutMapping
    public Result<Void> updateUser(@RequestBody User user) {
        if (user == null || user.getId() == null) {
            throw new BusinessException("用户ID不能为空");
        }

        User dbUser = userService.getById(user.getId());
        if (dbUser == null) {
            throw new BusinessException("用户不存在");
        }

        if (StrUtil.isNotBlank(user.getRealName())) {
            dbUser.setRealName(user.getRealName());
        }
        if (StrUtil.isNotBlank(user.getPhone())) {
            dbUser.setPhone(user.getPhone());
        }
        if (StrUtil.isNotBlank(user.getEmail())) {
            dbUser.setEmail(user.getEmail());
        }
        if (user.getRole() != null) {
            dbUser.setRole(user.getRole());
        }
        if (user.getStatus() != null) {
            dbUser.setStatus(user.getStatus());
        }

        userService.updateById(dbUser);
        return Result.success();
    }

    /**
     * 分页查询用户列表
     */
    @Operation(summary = "分页查询用户列表", description = "分页查询用户列表接口")
    @GetMapping("/page")
    public Result<IPage<User>> getUserPage(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String realName,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Integer role,
            @RequestParam(required = false) Integer status
    ) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .like(StrUtil.isNotBlank(username), User::getUsername, username)
                .like(StrUtil.isNotBlank(realName), User::getRealName, realName)
                .like(StrUtil.isNotBlank(phone), User::getPhone, phone)
                .like(StrUtil.isNotBlank(email), User::getEmail, email)
                .eq(role != null, User::getRole, role)
                .eq(status != null, User::getStatus, status);

        IPage<User> page = userService.page(new Page<>(current, size), wrapper);
        // 不返回密码
        page.getRecords().forEach(u -> u.setPassword(null));

        return Result.success(page);
    }

    /**
     * 获取当前登录用户信息
     */
    @Operation(summary = "获取当前用户信息", description = "获取当前登录用户信息接口")
    @GetMapping("/current")
    public Result<User> getCurrentUser() {
        Object sessionUser = session.getAttribute("user");
        if (!(sessionUser instanceof User)) {
            throw new BusinessException(401, "用户未登录");
        }

        User user = (User) sessionUser;
        user = userService.getById(user.getId());
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 获取用户详情
     */
    @Operation(summary = "获取用户详情", description = "根据用户ID获取用户详情")
    @GetMapping("/{id}")
    public Result<User> getUserInfo(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 删除用户
     */
    @Operation(summary = "删除用户", description = "删除用户接口")
    @DeleteMapping("/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        userService.removeById(id);
        return Result.success();
    }

    /**
     * 退出登录
     */
    @Operation(summary = "退出登录", description = "用户退出登录接口")
    @PostMapping("/logout")
    public Result<Void> logout() {
        session.removeAttribute("user");
        return Result.success();
    }

    /**
     * 重置密码
     */
    @Operation(summary = "重置密码", description = "管理员重置用户密码为默认密码")
    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable("id") Long id) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        String defaultPassword = "123456";
        user.setPassword(SecureUtil.md5(defaultPassword));
        userService.updateById(user);
        return Result.success();
    }
}
