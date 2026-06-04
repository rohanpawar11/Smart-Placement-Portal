import jakarta.mail.*;
import jakarta.mail.internet.*;

import jakarta.mail.Authenticator;
import jakarta.mail.PasswordAuthentication;
import java.util.Properties;

public class EmailService {

    private static final String FROM_EMAIL;
    private static final String APP_PASSWORD;

    static {
        java.util.Properties props = new java.util.Properties();
        try {
            props.load(new java.io.FileInputStream("config.properties"));
            FROM_EMAIL   = props.getProperty("gmail.email");
            APP_PASSWORD = props.getProperty("gmail.password");
        } catch (Exception e) {
            throw new RuntimeException("❌ config.properties not found!");
        }
    }

    // ── Send any email ──
    public static boolean sendEmail(String toEmail, String subject, String body) {
        try {
            // Gmail SMTP settings
            Properties props = new Properties();
            props.put("mail.smtp.host",            "smtp.gmail.com");
            props.put("mail.smtp.port",            "587");
            props.put("mail.smtp.auth",            "true");
            props.put("mail.smtp.starttls.enable", "true");

            // Login to Gmail
            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(FROM_EMAIL, APP_PASSWORD);
                }
            });

            // Build the email
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(FROM_EMAIL));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject);
            message.setContent(body, "text/html; charset=utf-8");

            // Send it!
            Transport.send(message);
            System.out.println("✅ Email sent to: " + toEmail);
            return true;

        } catch (Exception e) {
            System.out.println("❌ Email error: " + e.getMessage());
            return false;
        }
    }

    // ── Email Templates ──

    // When student applies for a job
    public static boolean sendApplicationConfirmation(String studentEmail,
                                                       String studentName,
                                                       String jobTitle,
                                                       String company) {
        String subject = "Application Confirmed — " + jobTitle + " at " + company;
        String body = "<!DOCTYPE html><html><body style='font-family:Segoe UI,sans-serif;background:#f0f4ff;padding:20px'>"
            + "<div style='max-width:600px;margin:0 auto;background:white;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.1)'>"
            + "<div style='background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:32px;text-align:center'>"
            + "<h1 style='color:white;margin:0;font-size:24px'>SmartPlacement Portal</h1>"
            + "<p style='color:rgba(255,255,255,0.8);margin:8px 0 0'>Application Confirmation</p></div>"
            + "<div style='padding:32px'>"
            + "<p style='font-size:18px;color:#1a1a2e'>Dear <strong>" + studentName + "</strong>,</p>"
            + "<p style='color:#666;line-height:1.6'>Your application has been successfully submitted!</p>"
            + "<div style='background:#f0f4ff;border-radius:12px;padding:20px;margin:20px 0'>"
            + "<p style='margin:0 0 8px'><strong>Job Title:</strong> " + jobTitle + "</p>"
            + "<p style='margin:0 0 8px'><strong>Company:</strong> " + company + "</p>"
            + "<p style='margin:0'><strong>Status:</strong> <span style='color:#4f46e5;font-weight:700'>Applied</span></p>"
            + "</div>"
            + "<p style='color:#666'>We will notify you when the recruiter updates your application status.</p>"
            + "<a href='http://localhost:8080/myapps' style='display:inline-block;background:linear-gradient(135deg,#4f46e5,#7c3aed);color:white;padding:12px 28px;border-radius:10px;text-decoration:none;font-weight:700;margin-top:16px'>View My Applications</a>"
            + "</div>"
            + "<div style='background:#f8f9ff;padding:16px;text-align:center'>"
            + "<p style='color:#888;font-size:13px;margin:0'>SmartPlacement Portal &copy; 2025</p></div>"
            + "</div></body></html>";
        return sendEmail(studentEmail, subject, body);
    }

    // When student is shortlisted
    public static boolean sendShortlistEmail(String studentEmail,
                                              String studentName,
                                              String jobTitle,
                                              String company) {
        String subject = "Congratulations! You are Shortlisted — " + company;
        String body = "<!DOCTYPE html><html><body style='font-family:Segoe UI,sans-serif;background:#f0f4ff;padding:20px'>"
            + "<div style='max-width:600px;margin:0 auto;background:white;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.1)'>"
            + "<div style='background:linear-gradient(135deg,#f59e0b,#d97706);padding:32px;text-align:center'>"
            + "<h1 style='color:white;margin:0;font-size:24px'>Congratulations!</h1>"
            + "<p style='color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:18px'>You have been Shortlisted!</p></div>"
            + "<div style='padding:32px'>"
            + "<p style='font-size:18px;color:#1a1a2e'>Dear <strong>" + studentName + "</strong>,</p>"
            + "<p style='color:#666;line-height:1.6'>Great news! You have been shortlisted for the following position:</p>"
            + "<div style='background:#fffbeb;border-radius:12px;padding:20px;margin:20px 0;border-left:4px solid #f59e0b'>"
            + "<p style='margin:0 0 8px'><strong>Job Title:</strong> " + jobTitle + "</p>"
            + "<p style='margin:0 0 8px'><strong>Company:</strong> " + company + "</p>"
            + "<p style='margin:0'><strong>Status:</strong> <span style='color:#f59e0b;font-weight:700'>Shortlisted</span></p>"
            + "</div>"
            + "<p style='color:#666'>The recruiter will schedule an interview with you soon. Please keep checking your portal for updates.</p>"
            + "<a href='http://localhost:8080/myapps' style='display:inline-block;background:linear-gradient(135deg,#f59e0b,#d97706);color:white;padding:12px 28px;border-radius:10px;text-decoration:none;font-weight:700;margin-top:16px'>Check My Status</a>"
            + "</div>"
            + "<div style='background:#f8f9ff;padding:16px;text-align:center'>"
            + "<p style='color:#888;font-size:13px;margin:0'>SmartPlacement Portal &copy; 2025</p></div>"
            + "</div></body></html>";
        return sendEmail(studentEmail, subject, body);
    }

    // When student is selected
    public static boolean sendSelectionEmail(String studentEmail,
                                              String studentName,
                                              String jobTitle,
                                              String company) {
        String subject = "You are SELECTED! — " + company + " Offer Letter";
        String body = "<!DOCTYPE html><html><body style='font-family:Segoe UI,sans-serif;background:#f0f4ff;padding:20px'>"
            + "<div style='max-width:600px;margin:0 auto;background:white;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.1)'>"
            + "<div style='background:linear-gradient(135deg,#10b981,#059669);padding:32px;text-align:center'>"
            + "<div style='font-size:48px;margin-bottom:12px'>🎉</div>"
            + "<h1 style='color:white;margin:0;font-size:24px'>You are SELECTED!</h1>"
            + "<p style='color:rgba(255,255,255,0.9);margin:8px 0 0;font-size:16px'>Congratulations on your placement!</p></div>"
            + "<div style='padding:32px'>"
            + "<p style='font-size:18px;color:#1a1a2e'>Dear <strong>" + studentName + "</strong>,</p>"
            + "<p style='color:#666;line-height:1.6'>We are thrilled to inform you that you have been <strong>SELECTED</strong> for the position!</p>"
            + "<div style='background:#f0fff4;border-radius:12px;padding:20px;margin:20px 0;border-left:4px solid #10b981'>"
            + "<p style='margin:0 0 8px'><strong>Job Title:</strong> " + jobTitle + "</p>"
            + "<p style='margin:0 0 8px'><strong>Company:</strong> " + company + "</p>"
            + "<p style='margin:0'><strong>Status:</strong> <span style='color:#10b981;font-weight:700'>SELECTED</span></p>"
            + "</div>"
            + "<p style='color:#666'>The company will contact you shortly with further details about your joining date and offer letter.</p>"
            + "<div style='background:#f0fff4;border-radius:10px;padding:16px;margin-top:20px;text-align:center'>"
            + "<p style='color:#10b981;font-size:20px;font-weight:800;margin:0'>Congratulations! Your hard work paid off!</p></div>"
            + "</div>"
            + "<div style='background:#f8f9ff;padding:16px;text-align:center'>"
            + "<p style='color:#888;font-size:13px;margin:0'>SmartPlacement Portal &copy; 2025</p></div>"
            + "</div></body></html>";
        return sendEmail(studentEmail, subject, body);
    }

    // Welcome email on registration
    public static boolean sendWelcomeEmail(String studentEmail, String studentName) {
        String subject = "Welcome to SmartPlacement Portal!";
        String body = "<!DOCTYPE html><html><body style='font-family:Segoe UI,sans-serif;background:#f0f4ff;padding:20px'>"
            + "<div style='max-width:600px;margin:0 auto;background:white;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.1)'>"
            + "<div style='background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:32px;text-align:center'>"
            + "<h1 style='color:white;margin:0;font-size:24px'>Welcome to SmartPlacement!</h1></div>"
            + "<div style='padding:32px'>"
            + "<p style='font-size:18px;color:#1a1a2e'>Hello <strong>" + studentName + "</strong>!</p>"
            + "<p style='color:#666;line-height:1.6'>Your account has been created successfully. Here is what you can do:</p>"
            + "<div style='display:flex;flex-direction:column;gap:12px;margin:20px 0'>"
            + "<div style='background:#f0f4ff;border-radius:10px;padding:14px;border-left:4px solid #4f46e5'><strong>Browse Jobs</strong> — View all available job openings</div>"
            + "<div style='background:#f0f4ff;border-radius:10px;padding:14px;border-left:4px solid #06b6d4'><strong>Upload Resume</strong> — Upload your PDF resume</div>"
            + "<div style='background:#f0f4ff;border-radius:10px;padding:14px;border-left:4px solid #10b981'><strong>AI Resume Score</strong> — Get your resume scored by AI</div>"
            + "<div style='background:#f0f4ff;border-radius:10px;padding:14px;border-left:4px solid #f59e0b'><strong>Apply for Jobs</strong> — Apply and track your applications</div>"
            + "</div>"
            + "<a href='http://localhost:8080' style='display:inline-block;background:linear-gradient(135deg,#4f46e5,#7c3aed);color:white;padding:12px 28px;border-radius:10px;text-decoration:none;font-weight:700;margin-top:16px'>Go to Portal</a>"
            + "</div>"
            + "<div style='background:#f8f9ff;padding:16px;text-align:center'>"
            + "<p style='color:#888;font-size:13px;margin:0'>SmartPlacement Portal &copy; 2025</p></div>"
            + "</div></body></html>";
        return sendEmail(studentEmail, subject, body);
    }
}