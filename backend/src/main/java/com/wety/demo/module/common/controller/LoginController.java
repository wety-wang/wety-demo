package com.wety.demo.module.common.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.util.SM2Utils;
import com.wety.demo.core.annotation.LoginOnly;
import com.wety.demo.core.annotation.NoLogin;
import com.wety.demo.core.annotation.OperationLog;
import com.wety.demo.core.annotation.RateLimit;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.common.dto.EditPasswordDTO;
import com.wety.demo.module.common.dto.LoginDTO;
import com.wety.demo.module.common.dto.UpdateProfileDTO;
import com.wety.demo.module.common.service.LoginService;
import com.wety.demo.module.common.vo.AccountVo;
import com.wety.demo.module.common.vo.CaptchaVO;
import com.wety.demo.module.common.vo.PublicConfigVO;
import com.wety.demo.module.common.vo.PublicKeyVO;
import com.wety.demo.module.system.service.SysConfigService;
import com.wety.demo.module.user.service.UserService;
import com.wety.demo.module.user.vo.AccountDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证与基础公共接口。
 *
 * @author wety
 */
@RestController
@RequestMapping(value = "/bac/common")
@Tag(name = "00-01-00 登录接口")
public class LoginController {

    @Resource
    private LoginService loginService;

    @Resource
    private UserService userService;

    @Resource
    private SysConfigService sysConfigService;

    /**
     * 获取免登录公开系统配置（仅下发白名单参数：系统名称、登录验证码开关、密码最小长度）。
     *
     * @return 公开系统配置
     */
    @NoLogin
    @GetMapping(value = "/publicConfig")
    @Operation(summary = "00-01-06 获取公开系统配置")
    public PublicConfigVO publicConfig() {
        String siteName = StringUtils.defaultIfBlank(
                sysConfigService.getStringValue(SysConfigService.KEY_SITE_NAME, "Wety Admin"),
                "Wety Admin"
        );
        boolean captchaEnabled = sysConfigService.getBooleanValue(SysConfigService.KEY_LOGIN_CAPTCHA_ENABLED, true);
        int passwordMinLength = sysConfigService.getIntValue(SysConfigService.KEY_PASSWORD_MIN_LENGTH, 6, 6, 32);
        return new PublicConfigVO(siteName, captchaEnabled, passwordMinLength);
    }

    /**
     * 获取当前生效的 SM2 公钥，供前端加密登录及改密口令。
     *
     * @return SM2 公钥对象
     */
    @NoLogin
    @GetMapping(value = "/publicKey")
    @Operation(summary = "00-01-00 获取 SM2 公钥")
    public PublicKeyVO publicKey() {
        return new PublicKeyVO(SM2Utils.getPublicKey());
    }

    /**
     * 获取无状态图形验证码（JSON 返回 captchaKey 与 Base64 图片）。
     *
     * @return 验证码信息
     */
    @NoLogin
    @GetMapping(value = "/captcha")
    @RateLimit(count = 30, windowSeconds = 60, limitType = RateLimit.LimitType.IP, message = "获取验证码过于频繁，请稍后再试")
    @Operation(summary = "00-01-01 获取无状态图形验证码")
    public CaptchaVO captcha() {
        return loginService.generateCaptcha();
    }

    /**
     * 兼容旧版图形验证码图片流接口，响应头返回 {@code X-Captcha-Key}。
     *
     * @param res HTTP 响应
     */
    @NoLogin
    @GetMapping(value = "/getVerifyImage")
    @RateLimit(count = 30, windowSeconds = 60, limitType = RateLimit.LimitType.IP, message = "获取验证码过于频繁，请稍后再试")
    @Operation(summary = "00-01-01 获取图片验证码（兼容流式接口）", description = "登录前先获取验证码用于校验")
    public void getVerifyImage(HttpServletResponse res) {
        loginService.getVerifyImage(res);
    }

    /**
     * 账号登录接口。
     *
     * @param loginDTO 登录请求参数
     * @return 登录成功后的账户与会话 Token 信息
     */
    @NoLogin
    @PostMapping(value = "/login")
    @RateLimit(count = 20, windowSeconds = 60, limitType = RateLimit.LimitType.IP, message = "登录请求过于频繁，请稍后再试")
    @Operation(summary = "00-01-02 登录", description = "传递登录名、SM2 加密密码、验证码及 captchaKey")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "登录成功返回一个带TOKEN的用户信息"))
    public AccountVo login(@Valid @RequestBody LoginDTO loginDTO) {
        return loginService.login(loginDTO);
    }

    /**
     * 查询当前登录账户信息及角色权限编码。
     *
     * @return 当前账号详情
     */
    @LoginOnly
    @PostMapping(value = "/queryAccount")
    @Operation(summary = "00-01-03 查询当前账户信息", description = "查询账户详情及其角色权限信息")
    public AccountDetailVO queryAccount() {
        return userService.queryAccount();
    }

    /**
     * 退出登录并清理服务端会话与缓存。
     *
     * @return 操作结果
     */
    @LoginOnly
    @PostMapping(value = "/logout")
    @Operation(summary = "00-01-04 退出登录", description = "退出账户并清理会话")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "退出成功"))
    public String logout() {
        loginService.logout();
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改当前登录账号密码。
     *
     * @param editPasswordDTO 修改密码参数
     * @return 操作结果
     */
    @LoginOnly
    @PostMapping(value = "/editPassword")
    @RepeatSubmit(intervalMillis = 3000L)
    @RateLimit(count = 10, windowSeconds = 60, limitType = RateLimit.LimitType.USER)
    @Operation(summary = "00-01-05 修改密码", description = "传入 SM2 加密的旧密码及新密码")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "修改成功返回success"))
    public String editPassword(@Valid @RequestBody EditPasswordDTO editPasswordDTO) {
        loginService.editPassword(editPasswordDTO);
        return GlobalConst.SUCCESS;
    }

    /**
     * 修改当前登录账号个人基本信息（仅允许姓名、邮箱、手机号）。
     *
     * @param dto 个人基本信息参数
     * @return 更新后的账号详情
     */
    @LoginOnly
    @PostMapping(value = "/updateProfile")
    @RepeatSubmit(intervalMillis = 3000L)
    @Operation(summary = "00-01-07 修改个人基本信息", description = "仅允许修改个人姓名、邮箱和手机号")
    @OperationLog(
            operationType = OperationType.UPDATE,
            spelKeys = {"dto=dto"},
            descriptionTemplate = "'修改个人基本信息：' + #dto.userName"
    )
    public AccountDetailVO updateProfile(@Valid @RequestBody UpdateProfileDTO dto) {
        return loginService.updateProfile(dto);
    }
}
