package com.gsw.controller;

import com.gsw.bean.User;
import com.gsw.common.WebUtil;
import com.gsw.service.StudyService;
import com.gsw.service.impl.StudyServiceImpl;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/plan")
public class PlanServlet extends HttpServlet {

    private final StudyService studyService = new StudyServiceImpl();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("loginUser");
        String action = WebUtil.param(req, "action");
        String redirect = WebUtil.param(req, "redirect");
        String target = redirect.isEmpty() ? "/mine#plans" : redirect;
        try {
            if ("add".equals(action)) {
                int poemId = WebUtil.intParam(req, "poemId", 0);
                studyService.addStudyPlan(user.getId(), poemId, WebUtil.param(req, "targetDate"));
                WebUtil.flash(req, "已加入背诵计划，可在「我的学习 → 背诵计划」中查看倒计时", "success");
            } else if ("done".equals(action)) {
                long planId = WebUtil.intParam(req, "planId", 0);
                if (!studyService.finishPlanByOwner(user.getId(), planId)) {
                    WebUtil.flash(req, "未找到该计划或无权限操作", "error");
                } else {
                    WebUtil.flash(req, "太棒了！已标记为「已背熟」", "success");
                }
            } else if ("reopen".equals(action)) {
                long planId = WebUtil.intParam(req, "planId", 0);
                if (!studyService.reopenPlanByOwner(user.getId(), planId)) {
                    WebUtil.flash(req, "未找到该计划或无权限操作", "error");
                } else {
                    WebUtil.flash(req, "已重新加入进行中计划", "success");
                }
            } else {
                WebUtil.flash(req, "不支持的操作类型", "error");
            }
        } catch (IllegalArgumentException e) {
            WebUtil.flash(req, e.getMessage(), "error");
        } catch (RuntimeException e) {
            WebUtil.flash(req, "操作失败，请稍后重试", "error");
        }
        resp.sendRedirect(WebUtil.safeRedirect(req, target, "/mine"));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/mine#plans");
    }
}
