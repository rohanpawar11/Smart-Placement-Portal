import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

public class Main {

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/",              new FileHandler());
        server.createContext("/login",         new LoginHandler());
        server.createContext("/logout",        new LogoutHandler());
        server.createContext("/register",      new RegisterHandler());
        server.createContext("/dashboard",     new DashboardHandler());
        server.createContext("/apply",         new ApplyHandler());
        server.createContext("/myapps",        new MyApplicationsHandler());
        server.createContext("/ai-score",      new AIScoreHandler());
        server.createContext("/upload-resume", new UploadResumeHandler());
        server.createContext("/my-resumes",    new MyResumesHandler());
        server.createContext("/view-resume",   new ViewResumeHandler());
        server.createContext("/profile",       new ProfileHandler());
        server.createContext("/get-profile",   new GetProfileHandler());
        server.createContext("/update-profile",new UpdateProfileHandler());
        server.createContext("/chatbot",       new ChatbotHandler());
        server.start();
        System.out.println("Server started! Open: http://localhost:8080");
    }

    static Map<String, Object[]> sessions = new HashMap<>();
    static String generateSessionId() {
        return Long.toHexString(Double.doubleToLongBits(Math.random()));
    }

    // ── SHARED HELPERS ──
    static void redirect(HttpExchange ex, String url) throws IOException {
        ex.getResponseHeaders().set("Location", url);
        ex.sendResponseHeaders(302, -1);
        ex.getResponseBody().close();
    }

    static void sendHtml(HttpExchange ex, String html) throws IOException {
        byte[] b = html.getBytes("UTF-8");
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.getResponseBody().close();
    }

    static void serveHtmlFile(HttpExchange ex, String path) throws IOException {
        File f = new File(path);
        if (f.exists()) {
            byte[] b = Files.readAllBytes(f.toPath());
            ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            ex.sendResponseHeaders(200, b.length);
            ex.getResponseBody().write(b);
        } else {
            String msg = "File not found: " + path;
            ex.sendResponseHeaders(404, msg.length());
            ex.getResponseBody().write(msg.getBytes());
        }
        ex.getResponseBody().close();
    }

    static void sendJsonResp(HttpExchange ex, String json) throws IOException {
        byte[] b = json.getBytes("UTF-8");
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(200, b.length);
        ex.getResponseBody().write(b);
        ex.getResponseBody().close();
    }

    static Map<String, String> parseForm(String body) throws UnsupportedEncodingException {
        Map<String, String> map = new HashMap<>();
        if (body == null || body.isEmpty()) return map;
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2)
                map.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
        }
        return map;
    }

    static String[] getUserFromCookie(String h) {
        if (h == null) return null;
        for (String p : h.split(";")) {
            p = p.trim();
            if (p.startsWith("sid=")) {
                Object[] d = sessions.get(p.substring(4));
                if (d == null) return null;
                return new String[]{(String) d[0], (String) d[1]};
            }
        }
        return null;
    }

    static String getCookieSid(String h) {
        if (h == null) return null;
        for (String p : h.split(";")) {
            p = p.trim();
            if (p.startsWith("sid=")) return p.substring(4);
        }
        return null;
    }

    // ══════════════════════════════════════════
    //  FILE HANDLER
    // ══════════════════════════════════════════
    static class FileHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String path = ex.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";
            File file = new File("." + path);
            if (file.exists() && !file.isDirectory()) {
                String type = "text/html";
                if (path.endsWith(".css")) type = "text/css";
                if (path.endsWith(".js"))  type = "application/javascript";
                if (path.endsWith(".png")) type = "image/png";
                if (path.endsWith(".jpg")) type = "image/jpeg";
                if (path.endsWith(".pdf")) type = "application/pdf";
                byte[] bytes = Files.readAllBytes(file.toPath());
                ex.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
                ex.sendResponseHeaders(200, bytes.length);
                ex.getResponseBody().write(bytes);
            } else {
                String msg = "404 Not found: " + path;
                ex.sendResponseHeaders(404, msg.length());
                ex.getResponseBody().write(msg.getBytes());
            }
            ex.getResponseBody().close();
        }
    }

    // ══════════════════════════════════════════
    //  LOGIN HANDLER
    // ══════════════════════════════════════════
    static class LoginHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            if (!ex.getRequestMethod().equals("POST")) { redirect(ex, "/index.html"); return; }
            String body = new String(ex.getRequestBody().readAllBytes());
            Map<String, String> p = parseForm(body);
            String email = p.getOrDefault("email", ""), password = p.getOrDefault("password", ""), role = p.getOrDefault("role", "");
            UserDAO dao = new UserDAO();
            String[] user = dao.login(email, password, role);
            if (user != null) {
                String sid = generateSessionId();
                sessions.put(sid, new Object[]{user[0], user[1], Integer.parseInt(user[2])});
                ex.getResponseHeaders().set("Set-Cookie", "sid=" + sid + "; Path=/");
                redirect(ex, "/dashboard");
            } else {
                redirect(ex, "/index.html?error=invalid");
            }
        }
    }

    // ══════════════════════════════════════════
    //  LOGOUT HANDLER
    // ══════════════════════════════════════════
    static class LogoutHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String sid = getCookieSid(ex.getRequestHeaders().getFirst("Cookie"));
            if (sid != null) sessions.remove(sid);
            ex.getResponseHeaders().set("Set-Cookie", "sid=; Path=/; Max-Age=0");
            redirect(ex, "/index.html?msg=loggedout");
        }
    }

    // ══════════════════════════════════════════
    //  REGISTER HANDLER
    // ══════════════════════════════════════════
    static class RegisterHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            if (!ex.getRequestMethod().equals("POST")) { serveHtmlFile(ex, "./register.html"); return; }
            String body = new String(ex.getRequestBody().readAllBytes());
            Map<String, String> p = parseForm(body);
            String name = p.getOrDefault("name", "").trim(), email = p.getOrDefault("email", "").trim(),
                   password = p.getOrDefault("password", "").trim(), role = p.getOrDefault("role", "student").trim();
            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) { redirect(ex, "/register.html?error=empty"); return; }
            UserDAO dao = new UserDAO();
            redirect(ex, dao.register(name, email, password, role) ? "/index.html?msg=registered" : "/register.html?error=exists");
        }
    }

    // ══════════════════════════════════════════
    //  CHATBOT HANDLER
    // ══════════════════════════════════════════
    static class ChatbotHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            if (!ex.getRequestMethod().equals("POST")) { sendJsonResp(ex, "{\"reply\":\"Use POST\"}"); return; }
            String cookie = ex.getRequestHeaders().getFirst("Cookie");
            String[] user = getUserFromCookie(cookie);
            if (user == null) { sendJsonResp(ex, "{\"reply\":\"Please login first!\"}"); return; }
            String body = new String(ex.getRequestBody().readAllBytes());
            Map<String, String> params = parseForm(body);
            String message = params.getOrDefault("message", "").trim();
            if (message.isEmpty()) { sendJsonResp(ex, "{\"reply\":\"Please type a message!\"}"); return; }
            System.out.println("Chatbot: " + user[0] + " asked: " + message);
            String reply = AIService.chatbotReply(message, user[0]);
            String json = "{\"reply\":\"" + escJson(reply) + "\"}";
            sendJsonResp(ex, json);
        }

        static String escJson(String s) {
            if (s == null) return "";
            StringBuilder sb = new StringBuilder();
            for (char c : s.toCharArray()) {
                switch (c) {
                    case '"':  sb.append("\\\""); break;
                    case '\\': sb.append("\\\\"); break;
                    case '\n': sb.append("\\n");  break;
                    case '\r': sb.append("\\r");  break;
                    case '\t': sb.append("\\t");  break;
                    default:   if (c >= 32 && c < 127) sb.append(c); else sb.append(' ');
                }
            }
            return sb.toString();
        }
    }

    // ══════════════════════════════════════════
    //  DASHBOARD HANDLER
    // ══════════════════════════════════════════
    static class DashboardHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie");
            String[] user = getUserFromCookie(cookie);
            if (user == null) { redirect(ex, "/index.html?error=notloggedin"); return; }
            String sid = getCookieSid(cookie);
            Object[] data = sessions.get(sid);
            int userId = data != null ? (int) data[2] : -1;
            String html = user[1].equals("admin")     ? buildAdminDashboard(user[0]) :
                          user[1].equals("recruiter") ? buildRecruiterDashboard(user[0]) :
                                                        buildStudentDashboard(user[0], userId);
            sendHtml(ex, html);
        }

        static String buildStudentDashboard(String name, int userId) {
            UserDAO dao = new UserDAO();
            java.util.List<String[]> jobs   = dao.getAllJobs();
            java.util.List<String[]> myApps = dao.getMyApplications(userId);
            String[] colors = {"#4f46e5","#06b6d4","#f59e0b","#10b981","#ec4899","#8b5cf6","#ef4444"};
            StringBuilder jobCards = new StringBuilder();
            int ci = 0;
            for (String[] job : jobs) {
                String jobId=job[0],title=job[1],company=job[2],city=job[3],lpa=job[4],cgpa=job[5];
                String skills = job[6] != null ? job[6] : "";
                String color  = colors[ci % colors.length]; ci++;
                boolean applied = false;
                for (String[] a : myApps) { if (a[0].equals(title) && a[1].equals(company)) { applied = true; break; } }
                String btnText  = applied ? "Applied" : "Apply Now";
                String btnStyle = applied ? "background:#10b981;cursor:default" : "background:" + color + ";cursor:pointer";
                String btnAttr  = applied ? "disabled" : "onclick=\"applyJob(" + jobId + ",'" + title + "','" + company + "',this)\"";
                jobCards.append("<div class='job-card' style='animation-delay:").append(ci * 0.08).append("s'")
                    .append(" data-title='").append(title.toLowerCase()).append("'")
                    .append(" data-company='").append(company.toLowerCase()).append("'")
                    .append(" data-location='").append(city.toLowerCase()).append("'")
                    .append(" data-cgpa='").append(cgpa).append("'>")
                    .append("<div class='job-left'>")
                    .append("<div class='job-icon' style='background:").append(color).append("20;color:").append(color).append("'>").append(company.substring(0,1)).append("</div>")
                    .append("<div class='job-info'><h3>").append(title).append("</h3>")
                    .append("<p>").append(company).append(" &nbsp;·&nbsp; ").append(city).append(" &nbsp;·&nbsp; Rs.").append(lpa).append(" LPA</p>")
                    .append("<p class='skills-text'>").append(skills).append("</p>")
                    .append("</div></div>")
                    .append("<div class='job-right'>")
                    .append("<span class='badge' style='background:").append(color).append("20;color:").append(color).append("'>Min ").append(cgpa).append(" CGPA</span>")
                    .append("<button class='apply-btn' style='").append(btnStyle).append("' ").append(btnAttr).append(">").append(btnText).append("</button>")
                    .append("</div></div>");
            }
            long sl = 0, sel = 0;
            for (String[] a : myApps) { if (a[4].equals("Shortlisted")) sl++; if (a[4].equals("Selected")) sel++; }

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'/><title>SmartPlacement</title>");
            html.append("<style>").append(CSS()).append("</style></head><body>");
            html.append(topbar(name, "student"));
            html.append("<div class='main'>");

            // Welcome
            html.append("<div class='welcome-card'><div class='welcome-text'>");
            html.append("<h2>Welcome back, ").append(name).append("! </h2>");
            html.append("<p>Your career journey starts here!</p></div>");
            html.append("<div class='btn-group'>");
            html.append("<a href='/myapps' class='wbtn wbtn-yellow'>My Apps (").append(myApps.size()).append(")</a>");
            html.append("<a href='/upload-resume' class='wbtn wbtn-outline'>Upload Resume</a>");
            html.append("<a href='/ai-score' class='wbtn wbtn-outline'>AI Score</a>");
            html.append("<a href='/profile' class='wbtn wbtn-outline'>My Profile</a>");
            html.append("</div></div>");

            // Stats
            html.append("<div class='cards'>");
            html.append(card("Jobs", String.valueOf(jobs.size()), "#4f46e5", "0.1s"));
            html.append(card("Applied", String.valueOf(myApps.size()), "#06b6d4", "0.2s"));
            html.append(card("Shortlisted", String.valueOf(sl), "#f59e0b", "0.3s"));
            html.append(card("Selected", String.valueOf(sel), "#10b981", "0.4s"));
            html.append("</div>");

            // Search
            html.append("<div class='search-box'>");
            html.append("<h3 style='font-size:16px;font-weight:700;color:#1a1a2e;margin-bottom:16px'>Search &amp; Filter Jobs</h3>");
            html.append("<div style='display:grid;grid-template-columns:2fr 1fr 1fr auto;gap:12px;align-items:end'>");
            html.append("<div><label class='flabel'>Search Job / Company</label>");
            html.append("<input type='text' id='searchInput' placeholder='e.g. Java, TCS...' class='finput'/></div>");
            html.append("<div><label class='flabel'>Min CGPA</label>");
            html.append("<select id='cgpaFilter' class='fselect'><option value=''>Any</option>");
            html.append("<option value='6'>6.0+</option><option value='7'>7.0+</option>");
            html.append("<option value='7.5'>7.5+</option><option value='8'>8.0+</option></select></div>");
            html.append("<div><label class='flabel'>Location</label>");
            html.append("<select id='locationFilter' class='fselect'><option value=''>All Cities</option>");
            html.append("<option value='pune'>Pune</option><option value='bangalore'>Bangalore</option>");
            html.append("<option value='hyderabad'>Hyderabad</option><option value='mumbai'>Mumbai</option>");
            html.append("<option value='chennai'>Chennai</option><option value='noida'>Noida</option></select></div>");
            html.append("<div><label class='flabel'>&nbsp;</label>");
            html.append("<button onclick='filterJobs()' class='sbtn'>Search</button></div></div>");
            html.append("<div id='rc' style='margin-top:12px;font-size:13px;font-weight:600'></div></div>");

            // Jobs
            html.append("<h2 class='stitle'>Latest Job Openings</h2>");
            html.append(jobCards);
            html.append("<div id='toast' class='toast'></div>");

            // Chatbot
            html.append("<div id='chatWidget' class='chat-widget'>");
            html.append("<div id='chatBox' class='chat-box' style='display:none'>");
            html.append("<div class='chat-header'>");
            html.append("<div style='display:flex;align-items:center;gap:10px'>");
            html.append("<div class='chat-avatar'>🤖</div>");
            html.append("<div><div style='font-weight:700;font-size:14px'>PlacementBot</div>");
            html.append("<div style='font-size:11px;opacity:0.8'>AI Career Assistant</div></div></div>");
            html.append("<button onclick='toggleChat()' style='background:none;border:none;color:white;font-size:20px;cursor:pointer'>×</button>");
            html.append("</div>");
            html.append("<div id='chatMessages' class='chat-messages'>");
            html.append("<div class='msg bot-msg'>Hi ").append(name).append("! I'm your AI career assistant. Ask me anything about placements, resume tips, or interview prep!</div>");
            html.append("</div>");
            html.append("<div class='chat-input-row'>");
            html.append("<input type='text' id='chatInput' class='chat-input' placeholder='Ask me anything...'/>");
            html.append("<button onclick='sendChat()' class='chat-send'>➤</button>");
            html.append("</div></div>");
            html.append("<button onclick='toggleChat()' class='chat-fab' id='chatFab'>🤖</button>");
            html.append("</div>");

            // Script
            html.append("<script>");
            html.append("function filterJobs(){");
            html.append("var s=document.getElementById('searchInput').value.toLowerCase().trim();");
            html.append("var c=document.getElementById('cgpaFilter').value;");
            html.append("var l=document.getElementById('locationFilter').value.toLowerCase();");
            html.append("var cards=document.querySelectorAll('.job-card');var v=0;");
            html.append("cards.forEach(function(card){");
            html.append("var t=(card.getAttribute('data-title')||'').toLowerCase();");
            html.append("var co=(card.getAttribute('data-company')||'').toLowerCase();");
            html.append("var loc=(card.getAttribute('data-location')||'').toLowerCase();");
            html.append("var cg=parseFloat(card.getAttribute('data-cgpa')||'0');");
            html.append("var ok=true;");
            html.append("if(s&&!t.includes(s)&&!co.includes(s))ok=false;");
            html.append("if(c&&cg>parseFloat(c)+0.01)ok=false;");
            html.append("if(l&&!loc.includes(l))ok=false;");
            html.append("if(ok){card.style.display='flex';v++;}else{card.style.display='none';}});");
            html.append("var rc=document.getElementById('rc');");
            html.append("if(s||c||l){rc.innerHTML=v>0?'<span style=\"color:#10b981\">Found '+v+' job(s)</span>':'<span style=\"color:#ef4444\">No jobs found</span>';}");
            html.append("else{rc.innerHTML='';}");
            html.append("}");
            html.append("document.addEventListener('DOMContentLoaded',function(){");
            html.append("var inp=document.getElementById('searchInput');");
            html.append("if(inp)inp.addEventListener('keypress',function(e){if(e.key==='Enter')filterJobs();});});");
            html.append("function applyJob(jobId,title,company,btn){");
            html.append("btn.textContent='Applying...';btn.disabled=true;btn.style.opacity='0.7';");
            html.append("fetch('/apply',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:'jobId='+jobId})");
            html.append(".then(r=>r.json()).then(d=>{");
            html.append("if(d.success){btn.textContent='Applied';btn.style.background='#10b981';btn.style.opacity='1';btn.disabled=true;showToast('Applied for '+title+' at '+company+'!');}");
            html.append("else{btn.textContent='Apply Now';btn.disabled=false;btn.style.opacity='1';showToast(d.message);}");
            html.append("}).catch(()=>{btn.textContent='Apply Now';btn.disabled=false;btn.style.opacity='1';});}");
            html.append("function showToast(msg){var t=document.getElementById('toast');t.textContent=msg;t.classList.add('show');setTimeout(()=>t.classList.remove('show'),3000);}");
            html.append("var chatOpen=false;");
            html.append("function toggleChat(){chatOpen=!chatOpen;");
            html.append("var box=document.getElementById('chatBox');var fab=document.getElementById('chatFab');");
            html.append("if(chatOpen){box.style.display='flex';fab.textContent='×';fab.style.background='#ef4444';}");
            html.append("else{box.style.display='none';fab.textContent='🤖';fab.style.background='linear-gradient(135deg,#4f46e5,#7c3aed)';}");
            html.append("}");
            html.append("function sendChat(){");
            html.append("var inp=document.getElementById('chatInput');var msg=inp.value.trim();if(!msg)return;");
            html.append("addMsg(msg,'user');inp.value='';addMsg('Thinking...','thinking');");
            html.append("fetch('/chatbot',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:'message='+encodeURIComponent(msg)})");
            html.append(".then(r=>r.json()).then(d=>{removeLast();addMsg(d.reply||'Sorry, try again!','bot');})");
            html.append(".catch(()=>{removeLast();addMsg('Error. Try again!','bot');});");
            html.append("}");
            html.append("function addMsg(text,cls){");
            html.append("var div=document.createElement('div');div.className='msg '+cls+'-msg';div.textContent=text;");
            html.append("var msgs=document.getElementById('chatMessages');msgs.appendChild(div);msgs.scrollTop=msgs.scrollHeight;");
            html.append("}");
            html.append("function removeLast(){var msgs=document.getElementById('chatMessages');if(msgs.lastChild)msgs.removeChild(msgs.lastChild);}");
            html.append("document.addEventListener('DOMContentLoaded',function(){");
            html.append("var ci=document.getElementById('chatInput');");
            html.append("if(ci)ci.addEventListener('keypress',function(e){if(e.key==='Enter')sendChat();});});");
            html.append("</script>");
            html.append("</div></body></html>");
            return html.toString();
        }

        static String buildAdminDashboard(String name) {
            UserDAO dao = new UserDAO();
            java.util.Map<String,Object> an = dao.getAnalyticsData();
            java.util.List<String[]> allApps = dao.getAllApplications();
            int ts=si(an,"totalStudents"), tr=si(an,"totalRecruiters"), tj=si(an,"totalJobs");
            int ta=si(an,"totalApplications"), tp=si(an,"totalPlaced"), tres=si(an,"totalResumes");
            java.util.Map<String,Integer> sm = (java.util.Map<String,Integer>) an.getOrDefault("statusBreakdown", new java.util.HashMap<>());
            int ap=sm.getOrDefault("Applied",0), sl=sm.getOrDefault("Shortlisted",0);
            int se=sm.getOrDefault("Selected",0), re=sm.getOrDefault("Rejected",0);
            java.util.List<String[]> cos = (java.util.List<String[]>) an.getOrDefault("topCompanies", new java.util.ArrayList<>());
            StringBuilder rows = new StringBuilder();
            if (allApps.isEmpty()) {
                rows.append("<tr><td colspan='6' style='text-align:center;padding:30px;color:#888'>No applications yet</td></tr>");
            } else {
                int i = 1;
                for (String[] app : allApps) {
                    String sc = app[4].equals("Applied") ? "#4f46e5" : app[4].equals("Shortlisted") ? "#f59e0b" : app[4].equals("Selected") ? "#10b981" : "#ef4444";
                    rows.append("<tr style='border-top:1px solid #f0f0f8'>")
                        .append("<td style='padding:14px 20px'>").append(i++).append("</td>")
                        .append("<td style='padding:14px 20px'><strong>").append(app[0]).append("</strong></td>")
                        .append("<td style='padding:14px 20px'>").append(app[1]).append("</td>")
                        .append("<td style='padding:14px 20px'>").append(app[2]).append("</td>")
                        .append("<td style='padding:14px 20px'>").append(app[3]).append("</td>")
                        .append("<td style='padding:14px 20px'><span style='background:").append(sc).append("20;color:").append(sc).append(";padding:4px 14px;border-radius:20px;font-size:12px;font-weight:700'>").append(app[4]).append("</span></td></tr>");
                }
            }
            StringBuilder cbars = new StringBuilder();
            int mx = 1;
            for (String[] c : cos) { int n = Integer.parseInt(c[1]); if (n > mx) mx = n; }
            String[] bc = {"#4f46e5","#06b6d4","#f59e0b","#10b981","#ec4899"}; int ci = 0;
            for (String[] c : cos) {
                int cnt = Integer.parseInt(c[1]); int pct = (int)((cnt * 100.0) / mx);
                String col = bc[ci % bc.length]; ci++;
                cbars.append("<div style='margin-bottom:14px'>")
                    .append("<div style='display:flex;justify-content:space-between;margin-bottom:6px'>")
                    .append("<span style='font-size:13px;font-weight:600'>").append(c[0]).append("</span>")
                    .append("<span style='font-size:13px;color:#888'>").append(cnt).append("</span></div>")
                    .append("<div style='background:#f0f0f8;border-radius:8px;height:10px'>")
                    .append("<div style='background:").append(col).append(";width:").append(pct).append("%;height:10px;border-radius:8px'></div></div></div>");
            }
            if (cbars.length() == 0) cbars.append("<p style='color:#888;text-align:center;padding:20px'>No data yet</p>");
            int pr = ts > 0 ? (int)((tp * 100.0) / ts) : 0;

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'/><title>Admin</title>");
            html.append("<style>").append(CSS()).append("</style></head><body>");
            html.append(topbar(name, "admin"));
            html.append("<div class='main'>");
            html.append("<div class='welcome-card' style='background:linear-gradient(135deg,#1a1a2e,#2d1b69)'>");
            html.append("<div class='welcome-text'><h2>Admin Control Panel</h2><p>Real-time placement analytics</p></div>");
            html.append("<div style='text-align:center'>");
            html.append("<div style='width:90px;height:90px;border-radius:50%;background:conic-gradient(#10b981 ").append(pr).append("%, rgba(255,255,255,0.1) 0%);display:flex;align-items:center;justify-content:center;margin:0 auto 8px'>");
            html.append("<div style='width:66px;height:66px;border-radius:50%;background:#1a1a2e;display:flex;align-items:center;justify-content:center;color:#10b981;font-size:18px;font-weight:800'>").append(pr).append("%</div></div>");
            html.append("<div style='color:rgba(255,255,255,0.7);font-size:13px'>Placement Rate</div></div></div>");
            html.append("<div class='cards'>");
            html.append(card("Students", ts+"", "#4f46e5", "0.1s"));
            html.append(card("Recruiters", tr+"", "#06b6d4", "0.2s"));
            html.append(card("Jobs", tj+"", "#f59e0b", "0.3s"));
            html.append(card("Applications", ta+"", "#8b5cf6", "0.4s"));
            html.append(card("Placed", tp+"", "#10b981", "0.5s"));
            html.append(card("Resumes", tres+"", "#ec4899", "0.6s"));
            html.append("</div>");
            html.append("<div style='display:grid;grid-template-columns:1fr 1fr;gap:24px;margin-bottom:32px'>");
            html.append("<div class='search-box'><div class='ct'>Application Status</div>").append(buildBreakdown(ap,sl,se,re)).append("</div>");
            html.append("<div class='search-box'><div class='ct'>Top Companies</div>").append(cbars).append("</div>");
            html.append("<div class='search-box'><div class='ct'>Overview</div>").append(buildBars(ap,sl,se,re)).append("</div>");
            html.append("<div class='search-box'><div class='ct'>Quick Stats</div><div style='display:flex;flex-direction:column;gap:12px;margin-top:8px'>");
            html.append(qs("Students",ts+"","#4f46e5")).append(qs("Applications",ta+"","#8b5cf6"));
            html.append(qs("Shortlisted",sl+"","#f59e0b")).append(qs("Selected",se+"","#10b981"));
            html.append(qs("Rejected",re+"","#ef4444")).append(qs("Resumes",tres+"","#ec4899"));
            html.append("</div></div></div>");
            html.append("<h2 class='stitle'>All Applications</h2>");
            html.append("<div class='search-box' style='padding:0;overflow:hidden'>");
            html.append("<table style='width:100%;border-collapse:collapse'>");
            html.append("<thead style='background:#f8f9ff'><tr>");
            html.append("<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>#</th>");
            html.append("<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Student</th>");
            html.append("<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Roll</th>");
            html.append("<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Job</th>");
            html.append("<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Company</th>");
            html.append("<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Status</th>");
            html.append("</tr></thead><tbody>").append(rows).append("</tbody></table></div></div></body></html>");
            return html.toString();
        }

        static int si(java.util.Map<String,Object> m, String k) {
            Object v = m.get(k); return v instanceof Integer ? (Integer) v : 0;
        }

        static String buildBreakdown(int ap, int sl, int se, int re) {
            int total = ap+sl+se+re;
            if (total == 0) return "<p style='text-align:center;color:#888;padding:40px'>No data yet</p>";
            String[][] items = {{"Applied",ap+"","#4f46e5"},{"Shortlisted",sl+"","#f59e0b"},{"Selected",se+"","#10b981"},{"Rejected",re+"","#ef4444"}};
            StringBuilder h = new StringBuilder("<div style='display:flex;flex-direction:column;gap:14px'>");
            for (String[] it : items) {
                int v = Integer.parseInt(it[1]); int p = total > 0 ? (int)((v * 100.0) / total) : 0;
                h.append("<div><div style='display:flex;justify-content:space-between;margin-bottom:6px'>")
                 .append("<span style='font-size:13px;font-weight:600'>").append(it[0]).append("</span>")
                 .append("<span style='font-size:13px;color:#888'>").append(v).append(" (").append(p).append("%)</span></div>")
                 .append("<div style='background:#f0f0f8;border-radius:8px;height:12px'>")
                 .append("<div style='background:").append(it[2]).append(";width:").append(p).append("%;height:12px;border-radius:8px'></div></div></div>");
            }
            h.append("</div><div style='display:flex;justify-content:center;gap:20px;margin-top:24px;flex-wrap:wrap'>");
            for (String[] it : items) {
                h.append("<div style='text-align:center'>")
                 .append("<div style='width:64px;height:64px;border-radius:50%;background:").append(it[2]).append("15;border:3px solid ").append(it[2]).append(";display:flex;align-items:center;justify-content:center;font-size:22px;font-weight:800;color:").append(it[2]).append(";margin:0 auto 8px'>").append(it[1]).append("</div>")
                 .append("<div style='font-size:11px;color:#888;font-weight:600'>").append(it[0]).append("</div></div>");
            }
            h.append("</div>"); return h.toString();
        }

        static String buildBars(int ap, int sl, int se, int re) {
            int max = Math.max(Math.max(ap,sl), Math.max(se,re));
            if (max == 0) return "<p style='text-align:center;color:#888;padding:40px'>No data yet</p>";
            String[][] items = {{"Applied",ap+"","#4f46e5"},{"Shortlisted",sl+"","#f59e0b"},{"Selected",se+"","#10b981"},{"Rejected",re+"","#ef4444"}};
            StringBuilder h = new StringBuilder("<div style='display:flex;align-items:flex-end;gap:16px;height:180px;padding:0 8px;margin-top:16px'>");
            for (String[] it : items) {
                int v = Integer.parseInt(it[1]); int ht = v > 0 ? Math.max((int)((v * 150.0) / max), 20) : 4;
                h.append("<div style='flex:1;display:flex;flex-direction:column;align-items:center;justify-content:flex-end;height:100%'>")
                 .append("<div style='font-size:18px;font-weight:800;color:").append(it[2]).append(";margin-bottom:6px'>").append(v).append("</div>")
                 .append("<div style='width:100%;background:").append(it[2]).append(";height:").append(ht).append("px;border-radius:8px 8px 0 0;min-height:4px'></div>")
                 .append("<div style='font-size:11px;color:#555;margin-top:8px;font-weight:600;text-align:center'>").append(it[0]).append("</div></div>");
            }
            h.append("</div>"); return h.toString();
        }

        static String qs(String label, String val, String color) {
            return "<div style='display:flex;justify-content:space-between;align-items:center;padding:12px 16px;background:#f8f9ff;border-radius:10px;border-left:4px solid " + color + "'>"
                + "<span style='font-size:14px;color:#444'>" + label + "</span>"
                + "<span style='font-size:20px;font-weight:800;color:" + color + "'>" + val + "</span></div>";
        }

        static String buildRecruiterDashboard(String name) {
            UserDAO dao = new UserDAO();
            java.util.List<String[]> jobs = dao.getAllJobs();
            StringBuilder jr = new StringBuilder(); int i = 1;
            for (String[] job : jobs) {
                jr.append("<tr style='border-top:1px solid #f0f0f8'>")
                  .append("<td style='padding:14px 20px'>").append(i++).append("</td>")
                  .append("<td style='padding:14px 20px'><strong>").append(job[1]).append("</strong></td>")
                  .append("<td style='padding:14px 20px'>").append(job[2]).append("</td>")
                  .append("<td style='padding:14px 20px'>").append(job[3]).append("</td>")
                  .append("<td style='padding:14px 20px'>Rs.").append(job[4]).append(" LPA</td>")
                  .append("<td style='padding:14px 20px'>").append(job[5]).append("</td></tr>");
            }
            return "<!DOCTYPE html><html><head><meta charset='UTF-8'/><title>Recruiter</title><style>" + CSS() + "</style></head><body>"
                + topbar(name, "recruiter") + "<div class='main'>"
                + "<div class='welcome-card' style='background:linear-gradient(135deg,#064e3b,#065f46)'>"
                + "<div class='welcome-text'><h2>Welcome, " + name + "!</h2><p>Manage jobs and find top talent.</p></div></div>"
                + "<div class='cards'>" + card("Jobs", jobs.size()+"", "#4f46e5", "0.1s") + card("Applicants", "0", "#06b6d4", "0.2s") + card("Shortlisted", "0", "#f59e0b", "0.3s") + card("Selected", "0", "#10b981", "0.4s") + "</div>"
                + "<h2 class='stitle'>Job Postings</h2>"
                + "<div class='search-box' style='padding:0;overflow:hidden'><table style='width:100%;border-collapse:collapse'>"
                + "<thead style='background:#f8f9ff'><tr>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>#</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Title</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Company</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Location</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Salary</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>CGPA</th>"
                + "</tr></thead><tbody>" + jr + "</tbody></table></div></div></body></html>";
        }

        static String topbar(String name, String role) {
            String grad = role.equals("admin") ? "linear-gradient(135deg,#1a1a2e,#16213e)"
                        : role.equals("recruiter") ? "linear-gradient(135deg,#064e3b,#065f46)"
                        : "linear-gradient(135deg,#312e81,#4f46e5)";
            return "<div class='topbar' style='background:" + grad + "'>"
                + "<div style='display:flex;align-items:center;gap:12px'>"
                + "<span class='logo'>SmartPlacement</span>"
                + "<span class='rbadge'>" + role.toUpperCase() + "</span></div>"
                + "<div style='display:flex;align-items:center;gap:12px'>"
                + "<span class='uname'>" + name + "</span>"
                + "<a href='/logout' class='lbtn'>Logout</a></div></div>";
        }

        static String card(String label, String val, String color, String delay) {
            return "<div class='card' style='border-top:4px solid " + color + ";animation-delay:" + delay + "'>"
                + "<div class='card-number' style='color:" + color + "'>" + val + "</div>"
                + "<div class='card-label'>" + label + "</div></div>";
        }

        static String CSS() {
            return "*{margin:0;padding:0;box-sizing:border-box;}"
                + "body{font-family:'Segoe UI',sans-serif;background:#f0f4ff;color:#1a1a2e;}"
                + "@keyframes fadeInUp{from{opacity:0;transform:translateY(24px)}to{opacity:1;transform:translateY(0)}}"
                + "@keyframes float{0%,100%{transform:translateY(0)}50%{transform:translateY(-6px)}}"
                + "@keyframes chatPulse{0%,100%{box-shadow:0 8px 30px rgba(79,70,229,0.5)}50%{box-shadow:0 8px 40px rgba(79,70,229,0.8)}}"
                + ".topbar{display:flex;justify-content:space-between;align-items:center;padding:16px 40px;"
                + "position:sticky;top:0;z-index:100;box-shadow:0 4px 20px rgba(0,0,0,0.2);}"
                + ".logo{color:white;font-size:20px;font-weight:800;}"
                + ".rbadge{background:rgba(255,255,255,0.2);color:white;padding:4px 12px;border-radius:20px;font-size:11px;font-weight:700;letter-spacing:1px;}"
                + ".uname{color:rgba(255,255,255,0.9);font-size:14px;}"
                + ".lbtn{color:white;background:rgba(255,255,255,0.15);padding:8px 20px;border-radius:20px;"
                + "text-decoration:none;font-size:13px;font-weight:600;border:1px solid rgba(255,255,255,0.3);transition:all 0.2s;}"
                + ".lbtn:hover{background:rgba(255,255,255,0.25);}"
                + ".main{padding:32px 40px;max-width:1200px;margin:0 auto;}"
                + ".welcome-card{background:linear-gradient(135deg,#4f46e5,#7c3aed);border-radius:24px;"
                + "padding:32px 40px;margin-bottom:28px;box-shadow:0 20px 60px rgba(79,70,229,0.35);"
                + "animation:fadeInUp 0.6s ease both;}"
                + ".welcome-text{margin-bottom:20px;}"
                + ".welcome-text h2{color:white;font-size:26px;font-weight:800;margin-bottom:8px;}"
                + ".welcome-text p{color:rgba(255,255,255,0.8);font-size:15px;}"
                + ".btn-group{display:flex;gap:10px;flex-wrap:wrap;}"
                + ".wbtn{padding:11px 22px;border-radius:12px;text-decoration:none;font-weight:700;"
                + "font-size:14px;white-space:nowrap;display:inline-block;transition:all 0.2s;}"
                + ".wbtn:hover{transform:translateY(-2px);box-shadow:0 8px 20px rgba(0,0,0,0.15);}"
                + ".wbtn-yellow{background:#ffd700;color:#1a1a2e;}"
                + ".wbtn-outline{background:rgba(255,255,255,0.15);color:white;border:2px solid rgba(255,255,255,0.3);}"
                + ".cards{display:grid;grid-template-columns:repeat(4,1fr);gap:20px;margin-bottom:28px;}"
                + ".card{background:white;border-radius:20px;padding:28px 20px;text-align:center;"
                + "box-shadow:0 4px 24px rgba(0,0,0,0.06);"
                + "transition:all 0.3s cubic-bezier(0.34,1.56,0.64,1);animation:fadeInUp 0.5s ease both;}"
                + ".card:hover{transform:translateY(-8px) scale(1.02);box-shadow:0 16px 40px rgba(0,0,0,0.12);}"
                + ".card-number{font-size:38px;font-weight:800;margin-bottom:6px;line-height:1;}"
                + ".card-label{color:#888;font-size:13px;font-weight:500;}"
                + ".stitle{font-size:20px;font-weight:700;margin-bottom:16px;color:#1a1a2e;animation:fadeInUp 0.5s 0.4s ease both;}"
                + ".search-box{background:white;border-radius:20px;padding:24px 28px;"
                + "box-shadow:0 4px 24px rgba(0,0,0,0.06);margin-bottom:20px;animation:fadeInUp 0.5s 0.3s ease both;}"
                + ".ct{font-size:16px;font-weight:700;color:#1a1a2e;margin-bottom:20px;}"
                + ".flabel{font-size:12px;font-weight:600;color:#666;display:block;margin-bottom:6px;}"
                + ".finput{width:100%;padding:12px 16px;border:2px solid #e8e8f0;border-radius:12px;"
                + "font-size:14px;outline:none;transition:border-color 0.2s;box-sizing:border-box;}"
                + ".finput:focus{border-color:#4f46e5;box-shadow:0 0 0 4px rgba(79,70,229,0.1);}"
                + ".fselect{width:100%;padding:12px 16px;border:2px solid #e8e8f0;border-radius:12px;"
                + "font-size:14px;outline:none;background:white;box-sizing:border-box;cursor:pointer;}"
                + ".fselect:focus{border-color:#4f46e5;}"
                + ".sbtn{width:100%;padding:12px 20px;background:linear-gradient(135deg,#4f46e5,#7c3aed);"
                + "color:white;border:none;border-radius:12px;font-size:15px;font-weight:700;"
                + "cursor:pointer;transition:all 0.2s;}"
                + ".sbtn:hover{transform:translateY(-2px);box-shadow:0 8px 20px rgba(79,70,229,0.4);}"
                + ".job-card{background:white;border-radius:18px;padding:20px 24px;margin-bottom:14px;"
                + "display:flex;justify-content:space-between;align-items:center;"
                + "box-shadow:0 4px 20px rgba(0,0,0,0.05);"
                + "transition:all 0.3s cubic-bezier(0.34,1.56,0.64,1);animation:fadeInUp 0.5s ease both;"
                + "border-left:4px solid transparent;}"
                + ".job-card:hover{transform:translateX(6px) translateY(-2px);"
                + "box-shadow:0 12px 40px rgba(0,0,0,0.1);border-left-color:#4f46e5;}"
                + ".job-left{display:flex;align-items:center;gap:16px;}"
                + ".job-icon{width:52px;height:52px;border-radius:14px;display:flex;"
                + "align-items:center;justify-content:center;font-size:22px;font-weight:800;}"
                + ".job-info h3{font-size:16px;font-weight:700;margin-bottom:4px;}"
                + ".job-info p{font-size:13px;color:#888;}"
                + ".skills-text{font-size:12px;color:#aaa;margin-top:4px;}"
                + ".job-right{display:flex;align-items:center;gap:12px;flex-shrink:0;}"
                + ".badge{padding:6px 16px;border-radius:20px;font-size:12px;font-weight:600;white-space:nowrap;}"
                + ".apply-btn{color:white;border:none;padding:10px 24px;border-radius:12px;"
                + "font-size:13px;font-weight:700;white-space:nowrap;transition:all 0.2s;}"
                + ".apply-btn:hover:not(:disabled){transform:translateY(-2px);box-shadow:0 6px 20px rgba(0,0,0,0.2);}"
                + ".toast{position:fixed;bottom:30px;left:50%;transform:translateX(-50%) translateY(20px);"
                + "background:#1a1a2e;color:white;padding:14px 28px;border-radius:14px;"
                + "font-size:14px;font-weight:600;box-shadow:0 8px 30px rgba(0,0,0,0.3);"
                + "opacity:0;transition:all 0.3s;pointer-events:none;z-index:998;}"
                + ".toast.show{opacity:1;transform:translateX(-50%) translateY(0);}"
                // Chatbot CSS
                + ".chat-widget{position:fixed;bottom:30px;right:30px;z-index:1000;}"
                + ".chat-fab{width:62px;height:62px;border-radius:50%;border:none;cursor:pointer;"
                + "background:linear-gradient(135deg,#4f46e5,#7c3aed);font-size:28px;"
                + "animation:chatPulse 2s ease-in-out infinite;transition:all 0.3s;}"
                + ".chat-fab:hover{transform:scale(1.1);}"
                + ".chat-box{position:absolute;bottom:78px;right:0;width:360px;"
                + "background:white;border-radius:20px;box-shadow:0 20px 60px rgba(0,0,0,0.2);"
                + "flex-direction:column;overflow:hidden;animation:fadeInUp 0.3s ease;}"
                + ".chat-header{background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:16px 20px;"
                + "display:flex;justify-content:space-between;align-items:center;}"
                + ".chat-avatar{width:40px;height:40px;border-radius:50%;"
                + "background:rgba(255,255,255,0.2);display:flex;align-items:center;"
                + "justify-content:center;font-size:20px;animation:float 2s ease-in-out infinite;}"
                + ".chat-messages{height:300px;overflow-y:auto;padding:16px;"
                + "display:flex;flex-direction:column;gap:10px;background:#f8f9ff;}"
                + ".msg{padding:12px 16px;border-radius:16px;font-size:14px;line-height:1.5;"
                + "max-width:85%;word-wrap:break-word;animation:fadeInUp 0.2s ease;}"
                + ".bot-msg{background:white;color:#1a1a2e;align-self:flex-start;"
                + "border-radius:4px 16px 16px 16px;box-shadow:0 2px 8px rgba(0,0,0,0.06);}"
                + ".user-msg{background:linear-gradient(135deg,#4f46e5,#7c3aed);color:white;"
                + "align-self:flex-end;border-radius:16px 4px 16px 16px;}"
                + ".thinking-msg{background:#e8e8f0;color:#888;align-self:flex-start;border-radius:4px 16px 16px 16px;}"
                + ".chat-input-row{display:flex;gap:8px;padding:12px 16px;"
                + "background:white;border-top:1px solid #f0f0f8;}"
                + ".chat-input{flex:1;padding:10px 16px;border:2px solid #e8e8f0;border-radius:12px;"
                + "font-size:14px;outline:none;font-family:inherit;transition:border-color 0.2s;}"
                + ".chat-input:focus{border-color:#4f46e5;}"
                + ".chat-send{background:linear-gradient(135deg,#4f46e5,#7c3aed);color:white;"
                + "border:none;padding:10px 16px;border-radius:12px;cursor:pointer;font-size:16px;"
                + "transition:all 0.2s;}"
                + ".chat-send:hover{transform:scale(1.05);}";
        }
    }

    // ══════════════════════════════════════════
    //  APPLY HANDLER
    // ══════════════════════════════════════════
    static class ApplyHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            if (!ex.getRequestMethod().equals("POST")) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Invalid\"}"); return; }
            String cookie = ex.getRequestHeaders().getFirst("Cookie");
            String[] user = getUserFromCookie(cookie);
            if (user == null) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Please login!\"}"); return; }
            if (!user[1].equals("student")) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Only students can apply!\"}"); return; }
            String body = new String(ex.getRequestBody().readAllBytes());
            Map<String, String> params = parseForm(body);
            String jobIdStr = params.getOrDefault("jobId", "");
            if (jobIdStr.isEmpty()) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Invalid job!\"}"); return; }
            String sid = getCookieSid(cookie); Object[] data = sessions.get(sid);
            int userId = data != null ? (int) data[2] : -1;
            int jobId = Integer.parseInt(jobIdStr);
            UserDAO dao = new UserDAO(); String result = dao.applyForJob(userId, user[0], jobId);
            if (result.equals("SUCCESS")) {
                final String fName=user[0], fTitle=dao.getJobTitle(jobId), fCompany=dao.getJobCompany(jobId), fEmail=dao.getUserEmail(userId);
                new Thread(() -> { EmailService.sendApplicationConfirmation(fEmail, fName, fTitle, fCompany); }).start();
                sendJsonResp(ex, "{\"success\":true,\"message\":\"Applied successfully!\"}");
            } else if (result.equals("ALREADY_APPLIED")) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Already applied!\"}");
            } else if (result.equals("NO_PROFILE"))     { sendJsonResp(ex, "{\"success\":false,\"message\":\"Complete your profile first!\"}");
            } else                                       { sendJsonResp(ex, "{\"success\":false,\"message\":\"Something went wrong!\"}"); }
        }
    }

    // ══════════════════════════════════════════
    //  MY APPLICATIONS HANDLER
    // ══════════════════════════════════════════
    static class MyApplicationsHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie");
            String[] user = getUserFromCookie(cookie);
            if (user == null) { redirect(ex, "/index.html"); return; }
            String sid = getCookieSid(cookie); Object[] data = sessions.get(sid);
            int userId = data != null ? (int) data[2] : -1;
            UserDAO dao = new UserDAO(); java.util.List<String[]> apps = dao.getMyApplications(userId);
            StringBuilder rows = new StringBuilder();
            if (apps.isEmpty()) {
                rows.append("<tr><td colspan='6' style='text-align:center;padding:40px;color:#888'>No applications yet! <a href='/dashboard' style='color:#4f46e5;font-weight:700'>Browse Jobs</a></td></tr>");
            } else {
                int i = 1;
                for (String[] app : apps) {
                    String sc = app[4].equals("Applied") ? "#4f46e5" : app[4].equals("Shortlisted") ? "#f59e0b" : app[4].equals("Selected") ? "#10b981" : "#ef4444";
                    rows.append("<tr style='border-top:1px solid #f0f0f8'>")
                        .append("<td style='padding:14px 20px'>").append(i++).append("</td>")
                        .append("<td style='padding:14px 20px'><strong>").append(app[0]).append("</strong></td>")
                        .append("<td style='padding:14px 20px'>").append(app[1]).append("</td>")
                        .append("<td style='padding:14px 20px'>").append(app[2]).append("</td>")
                        .append("<td style='padding:14px 20px'>Rs.").append(app[3]).append(" LPA</td>")
                        .append("<td style='padding:14px 20px'><span style='background:").append(sc).append("20;color:").append(sc).append(";padding:4px 14px;border-radius:20px;font-size:12px;font-weight:700'>").append(app[4]).append("</span></td></tr>");
                }
            }
            long sl=0,se=0,re=0;
            for (String[] a : apps) { if(a[4].equals("Shortlisted"))sl++; if(a[4].equals("Selected"))se++; if(a[4].equals("Rejected"))re++; }
            String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'/><title>My Applications</title>"
                + "<style>" + DashboardHandler.CSS() + "</style></head><body>"
                + "<div class='topbar' style='background:linear-gradient(135deg,#312e81,#4f46e5)'>"
                + "<span class='logo'>My Applications</span>"
                + "<div><a href='/dashboard' class='lbtn' style='margin-right:8px'>Dashboard</a><a href='/logout' class='lbtn'>Logout</a></div></div>"
                + "<div class='main'>"
                + "<div class='cards'>"
                + DashboardHandler.card("Total", apps.size()+"", "#4f46e5", "0.1s")
                + DashboardHandler.card("Shortlisted", sl+"", "#f59e0b", "0.2s")
                + DashboardHandler.card("Selected", se+"", "#10b981", "0.3s")
                + DashboardHandler.card("Rejected", re+"", "#ef4444", "0.4s")
                + "</div>"
                + "<h2 class='stitle'>All Applications</h2>"
                + "<div class='search-box' style='padding:0;overflow:hidden'><table style='width:100%;border-collapse:collapse'>"
                + "<thead style='background:#f8f9ff'><tr>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>#</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Job</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Company</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Location</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Salary</th>"
                + "<th style='padding:14px 20px;text-align:left;font-size:12px;font-weight:700;color:#666;text-transform:uppercase'>Status</th>"
                + "</tr></thead><tbody>" + rows + "</tbody></table></div></div></body></html>";
            sendHtml(ex, html);
        }
    }

    // ══════════════════════════════════════════
    //  AI SCORE HANDLER
    // ══════════════════════════════════════════
    static class AIScoreHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie");
            String[] user = getUserFromCookie(cookie);
            if (user == null) { redirect(ex, "/index.html"); return; }
            if (ex.getRequestMethod().equals("GET")) { serveHtmlFile(ex, "./ai-score.html"); return; }
            String body = new String(ex.getRequestBody().readAllBytes());
            Map<String, String> params = parseForm(body);
            String resumeText = params.getOrDefault("resumeText", "");
            if (resumeText.trim().isEmpty()) { sendJsonResp(ex, "{\"success\":false,\"message\":\"No resume text!\"}"); return; }
            System.out.println("Scoring for: " + user[0]);
            String aiResp = AIService.scoreResume(resumeText);
            sendJsonResp(ex, parseAIResponse(aiResp));
        }

        static String parseAIResponse(String response) {
            int score=50; String level="Average", summary="Resume analyzed", tip1="Add achievements", tip2="Add skills", tip3="Add summary", skills="Java Python", missing="Summary Certifications";
            try {
                response = response.trim();
                while (response.startsWith("\\n") || response.startsWith("\n"))
                    response = response.replaceFirst("^\\\\n", "").replaceFirst("^\n", "").trim();
                for (String line : response.split("\n")) {
                    line = line.trim().replace("\\n", "").trim();
                    if (line.isEmpty()) continue;
                    if (line.startsWith("SCORE:"))        { try { String n=line.replace("SCORE:","").trim().replaceAll("[^0-9]",""); if(!n.isEmpty()) score=Integer.parseInt(n); } catch (Exception e) {} }
                    else if (line.startsWith("LEVEL:"))        level   = line.replace("LEVEL:","").trim();
                    else if (line.startsWith("SUMMARY:"))      summary = line.replace("SUMMARY:","").trim();
                    else if (line.startsWith("TIP1:"))         tip1    = line.replace("TIP1:","").trim();
                    else if (line.startsWith("TIP2:"))         tip2    = line.replace("TIP2:","").trim();
                    else if (line.startsWith("TIP3:"))         tip3    = line.replace("TIP3:","").trim();
                    else if (line.startsWith("SKILLS_FOUND:")) skills  = line.replace("SKILLS_FOUND:","").trim();
                    else if (line.startsWith("MISSING:"))      missing = line.replace("MISSING:","").trim();
                }
            } catch (Exception e) { System.out.println("parse error: " + e.getMessage()); }
            StringBuilder sArr = new StringBuilder("[");
            for (String s : skills.split(",")) { String sk=safe(s); if(!sk.isEmpty()) sArr.append("\"").append(sk).append("\","); }
            if (sArr.length()>1) sArr.deleteCharAt(sArr.length()-1); sArr.append("]");
            StringBuilder mArr = new StringBuilder("[");
            for (String m : missing.split(",")) { String mi=safe(m); if(!mi.isEmpty()) mArr.append("\"").append(mi).append("\","); }
            if (mArr.length()>1) mArr.deleteCharAt(mArr.length()-1); mArr.append("]");
            return "{\"success\":true,\"score\":" + score + ",\"level\":\"" + esc(level) + "\",\"summary\":\"" + esc(summary)
                + "\",\"tips\":[\"" + esc(tip1) + "\",\"" + esc(tip2) + "\",\"" + esc(tip3) + "\"]"
                + ",\"skillsFound\":" + sArr + ",\"missing\":" + mArr + "}";
        }

        static String safe(String s) {
            if (s == null) return "";
            StringBuilder sb = new StringBuilder();
            for (char c : s.trim().toCharArray()) { if (c != '"' && c != '\\' && c >= 32) sb.append(c); }
            return sb.toString().trim();
        }

        static String esc(String s) {
            if (s == null) return "";
            StringBuilder sb = new StringBuilder();
            for (char c : s.toCharArray()) {
                switch (c) {
                    case '"':  sb.append("\\\""); break; case '\\': sb.append("\\\\"); break;
                    case '\n': sb.append("\\n");  break; case '\r': sb.append("\\r");  break;
                    case '\t': sb.append("\\t");  break;
                    default:   if (c >= 32 && c < 127) sb.append(c); else sb.append(' ');
                }
            }
            return sb.toString();
        }
    }

    // ══════════════════════════════════════════
    //  UPLOAD RESUME HANDLER
    // ══════════════════════════════════════════
    static class UploadResumeHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie");
            String[] user = getUserFromCookie(cookie);
            if (user == null) { redirect(ex, "/index.html"); return; }
            if (ex.getRequestMethod().equals("GET")) { serveHtmlFile(ex, "./upload-resume.html"); return; }
            try {
                String ct = ex.getRequestHeaders().getFirst("Content-Type");
                if (ct == null || !ct.contains("multipart/form-data")) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Invalid!\"}"); return; }
                byte[] body = ex.getRequestBody().readAllBytes(); String bs = new String(body, "UTF-8");
                String fn = "resume_" + System.currentTimeMillis() + ".pdf";
                if (bs.contains("filename=\"")) { int s=bs.indexOf("filename=\"")+10, e=bs.indexOf("\"",s); if(e>s){String o=bs.substring(s,e);if(!o.isEmpty())fn=o;} }
                fn = fn.replaceAll("[^a-zA-Z0-9._-]", "_"); String un = System.currentTimeMillis() + "_" + fn;
                byte[] crlf = "\r\n\r\n".getBytes("UTF-8"); int ds = -1;
                for (int i=0; i<body.length-3; i++) { if(body[i]==crlf[0]&&body[i+1]==crlf[1]&&body[i+2]==crlf[2]&&body[i+3]==crlf[3]){ds=i+4;break;} }
                if (ds == -1) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Parse error!\"}"); return; }
                String boundary = ct.split("boundary=")[1].trim(); byte[] bb = ("\r\n--"+boundary).getBytes("UTF-8"); int de = body.length-bb.length;
                for (int i=ds; i<body.length-bb.length; i++) { boolean m=true; for(int j=0;j<bb.length;j++){if(body[i+j]!=bb[j]){m=false;break;}} if(m){de=i;break;} }
                byte[] fb = new byte[de-ds]; System.arraycopy(body, ds, fb, 0, fb.length);
                File dir = new File("./uploads/resumes"); if (!dir.exists()) dir.mkdirs();
                String fp = "uploads/resumes/" + un;
                try (FileOutputStream fos = new FileOutputStream("./"+fp)) { fos.write(fb); }
                String fs = fmt(fb.length); System.out.println("File saved: " + fp + " (" + fs + ")");
                String sid = getCookieSid(cookie); Object[] data = sessions.get(sid); int uid = data != null ? (int) data[2] : -1;
                UserDAO dao = new UserDAO(); boolean ok = dao.saveResume(uid, un, fp, fs);
                sendJsonResp(ex, ok ? "{\"success\":true,\"message\":\"Resume uploaded!\"}" : "{\"success\":false,\"message\":\"Complete your profile first!\"}");
            } catch (Exception e) { System.out.println("Upload error: "+e.getMessage()); sendJsonResp(ex, "{\"success\":false,\"message\":\"Upload failed!\"}"); }
        }
        static String fmt(long b) { if(b<1024) return b+" B"; if(b<1024*1024) return String.format("%.1f KB",b/1024.0); return String.format("%.1f MB",b/(1024.0*1024)); }
    }

    // ══════════════════════════════════════════
    //  MY RESUMES HANDLER
    // ══════════════════════════════════════════
    static class MyResumesHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie");
            String[] user = getUserFromCookie(cookie);
            if (user == null) { sendJsonResp(ex, "{\"resumes\":[]}"); return; }
            String sid = getCookieSid(cookie); Object[] data = sessions.get(sid); int uid = data != null ? (int) data[2] : -1;
            UserDAO dao = new UserDAO(); java.util.List<String[]> resumes = dao.getMyResumes(uid);
            StringBuilder json = new StringBuilder("{\"resumes\":[");
            for (int i=0; i<resumes.size(); i++) {
                String[] r = resumes.get(i); if (i>0) json.append(",");
                json.append("{\"fileName\":\"").append(r[0]).append("\",\"filePath\":\"").append(r[1]).append("\",\"fileSize\":\"").append(r[2]).append("\",\"uploadedAt\":\"").append(r[3]).append("\"}");
            }
            json.append("]}"); sendJsonResp(ex, json.toString());
        }
    }

    static class ViewResumeHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie"); String[] user = getUserFromCookie(cookie);
            if (user == null) { redirect(ex, "/index.html"); return; }
            String q = ex.getRequestURI().getQuery(); String fp = "";
            if (q != null && q.contains("file=")) fp = URLDecoder.decode(q.split("file=")[1], "UTF-8");
            if (!fp.startsWith("uploads/resumes/")) { String m="Access denied!"; ex.sendResponseHeaders(403,m.length()); ex.getResponseBody().write(m.getBytes()); ex.getResponseBody().close(); return; }
            File file = new File("./" + fp);
            if (!file.exists()) { String m="Not found!"; ex.sendResponseHeaders(404,m.length()); ex.getResponseBody().write(m.getBytes()); ex.getResponseBody().close(); return; }
            byte[] bytes = Files.readAllBytes(file.toPath());
            ex.getResponseHeaders().set("Content-Type", "application/pdf");
            ex.getResponseHeaders().set("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");
            ex.sendResponseHeaders(200, bytes.length); ex.getResponseBody().write(bytes); ex.getResponseBody().close();
        }
    }

    static class ProfileHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie"); String[] user = getUserFromCookie(cookie);
            if (user == null) { redirect(ex, "/index.html"); return; }
            serveHtmlFile(ex, "./profile.html");
        }
    }

    static class GetProfileHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie"); String[] user = getUserFromCookie(cookie);
            if (user == null) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Not logged in\"}"); return; }
            String sid = getCookieSid(cookie); Object[] data = sessions.get(sid); int userId = data != null ? (int) data[2] : -1;
            UserDAO dao = new UserDAO(); String[] p = dao.getStudentProfile(userId);
            if (p == null) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Profile not found\"}"); return; }
            String json = "{\"success\":true,\"profile\":{"
                + "\"name\":\""     + sj(p[0]) + "\","
                + "\"email\":\""    + sj(p[1]) + "\","
                + "\"rollNo\":\""   + sj(p[2]) + "\","
                + "\"branch\":\""   + sj(p[3]) + "\","
                + "\"cgpa\":\""     + sj(p[4]) + "\","
                + "\"phone\":\""    + sj(p[5]) + "\","
                + "\"skills\":\""   + sj(p[6]) + "\","
                + "\"linkedin\":\"" + sj(p[7]) + "\","
                + "\"github\":\""   + sj(p[8]) + "\"}}";
            sendJsonResp(ex, json);
        }
        static String sj(String s) {
            if (s == null) return "";
            return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
        }
    }

    static class UpdateProfileHandler implements HttpHandler {
        @Override public void handle(HttpExchange ex) throws IOException {
            String cookie = ex.getRequestHeaders().getFirst("Cookie"); String[] user = getUserFromCookie(cookie);
            if (user == null) { sendJsonResp(ex, "{\"success\":false,\"message\":\"Not logged in\"}"); return; }
            String sid = getCookieSid(cookie); Object[] data = sessions.get(sid); int userId = data != null ? (int) data[2] : -1;
            String body = new String(ex.getRequestBody().readAllBytes()); Map<String, String> params = parseForm(body);
            String rollNo   = params.getOrDefault("rollNo",   "").trim();
            String branch   = params.getOrDefault("branch",   "").trim();
            String cgpa     = params.getOrDefault("cgpa",     "0").trim();
            String phone    = params.getOrDefault("phone",    "").trim();
            String skills   = params.getOrDefault("skills",   "").trim();
            String linkedin = params.getOrDefault("linkedin", "").trim();
            String github   = params.getOrDefault("github",   "").trim();
            if (cgpa.isEmpty()) cgpa = "0";
            UserDAO dao = new UserDAO(); boolean ok = dao.updateStudentProfile(userId, rollNo, branch, cgpa, phone, skills, linkedin, github);
            sendJsonResp(ex, ok ? "{\"success\":true,\"message\":\"Profile updated!\"}" : "{\"success\":false,\"message\":\"Update failed!\"}");
        }
    }
}