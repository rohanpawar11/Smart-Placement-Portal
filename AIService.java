import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.FileInputStream;
import java.util.Properties;

public class AIService {

    private static final String API_KEY;
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL   = "llama-3.1-8b-instant";

    static {
        Properties props = new Properties();
        try {
            props.load(new FileInputStream("config.properties"));
            API_KEY = props.getProperty("groq.api.key");
            System.out.println("✅ Groq API key loaded!");
        } catch (Exception e) {
            throw new RuntimeException("❌ config.properties not found! " + e.getMessage());
        }
    }

    // ── SCORE A RESUME ──
    public static String scoreResume(String resumeText) {
        try {
            String prompt = "You are an expert HR recruiter and ATS system. "
                + "Analyze this resume and respond ONLY in this exact format:\\n\\n"
                + "SCORE: [number between 0-100]\\n"
                + "LEVEL: [Excellent/Good/Average/Poor]\\n"
                + "SUMMARY: [one line summary]\\n"
                + "TIP1: [first improvement tip]\\n"
                + "TIP2: [second improvement tip]\\n"
                + "TIP3: [third improvement tip]\\n"
                + "SKILLS_FOUND: [comma separated skills found]\\n"
                + "MISSING: [important missing sections]\\n\\n"
                + "Resume:\\n" + resumeText;

            String response = callGroq(prompt);
            System.out.println("✅ AI response received!");
            System.out.println("🔍 Full response: " + response);
            return extractContent(response);

        } catch (Exception e) {
            System.out.println("❌ AI error: " + e.getMessage());
            return "ERROR: " + e.getMessage();
        }
    }

    // ── CHATBOT REPLY ──
    public static String chatbotReply(String userMessage, String userName) {
        try {
            String prompt = "You are PlacementBot, a friendly AI career assistant for a college placement portal. "
                + "You help students named " + userName + " with:\n"
                + "- Job search tips and placement advice\n"
                + "- Resume writing and improvement\n"
                + "- Interview preparation and common questions\n"
                + "- Career guidance for freshers\n"
                + "- Technical skills to learn for specific roles\n"
                + "Keep your response SHORT (2-4 sentences max), friendly, and helpful. "
                + "Use emojis occasionally to be engaging. "
                + "Student's message: " + userMessage;

            String response = callGroq(prompt);
            String content  = extractContent(response);
            System.out.println("✅ Chatbot reply sent!");
            return content;

        } catch (Exception e) {
            System.out.println("❌ Chatbot error: " + e.getMessage());
            return "Sorry, I'm having trouble connecting right now. Please try again!";
        }
    }

    // ── CALL GROQ API ──
    private static String callGroq(String prompt) throws Exception {
        String jsonBody = "{"
            + "\"model\": \"" + MODEL + "\","
            + "\"messages\": [{\"role\": \"user\", \"content\": \""
            + escapeJson(prompt) + "\"}],"
            + "\"max_tokens\": 500,"
            + "\"temperature\": 0.7"
            + "}";

        HttpClient  client  = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(API_URL))
            .header("Authorization", "Bearer " + API_KEY)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println("✅ Groq status: " + response.statusCode());

        if (response.statusCode() != 200) {
            System.out.println("❌ Groq error body: " + response.body());
            return "ERROR: API returned " + response.statusCode();
        }

        return response.body();
    }

    // ── EXTRACT CONTENT FROM JSON ──
    private static String extractContent(String jsonResponse) {
        try {
            String marker = "\"content\":\"";
            int start = jsonResponse.indexOf(marker);
            if (start == -1) {
                System.out.println("❌ Could not find content marker");
                return "ERROR: Could not parse response";
            }
            start += marker.length();
            int end = start;
            while (end < jsonResponse.length()) {
                if (jsonResponse.charAt(end) == '"' && jsonResponse.charAt(end-1) != '\\') break;
                end++;
            }
            String content = jsonResponse.substring(start, end);
            content = content.replace("\\n", "\n")
                             .replace("\\t", "\t")
                             .replace("\\\"", "\"")
                             .replace("\\\\", "\\");
            System.out.println("✅ Content parsed successfully!");
            return content;
        } catch (Exception e) {
            System.out.println("❌ Parse error: " + e.getMessage());
            return "ERROR: " + e.getMessage();
        }
    }

    // ── ESCAPE FOR JSON ──
    static String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}