package com.example.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/secured")
public class SecuredServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        
        // if (req.getParameter("logout") != null) {
        //     req.logout();
        //     resp.sendRedirect(req.getContextPath() + "/");
        //     return;
        // }

        final PrintWriter writer = resp.getWriter();
        writer.println("<html><head><title>Secured Page</title></head><body>");
        writer.println("<h1>Successfully logged into Secured Servlet with OIDC</h1>");
        // writer.println("<a href=\"" + req.getContextPath() + "/secured?logout\">Logout</a>");
        writer.println("<a href=\"#\">Clear your browser cookies for logging out</a>");
        writer.println("</body></html>");
        writer.close();
    }
}
