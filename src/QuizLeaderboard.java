import java.net.URI;
import java.net.http.*;
import java.util.*;
import org.json.*;

public class QuizLeaderboard {

    static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    static final String REG_NO = "RA2311053010028";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        Set<String> seen = new HashSet<>();
        Map<String, Integer> scores = new HashMap<>();

        for (int poll = 0; poll <= 9; poll++)
        {
            System.out.println("Polling: " + poll);
            String url = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + poll;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString());

            JSONObject json = new JSONObject(response.body());
            JSONArray events = json.getJSONArray("events");

            for (int i = 0; i < events.length(); i++)
            {
                JSONObject event = events.getJSONObject(i);
                String roundId = event.getString("roundId");
                String participant = event.getString("participant");
                int score = event.getInt("score");

                String key = roundId + "_" + participant;

                if (!seen.contains(key))
                {
                    seen.add(key);
                    scores.merge(participant, score, Integer::sum);
                }
                else
                {
                    System.out.println("Duplicate skipped: " + key);
                }
            }

            if (poll < 9)
                Thread.sleep(5000);
        }

        List<Map.Entry<String, Integer>> leaderboard = new ArrayList<>(scores.entrySet());
        leaderboard.sort((a, b) -> b.getValue() - a.getValue());

        JSONArray leaderboardArray = new JSONArray();
        for (Map.Entry<String, Integer> entry : leaderboard) {
            JSONObject obj = new JSONObject();
            obj.put("participant", entry.getKey());
            obj.put("totalScore", entry.getValue());
            leaderboardArray.put(obj);
        }

        JSONObject submitBody = new JSONObject();
        submitBody.put("regNo", REG_NO);
        submitBody.put("leaderboard", leaderboardArray);

        System.out.println("Submitting: " + submitBody.toString(2));

        HttpRequest submitRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/quiz/submit"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(submitBody.toString()))
                .build();

        HttpResponse<String> submitResponse = client.send(submitRequest,
                HttpResponse.BodyHandlers.ofString());

        System.out.println("Result: " + submitResponse.body());
    }
}