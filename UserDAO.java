import java.sql.*;
 
public class UserDAO {
 
    private static final String URL;
    private static final String USER;
    private static final String PASS;

    static {
        java.util.Properties props = new java.util.Properties();
        try {
            props.load(new java.io.FileInputStream("config.properties"));
            URL  = props.getProperty("db.url");
            USER = props.getProperty("db.user");
            PASS = props.getProperty("db.password");
            System.out.println("✅ Database config loaded!");
        } catch (Exception e) {
            throw new RuntimeException("❌ config.properties not found! Copy config.example.properties to config.properties and fill in your details.");
        }
    }
 
    private Connection connect() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection con = DriverManager.getConnection(URL, USER, PASS);
        System.out.println("✅ Database connected!");
        return con;
    }
 
    // ── LOGIN ──
    public String[] login(String email, String password, String role) {
        System.out.println("======================");
        System.out.println("Email    : [" + email + "]");
        System.out.println("Password : [" + password + "]");
        System.out.println("Role     : [" + role + "]");
        System.out.println("======================");
        try {
            Connection con = connect();
            PreparedStatement ps = con.prepareStatement("SELECT * FROM users WHERE email = ?");
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                System.out.println("✅ Email found in database!");
                String dbPassword = rs.getString("password");
                String dbRole     = rs.getString("role");
                System.out.println("DB role     : [" + dbRole + "]");
                System.out.println("Form role   : [" + role + "]");
 
                boolean passMatch;
                if (PasswordUtil.isHashed(dbPassword)) {
                    passMatch = PasswordUtil.verify(password, dbPassword);
                    System.out.println("BCrypt match: " + passMatch);
                } else {
                    passMatch = dbPassword.equals(password);
                    System.out.println("Plain match: " + passMatch);
                }
 
                boolean roleMatch = dbRole.equals(role);
                System.out.println("Role match? " + roleMatch);
 
                if (passMatch && roleMatch) {
                    String name   = rs.getString("name");
                    String userId = String.valueOf(rs.getInt("id"));
                    rs.close(); ps.close(); con.close();
                    System.out.println("✅ LOGIN SUCCESS for: " + name);
                    return new String[]{ name, dbRole, userId };
                } else {
                    System.out.println("❌ Password or role did not match!");
                }
            } else {
                System.out.println("❌ Email NOT found in database!");
            }
            rs.close(); ps.close(); con.close();
        } catch (Exception e) {
            System.out.println("❌ EXCEPTION: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }
 
    // ── REGISTER ──
    public boolean register(String name, String email, String password, String role) {
        try {
            Connection con = connect();
 
            // Check email exists
            PreparedStatement chk = con.prepareStatement("SELECT id FROM users WHERE email = ?");
            chk.setString(1, email);
            ResultSet rs = chk.executeQuery();
            if (rs.next()) {
                System.out.println("❌ Email already exists: " + email);
                rs.close(); chk.close(); con.close();
                return false;
            }
            rs.close(); chk.close();
 
            // Hash password
            String hashed = PasswordUtil.hash(password);
 
            // Insert user
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO users (name, email, password, role) VALUES (?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, hashed);
            ps.setString(4, role);
            int rows = ps.executeUpdate();
 
            if (rows > 0) {
                ResultSet keys = ps.getGeneratedKeys();
                if (keys.next()) {
                    int userId = keys.getInt(1);
                    System.out.println("✅ User registered with id: " + userId);
 
                    if (role.equals("student")) {
                        PreparedStatement sp = con.prepareStatement(
                            "INSERT INTO students (user_id, roll_no, branch, cgpa, phone, skills) VALUES (?,?,?,?,?,?)");
                        sp.setInt(1, userId);
                        sp.setString(2, "CS" + String.format("%03d", userId));
                        sp.setString(3, "Computer Science");
                        sp.setDouble(4, 8.0);
                        sp.setString(5, "0000000000");
                        sp.setString(6, "Java, Python, SQL");
                        sp.executeUpdate();
                        sp.close();
                        System.out.println("✅ Student profile auto-created!");
                    }
 
                    if (role.equals("recruiter")) {
                        try {
                            PreparedStatement rp = con.prepareStatement(
                                "INSERT INTO recruiters (user_id, company_name, industry, website) VALUES (?,?,?,?)");
                            rp.setInt(1, userId);
                            rp.setString(2, name + " Company");
                            rp.setString(3, "IT Services");
                            rp.setString(4, "www.company.com");
                            rp.executeUpdate();
                            rp.close();
                            System.out.println("✅ Recruiter profile auto-created!");
                        } catch (Exception e2) {
                            System.out.println("⚠ Recruiter table not found (optional): " + e2.getMessage());
                        }
                    }
                }
                keys.close();
 
                // Send welcome email in background
                final String finalEmail = email;
                final String finalName  = name;
                new Thread(() -> {
                    EmailService.sendWelcomeEmail(finalEmail, finalName);
                }).start();
            }
 
            ps.close(); con.close();
            return rows > 0;
 
        } catch (Exception e) {
            System.out.println("❌ Register error: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
 
    // ── GET ALL JOBS ──
    public java.util.List<String[]> getAllJobs() {
        java.util.List<String[]> jobs = new java.util.ArrayList<>();
        String sql = "SELECT id, title, company, location, "
                   + "CAST(salary_lpa AS CHAR) as salary, "
                   + "CAST(min_cgpa AS CHAR) as min_cgpa, "
                   + "skills_req FROM jobs ORDER BY posted_at DESC";
        try {
            Connection con = connect();
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                jobs.add(new String[]{
                    rs.getString("id"),
                    rs.getString("title"),
                    rs.getString("company"),
                    rs.getString("location"),
                    rs.getString("salary"),
                    rs.getString("min_cgpa"),
                    rs.getString("skills_req")
                });
            }
            rs.close(); ps.close(); con.close();
            System.out.println("✅ Loaded " + jobs.size() + " jobs from database");
        } catch (Exception e) {
            System.out.println("❌ getAllJobs error: " + e.getMessage());
        }
        return jobs;
    }
 
    // ── APPLY FOR JOB ──
    public String applyForJob(int userId, String userName, int jobId) {
        try {
            Connection con = connect();
 
            // Get student record
            PreparedStatement ps1 = con.prepareStatement(
                "SELECT id, roll_no FROM students WHERE user_id = ?");
            ps1.setInt(1, userId);
            ResultSet rs1 = ps1.executeQuery();
 
            int    studentId = -1;
            String rollNo    = "";
            if (rs1.next()) {
                studentId = rs1.getInt("id");
                rollNo    = rs1.getString("roll_no");
            } else {
                con.close();
                System.out.println("❌ No student profile for userId: " + userId);
                return "NO_PROFILE";
            }
            rs1.close(); ps1.close();
 
            // Get job details
            PreparedStatement ps2 = con.prepareStatement(
                "SELECT title, company, location, CAST(salary_lpa AS CHAR) as salary_lpa FROM jobs WHERE id = ?");
            ps2.setInt(1, jobId);
            ResultSet rs2 = ps2.executeQuery();
 
            if (!rs2.next()) { con.close(); return "NO_JOB"; }
 
            String jobTitle = rs2.getString("title");
            String company  = rs2.getString("company");
            String location = rs2.getString("location");
            String salary   = rs2.getString("salary_lpa");
            rs2.close(); ps2.close();
 
            // Check already applied
            PreparedStatement ps3 = con.prepareStatement(
                "SELECT id FROM applications WHERE student_id = ? AND job_title = ?");
            ps3.setInt(1, studentId);
            ps3.setString(2, jobTitle);
            ResultSet rs3 = ps3.executeQuery();
            if (rs3.next()) { con.close(); return "ALREADY_APPLIED"; }
            rs3.close(); ps3.close();
 
            // Save application
            PreparedStatement ps4 = con.prepareStatement(
                "INSERT INTO applications (student_id, student_name, roll_no, job_title, company, location, salary_lpa) VALUES (?,?,?,?,?,?,?)");
            ps4.setInt(1, studentId);
            ps4.setString(2, userName);
            ps4.setString(3, rollNo);
            ps4.setString(4, jobTitle);
            ps4.setString(5, company);
            ps4.setString(6, location);
            ps4.setString(7, salary);
            ps4.executeUpdate();
            ps4.close();
            con.close();
 
            System.out.println("✅ " + userName + " applied for " + jobTitle + " at " + company);
            return "SUCCESS";
 
        } catch (Exception e) {
            System.out.println("❌ applyForJob error: " + e.getMessage());
            e.printStackTrace();
            return "ERROR";
        }
    }
 
    // ── GET MY APPLICATIONS ──
    public java.util.List<String[]> getMyApplications(int userId) {
        java.util.List<String[]> apps = new java.util.ArrayList<>();
        String sql = "SELECT a.job_title, a.company, a.location, a.salary_lpa, a.status, a.applied_at "
                   + "FROM applications a JOIN students s ON a.student_id = s.id "
                   + "WHERE s.user_id = ? ORDER BY a.applied_at DESC";
        try {
            Connection con = connect();
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                apps.add(new String[]{
                    rs.getString("job_title"),
                    rs.getString("company"),
                    rs.getString("location"),
                    rs.getString("salary_lpa"),
                    rs.getString("status"),
                    rs.getString("applied_at")
                });
            }
            rs.close(); ps.close(); con.close();
        } catch (Exception e) {
            System.out.println("❌ getMyApplications error: " + e.getMessage());
        }
        return apps;
    }
 
    // ── GET ALL APPLICATIONS (admin) ──
    public java.util.List<String[]> getAllApplications() {
        java.util.List<String[]> apps = new java.util.ArrayList<>();
        String sql = "SELECT a.student_name, a.roll_no, a.job_title, a.company, a.status, a.applied_at "
                   + "FROM applications a ORDER BY a.applied_at DESC";
        try {
            Connection con = connect();
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                apps.add(new String[]{
                    rs.getString("student_name"),
                    rs.getString("roll_no"),
                    rs.getString("job_title"),
                    rs.getString("company"),
                    rs.getString("status"),
                    rs.getString("applied_at")
                });
            }
            rs.close(); ps.close(); con.close();
        } catch (Exception e) {
            System.out.println("❌ getAllApplications error: " + e.getMessage());
        }
        return apps;
    }
 
    // ── ANALYTICS ──
    public java.util.Map<String, Object> getAnalyticsData() {
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        try {
            Connection con = connect();
 
            ResultSet r1 = con.prepareStatement("SELECT COUNT(*) as c FROM users WHERE role='student'").executeQuery();
            if (r1.next()) data.put("totalStudents", r1.getInt("c")); r1.close();
 
            ResultSet r2 = con.prepareStatement("SELECT COUNT(*) as c FROM users WHERE role='recruiter'").executeQuery();
            if (r2.next()) data.put("totalRecruiters", r2.getInt("c")); r2.close();
 
            ResultSet r3 = con.prepareStatement("SELECT COUNT(*) as c FROM jobs").executeQuery();
            if (r3.next()) data.put("totalJobs", r3.getInt("c")); r3.close();
 
            ResultSet r4 = con.prepareStatement("SELECT COUNT(*) as c FROM applications").executeQuery();
            if (r4.next()) data.put("totalApplications", r4.getInt("c")); r4.close();
 
            ResultSet r5 = con.prepareStatement("SELECT COUNT(*) as c FROM applications WHERE status='Selected'").executeQuery();
            if (r5.next()) data.put("totalPlaced", r5.getInt("c")); r5.close();
 
            try {
                ResultSet r6 = con.prepareStatement("SELECT COUNT(*) as c FROM resumes").executeQuery();
                if (r6.next()) data.put("totalResumes", r6.getInt("c")); r6.close();
            } catch (Exception e) { data.put("totalResumes", 0); }
 
            PreparedStatement ps7 = con.prepareStatement(
                "SELECT status, COUNT(*) as count FROM applications GROUP BY status");
            ResultSet rs7 = ps7.executeQuery();
            java.util.Map<String,Integer> statusMap = new java.util.HashMap<>();
            while (rs7.next()) statusMap.put(rs7.getString("status"), rs7.getInt("count"));
            rs7.close(); ps7.close();
            data.put("statusBreakdown", statusMap);
 
            PreparedStatement ps8 = con.prepareStatement(
                "SELECT company, COUNT(*) as count FROM applications GROUP BY company ORDER BY count DESC LIMIT 5");
            ResultSet rs8 = ps8.executeQuery();
            java.util.List<String[]> companies = new java.util.ArrayList<>();
            while (rs8.next()) companies.add(new String[]{ rs8.getString("company"), String.valueOf(rs8.getInt("count")) });
            rs8.close(); ps8.close();
            data.put("topCompanies", companies);
 
            con.close();
            System.out.println("✅ Analytics data loaded!");
        } catch (Exception e) {
            System.out.println("❌ Analytics error: " + e.getMessage());
        }
        return data;
    }
 
    // ── SAVE RESUME ──
    public boolean saveResume(int userId, String fileName, String filePath, String fileSize) {
        try {
            Connection con = connect();
            System.out.println("🔍 Looking for student with user_id = " + userId);
 
            PreparedStatement ps1 = con.prepareStatement("SELECT id, roll_no FROM students WHERE user_id = ?");
            ps1.setInt(1, userId);
            ResultSet rs1 = ps1.executeQuery();
 
            if (!rs1.next()) {
                con.close();
                System.out.println("❌ No student found for userId: " + userId);
                return false;
            }
            int studentId = rs1.getInt("id");
            rs1.close(); ps1.close();
 
            PreparedStatement ps0 = con.prepareStatement("SELECT name FROM users WHERE id = ?");
            ps0.setInt(1, userId);
            ResultSet rs0 = ps0.executeQuery();
            String studentName = "Student";
            if (rs0.next()) studentName = rs0.getString("name");
            rs0.close(); ps0.close();
 
            PreparedStatement ps2 = con.prepareStatement(
                "INSERT INTO resumes (student_id, student_name, file_name, file_path, file_size) VALUES (?,?,?,?,?)");
            ps2.setInt(1, studentId);
            ps2.setString(2, studentName);
            ps2.setString(3, fileName);
            ps2.setString(4, filePath);
            ps2.setString(5, fileSize);
            ps2.executeUpdate();
            ps2.close();
            con.close();
 
            System.out.println("✅ Resume saved: " + fileName);
            return true;
        } catch (Exception e) {
            System.out.println("❌ saveResume error: " + e.getMessage());
            return false;
        }
    }
 
    // ── GET MY RESUMES ──
    public java.util.List<String[]> getMyResumes(int userId) {
        java.util.List<String[]> list = new java.util.ArrayList<>();
        String sql = "SELECT r.file_name, r.file_path, r.file_size, r.uploaded_at "
                   + "FROM resumes r JOIN students s ON r.student_id = s.id "
                   + "WHERE s.user_id = ? ORDER BY r.uploaded_at DESC";
        try {
            Connection con = connect();
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new String[]{
                    rs.getString("file_name"),
                    rs.getString("file_path"),
                    rs.getString("file_size"),
                    rs.getString("uploaded_at")
                });
            }
            rs.close(); ps.close(); con.close();
        } catch (Exception e) {
            System.out.println("❌ getMyResumes error: " + e.getMessage());
        }
        return list;
    }
 
    // ── GET JOB TITLE ──
    public String getJobTitle(int jobId) {
        try {
            Connection con = connect();
            PreparedStatement ps = con.prepareStatement("SELECT title FROM jobs WHERE id=?");
            ps.setInt(1, jobId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) { String t=rs.getString("title"); rs.close(); ps.close(); con.close(); return t; }
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
        return "Job";
    }
 
    // ── GET JOB COMPANY ──
    public String getJobCompany(int jobId) {
        try {
            Connection con = connect();
            PreparedStatement ps = con.prepareStatement("SELECT company FROM jobs WHERE id=?");
            ps.setInt(1, jobId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) { String c=rs.getString("company"); rs.close(); ps.close(); con.close(); return c; }
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
        return "Company";
    }
 
    // ── GET USER EMAIL ──
    public String getUserEmail(int userId) {
        try {
            Connection con = connect();
            PreparedStatement ps = con.prepareStatement("SELECT email FROM users WHERE id=?");
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) { String e=rs.getString("email"); rs.close(); ps.close(); con.close(); return e; }
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
        return "";
    }

    // ── GET STUDENT PROFILE ──
public String[] getStudentProfile(int userId) {
    String sql = "SELECT s.roll_no, s.branch, s.cgpa, s.phone, s.skills, "
               + "COALESCE(s.linkedin_url,'') as linkedin_url, "
               + "COALESCE(s.github_url,'') as github_url, "
               + "u.name, u.email "
               + "FROM students s JOIN users u ON s.user_id = u.id "
               + "WHERE s.user_id = ?";
    try {
        Connection con = connect();
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        if (rs.next()) {
            String[] profile = new String[]{
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("roll_no"),
                rs.getString("branch"),
                String.valueOf(rs.getDouble("cgpa")),
                rs.getString("phone"),
                rs.getString("skills"),
                rs.getString("linkedin_url"),
                rs.getString("github_url")
            };
            rs.close(); ps.close(); con.close();
            return profile;
        }
        rs.close(); ps.close(); con.close();
    } catch (Exception e) {
        System.out.println("❌ getStudentProfile error: " + e.getMessage());
    }
    return null;
}

// ── UPDATE STUDENT PROFILE ──
public boolean updateStudentProfile(int userId, String rollNo, String branch,
                                     String cgpa, String phone, String skills,
                                     String linkedin, String github) {
    String sql = "UPDATE students SET roll_no=?, branch=?, cgpa=?, phone=?, "
               + "skills=?, linkedin_url=?, github_url=? WHERE user_id=?";
    try {
        Connection con = connect();
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setString(1, rollNo);
        ps.setString(2, branch);
        double cgpaVal = Double.parseDouble(cgpa);
        if (cgpaVal > 10.0) cgpaVal = 10.0; // cap at 10
        if (cgpaVal < 0.0)  cgpaVal = 0.0;  // min 0
        ps.setDouble(3, cgpaVal);
        ps.setString(4, phone);
        ps.setString(5, skills);
        ps.setString(6, linkedin);
        ps.setString(7, github);
        ps.setInt(8, userId);
        int rows = ps.executeUpdate();
        ps.close(); con.close();
        System.out.println("✅ Profile updated for userId: " + userId);
        return rows > 0;
    } catch (Exception e) {
        System.out.println("❌ updateProfile error: " + e.getMessage());
        return false;
    }
}
}