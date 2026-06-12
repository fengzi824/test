package com.dispatch.service;

import com.dispatch.common.BusinessException;
import com.dispatch.config.JwtUtil;
import com.dispatch.entity.Employee;
import com.dispatch.entity.SmsCode;
import com.dispatch.entity.SysUser;
import com.dispatch.repository.DepartmentRepository;
import com.dispatch.repository.EmployeeRepository;
import com.dispatch.repository.SmsCodeRepository;
import com.dispatch.repository.SysUserRepository;
import com.dispatch.config.WxProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final SysUserRepository sysUserRepository;
    private final SmsCodeRepository smsCodeRepository;
    private final WeChatService weChatService;
    private final WxProperties wxProperties;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Transactional
    public Map<String, Object> mpLogin(String code, String empNo) {
        // 开发模式：通过工号模拟登录；生产环境应通过 code 换取 openId
        String openId = "wx_" + (code != null ? code : empNo);
        Employee employee;
        if (empNo != null && !empNo.isBlank()) {
            employee = employeeRepository.findByEmpNo(empNo)
                    .orElseThrow(() -> new BusinessException("工号不存在"));
            employee.setWxOpenId(openId);
            employeeRepository.save(employee);
        } else {
            employee = employeeRepository.findByWxOpenId(openId)
                    .orElseThrow(() -> new BusinessException("请先完成身份绑定"));
        }
        return buildMpToken(employee);
    }

    @Transactional
    public Map<String, Object> loginByPhone(String phoneCode, String wxCode, boolean devFallback) {
        if (wxCode == null || wxCode.isBlank()) {
            throw new BusinessException("登录凭证无效，请重试");
        }
        if (devFallback || phoneCode == null || phoneCode.isBlank()) {
            if (!wxProperties.isDevSkipPhoneApi()) {
                throw new BusinessException("手机号授权失败，请重试");
            }
            return loginByBoundOpenId(wxCode);
        }
        Employee employee;
        try {
            String phone = weChatService.getPhoneNumber(phoneCode);
            employee = findBoundEmployeeByPhone(phone);
        } catch (BusinessException ex) {
            if (wxProperties.isDevSkipPhoneApi()) {
                return loginByBoundOpenId(wxCode);
            }
            throw ex;
        }
        employee.setWxOpenId("wx_" + wxCode);
        employeeRepository.save(employee);
        return buildMpToken(employee);
    }

    private Map<String, Object> loginByBoundOpenId(String wxCode) {
        Employee employee = employeeRepository.findByWxOpenId("wx_" + wxCode)
                .filter(this::isEmployeeBound)
                .orElseThrow(() -> new BusinessException(
                        "未找到已绑定账号，请先完成上方身份绑定"));
        employee.setWxOpenId("wx_" + wxCode);
        employeeRepository.save(employee);
        return buildMpToken(employee);
    }

    private Employee findBoundEmployeeByPhone(String phone) {
        return employeeRepository.findByPhone(phone)
                .filter(this::isEmployeeBound)
                .orElseThrow(() -> new BusinessException("该手机号尚未绑定，请先完成身份绑定"));
    }

    private boolean isEmployeeBound(Employee employee) {
        return employee.getWxOpenId() != null && !employee.getWxOpenId().isBlank()
                && employee.getStatus() != null && employee.getStatus() == 1;
    }

    @Transactional
    public void sendBindCode(String phone) {
        SmsCode sms = new SmsCode();
        sms.setPhone(phone);
        sms.setCode(String.format("%06d", new Random().nextInt(999999)));
        sms.setExpiredAt(LocalDateTime.now().plusMinutes(10));
        sms.setUsed(0);
        sms.setCreatedAt(LocalDateTime.now());
        smsCodeRepository.save(sms);
        // 开发环境：验证码打印到日志，实际应对接短信服务
        System.out.println("[DEV SMS] phone=" + phone + " code=" + sms.getCode());
    }

    @Transactional
    public Map<String, Object> bindEmployee(String empNo, String phone, String code, String wxCode) {
        SmsCode sms = smsCodeRepository.findTopByPhoneAndUsedOrderByCreatedAtDesc(phone, 0)
                .orElseThrow(() -> new BusinessException("请先获取验证码"));
        if (sms.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("验证码已过期");
        }
        if (!sms.getCode().equals(code)) {
            throw new BusinessException("验证码错误");
        }
        Employee employee = employeeRepository.findByEmpNoAndPhone(empNo, phone)
                .orElseThrow(() -> new BusinessException("工号与手机号不匹配"));
        sms.setUsed(1);
        smsCodeRepository.save(sms);
        employee.setWxOpenId("wx_" + wxCode);
        employeeRepository.save(employee);
        return buildMpToken(employee);
    }

    public Map<String, Object> adminLogin(String username, String password) {
        SysUser user = sysUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("用户名或密码错误"));
        if (user.getStatus() == 0 || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        Map<String, Object> claims = new HashMap<>();
        claims.put("userType", "ADMIN");
        claims.put("role", user.getRole());
        claims.put("realName", user.getRealName());
        String token = jwtUtil.generateToken(user.getId().toString(), claims);
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("role", user.getRole());
        return result;
    }

    public Map<String, Object> getMpProfile(Long employeeId) {
        Employee e = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new BusinessException("员工不存在"));
        Map<String, Object> profile = new HashMap<>();
        profile.put("id", e.getId());
        profile.put("empNo", e.getEmpNo());
        profile.put("empName", e.getEmpName());
        profile.put("phone", e.getPhone());
        profile.put("roles", e.getRoles());
        profile.put("isLeader", e.getRoles() != null && e.getRoles().contains("LEADER"));
        departmentRepository.findById(e.getDeptId()).ifPresent(d -> profile.put("deptName", d.getDeptName()));
        if (e.getManagerId() != null) {
            employeeRepository.findById(e.getManagerId()).ifPresent(m -> profile.put("managerName", m.getEmpName()));
        }
        return profile;
    }

    private Map<String, Object> buildMpToken(Employee employee) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userType", "EMPLOYEE");
        claims.put("empNo", employee.getEmpNo());
        claims.put("roles", employee.getRoles());
        claims.put("isLeader", employee.getRoles() != null && employee.getRoles().contains("LEADER"));
        String token = jwtUtil.generateToken(employee.getId().toString(), claims);
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("profile", getMpProfile(employee.getId()));
        return result;
    }
}
