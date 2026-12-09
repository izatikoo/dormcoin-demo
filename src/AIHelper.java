import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

public class AIHelper {
    private static final String CONFIG_FILE = "config.txt";
    private static final String LOG_FILE = "ai_log.txt";

    // True when config.txt exists with all values filled in. Lets callers
    // skip the online AI quietly instead of surfacing a config error.
    public boolean isConfigured() {
        try {
            readConfig("API_KEY");
            readConfig("API_URL");
            readConfig("MODEL");
            return true;
        } catch (AIServiceException e) {
            return false;
        }
    }

    public String ask(String prompt) throws AIServiceException {
        String key = readConfig("API_KEY");
        String url = readConfig("API_URL");
        String model = readConfig("MODEL");

        String body = "{\"model\":\"" + escape(model) + "\","
                + "\"messages\":[{\"role\":\"user\",\"content\":\""
                + escape(prompt) + "\"}]}";

        try {
            HttpURLConnection con = (HttpURLConnection) java.net.URI.create(url).toURL().openConnection();
            con.setRequestMethod("POST");
            con.setConnectTimeout(10000);
            con.setReadTimeout(30000);
            con.setRequestProperty("Content-Type", "application/json");
            con.setRequestProperty("Authorization", "Bearer " + key);
            con.setDoOutput(true);

            try (OutputStream os = con.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int code = con.getResponseCode();
            InputStream stream = (code >= 400) ? con.getErrorStream() : con.getInputStream();
            String reply = readAll(stream);

            if (code >= 400) {
                throw new AIServiceException("AI service error (code " + code + ")");
            }
            return extractText(reply);

        } catch (IOException e) {
            throw new AIServiceException("Cannot reach the AI service: " + e.getMessage());
        }
    }

    // Saves a reply that was shown to the user
    public void logReply(String reply) {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(LOG_FILE, true))) {
            w.write("[" + LocalDateTime.now() + "] " + reply.replace("\n", " "));
            w.newLine();
        } catch (IOException e) {
            System.out.println("Could not write ai_log.txt");
        }
    }

    private String readConfig(String name) throws AIServiceException {
        try (BufferedReader r = new BufferedReader(new FileReader(CONFIG_FILE))) {
            String line;
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq > 0 && line.substring(0, eq).trim().equals(name)) {
                    String value = line.substring(eq + 1).trim();
                    if (!value.isEmpty() && !value.startsWith("put-your")
                            && !value.startsWith("paste-")) return value;
                }
            }
        } catch (IOException e) {
            throw new AIServiceException("config.txt not found");
        }
        throw new AIServiceException(name + " is missing in config.txt");
    }

    private String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append("\n");
        }
        return sb.toString();
    }

    // Finds "content": "....." in the JSON using indexOf and substring
    private String extractText(String json) throws AIServiceException {
        int start = json.indexOf("\"content\"");
        if (start < 0) throw new AIServiceException("Unexpected AI reply");
        start = json.indexOf(':', start) + 1;
        while (start < json.length() && json.charAt(start) == ' ') start++;
        if (start >= json.length() || json.charAt(start) != '"')
            throw new AIServiceException("Unexpected AI reply");
        start++;

        StringBuilder out = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') return out.toString();
            if (c == '\\' && i + 1 < json.length()) {
                char n = json.charAt(++i);
                if (n == 'n') out.append('\n');
                else if (n == 't') out.append('\t');
                else if (n == 'u' && i + 4 < json.length()) {
                    out.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                    i += 4;
                } else out.append(n);
            } else out.append(c);
        }
        throw new AIServiceException("Unexpected AI reply");
    }

    private String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "").replace("\t", "\\t");
    }
}
