import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

// AIService
// Talks to the Google Gemini REST API using only the JDK
// (java.net.http.HttpClient). No external libraries, no java.util
// collections - plain arrays and String helpers only.
//
// config.txt format (see config.example.txt):
//   GEMINI_API_KEY=your_api_key_here
//   GEMINI_MODEL=gemini-2.5-flash
//
// The key/model are loaded from config.txt in the project root OR src/.
// If config or the network is unavailable the caller falls back to the
// offline DormCoin summary.
public class AIService {

    private static final String[] CONFIG_CANDIDATES = {
        "config.txt", "src/config.txt", "../config.txt"
    };
    private static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    private static final String ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // True when config.txt exists with a real (non-placeholder) API key.
    public boolean isConfigured() {
        try {
            readConfig("GEMINI_API_KEY");
            return true;
        } catch (AIServiceException e) {
            return false;
        }
    }

    // Friendly note shown in the advisor box when config is missing.
    public String configNote() {
        return "AI is not set up yet.\n\n"
             + "To enable DormCoin AI:\n"
             + "  1. Copy config.example.txt and rename the copy to config.txt\n"
             + "     (project root or src/ folder)\n"
             + "  2. Put your real key inside:\n"
             + "        GEMINI_API_KEY=your_api_key_here\n"
             + "        GEMINI_MODEL=gemini-2.5-flash\n"
             + "  3. Restart the app\n\n"
             + "Until then the offline DormCoin Advisor summary below\n"
             + "still works using your real transactions.";
    }

    // Sends one question (plus the user's finance context) to Gemini and
    // returns the reply text. Throws AIServiceException for network,
    // auth, or empty-response problems so callers can fall back cleanly.
    public String ask(String question, String financeContext) throws AIServiceException {
        String key = readConfig("GEMINI_API_KEY");
        String model = resolveModel();

        String systemInstruction =
            "You are DormCoin Advisor, a concise, practical Malaysian student "
          + "personal finance advisor inside the DormCoin desktop app. "
          + "Always use RM (Malaysian Ringgit) for money. Give short, "
          + "actionable advice in plain text (no markdown headings).";

        String payload =
            "{\"systemInstruction\":{\"parts\":[{\"text\":\""
          + escape(systemInstruction) + "\"}]},"
          + "\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":\""
          + escape("MY FINANCE DATA:\n" + financeContext
                   + "\n\nMY QUESTION: " + question)
          + "\"}]}]}";

        String url = ENDPOINT + model + ":generateContent?key=" + key.trim();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload,
                        StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new AIServiceException("Cannot reach the AI service: "
                    + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AIServiceException("AI request was interrupted.");
        }

        int code = response.statusCode();
        if (code != 200) {
            // print the full Gemini error so the real cause is visible
            System.err.println("Gemini error (code " + code + "): "
                    + response.body());
            if (code == 400 || code == 401 || code == 403) {
                throw new AIServiceException("Invalid API key or request (code "
                        + code + "). Check GEMINI_API_KEY in config.txt.");
            }
            throw new AIServiceException("AI service error (code " + code + ").");
        }

        String text = extractText(response.body());
        if (text.trim().isEmpty()) {
            throw new AIServiceException("The AI returned an empty response.");
        }
        return text.trim();
    }

    // Reads GEMINI_MODEL from config.txt (default gemini-2.5-flash),
    // strips an accidental "models/" prefix, and forces a supported model
    // if the value is empty or a deprecated one (guards against 404s).
    private String resolveModel() {
        String model = DEFAULT_MODEL;
        try {
            model = readConfig("GEMINI_MODEL");
        } catch (AIServiceException e) {
            // keep the default
        }
        model = model.replace("models/", "").trim();
        if (model.isEmpty() || model.equals("gemini-pro")
                || model.equals("gemini-1.5-flash")
                || model.equals("gemini-1.5-pro")
                || model.equals("gemini-1.0-pro")) {
            model = DEFAULT_MODEL;
        }
        return model;
    }

    // ---- config reader (key=value lines, plain java.io only) ----

    private String readConfig(String name) throws AIServiceException {
        for (String path : CONFIG_CANDIDATES) {
            File file = new File(path);
            if (!file.exists()) continue;
            try (BufferedReader r = new BufferedReader(
                    new FileReader(file, StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    int eq = line.indexOf('=');
                    if (eq <= 0) continue;
                    if (!line.substring(0, eq).trim().equals(name)) continue;
                    String value = line.substring(eq + 1).trim();
                    if (!value.isEmpty() && !value.contains("_here_")
                            && !value.startsWith("put-your")
                            && !value.startsWith("paste-")
                            && !value.startsWith("your_")) {
                        return value;
                    }
                }
            } catch (IOException e) {
                // try the next candidate path
            }
        }
        throw new AIServiceException(name + " not found in config.txt");
    }

    // ---- plain-Java JSON helpers (no external libraries) ----

    // Escapes a Java string into a safe JSON string body.
    static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                case '\t': sb.append("\\t");  break;
                case '\b': sb.append("\\b");  break;
                case '\f': sb.append("\\f");  break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    // Pulls candidates[0].parts[0].text out of the Gemini JSON reply using
    // indexOf/substring, decoding standard JSON escapes.
    private String extractText(String json) throws AIServiceException {
        int p = json.indexOf("\"text\"");
        if (p < 0) throw new AIServiceException("Unexpected AI reply format.");
        p = json.indexOf('"', json.indexOf(':', p) + 1);
        if (p < 0) throw new AIServiceException("Unexpected AI reply format.");
        p++;  // first character of the string value

        StringBuilder out = new StringBuilder();
        for (int i = p; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') return out.toString();
            if (c == '\\' && i + 1 < json.length()) {
                char n = json.charAt(++i);
                if (n == 'n') out.append('\n');
                else if (n == 't') out.append('\t');
                else if (n == 'r') { /* skip */ }
                else if (n == 'b') out.append('\b');
                else if (n == 'f') out.append('\f');
                else if (n == 'u' && i + 4 < json.length()) {
                    try {
                        out.append((char) Integer.parseInt(
                                json.substring(i + 1, i + 5), 16));
                        i += 4;
                    } catch (NumberFormatException e) {
                        throw new AIServiceException("Unexpected AI reply format.");
                    }
                } else {
                    out.append(n);
                }
            } else {
                out.append(c);
            }
        }
        throw new AIServiceException("Unexpected AI reply format.");
    }
}
