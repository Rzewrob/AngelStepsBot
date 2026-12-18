package com.gikk.twirk;

//import java.net.http.HttpClient;
//import java.net.http.HttpRequest;
//import java.net.http.HttpResponse;
//import java.io.IOException;
//import java.net.URI;
//import java.net.URISyntaxException;
//import org.json.JSONObject;

public class AccessTokenRefresh {

    private static final String CLIENT_ID = "your_client_id";
    private static final String CLIENT_SECRET = "your_client_secret";
    private static final String GRANT_TYPE = "client_credentials";

    public static String getAccessToken()  {
//        HttpClient client = HttpClient.newHttpClient();
//
//        String uri = "https://id.twitch.tv/oauth2/token" +
//                "?client_id=" + CLIENT_ID +
//                "&client_secret=" + CLIENT_SECRET +
//                "&grant_type=" + GRANT_TYPE;
//
//        HttpRequest request = HttpRequest.newBuilder()
//                .uri(new URI(uri))
//                .POST(HttpRequest.BodyPublishers.noBody())
//                .build();
//
//        HttpResponse<String> response = client.send(
//                request,
//                HttpResponse.BodyHandlers.ofString()
//        );

//        JSONObject jsonResponse = new JSONObject(response.body());
//        String accessToken = jsonResponse.getString("access_token");

        return null;
    }
}